package com.example.rabbittracker.ui.components

import android.os.Build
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddCircle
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
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.rabbittracker.ui.theme.LocalRabbitColors
import com.example.rabbittracker.ui.theme.Spacing
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * The app content the glass bar samples. The layer is recorded by the content
 * container in MainActivity and read here, so the bar and the page share one
 * backdrop instance rather than each owning a copy.
 */
val LocalAppBackdrop = staticCompositionLocalOf<Backdrop?> { null }

/** Fraction of the bar's pixels the liquid-glass backdrop is sampled at. */
private const val BACKDROP_SAMPLING_SCALE = 0.33f

/** The reference bar's inset from its own glass edge. */
private val PILL_INSET = 4.dp

/** Travel spring, expressed as the library's stiffness and physical damping. */
private const val TRAVEL_STIFFNESS = 280f
private const val TRAVEL_DAMPING = 31.4f

/** The travel spring's damping ratio, derived from its damping coefficient. */
private val TRAVEL_DAMPING_RATIO =
    (TRAVEL_DAMPING / (2f * sqrt(TRAVEL_STIFFNESS))).coerceIn(0f, 1f)

/** The most the selection pill may stretch while it travels. */
private const val MAX_TRAVEL_STRETCH = 0.12f

/** How much of the stretch is taken back out of the pill's height. */
private const val TRAVEL_SQUASH = 0.5f

@Composable
fun GlassBottomBar(
    currentRoute: String,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val items = listOf(
        Screen.Today,
        Screen.Habits,
        Screen.Statistics,
        Screen.Settings
    )

    val backdrop = LocalAppBackdrop.current
    val tokens = LocalRabbitColors.current

    val isDark = tokens.isDark
    val glassSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val lensSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    // The glass tint: a 40% surface wash over the sampled backdrop. The dark
    // base is #121212; the light one is #FAFAFA, as in the reference material.
    val glassTint = tokens.glassTint
    val fallbackTint =
        if (isDark) Color(0xFF121212).copy(alpha = 0.88f)
        else Color(0xFFFAFAFA).copy(alpha = 0.88f)
    val fallbackBorder =
        if (isDark) Color.White.copy(alpha = 0.18f)
        else Color.White.copy(alpha = 0.35f)

    val textColor = tokens.navSelectedContent
    val unselectedTextColor = tokens.navUnselectedContent
    
    // A raised white lift in both themes: faint on the dark glass, brighter in
    // light theme. It is never a dark scrim pressed into the bar.
    val indicatorColor = tokens.navDrop
    val indicatorShape = remember { RoundedCornerShape(percent = 50) }

    val tabCount = items.size
    val gap = 6.dp

    // The centre "+" occupies its own cell between the tabs.
    val plusIndex = (tabCount + 1) / 2
    val cellCount = tabCount + 1

    val onAddRoute = currentRoute.startsWith("create_habit")
    val selectedCell = when {
        onAddRoute -> plusIndex
        else -> {
            val idx = items.indexOfFirst { it.route == currentRoute }
            if (idx < 0) 0 else if (idx < plusIndex) idx else idx + 1
        }
    }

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
            return@LaunchedEffect
        }
        if (abs(indicatorOffset.value - target) < 0.5f) {
            // Re-layout, not a tab change: keep the pill exactly where it is.
            indicatorOffset.snapTo(target)
            return@LaunchedEffect
        }

        indicatorOffset.animateTo(
            targetValue = target,
            animationSpec = spring(
                dampingRatio = TRAVEL_DAMPING_RATIO,
                stiffness = TRAVEL_STIFFNESS
            )
        )
    }

    val tabWidth = with(density) { tabWidthPx.toDp() }
    val tabHeight = with(density) { rowSize.height.toDp() }

    val sampledBackdrop = if (backdrop != null) rememberSampledBackdrop(backdrop, BACKDROP_SAMPLING_SCALE) else null

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.bottomBarGutter)
            .padding(bottom = floatingBarBottomGap())
    ) {
        val haptic = LocalHapticFeedback.current

        val barContent: @Composable () -> Unit = {
            // The tab cells and their selection drop share the same 4dp inset
            // from the glass, so the drop covers a whole cell edge to edge.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(PILL_INSET),
            ) {
                // Background layer: one full-tab indicator pill behind the tab Row.
                Box(modifier = Modifier.matchParentSize()) {
                    if (selectedCell >= 0 && tabWidthPx > 0f && rowSize.height > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .width(tabWidth)
                                .height(tabHeight)
                                .graphicsLayer {
                                    translationX = indicatorOffset.value
                                    val lag =
                                        if (cellStepPx > 0f) {
                                            (
                                                abs(
                                                    selectedCell.coerceAtLeast(0) * cellStepPx -
                                                        indicatorOffset.value
                                                ) / cellStepPx
                                            ).coerceIn(0f, 1f)
                                        } else {
                                            0f
                                        }
                                    val stretch = lag * MAX_TRAVEL_STRETCH
                                    scaleX = 1f + stretch
                                    scaleY = 1f - stretch * TRAVEL_SQUASH
                                }
                                .then(
                                    if (!isDark) {
                                        Modifier.shadow(
                                            elevation = 10.dp,
                                            shape = indicatorShape,
                                            clip = false,
                                            ambientColor = tokens.navDropShadow,
                                            spotColor = tokens.navDropShadow
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .clip(indicatorShape)
                                .background(indicatorColor)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { rowSize = it },
                    horizontalArrangement = Arrangement.spacedBy(gap),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    (0 until cellCount).forEach { cell ->
                        if (cell == plusIndex) {
                            val plusSelected = onAddRoute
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

                            val iconTint = if (plusSelected) textColor else unselectedTextColor

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .scale(scale)
                                    .clip(indicatorShape)
                                    .clickable(
                                        interactionSource = interactionSource,
                                        indication = null
                                    ) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onNavigate("create_habit")
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Add habit",
                                    tint = iconTint,
                                    modifier = Modifier.size(28.dp)
                                )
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

                            val iconTint = if (selected) textColor else unselectedTextColor

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .scale(scale)
                                    .clip(indicatorShape)
                                    .clickable(
                                        interactionSource = interactionSource,
                                        indication = null
                                    ) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onNavigate(item.route)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = item.label,
                                        tint = iconTint,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = iconTint
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (glassSupported && sampledBackdrop != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(Spacing.bottomBarHeight)
                    .drawBackdrop(
                        backdrop = sampledBackdrop,
                        shape = { indicatorShape },
                        effects = {
                            colorControls(saturation = 1.5f)
                            blur(8.dp.toPx())
                            if (lensSupported) {
                                lens(
                                    refractionHeight = 24.dp.toPx(),
                                    refractionAmount = 24.dp.toPx(),
                                    depthEffect = true,
                                    chromaticAberration = true
                                )
                            }
                        },
                        highlight = { Highlight.Default },
                        shadow = { Shadow.Default },
                        onDrawSurface = { drawRect(glassTint) }
                    )
            ) {
                barContent()
            }
        } else {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(Spacing.bottomBarHeight)
                    .shadow(
                        elevation = 16.dp,
                        shape = indicatorShape,
                        ambientColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                        spotColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                    ),
                shape = indicatorShape,
                color = fallbackTint,
                border = BorderStroke(1.dp, fallbackBorder),
                tonalElevation = 8.dp
            ) {
                barContent()
            }
        }
    }
}

/**
 * Samples [source] into a [samplingScale]-sized layer and draws that layer back
 * over the full surface. The published backdrop API does not expose a
 * resolution knob, so the downsample is done here; the glass still applies its
 * effects to the composited surface.
 */
@Composable
private fun rememberSampledBackdrop(
    source: Backdrop,
    samplingScale: Float
): Backdrop {
    val layer = rememberGraphicsLayer()
    return remember(source, samplingScale, layer) {
        SampledBackdrop(source, samplingScale, layer)
    }
}

private class SampledBackdrop(
    private val source: Backdrop,
    private val samplingScale: Float,
    private val layer: GraphicsLayer
) : Backdrop {

    override val isCoordinatesDependent: Boolean
        get() = source.isCoordinatesDependent

    override fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?
    ) {
        if (size.width <= 0f || size.height <= 0f) return

        val recordedSize = IntSize(
            (size.width * samplingScale).roundToInt().coerceAtLeast(1),
            (size.height * samplingScale).roundToInt().coerceAtLeast(1)
        )
        layer.record(density, layoutDirection, recordedSize) {
            scale(samplingScale, samplingScale, pivot = Offset.Zero) {
                with(source) {
                    drawBackdrop(density, coordinates, layerBlock)
                }
            }
        }
        layer.scaleX = 1f / samplingScale
        layer.scaleY = 1f / samplingScale
        layer.pivotOffset = Offset.Zero
        layer.topLeft = IntOffset.Zero
        drawLayer(layer)
    }
}
