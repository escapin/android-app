package com.escapin.android.data.auth

/** Tokens kept in memory, shared by the tests that need a [SessionManager] */
class InMemoryTokenStorage(
    var access: String? = "access-1",
    var refresh: String? = "refresh-1",
    var expired: Boolean = false,
) : TokenStorage {
    override fun accessToken() = access
    override fun refreshToken() = refresh
    override fun isAccessTokenExpired() = expired
    override fun save(tokens: TokenDto) {
        access = tokens.accessToken
        refresh = tokens.refreshToken
        expired = false
    }
    override fun clear() {
        access = null
        refresh = null
    }
}
