package com.example.rabbittracker.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.rabbittracker.ui.theme.Spacing
import kotlin.math.abs

@Composable
fun GlassBottomBar(
    currentRoute: String,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val items = listOf(
        Screen.Today,
        Screen.Habits,
        Screen.Statistics
    )

    val isDark = MaterialTheme.colorScheme.background.red < 0.5f
    val surfaceTint = if (isDark) Color(0xFF1E1B18).copy(alpha = 0.88f) else Color(0xFFF8F3ED).copy(alpha = 0.88f)
    val borderColor = if (isDark) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.35f)
    val textColor = if (isDark) Color.White else Color.Black
    val indicatorColor = if (isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.5f)
    val indicatorShape = RoundedCornerShape(percent = 50)

    val selectedIndex = items.indexOfFirst { it.route == currentRoute }
    val tabCount = items.size
    val gap = 6.dp

    // The centre "+" occupies its own cell between the tabs.
    val plusIndex = (tabCount + 1) / 2
    val cellCount = tabCount + 1
    val selectedCell = if (selectedIndex < plusIndex) selectedIndex else selectedIndex + 1

    val density = LocalDensity.current
    val gapPx = with(density) { gap.toPx() }

    var rowSize by remember { mutableStateOf(IntSize.Zero) }
    val rowWidth = rowSize.width.toFloat()
    val tabWidthPx = if (rowWidth > 0f) (rowWidth - gapPx * (cellCount - 1)) / cellCount else 0f
    val cellStepPx = if (rowWidth > 0f) (rowWidth + gapPx) / cellCount else 0f

    val indicatorOffset = remember { Animatable(0f) }
    var positioned by remember { mutableStateOf(false) }
    LaunchedEffect(cellStepPx, selectedCell) {
        if (cellStepPx <= 0f) return@LaunchedEffect
        val target = selectedCell.coerceAtLeast(0) * cellStepPx
        if (!positioned) {
            indicatorOffset.snapTo(target)
            positioned = true
        } else {
            indicatorOffset.animateTo(
                targetValue = target,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 320f)
            )
        }
    }

    val lag = if (cellStepPx > 0f) {
        val target = selectedCell.coerceAtLeast(0) * cellStepPx
        (abs(target - indicatorOffset.value) / cellStepPx).coerceIn(0f, 1f)
    } else {
        0f
    }

    val tabWidth = with(density) { tabWidthPx.toDp() }
    val tabHeight = with(density) { rowSize.height.toDp() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.bottomBarGutter)
            .padding(bottom = floatingBarBottomGap())
    ) {
        val haptic = LocalHapticFeedback.current

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 16.dp,
                    shape = indicatorShape,
                    ambientColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                    spotColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                ),
            shape = indicatorShape,
            color = surfaceTint,
            border = BorderStroke(1.dp, borderColor),
            tonalElevation = 8.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                // Background layer: one full-tab indicator pill behind the tab Row.
                Box(modifier = Modifier.matchParentSize()) {
                    if (selectedIndex >= 0 && tabWidthPx > 0f && rowSize.height > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .width(tabWidth)
                                .height(tabHeight)
                                .graphicsLayer {
                                    translationX = indicatorOffset.value
                                    transformOrigin = TransformOrigin.Center
                                    scaleX = 1f + lag * 0.16f
                                    scaleY = 1f - lag * 0.16f * 0.5f
                                }
                                .clip(indicatorShape)
                                .background(indicatorColor)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onSizeChanged { rowSize = it },
                    horizontalArrangement = Arrangement.spacedBy(gap),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    (0 until cellCount).forEach { cell ->
                        if (cell == plusIndex) {
                            val interactionSource = remember { MutableInteractionSource() }
                            val isPressed by interactionSource.collectIsPressedAsState()
                            val scale by animateFloatAsState(
                                targetValue = if (isPressed) 0.92f else 1f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessLow
                                ),
                                label = "plus_scale"
                            )

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .scale(scale)
                                    .clip(indicatorShape)
                                    .clickable(
                                        interactionSource = interactionSource,
                                        indication = null
                                    ) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onNavigate("create_habit")
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "Add habit",
                                        tint = textColor,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Add",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = textColor
                                    )
                                }
                            }
                        } else {
                            val item = items[if (cell < plusIndex) cell else cell - 1]
                            val selected = currentRoute == item.route
                            val interactionSource = remember { MutableInteractionSource() }
                            val isPressed by interactionSource.collectIsPressedAsState()
                            val scale by animateFloatAsState(
                                targetValue = if (isPressed) 0.92f else 1f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessLow
                                ),
                                label = "tab_scale"
                            )

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .scale(scale)
                                    .clip(indicatorShape)
                                    .clickable(
                                        interactionSource = interactionSource,
                                        indication = null
                                    ) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onNavigate(item.route)
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = item.label,
                                        tint = textColor,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = textColor
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
