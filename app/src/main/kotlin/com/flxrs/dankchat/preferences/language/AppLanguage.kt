package com.flxrs.dankchat.preferences.language

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import androidx.core.content.edit
import java.util.Locale

/**
 * The interface language of the app. Android 13 and newer keep the choice per app themselves,
 * older versions get it from here by wrapping the context of each activity.
 */
object AppLanguage {
    const val SYSTEM = ""

    private const val PREFS_NAME = "app_language"
    private const val KEY_TAG = "tag"

    val AVAILABLE = listOf("ru", "en")

    internal fun matchAvailable(tags: String): String =
        Locale.forLanguageTag(tags.substringBefore(',')).language.takeIf { it in AVAILABLE } ?: SYSTEM

    // Migrate old per-app choices, without changing Android's system language.
    fun migrate(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val manager = context.getSystemService(LocaleManager::class.java)
            val old = manager.applicationLocales.toLanguageTags()
            val selected = matchAvailable(old)
            if (old != selected) manager.applicationLocales = LocaleList.forLanguageTags(selected)
        } else {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val old = prefs.getString(KEY_TAG, SYSTEM).orEmpty()
            val selected = matchAvailable(old)
            if (old != selected) prefs.edit { putString(KEY_TAG, selected) }
        }
    }

    fun current(context: Context): String {
        val tag =
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> context.getSystemService(LocaleManager::class.java).applicationLocales.toLanguageTags()
                else -> context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_TAG, SYSTEM).orEmpty()
            }
        return matchAvailable(tag)
    }

    fun set(
        context: Context,
        tag: String,
    ) {
        require(tag == SYSTEM || tag in AVAILABLE)
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                context.getSystemService(LocaleManager::class.java).applicationLocales = LocaleList.forLanguageTags(tag)
            }

            else -> {
                context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit { putString(KEY_TAG, tag) }
                (context as? Activity)?.recreate()
            }
        }
    }

    fun wrap(base: Context): Context {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return base
        }
        val tag = current(base)
        if (tag == SYSTEM) {
            return base
        }
        val configuration = Configuration(base.resources.configuration)
        configuration.setLocale(Locale.forLanguageTag(tag))
        return base.createConfigurationContext(configuration)
    }

    fun displayName(tag: String): String = when (tag) {
        "ru" -> "Русский"
        "en" -> "English"
        else -> error("Unsupported language")
    }
}
