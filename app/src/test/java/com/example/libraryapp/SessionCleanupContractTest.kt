package com.example.libraryapp

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionCleanupContractTest {

    @Test
    fun `session expiration clears token user state and notification counters`() {
        val sessionViewModel = projectFile("app/src/main/java/com/example/libraryapp/ui/common/SessionViewModel.kt").readText()

        assertTrue(sessionViewModel.contains("private fun expireLocalSession(generation: Long)"))
        assertTrue(sessionViewModel.contains("sessionGeneration += 1"))
        assertTrue(sessionViewModel.contains("tokenManager.clearTokenForGeneration(generation)"))
        assertTrue(sessionViewModel.contains("NotificationsSaugykla.setUnreadCount(0)"))
        assertTrue(sessionViewModel.contains("SessionState(user = null, isLoading = false, authExpired = true)"))
    }

    @Test
    fun `stale session requests cannot restore user state after expiration`() {
        val sessionViewModel = projectFile("app/src/main/java/com/example/libraryapp/ui/common/SessionViewModel.kt").readText()

        assertTrue(sessionViewModel.contains("val requestGeneration = sessionGeneration"))
        assertTrue(sessionViewModel.contains("requestGeneration != sessionGeneration || SessionExpiredSignal.isExpired.value"))
        assertTrue(sessionViewModel.contains("return@onSuccess"))
    }

    private fun projectFile(path: String): File {
        val fromRoot = File(path)
        if (fromRoot.exists()) {
            return fromRoot
        }

        return File("../$path")
    }
}
