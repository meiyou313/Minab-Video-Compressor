package com.pocketbrake.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.pocketbrake.app.R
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

private fun flagResFor(language: AppLanguage): Int = when (language) {
    AppLanguage.EN -> R.drawable.flag_en
    AppLanguage.FA -> R.drawable.flag_fa
    AppLanguage.AR -> R.drawable.flag_ar
    AppLanguage.ES -> R.drawable.flag_es
    AppLanguage.ZH -> R.drawable.flag_zh
    AppLanguage.HI -> R.drawable.flag_hi
    AppLanguage.FR -> R.drawable.flag_fr
    AppLanguage.DE -> R.drawable.flag_de
    AppLanguage.RU -> R.drawable.flag_ru
    AppLanguage.PT -> R.drawable.flag_pt
    AppLanguage.TR -> R.drawable.flag_tr
    AppLanguage.JA -> R.drawable.flag_ja
    AppLanguage.KO -> R.drawable.flag_ko
    AppLanguage.IT -> R.drawable.flag_it
    AppLanguage.ID -> R.drawable.flag_id
}

@Composable
fun CountryFlagIcon(
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    val colors = LocalMinabColors.current
    val shape = RoundedCornerShape(4.dp)

    Image(
        painter = painterResource(id = flagResFor(language)),
        contentDescription = languageEnglishName(language),
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(width = 28.dp, height = 20.dp)
            .clip(shape)
            .border(0.8.dp, colors.borderStrong, shape)
    )
}
