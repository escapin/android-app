package com.escapin.android.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** App colors: raw palette, named roles and the light theme mapping */

// private so no screen or component can use Palette values directly
private object Palette {
    val White     = Color(0xFFFFFFFF)
    val Pink500   = Color(0xFFD62A6E)
    val Yellow400 = Color(0xFFE8B931)
    val Navy900   = Color(0xFF323349)
    val Gray500   = Color(0xFF6B7280)
    val Gray300   = Color(0xFFD1D5DB)
    val Gray200   = Color(0xFFE5E7EB)
    val Blue50    = Color(0xFFE6F0F3)
    val Blue100   = Color(0xFFD6E2F5)
    val Blue700   = Color(0xFF3B4CC0)
    val Cream     = Color(0xFFFFF4E8)
    val Cream50   = Color(0xFFFFFAF2)
    val Peach200  = Color(0xFFF6DFCB)
    val Red600    = Color(0xFFDC2626)
    val Green600  = Color(0xFF2E8B3A)
    val Sky500    = Color(0xFF29A3E0)
    val Facebook  = Color(0xFF1877F2)
    val GitHub    = Color(0xFF24292F)
    val GoogleBlue   = Color(0xFF4285F4)
    val GoogleRed    = Color(0xFFEA4335)
    val GoogleYellow = Color(0xFFFBBC05)
    val GoogleGreen  = Color(0xFF34A853)
}

@Immutable
data class AppColors(
    val primary: Color,
    val onPrimary: Color,
    val accent: Color,
    val onAccent: Color,
    val background: Color,
    val backgroundWarm: Color,
    val ink: Color,
    val textSecondary: Color,
    val surface: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val navBar: Color,
    val containerWarm: Color,
    val border: Color,
    val borderWarm: Color,
    val divider: Color,
    val disabled: Color,
    val onDisabled: Color,
    val error: Color,
    val success: Color,
    val facebook: Color,
    val google: List<Color>,
    val github: Color,
    val pinMine: Color,
    val pinFriends: Color,
    val pinCustom: Color,
)

// For dark mode later: add another AppColors object
val LightAppColors = AppColors(
    primary = Palette.Pink500,
    onPrimary = Palette.White,
    accent = Palette.Yellow400,
    onAccent = Palette.Navy900,
    background = Palette.White,
    backgroundWarm = Palette.Cream50,
    ink = Palette.Navy900,
    textSecondary = Palette.Gray500,
    surface = Palette.White,
    secondaryContainer = Palette.Blue100,
    onSecondaryContainer = Palette.Blue700,
    navBar = Palette.Cream,
    containerWarm = Palette.Cream,
    border = Palette.Gray300,
    borderWarm = Palette.Peach200,
    divider = Palette.Gray200,
    disabled = Palette.Gray200,
    onDisabled = Palette.Gray500,
    error = Palette.Red600,
    success = Palette.Green600,
    facebook = Palette.Facebook,
    github = Palette.GitHub,
    // Order of a sweepGradient (starts on the right, clockwise): blue, green, yellow, red, blue
    google = listOf(Palette.GoogleBlue, Palette.GoogleGreen, Palette.GoogleYellow, Palette.GoogleRed, Palette.GoogleBlue),
    pinMine = Palette.Yellow400,
    pinFriends = Palette.Green600,
    pinCustom = Palette.Sky500,
)

val LocalAppColors = staticCompositionLocalOf { LightAppColors }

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
