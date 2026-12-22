package dev.sidewall.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.view.MotionEvent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.sidewall.app.ai.ReaderEngine
import java.util.concurrent.Executors

@Composable
fun CameraScreen(
    selectedEngine: ReaderEngine,
    isScanning: Boolean,
    sampleCount: Int,
    onCaptureBitmap: (Bitmap) -> Unit,
    onPickGallery: () -> Unit,
    onOpenSamples: () -> Unit,
    onOpenEngineSettings: () -> Unit,
    onOpenManualEntry: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasCameraPermission = granted }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var camera by remember { mutableStateOf<Camera?>(null) }
    var torchOn by remember { mutableStateOf(false) }
    var zoomRatio by remember { mutableFloatStateOf(0f) }
    var captureError by remember { mutableStateOf<String?>(null) }

    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }
    val captureExecutor = remember { Executors.newSingleThreadExecutor() }
    DisposableEffect(Unit) {
        onDispose { captureExecutor.shutdown() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (hasCameraPermission) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    val previewView = PreviewView(ctx).apply {
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                    }
                    val providerFuture = ProcessCameraProvider.getInstance(ctx)
                    providerFuture.addListener({
                        val provider = providerFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        runCatching {
                            provider.unbindAll()
                            camera = provider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                preview,
                                imageCapture
                            )
                        }
                    }, ContextCompat.getMainExecutor(ctx))

                    previewView.setOnTouchListener { _, event ->
                        if (event.action == MotionEvent.ACTION_UP) {
                            val point = previewView.meteringPointFactory.createPoint(event.x, event.y)
                            val action = FocusMeteringAction.Builder(point).build()
                            camera?.cameraControl?.startFocusAndMetering(action)
                        }
                        true
                    }
                    previewView
                }
            )

            // Sidewall alignment strip overlay
            Canvas(modifier = Modifier.fillMaxSize()) {
                val guideW = size.width * 0.90f
                val guideH = size.height * 0.24f
                val left = (size.width - guideW) / 2f
                val top = (size.height - guideH) / 2f

                // Dim outside regions lightly
                drawRect(Color(0x66000000), topLeft = Offset.Zero, size = Size(size.width, top))
                drawRect(
                    Color(0x66000000),
                    topLeft = Offset(0f, top + guideH),
                    size = Size(size.width, size.height - (top + guideH))
                )
                drawRoundRect(
                    color = Color(0xFFE6FF5C),
                    topLeft = Offset(left, top),
                    size = Size(guideW, guideH),
                    cornerRadius = CornerRadius(24f, 24f),
                    style = Stroke(width = 4f)
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    Icons.Rounded.CameraAlt,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(56.dp)
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    "Camera access lets Sidewall read tire markings directly, or you can test with the 14 built-in bike tire photos.",
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))
                Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                    Text("Grant Camera Permission")
                }
            }
        }

        // Top bar: title, engine chip, torch toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                onClick = onOpenEngineSettings,
                shape = RoundedCornerShape(20.dp),
                color = Color(0xBB181A1F)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Color(0xFFE6FF5C),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = selectedEngine.shortLabel,
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalIconButton(
                    onClick = onOpenManualEntry,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = Color(0xBB181A1F),
                        contentColor = Color.White
                    )
                ) {
                    Icon(Icons.Rounded.Keyboard, contentDescription = "Type size manually")
                }

                FilledTonalIconButton(
                    onClick = {
                        torchOn = !torchOn
                        camera?.cameraControl?.enableTorch(torchOn)
                    },
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = if (torchOn) Color(0xFFE6FF5C) else Color(0xBB181A1F),
                        contentColor = if (torchOn) Color.Black else Color.White
                    )
                ) {
                    Icon(
                        if (torchOn) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                        contentDescription = "Toggle flashlight"
                    )
                }
            }
        }

        // Bottom controls: raking-light tip, zoom slider, gallery / shutter / samples
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color(0xCC0E1014))
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (torchOn) {
                    "Tilt phone slightly so light rakes sideways across raised black lettering."
                } else {
                    "Align tire sidewall inside the yellow box. Tap to focus • Turn on flash for black-on-black rubber."
                },
                color = Color(0xFFE0E4EC),
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center
            )

            captureError?.let {
                Spacer(Modifier.height(4.dp))
                Text(it, color = Color(0xFFFF8A80), style = MaterialTheme.typography.labelSmall)
            }

            if (hasCameraPermission) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("1×", color = Color.White, style = MaterialTheme.typography.labelSmall)
                    Slider(
                        value = zoomRatio,
                        onValueChange = { value ->
                            zoomRatio = value
                            camera?.cameraControl?.setLinearZoom(value)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp)
                    )
                    Text("Zoom", color = Color.White, style = MaterialTheme.typography.labelSmall)
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    FilledTonalIconButton(
                        onClick = onPickGallery,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = Color(0xFF232730),
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = "Pick photo")
                    }
                    Text("Gallery", color = Color(0xFFB8C0CC), style = MaterialTheme.typography.labelSmall)
                }

                // Shutter button
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .border(3.dp, Color(0xFFE6FF5C), CircleShape)
                        .padding(6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isScanning) {
                        CircularProgressIndicator(
                            color = Color(0xFFE6FF5C),
                            modifier = Modifier.size(36.dp),
                            strokeWidth = 3.dp
                        )
                    } else {
                        IconButton(
                            onClick = {
                                if (!hasCameraPermission) {
                                    permissionLauncher.launch(Manifest.permission.CAMERA)
                                    return@IconButton
                                }
                                captureError = null
                                imageCapture.takePicture(
                                    captureExecutor,
                                    object : ImageCapture.OnImageCapturedCallback() {
                                        override fun onCaptureSuccess(image: ImageProxy) {
                                            val bmp = imageProxyToOrientedBitmap(image)
                                            image.close()
                                            onCaptureBitmap(bmp)
                                        }

                                        override fun onError(exception: ImageCaptureException) {
                                            captureError = exception.message
                                        }
                                    }
                                )
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.White, CircleShape)
                        ) {
                            Icon(
                                Icons.Rounded.CameraAlt,
                                contentDescription = "Scan tire sidewall",
                                tint = Color.Black,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    FilledTonalIconButton(
                        onClick = onOpenSamples,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = Color(0xFF232730),
                            contentColor = Color(0xFFE6FF5C)
                        )
                    ) {
                        Icon(Icons.Rounded.Science, contentDescription = "Canonical test photos")
                    }
                    Text("Test ($sampleCount)", color = Color(0xFFB8C0CC), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

private fun imageProxyToOrientedBitmap(image: ImageProxy): Bitmap {
    val raw = image.toBitmap()
    val rotation = image.imageInfo.rotationDegrees
    if (rotation == 0) return raw
    val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
    return Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
}
