package com.escapin.android

import com.escapin.android.data.auth.SessionManager
import com.escapin.android.data.pin.PhotoPreparer
import com.escapin.android.data.pin.PinApi
import com.escapin.android.data.pin.PinRepository
import com.escapin.android.data.pin.PlaceResolver
import android.app.Application
import io.ktor.client.HttpClient
import com.escapin.android.data.amis.AmisApi
import com.escapin.android.data.amis.AmisRepository
import com.escapin.android.data.auth.AuthApi
import com.escapin.android.data.auth.AuthRepository
import com.escapin.android.data.auth.TokenStore
import com.escapin.android.data.network.ApiClient
import com.escapin.android.data.profil.LecteurImageAndroid
import com.escapin.android.data.profil.ProfilApi
import com.escapin.android.data.profil.ProfilRepository
import com.escapin.android.data.souvenir.SouvenirApi
import com.escapin.android.data.souvenir.SouvenirRepository

/**
 * Application class that holds shared objects: HTTP client, TokenStore and repositories.
 * Only one SessionManager for the whole app: two parallel refreshes would sign the user out
 */
class EscapinApp : Application() {
    val tokenStore by lazy { TokenStore(this) }
    // Types écrits en entier : sessionManager et httpClient se citent l'un l'autre, et Kotlin
    // ne peut pas deviner leur type tout seul (« Type checking has run into a recursive problem »).
    val sessionManager: SessionManager by lazy { SessionManager(tokenStore) { httpClient } }
    val httpClient: HttpClient by lazy { ApiClient.create(BuildConfig.API_BASE_URL, sessionManager) }
    val authRepository by lazy { AuthRepository(AuthApi(httpClient), tokenStore) }
    val pinRepository by lazy {
        PinRepository(PinApi(httpClient), sessionManager, PhotoPreparer(this), PlaceResolver(this))
    }
    val profilRepository by lazy { ProfilRepository(ProfilApi(httpClient), LecteurImageAndroid(this)) }
    val souvenirRepository by lazy { SouvenirRepository(SouvenirApi(httpClient)) }
    val amisRepository: AmisRepository by lazy { AmisRepository(AmisApi(httpClient)) }
}
