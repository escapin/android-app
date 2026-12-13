package com.escapin.android

import android.app.Application
import com.escapin.android.di.AppContainer

/**
 * For object sharing (HTTP client, TokenStore, AuthRepository)
 */

class EscapinApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
