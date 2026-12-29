package com.appchecker.bangla

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

object LocaleHelper {
    const val PREFS_NAME = "checker_prefs"
    const val KEY_LANG = "app_lang"
    const val LANG_BN = "bn"
    const val LANG_EN = "en"

    fun getLanguage(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_LANG, LANG_BN) ?: LANG_BN
    }

    fun setLanguage(context: Context, lang: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_LANG, lang).apply()
    }

    fun isEnglish(context: Context): Boolean = getLanguage(context) == LANG_EN

    fun wrap(context: Context): Context {
        val lang = getLanguage(context)
        val locale = Locale(lang)
        Locale.setDefault(locale)
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return context.createConfigurationContext(config)
    }
}
