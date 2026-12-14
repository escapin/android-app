package com.escapin.android.data.network

import coil3.intercept.Interceptor
import coil3.request.ImageResult

/** Caches images without the temporary signature of their URL, so they do not blink on reload */

class StableImageKeyInterceptor : Interceptor {
    override suspend fun intercept(chain: Interceptor.Chain): ImageResult {
        val url = (chain.request.data as? String)?.takeIf {
            it.startsWith("http")
        } ?: return chain.proceed()

        val key = url.substringBefore('?')
        val request = chain.request.newBuilder().memoryCacheKey(key).diskCacheKey(key).build()

        return chain.withRequest(request).proceed()
    }
}