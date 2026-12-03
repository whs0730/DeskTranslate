package com.whs0730.desktranslate.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.min

/**
 * Apple Minimal atmospheric background canvas rendered inside the Backdrop source layer.
 *
 * Follows Apple Minimal design principles: calm system-grouped light/dark neutral tones,
 * ultra-subtle luminance breathing room (no noisy colorful ribbons or loud gradients),
 * and crisp spatial hierarchy so foreground cards and floating Liquid Glass chrome stand out.
 */
@Composable
fun LiquidAuroraBackdrop(
    darkTheme: Boolean,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val diag = min(w, h)

        if (darkTheme) {
            drawDarkMinimalCanvas(w, h, diag)
        } else {
            drawLightMinimalCanvas(w, h, diag)
        }
    }
}

private fun DrawScope.drawLightMinimalCanvas(w: Float, h: Float, diag: Float) {
    // Serene Apple System Grouped base with barely-perceptible vertical depth
    drawRect(
        brush = Brush.verticalGradient(
            colorStops = arrayOf(
                0.00f to Color(0xFFF5F6FA),
                0.48f to Color(0xFFF2F3F7),
                1.00f to Color(0xFFEDF0F5),
            ),
        ),
    )

    // Whisper-soft ambient washes (<= 14% alpha) to avoid dead flat monotony without distracting
    drawSoftWash(
        center = Offset(w * 0.18f, h * 0.08f),
        radius = diag * 0.85f,
        color = Color(0x66FFFFFF),
    )
    drawSoftWash(
        center = Offset(w * 0.88f, h * 0.16f),
        radius = diag * 0.78f,
        color = Color(0x1E8BB4E8),
    )
    drawSoftWash(
        center = Offset(w * 0.22f, h * 0.90f),
        radius = diag * 0.82f,
        color = Color(0x1A6AC9A8),
    )
}

private fun DrawScope.drawDarkMinimalCanvas(w: Float, h: Float, diag: Float) {
    // Calm Apple Dark System canvas with subtle vertical tonal lift
    drawRect(
        brush = Brush.verticalGradient(
            colorStops = arrayOf(
                0.00f to Color(0xFF0E1016),
                0.50f to Color(0xFF0B0C10),
                1.00f to Color(0xFF090A0E),
            ),
        ),
    )

    // Very restrained ambient depth (zero bright neon bands)
    drawSoftWash(
        center = Offset(w * 0.82f, h * 0.10f),
        radius = diag * 0.80f,
        color = Color(0x24263854),
    )
    drawSoftWash(
        center = Offset(w * 0.18f, h * 0.88f),
        radius = diag * 0.78f,
        color = Color(0x1F16382E),
    )
}

private fun DrawScope.drawSoftWash(
    center: Offset,
    radius: Float,
    color: Color,
) {
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.00f to color,
                0.55f to color.copy(alpha = color.alpha * 0.35f),
                1.00f to Color.Transparent,
            ),
            center = center,
            radius = radius,
        ),
        radius = radius,
        center = center,
    )
}
