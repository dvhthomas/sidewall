package dev.sidewall.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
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
    onSelectEngine: (ReaderEngine) -> Unit,
    onDownloadGeminiNano: () -> Unit,
    onImportLiteRtModel: () -> Unit,
    onDismiss: () -> Unit
) {
    val statusByEngine = statuses.associateBy { it.engine }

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
                "100% local on your Pixel — no cloud calls. All tire sizing & inner tube math runs deterministically in Kotlin.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            downloadBanner?.let { banner ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = banner,
                        style = MaterialTheme.typography.bodySmall,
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
                                    text = status?.detail ?: "Automatically combines Pixel Gemini Nano / LiteRT-LM with instant OCR",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (engine == ReaderEngine.GEMINI_NANO &&
                            status?.availability == EngineAvailability.DOWNLOADABLE
                        ) {
                            Spacer(Modifier.height(6.dp))
                            Button(onClick = onDownloadGeminiNano) {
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
