package com.example.libraryapp

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeScreenStateContractTest {

    @Test
    fun `home view model requests only summary and unread count`() {
        val viewModel = projectFile("app/src/main/java/com/example/libraryapp/ui/home/HomeViewModel.kt").readText()

        assertTrue(viewModel.contains("api.getDashboardSummary().summary"))
        assertTrue(viewModel.contains("notificationsSaugykla.refreshUnreadCount()"))
        assertFalse(viewModel.contains("BooksSaugykla"))
        assertFalse(viewModel.contains("LoansSaugykla"))
        assertFalse(viewModel.contains("getBooks("))
        assertFalse(viewModel.contains("getActiveLoans("))
        assertFalse(viewModel.contains("books: List"))
        assertFalse(viewModel.contains("loans: List"))
    }

    @Test
    fun `home screen does not show zero summary values before summary exists`() {
        val screen = projectFile("app/src/main/java/com/example/libraryapp/ui/home/HomeScreen.kt").readText()

        val heroIndex = screen.indexOf("HeroCard(")
        val overviewIndex = screen.indexOf("SectionHeader(title =")

        assertTrue(heroIndex >= 0)
        assertTrue(overviewIndex > heroIndex)
        assertTrue(screen.contains("private fun HeroArtwork()"))
        assertTrue(screen.contains("Color(0xFF17875B)"))
        assertTrue(screen.contains("state.isLoading && summary == null"))
        assertTrue(screen.contains("state.error != null && summary == null"))
        assertTrue(screen.contains("summary != null ->"))
        assertFalse(screen.contains("Naujausia veikla"))
        assertFalse(screen.contains("RecentLoanCard"))
        assertFalse(screen.contains("EmptyActivityCard"))
        assertFalse(screen.contains("BottomPromptCard"))
        assertFalse(screen.contains("items(recentLoans)"))
    }

    private fun projectFile(path: String): File {
        val fromRoot = File(path)
        if (fromRoot.exists()) {
            return fromRoot
        }

        return File("../$path")
    }
}
