package com.escapin.android.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.Elevation
import com.escapin.android.ui.theme.Shapes
import com.escapin.android.ui.theme.Sizes

/** Round icon button used on top of photos and banners */

@Composable
internal fun RoundIconButton(
    @DrawableRes icon: Int,
    contentDescription: String,
    onClick: () -> Unit,
    tint: Color,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.size(Sizes.iconButton),
        shape = Shapes.circle,
        color = AppTheme.colors.background,
        shadowElevation = Elevation.card,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(icon),
                contentDescription = contentDescription,
                modifier = Modifier.size(Sizes.iconM),
                tint = tint,
            )
        }
    }
}
