package com.escapin.android.ui.screens.auth.signUp

import androidx.annotation.StringRes
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.escapin.android.R
import com.escapin.android.data.auth.SignUpError
import com.escapin.android.data.auth.UsernameStatus
import com.escapin.android.ui.theme.AppTheme

/** Status line under the username field and sign-up error messages */

@Composable
internal fun UsernameStatusText(status: UsernameStatus, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors

    val (text, color) = when (status) {
        UsernameStatus.Checking -> stringResource(R.string.sign_up_username_checking) to colors.textSecondary
        UsernameStatus.Available -> stringResource(R.string.sign_up_username_available) to colors.success
        else -> return
    }

    Text(
        text = text,
        modifier = modifier,
        style = AppTheme.typography.bodySmall,
        color = color,
    )
}

@StringRes
internal fun SignUpError.messageRes(): Int = when (this) {
    SignUpError.EmailTaken -> R.string.sign_up_error_email_taken
    SignUpError.InvalidEmail -> R.string.sign_up_error_email_invalid
    SignUpError.InvalidPassword -> R.string.sign_up_error_password_invalid
    SignUpError.CompromisedPassword -> R.string.sign_up_error_password_compromised
    SignUpError.UsernameTaken -> R.string.sign_up_username_taken
    SignUpError.RateLimited -> R.string.sign_up_error_rate_limited
    SignUpError.Network -> R.string.sign_up_error_network
    SignUpError.Server -> R.string.sign_up_error_server
    SignUpError.AccountCreatedLoginFailed -> R.string.sign_up_error_login_failed
    SignUpError.Unknown -> R.string.sign_up_error_unknown
}
