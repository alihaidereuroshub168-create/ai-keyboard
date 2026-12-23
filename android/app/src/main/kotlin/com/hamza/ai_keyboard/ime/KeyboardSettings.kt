package com.hamza.ai_keyboard.ime

import android.content.Context

/**
 * Settings shared by the companion app and the keyboard.
 *
 * Both live in the same app (same application id) and use the same preferences file,
 * so a change in the companion app is visible to the keyboard right away.
 */
object KeyboardSettings {

    const val PREFS_NAME = "ai_keyboard_settings"

    const val KEY_THEME = "theme"
    const val KEY_DEFAULT_MODE = "default_mode"
    const val KEY_SUGGESTIONS_ENABLED = "suggestions_enabled"
    const val KEY_VIBRATION_ENABLED = "vibration_enabled"

    const val THEME_EMERALD_LIGHT = "emerald_light"
    const val THEME_DARK = "dark"
    const val THEME_NEON = "neon"

    const val MODE_ENGLISH = "en"
    const val MODE_ROMAN_URDU = "roman_urdu"
    const val MODE_URDU = "ur"

    const val DEFAULT_THEME = THEME_EMERALD_LIGHT
    const val DEFAULT_MODE = MODE_ENGLISH

    fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun theme(context: Context): String =
        prefs(context).getString(KEY_THEME, DEFAULT_THEME) ?: DEFAULT_THEME

    fun setTheme(context: Context, theme: String) {
        prefs(context).edit().putString(KEY_THEME, theme).apply()
    }

    fun defaultMode(context: Context): String =
        prefs(context).getString(KEY_DEFAULT_MODE, DEFAULT_MODE) ?: DEFAULT_MODE

    fun setDefaultMode(context: Context, mode: String) {
        prefs(context).edit().putString(KEY_DEFAULT_MODE, mode).apply()
    }

    fun suggestionsEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SUGGESTIONS_ENABLED, true)

    fun setSuggestionsEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_SUGGESTIONS_ENABLED, enabled).apply()
    }

    fun vibrationEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_VIBRATION_ENABLED, true)

    fun setVibrationEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_VIBRATION_ENABLED, enabled).apply()
    }
}
