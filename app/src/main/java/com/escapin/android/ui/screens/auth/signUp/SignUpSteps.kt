package com.escapin.android.ui.screens.auth.signUp

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import com.escapin.android.R
import com.escapin.android.data.auth.UsernameStatus
import com.escapin.android.ui.components.AppCheckbox
import com.escapin.android.ui.components.AppChip
import com.escapin.android.ui.components.AppChipVariant
import com.escapin.android.ui.components.AppTextField
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.Spacing

/** Fields of the two sign-up steps: email and password first, then username and name */

@Composable
internal fun SignUpCredentialsStep(
    email: String,
    onEmailChange: (String) -> Unit,
    emailError: String?,
    password: String,
    onPasswordChange: (String) -> Unit,
    passwordError: String?,
    onDone: () -> Unit,
    termsAccepted: Boolean,
    onTermsChange: (Boolean) -> Unit,
    newsletter: Boolean,
    onNewsletterChange: (Boolean) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        AppTextField(
            value = email,
            onValueChange = onEmailChange,
            label = stringResource(R.string.auth_email_label),
            isError = emailError != null,
            errorMessage = emailError,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next,
            ),
        )

        AppTextField(
            value = password,
            onValueChange = onPasswordChange,
            label = stringResource(R.string.auth_password_label),
            isPassword = true,
            isError = passwordError != null,
            errorMessage = passwordError,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
        )
    }

    Spacer(Modifier.height(Spacing.xs))

    AppCheckbox(
        checked = termsAccepted,
        onCheckedChange = onTermsChange,
        label = stringResource(R.string.sign_up_terms),
        labelSize = AppTheme.typography.labelSmall,
        modifier = Modifier.padding(top = Spacing.s),
    )

    AppCheckbox(
        checked = newsletter,
        onCheckedChange = onNewsletterChange,
        label = stringResource(R.string.sign_up_newsletter),
        labelSize = AppTheme.typography.labelSmall,
        modifier = Modifier.padding(top = Spacing.s),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SignUpUsernameStep(
    username: String,
    onUsernameChange: (String) -> Unit,
    status: UsernameStatus,
    suggestions: List<String>,
    onDone: () -> Unit,
    firstName: String,
    onFirstNameChange: (String) -> Unit,
    lastName: String,
    onLastNameChange: (String) -> Unit,
) {
    AppTextField(
        value = username,
        onValueChange = onUsernameChange,
        label = stringResource(R.string.sign_up_username_label),
        isError = status == UsernameStatus.Taken,
        errorMessage = stringResource(R.string.sign_up_username_taken),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.None,
            keyboardType = KeyboardType.Ascii,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
    )

    UsernameStatusText(
        status = status,
        modifier = Modifier.padding(start = Spacing.m, top = Spacing.xs),
    )

    if (suggestions.isNotEmpty()) {
        Spacer(Modifier.height(Spacing.xxs))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
            verticalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            suggestions.forEach { suggestion ->
                AppChip(
                    text = suggestion,
                    variant = AppChipVariant.Choice,
                    selected = suggestion == username,
                    onClick = { onUsernameChange(suggestion) },
                )
            }
        }
    }

    Spacer(Modifier.height(Spacing.m))

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        AppTextField(
            value = firstName,
            onValueChange = onFirstNameChange,
            label = stringResource(R.string.sign_up_first_name_label),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next,
            ),
        )

        AppTextField(
            value = lastName,
            onValueChange = onLastNameChange,
            label = stringResource(R.string.sign_up_last_name_label),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next,
            ),
        )
    }
}
