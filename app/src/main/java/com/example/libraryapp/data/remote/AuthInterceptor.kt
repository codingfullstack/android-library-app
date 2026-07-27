package com.example.libraryapp.data.remote

import com.example.libraryapp.data.local.TokenManager
import okhttp3.Interceptor
import okhttp3.Response

class AuthInterceptor(
    private val tokenManager: TokenManager
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val token = tokenManager.getToken()

        val requestBuilder = chain.request()
            .newBuilder()
            .addHeader("Accept", "application/json")

        val requestHadBearerToken = !token.isNullOrBlank()

        if (requestHadBearerToken) {
            requestBuilder.addHeader("Authorization", "Bearer $token")
        }

        val request = requestBuilder.build()
        val response = chain.proceed(request)

        if (shouldClearStoredSessionToken(requestHadBearerToken, response.code, request.url.encodedPath)) {
            tokenManager.clearToken()
            SessionExpiredSignal.publishOnce()
        }

        return response
    }
}






