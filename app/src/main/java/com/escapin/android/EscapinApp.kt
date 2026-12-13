package com.escapin.android

import android.app.Application
import io.ktor.client.HttpClient
import com.escapin.android.data.auth.AuthApi
import com.escapin.android.data.auth.AuthRepository
import com.escapin.android.data.auth.SessionManager
import com.escapin.android.data.auth.TokenStore
import com.escapin.android.data.network.ApiClient
import com.escapin.android.data.profil.LecteurImageAndroid
import com.escapin.android.data.profil.ProfilApi
import com.escapin.android.data.profil.ProfilRepository
import com.escapin.android.data.souvenir.SouvenirApi
import com.escapin.android.data.souvenir.SouvenirRepository

class EscapinApp : Application() {
    val tokenStore by lazy { TokenStore(this) }

    val sessionManager: SessionManager by lazy { SessionManager(tokenStore) { httpClient } }
    val httpClient: HttpClient by lazy { ApiClient.create(BuildConfig.API_BASE_URL, sessionManager) }
    val authRepository by lazy { AuthRepository(AuthApi(httpClient), tokenStore) }
    val profilRepository by lazy { ProfilRepository(ProfilApi(httpClient), LecteurImageAndroid(this)) }
    val souvenirRepository by lazy { SouvenirRepository(SouvenirApi(httpClient)) }
}
