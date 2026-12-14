package com.escapin.android.ui.theme

import android.content.Context
import android.content.res.Configuration
import androidx.core.content.edit

/** Theme chosen by the user, saved on the phone */

enum class ThemeMode { System, Light, Dark }

private const val PREFS_NAME = "escapin_settings" // Not the session file, which is cleared on sign out
private const val KEY_THEME = "theme_mode"

fun Context.savedThemeMode(): ThemeMode {
    val name = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_THEME, null)
    return ThemeMode.entries.firstOrNull { it.name == name } ?: ThemeMode.System
}

fun Context.saveThemeMode(mode: ThemeMode) {
    getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit { putString(KEY_THEME, mode.name) }
}

/** Night mode to force on the activity, so that night resources follow too. Null follows the phone */
fun ThemeMode.overrideConfiguration(): Configuration? {
    val night = when (this) {
        ThemeMode.System -> return null
        ThemeMode.Light -> Configuration.UI_MODE_NIGHT_NO
        ThemeMode.Dark -> Configuration.UI_MODE_NIGHT_YES
    }
    return Configuration().apply {
        fontScale = 0f // 0 keeps the font size set on the phone
        uiMode = night
    }
}
