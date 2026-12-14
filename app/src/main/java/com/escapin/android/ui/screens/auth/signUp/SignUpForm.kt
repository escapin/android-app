package com.escapin.android.ui.screens.auth.signUp

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.escapin.android.R
import com.escapin.android.data.auth.SignUpError
import com.escapin.android.data.auth.SignUpRequest
import com.escapin.android.data.auth.UsernameRules
import com.escapin.android.data.auth.UsernameStatus
import com.escapin.android.data.auth.concernsFirstStep
import com.escapin.android.ui.components.AppButton
import com.escapin.android.ui.components.AppButtonSize
import com.escapin.android.ui.screens.auth.components.NarrowWidthFraction
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.Spacing

/** Two-step sign-up form: credentials first, then username and name */

private const val StepTransitionMs = 200
private const val MaxNameLength = 40
private const val PasswordMinLength = 8
private const val PasswordMaxLength = 128

private val EmailPattern = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]{2,}$")

@Composable
fun SignUpForm(
    onSignUp: (SignUpRequest) -> Unit,
    usernameStep: Boolean,
    onUsernameStepChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    usernameStatus: UsernameStatus = UsernameStatus.Idle,
    onUsernameChange: (String) -> Unit = {},
    loading: Boolean = false,
    signUpError: SignUpError? = null,
    onClearError: () -> Unit = {},
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var termsAccepted by rememberSaveable { mutableStateOf(false) }
    var newsLetter by rememberSaveable { mutableStateOf(false) }
    var firstName by rememberSaveable { mutableStateOf("") }
    var lastName by rememberSaveable { mutableStateOf("") }
    var username by rememberSaveable { mutableStateOf("") }

    var passwordTouched by rememberSaveable { mutableStateOf(false) }
    val passwordLength = password.codePointCount(0, password.length)
    val passwordTooShort = passwordLength < PasswordMinLength

    val canContinue = EmailPattern.matches(email.trim()) && password.isNotEmpty() && termsAccepted

    val emailErrorRes: Int? = when (signUpError) {
        SignUpError.EmailTaken -> R.string.sign_up_error_email_taken
        SignUpError.InvalidEmail -> R.string.sign_up_error_email_invalid
        else -> null
    }
    val passwordErrorRes: Int? = when {
        signUpError == SignUpError.CompromisedPassword -> R.string.sign_up_error_password_compromised
        signUpError == SignUpError.InvalidPassword -> R.string.sign_up_error_password_invalid
        passwordTouched && passwordTooShort -> R.string.sign_up_error_password_too_short
        else -> null
    }

    val generalErrorRes: Int? = signUpError
        ?.takeIf { !it.concernsFirstStep() && it != SignUpError.UsernameTaken }
        ?.messageRes()

    // Email or password errors come back after submit, so go back to step 1 to fix them
    LaunchedEffect(signUpError) {
        if (signUpError?.concernsFirstStep() == true) onUsernameStepChange(false)
    }

    val usernameValid = UsernameRules.isValid(username)
    val effectiveStatus = if (usernameValid) usernameStatus else UsernameStatus.Idle
    val canSubmit = usernameValid &&
            (effectiveStatus == UsernameStatus.Idle || effectiveStatus == UsernameStatus.Available)

    val suggestions = remember(firstName, lastName, email) {
        UsernameRules.suggest(firstName, lastName, email)
    }

    val goToUsername: () -> Unit = {
        if (canContinue) {
            if (passwordTooShort) passwordTouched = true else onUsernameStepChange(true)
        }
    }

    val submit: () -> Unit = {
        if (canSubmit && !loading) {
            onSignUp(
                SignUpRequest(
                    username = username,
                    email = email.trim(),
                    password = password,
                    firstName = firstName.trim().ifEmpty { null },
                    lastName = lastName.trim().ifEmpty { null },
                    newsletter = newsLetter,
                ),
            )
        }
    }

    val changeUsername: (String) -> Unit = { raw ->
        val cleaned = UsernameRules.sanitize(raw)
        if (cleaned != username) {
            username = cleaned
            onUsernameChange(cleaned)
        }
    }

    BackHandler(enabled = usernameStep) { onUsernameStepChange(false) }

    val colors = AppTheme.colors
    val typography = AppTheme.typography

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnimatedContent(
            targetState = usernameStep,
            transitionSpec = { fadeIn(tween(StepTransitionMs)) togetherWith fadeOut(tween(StepTransitionMs)) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.xl)
                .padding(top = Spacing.m),
            label = "signUpStep",
        ) { step ->
            Column {
                Text(
                    text = stringResource(if (step) R.string.sign_up_username_title else R.string.sign_up_title),
                    style = typography.displaySmall,
                    color = colors.ink,
                )

                Text(
                    text = stringResource(if (step) R.string.sign_up_username_subtitle else R.string.sign_up_subtitle),
                    style = typography.bodyLarge,
                    color = colors.textSecondary,
                )

                Spacer(Modifier.height(Spacing.m))

                if (step) {
                    SignUpUsernameStep(
                        username = username,
                        onUsernameChange = changeUsername,
                        status = effectiveStatus,
                        suggestions = suggestions,
                        onDone = submit,
                        firstName = firstName,
                        onFirstNameChange = { firstName = it.take(MaxNameLength) },
                        lastName = lastName,
                        onLastNameChange = { lastName = it.take(MaxNameLength) },
                    )

                } else {
                    SignUpCredentialsStep(
                        email = email,
                        onEmailChange = {
                            email = it
                            onClearError()
                        },
                        emailError = emailErrorRes?.let { stringResource(it) },
                        password = password,
                        onPasswordChange = {
                            password = it.take(PasswordMaxLength)
                            onClearError()
                        },
                        passwordError = passwordErrorRes?.let { stringResource(it) },
                        onDone = goToUsername,
                        termsAccepted = termsAccepted,
                        onTermsChange = { termsAccepted = it },
                        newsletter = newsLetter,
                        onNewsletterChange = { newsLetter = it },
                    )
                }
            }
        }

        if (generalErrorRes != null) {
            Text(
                text = stringResource(generalErrorRes),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.xl)
                    .padding(top = Spacing.s),
                style = typography.bodySmall,
                color = colors.error,
            )
        }

        Spacer(Modifier.height(Spacing.m))

        AppButton(
            text = stringResource(if (usernameStep) R.string.sign_up_submit else R.string.sign_up_next),
            onClick = if (usernameStep) submit else goToUsername,
            modifier = Modifier.fillMaxWidth(NarrowWidthFraction),
            size = AppButtonSize.L,
            enabled = if (usernameStep) canSubmit else canContinue,
            loading = loading,
        )

        Spacer(Modifier.height(Spacing.m))
    }
}

@Preview(showBackground = true, name = "SignUp - Step 1")
@Composable
private fun SignUpFormCredentialsPreview() {
    AppTheme {
        SignUpForm(
            onSignUp = {},
            usernameStep = false,
            onUsernameStepChange = {},
        )
    }
}

@Preview(showBackground = true, name = "SignUp - Step 2")
@Composable
private fun SignUpFormUsernamePreview() {
    AppTheme {
        SignUpForm(
            onSignUp = {},
            usernameStep = true,
            onUsernameStepChange = {},
            usernameStatus = UsernameStatus.Available,
        )
    }
}
