package com.escapin.android.ui.screens.pin.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.escapin.android.ui.theme.AppTheme

/** Section title of the add pin form */

@Composable
internal fun SectionTitle(text: String) {
    Text(
        text = text,
        style = AppTheme.typography.titleMedium,
        color = AppTheme.colors.ink,
    )
}

@Preview(showBackground = true)
@Composable
private fun SectionTitlePreview() {
    AppTheme {
        SectionTitle("Photos")
    }
}
