package com.escapin.android.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import com.escapin.android.R
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.BorderWidth
import com.escapin.android.ui.theme.Shapes
import com.escapin.android.ui.theme.Sizes
import com.escapin.android.ui.theme.Spacing

/** Text input with floating label, error message and password toggle */

@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String = "",
    isError: Boolean = false,
    errorMessage: String? = null,
    isPassword: Boolean = false,
    singleLine: Boolean = true,
    minLines: Int = 1,
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    // Shared by the field and its decoration so the border reacts to focus.
    val interactionSource = remember { MutableInteractionSource() }

    val colors = AppTheme.colors
    val typography = AppTheme.typography
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = colors.surface,
        unfocusedContainerColor = colors.surface,
        errorContainerColor = colors.surface,
        disabledContainerColor = colors.disabled,
        focusedBorderColor = colors.primary,
        unfocusedBorderColor = colors.border,
        errorBorderColor = colors.error,
        disabledBorderColor = colors.border,
        focusedLabelColor = colors.primary,
        unfocusedLabelColor = colors.textSecondary,
        errorLabelColor = colors.error,
        disabledLabelColor = colors.onDisabled,
        focusedPlaceholderColor = colors.textSecondary,
        unfocusedPlaceholderColor = colors.textSecondary,
        errorPlaceholderColor = colors.textSecondary,
        disabledPlaceholderColor = colors.onDisabled,
        focusedTrailingIconColor = colors.textSecondary,
        unfocusedTrailingIconColor = colors.textSecondary,
        errorTrailingIconColor = colors.textSecondary,
        disabledTrailingIconColor = colors.onDisabled,
    )

    val visualTransformation =
        if (isPassword && !passwordVisible) PasswordVisualTransformation() else VisualTransformation.None
    val defaultErrorMessage = stringResource(R.string.text_field_default_error)

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .then(if (singleLine) Modifier.height(Sizes.textField) else Modifier.heightIn(min = Sizes.textField))
                .semantics { if (isError) error(errorMessage ?: defaultErrorMessage) },
            enabled = enabled,
            textStyle = typography.bodyMedium.copy(color = if (enabled) colors.ink else colors.onDisabled),
            keyboardOptions =
                if (isPassword) keyboardOptions.copy(keyboardType = KeyboardType.Password) else keyboardOptions,
            keyboardActions = keyboardActions,
            singleLine = singleLine,
            maxLines = if (singleLine) 1 else Int.MAX_VALUE,
            minLines = if (singleLine) 1 else minLines,
            visualTransformation = visualTransformation,
            interactionSource = interactionSource,
            cursorBrush = SolidColor(if (isError) colors.error else colors.primary),
        ) { innerTextField ->
            // Material decoration box reads bodyLarge and bodySmall, so we replace them with input styles.
            MaterialTheme(
                typography = typography.copy(bodyLarge = typography.bodyMedium, bodySmall = typography.labelSmall),
            ) {
                OutlinedTextFieldDefaults.DecorationBox(
                    value = value,
                    innerTextField = innerTextField,
                    enabled = enabled,
                    singleLine = singleLine,
                    visualTransformation = visualTransformation,
                    interactionSource = interactionSource,
                    isError = isError,
                    label = label?.let { { Text(it) } },
                    placeholder = { Text(placeholder) },
                    trailingIcon = if (isPassword) {
                        {
                            PasswordToggle(
                                visible = passwordVisible,
                                onToggle = { passwordVisible = !passwordVisible },
                                enabled = enabled,
                            )
                        }
                    } else {
                        null
                    },
                    colors = fieldColors,
                    contentPadding = OutlinedTextFieldDefaults.contentPadding(
                        start = Spacing.m,
                        top = Spacing.m,
                        end = Spacing.m,
                        bottom = Spacing.m,
                    ),
                    container = {
                        OutlinedTextFieldDefaults.Container(
                            enabled = enabled,
                            isError = isError,
                            interactionSource = interactionSource,
                            colors = fieldColors,
                            shape = Shapes.medium,
                            focusedBorderThickness = BorderWidth.focus,
                            unfocusedBorderThickness = BorderWidth.thin,
                        )
                    },
                )
            }
        }

        if (isError && errorMessage != null) {
            Text(
                text = errorMessage,
                modifier = Modifier.padding(horizontal = Spacing.m),
                style = typography.bodySmall,
                color = colors.error,
            )
        }
    }
}

@Composable
private fun PasswordToggle(visible: Boolean, onToggle: () -> Unit, enabled: Boolean) {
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

@Preview(showBackground = true, name = "Text Field")
@Composable
private fun AppTextFieldStatesPreview() {
    AppTheme {
        Column(
            modifier = Modifier.padding(Spacing.m),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            AppTextField(value = "", onValueChange = {}, label = "Email", placeholder = "jules@escapin.be")
            AppTextField(value = "", onValueChange = {}, placeholder = "Sans label")
            AppTextField(value = "jules@escapin.be", onValueChange = {}, label = "Email")
            AppTextField(
                value = "jules@",
                onValueChange = {},
                label = "Email",
                isError = true,
                errorMessage = "Adresse email invalide",
            )
            AppTextField(value = "jules@escapin.be", onValueChange = {}, label = "Email", enabled = false)
        }
    }
}

@Preview(showBackground = true, name = "Password / multiligne / compact")
@Composable
private fun AppTextFieldVariantsPreview() {
    AppTheme {
        Column(
            modifier = Modifier.padding(Spacing.m),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            AppTextField(value = "motdepasse", onValueChange = {}, label = "Mot de passe", isPassword = true)

            AppTextField(
                value = "court",
                onValueChange = {},
                label = "Mot de passe",
                isPassword = true,
                isError = true,
                errorMessage = "8 caractères minimum",
            )

            AppTextField(value = "", onValueChange = {}, label = "Ton souvenir", singleLine = false, minLines = 3)

            AppTextField(
                value = "Une journée parfaite au bord de l'eau, avec les amis et un coucher de soleil incroyable.",
                onValueChange = {},
                label = "Ton souvenir",
                singleLine = false,
                minLines = 3,
            )

            AppTextField(
                value = "",
                onValueChange = {},
                placeholder = "Rechercher",
                modifier = Modifier.fillMaxWidth(0.5f),
            )
        }
    }
}
