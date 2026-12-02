package com.pocketbrake.app.ui.theme

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.pocketbrake.app.model.AppAppearance
import com.pocketbrake.app.model.AppThemePalette

object MinabRadius {
    val Micro = 4.dp
    val Control = 8.dp
    val Card = 12.dp
    val Media = 14.dp
}

object MinabSpace {
    val Xs = 4.dp
    val Sm = 8.dp
    val Md = 12.dp
    val Lg = 16.dp
    val Xl = 24.dp
}

@Immutable
data class MinabColors(
    val isDark: Boolean,
    val canvas: Color,
    val surface: Color,
    val surfaceSubtle: Color,
    val border: Color,
    val borderStrong: Color,
    val ink: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val accent: Color,
    val accentSoft: Color,
    val hardwareAccent: Color,
    val success: Color,
    val warning: Color,
    val danger: Color
)

val LocalMinabColors = staticCompositionLocalOf {
    buildMinabColors(AppThemePalette.TERRACOTTA, isDark = false, isAmoled = false, dynamicScheme = null)
}

private fun buildMinabColors(
    palette: AppThemePalette,
    isDark: Boolean,
    isAmoled: Boolean,
    dynamicScheme: ColorScheme?
): MinabColors {
    val accentColor = when {
        palette == AppThemePalette.DYNAMIC && dynamicScheme != null -> dynamicScheme.primary
        palette == AppThemePalette.COBALT -> if (isDark) Color(0xFF4F8BFF) else Color(0xFF2563EB)
        palette == AppThemePalette.SAGE -> if (isDark) Color(0xFF34A874) else Color(0xFF1F7A54)
        else -> if (isDark) Color(0xFFE85D35) else Color(0xFFD94E28) // Terracotta Vermilion
    }

    val canvas = when {
        isAmoled -> Color(0xFF000000)
        isDark -> Color(0xFF121110)
        else -> Color(0xFFF6F4EF)
    }

    val surface = when {
        isAmoled -> Color(0xFF11100F)
        isDark -> Color(0xFF1A1917)
        else -> Color(0xFFFFFFFF)
    }

    val surfaceSubtle = when {
        isAmoled -> Color(0xFF1C1A18)
        isDark -> Color(0xFF242220)
        else -> Color(0xFFEDEAE3)
    }

    val border = when {
        isAmoled -> Color(0xFF272421)
        isDark -> Color(0xFF2E2B27)
        else -> Color(0xFFDFD9CE)
    }

    val borderStrong = when {
        isAmoled -> Color(0xFF3B3732)
        isDark -> Color(0xFF45403A)
        else -> Color(0xFFC8C0B2)
    }

    val ink = if (isDark) Color(0xFFF3F0EA) else Color(0xFF171513)
    val inkSecondary = if (isDark) Color(0xFFA39D93) else Color(0xFF615C54)
    val inkMuted = if (isDark) Color(0xFF736D65) else Color(0xFF8F897F)

    return MinabColors(
        isDark = isDark,
        canvas = canvas,
        surface = surface,
        surfaceSubtle = surfaceSubtle,
        border = border,
        borderStrong = borderStrong,
        ink = ink,
        inkSecondary = inkSecondary,
        inkMuted = inkMuted,
        accent = accentColor,
        accentSoft = accentColor.copy(alpha = if (isDark) 0.16f else 0.11f),
        hardwareAccent = if (isDark) Color(0xFFE09132) else Color(0xFFB86B14),
        success = if (isDark) Color(0xFF38B27A) else Color(0xFF1F7A54),
        warning = if (isDark) Color(0xFFE09132) else Color(0xFFB86B14),
        danger = if (isDark) Color(0xFFE8544A) else Color(0xFFC6362C)
    )
}

@Composable
fun MinabTheme(
    palette: AppThemePalette,
    appearance: AppAppearance,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val isDark = when (appearance) {
        AppAppearance.SYSTEM -> systemDark
        AppAppearance.DARK, AppAppearance.AMOLED -> true
        AppAppearance.LIGHT -> false
    }
    val isAmoled = appearance == AppAppearance.AMOLED

    val dynamicScheme = if (palette == AppThemePalette.DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        null
    }

    val raw = buildMinabColors(palette, isDark, isAmoled, dynamicScheme)
    val animSpec = tween<Color>(durationMillis = MinabMotion.STANDARD, easing = MinabMotion.EaseInOut)

    val canvas by animateColorAsState(raw.canvas, animSpec, label = "minab_canvas")
    val surface by animateColorAsState(raw.surface, animSpec, label = "minab_surface")
    val surfaceSubtle by animateColorAsState(raw.surfaceSubtle, animSpec, label = "minab_subtle")
    val border by animateColorAsState(raw.border, animSpec, label = "minab_border")
    val borderStrong by animateColorAsState(raw.borderStrong, animSpec, label = "minab_border_strong")
    val ink by animateColorAsState(raw.ink, animSpec, label = "minab_ink")
    val inkSecondary by animateColorAsState(raw.inkSecondary, animSpec, label = "minab_ink_sec")
    val accent by animateColorAsState(raw.accent, animSpec, label = "minab_accent")
    val hwAccent by animateColorAsState(raw.hardwareAccent, animSpec, label = "minab_hw")

    val animated = raw.copy(
        canvas = canvas,
        surface = surface,
        surfaceSubtle = surfaceSubtle,
        border = border,
        borderStrong = borderStrong,
        ink = ink,
        inkSecondary = inkSecondary,
        accent = accent,
        accentSoft = accent.copy(alpha = if (isDark) 0.16f else 0.11f),
        hardwareAccent = hwAccent
    )

    val m3Scheme = if (isDark) {
        darkColorScheme(
            primary = accent,
            onPrimary = Color.White,
            secondary = hwAccent,
            onSecondary = Color.White,
            background = canvas,
            onBackground = ink,
            surface = surface,
            onSurface = ink,
            surfaceVariant = surfaceSubtle,
            onSurfaceVariant = inkSecondary,
            outline = border,
            error = raw.danger
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = Color.White,
            secondary = hwAccent,
            onSecondary = Color.White,
            background = canvas,
            onBackground = ink,
            surface = surface,
            onSurface = ink,
            surfaceVariant = surfaceSubtle,
            onSurfaceVariant = inkSecondary,
            outline = border,
            error = raw.danger
        )
    }

    CompositionLocalProvider(LocalMinabColors provides animated) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = MinabTypography,
            content = content
        )
    }
}
