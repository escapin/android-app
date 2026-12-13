package com.escapin.android

import android.app.Application
import com.escapin.android.data.auth.AuthApi
import com.escapin.android.data.auth.AuthRepository
import com.escapin.android.data.auth.TokenStore
import com.escapin.android.data.network.ApiClient

/**
 * For object sharing (HTTP client, TokenStore, AuthRepository)
 */

class EscapinApp : Application() {
    val httpClient by lazy { ApiClient.create(BuildConfig.API_BASE_URL) }
    val tokenStore by lazy { TokenStore(this) }
    val authRepository by lazy { AuthRepository(AuthApi(httpClient), tokenStore) }
}