package com.pocketbrake.app.ui.theme

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.delay

object MinabMotion {
    const val FAST = 120
    const val MEDIUM = 200
    const val STANDARD = 320
    const val SLOW = 500

    val EaseOutExpo = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val EaseInOut = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)

    val SpringSnappy = spring<Float>(
        dampingRatio = 0.85f,
        stiffness = Spring.StiffnessMedium
    )

    val SpringSettle = spring<Float>(
        dampingRatio = 0.78f,
        stiffness = Spring.StiffnessLow
    )

    val SpringSettleDp = spring<Dp>(
        dampingRatio = 0.78f,
        stiffness = Spring.StiffnessLow
    )

    val SpringGentle = spring<Float>(
        dampingRatio = 0.92f,
        stiffness = Spring.StiffnessVeryLow
    )
}

@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
}

fun Modifier.staggeredEntrance(
    index: Int,
    reducedMotion: Boolean
): Modifier = composed {
    if (reducedMotion) return@composed this
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        val staggerDelayMs = (index.coerceIn(0, 8)) * 55L
        if (staggerDelayMs > 0L) delay(staggerDelayMs)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = MinabMotion.STANDARD,
                easing = MinabMotion.EaseOutExpo
            )
        )
    }
    this.graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * 26f
    }
}
