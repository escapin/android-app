package com.escapin.android

import android.app.Application
import io.ktor.client.HttpClient
import com.escapin.android.data.amis.AmisApi
import com.escapin.android.data.amis.AmisRepository
import com.escapin.android.data.auth.AuthApi
import com.escapin.android.data.auth.AuthRepository
import com.escapin.android.data.auth.SessionManager
import com.escapin.android.data.auth.TokenStore
import com.escapin.android.data.network.ApiClient
import com.escapin.android.data.pin.PhotoPreparer
import com.escapin.android.data.pin.PinApi
import com.escapin.android.data.pin.PinRepository
import com.escapin.android.data.pin.PlaceResolver
import com.escapin.android.data.profil.LecteurImageAndroid
import com.escapin.android.data.profil.ProfilApi
import com.escapin.android.data.profil.ProfilRepository
import com.escapin.android.data.souvenir.SouvenirApi
import com.escapin.android.data.souvenir.SouvenirRepository

/**
 * For object sharing (HTTP client, TokenStore, repositories)
 *
 * [sessionManager] ajoute le token à toutes les requêtes de [httpClient] et le renouvelle :
 * les autres pages (amis, carte, souvenirs…) n'ont qu'à utiliser [httpClient].
 * Un seul [SessionManager] pour toute l'app : deux refresh en parallèle déconnecteraient l'utilisateur.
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
