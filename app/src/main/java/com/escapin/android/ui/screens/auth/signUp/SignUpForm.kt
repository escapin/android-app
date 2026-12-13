package com.escapin.android.ui.screens.auth.signUp

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.annotation.StringRes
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import com.escapin.android.R
import com.escapin.android.data.auth.SignUpError
import com.escapin.android.data.auth.SignUpRequest
import com.escapin.android.data.auth.UsernameRules
import com.escapin.android.data.auth.UsernameStatus
import com.escapin.android.data.auth.concernsFirstStep
import com.escapin.android.ui.components.AppButton
import com.escapin.android.ui.components.AppButtonSize
import com.escapin.android.ui.components.AppCheckbox
import com.escapin.android.ui.components.AppChip
import com.escapin.android.ui.components.AppChipVariant
import com.escapin.android.ui.components.AppTextField
import com.escapin.android.ui.screens.auth.NarrowWidthFraction
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.Spacing

private const val StepTransitionMs = 200
private const val MaxNameLength = 40
private const val PasswordMinLength = 8
private const val PasswordMaxLength = 128

private val EmailPattern = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]{2,}$")

/** Sign-up fields and actions */
@OptIn(ExperimentalLayoutApi::class)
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

    // An error with the email address or password was detected whilst submitting: you will be taken back to step 1 to correct it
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

    BackHandler(enabled = usernameStep) { onUsernameStepChange(false) } // System reset: returns to step 1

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
                    // Step 2
                    AppTextField(
                        value = username,
                        onValueChange = changeUsername,
                        label = stringResource(R.string.sign_up_username_label),
                        isError = effectiveStatus == UsernameStatus.Taken,
                        errorMessage = stringResource(R.string.sign_up_username_taken),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.None,
                            keyboardType = KeyboardType.Ascii,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(onDone = { submit() }),
                    )

                    UsernameStatusText(
                        status = effectiveStatus,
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
                                    onClick = { changeUsername(suggestion) },
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(Spacing.m))

                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                        AppTextField(
                            value = firstName,
                            onValueChange = { firstName = it.take(MaxNameLength) },
                            label = stringResource(R.string.sign_up_first_name_label),
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Next,
                            ),
                        )
                        AppTextField(
                            value = lastName,
                            onValueChange = { lastName = it.take(MaxNameLength) },
                            label = stringResource(R.string.sign_up_last_name_label),
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Next,
                            ),
                        )
                    }

                } else {
                    // Step 1
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                        AppTextField(
                            value = email,
                            onValueChange = {
                                email = it
                                onClearError()
                            },
                            label = stringResource(R.string.auth_email_label),
                            isError = emailErrorRes != null,
                            errorMessage = emailErrorRes?.let { stringResource(it) },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Next,
                            ),
                        )
                        AppTextField(
                            value = password,
                            onValueChange = {
                                password = it.take(PasswordMaxLength)
                                onClearError()
                            },
                            label = stringResource(R.string.auth_password_label),
                            isPassword = true,
                            isError = passwordErrorRes != null,
                            errorMessage = passwordErrorRes?.let { stringResource(it) },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { goToUsername() }),
                        )
                    }

                    Spacer(Modifier.height(Spacing.xs))

                    AppCheckbox(
                        checked = termsAccepted,
                        onCheckedChange = { termsAccepted = it },
                        label = stringResource(R.string.sign_up_terms),
                        labelSize = typography.labelSmall,
                        modifier = Modifier.padding(top = Spacing.s),
                    )

                    AppCheckbox(
                        checked = newsLetter,
                        onCheckedChange = { newsLetter = it },
                        label = stringResource(R.string.sign_up_newsletter),
                        labelSize = typography.labelSmall,
                        modifier = Modifier.padding(top = Spacing.s),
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

@Composable
private fun UsernameStatusText(status: UsernameStatus, modifier: Modifier = Modifier) {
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
private fun SignUpError.messageRes(): Int = when (this) {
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
