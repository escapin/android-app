package com.escapin.android.ui.screens.auth.signIn

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import com.escapin.android.R
import com.escapin.android.data.auth.SignInError
import com.escapin.android.ui.components.AppButton
import com.escapin.android.ui.components.AppButtonSize
import com.escapin.android.ui.components.AppTextField
import com.escapin.android.ui.screens.auth.components.NarrowWidthFraction
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.Spacing

/** Sign-in form with email, password and forgot password link */

@Composable
fun SignInForm(
    onSignIn: (email: String, password: String) -> Unit,
    onForgotPassword: () -> Unit,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
    signInError: SignInError? = null,
    onClearError: () -> Unit = {},
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    val canSubmit = email.isNotBlank() && password.isNotEmpty()
    val submit = { if (canSubmit && !loading) onSignIn(email.trim(), password) }

    val colors = AppTheme.colors
    val typography = AppTheme.typography

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.xl)
                .padding(top = Spacing.m),
        ) {
            Text(
                text = stringResource(R.string.sign_in_title),
                style = typography.displaySmall,
                color = colors.ink,
            )
            Text(
                text = stringResource(R.string.sign_in_subtitle),
                style = typography.bodyLarge,
                color = colors.textSecondary,
            )

            Spacer(Modifier.height(Spacing.m))

            Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                AppTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        onClearError()
                    },
                    label = stringResource(R.string.auth_email_label),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                )

                AppTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        onClearError()
                    },
                    label = stringResource(R.string.auth_password_label),
                    isPassword = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                )
            }

            if (signInError != null) {
                Text(
                    text = stringResource(signInError.messageRes()),
                    modifier = Modifier.padding(top = Spacing.s),
                    style = typography.bodySmall,
                    color = colors.error,
                )
            }

            Text(
                text = stringResource(R.string.sign_in_forgot_password),
                modifier = Modifier
                    .align(Alignment.End)
                    .clickable(role = Role.Button, onClick = onForgotPassword)
                    .padding(vertical = Spacing.s),
                style = typography.titleMedium,
                color = colors.primary,
            )
        }

        Spacer(Modifier.height(Spacing.s))

        AppButton(
            text = stringResource(R.string.sign_in_submit),
            onClick = submit,
            modifier = Modifier.fillMaxWidth(NarrowWidthFraction),
            size = AppButtonSize.L,
            enabled = canSubmit,
            loading = loading,
        )

        Spacer(Modifier.height(Spacing.m))
    }
}

@StringRes
private fun SignInError.messageRes(): Int = when (this) {
    SignInError.InvalidCredentials -> R.string.sign_in_error_invalid_credentials
    SignInError.RateLimited -> R.string.sign_in_error_rate_limited
    SignInError.Network -> R.string.sign_in_error_network
    SignInError.Server -> R.string.sign_in_error_server
    SignInError.GithubFailed -> R.string.auth_github_failed
    SignInError.GoogleFailed -> R.string.auth_google_failed
    SignInError.GoogleNoAccount -> R.string.auth_google_no_account
    SignInError.GoogleEmailTaken -> R.string.auth_google_email_taken
    SignInError.Unknown -> R.string.sign_in_error_unknown
}

@Preview(showBackground = true, name = "Sign-in form")
@Composable
private fun SignInFormPreview() {
    AppTheme {
        SignInForm(
            onSignIn = { _, _ -> },
            onForgotPassword = {},
        )
    }
}
