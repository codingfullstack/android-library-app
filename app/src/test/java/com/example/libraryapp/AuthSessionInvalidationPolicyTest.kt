package com.example.libraryapp

import com.example.libraryapp.data.remote.SessionExpiredSignal
import com.example.libraryapp.data.remote.SessionExpiredException
import com.example.libraryapp.data.remote.isSessionExpiredError
import com.example.libraryapp.data.remote.readDisplayableApiErrorMessage
import com.example.libraryapp.data.remote.shouldInvalidateAuthenticatedSession
import java.io.IOException
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AuthSessionInvalidationPolicyTest {

    @Before
    fun resetSessionExpiredSignal() {
        SessionExpiredSignal.reset()
    }

    @Test
    fun `200 response does not invalidate session`() {
        assertFalse(shouldInvalidateAuthenticatedSession(true, 200, "/api/auth/me"))
    }

    @Test
    fun `403 response does not invalidate session`() {
        assertFalse(shouldInvalidateAuthenticatedSession(true, 403, "/api/auth/me"))
    }

    @Test
    fun `account inactive 403 invalidates authenticated protected session`() {
        assertTrue(shouldInvalidateAuthenticatedSession(true, 403, "/api/auth/me", "account_inactive"))
    }

    @Test
    fun `account inactive 403 on login does not invalidate existing session`() {
        assertFalse(shouldInvalidateAuthenticatedSession(true, 403, "/api/auth/login", "account_inactive"))
    }

    @Test
    fun `422 response does not invalidate session`() {
        assertFalse(shouldInvalidateAuthenticatedSession(true, 422, "/api/auth/me"))
    }

    @Test
    fun `500 response does not invalidate session`() {
        assertFalse(shouldInvalidateAuthenticatedSession(true, 500, "/api/auth/me"))
    }

    @Test
    fun `authenticated 401 invalidates session`() {
        assertTrue(shouldInvalidateAuthenticatedSession(true, 401, "/api/auth/me"))
    }

    @Test
    fun `401 without bearer token does not invalidate session`() {
        assertFalse(shouldInvalidateAuthenticatedSession(false, 401, "/api/auth/me"))
    }

    @Test
    fun `login endpoint 401 does not invalidate existing session`() {
        assertFalse(shouldInvalidateAuthenticatedSession(true, 401, "/api/auth/login"))
    }

    @Test
    fun `concurrent unauthorized responses publish one expiration signal`() {
        SessionExpiredSignal.activateGeneration(1L)
        val results = List(5) {
            SessionExpiredSignal.requestInvalidation(1L, "/api/auth/me", "401")
        }

        assertTrue(results.first())
        assertFalse(results.drop(1).any { it })
        assertTrue(SessionExpiredSignal.isExpired.value)
        assertTrue(SessionExpiredSignal.invalidation.value?.generation == 1L)
    }

    @Test
    fun `next request after expiration is expected to omit old bearer token`() {
        assertFalse(shouldInvalidateAuthenticatedSession(false, 401, "/api/auth/books"))
    }

    @Test
    fun `new session generation can expire after previous expiration`() {
        SessionExpiredSignal.activateGeneration(1L)
        assertTrue(SessionExpiredSignal.requestInvalidation(1L, "/api/auth/me", "401"))

        SessionExpiredSignal.activateGeneration(2L)

        assertFalse(SessionExpiredSignal.isExpired.value)
        assertTrue(SessionExpiredSignal.requestInvalidation(2L, "/api/auth/me", "401"))
    }

    @Test
    fun `late old session invalidation cannot expire new session`() {
        SessionExpiredSignal.activateGeneration(1L)
        assertTrue(SessionExpiredSignal.requestInvalidation(1L, "/api/auth/me", "401"))

        SessionExpiredSignal.activateGeneration(2L)
        assertFalse(SessionExpiredSignal.requestInvalidation(1L, "/api/auth/me", "401"))
        assertFalse(SessionExpiredSignal.isExpired.value)
        assertTrue(SessionExpiredSignal.requestInvalidation(2L, "/api/auth/me", "401"))
    }

    @Test
    fun `session expiration exception is internal auth state and not a displayable screen error`() {
        val error = SessionExpiredException()

        assertTrue(error.isSessionExpiredError())
        assertNull(error.readDisplayableApiErrorMessage("Unauthenticated"))
    }

    @Test
    fun `network errors remain displayable and do not expire session`() {
        val error = IOException("No route to host")

        assertFalse(error.isSessionExpiredError())
        assertTrue(error.readDisplayableApiErrorMessage("Nepavyko prisijungti.")!!.contains("No route"))
        assertFalse(SessionExpiredSignal.isExpired.value)
    }
}
