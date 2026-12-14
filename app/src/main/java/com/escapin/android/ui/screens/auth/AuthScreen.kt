package com.escapin.android.ui.screens.auth

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.escapin.android.R
import com.escapin.android.data.auth.SignInError
import com.escapin.android.data.auth.SignUpError
import com.escapin.android.data.auth.SignUpRequest
import com.escapin.android.data.auth.UsernameStatus
import com.escapin.android.ui.components.AppSegmentedControl
import com.escapin.android.ui.screens.auth.components.AuthHeader
import com.escapin.android.ui.screens.auth.components.NarrowWidthFraction
import com.escapin.android.ui.screens.auth.components.OrDivider
import com.escapin.android.ui.screens.auth.components.SocialSignInButtons
import com.escapin.android.ui.screens.auth.signIn.SignInForm
import com.escapin.android.ui.screens.auth.signUp.SignUpForm
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.Spacing

/** Login and sign-up screen with a mode switch and social buttons */

private const val TransitionDurationMs = 300

enum class AuthMode { SignIn, SignUp }

@Composable
fun AuthScreen(
    onSignIn: (email: String, password: String) -> Unit,
    onForgotPassword: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onGitHubSignIn: () -> Unit,
    onSignUp: (SignUpRequest) -> Unit,
    modifier: Modifier = Modifier,
    signInLoading: Boolean = false,
    signUpLoading: Boolean = false,
    usernameStatus: UsernameStatus = UsernameStatus.Idle,
    onUsernameChange: (String) -> Unit = {},
    signUpError: SignUpError? = null,
    onClearSignUpError: () -> Unit = {},
    signInError: SignInError? = null,
    onClearSignInError: () -> Unit = {},
) {
    var mode by rememberSaveable { mutableStateOf(AuthMode.SignIn) }

    var usernameStep by rememberSaveable { mutableStateOf(false) }
    val showAuthChoices = !(mode == AuthMode.SignUp && usernameStep)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppTheme.colors.backgroundWarm)
            .imePadding()
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AuthHeader()

        AnimatedVisibility(
            visible = showAuthChoices,
            modifier = Modifier.fillMaxWidth(NarrowWidthFraction),
        ) {
            AppSegmentedControl(
                options = listOf(stringResource(R.string.auth_tab_sign_in), stringResource(R.string.auth_tab_sign_up)),
                selectedIndex = mode.ordinal,
                onSelect = { mode = AuthMode.entries[it] },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Column(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
            AnimatedContent(
                targetState = mode,
                transitionSpec = {
                    val direction = if (targetState > initialState) 1 else -1
                    (fadeIn(tween(TransitionDurationMs)) +
                            slideInHorizontally(tween(TransitionDurationMs)) { direction * it / 4 }) togetherWith
                            (fadeOut(tween(TransitionDurationMs)) +
                                    slideOutHorizontally(tween(TransitionDurationMs)) { -direction * it / 4 })
                },
                label = "authForm",
            ) { target ->
                when (target) {
                    AuthMode.SignIn -> SignInForm(
                        onSignIn = onSignIn,
                        onForgotPassword = onForgotPassword,
                        loading = signInLoading,
                        signInError = signInError,
                        onClearError = onClearSignInError,
                    )
                    AuthMode.SignUp -> SignUpForm(
                        onSignUp = onSignUp,
                        usernameStep = usernameStep,
                        onUsernameStepChange = { usernameStep = it },
                        usernameStatus = usernameStatus,
                        onUsernameChange = onUsernameChange,
                        loading = signUpLoading,
                        signUpError = signUpError,
                        onClearError = onClearSignUpError,
                    )
                }
            }
        }

        AnimatedVisibility(visible = showAuthChoices) {
            Column(
                modifier = Modifier.collapseWithKeyboard(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                OrDivider(
                    modifier = Modifier
                        .padding(horizontal = Spacing.xl)
                        .padding(vertical = Spacing.m),
                )
                SocialSignInButtons(
                    onGoogleClick = onGoogleSignIn,
                    onGitHubClick = onGitHubSignIn,
                    modifier = Modifier.padding(horizontal = Spacing.xl),
                )
                Spacer(Modifier.height(Spacing.xl))
            }
        }
    }
}

/** Shrinks the block when the keyboard opens so it does not push the form up */
@Composable
private fun Modifier.collapseWithKeyboard(): Modifier {
    val ime = WindowInsets.ime
    val navigationBars = WindowInsets.navigationBars

    return this
        .clipToBounds()
        .layout { measurable, constraints ->
            val placeable = measurable.measure(constraints)
            val keyboardRise = (ime.getBottom(this) - navigationBars.getBottom(this)).coerceAtLeast(0)
            val height = (placeable.height - keyboardRise).coerceAtLeast(0)
            layout(placeable.width, height) { placeable.place(0, 0) }
        }
}

@Preview(showBackground = true, showSystemUi = true, name = "Auth")
@Composable
private fun AuthScreenPreview() {
    AppTheme {
        AuthScreen(
            onSignIn = { _, _ -> },
            onForgotPassword = {},
            onGoogleSignIn = {},
            onGitHubSignIn = {},
            onSignUp = {},
        )
    }
}
