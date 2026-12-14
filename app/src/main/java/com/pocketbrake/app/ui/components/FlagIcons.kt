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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.pocketbrake.app.model.AppLanguage
import com.pocketbrake.app.ui.theme.LocalMinabColors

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

        when (language) {
            AppLanguage.FA -> {
                hStripes(listOf(Color(0xFF239F40), Color.White, Color(0xFFDA0000)))
                drawCircle(Color(0xFFDA0000), radius = h * 0.12f, center = Offset(w * 0.5f, h * 0.5f))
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
                drawLine(
                    Color.White,
                    Offset(w * 0.24f, h * 0.46f),
                    Offset(w * 0.76f, h * 0.46f),
                    h * 0.12f
                )
                drawLine(
                    Color.White,
                    Offset(w * 0.28f, h * 0.64f),
                    Offset(w * 0.72f, h * 0.64f),
                    h * 0.08f
                )
            }
            AppLanguage.TR -> {
                drawRect(Color(0xFFE30A17), Offset.Zero, size)
                drawCircle(Color.White, radius = h * 0.26f, center = Offset(w * 0.36f, h * 0.5f))
                drawCircle(Color(0xFFE30A17), radius = h * 0.21f, center = Offset(w * 0.41f, h * 0.5f))
                drawCircle(Color.White, radius = h * 0.09f, center = Offset(w * 0.60f, h * 0.5f))
            }
            AppLanguage.ES -> {
                drawRect(Color(0xFFAA151B), Offset.Zero, Size(w, h * 0.25f))
                drawRect(Color(0xFFF1BF00), Offset(0f, h * 0.25f), Size(w, h * 0.50f))
                drawRect(Color(0xFFAA151B), Offset(0f, h * 0.75f), Size(w, h * 0.25f))
                drawCircle(Color(0xFFAA151B), radius = h * 0.12f, center = Offset(w * 0.30f, h * 0.5f))
            }
            AppLanguage.FR -> vStripes(listOf(Color(0xFF0055A4), Color.White, Color(0xFFEF4135)))
            AppLanguage.DE -> hStripes(listOf(Color(0xFF121212), Color(0xFFDD0000), Color(0xFFFFCE00)))
            AppLanguage.RU -> hStripes(listOf(Color.White, Color(0xFF0039A6), Color(0xFFD52B1E)))
            AppLanguage.ZH -> {
                drawRect(Color(0xFFDE2910), Offset.Zero, size)
                val starYellow = Color(0xFFFFDE00)
                drawCircle(starYellow, radius = h * 0.16f, center = Offset(w * 0.22f, h * 0.32f))
                drawCircle(starYellow, radius = h * 0.055f, center = Offset(w * 0.38f, h * 0.18f))
                drawCircle(starYellow, radius = h * 0.055f, center = Offset(w * 0.43f, h * 0.28f))
                drawCircle(starYellow, radius = h * 0.055f, center = Offset(w * 0.43f, h * 0.41f))
                drawCircle(starYellow, radius = h * 0.055f, center = Offset(w * 0.38f, h * 0.52f))
            }
            AppLanguage.HI -> {
                hStripes(listOf(Color(0xFFFF9933), Color.White, Color(0xFF138808)))
                drawCircle(Color(0xFF000080), radius = h * 0.13f, center = Offset(w * 0.5f, h * 0.5f), style = Stroke(1.3.dp.toPx()))
            }
            AppLanguage.PT -> {
                drawRect(Color(0xFF009C3B), Offset.Zero, size)
                drawCircle(Color(0xFFFFDF00), radius = h * 0.32f, center = Offset(w * 0.5f, h * 0.5f))
                drawCircle(Color(0xFF002776), radius = h * 0.18f, center = Offset(w * 0.5f, h * 0.5f))
            }
            AppLanguage.IT -> vStripes(listOf(Color(0xFF009246), Color.White, Color(0xFFCE2B37)))
            AppLanguage.JA -> {
                drawRect(Color.White, Offset.Zero, size)
                drawCircle(Color(0xFFBC002D), radius = h * 0.28f, center = Offset(w * 0.5f, h * 0.5f))
            }
            AppLanguage.KO -> {
                drawRect(Color.White, Offset.Zero, size)
                drawCircle(Color(0xFFCD2E3A), radius = h * 0.24f, center = Offset(w * 0.5f, h * 0.46f))
                drawCircle(Color(0xFF0047A0), radius = h * 0.20f, center = Offset(w * 0.5f, h * 0.55f))
                drawRect(Color(0xFF111111), Offset(w * 0.14f, h * 0.18f), Size(w * 0.12f, h * 0.09f))
                drawRect(Color(0xFF111111), Offset(w * 0.74f, h * 0.18f), Size(w * 0.12f, h * 0.09f))
                drawRect(Color(0xFF111111), Offset(w * 0.14f, h * 0.73f), Size(w * 0.12f, h * 0.09f))
                drawRect(Color(0xFF111111), Offset(w * 0.74f, h * 0.73f), Size(w * 0.12f, h * 0.09f))
            }
            AppLanguage.ID -> hStripes(listOf(Color(0xFFCE1126), Color.White))
        }
    }
}
