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

/**
 * Minimal theme (direction A / VYDO pattern): one single brand accent
 * (#8B5CF6 violet) on flat neutral surfaces. No multi-colour gradients,
 * no glass translucency. Light / dark / AMOLED variants differ only in
 * surface luminance, never in hue.
 *
 * The [PocketExpressiveColors] fields are kept with their old names so
 * existing call sites keep compiling; the gradient / hardware / orb
 * colours now all resolve to the single accent, so [primaryBrush],
 * [hardwareBrush] and [borderBrush] render as a solid accent.
 */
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

/** The single brand accent for every palette and mode. */
private val BrandAccent = Color(0xFF8B5CF6)

private fun minimalScheme(isDark: Boolean, isAmoled: Boolean): PocketExpressiveColors {
    return if (isDark) {
        PocketExpressiveColors(
            isDark = true,
            backgroundBase = if (isAmoled) Color(0xFF000000) else Color(0xFF0E0F13),
            glassCard = if (isAmoled) Color(0xFF0D0E12) else Color(0xFF17181D),
            glassCardAlt = if (isAmoled) Color(0xFF17181D) else Color(0xFF20222A),
            glassBorder = if (isAmoled) Color(0xFF23242B) else Color(0xFF2B2D36),
            orbPrimary = BrandAccent,
            orbSecondary = BrandAccent,
            orbTertiary = BrandAccent,
            gradientStart = BrandAccent,
            gradientMid = BrandAccent,
            gradientEnd = BrandAccent,
            hardwareStart = BrandAccent,
            hardwareEnd = BrandAccent,
            success = Color(0xFF34D399),
            warning = Color(0xFFFBBF24),
            error = Color(0xFFFB7185),
            textPrimary = Color(0xFFF5F5F7),
            textSecondary = Color(0xFF9C9CA8)
        )
    } else {
        PocketExpressiveColors(
            isDark = false,
            backgroundBase = Color(0xFFF7F7F8),
            glassCard = Color(0xFFFFFFFF),
            glassCardAlt = Color(0xFFEFEFF1),
            glassBorder = Color(0xFFE3E3E8),
            orbPrimary = BrandAccent,
            orbSecondary = BrandAccent,
            orbTertiary = BrandAccent,
            gradientStart = BrandAccent,
            gradientMid = BrandAccent,
            gradientEnd = BrandAccent,
            hardwareStart = BrandAccent,
            hardwareEnd = BrandAccent,
            success = Color(0xFF059669),
            warning = Color(0xFFD97706),
            error = Color(0xFFDC2626),
            textPrimary = Color(0xFF101014),
            textSecondary = Color(0xFF5F5F6B)
        )
    }
}

private fun buildPaletteSpec(
    palette: AppThemePalette,
    appearance: AppAppearance,
    dynamicScheme: ColorScheme?
): PocketExpressiveColors {
    val isDark = appearance != AppAppearance.LIGHT
    val isAmoled = appearance == AppAppearance.AMOLED

    // Dynamic (Material You): still a single accent — the system primary —
    // on flat neutral surfaces derived from the dynamic scheme.
    if (palette == AppThemePalette.DYNAMIC && dynamicScheme != null) {
        val bg = when {
            isAmoled -> Color(0xFF000000)
            else -> dynamicScheme.background
        }
        return PocketExpressiveColors(
            isDark = isDark,
            backgroundBase = bg,
            glassCard = if (isAmoled) Color(0xFF0D0F16) else dynamicScheme.surfaceContainerHigh,
            glassCardAlt = if (isAmoled) Color(0xFF141824) else dynamicScheme.surfaceContainer,
            glassBorder = dynamicScheme.outlineVariant.copy(alpha = if (isDark) 0.55f else 0.7f),
            orbPrimary = dynamicScheme.primary,
            orbSecondary = dynamicScheme.primary,
            orbTertiary = dynamicScheme.primary,
            gradientStart = dynamicScheme.primary,
            gradientMid = dynamicScheme.primary,
            gradientEnd = dynamicScheme.primary,
            hardwareStart = dynamicScheme.primary,
            hardwareEnd = dynamicScheme.primary,
            success = Color(0xFF10B981),
            warning = Color(0xFFF59E0B),
            error = Color(0xFFF43F5E),
            textPrimary = dynamicScheme.onBackground,
            textSecondary = dynamicScheme.onSurfaceVariant
        )
    }

    // Aurora / Sunset / Emerald all resolve to the same minimal violet
    // scheme now: the palette picker no longer changes the hue, only
    // light / dark / AMOLED (appearance) changes the surfaces.
    return minimalScheme(isDark, isAmoled)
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
            secondary = gradStart,
            onSecondary = Color.White,
            tertiary = gradStart,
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
            secondary = gradStart,
            onSecondary = Color.White,
            tertiary = gradStart,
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
