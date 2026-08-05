package com.example.libraryapp

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionRootNavigationContractTest {

    @Test
    fun `root observes session state outside home destination`() {
        val mainActivity = projectFile("app/src/main/java/com/example/libraryapp/MainActivity.kt").readText()
        val rootObserverIndex = mainActivity.indexOf("val sessionState = sessionViewModel.state.collectAsState().value")
        val navHostIndex = mainActivity.indexOf("NavHost(")
        val homeIndex = mainActivity.indexOf("composable(\"home\")")

        assertTrue(rootObserverIndex in 0 until navHostIndex)
        assertTrue(navHostIndex in 0 until homeIndex)
    }

    @Test
    fun `expired session navigates to login and removes protected back stack`() {
        val mainActivity = projectFile("app/src/main/java/com/example/libraryapp/MainActivity.kt").readText()

        assertTrue(mainActivity.contains("LaunchedEffect(sessionState.authExpired)"))
        assertTrue(mainActivity.contains("navController.navigate(\"login\")"))
        assertTrue(mainActivity.contains("popUpTo(0) { inclusive = true }"))
        assertTrue(mainActivity.contains("launchSingleTop = true"))
    }

    private fun projectFile(path: String): File {
        val fromRoot = File(path)
        if (fromRoot.exists()) {
            return fromRoot
        }

        return File("../$path")
    }
}
