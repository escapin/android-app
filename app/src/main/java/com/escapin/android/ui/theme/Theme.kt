package com.escapin.android.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

/** App theme that provides colors and typography */

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    val colors = LightAppColors
    CompositionLocalProvider(LocalAppColors provides colors) {
        MaterialTheme(
            colorScheme = colors.toMaterial(),
            typography = Typography,
            content = content,
        )
    }
}

object AppTheme {
    val colors: AppColors
        @Composable @ReadOnlyComposable
        get() = LocalAppColors.current

    val typography: Typography
        @Composable @ReadOnlyComposable
        get() = MaterialTheme.typography
}

// Lets native Material components (ripple, cursor, selection) use our colors
internal fun AppColors.toMaterial(): ColorScheme = lightColorScheme(
    primary = primary,
    onPrimary = onPrimary,
    secondary = accent,
    onSecondary = onAccent,
    background = background,
    onBackground = ink,
    surface = background,
    onSurface = ink,
    onSurfaceVariant = textSecondary,
    outline = border,
    error = error,
)
