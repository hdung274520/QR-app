package com.quickqr.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class QuickQrPalette(
    val isDark: Boolean,
    val pageBackground: Color,
    val cardSurface: Color,
    val popupSurface: Color,
    val container: Color,
    val chipSurface: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val borderSubtle: Color,
    val primaryTeal: Color,
    val selectedChipBg: Color,
    val selectedChipText: Color,
    val accentHint: Color,
    val destructive: Color,
)

private val LightPalette = QuickQrPalette(
    isDark = false,
    pageBackground = Color(0xFFF2F4F7),
    cardSurface = Color(0xFFFFFFFF),
    popupSurface = Color(0xFAFFFFFF),
    container = Color(0xFFF1F5F9),
    chipSurface = Color(0xFFE8EDF3),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF475569),
    borderSubtle = Color(0xFFE2E8F0),
    primaryTeal = Color(0xFF0F766E),
    selectedChipBg = Color(0xFF0F172A),
    selectedChipText = Color(0xFFFFFFFF),
    accentHint = Color(0xFF047857),
    destructive = Color(0xFFE11D48),
)

private val DarkPalette = QuickQrPalette(
    isDark = true,
    pageBackground = Color(0xFF0F1114),
    cardSurface = Color(0xFF17191C),
    popupSurface = Color(0xF517191C),
    container = Color(0xFF22262B),
    chipSurface = Color(0xFF2B3036),
    textPrimary = Color(0xFFF8FAFC),
    textSecondary = Color(0xFF94A3B8),
    borderSubtle = Color(0x1AFFFFFF),
    primaryTeal = Color(0xFF14B8A6),
    selectedChipBg = Color(0xFFE8DEF8),
    selectedChipText = Color(0xFF1D192B),
    accentHint = Color(0xFF6EE7B7),
    destructive = Color(0xFFFB7185),
)

val LocalQuickQrPalette = staticCompositionLocalOf { LightPalette }

@Composable
fun QuickQrTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val palette = if (darkTheme) DarkPalette else LightPalette
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = palette.primaryTeal,
            background = palette.pageBackground,
            surface = palette.cardSurface,
            surfaceVariant = palette.container,
            onPrimary = Color(0xFF042F2E),
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.borderSubtle,
        )
    } else {
        lightColorScheme(
            primary = palette.primaryTeal,
            background = palette.pageBackground,
            surface = palette.cardSurface,
            surfaceVariant = palette.container,
            onPrimary = Color.White,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.borderSubtle,
        )
    }

    CompositionLocalProvider(LocalQuickQrPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content,
        )
    }
}
