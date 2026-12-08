package com.example.util

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

object LocaleHelper {
    fun localizedContext(base: Context, languageCode: String): Context {
        val locale = Locale(if (languageCode == "en") "en" else "bn")
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        return base.createConfigurationContext(config)
    }
}
