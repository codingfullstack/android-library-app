package com.example.libraryapp.data.remote

import com.example.libraryapp.data.local.SessionTokenStore
import com.example.libraryapp.util.SessionDebug
import okhttp3.Interceptor
import okhttp3.Response
import org.json.JSONObject

class AuthInterceptor(
    private val tokenManager: SessionTokenStore
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val token = tokenManager.getToken()
        val requestGeneration = tokenManager.currentSessionGeneration()

        val requestBuilder = chain.request()
            .newBuilder()
            .addHeader("Accept", "application/json")

        val requestHadBearerToken = !token.isNullOrBlank()

        if (requestHadBearerToken) {
            requestBuilder.addHeader("Authorization", "Bearer $token")
        }

        val request = requestBuilder.build()
        val response = chain.proceed(request)

        if (shouldInvalidateAuthenticatedSession(
                requestHadBearerToken = requestHadBearerToken,
                responseStatusCode = response.code,
                encodedPath = request.url.encodedPath,
                errorCode = response.sessionInvalidationErrorCode()
            )
        ) {
            SessionDebug.log(
                "${response.code} received: request=${request.url.encodedPath}, generation=$requestGeneration"
            )
            SessionExpiredSignal.requestInvalidation(
                generation = requestGeneration,
                encodedPath = request.url.encodedPath,
                reason = response.code.toString()
            )
            response.close()
            throw SessionExpiredException(requestGeneration)
        }

        return response
    }

    private fun Response.sessionInvalidationErrorCode(): String? {
        if (code != 403) {
            return null
        }

        return runCatching {
            val errorBody = peekBody(1024).string()

            runCatching { JSONObject(errorBody).optString("code").takeIf { it.isNotBlank() } }
                .getOrNull()
                ?: Regex("\"code\"\\s*:\\s*\"([^\"]+)\"")
                    .find(errorBody)
                    ?.groupValues
                    ?.getOrNull(1)
        }.getOrNull()
    }
}






