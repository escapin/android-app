package com.escapin.android.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** App colors: raw palette, named roles and the light and dark theme mappings */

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

    // Dark theme
    val Pink300   = Color(0xFFFF6FA4)
    val Wine950   = Color(0xFF3D0020)
    val Yellow300 = Color(0xFFFFD24D)
    val Brown950  = Color(0xFF2E1F00)
    val Indigo800 = Color(0xFF2B2C5E)
    val Indigo200 = Color(0xFFC3CAFF)
    val Night950  = Color(0xFF17122C)
    val Night900  = Color(0xFF1C1634)
    val Night850  = Color(0xFF211A3B)
    val Night800  = Color(0xFF2A2347)
    val Night700  = Color(0xFF3D3560)
    val Night600  = Color(0xFF7D7499)
    val Lilac50   = Color(0xFFF5F0FF)
    val Lilac300  = Color(0xFFB1A8CC)
    val Red400    = Color(0xFFF87171)
    val Green400  = Color(0xFF5CC46A)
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
)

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
)

// Roles from the design table, the other ones are darker versions of the light theme
val DarkAppColors = AppColors(
    primary = Palette.Pink300,
    onPrimary = Palette.Wine950,
    accent = Palette.Yellow300,
    onAccent = Palette.Brown950,
    background = Palette.Night850,
    backgroundWarm = Palette.Night950,
    ink = Palette.Lilac50,
    textSecondary = Palette.Lilac300,
    surface = Palette.Night850,
    secondaryContainer = Palette.Indigo800,
    onSecondaryContainer = Palette.Indigo200,
    navBar = Palette.Night900,
    containerWarm = Palette.Night800,
    border = Palette.Night700,
    borderWarm = Palette.Night800,
    divider = Palette.Night800,
    disabled = Palette.Night800,
    onDisabled = Palette.Night600,
    error = Palette.Red400,
    success = Palette.Green400,
    facebook = Palette.Facebook,
    github = Palette.GitHub,
    google = listOf(Palette.GoogleBlue, Palette.GoogleGreen, Palette.GoogleYellow, Palette.GoogleRed, Palette.GoogleBlue),
    pinMine = Palette.Yellow300,
    // The map stays light, so friend pins keep their light theme green
    pinFriends = Palette.Green600,
)

val LocalAppColors = staticCompositionLocalOf { LightAppColors }
