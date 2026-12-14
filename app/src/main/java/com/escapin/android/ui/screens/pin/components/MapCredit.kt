package com.escapin.android.ui.screens.pin.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.Spacing

/** Compulsory attribution (OpenStreetMap licence) */

@Composable
internal fun MapCredit(modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    Text(
        text = "OpenFreeMap © OpenMapTiles © OpenStreetMap",
        modifier = modifier
            .clickable {
                uriHandler.openUri("https://www.openstreetmap.org/copyright")
            }
            .padding(horizontal = Spacing.s, vertical = Spacing.xs),
        style = AppTheme.typography.labelSmall.copy(fontSize = 8.sp),
        color = AppTheme.colors.textSecondary.copy(alpha = 0.6f),
    )
}

@Preview(showBackground = true)
@Composable
private fun MapCreditPreview() {
    AppTheme {
        MapCredit()
    }
}
