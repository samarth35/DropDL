package com.samarth.dropdl.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
fun SectionLabel(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = DropDLMuted
) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = color,
        modifier = modifier
    )
}

@Composable
fun HairlineDivider(
    modifier: Modifier = Modifier,
    color: Color = DropDLLine
) {
    HorizontalDivider(
        modifier = modifier,
        thickness = 1.dp,
        color = color
    )
}

@Composable
fun <T> SegmentedRow(
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    darkSurface: Boolean = false
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            val bg = when {
                darkSurface && isSelected -> DropDLCoral
                darkSurface -> DropDLInk
                isSelected -> DropDLInk
                else -> DropDLPaper
            }
            val fg = when {
                darkSurface -> Color.White
                isSelected -> Color.White
                else -> DropDLInk
            }
            val borderColor = when {
                darkSurface && isSelected -> DropDLCoral
                darkSurface -> DropDLInkLine
                isSelected -> DropDLInk
                else -> DropDLLine
            }
            Surface(
                onClick = { onSelect(option) },
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp),
                shape = RoundedCornerShape(10.dp),
                color = bg,
                border = BorderStroke(1.dp, borderColor)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = labelOf(option),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> PillSelectorRow(
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    darkSurface: Boolean = false
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            val bg = when {
                darkSurface && isSelected -> DropDLCoral
                darkSurface -> DropDLInkElevated
                isSelected -> DropDLInk
                else -> DropDLCloud
            }
            val fg = when {
                darkSurface && isSelected -> Color.White
                darkSurface -> DropDLMutedLight
                isSelected -> Color.White
                else -> DropDLInk
            }
            val border = when {
                darkSurface && isSelected -> BorderStroke(1.dp, DropDLCoral)
                darkSurface -> BorderStroke(1.dp, DropDLInkLine)
                else -> null
            }
            Surface(
                onClick = { onSelect(option) },
                modifier = Modifier.height(36.dp),
                shape = RoundedCornerShape(9.dp),
                color = bg,
                border = border
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 13.dp)
                ) {
                    Text(
                        text = labelOf(option),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        color = fg,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun CleanToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = DropDLInk
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = DropDLMuted
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = DropDLBlue,
                uncheckedThumbColor = DropDLMuted,
                uncheckedTrackColor = DropDLPaper,
                uncheckedBorderColor = DropDLLine
            )
        )
    }
}
