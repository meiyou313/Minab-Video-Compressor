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
    val Micro = 6.dp
    val Control = 10.dp
    val Card = 14.dp
    val Media = 12.dp
}

object MinabSpace {
    val Xs = 4.dp
    val Sm = 8.dp
    val Md = 12.dp
    val Lg = 20.dp
    val Xl = 24.dp
    val Xxl = 32.dp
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
    buildMinabColors(AppThemePalette.TERRACOTTA, isDark = false, isAmoled = false, isGold = false, dynamicScheme = null)
}

private fun buildMinabColors(
    palette: AppThemePalette,
    isDark: Boolean,
    isAmoled: Boolean,
    isGold: Boolean,
    dynamicScheme: ColorScheme?
): MinabColors {
    val accentColor = when {
        palette == AppThemePalette.DYNAMIC && dynamicScheme != null -> dynamicScheme.primary
        isGold && palette == AppThemePalette.TERRACOTTA -> Color(0xFFB68328)
        palette == AppThemePalette.COBALT -> if (isDark) Color(0xFF5388FF) else Color(0xFF255BE3)
        palette == AppThemePalette.SAGE -> if (isDark) Color(0xFF34B37E) else Color(0xFF167953)
        else -> if (isDark) Color(0xFFF25C3B) else Color(0xFFE04420) // Signal Vermilion
    }

    val canvas = when {
        isAmoled -> Color(0xFF000000)
        isDark -> Color(0xFF0C0D0F)
        isGold -> Color(0xFFFAF6EC)
        else -> Color(0xFFF8F9FA)
    }

    val surface = when {
        isAmoled -> Color(0xFF0D0E10)
        isDark -> Color(0xFF141619)
        isGold -> Color(0xFFFFFDF7)
        else -> Color(0xFFFFFFFF)
    }

    val surfaceSubtle = when {
        isAmoled -> Color(0xFF16181C)
        isDark -> Color(0xFF1C1F24)
        isGold -> Color(0xFFF3EBDA)
        else -> Color(0xFFEFF1F4)
    }

    val border = when {
        isAmoled -> Color(0xFF1E2128)
        isDark -> Color(0xFF242830)
        isGold -> Color(0xFFE6D9BE)
        else -> Color(0xFFE4E7EC)
    }

    val borderStrong = when {
        isAmoled -> Color(0xFF2F343E)
        isDark -> Color(0xFF363C47)
        isGold -> Color(0xFFD2BE96)
        else -> Color(0xFFCDD3DC)
    }

    val ink = when {
        isAmoled -> Color(0xFFFFFFFF)
        isDark -> Color(0xFFF4F5F7)
        isGold -> Color(0xFF231D14)
        else -> Color(0xFF101216)
    }
    val inkSecondary = when {
        isDark -> Color(0xFF9AA2B1)
        isGold -> Color(0xFF6B5D47)
        else -> Color(0xFF5A616E)
    }
    val inkMuted = when {
        isDark -> Color(0xFF636B7A)
        isGold -> Color(0xFF9A8B71)
        else -> Color(0xFF8C94A3)
    }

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
        hardwareAccent = if (isDark) Color(0xFFE89B3C) else Color(0xFFB86B11),
        success = if (isDark) Color(0xFF2FBF7F) else Color(0xFF157F54),
        warning = if (isDark) Color(0xFFE89B3C) else Color(0xFFB86B11),
        danger = if (isDark) Color(0xFFEE5B53) else Color(0xFFC9322B)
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
        AppAppearance.LIGHT, AppAppearance.GOLD -> false
    }
    val isAmoled = appearance == AppAppearance.AMOLED
    val isGold = appearance == AppAppearance.GOLD

    val dynamicScheme = if (palette == AppThemePalette.DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        null
    }

    val raw = buildMinabColors(palette, isDark, isAmoled, isGold, dynamicScheme)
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
