package com.pocketbrake.app.ui.theme

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.pocketbrake.app.model.AppAppearance
import com.pocketbrake.app.model.AppThemePalette

@Immutable
data class PocketExpressiveColors(
    val isDark: Boolean,
    val backgroundBase: Color,
    val glassCard: Color,
    val glassCardAlt: Color,
    val glassBorder: Color,
    val orbPrimary: Color,
    val orbSecondary: Color,
    val orbTertiary: Color,
    val gradientStart: Color,
    val gradientMid: Color,
    val gradientEnd: Color,
    val hardwareStart: Color,
    val hardwareEnd: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val textPrimary: Color,
    val textSecondary: Color
) {
    val primaryBrush: Brush
        get() = Brush.linearGradient(listOf(gradientStart, gradientMid, gradientEnd))

    val hardwareBrush: Brush
        get() = Brush.linearGradient(listOf(hardwareStart, hardwareEnd))

    val borderBrush: Brush
        get() = Brush.linearGradient(
            listOf(
                gradientStart.copy(alpha = 0.45f),
                gradientEnd.copy(alpha = 0.25f)
            )
        )
}

val LocalPocketColors = staticCompositionLocalOf {
    buildPaletteSpec(AppThemePalette.AURORA, AppAppearance.DARK, null)
}

private fun buildPaletteSpec(
    palette: AppThemePalette,
    appearance: AppAppearance,
    dynamicScheme: ColorScheme?
): PocketExpressiveColors {
    val isDark = appearance != AppAppearance.LIGHT
    val isAmoled = appearance == AppAppearance.AMOLED

    if (palette == AppThemePalette.DYNAMIC && dynamicScheme != null) {
        val bg = when {
            isAmoled -> Color(0xFF000000)
            isDark -> dynamicScheme.background
            else -> dynamicScheme.background
        }
        return PocketExpressiveColors(
            isDark = isDark,
            backgroundBase = bg,
            glassCard = if (isAmoled) Color(0xFF0D0F16) else dynamicScheme.surfaceContainerHigh,
            glassCardAlt = if (isAmoled) Color(0xFF141824) else dynamicScheme.surfaceContainer,
            glassBorder = dynamicScheme.outlineVariant.copy(alpha = if (isDark) 0.55f else 0.7f),
            orbPrimary = dynamicScheme.primary,
            orbSecondary = dynamicScheme.tertiary,
            orbTertiary = dynamicScheme.secondary,
            gradientStart = dynamicScheme.primary,
            gradientMid = dynamicScheme.tertiary,
            gradientEnd = dynamicScheme.secondary,
            hardwareStart = Color(0xFFF59E0B),
            hardwareEnd = Color(0xFFFB7185),
            success = Color(0xFF10B981),
            warning = Color(0xFFF59E0B),
            error = Color(0xFFF43F5E),
            textPrimary = dynamicScheme.onBackground,
            textSecondary = dynamicScheme.onSurfaceVariant
        )
    }

    return when (palette) {
        AppThemePalette.SUNSET -> if (isDark) {
            PocketExpressiveColors(
                isDark = true,
                backgroundBase = if (isAmoled) Color(0xFF000000) else Color(0xFF120B18),
                glassCard = if (isAmoled) Color(0xFF110C16) else Color(0xFF1E1329),
                glassCardAlt = if (isAmoled) Color(0xFF1A1221) else Color(0xFF281A36),
                glassBorder = Color(0xFF472B60),
                orbPrimary = Color(0xFFFF5E62),
                orbSecondary = Color(0xFFA855F7),
                orbTertiary = Color(0xFFFF9966),
                gradientStart = Color(0xFFFF5E62),
                gradientMid = Color(0xFFEC4899),
                gradientEnd = Color(0xFFA855F7),
                hardwareStart = Color(0xFFFF9966),
                hardwareEnd = Color(0xFFFACC15),
                success = Color(0xFF34D399),
                warning = Color(0xFFFBBF24),
                error = Color(0xFFFB7185),
                textPrimary = Color(0xFFFAF5FF),
                textSecondary = Color(0xFFC4B5D4)
            )
        } else {
            PocketExpressiveColors(
                isDark = false,
                backgroundBase = Color(0xFFFFF7F5),
                glassCard = Color(0xFFFFFFFF),
                glassCardAlt = Color(0xFFFFEDE8),
                glassBorder = Color(0xFFF6C7BA),
                orbPrimary = Color(0xFFFF6B6B),
                orbSecondary = Color(0xFFA855F7),
                orbTertiary = Color(0xFFFF9F43),
                gradientStart = Color(0xFFE11D48),
                gradientMid = Color(0xFFF97316),
                gradientEnd = Color(0xFF9333EA),
                hardwareStart = Color(0xFFEA580C),
                hardwareEnd = Color(0xFFF59E0B),
                success = Color(0xFF059669),
                warning = Color(0xFFD97706),
                error = Color(0xFFDC2626),
                textPrimary = Color(0xFF231123),
                textSecondary = Color(0xFF6B4C69)
            )
        }

        AppThemePalette.EMERALD -> if (isDark) {
            PocketExpressiveColors(
                isDark = true,
                backgroundBase = if (isAmoled) Color(0xFF000000) else Color(0xFF071512),
                glassCard = if (isAmoled) Color(0xFF0B1412) else Color(0xFF0F2420),
                glassCardAlt = if (isAmoled) Color(0xFF111E1A) else Color(0xFF15312B),
                glassBorder = Color(0xFF224D43),
                orbPrimary = Color(0xFF10B981),
                orbSecondary = Color(0xFF06B6D4),
                orbTertiary = Color(0xFF84CC16),
                gradientStart = Color(0xFF10B981),
                gradientMid = Color(0xFF14B8A6),
                gradientEnd = Color(0xFF0EA5E9),
                hardwareStart = Color(0xFF84CC16),
                hardwareEnd = Color(0xFF06B6D4),
                success = Color(0xFF34D399),
                warning = Color(0xFFFBBF24),
                error = Color(0xFFFB7185),
                textPrimary = Color(0xFFECFDF5),
                textSecondary = Color(0xFF99C7B9)
            )
        } else {
            PocketExpressiveColors(
                isDark = false,
                backgroundBase = Color(0xFFF1FBF7),
                glassCard = Color(0xFFFFFFFF),
                glassCardAlt = Color(0xFFE2F7EE),
                glassBorder = Color(0xFFB3E6D3),
                orbPrimary = Color(0xFF10B981),
                orbSecondary = Color(0xFF0EA5E9),
                orbTertiary = Color(0xFF84CC16),
                gradientStart = Color(0xFF059669),
                gradientMid = Color(0xFF0D9488),
                gradientEnd = Color(0xFF0284C7),
                hardwareStart = Color(0xFF65A30D),
                hardwareEnd = Color(0xFF0891B2),
                success = Color(0xFF059669),
                warning = Color(0xFFD97706),
                error = Color(0xFFE11D48),
                textPrimary = Color(0xFF06281E),
                textSecondary = Color(0xFF3D6B5D)
            )
        }

        AppThemePalette.AURORA, AppThemePalette.DYNAMIC -> if (isDark) {
            PocketExpressiveColors(
                isDark = true,
                backgroundBase = if (isAmoled) Color(0xFF000000) else Color(0xFF0B0E1A),
                glassCard = if (isAmoled) Color(0xFF0D101B) else Color(0xFF151B30),
                glassCardAlt = if (isAmoled) Color(0xFF14192A) else Color(0xFF1D2542),
                glassBorder = Color(0xFF2D3861),
                orbPrimary = Color(0xFF8B5CF6),
                orbSecondary = Color(0xFF06B6D4),
                orbTertiary = Color(0xFFEC4899),
                gradientStart = Color(0xFF8B5CF6),
                gradientMid = Color(0xFFEC4899),
                gradientEnd = Color(0xFF06B6D4),
                hardwareStart = Color(0xFFF59E0B),
                hardwareEnd = Color(0xFFFB7185),
                success = Color(0xFF10B981),
                warning = Color(0xFFF59E0B),
                error = Color(0xFFF43F5E),
                textPrimary = Color(0xFFF8FAFC),
                textSecondary = Color(0xFFA7B3D1)
            )
        } else {
            PocketExpressiveColors(
                isDark = false,
                backgroundBase = Color(0xFFF5F6FF),
                glassCard = Color(0xFFFFFFFF),
                glassCardAlt = Color(0xFFEBEEFF),
                glassBorder = Color(0xFFD1D6FA),
                orbPrimary = Color(0xFF7C3AED),
                orbSecondary = Color(0xFF06B6D4),
                orbTertiary = Color(0xFFEC4899),
                gradientStart = Color(0xFF6D28D9),
                gradientMid = Color(0xFFDB2777),
                gradientEnd = Color(0xFF0891B2),
                hardwareStart = Color(0xFFD97706),
                hardwareEnd = Color(0xFFE11D48),
                success = Color(0xFF059669),
                warning = Color(0xFFD97706),
                error = Color(0xFFE11D48),
                textPrimary = Color(0xFF111428),
                textSecondary = Color(0xFF535B80)
            )
        }
    }
}

@Composable
fun PocketBrakeTheme(
    palette: AppThemePalette,
    appearance: AppAppearance,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val isDark = appearance != AppAppearance.LIGHT

    val dynamicScheme = if (palette == AppThemePalette.DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        null
    }

    val rawColors = buildPaletteSpec(palette, appearance, dynamicScheme)
    val animSpec = tween<Color>(durationMillis = 420)

    val bgBase by animateColorAsState(rawColors.backgroundBase, animSpec, label = "bgBase")
    val glassCard by animateColorAsState(rawColors.glassCard, animSpec, label = "glassCard")
    val glassCardAlt by animateColorAsState(rawColors.glassCardAlt, animSpec, label = "glassCardAlt")
    val glassBorder by animateColorAsState(rawColors.glassBorder, animSpec, label = "glassBorder")
    val orb1 by animateColorAsState(rawColors.orbPrimary, animSpec, label = "orb1")
    val orb2 by animateColorAsState(rawColors.orbSecondary, animSpec, label = "orb2")
    val orb3 by animateColorAsState(rawColors.orbTertiary, animSpec, label = "orb3")
    val gradStart by animateColorAsState(rawColors.gradientStart, animSpec, label = "gradStart")
    val gradMid by animateColorAsState(rawColors.gradientMid, animSpec, label = "gradMid")
    val gradEnd by animateColorAsState(rawColors.gradientEnd, animSpec, label = "gradEnd")
    val hwStart by animateColorAsState(rawColors.hardwareStart, animSpec, label = "hwStart")
    val hwEnd by animateColorAsState(rawColors.hardwareEnd, animSpec, label = "hwEnd")

    val animatedPocketColors = rawColors.copy(
        backgroundBase = bgBase,
        glassCard = glassCard,
        glassCardAlt = glassCardAlt,
        glassBorder = glassBorder,
        orbPrimary = orb1,
        orbSecondary = orb2,
        orbTertiary = orb3,
        gradientStart = gradStart,
        gradientMid = gradMid,
        gradientEnd = gradEnd,
        hardwareStart = hwStart,
        hardwareEnd = hwEnd
    )

    val m3Scheme = if (dynamicScheme != null) {
        if (appearance == AppAppearance.AMOLED) {
            dynamicScheme.copy(
                background = Color.Black,
                surface = Color.Black,
                surfaceContainer = glassCardAlt,
                surfaceContainerHigh = glassCard
            )
        } else {
            dynamicScheme
        }
    } else if (isDark) {
        darkColorScheme(
            primary = gradStart,
            onPrimary = Color.White,
            secondary = gradEnd,
            onSecondary = Color.White,
            tertiary = gradMid,
            background = bgBase,
            onBackground = animatedPocketColors.textPrimary,
            surface = glassCard,
            onSurface = animatedPocketColors.textPrimary,
            surfaceVariant = glassCardAlt,
            onSurfaceVariant = animatedPocketColors.textSecondary,
            outline = glassBorder,
            error = animatedPocketColors.error
        )
    } else {
        lightColorScheme(
            primary = gradStart,
            onPrimary = Color.White,
            secondary = gradEnd,
            onSecondary = Color.White,
            tertiary = gradMid,
            background = bgBase,
            onBackground = animatedPocketColors.textPrimary,
            surface = glassCard,
            onSurface = animatedPocketColors.textPrimary,
            surfaceVariant = glassCardAlt,
            onSurfaceVariant = animatedPocketColors.textSecondary,
            outline = glassBorder,
            error = animatedPocketColors.error
        )
    }

    CompositionLocalProvider(LocalPocketColors provides animatedPocketColors) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = PocketBrakeTypography,
            content = content
        )
    }
}
