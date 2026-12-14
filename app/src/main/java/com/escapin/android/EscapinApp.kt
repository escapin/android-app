package com.escapin.android

import com.escapin.android.data.auth.SessionManager
import com.escapin.android.data.pin.PhotoPreparer
import com.escapin.android.data.pin.PinApi
import com.escapin.android.data.pin.PinRepository
import com.escapin.android.data.pin.PlaceResolver
import android.app.Application
import com.escapin.android.data.auth.AuthApi
import com.escapin.android.data.auth.AuthRepository
import com.escapin.android.data.auth.TokenStore
import com.escapin.android.data.network.ApiClient

/** Application class that holds shared objects: HTTP client, TokenStore and repositories */

class EscapinApp : Application() {
    val httpClient by lazy { ApiClient.create(BuildConfig.API_BASE_URL) }
    val tokenStore by lazy { TokenStore(this) }
    val authRepository by lazy { AuthRepository(AuthApi(httpClient), tokenStore) }
    val sessionManager by lazy { SessionManager(AuthApi(httpClient), tokenStore) }
    val pinRepository by lazy {
        PinRepository(PinApi(httpClient), sessionManager, PhotoPreparer(this), PlaceResolver(this))
    }
}
