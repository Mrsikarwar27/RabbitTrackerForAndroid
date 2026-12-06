package com.example.rabbittracker.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.rabbittracker.ui.theme.LocalRabbitColors
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import kotlin.math.roundToInt
import kotlin.ranges.coerceAtLeast

/**
 * A permanent frosted-glass droplet back button.
 *
 * - Uses the app-wide [Backdrop] (provided by MainActivity via [LocalAppBackdrop])
 *   so the blurred content behind the button is ALWAYS sampled from the screen.
 * - Blur radius is 16.dp (double the bottom nav bar's 8.dp) for a strong,
 *   heavily-frosted look that never goes flat.
 * - Lens effect bends the blurred content at the circle's edges.
 * - A bright rim highlight catches the edge; a soft top highlight simulates
 *   light catching a droplet.
 * - A subtle shadow lifts the button off the screen.
 * - The arrow icon sits on top of the glass and stays sharp at all times.
 * - If the backdrop has no content for a frame, the glass tint + rim remain
 *   so the button never renders as a plain flat circle.
 */
@Composable
fun GlassBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    backdrop: Backdrop? = null
) {
    val tokens = LocalRabbitColors.current

    val isDark = tokens.isDark
    val glassSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val lensSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    // Glass tint: 40% surface wash over the sampled backdrop (same as bottom bar).
    // This is drawn *inside* the backdrop effects via onDrawSurface, so it
    // remains visible even when the backdrop returns nothing for a frame.
    val glassTint = tokens.glassTint

    // Button size — a comfortable touch target.
    val BUTTON_SIZE = 44.dp

    // The backdrop is sampled at 1/3 resolution for performance (same as bar).
    val SAMPLING_SCALE = 0.33f

    // Stronger blur than the bottom nav bar (8.dp) — at least double.
    val BLUR_RADIUS_DP = 16.dp

    // Lens parameters tuned for a small circular droplet.
    val LENS_REFRACTION_HEIGHT_DP = 12.dp
    val LENS_REFRACTION_AMOUNT_DP = 12.dp

    val sampledBackdrop = if (backdrop != null) rememberSampledBackdrop(backdrop, SAMPLING_SCALE) else null

    Box(
        modifier = modifier
            .size(BUTTON_SIZE)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        if (glassSupported && sampledBackdrop != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBackdrop(
                        backdrop = sampledBackdrop,
                        shape = { CircleShape },
                        effects = {
                            // Saturate the blurred content slightly for richer frosted look.
                            colorControls(saturation = 1.5f)
                            // Strong blur — double the bottom bar's radius.
                            blur(BLUR_RADIUS_DP.toPx())
                            // Lens bend at the edges for a true droplet look.
                            if (lensSupported) {
                                lens(
                                    refractionHeight = LENS_REFRACTION_HEIGHT_DP.toPx(),
                                    refractionAmount = LENS_REFRACTION_AMOUNT_DP.toPx(),
                                    depthEffect = true,
                                    chromaticAberration = true
                                )
                            }
                        },
                        // Bright rim highlight around the edge + soft top catch.
                        highlight = { Highlight.Default },
                        // Subtle shadow under the droplet so it feels raised.
                        shadow = { Shadow.Default },
                        // The tint is drawn *inside* the glass layer so it never
                        // disappears even if backdrop sampling returns nothing.
                        onDrawSurface = { drawRect(glassTint) }
                    )
            ) {
                // Arrow icon on top of the glass, always sharp.
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        } else {
            // Fallback for older API levels: semi-transparent surface with shadow.
            // This is a best-effort approximation; the real glass requires API 31+.
            val fallbackTint = if (isDark)
                Color(0xFF1E1B18).copy(alpha = 0.88f)
            else
                Color(0xFFF8F3ED).copy(alpha = 0.88f)
            val fallbackBorder = if (isDark)
                Color.White.copy(alpha = 0.18f)
            else
                Color.White.copy(alpha = 0.35f)

            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .shadow(
                        elevation = 8.dp,
                        shape = CircleShape,
                        ambientColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                        spotColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                    ),
                shape = CircleShape,
                color = fallbackTint,
                border = androidx.compose.foundation.BorderStroke(1.dp, fallbackBorder)
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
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
        GlassButtonSampledBackdrop(source, samplingScale, layer)
    }
}

private class GlassButtonSampledBackdrop(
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
            this.scale(samplingScale, samplingScale, pivot = Offset.Zero) {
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
