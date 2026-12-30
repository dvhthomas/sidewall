package dev.sidewall.app.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import dev.sidewall.core.MeasurementSystem

/**
 * Compact Material 3 segmented unit switcher (French / Imperial / ISO) with ≥ 48dp touch targets.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeasurementSystemToggle(
    availableSystems: List<MeasurementSystem>,
    activeSystem: MeasurementSystem,
    onSelect: (MeasurementSystem) -> Unit,
    modifier: Modifier = Modifier
) {
    if (availableSystems.size <= 1) return
    SingleChoiceSegmentedButtonRow(
        modifier = modifier.fillMaxWidth()
    ) {
        availableSystems.forEachIndexed { index, system ->
            SegmentedButton(
                selected = system == activeSystem,
                onClick = { onSelect(system) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = availableSystems.size),
                icon = {},
                modifier = Modifier.semantics {
                    contentDescription = "Show size in ${system.displayName}"
                }
            ) {
                Text(
                    text = system.shortLabel,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
