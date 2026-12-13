package com.escapin.android.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.escapin.android.R
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.Elevation
import com.escapin.android.ui.theme.Sizes
import com.escapin.android.ui.theme.Spacing

/**
 * Floating action button
 */
@Composable
fun AppFab(
    icon: Painter,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .size(Sizes.fab)
            .semantics { role = Role.Button },
        shape = RoundedCornerShape(16.dp),
        color = AppTheme.colors.accent,
        contentColor = AppTheme.colors.onAccent,
        shadowElevation = Elevation.floating,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(Sizes.iconL),
            )
        }
    }
}

@Preview(showBackground = true, name = "Fab")
@Composable
private fun AppFabPreview() {
    AppTheme {
        AppFab(
            icon = painterResource(R.drawable.ic_add),
            contentDescription = "Ajouter un pin",
            onClick = {},
            modifier = Modifier.padding(Spacing.m),
        )
    }
}
