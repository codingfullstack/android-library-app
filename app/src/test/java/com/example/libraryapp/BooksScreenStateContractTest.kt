package com.example.libraryapp

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BooksScreenStateContractTest {

    @Test
    fun `books screen loads authoritative dashboard summary separately from the paged list`() {
        val viewModel = projectFile("app/src/main/java/com/example/libraryapp/ui/books/BooksViewModel.kt").readText()

        assertTrue(viewModel.contains("repository.loadFirstPage()"))
        assertTrue(viewModel.contains("api.getDashboardSummary().summary"))
        assertTrue(viewModel.contains("SessionExpiredSignal.isExpired.value"))
        assertTrue(viewModel.contains("toDisplayableBooksError()"))
    }

    @Test
    fun `books api sends Laravel boolean query value as integer one`() {
        val apiService = projectFile("app/src/main/java/com/example/libraryapp/data/remote/ApiService.kt").readText()

        assertTrue(apiService.contains("@Query(\"scope_to_assigned_branch\") scopeToAssignedBranch: Int = 1"))
        assertFalse(apiService.contains("scopeToAssignedBranch: Boolean = true"))
    }

    @Test
    fun `empty books state requires a successful loaded books context`() {
        val screen = projectFile("app/src/main/java/com/example/libraryapp/ui/books/BooksScreen.kt").readText()

        assertTrue(screen.contains("state.error == null && state.hasLoadedBooks && filteredBooks.isEmpty()"))
        assertTrue(screen.contains("state.error != null ->"))
        assertTrue(screen.contains("total = state.dashboardSummary?.book_copies_count ?: 0"))
        assertTrue(screen.contains("available = state.dashboardSummary?.available_book_copies_count ?: 0"))
        assertTrue(screen.contains("issued = state.dashboardSummary?.active_loans_count ?: 0"))
        assertTrue(screen.contains("reserved = state.dashboardSummary?.active_reservations_count ?: 0"))
        assertTrue(screen.contains("title = \"Aktyvios rez.\""))
    }

    private fun projectFile(path: String): File {
        val fromRoot = File(path)
        if (fromRoot.exists()) {
            return fromRoot
        }

        return File("../$path")
    }
}
