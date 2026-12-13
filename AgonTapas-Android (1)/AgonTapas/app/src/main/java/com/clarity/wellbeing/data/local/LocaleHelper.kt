package com.clarity.wellbeing.data.local

import android.content.Context
import android.content.res.Configuration
import androidx.annotation.StringRes
import com.clarity.wellbeing.R
import java.util.Locale

data class LanguageOption(
    val tag: String,
    val nativeLabel: String,
    val englishName: String
)

data class LanguageRegionGroup(
    @StringRes val regionTitleRes: Int,
    val languages: List<LanguageOption>
)

object LocaleHelper {
    const val KEY_APP_LANGUAGE_TAG = "app_language_tag"
    const val DEFAULT_LANGUAGE_TAG = "en"

    val regionGroups: List<LanguageRegionGroup> = listOf(
        LanguageRegionGroup(
            regionTitleRes = R.string.region_australia_global,
            languages = listOf(
                LanguageOption("en", "English (Global)", "English"),
                LanguageOption("en-AU", "English (Australia)", "English (AU)")
            )
        ),
        LanguageRegionGroup(
            regionTitleRes = R.string.region_asia,
            languages = listOf(
                LanguageOption("hi", "हिन्दी", "Hindi"),
                LanguageOption("zh", "中文 (普通话)", "Mandarin Chinese"),
                LanguageOption("ja", "日本語", "Japanese"),
                LanguageOption("ko", "한국어", "Korean"),
                LanguageOption("ar", "العربية", "Arabic"),
                LanguageOption("in", "Bahasa Indonesia", "Indonesian")
            )
        ),
        LanguageRegionGroup(
            regionTitleRes = R.string.region_america,
            languages = listOf(
                LanguageOption("es", "Español", "Spanish"),
                LanguageOption("pt", "Português", "Portuguese"),
                LanguageOption("fr", "Français", "French")
            )
        ),
        LanguageRegionGroup(
            regionTitleRes = R.string.region_europe,
            languages = listOf(
                LanguageOption("de", "Deutsch", "German"),
                LanguageOption("fr", "Français", "French"),
                LanguageOption("it", "Italiano", "Italian"),
                LanguageOption("es", "Español", "Spanish"),
                LanguageOption("pl", "Polski", "Polish")
            )
        ),
        LanguageRegionGroup(
            regionTitleRes = R.string.region_africa,
            languages = listOf(
                LanguageOption("sw", "Kiswahili", "Swahili"),
                LanguageOption("ar", "العربية", "Arabic"),
                LanguageOption("fr", "Français", "French"),
                LanguageOption("ha", "Hausa", "Hausa"),
                LanguageOption("am", "አማርኛ", "Amharic")
            )
        )
    )

    fun getLanguageTag(context: Context): String {
        val prefs = context.applicationContext.getSharedPreferences("clarity_prefs", Context.MODE_PRIVATE)
        return prefs.getString(KEY_APP_LANGUAGE_TAG, DEFAULT_LANGUAGE_TAG) ?: DEFAULT_LANGUAGE_TAG
    }

    fun resolveLocale(tag: String): Locale {
        return when (tag) {
            "en-AU" -> Locale("en", "AU")
            "in", "id" -> Locale("in")
            else -> Locale.forLanguageTag(tag)
        }
    }

    fun wrapContext(base: Context): Context {
        val tag = getLanguageTag(base)
        val locale = resolveLocale(tag)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return base.createConfigurationContext(config)
    }

    fun findLabel(tag: String): String {
        return regionGroups
            .flatMap { it.languages }
            .firstOrNull { it.tag == tag }
            ?.nativeLabel ?: "English (Global)"
    }
}
