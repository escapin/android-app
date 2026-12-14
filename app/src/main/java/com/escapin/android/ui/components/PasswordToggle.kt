package com.escapin.android.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.escapin.android.R
import com.escapin.android.ui.theme.Sizes

/** Eye button that shows or hides a password */

@Composable
internal fun PasswordToggle(visible: Boolean, onToggle: () -> Unit, enabled: Boolean) {
    IconButton(onClick = onToggle, enabled = enabled) {
        Icon(
            // TODO: use the Lucide icon from Figma
            painter = painterResource(if (visible) R.drawable.ic_eye_off else R.drawable.ic_eye),
            contentDescription = stringResource(
                if (visible) R.string.text_field_hide_password else R.string.text_field_show_password,
            ),
            modifier = Modifier.size(Sizes.iconM),
        )
    }
}
