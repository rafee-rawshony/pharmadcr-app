package com.pharmadcr.app.data.remote

import com.pharmadcr.app.data.local.SessionManager
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response

// Automatically attaches JWT Bearer token to every outgoing API request
class AuthInterceptor(
    private val sessionManager: SessionManager
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val token = runBlocking { sessionManager.getToken() }

        val requestBuilder = originalRequest.newBuilder()
            .header("Accept", "application/json")

        // Attach Authorization header only when user is logged in
        if (!token.isNullOrBlank()) {
            requestBuilder.header("Authorization", "Bearer $token")
        }

        return chain.proceed(requestBuilder.build())
    }
}
