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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.pocketbrake.app.model.AppAppearance
import com.pocketbrake.app.model.AppThemePalette

/**
 * PocketBrake "Studio" theme (v0.1.0 redesign).
 *
 * Four real palettes — Aurora (violet→cyan), Sunset Cinema (amber→rose),
 * Cyber Emerald (emerald→teal), Dynamic (Material You) — each with its own
 * gradient trio, hardware accent and surfaces. Appearance is System / Dark /
 * Light / AMOLED; SYSTEM follows the device. Colours animate over 420ms so
 * a theme switch feels like a transition, not a flash.
 *
 * [PocketExpressiveColors] keeps its original field names so existing call
 * sites keep compiling; [primaryBrush], [hardwareBrush] and [borderBrush]
 * are real gradients again.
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

private data class PaletteDef(
    val gradStart: Color,
    val gradMid: Color,
    val gradEnd: Color,
    val hwStart: Color,
    val hwEnd: Color
)

private val AuroraDef = PaletteDef(
    gradStart = Color(0xFF8B5CF6), gradMid = Color(0xFF6366F1), gradEnd = Color(0xFF22D3EE),
    hwStart = Color(0xFF22D3EE), hwEnd = Color(0xFF34D399)
)
private val SunsetDef = PaletteDef(
    gradStart = Color(0xFFF59E0B), gradMid = Color(0xFFF97316), gradEnd = Color(0xFFF43F5E),
    hwStart = Color(0xFFFB923C), hwEnd = Color(0xFFF43F5E)
)
private val EmeraldDef = PaletteDef(
    gradStart = Color(0xFF10B981), gradMid = Color(0xFF14B8A6), gradEnd = Color(0xFF22D3EE),
    hwStart = Color(0xFF34D399), hwEnd = Color(0xFF22D3EE)
)

private fun paletteDef(palette: AppThemePalette): PaletteDef = when (palette) {
    AppThemePalette.SUNSET -> SunsetDef
    AppThemePalette.EMERALD -> EmeraldDef
    else -> AuroraDef
}

private fun buildPaletteSpec(
    palette: AppThemePalette,
    appearance: AppAppearance,
    dynamicScheme: ColorScheme?
): PocketExpressiveColors {
    val isDark = appearance != AppAppearance.LIGHT
    val isAmoled = appearance == AppAppearance.AMOLED

    if (palette == AppThemePalette.DYNAMIC && dynamicScheme != null) {
        val bg = if (isAmoled) Color(0xFF000000) else dynamicScheme.background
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
            gradientMid = dynamicScheme.secondary,
            gradientEnd = dynamicScheme.tertiary,
            hardwareStart = dynamicScheme.secondary,
            hardwareEnd = dynamicScheme.primary,
            success = Color(0xFF10B981),
            warning = Color(0xFFF59E0B),
            error = Color(0xFFF43F5E),
            textPrimary = dynamicScheme.onBackground,
            textSecondary = dynamicScheme.onSurfaceVariant
        )
    }

    val def = paletteDef(palette)
    return if (isDark) {
        val (bg, card, alt, border) = when (palette) {
            AppThemePalette.SUNSET -> listOf(
                Color(0xFF120B0B), Color(0xFF1D1214), Color(0xFF2A1A1C), Color(0xFF3A2427)
            )
            AppThemePalette.EMERALD -> listOf(
                Color(0xFF08110E), Color(0xFF0F1F1A), Color(0xFF16281F), Color(0xFF22382D)
            )
            else -> listOf(
                Color(0xFF0A0A13), Color(0xFF14141F), Color(0xFF1E1E2E), Color(0xFF2A2A3D)
            )
        }
        PocketExpressiveColors(
            isDark = true,
            backgroundBase = if (isAmoled) Color(0xFF000000) else bg,
            glassCard = if (isAmoled) Color(0xFF0D0D12) else card,
            glassCardAlt = if (isAmoled) Color(0xFF17171D) else alt,
            glassBorder = if (isAmoled) Color(0xFF232329) else border,
            orbPrimary = def.gradStart,
            orbSecondary = def.gradEnd,
            orbTertiary = def.gradMid,
            gradientStart = def.gradStart,
            gradientMid = def.gradMid,
            gradientEnd = def.gradEnd,
            hardwareStart = def.hwStart,
            hardwareEnd = def.hwEnd,
            success = Color(0xFF34D399),
            warning = Color(0xFFFBBF24),
            error = Color(0xFFFB7185),
            textPrimary = Color(0xFFF5F5F7),
            textSecondary = Color(0xFF9C9CA8)
        )
    } else {
        PocketExpressiveColors(
            isDark = false,
            backgroundBase = Color(0xFFF7F7FA),
            glassCard = Color(0xFFFFFFFF),
            glassCardAlt = Color(0xFFEFF0F4),
            glassBorder = Color(0xFFE3E3E8),
            orbPrimary = def.gradStart,
            orbSecondary = def.gradEnd,
            orbTertiary = def.gradMid,
            gradientStart = def.gradStart,
            gradientMid = def.gradMid,
            gradientEnd = def.gradEnd,
            hardwareStart = def.hwStart,
            hardwareEnd = def.hwEnd,
            success = Color(0xFF059669),
            warning = Color(0xFFD97706),
            error = Color(0xFFDC2626),
            textPrimary = Color(0xFF101014),
            textSecondary = Color(0xFF5F5F6B)
        )
    }
}

@Composable
fun PocketBrakeTheme(
    palette: AppThemePalette,
    appearance: AppAppearance,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val effectiveAppearance = when (appearance) {
        AppAppearance.SYSTEM -> if (systemDark) AppAppearance.DARK else AppAppearance.LIGHT
        else -> appearance
    }
    val isDark = effectiveAppearance != AppAppearance.LIGHT

    val dynamicScheme = if (palette == AppThemePalette.DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        null
    }

    val rawColors = buildPaletteSpec(palette, effectiveAppearance, dynamicScheme)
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
        if (effectiveAppearance == AppAppearance.AMOLED) {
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
