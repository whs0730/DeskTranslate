package com.whs0730.desktranslate.ui

import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

/**
 * Semantic color tokens for DeskTranslate's Apple Minimal + WWDC 2025 Liquid Glass UI.
 *
 * Light mode uses Apple's calm grouped canvas (#F2F3F7) with crisp elevated white cards
 * and crystal-clear floating glass chrome. Dark mode uses deep obsidian (#0B0C10) with
 * elevated charcoal cards (#16181F) and restrained mint accents.
 */
@Immutable
data class DeskTranslateColors(
    val isDark: Boolean,
    val canvasBase: Color,
    val contentSurface: Color,
    val contentSurfaceElevated: Color,
    val contentSurfaceSubtle: Color,
    val contentBorder: Color,
    val contentBorderActive: Color,
    val cardShadowColor: Color,
    val divider: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val mintAccent: Color,
    val mintIndicator: Color,
    val mintGlassTint: Color,
    val mintOnGlass: Color,
    val posBadgeBg: Color,
    val posBadgeBorder: Color,
    val error: Color,
    val errorContainer: Color,
    val glassSurfaceTint: Color,
    val glassEdgeHairline: Color,
    val glassFallbackFill: Color,
    val glassFallbackBorderTop: Color,
    val glassFallbackBorderBottom: Color,
    val glassSelectionTop: Color,
    val glassSelectionBottom: Color,
    val glassSelectionBorderTop: Color,
    val glassSelectionBorderBottom: Color,
)

private val LightDeskTranslateColors = DeskTranslateColors(
    isDark = false,
    canvasBase = Color(0xFFF2F3F7),
    contentSurface = Color(0xFFFFFFFF),
    contentSurfaceElevated = Color(0xFFFFFFFF),
    contentSurfaceSubtle = Color(0xFFF5F6FA),
    contentBorder = Color(0x120F172A),
    contentBorderActive = Color(0x590E8A63),
    cardShadowColor = Color(0x140F172A),
    divider = Color(0x140F172A),
    textPrimary = Color(0xFF111827),
    textSecondary = Color(0xFF4B5563),
    textMuted = Color(0xFF8A94A3),
    mintAccent = Color(0xFF0A7A56),
    mintIndicator = Color(0xFF10986C),
    mintGlassTint = Color(0xFF22C58B),
    mintOnGlass = Color(0xFF05291D),
    posBadgeBg = Color(0x1A10986C),
    posBadgeBorder = Color(0x380E825C),
    error = Color(0xFFC62828),
    errorContainer = Color(0xFFFEF2F2),
    glassSurfaceTint = Color(0x78FFFFFF),
    glassEdgeHairline = Color(0x180F172A),
    glassFallbackFill = Color(0xE8FFFFFF),
    glassFallbackBorderTop = Color(0xFFFFFFFF),
    glassFallbackBorderBottom = Color(0x1F0F172A),
    glassSelectionTop = Color(0xF5FFFFFF),
    glassSelectionBottom = Color(0xE6F7FAF9),
    glassSelectionBorderTop = Color(0xFFFFFFFF),
    glassSelectionBorderBottom = Color(0x1A0F172A),
)

private val DarkDeskTranslateColors = DeskTranslateColors(
    isDark = true,
    canvasBase = Color(0xFF0B0C10),
    contentSurface = Color(0xFF151820),
    contentSurfaceElevated = Color(0xFF1B1F2A),
    contentSurfaceSubtle = Color(0xFF11131A),
    contentBorder = Color(0x1AFFFFFF),
    contentBorderActive = Color(0x6B6EE7B7),
    cardShadowColor = Color(0x40000000),
    divider = Color(0x1AFFFFFF),
    textPrimary = Color(0xFFF4F6FA),
    textSecondary = Color(0xFFA7B2C2),
    textMuted = Color(0xFF737E8F),
    mintAccent = Color(0xFF7EECC4),
    mintIndicator = Color(0xFF4ADEAC),
    mintGlassTint = Color(0xFF34D399),
    mintOnGlass = Color(0xFF05261A),
    posBadgeBg = Color(0x226EE7B7),
    posBadgeBorder = Color(0x426EE7B7),
    error = Color(0xFFFF8A80),
    errorContainer = Color(0xFF2B1618),
    glassSurfaceTint = Color(0x4D1B202C),
    glassEdgeHairline = Color(0x22FFFFFF),
    glassFallbackFill = Color(0xD91A1E28),
    glassFallbackBorderTop = Color(0x47FFFFFF),
    glassFallbackBorderBottom = Color(0x12FFFFFF),
    glassSelectionTop = Color(0x3DFFFFFF),
    glassSelectionBottom = Color(0x20FFFFFF),
    glassSelectionBorderTop = Color(0x59FFFFFF),
    glassSelectionBorderBottom = Color(0x14FFFFFF),
)

val LocalDeskTranslateColors = staticCompositionLocalOf { LightDeskTranslateColors }
val LocalReducedMotion = staticCompositionLocalOf { false }

object DeskTranslatePalette {
    val colors: DeskTranslateColors
        @Composable
        @ReadOnlyComposable
        get() = LocalDeskTranslateColors.current
}

@Composable
fun DeskTranslateTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) DarkDeskTranslateColors else LightDeskTranslateColors
    val context = LocalContext.current
    val reducedMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }

    val materialScheme = if (darkTheme) {
        darkColorScheme(
            primary = colors.mintIndicator,
            onPrimary = colors.mintOnGlass,
            background = colors.canvasBase,
            onBackground = colors.textPrimary,
            surface = colors.contentSurface,
            onSurface = colors.textPrimary,
            surfaceVariant = colors.contentSurfaceSubtle,
            onSurfaceVariant = colors.textSecondary,
            error = colors.error,
            outline = colors.contentBorder,
        )
    } else {
        lightColorScheme(
            primary = colors.mintIndicator,
            onPrimary = colors.mintOnGlass,
            background = colors.canvasBase,
            onBackground = colors.textPrimary,
            surface = colors.contentSurface,
            onSurface = colors.textPrimary,
            surfaceVariant = colors.contentSurfaceSubtle,
            onSurfaceVariant = colors.textSecondary,
            error = colors.error,
            outline = colors.contentBorder,
        )
    }

    CompositionLocalProvider(
        LocalDeskTranslateColors provides colors,
        LocalReducedMotion provides reducedMotion,
    ) {
        MaterialTheme(
            colorScheme = materialScheme,
            content = content,
        )
    }
}
