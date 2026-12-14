package com.escapin.android.ui.screens.pin.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.escapin.android.R
import com.escapin.android.ui.components.AppButton
import com.escapin.android.ui.components.AppButtonSize
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.BorderWidth
import com.escapin.android.ui.theme.Spacing

/** Bottom bar of the add pin screen with the error and the submit button */

@Composable
internal fun AddPinBottomBar(errorMessage: String?, canSubmit: Boolean, loading: Boolean, onSubmit: () -> Unit) {
    val colors = AppTheme.colors
    val typography = AppTheme.typography
    Surface(color = colors.navBar) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(BorderWidth.thin)
                    .background(colors.borderWarm),
            )

            Column(
                modifier = Modifier
                    .padding(horizontal = Spacing.screen, vertical = Spacing.m)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(Spacing.s),
            ) {
                if (errorMessage != null) {
                    Text(
                        text = errorMessage,
                        style = typography.bodySmall,
                        color = colors.error,
                    )
                }

                AppButton(
                    text = stringResource(R.string.add_pin_submit),
                    onClick = onSubmit,
                    modifier = Modifier.fillMaxWidth(),
                    size = AppButtonSize.L,
                    enabled = canSubmit,
                    loading = loading,
                    leadingIcon = painterResource(R.drawable.ic_plus),
                )
            }
        }
    }
}
