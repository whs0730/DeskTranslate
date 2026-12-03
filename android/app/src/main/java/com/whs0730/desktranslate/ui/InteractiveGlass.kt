package com.whs0730.desktranslate.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.util.lerp
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tanh
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Interactive Liquid Glass touch controller following WWDC 2025 physics:
 * - Observe-only pointer inspection (never consumes clicks from inner controls)
 * - Spring-driven press expansion, tanh rubber-band drag translation, and directional stretch
 * - Two-layer luminous touch bloom (overall lift + finger-tracking radial spotlight)
 */
@Stable
class InteractiveGlassController(
    private val scope: CoroutineScope,
    private val reducedMotion: Boolean,
) {
    private val pressAnim = Animatable(0f)
    private val offsetAnim = Animatable(Offset.Zero, Offset.VectorConverter)
    private var touchPoint: Offset = Offset.Unspecified

    val pressProgress: Float
        get() = pressAnim.value

    val dragOffset: Offset
        get() = offsetAnim.value

    val gestureModifier: Modifier = Modifier.pointerInput(this) {
        awaitEachGesture {
            val down = awaitFirstDown(
                requireUnconsumed = false,
                pass = PointerEventPass.Initial,
            )
            val startPos = down.position
            touchPoint = startPos
            scope.launch {
                pressAnim.animateTo(1f, spring(dampingRatio = 1f, stiffness = 1000f, visibilityThreshold = 0.001f))
            }
            scope.launch {
                offsetAnim.snapTo(Offset.Zero)
            }

            try {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed || change.isConsumed) break
                    touchPoint = change.position
                    if (!reducedMotion) {
                        val delta = change.position - startPos
                        scope.launch {
                            offsetAnim.animateTo(
                                targetValue = delta,
                                animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f),
                            )
                        }
                    }
                }
            } finally {
                scope.launch {
                    pressAnim.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = 360f, visibilityThreshold = 0.001f))
                }
                scope.launch {
                    offsetAnim.animateTo(Offset.Zero, spring(dampingRatio = 0.55f, stiffness = 320f))
                }
            }
        }
    }

    val highlightModifier: Modifier = Modifier.drawWithContent {
        drawContent()
        val progress = pressAnim.value
        if (progress <= 0.002f) return@drawWithContent

        drawRect(
            color = Color.White.copy(alpha = 0.09f * progress),
            blendMode = BlendMode.Plus,
        )

        val center = if (touchPoint != Offset.Unspecified) {
            touchPoint
        } else {
            Offset(size.width * 0.5f, size.height * 0.5f)
        }
        val radius = (size.minDimension * 1.45f).coerceAtLeast(1f)
        drawRect(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to Color.White.copy(alpha = 0.22f * progress),
                    0.55f to Color.White.copy(alpha = 0.07f * progress),
                    1.0f to Color.Transparent,
                ),
                center = center,
                radius = radius,
            ),
            blendMode = BlendMode.Plus,
        )
    }

    /**
     * Applies elastic Liquid Glass press expansion and directional surface tension
     * inside [GraphicsLayerScope] without allocating objects per frame.
     */
    fun applyLiquidDeformation(
        scope: GraphicsLayerScope,
        maxExpandPx: Float,
    ) {
        val progress = pressAnim.value
        if (progress <= 0.0005f) return

        val width = scope.size.width
        val height = scope.size.height
        if (width <= 1f || height <= 1f) return

        if (reducedMotion) {
            val subtleScale = lerp(1f, 0.985f, progress)
            scope.scaleX = subtleScale
            scope.scaleY = subtleScale
            return
        }

        val expandRatio = (maxExpandPx / height).coerceAtMost(0.10f)
        val baseScale = lerp(1f, 1f + expandRatio, progress)

        val offset = offsetAnim.value
        val maxOffset = scope.size.minDimension.coerceAtLeast(1f)
        val initialSlope = 0.055f
        scope.translationX = maxOffset * tanh(initialSlope * offset.x / maxOffset)
        scope.translationY = maxOffset * tanh(initialSlope * offset.y / maxOffset)

        val maxDimension = scope.size.maxDimension.coerceAtLeast(1f)
        val angle = atan2(offset.y, offset.x)
        val stretchX = expandRatio * abs(cos(angle) * offset.x / maxDimension) * (width / height).coerceAtMost(1f)
        val stretchY = expandRatio * abs(sin(angle) * offset.y / maxDimension) * (height / width).coerceAtMost(1f)
        scope.scaleX = baseScale + stretchX
        scope.scaleY = baseScale + stretchY
    }
}

@Composable
fun rememberInteractiveGlassController(): InteractiveGlassController {
    val scope = rememberCoroutineScope()
    val reducedMotion = LocalReducedMotion.current
    return remember(scope, reducedMotion) {
        InteractiveGlassController(scope = scope, reducedMotion = reducedMotion)
    }
}
