package com.example.libraryapp

import com.example.libraryapp.data.local.SessionTokenStore
import com.example.libraryapp.data.remote.AuthInterceptor
import com.example.libraryapp.data.remote.SessionExpiredException
import com.example.libraryapp.data.remote.SessionExpiredSignal
import java.util.concurrent.TimeUnit
import okhttp3.Call
import okhttp3.Connection
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AuthInterceptorSessionExpirationTest {

    @Before
    fun resetSessionExpiredSignal() {
        SessionExpiredSignal.reset()
    }

    @Test
    fun `authenticated protected 401 publishes unauthenticated state without clearing token in interceptor`() {
        val tokenStore = FakeTokenStore("active-token")
        SessionExpiredSignal.activateGeneration(tokenStore.currentSessionGeneration())
        val chain = FakeChain("/api/auth/me", 401)

        assertThrows(SessionExpiredException::class.java) {
            AuthInterceptor(tokenStore).intercept(chain)
        }

        assertEquals(0, tokenStore.clearCount)
        assertTrue(tokenStore.isLoggedIn())
        assertTrue(SessionExpiredSignal.isExpired.value)
        assertEquals(1L, SessionExpiredSignal.invalidation.value?.generation)
        assertEquals("Bearer active-token", chain.proceededRequest?.header("Authorization"))
    }

    @Test
    fun `concurrent style protected 401 responses request invalidation once without clearing token`() {
        val tokenStore = FakeTokenStore("active-token", retainTokenForInFlightRequests = true)
        SessionExpiredSignal.activateGeneration(tokenStore.currentSessionGeneration())
        val interceptor = AuthInterceptor(tokenStore)

        repeat(5) {
            assertThrows(SessionExpiredException::class.java) {
                interceptor.intercept(FakeChain("/api/auth/books", 401))
            }
        }

        assertEquals(0, tokenStore.clearCount)
        assertTrue(SessionExpiredSignal.isExpired.value)
        assertEquals(1L, SessionExpiredSignal.invalidation.value?.generation)
    }

    @Test
    fun `login 401 remains a form error and does not clear active session`() {
        val tokenStore = FakeTokenStore("active-token")
        SessionExpiredSignal.activateGeneration(tokenStore.currentSessionGeneration())
        val response = AuthInterceptor(tokenStore).intercept(FakeChain("/api/auth/login", 401))

        assertEquals(401, response.code)
        assertEquals(0, tokenStore.clearCount)
        assertTrue(tokenStore.isLoggedIn())
        assertFalse(SessionExpiredSignal.isExpired.value)
    }

    @Test
    fun `public 401 without bearer token does not expire session`() {
        val tokenStore = FakeTokenStore(null)
        val response = AuthInterceptor(tokenStore).intercept(FakeChain("/api/libraries/public", 401))

        assertEquals(401, response.code)
        assertEquals(0, tokenStore.clearCount)
        assertFalse(SessionExpiredSignal.isExpired.value)
    }

    @Test
    fun `account inactive 403 expires authenticated protected session`() {
        val tokenStore = FakeTokenStore("active-token")
        SessionExpiredSignal.activateGeneration(tokenStore.currentSessionGeneration())

        assertThrows(SessionExpiredException::class.java) {
            AuthInterceptor(tokenStore).intercept(
                FakeChain(
                    encodedPath = "/api/auth/loans/active",
                    responseCode = 403,
                    responseBody = """{"message":"Account is inactive.","code":"account_inactive"}"""
                )
            )
        }

        assertEquals(0, tokenStore.clearCount)
        assertTrue(tokenStore.isLoggedIn())
        assertTrue(SessionExpiredSignal.isExpired.value)
    }

    @Test
    fun `ordinary 403 remains an authorization error and does not expire session`() {
        val tokenStore = FakeTokenStore("active-token")
        SessionExpiredSignal.activateGeneration(tokenStore.currentSessionGeneration())
        val response = AuthInterceptor(tokenStore).intercept(
            FakeChain(
                encodedPath = "/api/auth/loans/active",
                responseCode = 403,
                responseBody = """{"message":"Forbidden","code":"forbidden"}"""
            )
        )

        assertEquals(403, response.code)
        assertEquals(0, tokenStore.clearCount)
        assertTrue(tokenStore.isLoggedIn())
        assertFalse(SessionExpiredSignal.isExpired.value)
    }

    @Test
    fun `403 422 network equivalent statuses and server errors do not expire session`() {
        listOf(403, 422, 500).forEach { statusCode ->
            SessionExpiredSignal.reset()
            val tokenStore = FakeTokenStore("active-token")
            SessionExpiredSignal.activateGeneration(tokenStore.currentSessionGeneration())
            val response = AuthInterceptor(tokenStore).intercept(FakeChain("/api/auth/me", statusCode))

            assertEquals(statusCode, response.code)
            assertEquals(0, tokenStore.clearCount)
            assertTrue(tokenStore.isLoggedIn())
            assertFalse(SessionExpiredSignal.isExpired.value)
        }
    }

    @Test
    fun `late old session 401 does not expire new session generation`() {
        val tokenStore = FakeTokenStore("old-token")
        SessionExpiredSignal.activateGeneration(tokenStore.currentSessionGeneration())

        val thrown = assertThrows(SessionExpiredException::class.java) {
            AuthInterceptor(tokenStore).intercept(
                FakeChain("/api/auth/me", 401) {
                    tokenStore.saveToken("new-token")
                    SessionExpiredSignal.activateGeneration(tokenStore.currentSessionGeneration())
                }
            )
        }

        assertEquals(1L, thrown.generation)
        assertEquals(0, tokenStore.clearCount)
        assertEquals("new-token", tokenStore.getToken())
        assertFalse(SessionExpiredSignal.isExpired.value)
    }

    private class FakeTokenStore(
        token: String?,
        private val retainTokenForInFlightRequests: Boolean = false
    ) : SessionTokenStore {
        private var currentToken: String? = token
        private var generation: Long = if (token.isNullOrBlank()) 0L else 1L
        var clearCount: Int = 0
            private set

        override fun saveToken(token: String) {
            currentToken = token
            generation += 1
        }

        override fun getToken(): String? = currentToken

        override fun clearToken() {
            clearCount += 1
            if (retainTokenForInFlightRequests) {
                return
            }
            currentToken = null
        }

        override fun clearTokenForGeneration(generation: Long): Boolean {
            if (this.generation != generation || currentToken.isNullOrBlank()) {
                return false
            }

            clearToken()
            return true
        }

        override fun currentSessionGeneration(): Long = generation

        override fun isLoggedIn(): Boolean = !currentToken.isNullOrBlank()
    }

    private class FakeChain(
        private val encodedPath: String,
        private val responseCode: Int,
        private val responseBody: String = """{"message":"Unauthenticated"}""",
        private val beforeRespond: () -> Unit = {}
    ) : Interceptor.Chain {
        var proceededRequest: Request? = null
            private set

        override fun request(): Request = Request.Builder()
            .url("https://example.test$encodedPath")
            .build()

        override fun proceed(request: Request): Response {
            proceededRequest = request
            beforeRespond()
            return Response.Builder()
                .request(request)
                .protocol(Protocol.HTTP_1_1)
                .code(responseCode)
                .message("HTTP $responseCode")
                .body(responseBody.toResponseBody("application/json".toMediaType()))
                .build()
        }

        override fun connection(): Connection? = null

        override fun call(): Call {
            throw UnsupportedOperationException("FakeChain does not expose a call.")
        }

        override fun connectTimeoutMillis(): Int = 0

        override fun withConnectTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this

        override fun readTimeoutMillis(): Int = 0

        override fun withReadTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this

        override fun writeTimeoutMillis(): Int = 0

        override fun withWriteTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this
    }
}
