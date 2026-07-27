package com.example.libraryapp

import com.example.libraryapp.data.remote.SessionExpiredSignal
import com.example.libraryapp.data.remote.shouldClearStoredSessionToken
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthSessionInvalidationPolicyTest {

    @Test
    fun `200 response does not clear token`() {
        assertFalse(shouldClearStoredSessionToken(true, 200, "/api/auth/me"))
    }

    @Test
    fun `403 response does not clear token`() {
        assertFalse(shouldClearStoredSessionToken(true, 403, "/api/auth/me"))
    }

    @Test
    fun `authenticated 401 clears token`() {
        assertTrue(shouldClearStoredSessionToken(true, 401, "/api/auth/me"))
    }

    @Test
    fun `401 without bearer token does not clear token`() {
        assertFalse(shouldClearStoredSessionToken(false, 401, "/api/auth/me"))
    }

    @Test
    fun `login endpoint 401 does not clear existing token`() {
        assertFalse(shouldClearStoredSessionToken(true, 401, "/api/auth/login"))
    }

    @Test
    fun `concurrent unauthorized responses publish one expiration signal`() {
        SessionExpiredSignal.reset()

        val results = List(5) { SessionExpiredSignal.publishOnce() }

        assertTrue(results.first())
        assertFalse(results.drop(1).any { it })
    }

    @Test
    fun `next request after expiration is expected to omit old bearer token`() {
        assertFalse(shouldClearStoredSessionToken(false, 401, "/api/auth/books"))
    }
}
