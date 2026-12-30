package dev.sidewall.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.sidewall.app.ai.ReaderEngine
import dev.sidewall.core.CanonicalFixture

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ValidationBenchSheet(
    fixtures: List<CanonicalFixture>,
    benchmarkRows: List<FixtureBenchmarkRow>,
    isBenchmarking: Boolean,
    selectedEngine: ReaderEngine,
    onSelectFixture: (CanonicalFixture) -> Unit,
    onRunAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val rowsById = benchmarkRows.associateBy { it.fixture.id }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Canonical Test Suite (${fixtures.size})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Real tire photos from easy print to faint black-on-black rubber + PSI traps.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(8.dp))
                Button(onClick = onRunAll, enabled = !isBenchmarking) {
                    if (isBenchmarking) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(4.dp))
                    Text("Run All")
                }
            }

            if (benchmarkRows.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                val passed = benchmarkRows.count { it.passed }
                val avgMs = benchmarkRows.map { it.latencyMs }.average().toLong()
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${selectedEngine.shortLabel} Scorecard: $passed / ${benchmarkRows.size} passed • avg ${avgMs}ms",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.heightIn(max = 420.dp)
            ) {
                items(fixtures, key = { it.id }) { fixture ->
                    val row = rowsById[fixture.id]
                    val expected = if (fixture.expectedIsoBsdMm != null) {
                        "${fixture.expectedIsoWidthMm}-${fixture.expectedIsoBsdMm}"
                    } else {
                        "No size"
                    }
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectFixture(fixture) }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                DifficultyBadge(fixture.difficulty)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Expected: $expected",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                if (row != null) {
                                    Icon(
                                        if (row.passed) Icons.Rounded.CheckCircle else Icons.Rounded.Error,
                                        contentDescription = null,
                                        tint = if (row.passed) SidewallTheme.palette.confirmedInk else MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(fixture.style, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "Visible: ${fixture.visibleText}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (row != null) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Got: ${row.actualIso ?: "No size"} (${row.latencyMs}ms) • \"${row.rawText}\"",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (row.passed) SidewallTheme.palette.confirmedInk else MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DifficultyBadge(difficulty: String) {
    val palette = SidewallTheme.palette
    val (bg, ink) = when (difficulty) {
        "EASY" -> palette.confirmedBg to palette.confirmedInk
        "MEDIUM" -> palette.cardSubtle to palette.ink
        "HARD" -> palette.cautionBg to palette.cautionInk
        "VERY_HARD" -> palette.errorBg to palette.onErrorBg
        else -> palette.cardSubtle to palette.inkMuted
    }
    Surface(shape = RoundedCornerShape(6.dp), color = bg) {
        Text(
            text = difficulty,
            color = ink,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
