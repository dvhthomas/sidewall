package dev.sidewall.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.sidewall.app.ai.EngineAvailability
import dev.sidewall.app.ai.EngineStatus
import dev.sidewall.app.ai.ReaderEngine

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EngineSettingsSheet(
    selectedEngine: ReaderEngine,
    statuses: List<EngineStatus>,
    downloadBanner: String?,
    isDownloadingGeminiNano: Boolean = false,
    onSelectEngine: (ReaderEngine) -> Unit,
    onDownloadGeminiNano: () -> Unit,
    onImportLiteRtModel: () -> Unit,
    onDismiss: () -> Unit
) {
    val statusByEngine = statuses.associateBy { it.engine }
    val geminiStatus = statusByEngine[ReaderEngine.GEMINI_NANO]
    val liteRtStatus = statusByEngine[ReaderEngine.LITERT_LM]
    val isGeminiDownloading = isDownloadingGeminiNano ||
        geminiStatus?.availability == EngineAvailability.DOWNLOADING

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                "On-Device AI Reader",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Choose which local AI engine reads your tire photos. Everything stays 100% offline on your phone — no cloud uploads.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Proactively recommend a stronger built-in on-device model when available on this phone
            when {
                isGeminiDownloading -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Downloading Gemini Nano",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Text(
                                text = downloadBanner ?: "Downloading Gemini Nano via Android AICore...",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Android AICore manages the download on-device (usually on Wi-Fi). You can keep using Sidewall while it finishes.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
                geminiStatus?.availability == EngineAvailability.AVAILABLE && selectedEngine != ReaderEngine.GEMINI_NANO -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Stronger AI built into your phone",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Your phone already has Gemini Nano on-device. It reads faint, muddy, or raised black-on-black tire markings more reliably than standard text scanning.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Button(onClick = { onSelectEngine(ReaderEngine.GEMINI_NANO) }) {
                                Text("Use Built-in Gemini Nano")
                            }
                        }
                    }
                }
                geminiStatus?.availability == EngineAvailability.DOWNLOADABLE -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Upgrade available for your Pixel",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Your phone supports built-in Gemini Nano via Android AICore. Enable it for sharper reading on worn or low-contrast sidewalls—still 100% offline.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Button(onClick = onDownloadGeminiNano) {
                                Text("Enable Gemini Nano")
                            }
                        }
                    }
                }
                liteRtStatus?.availability == EngineAvailability.AVAILABLE && selectedEngine == ReaderEngine.MLKIT_OCR -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Local Vision AI ready",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "You have a local LiteRT-LM model installed—use it for harder-to-read embossed sidewalls.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Button(onClick = { onSelectEngine(ReaderEngine.LITERT_LM) }) {
                                Text("Use LiteRT-LM")
                            }
                        }
                    }
                }
            }

            if (!isGeminiDownloading && !downloadBanner.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = downloadBanner,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            ReaderEngine.entries.forEach { engine ->
                val status = statusByEngine[engine]
                Card(
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectEngine(engine) }
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = selectedEngine == engine,
                                onClick = { onSelectEngine(engine) }
                            )
                            Spacer(Modifier.width(6.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(engine.label, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = status?.detail ?: "Automatically uses your phone's best local AI + instant OCR",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (engine == ReaderEngine.GEMINI_NANO && isGeminiDownloading) {
                            Spacer(Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = {},
                                enabled = false
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Downloading...")
                            }
                        } else if (engine == ReaderEngine.GEMINI_NANO &&
                            status?.availability == EngineAvailability.DOWNLOADABLE
                        ) {
                            Spacer(Modifier.height(6.dp))
                            OutlinedButton(onClick = onDownloadGeminiNano) {
                                Text("Download Gemini Nano via AICore")
                            }
                        }

                        if (engine == ReaderEngine.LITERT_LM) {
                            Spacer(Modifier.height(6.dp))
                            OutlinedButton(onClick = onImportLiteRtModel) {
                                Text("Import local .litertlm model file")
                            }
                        }
                    }
                }
            }
        }
    }
}
