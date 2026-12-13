package com.escapin.android.data.auth

import android.os.Build
import com.escapin.android.data.network.ApiError
import com.escapin.android.data.network.ApiResult
import kotlinx.coroutines.CancellationException

sealed interface SignUpOutcome {
    data class Success(val user: UserDto) : SignUpOutcome
    data class Failure(val error: SignUpError) : SignUpOutcome
}

sealed interface SignInOutcome {
    data object Success : SignInOutcome
    data class Failure(val error: SignInError) : SignInOutcome
}

class AuthRepository(
    private val api: AuthApi,
    private val tokenStore: TokenStore,
) {
    suspend fun checkUsername(username: String): UsernameStatus =
        when (val result = api.isPseudoAvailable(username)) {
            is ApiResult.Success ->
                if (result.value.available) UsernameStatus.Available else UsernameStatus.Taken

            is ApiResult.Failure -> {
                val error = result.error
                // 422 = Username reserved (admin, ...) or format not accepted
                if (error is ApiError.Http && error.status == 422) UsernameStatus.Taken else UsernameStatus.Idle
            }
        }

    /**
     * 1. POST /users
     * 2. POST /sessions (auto login)
     * 3. stored tokens
     */
    suspend fun signUp(request: SignUpRequest): SignUpOutcome {
        val email = request.email.trim().lowercase()

        val user = when (
            val registered = api.register(
                RegisterBody(
                    pseudo = request.username,
                    email = email,
                    password = request.password,
                    name = request.firstName,
                    surname = request.lastName,
                    cguAccepted = true, // Is required in the form (step 1)
                ),
            )
        ) {
            is ApiResult.Failure -> return SignUpOutcome.Failure(registered.error.toSignUpError())
            is ApiResult.Success -> registered.value
        }

        val tokens = when (val login = api.login(LoginBody(email, request.password, deviceName()))) {
            is ApiResult.Failure -> return SignUpOutcome.Failure(SignUpError.AccountCreatedLoginFailed)
            is ApiResult.Success -> login.value
        }

        try {
            tokenStore.save(tokens)

        } catch (e: CancellationException) {
            throw e

        } catch (_: Exception) {
            return SignUpOutcome.Failure(SignUpError.AccountCreatedLoginFailed)
        }
        return SignUpOutcome.Success(user)
    }

    /** POST /sessions */
    suspend fun signIn(email: String, password: String): SignInOutcome =
        finishLogin(api.login(LoginBody(email.trim().lowercase(), password, deviceName())))

    /** POST /auth/github/exchange */
    suspend fun signInWithGithubCode(code: String): SignInOutcome =
        finishLogin(api.exchangeGithubCode(GithubExchangeBody(code, deviceName())))

    private fun finishLogin(result: ApiResult<TokenDto>): SignInOutcome {
        val tokens = when (result) {
            is ApiResult.Failure -> return SignInOutcome.Failure(result.error.toSignInError())
            is ApiResult.Success -> result.value
        }
        return try {
            tokenStore.save(tokens)
            SignInOutcome.Success
        } catch (_: Exception) {
            SignInOutcome.Failure(SignInError.Unknown)
        }
    }

    private fun deviceName(): String {
        return "${Build.MANUFACTURER} ${Build.MODEL}".trim().take(100)
    }
}

private fun ApiError.toSignUpError(): SignUpError = when (this) {
    ApiError.Network -> SignUpError.Network
    ApiError.Unknown -> SignUpError.Unknown
    is ApiError.Http -> when {
        status == 429 -> SignUpError.RateLimited
        status >= 500 -> SignUpError.Server
        code == "email_taken" -> SignUpError.EmailTaken
        code == "pseudo_taken" || code == "account_exists" -> SignUpError.UsernameTaken
        code == "compromised_password" -> SignUpError.CompromisedPassword
        code == "validation_failed" -> when (fields.firstOrNull()?.field) {
            "email" -> SignUpError.InvalidEmail
            "password" -> SignUpError.InvalidPassword
            "pseudo" -> SignUpError.UsernameTaken // format refusé ou pseudo réservé
            else -> SignUpError.Unknown
        }
        else -> SignUpError.Unknown
    }
}

private fun ApiError.toSignInError(): SignInError = when (this) {
    ApiError.Network -> SignInError.Network
    ApiError.Unknown -> SignInError.Unknown
    is ApiError.Http -> when {
        status == 429 -> SignInError.RateLimited
        status >= 500 -> SignInError.Server
        code == "invalid_login_code" -> SignInError.GithubFailed
        status == 401 -> SignInError.InvalidCredentials
        else -> SignInError.Unknown
    }
}
