package com.escapin.android.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/** Design tokens for spacing, shapes, sizes and elevations */

object Spacing {
    val xxs = 2.dp
    val xs = 4.dp
    val s = 8.dp
    val m = 16.dp
    val l = 24.dp
    val xl = 32.dp
    val xxl = 48.dp
    val screen = 16.dp
}

object Radius {
    val s = 8.dp
    val m = 12.dp
    val l = 24.dp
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
    val floating = 6.dp
}

object BorderWidth {
    val thin = 1.dp
    val focus = 2.dp
    val avatar = 3.dp
    val spinner = 2.dp
}

object Sizes {
    val buttonS = 32.dp
    val buttonM = 40.dp
    val buttonL = 52.dp
    val iconButton = 40.dp
    val fab = 56.dp

    val textField = 56.dp
    val searchBar = 48.dp
    val chip = 28.dp
    val chipDot = 8.dp
    val segmentedControl = 48.dp
    val strengthBar = 4.dp

    val iconS = 16.dp
    val iconM = 20.dp
    val iconL = 24.dp

    val avatarXs = 24.dp
    val avatarS = 32.dp
    val avatarM = 40.dp
    val avatarXl = 96.dp

    val badge = 20.dp

    val thumbnail = 56.dp
    val authHeader = 200.dp
    val logo = 80.dp
    val navBar = 64.dp
    val souvenirCover = 300.dp
    val souvenirPhoto = 100.dp
    val friendThumbnail = 48.dp
    val headerIcon = 40.dp

    val cardButton = 125.dp
    val profilBanner = 200.dp
    val voyageThumbnail = 64.dp
}
