package com.example.libraryapp

import com.example.libraryapp.data.remote.isAccessDeniedStatus
import com.example.libraryapp.data.remote.HttpLoggingPolicy
import com.example.libraryapp.data.remote.isSessionExpiredStatus
import java.io.File
import okhttp3.logging.HttpLoggingInterceptor
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SecurityConfigurationTest {

    @Test
    fun `401 is treated as expired session`() {
        assertTrue(isSessionExpiredStatus(401))
    }

    @Test
    fun `403 is treated as access denied and does not expire session`() {
        assertTrue(isAccessDeniedStatus(403))
        assertFalse(isSessionExpiredStatus(403))
    }

    @Test
    fun `release manifest and network config do not allow cleartext`() {
        val manifest = projectFile("app/src/main/AndroidManifest.xml").readText()
        val networkConfig = projectFile("app/src/main/res/xml/network_security_config.xml").readText()
        val buildGradle = projectFile("app/build.gradle.kts").readText()

        assertFalse(manifest.contains("android:usesCleartextTraffic=\"true\""))
        assertFalse(networkConfig.contains("<base-config cleartextTrafficPermitted=\"true\""))
        assertTrue(networkConfig.contains("<base-config cleartextTrafficPermitted=\"false\""))
        assertTrue(buildGradle.contains("API_RELEASE_BASE_URL"))
        assertTrue(buildGradle.contains("Release API base URL must use HTTPS"))
    }

    @Test
    fun `debug build keeps local cleartext configuration`() {
        val manifest = projectFile("app/src/debug/AndroidManifest.xml").readText()
        val networkConfig = projectFile("app/src/debug/res/xml/network_security_config.xml").readText()
        val buildGradle = projectFile("app/build.gradle.kts").readText()
        val debugApiUrl = Regex("http://([0-9.]+):8000/api/")
            .find(buildGradle)
            ?.groupValues
            ?.get(1)

        assertTrue(manifest.contains("android:usesCleartextTraffic=\"true\""))
        assertTrue(networkConfig.contains("<domain-config cleartextTrafficPermitted=\"true\""))
        assertTrue(debugApiUrl != null)
        assertTrue(networkConfig.contains("<domain>$debugApiUrl</domain>"))
    }

    @Test
    fun `auth tokens are not logged`() {
        val tokenManager = projectFile("app/src/main/java/com/example/libraryapp/data/local/TokenManager.kt").readText()
        val loginViewModel = projectFile("app/src/main/java/com/example/libraryapp/ui/auth/LoginViewModel.kt").readText()
        val sessionViewModel = projectFile("app/src/main/java/com/example/libraryapp/ui/common/SessionViewModel.kt").readText()

        assertFalse(tokenManager.contains("TOKEN SAVED ="))
        assertFalse(tokenManager.contains("TOKEN READ ="))
        assertFalse(loginViewModel.contains("TOKEN READ AFTER SAVE"))
        assertFalse(sessionViewModel.contains("user.email"))
        assertFalse(sessionViewModel.contains("role=$"))
    }

    @Test
    fun `http logging policy never logs sensitive bodies`() {
        assertTrue(HttpLoggingPolicy.redactedHeaders.contains("Authorization"))
        assertFalse(HttpLoggingPolicy.allowsBodyLogging(isDebugBuild = true, encodedPath = "/api/auth/login"))
        assertFalse(HttpLoggingPolicy.allowsBodyLogging(isDebugBuild = true, encodedPath = "/api/auth/device-token"))
        assertFalse(HttpLoggingPolicy.allowsBodyLogging(isDebugBuild = true, encodedPath = "/api/auth/reservations"))
        assertFalse(HttpLoggingPolicy.allowsBodyLogging(isDebugBuild = true, encodedPath = "/api/auth/loans/active"))
        assertFalse(HttpLoggingPolicy.allowsBodyLogging(isDebugBuild = true, encodedPath = "/api/auth/notifications"))
    }

    @Test
    fun `release logging is disabled and debug logging is bounded`() {
        assertTrue(HttpLoggingPolicy.level(isDebugBuild = false) == HttpLoggingInterceptor.Level.NONE)
        assertTrue(HttpLoggingPolicy.level(isDebugBuild = true) == HttpLoggingInterceptor.Level.BASIC)
        assertFalse(HttpLoggingPolicy.level(isDebugBuild = true) == HttpLoggingInterceptor.Level.BODY)
    }

    @Test
    fun `auth interceptor reports stale session without clearing token directly`() {
        val interceptor = projectFile("app/src/main/java/com/example/libraryapp/data/remote/AuthInterceptor.kt").readText()

        assertTrue(interceptor.contains("shouldInvalidateAuthenticatedSession("))
        assertTrue(interceptor.contains("SessionExpiredSignal.requestInvalidation("))
        assertFalse(interceptor.contains("tokenManager.clearToken()"))
    }

    private fun projectFile(path: String): File {
        val fromRoot = File(path)
        if (fromRoot.exists()) {
            return fromRoot
        }

        return File("../$path")
    }
}
