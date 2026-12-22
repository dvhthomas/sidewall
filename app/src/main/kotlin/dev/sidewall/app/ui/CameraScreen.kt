package dev.sidewall.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.SystemClock
import android.view.MotionEvent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.sidewall.app.ai.ReaderEngine
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong

@Composable
fun CameraScreen(
    selectedEngine: ReaderEngine,
    isScanning: Boolean,
    liveScanHint: LiveScanHint,
    errorMessage: String?,
    sampleCount: Int,
    bikeCount: Int,
    onCaptureBitmap: (Bitmap) -> Unit,
    onInspectLiveFrame: (Bitmap) -> Unit,
    onAcceptLiveLock: (String) -> Unit,
    onPickGallery: () -> Unit,
    onOpenSamples: () -> Unit,
    onOpenEngineSettings: () -> Unit,
    onOpenManualEntry: () -> Unit,
    onOpenGarage: () -> Unit,
    onOpenFieldGuide: () -> Unit,
    onDismissError: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    // Same insets the right rail applies to itself, so content beside it never slides under it.
    val railEndInsets = WindowInsets.navigationBars.union(WindowInsets.displayCutout)
        .only(WindowInsetsSides.End)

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
    var torchOn by rememberSaveable { mutableStateOf(false) }
    var zoomRatio by rememberSaveable { mutableFloatStateOf(0f) }
    var captureError by remember { mutableStateOf<String?>(null) }

    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }
    val captureExecutor = remember { Executors.newSingleThreadExecutor() }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val lastLiveTickMs = remember { AtomicLong(0L) }

    val imageAnalysis = remember {
        ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()
            .also { analysis ->
                analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                    try {
                        val now = SystemClock.elapsedRealtime()
                        if (now - lastLiveTickMs.get() >= 900L) {
                            lastLiveTickMs.set(now)
                            val bmp = imageProxyToOrientedBitmap(imageProxy)
                            onInspectLiveFrame(bmp)
                        }
                    } catch (_: Throwable) {
                        // Best-effort live viewfinder hint
                    } finally {
                        imageProxy.close()
                    }
                }
            }
    }

    val disposed = remember { java.util.concurrent.atomic.AtomicBoolean(false) }
    var cameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            // Stop frames and release the camera before the executors go away.
            disposed.set(true)
            imageAnalysis.clearAnalyzer()
            cameraProvider?.unbindAll()
            captureExecutor.shutdown()
            analysisExecutor.shutdown()
        }
    }

    val reticleColor = when (liveScanHint) {
        is LiveScanHint.SizeLocked -> Color(0xFF7CE89B)
        LiveScanHint.TextSpotted -> Color(0xFF7FD4FF)
        LiveScanHint.Idle -> Color(0xFFE6FF5C)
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
                        cameraProvider = provider
                        if (disposed.get()) return@addListener
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        runCatching {
                            provider.unbindAll()
                            camera = provider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                preview,
                                imageCapture,
                                imageAnalysis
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

            // Sidewall alignment strip overlay (lights up blue on text, green on size lock)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val guideW = if (isLandscape) size.width * 0.72f else size.width * 0.90f
                val guideH = if (isLandscape) size.height * 0.36f else size.height * 0.24f
                val left = if (isLandscape) size.width * 0.06f else (size.width - guideW) / 2f
                val top = (size.height - guideH) / 2f

                drawRect(Color(0x66000000), topLeft = Offset.Zero, size = Size(size.width, top))
                drawRect(
                    Color(0x66000000),
                    topLeft = Offset(0f, top + guideH),
                    size = Size(size.width, size.height - (top + guideH))
                )
                drawRoundRect(
                    color = reticleColor,
                    topLeft = Offset(left, top),
                    size = Size(guideW, guideH),
                    cornerRadius = CornerRadius(24f, 24f),
                    style = Stroke(width = 3.dp.toPx())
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

        // Re-apply saved torch/zoom after rotation rebinds camera
        LaunchedEffect(camera, torchOn, zoomRatio) {
            camera?.cameraControl?.enableTorch(torchOn)
            camera?.cameraControl?.setLinearZoom(zoomRatio)
        }

        val onTakePhoto: () -> Unit = {
            if (!hasCameraPermission) {
                permissionLauncher.launch(Manifest.permission.CAMERA)
            } else {
                captureError = null
                onDismissError()
                imageCapture.takePicture(
                    captureExecutor,
                    object : ImageCapture.OnImageCapturedCallback() {
                        override fun onCaptureSuccess(image: ImageProxy) {
                            val bmp = try {
                                imageProxyToOrientedBitmap(image)
                            } finally {
                                image.close()
                            }
                            onCaptureBitmap(bmp)
                        }

                        override fun onError(exception: ImageCaptureException) {
                            captureError = exception.message
                        }
                    }
                )
            }
        }

        // Clean, non-overflowing top bar: My Bikes + labeled "Where to look?" + compact tools
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .then(if (isLandscape) Modifier.displayCutoutPadding() else Modifier)
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .then(if (isLandscape) Modifier.windowInsetsPadding(railEndInsets).padding(end = RAIL_WIDTH) else Modifier),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Surface(
                        onClick = onOpenGarage,
                        modifier = Modifier.heightIn(min = 48.dp),
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0xCC181A1F)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.DirectionsBike,
                                contentDescription = null,
                                tint = Color(0xFF7FD4FF),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = if (bikeCount > 0) "Bikes ($bikeCount)" else "My Bikes",
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilledTonalIconButton(
                        onClick = onOpenEngineSettings,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = Color(0xCC181A1F),
                            contentColor = Color(0xFFE6FF5C)
                        )
                    ) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = "AI Engine (${selectedEngine.shortLabel})"
                        )
                    }

                    FilledTonalIconButton(
                        onClick = onOpenManualEntry,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = Color(0xCC181A1F),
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
                            containerColor = if (torchOn) Color(0xFFE6FF5C) else Color(0xCC181A1F),
                            contentColor = if (torchOn) Color.Black else Color.White
                        )
                    ) {
                        Icon(
                            if (torchOn) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                            contentDescription = if (torchOn) "Turn off flashlight" else "Turn on flashlight"
                        )
                    }
                }
            }

            // Row 2: its own row so the label never truncates on narrow screens / large fonts
            Surface(
                onClick = onOpenFieldGuide,
                modifier = Modifier.heightIn(min = 48.dp),
                shape = RoundedCornerShape(20.dp),
                color = Color(0xCC181A1F)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.HelpOutline,
                        contentDescription = null,
                        tint = Color(0xFFE6FF5C),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "Where to look?",
                        color = Color(0xFFE6FF5C),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Live viewfinder feedback pill (card/ID scanner style)
            if (hasCameraPermission) {
                when (liveScanHint) {
                    is LiveScanHint.SizeLocked -> {
                        Surface(
                            onClick = { onAcceptLiveLock(liveScanHint.rawText) },
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xEE1B3A24),
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .heightIn(min = 48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF7CE89B),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Spotted ${liveScanHint.displayLabel} — tap to open or snap photo",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    LiveScanHint.TextSpotted -> {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xDD173142),
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text(
                                text = "Text spotted — hold steady or spin wheel slightly",
                                color = Color(0xFFD2F0FF),
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    LiveScanHint.Idle -> Unit
                }
            }

            // Visible error banner if gallery/scan failed
            val visibleError = errorMessage ?: captureError
            if (visibleError != null) {
                Surface(
                    onClick = {
                        captureError = null
                        onDismissError()
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xEE4A1D1D),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text(
                        text = "$visibleError (tap to dismiss)",
                        color = Color(0xFFFFB4AB),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        if (isLandscape) {
            // Compact bottom-left bar: raking-light tip + zoom (the rail only fits the buttons).
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .windowInsetsPadding(railEndInsets)
                    .padding(end = RAIL_WIDTH)
                    .background(Color(0xCC0E1014))
                    .navigationBarsPadding()
                    .displayCutoutPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = cameraTip(torchOn),
                    color = Color(0xFFE0E4EC),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (hasCameraPermission) {
                    ZoomRow(zoomRatio) { value ->
                        zoomRatio = value
                        camera?.cameraControl?.setLinearZoom(value)
                    }
                }
            }

            // Background and insets sit OUTSIDE the fixed-width inner column so the shutter is never clipped.
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .background(Color(0xCC0E1014))
                    .navigationBarsPadding()
                    .displayCutoutPadding()
            ) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(RAIL_WIDTH)
                    .padding(vertical = 16.dp, horizontal = 8.dp),
                verticalArrangement = Arrangement.SpaceEvenly,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    FilledTonalIconButton(
                        onClick = onPickGallery,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = Color(0xFF232730),
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = "Pick photo from gallery")
                    }
                    Text("Gallery", color = Color(0xFFB8C0CC), style = MaterialTheme.typography.labelSmall)
                }

                ShutterButton(isScanning = isScanning, onClick = onTakePhoto)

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
        } else {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color(0xCC0E1014))
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = cameraTip(torchOn),
                    color = Color(0xFFE0E4EC),
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center
                )

                if (hasCameraPermission) {
                    ZoomRow(zoomRatio) { value ->
                        zoomRatio = value
                        camera?.cameraControl?.setLinearZoom(value)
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
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = "Pick photo from gallery")
                        }
                        Text("Gallery", color = Color(0xFFB8C0CC), style = MaterialTheme.typography.labelSmall)
                    }

                    ShutterButton(isScanning = isScanning, onClick = onTakePhoto)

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
}

private fun cameraTip(torchOn: Boolean): String =
    if (torchOn) {
        "Tilt phone slightly so light rakes sideways across raised black lettering."
    } else {
        "Hold near tire text inside the yellow box • Tap to focus • Turn on flash for dark rubber."
    }

private val RAIL_WIDTH = 96.dp

@Composable
private fun ZoomRow(zoomRatio: Float, onZoomChange: (Float) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("1×", color = Color.White, style = MaterialTheme.typography.labelSmall)
        Slider(
            value = zoomRatio,
            onValueChange = onZoomChange,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp)
                .semantics { contentDescription = "Camera zoom" }
        )
        Text("Zoom", color = Color.White, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun ShutterButton(isScanning: Boolean, onClick: () -> Unit) {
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
                onClick = onClick,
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
}

private fun imageProxyToOrientedBitmap(image: ImageProxy): Bitmap {
    val raw = image.toBitmap()
    val rotation = image.imageInfo.rotationDegrees
    if (rotation == 0) return raw
    val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
    val rotated = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
    if (rotated !== raw) raw.recycle()
    return rotated
}
