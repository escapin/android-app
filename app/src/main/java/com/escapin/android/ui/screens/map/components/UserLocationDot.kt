package com.escapin.android.ui.screens.map.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.escapin.android.ui.theme.AppTheme

/** Blue dot that shows where the user is on the map */

private val DotBlue = Color(0xFF2F80ED)
private val DotSize = 32.dp

@Composable
fun UserLocationDot(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(DotSize)) {
        val center = center
        val r = size.minDimension / 2f
        drawCircle(DotBlue.copy(alpha = 0.18f), radius = r, center = center)
        drawCircle(Color.White, radius = r * 0.45f, center = center)
        drawCircle(DotBlue, radius = r * 0.34f, center = center)
    }
}

@Preview(showBackground = true, name = "User location dot")
@Composable
private fun UserLocationDotPreview() {
    AppTheme {
        UserLocationDot()
    }
}
