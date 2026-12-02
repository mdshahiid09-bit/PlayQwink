package com.playqwink.free.core.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.playqwink.free.core.designsystem.Motion
import com.playqwink.free.core.designsystem.QwinkTheme

data class QwinkNavTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val isCenterPrimary: Boolean = false
)

@Composable
fun QwinkBottomBar(
    tabs: List<QwinkNavTab>,
    selectedRoute: String,
    onSelect: (String) -> Unit
) {
    val colors = QwinkTheme.colors
    val centerTab = tabs.firstOrNull { it.isCenterPrimary }

    Box(
        modifier = Modifier.fillMaxWidth()
    ) {
        Surface(
            color = colors.surface,
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(top = 16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .height(64.dp)
                    .padding(horizontal = 8.dp)
            ) {
                tabs.forEach { tab ->
                    val selected = tab.route == selectedRoute
                    if (tab.isCenterPrimary) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom,
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .padding(bottom = 4.dp)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { onSelect(tab.route) }
                                )
                        ) {
                            Spacer(Modifier.height(26.dp))
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) colors.primary else colors.textSecondary,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        val tint by animateColorAsState(
                            targetValue = if (selected) colors.primary else colors.textSecondary,
                            label = "tabTint"
                        )
                        val scale by animateFloatAsState(
                            targetValue = if (selected) 1.12f else 1f,
                            animationSpec = Motion.bouncySpring(),
                            label = "tabScale"
                        )
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { onSelect(tab.route) }
                                )
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = tint,
                                modifier = Modifier
                                    .size(23.dp)
                                    .scale(scale)
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = tint,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        if (centerTab != null) {
            val selected = centerTab.route == selectedRoute
            val scale by animateFloatAsState(
                targetValue = if (selected) 1.08f else 1f,
                animationSpec = Motion.bouncySpring(),
                label = "centerScale"
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .size(54.dp)
                    .scale(scale)
                    .shadow(10.dp, CircleShape)
                    .clip(CircleShape)
                    .background(colors.primary)
                    .border(3.dp, colors.surface, CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onSelect(centerTab.route) }
                    )
            ) {
                Icon(
                    imageVector = centerTab.icon,
                    contentDescription = centerTab.label,
                    tint = colors.onPrimary,
                    modifier = Modifier.size(25.dp)
                )
            }
        }
    }
}
