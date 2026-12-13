package com.escapin.android.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// ─── 1. PALETTE ─────────────────────────────────────────────
// Valeurs brutes, mêmes noms que les variables Figma.
// private : aucun écran ou composant ne peut écrire Palette.Pink500.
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

// ─── 2. RÔLES ───────────────────────────────────────────────
// Ce que les composants utilisent. Le nom dit à quoi sert la couleur, pas sa teinte.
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

// ─── 3. MAPPING rôle → palette ──────────────────────────────
// Un futur dark mode = un deuxième objet DarkAppColors, rien d'autre à toucher.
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
    // Ordre d'un sweepGradient (départ à droite, sens horaire) : bleu, vert, jaune, rouge, bleu.
    github = Palette.GitHub,
    google = listOf(Palette.GoogleBlue, Palette.GoogleGreen, Palette.GoogleYellow, Palette.GoogleRed, Palette.GoogleBlue),
    pinMine = Palette.Yellow400,
    pinFriends = Palette.Green600,
    pinCustom = Palette.Sky500,
)

// 1. Les différentes couleurs venant de figma, si on fait une version dark on rajoute des lignes. on les mets en private pour pas pouvoir les modifiers

// 2. variables avec un nom de role pour que l'on puisse savoir que error récup la couleur rouge de la palette. les composants utiliseront que ces roles

// 3. on crée une variables qui contient les valeurs de couleur pour le theme claire, si on veut faire plusieurs themes on devra créer d'autres qui prendront les valeurs de couleurs qu'elles ont besoin


// ─── 4. ACCÈS ───────────────────────────────────────────────
// Le "canal" par lequel AppTheme fournit les couleurs à tout l'arbre Compose.
val LocalAppColors = staticCompositionLocalOf { LightAppColors }

// Pour que les composants Material natifs (ripple, curseur, sélection) prennent nos couleurs.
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

// 4. permet de si on ajoute des themes de juste faire des conditions (das le fichier Theme.kt) et de passer d'une theme bright a dark par exemple