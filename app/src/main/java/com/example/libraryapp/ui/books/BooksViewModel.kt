package com.example.libraryapp.ui.books

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.libraryapp.data.remote.ApiClient
import com.example.libraryapp.data.remote.readApiErrorMessage
import com.example.libraryapp.data.remote.dto.BookDto
import com.example.libraryapp.data.remote.dto.DashboardSummaryDto
import com.example.libraryapp.data.repository.BooksSaugykla
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class BooksState(
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val books: List<BookDto> = emptyList(),
    val dashboardSummary: DashboardSummaryDto? = null,
    val error: String? = null
)

class BooksViewModel(application: Application) : AndroidViewModel(application) {

    private val api = ApiClient.create(application)
    private val repository = BooksSaugykla(api)

    private val _state = MutableStateFlow(BooksState())
    val state: StateFlow<BooksState> = _state.asStateFlow()

    init {
        loadBooks()
    }

    fun loadBooks(isRefresh: Boolean = false) {
        viewModelScope.launch {
            _state.value = _state.value.copy(
                isLoading = !isRefresh,
                isRefreshing = isRefresh,
                error = null
            )

            try {
                val books = repository.getBooks()
                val summary = api.getDashboardSummary().summary

                _state.value = _state.value.copy(
                    isLoading = false,
                    isRefreshing = false,
                    books = books,
                    dashboardSummary = summary
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    isRefreshing = false,
                    error = e.readApiErrorMessage("Nepavyko gauti knygų sąrašo.")
                )
            }
        }
    }

    fun refresh() {
        if (_state.value.isRefreshing) return
        loadBooks(isRefresh = true)
    }
}







