package com.escapin.android.ui.screens.map.components

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/** Map style matching the app theme, shared by every map */

@Composable
fun rememberMapStyle(): String {
    val context = LocalContext.current
    // Also follows the theme chosen in the settings, which overrides the activity night mode
    val asset = if (isSystemInDarkTheme()) "map_style_dark.json" else "map_style.json"

    return remember(asset) { context.assets.open(asset).bufferedReader().use { it.readText() } }
}
