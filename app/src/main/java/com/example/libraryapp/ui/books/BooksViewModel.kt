package com.example.libraryapp.ui.books

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.libraryapp.data.pagination.PaginationState
import com.example.libraryapp.data.remote.ApiClient
import com.example.libraryapp.data.remote.readApiErrorMessage
import com.example.libraryapp.data.remote.dto.BookDto
import com.example.libraryapp.data.remote.dto.DashboardSummaryDto
import com.example.libraryapp.data.repository.BookListFilters
import com.example.libraryapp.data.repository.BooksSaugykla
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BooksState(
    val pagination: PaginationState<BookDto, BookListFilters> = PaginationState(filters = BookListFilters(), isLoading = true),
    val dashboardSummary: DashboardSummaryDto? = null,
    val error: String? = null
) {
    val books: List<BookDto>
        get() = pagination.items

    val isLoading: Boolean
        get() = pagination.isLoading

    val isRefreshing: Boolean
        get() = pagination.isRefreshing
}

class BooksViewModel(application: Application) : AndroidViewModel(application) {

    private val api = ApiClient.create(application)
    private val repository = BooksSaugykla(api)

    private val _state = MutableStateFlow(BooksState())
    val state: StateFlow<BooksState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repository.pagedBooks.collect { pagination ->
                _state.update { current -> current.copy(pagination = pagination, error = pagination.error) }
            }
        }
        loadBooks()
    }

    fun loadBooks(isRefresh: Boolean = false) {
        viewModelScope.launch {
            try {
                val summary = api.getDashboardSummary().summary
                if (isRefresh) {
                    repository.refresh()
                } else {
                    repository.loadFirstPage()
                }

                _state.update { it.copy(dashboardSummary = summary, error = null) }
            } catch (e: Exception) {
                _state.update { it.copy(error = e.readApiErrorMessage("Nepavyko gauti knygu saraso.")) }
            }
        }
    }

    fun loadMore() {
        viewModelScope.launch {
            repository.loadNextPage()
        }
    }

    fun retry() {
        viewModelScope.launch {
            repository.retry()
        }
    }

    fun updateFilters(
        search: String = _state.value.pagination.filters.search,
        viewFilter: String = _state.value.pagination.filters.viewFilter,
        availability: String? = _state.value.pagination.filters.availability,
        sort: String? = _state.value.pagination.filters.sort,
        direction: String? = _state.value.pagination.filters.direction
    ) {
        viewModelScope.launch {
            repository.updateFilters(
                _state.value.pagination.filters.copy(
                    search = search,
                    viewFilter = viewFilter,
                    availability = availability,
                    sort = sort,
                    direction = direction
                )
            )
        }
    }

    fun refresh() {
        if (_state.value.isRefreshing) return
        loadBooks(isRefresh = true)
    }
}
