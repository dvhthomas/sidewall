package dev.sidewall.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.sidewall.core.ValveType
import dev.sidewall.core.WheelSpecRecord

/**
 * Distinct visual identity for the three physical wheel components so riders
 * can tell tire, inner tube, and wheel rim numbers apart at a glance.
 */
internal enum class PartKind(
    val label: String,
    val icon: ImageVector
) {
    TIRE(label = "TIRE", icon = Icons.Rounded.RadioButtonChecked),
    INNER_TUBE(label = "INNER TUBE", icon = Icons.Rounded.ShoppingBag),
    WHEEL_RIM(label = "WHEEL RIM", icon = Icons.Rounded.Album);

    @Composable
    fun badgeContainerColor(): Color = when (this) {
        TIRE -> SidewallTheme.palette.tireBadgeBg
        INNER_TUBE -> SidewallTheme.palette.tubeBadgeBg
        WHEEL_RIM -> SidewallTheme.palette.rimBadgeBg
    }

    @Composable
    fun badgeContentColor(): Color = when (this) {
        TIRE -> SidewallTheme.palette.tireBadgeInk
        INNER_TUBE -> SidewallTheme.palette.tubeBadgeInk
        WHEEL_RIM -> SidewallTheme.palette.rimBadgeInk
    }

    @Composable
    fun cardContainerColor(): Color = MaterialTheme.colorScheme.surface
}

@Composable
internal fun PartBadge(
    kind: PartKind,
    modifier: Modifier = Modifier,
    text: String = kind.label
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = kind.badgeContainerColor(),
        contentColor = kind.badgeContentColor(),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = kind.icon,
                contentDescription = null,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * Horizontally and vertically aligned Tire / Valve / Rim pill row shared by
 * [GarageScreen] and [BikeDetailScreen]. Uses [Alignment.CenterVertically] on the
 * [FlowRow] so clickable valve pills (which expand to Material 3's 48dp touch target)
 * stay vertically centered with non-clickable [PartBadge] siblings.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WheelSpecBadgeRow(
    wheel: WheelSpecRecord,
    modifier: Modifier = Modifier,
    onEditValve: (() -> Unit)? = null,
    alwaysEditableValve: Boolean = false
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        wheel.etrtoCode?.let { code ->
            PartBadge(kind = PartKind.TIRE, text = "Tire $code")
        }
        val isUnknownValve = wheel.valveType == ValveType.UNKNOWN
        val friendlyValve = if (isUnknownValve) {
            "Set valve"
        } else {
            wheel.valveType.displayName.substringBefore(" (")
        }
        val interactiveValve = onEditValve != null && (alwaysEditableValve || isUnknownValve)
        if (interactiveValve) {
            Surface(
                onClick = onEditValve,
                shape = RoundedCornerShape(999.dp),
                color = if (isUnknownValve) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    PartKind.INNER_TUBE.badgeContainerColor()
                },
                border = if (isUnknownValve) {
                    BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
                } else {
                    null
                }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = friendlyValve,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isUnknownValve) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            PartKind.INNER_TUBE.badgeContentColor()
                        }
                    )
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = if (isUnknownValve) "Set valve type" else "Change valve type",
                        tint = if (isUnknownValve) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            PartKind.INNER_TUBE.badgeContentColor()
                        },
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        } else {
            PartBadge(
                kind = PartKind.INNER_TUBE,
                text = friendlyValve
            )
        }
        val rimText = if (wheel.innerRimWidthMm != null) {
            "Rim ${wheel.bsdMm}×${wheel.innerRimWidthMm}"
        } else {
            "Rim ${wheel.bsdMm} mm"
        }
        PartBadge(kind = PartKind.WHEEL_RIM, text = rimText)
    }
}

@Composable
internal fun PartSectionHeader(
    kind: PartKind,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PartBadge(kind = kind)
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
internal fun ExpandableDetailsToggle(
    label: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .clickable(onClick = onToggle)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = contentColor
        )
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
            contentDescription = if (expanded) "Hide $label" else "Show $label",
            tint = contentColor,
            modifier = Modifier.size(20.dp)
        )
    }
}
