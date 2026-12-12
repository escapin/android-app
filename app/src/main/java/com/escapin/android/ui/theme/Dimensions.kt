// Dimensions.kt
package com.escapin.android.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

object Spacing {
    val xxs = 2.dp
    val xs = 4.dp
    val s = 8.dp
    val m = 16.dp
    val l = 24.dp
    val xl = 32.dp
    val xxl = 48.dp
    val screen = 16.dp          // marge latérale des écrans (grille Figma)
}

object Radius {
    val s = 8.dp                // vignettes
    val m = 12.dp               // inputs, cartes
    val l = 24.dp               // haut de la bottom sheet
}

object Shapes {
    val small = RoundedCornerShape(Radius.s)
    val medium = RoundedCornerShape(Radius.m)
    val sheet = RoundedCornerShape(topStart = Radius.l, topEnd = Radius.l)
    val pill = RoundedCornerShape(percent = 50)
    val circle = CircleShape
}

object Elevation {
    val none = 0.dp
    val card = 2.dp
    val floating = 6.dp         // FAB, search bar, carte pin sur la map
}

object BorderWidth {
    val thin = 1.dp
    val focus = 2.dp            // input focus
    val avatar = 3.dp           // bordure blanche de l'avatar XL (profil)
    val spinner = 2.dp          // trait du spinner des boutons en loading
}

object Sizes {
    // boutons (hauteur)
    val buttonS = 32.dp
    val buttonM = 40.dp
    val buttonL = 52.dp
    val iconButton = 40.dp
    val fab = 56.dp

    // champs
    val textField = 56.dp
    val searchBar = 48.dp
    val chip = 28.dp
    val chipDot = 8.dp          // point de couleur des chips Filter (Mes Pins / Amis / Custom)
    val segmentedControl = 48.dp // toggle Connexion / Inscription

    // icônes
    val iconS = 16.dp
    val iconM = 20.dp
    val iconL = 24.dp

    // avatars
    val avatarXs = 24.dp
    val avatarS = 32.dp
    val avatarM = 40.dp
    val avatarXl = 96.dp

    // badges
    val badge = 20.dp           // pastille jaune « 2 » de l'onglet Demandes

    // images
    val thumbnail = 56.dp
    val authHeader = 240.dp     // fond de carte en haut des écrans de connexion / inscription
    val logo = 80.dp            // hauteur du logo Escapin
    val navBar = 64.dp
    val souvenirCover = 300.dp  // photo en haut de la page détail d'un souvenir
    val souvenirPhoto = 100.dp  // vignettes de la galerie d'un souvenir
    val friendThumbnail = 48.dp // photo de la dernière activité d'un ami (liste Amis)
    val headerIcon = 40.dp      // grande icône rose à droite du titre « Amis »

    val cardButton = 125.dp // boutons Refuser / Accepter des cartes de demande
    val profilBanner = 200.dp   // bannière en haut de la page Profil
    val voyageThumbnail = 64.dp // vignette d'un voyage (liste « Mes voyages » du profil)
}
