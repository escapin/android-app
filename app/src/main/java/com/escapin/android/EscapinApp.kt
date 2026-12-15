package com.escapin.android

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import com.escapin.android.data.auth.AuthApi
import com.escapin.android.data.auth.AuthRepository
import com.escapin.android.data.auth.SessionManager
import com.escapin.android.data.auth.TokenStore
import com.escapin.android.data.friends.FriendsApi
import com.escapin.android.data.friends.FriendsRepository
import com.escapin.android.data.local.AppDatabase
import com.escapin.android.data.memory.MemoryApi
import com.escapin.android.data.memory.MemoryRepository
import com.escapin.android.data.network.ApiClient
import com.escapin.android.data.network.StableImageKeyInterceptor
import com.escapin.android.data.network.NetworkMonitor
import com.escapin.android.data.pin.PhotoPreparer
import com.escapin.android.data.pin.PinApi
import com.escapin.android.data.pin.PinRepository
import com.escapin.android.data.pin.PlaceResolver
import com.escapin.android.data.profile.AndroidImageFileReader
import com.escapin.android.data.profile.ProfileApi
import com.escapin.android.data.profile.ProfileRepository
import io.ktor.client.HttpClient

/** Application class that holds the shared HTTP client, session, local database and repositories */

class EscapinApp : Application(), SingletonImageLoader.Factory {
    // Loader used by every AsyncImage of the app
    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context).components { add(StableImageKeyInterceptor()) }.build()

    val tokenStore by lazy { TokenStore(this) }
    // Explicit types because sessionManager and httpClient refer to each other
    val sessionManager: SessionManager by lazy { SessionManager(tokenStore) { httpClient } }
    val httpClient: HttpClient by lazy { ApiClient.create(BuildConfig.API_BASE_URL, sessionManager) }
    val database by lazy { AppDatabase.create(this) }
    val networkMonitor by lazy { NetworkMonitor(this) }
    val authRepository by lazy { AuthRepository(AuthApi(httpClient), tokenStore) }
    val pinRepository by lazy {
        PinRepository(PinApi(httpClient), sessionManager, PhotoPreparer(this), PlaceResolver(this), database.pinDao())
    }
    val profileRepository by lazy {
        ProfileRepository(ProfileApi(httpClient), AndroidImageFileReader(this), database.profileDao())
    }
    val memoryRepository by lazy { MemoryRepository(MemoryApi(httpClient), database.pinDao()) }
    val friendsRepository: FriendsRepository by lazy { FriendsRepository(FriendsApi(httpClient), database.friendDao()) }
}
