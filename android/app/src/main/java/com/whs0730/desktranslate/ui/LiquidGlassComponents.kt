package com.whs0730.desktranslate.ui

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.highlight.HighlightStyle
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import com.kyant.shapes.RoundedRectangle
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/**
 * Unified runtime check so every glass chrome surface on screen shares the exact same tier:
 * - API 33+: Full Kyant0 Backdrop GPU RuntimeShader (vibrancy + blur + SDF lens refraction + highlight)
 * - API 26–32: Crisp multi-layer translucent fallback with gradient specular rim
 */
@Composable
fun rememberLiquidGlassSupported(): Boolean = remember {
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
}

@Composable
private fun Modifier.liquidGlassFallback(
    shape: Shape,
    tint: Color? = null,
): Modifier {
    val palette = DeskTranslatePalette.colors
    val fillBrush = if (tint != null) {
        Brush.verticalGradient(
            listOf(
                tint.copy(alpha = if (palette.isDark) 0.80f else 0.86f),
                tint.copy(alpha = if (palette.isDark) 0.66f else 0.74f),
            ),
        )
    } else {
        Brush.verticalGradient(
            listOf(
                palette.glassFallbackFill,
                palette.glassFallbackFill.copy(alpha = palette.glassFallbackFill.alpha * 0.92f),
            ),
        )
    }
    val borderBrush = Brush.verticalGradient(
        listOf(
            palette.glassFallbackBorderTop,
            palette.glassFallbackBorderBottom,
        ),
    )
    return this
        .shadow(
            elevation = if (palette.isDark) 10.dp else 6.dp,
            shape = shape,
            ambientColor = palette.cardShadowColor,
            spotColor = palette.cardShadowColor,
        )
        .clip(shape)
        .background(fillBrush, shape)
        .border(width = 0.8.dp, brush = borderBrush, shape = shape)
}

/**
 * Floating Liquid Glass capsule pill (used for compact status/provider pills in the top chrome).
 */
@Composable
fun LiquidGlassHeaderPill(
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val palette = DeskTranslatePalette.colors
    val glassSupported = rememberLiquidGlassSupported()
    val shape = remember { Capsule() }
    val density = LocalDensity.current
    val interactive = rememberInteractiveGlassController()
    val maxExpandPx = with(density) { 3.dp.toPx() }
    val blurPx = with(density) { 8.dp.toPx() }
    val lensHeightPx = with(density) { 10.dp.toPx() }
    val lensAmountPx = with(density) { 20.dp.toPx() }

    val glassModifier = if (glassSupported) {
        Modifier
            .drawBackdrop(
                backdrop = backdrop,
                shape = { shape },
                effects = {
                    vibrancy()
                    blur(blurPx)
                    lens(refractionHeight = lensHeightPx, refractionAmount = lensAmountPx)
                },
                highlight = {
                    Highlight(
                        width = 0.75.dp,
                        alpha = if (palette.isDark) 0.58f else 0.72f,
                        style = HighlightStyle.Default,
                    )
                },
                shadow = {
                    Shadow(
                        radius = 12.dp,
                        alpha = if (palette.isDark) 0.28f else 0.08f,
                    )
                },
                layerBlock = if (onClick != null) {
                    { interactive.applyLiquidDeformation(this, maxExpandPx) }
                } else {
                    null
                },
                onDrawSurface = {
                    drawRect(palette.glassSurfaceTint)
                },
            )
            .border(width = 0.6.dp, color = palette.glassEdgeHairline, shape = shape)
    } else {
        Modifier.liquidGlassFallback(shape = shape)
    }

    Row(
        modifier = modifier
            .then(glassModifier)
            .then(
                if (onClick != null) {
                    Modifier
                        .clickable(interactionSource = null, indication = null, onClick = onClick)
                        .then(interactive.highlightModifier)
                        .then(interactive.gestureModifier)
                } else {
                    Modifier
                },
            )
            .padding(contentPadding),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/**
 * Circular Liquid Glass icon button (Settings gear, Close button).
 * Uses refined 0.75dp Ambient highlight + 0.6dp edge hairline so it looks like crystal glass
 * rather than a heavy white sticker ring on light Apple Minimal canvases.
 */
@Composable
fun LiquidGlassCircleButton(
    backdrop: Backdrop,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = DeskTranslatePalette.colors
    val glassSupported = rememberLiquidGlassSupported()
    val shape = remember { Capsule() }
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val interactive = rememberInteractiveGlassController()
    val maxExpandPx = with(density) { 4.dp.toPx() }
    val blurPx = with(density) { 6.dp.toPx() }
    val lensHeightPx = with(density) { 10.dp.toPx() }
    val lensAmountPx = with(density) { 20.dp.toPx() }

    val glassModifier = if (glassSupported) {
        Modifier
            .drawBackdrop(
                backdrop = backdrop,
                shape = { shape },
                effects = {
                    vibrancy()
                    blur(blurPx)
                    lens(refractionHeight = lensHeightPx, refractionAmount = lensAmountPx)
                },
                highlight = {
                    Highlight(
                        width = 0.75.dp,
                        alpha = if (palette.isDark) 0.56f else 0.68f,
                        style = HighlightStyle.Ambient,
                    )
                },
                shadow = {
                    Shadow(
                        radius = 12.dp,
                        alpha = if (palette.isDark) 0.28f else 0.08f,
                    )
                },
                layerBlock = {
                    interactive.applyLiquidDeformation(this, maxExpandPx)
                },
                onDrawSurface = {
                    drawRect(palette.glassSurfaceTint)
                },
            )
            .border(width = 0.6.dp, color = palette.glassEdgeHairline, shape = shape)
    } else {
        Modifier.liquidGlassFallback(shape = shape)
    }

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .semantics {
                this.contentDescription = contentDescription
                this.role = Role.Button
            }
            .clickable(
                enabled = enabled,
                interactionSource = null,
                indication = null,
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .then(glassModifier)
                .then(if (enabled) interactive.highlightModifier else Modifier)
                .then(if (enabled) interactive.gestureModifier else Modifier),
            contentAlignment = Alignment.Center,
            content = content,
        )
    }
}

/**
 * Interactive Liquid Glass Capsule Button (WWDC 2025 LiquidButton).
 */
@Composable
fun LiquidGlassCapsuleButton(
    backdrop: Backdrop,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color? = null,
    minHeight: Dp = 52.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val palette = DeskTranslatePalette.colors
    val glassSupported = rememberLiquidGlassSupported()
    val shape = remember { Capsule() }
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val interactive = rememberInteractiveGlassController()
    val maxExpandPx = with(density) { 4.dp.toPx() }
    val blurPx = with(density) { 6.dp.toPx() }
    val lensHeightPx = with(density) { 12.dp.toPx() }
    val lensAmountPx = with(density) { 24.dp.toPx() }

    val glassModifier = if (glassSupported) {
        Modifier
            .drawBackdrop(
                backdrop = backdrop,
                shape = { shape },
                effects = {
                    vibrancy()
                    blur(blurPx)
                    lens(refractionHeight = lensHeightPx, refractionAmount = lensAmountPx)
                },
                highlight = {
                    Highlight(
                        width = 0.8.dp,
                        alpha = if (palette.isDark) 0.62f else 0.74f,
                        style = HighlightStyle.Default,
                    )
                },
                shadow = {
                    Shadow(
                        radius = 14.dp,
                        alpha = if (palette.isDark) 0.30f else 0.09f,
                    )
                },
                innerShadow = {
                    val p = interactive.pressProgress
                    if (p > 0.01f) InnerShadow(radius = 6.dp * p, alpha = 0.22f * p) else null
                },
                layerBlock = {
                    interactive.applyLiquidDeformation(this, maxExpandPx)
                },
                onDrawSurface = {
                    if (tint != null) {
                        drawRect(tint, blendMode = BlendMode.Hue)
                        drawRect(tint.copy(alpha = if (palette.isDark) 0.72f else 0.78f))
                    } else {
                        drawRect(palette.glassSurfaceTint)
                    }
                },
            )
            .border(
                width = 0.6.dp,
                color = if (tint != null) tint.copy(alpha = 0.35f) else palette.glassEdgeHairline,
                shape = shape,
            )
    } else {
        Modifier.liquidGlassFallback(shape = shape, tint = tint)
    }

    Row(
        modifier = modifier
            .defaultMinSize(minWidth = 52.dp, minHeight = minHeight)
            .alpha(if (enabled) 1f else 0.56f)
            .semantics { this.role = Role.Button }
            .then(glassModifier)
            .clickable(
                enabled = enabled,
                interactionSource = null,
                indication = null,
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .then(if (enabled) interactive.highlightModifier else Modifier)
            .then(if (enabled) interactive.gestureModifier else Modifier)
            .padding(contentPadding),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/**
 * Floating Liquid Glass Segmented Control (WWDC 2025 Tab/Segment Pill).
 */
@Composable
fun LiquidGlassSegmentedControl(
    backdrop: Backdrop,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 52.dp,
) {
    if (options.isEmpty()) return
    val palette = DeskTranslatePalette.colors
    val glassSupported = rememberLiquidGlassSupported()
    val reducedMotion = LocalReducedMotion.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val outerShape = remember { Capsule() }
    val indicatorShape = remember { Capsule() }
    val animatedIndex = remember { Animatable(selectedIndex.toFloat()) }
    val indicatorScaleX = remember { Animatable(1f) }
    val indicatorScaleY = remember { Animatable(1f) }
    var isDragging by remember { mutableStateOf(false) }
    var dragAccumulator by remember { mutableFloatStateOf(selectedIndex.toFloat()) }

    LaunchedEffect(selectedIndex) {
        if (!isDragging) {
            if (reducedMotion) {
                animatedIndex.snapTo(selectedIndex.toFloat())
            } else {
                animatedIndex.animateTo(
                    targetValue = selectedIndex.toFloat(),
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = 780f,
                    ),
                )
            }
        }
    }

    val blurPx = with(density) { 8.dp.toPx() }
    val lensHeightPx = with(density) { 12.dp.toPx() }
    val lensAmountPx = with(density) { 24.dp.toPx() }

    val glassModifier = if (glassSupported) {
        Modifier
            .drawBackdrop(
                backdrop = backdrop,
                shape = { outerShape },
                effects = {
                    vibrancy()
                    blur(blurPx)
                    lens(refractionHeight = lensHeightPx, refractionAmount = lensAmountPx)
                },
                highlight = {
                    Highlight(
                        width = 0.8.dp,
                        alpha = if (palette.isDark) 0.60f else 0.72f,
                        style = HighlightStyle.Default,
                    )
                },
                shadow = {
                    Shadow(
                        radius = 14.dp,
                        alpha = if (palette.isDark) 0.28f else 0.08f,
                    )
                },
                onDrawSurface = {
                    drawRect(
                        if (palette.isDark) {
                            palette.glassSurfaceTint
                        } else {
                            Color(0x66ECEFF5)
                        },
                    )
                },
            )
            .border(width = 0.6.dp, color = palette.glassEdgeHairline, shape = outerShape)
    } else {
        Modifier.liquidGlassFallback(shape = outerShape)
    }

    BoxWithConstraints(
        modifier = modifier
            .height(height)
            .alpha(if (enabled) 1f else 0.56f)
            .then(glassModifier)
            .padding(4.dp),
    ) {
        val innerWidthPx = with(density) { maxWidth.toPx() }
        val segmentWidth = maxWidth / options.size
        val segmentWidthPx = (innerWidthPx / options.size).coerceAtLeast(1f)
        val maxIndex = (options.size - 1).toFloat()

        val dragModifier = if (enabled) {
            Modifier.pointerInput(options.size, segmentWidthPx) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        isDragging = true
                        dragAccumulator = animatedIndex.value
                        if (!reducedMotion) {
                            scope.launch {
                                indicatorScaleX.animateTo(1.06f, spring(0.6f, 260f))
                            }
                            scope.launch {
                                indicatorScaleY.animateTo(0.95f, spring(0.7f, 260f))
                            }
                        }
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        dragAccumulator = (dragAccumulator + dragAmount / segmentWidthPx)
                            .coerceIn(0f, maxIndex)
                        scope.launch {
                            animatedIndex.snapTo(dragAccumulator)
                        }
                    },
                    onDragEnd = {
                        isDragging = false
                        val snapped = dragAccumulator.roundToInt().coerceIn(0, options.lastIndex)
                        if (snapped != selectedIndex) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(snapped)
                        }
                        scope.launch {
                            animatedIndex.animateTo(
                                targetValue = snapped.toFloat(),
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = 780f,
                                ),
                            )
                        }
                        scope.launch { indicatorScaleX.animateTo(1f, spring(0.6f, 260f)) }
                        scope.launch { indicatorScaleY.animateTo(1f, spring(0.7f, 260f)) }
                    },
                    onDragCancel = {
                        isDragging = false
                        scope.launch {
                            animatedIndex.animateTo(
                                targetValue = selectedIndex.toFloat(),
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = 780f,
                                ),
                            )
                        }
                        scope.launch { indicatorScaleX.animateTo(1f, spring(0.6f, 260f)) }
                        scope.launch { indicatorScaleY.animateTo(1f, spring(0.7f, 260f)) }
                    },
                )
            }
        } else {
            Modifier
        }

        Box(modifier = Modifier.fillMaxSize().then(dragModifier)) {
            // Crisp top-lit material plate (never stacked glass-on-glass)
            Box(
                modifier = Modifier
                    .width(segmentWidth)
                    .fillMaxHeight()
                    .offset {
                        IntOffset(x = (animatedIndex.value * segmentWidthPx).roundToInt(), y = 0)
                    }
                    .graphicsLayer {
                        scaleX = indicatorScaleX.value
                        scaleY = indicatorScaleY.value
                    }
                    .shadow(
                        elevation = if (palette.isDark) 0.dp else 3.dp,
                        shape = indicatorShape,
                        ambientColor = palette.cardShadowColor,
                        spotColor = palette.cardShadowColor,
                    )
                    .background(
                        brush = Brush.verticalGradient(
                            listOf(
                                palette.glassSelectionTop,
                                palette.glassSelectionBottom,
                            ),
                        ),
                        shape = indicatorShape,
                    )
                    .border(
                        width = 0.7.dp,
                        brush = Brush.verticalGradient(
                            listOf(
                                palette.glassSelectionBorderTop,
                                palette.glassSelectionBorderBottom,
                            ),
                        ),
                        shape = indicatorShape,
                    ),
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                options.forEachIndexed { index, label ->
                    val isSelected = index == selectedIndex
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .semantics {
                                this.selected = isSelected
                                this.role = Role.Tab
                            }
                            .clickable(
                                enabled = enabled,
                                interactionSource = null,
                                indication = null,
                            ) {
                                if (!isSelected) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(index)
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            color = if (isSelected) palette.mintAccent else palette.textSecondary,
                            fontSize = 13.5.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Clean Apple Minimal elevated surface card with continuous rounded corners.
 */
@Composable
fun CleanContentCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = DeskTranslatePalette.colors
    val shape = remember(cornerRadius) { RoundedRectangle(cornerRadius) }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (palette.isDark) 0.dp else 4.dp,
                shape = shape,
                ambientColor = palette.cardShadowColor,
                spotColor = palette.cardShadowColor,
            )
            .clip(shape)
            .background(palette.contentSurface, shape)
            .border(width = 0.8.dp, color = palette.contentBorder, shape = shape)
            .padding(contentPadding),
        content = content,
    )
}
