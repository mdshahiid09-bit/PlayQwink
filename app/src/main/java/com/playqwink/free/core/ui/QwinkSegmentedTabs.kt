package com.playqwink.free.core.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.playqwink.free.core.designsystem.Motion
import com.playqwink.free.core.designsystem.QwinkShapes
import com.playqwink.free.core.designsystem.QwinkTheme

@Composable
fun QwinkSegmentedTabs(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    scrollable: Boolean = false
) {
    val colors = QwinkTheme.colors
    val rowModifier = if (scrollable) {
        modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
    } else {
        modifier.fillMaxWidth()
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = rowModifier
            .clip(QwinkShapes.Pill)
            .background(colors.surfaceVariant)
            .padding(4.dp)
    ) {
        tabs.forEachIndexed { index, title ->
            val selected = index == selectedIndex
            val bg by animateColorAsState(
                targetValue = if (selected) colors.primary else colors.surfaceVariant,
                animationSpec = Motion.standardTween(),
                label = "segBg"
            )
            val fg by animateColorAsState(
                targetValue = if (selected) colors.onPrimary else colors.textSecondary,
                animationSpec = Motion.standardTween(),
                label = "segFg"
            )
            val itemMod = if (scrollable) Modifier else Modifier.weight(1f)
            Box(
                contentAlignment = Alignment.Center,
                modifier = itemMod
                    .height(40.dp)
                    .clip(QwinkShapes.Pill)
                    .background(bg)
                    .clickable { onSelect(index) }
                    .padding(horizontal = 14.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = fg,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
