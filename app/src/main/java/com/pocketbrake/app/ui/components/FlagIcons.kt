package com.pocketbrake.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.pocketbrake.app.model.AppLanguage
import com.pocketbrake.app.ui.theme.LocalMinabColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun languageNativeName(language: AppLanguage): String = when (language) {
    AppLanguage.FA -> "فارسی"
    AppLanguage.EN -> "English"
    AppLanguage.AR -> "العربية"
    AppLanguage.TR -> "Türkçe"
    AppLanguage.ES -> "Español"
    AppLanguage.FR -> "Français"
    AppLanguage.DE -> "Deutsch"
    AppLanguage.RU -> "Русский"
    AppLanguage.ZH -> "中文 (简体)"
    AppLanguage.HI -> "हिन्दी"
    AppLanguage.PT -> "Português"
    AppLanguage.IT -> "Italiano"
    AppLanguage.JA -> "日本語"
    AppLanguage.KO -> "한국어"
    AppLanguage.ID -> "Bahasa Indonesia"
}

fun languageEnglishName(language: AppLanguage): String = when (language) {
    AppLanguage.FA -> "Persian"
    AppLanguage.EN -> "English"
    AppLanguage.AR -> "Arabic"
    AppLanguage.TR -> "Turkish"
    AppLanguage.ES -> "Spanish"
    AppLanguage.FR -> "French"
    AppLanguage.DE -> "German"
    AppLanguage.RU -> "Russian"
    AppLanguage.ZH -> "Chinese"
    AppLanguage.HI -> "Hindi"
    AppLanguage.PT -> "Portuguese"
    AppLanguage.IT -> "Italian"
    AppLanguage.JA -> "Japanese"
    AppLanguage.KO -> "Korean"
    AppLanguage.ID -> "Indonesian"
}

@Composable
fun CountryFlagIcon(
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    val colors = LocalMinabColors.current
    val shape = RoundedCornerShape(4.dp)

    Canvas(
        modifier = modifier
            .size(width = 28.dp, height = 20.dp)
            .clip(shape)
            .border(0.8.dp, colors.borderStrong, shape)
    ) {
        val w = size.width
        val h = size.height

        fun hStripes(stripeColors: List<Color>) {
            val bandH = h / stripeColors.size
            stripeColors.forEachIndexed { idx, col ->
                drawRect(col, Offset(0f, idx * bandH), Size(w, bandH + 0.5f))
            }
        }

        fun vStripes(stripeColors: List<Color>) {
            val bandW = w / stripeColors.size
            stripeColors.forEachIndexed { idx, col ->
                drawRect(col, Offset(idx * bandW, 0f), Size(bandW + 0.5f, h))
            }
        }

        fun drawStar(cx: Float, cy: Float, outerR: Float, innerR: Float, color: Color) {
            val path = Path()
            for (i in 0 until 10) {
                val r = if (i % 2 == 0) outerR else innerR
                val angle = (-90.0 + i * 36.0) * (PI / 180.0)
                val x = cx + (cos(angle) * r).toFloat()
                val y = cy + (sin(angle) * r).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path, color)
        }

        when (language) {
            AppLanguage.FA -> {
                hStripes(listOf(Color(0xFF239F40), Color.White, Color(0xFFDA0000)))
                // Subtle Takbir crenellation lines along green/white and white/red borders
                val bandH = h / 3f
                val step = w / 11f
                for (i in 0 until 11) {
                    val x = i * step + step * 0.18f
                    drawRect(Color.White.copy(alpha = 0.85f), Offset(x, bandH - h * 0.055f), Size(step * 0.62f, h * 0.04f))
                    drawRect(Color.White.copy(alpha = 0.85f), Offset(x, bandH * 2f + h * 0.015f), Size(step * 0.62f, h * 0.04f))
                }
                // Stylized Allah tulip emblem (center vertical blade + two curved outer crescents + tiny tashdid)
                val cx = w * 0.5f
                val cy = h * 0.5f
                val emCol = Color(0xFFDA0000)
                drawLine(emCol, Offset(cx, cy - h * 0.13f), Offset(cx, cy + h * 0.13f), h * 0.042f, cap = StrokeCap.Round)
                drawArc(
                    color = emCol,
                    startAngle = 115f,
                    sweepAngle = 135f,
                    useCenter = false,
                    topLeft = Offset(cx - h * 0.14f, cy - h * 0.11f),
                    size = Size(h * 0.22f, h * 0.22f),
                    style = Stroke(width = h * 0.036f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = emCol,
                    startAngle = 290f,
                    sweepAngle = 135f,
                    useCenter = false,
                    topLeft = Offset(cx - h * 0.08f, cy - h * 0.11f),
                    size = Size(h * 0.22f, h * 0.22f),
                    style = Stroke(width = h * 0.036f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = emCol,
                    startAngle = 195f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(cx - h * 0.09f, cy - h * 0.115f),
                    size = Size(h * 0.18f, h * 0.18f),
                    style = Stroke(width = h * 0.028f, cap = StrokeCap.Round)
                )
            }
            AppLanguage.EN -> {
                drawRect(Color(0xFF012169), Offset.Zero, size)
                val diagW = h * 0.18f
                drawLine(Color.White, Offset.Zero, Offset(w, h), diagW)
                drawLine(Color.White, Offset(w, 0f), Offset(0f, h), diagW)
                drawLine(Color(0xFFC8102E), Offset.Zero, Offset(w, h), diagW * 0.45f)
                drawLine(Color(0xFFC8102E), Offset(w, 0f), Offset(0f, h), diagW * 0.45f)
                drawRect(Color.White, Offset(w * 0.40f, 0f), Size(w * 0.20f, h))
                drawRect(Color.White, Offset(0f, h * 0.36f), Size(w, h * 0.28f))
                drawRect(Color(0xFFC8102E), Offset(w * 0.44f, 0f), Size(w * 0.12f, h))
                drawRect(Color(0xFFC8102E), Offset(0f, h * 0.42f), Size(w, h * 0.16f))
            }
            AppLanguage.AR -> {
                drawRect(Color(0xFF006C35), Offset.Zero, size)
                // Shahada calligraphic rhythm strokes
                val segs = listOf(0.18f to 0.29f, 0.32f to 0.48f, 0.51f to 0.67f, 0.70f to 0.82f)
                segs.forEach { (s, e) ->
                    drawLine(Color.White, Offset(w * s, h * 0.41f), Offset(w * e, h * 0.41f), h * 0.06f, cap = StrokeCap.Round)
                }
                drawLine(Color.White, Offset(w * 0.24f, h * 0.32f), Offset(w * 0.24f, h * 0.46f), h * 0.04f, cap = StrokeCap.Round)
                drawLine(Color.White, Offset(w * 0.57f, h * 0.30f), Offset(w * 0.57f, h * 0.46f), h * 0.04f, cap = StrokeCap.Round)
                drawLine(Color.White, Offset(w * 0.75f, h * 0.31f), Offset(w * 0.75f, h * 0.45f), h * 0.04f, cap = StrokeCap.Round)
                // White sword + hilt below
                drawLine(Color.White, Offset(w * 0.22f, h * 0.66f), Offset(w * 0.72f, h * 0.66f), h * 0.055f, cap = StrokeCap.Round)
                drawLine(Color.White, Offset(w * 0.66f, h * 0.58f), Offset(w * 0.66f, h * 0.74f), h * 0.045f, cap = StrokeCap.Round)
            }
            AppLanguage.TR -> {
                drawRect(Color(0xFFE30A17), Offset.Zero, size)
                drawCircle(Color.White, radius = h * 0.26f, center = Offset(w * 0.36f, h * 0.5f))
                drawCircle(Color(0xFFE30A17), radius = h * 0.205f, center = Offset(w * 0.415f, h * 0.5f))
                drawStar(w * 0.63f, h * 0.5f, h * 0.12f, h * 0.048f, Color.White)
            }
            AppLanguage.ES -> {
                drawRect(Color(0xFFAA151B), Offset.Zero, Size(w, h * 0.25f))
                drawRect(Color(0xFFF1BF00), Offset(0f, h * 0.25f), Size(w, h * 0.50f))
                drawRect(Color(0xFFAA151B), Offset(0f, h * 0.75f), Size(w, h * 0.25f))
                // Coat of arms shield + crown + columns
                drawRect(Color(0xFFAA151B), Offset(w * 0.23f, h * 0.39f), Size(w * 0.14f, h * 0.20f))
                drawCircle(Color(0xFFF1BF00), radius = h * 0.06f, center = Offset(w * 0.30f, h * 0.49f))
                drawRect(Color(0xFF7A4B00), Offset(w * 0.24f, h * 0.33f), Size(w * 0.12f, h * 0.05f))
                drawLine(Color(0xFFD9D9D9), Offset(w * 0.19f, h * 0.38f), Offset(w * 0.19f, h * 0.60f), w * 0.025f)
                drawLine(Color(0xFFD9D9D9), Offset(w * 0.41f, h * 0.38f), Offset(w * 0.41f, h * 0.60f), w * 0.025f)
            }
            AppLanguage.FR -> vStripes(listOf(Color(0xFF0055A4), Color.White, Color(0xFFEF4135)))
            AppLanguage.DE -> hStripes(listOf(Color(0xFF121212), Color(0xFFDD0000), Color(0xFFFFCE00)))
            AppLanguage.RU -> hStripes(listOf(Color.White, Color(0xFF0039A6), Color(0xFFD52B1E)))
            AppLanguage.ZH -> {
                drawRect(Color(0xFFDE2910), Offset.Zero, size)
                val starYellow = Color(0xFFFFDE00)
                drawStar(w * 0.21f, h * 0.31f, h * 0.16f, h * 0.065f, starYellow)
                drawStar(w * 0.38f, h * 0.16f, h * 0.058f, h * 0.024f, starYellow)
                drawStar(w * 0.45f, h * 0.27f, h * 0.058f, h * 0.024f, starYellow)
                drawStar(w * 0.45f, h * 0.42f, h * 0.058f, h * 0.024f, starYellow)
                drawStar(w * 0.38f, h * 0.53f, h * 0.058f, h * 0.024f, starYellow)
            }
            AppLanguage.HI -> {
                hStripes(listOf(Color(0xFFFF9933), Color.White, Color(0xFF138808)))
                val navy = Color(0xFF000080)
                val r = h * 0.135f
                val cx = w * 0.5f
                val cy = h * 0.5f
                drawCircle(navy, radius = r, center = Offset(cx, cy), style = Stroke(h * 0.032f))
                for (i in 0 until 12) {
                    val a = (i * 30.0) * (PI / 180.0)
                    drawLine(
                        navy,
                        Offset(cx, cy),
                        Offset(cx + (cos(a) * r).toFloat(), cy + (sin(a) * r).toFloat()),
                        h * 0.016f
                    )
                }
            }
            AppLanguage.PT -> {
                drawRect(Color(0xFF009C3B), Offset.Zero, size)
                val diamond = Path().apply {
                    moveTo(w * 0.5f, h * 0.12f)
                    lineTo(w * 0.88f, h * 0.5f)
                    lineTo(w * 0.5f, h * 0.88f)
                    lineTo(w * 0.12f, h * 0.5f)
                    close()
                }
                drawPath(diamond, Color(0xFFFFDF00))
                drawCircle(Color(0xFF002776), radius = h * 0.20f, center = Offset(w * 0.5f, h * 0.5f))
                drawArc(
                    color = Color.White,
                    startAngle = 200f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(w * 0.34f, h * 0.44f),
                    size = Size(w * 0.32f, h * 0.18f),
                    style = Stroke(width = h * 0.042f, cap = StrokeCap.Round)
                )
            }
            AppLanguage.IT -> vStripes(listOf(Color(0xFF009246), Color.White, Color(0xFFCE2B37)))
            AppLanguage.JA -> {
                drawRect(Color.White, Offset.Zero, size)
                drawCircle(Color(0xFFBC002D), radius = h * 0.28f, center = Offset(w * 0.5f, h * 0.5f))
            }
            AppLanguage.KO -> {
                drawRect(Color.White, Offset.Zero, size)
                val cx = w * 0.5f
                val cy = h * 0.5f
                val r = h * 0.24f
                drawArc(Color(0xFFCD2E3A), 180f, 180f, true, Offset(cx - r, cy - r), Size(r * 2f, r * 2f))
                drawArc(Color(0xFF0047A0), 0f, 180f, true, Offset(cx - r, cy - r), Size(r * 2f, r * 2f))
                drawCircle(Color(0xFFCD2E3A), r * 0.5f, Offset(cx - r * 0.5f, cy))
                drawCircle(Color(0xFF0047A0), r * 0.5f, Offset(cx + r * 0.5f, cy))
                // 4 diagonal black trigrams
                val trigram = Color(0xFF111111)
                val sw = h * 0.045f
                drawLine(trigram, Offset(w * 0.15f, h * 0.28f), Offset(w * 0.25f, h * 0.14f), sw)
                drawLine(trigram, Offset(w * 0.20f, h * 0.32f), Offset(w * 0.30f, h * 0.18f), sw)
                drawLine(trigram, Offset(w * 0.75f, h * 0.14f), Offset(w * 0.85f, h * 0.28f), sw)
                drawLine(trigram, Offset(w * 0.70f, h * 0.18f), Offset(w * 0.80f, h * 0.32f), sw)
                drawLine(trigram, Offset(w * 0.15f, h * 0.72f), Offset(w * 0.25f, h * 0.86f), sw)
                drawLine(trigram, Offset(w * 0.20f, h * 0.68f), Offset(w * 0.30f, h * 0.82f), sw)
                drawLine(trigram, Offset(w * 0.75f, h * 0.86f), Offset(w * 0.85f, h * 0.72f), sw)
                drawLine(trigram, Offset(w * 0.70f, h * 0.82f), Offset(w * 0.80f, h * 0.68f), sw)
            }
            AppLanguage.ID -> hStripes(listOf(Color(0xFFCE1126), Color.White))
        }
    }
}
