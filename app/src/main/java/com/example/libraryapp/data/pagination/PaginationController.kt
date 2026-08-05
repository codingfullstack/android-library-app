package com.example.libraryapp.data.pagination

import com.example.libraryapp.data.remote.isSessionExpiredError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.net.URI

class PaginationController<T, F>(
    initialFilters: F,
    private val getId: (T) -> Any?,
    private val loadPage: suspend (filters: F, page: Int) -> PagedResult<T>
) {
    private val _state = MutableStateFlow(PaginationState<T, F>(filters = initialFilters, isLoading = true))
    val state: StateFlow<PaginationState<T, F>> = _state.asStateFlow()

    private var loadingPage: Int? = null
    private var lastFailedPage: Int? = null
    private var pendingFilters: F? = null
    private val loadedPages = mutableSetOf<Int>()

    suspend fun loadFirstPage(filters: F = _state.value.filters): PaginationState<T, F> {
        if (loadingPage != null) return _state.value

        loadedPages.clear()
        lastFailedPage = null

        _state.value = PaginationState(
            filters = filters,
            isLoading = true
        )

        return requestPage(page = 1, mode = RequestMode.FIRST)
    }

    suspend fun loadNextPage(): PaginationState<T, F> {
        val current = _state.value
        if (loadingPage != null || !current.hasNextPage) return current

        val nextPage = current.nextPage ?: return current
        if (nextPage in loadedPages || loadingPage == nextPage) return current

        _state.value = current.copy(
            isLoadingMore = true,
            paginationError = null
        )

        return requestPage(page = nextPage, mode = RequestMode.NEXT)
    }

    suspend fun refresh(): PaginationState<T, F> {
        val current = _state.value
        if (loadingPage != null) return current

        loadedPages.clear()
        lastFailedPage = null

        _state.value = current.copy(
            currentPage = 0,
            lastPage = 1,
            nextPage = null,
            isLoading = false,
            isRefreshing = true,
            isLoadingMore = false,
            error = null,
            paginationError = null
        )

        return requestPage(page = 1, mode = RequestMode.REFRESH)
    }

    suspend fun retry(): PaginationState<T, F> {
        val current = _state.value
        if (loadingPage != null) return current

        val failedPage = lastFailedPage ?: if (current.items.isEmpty()) 1 else current.nextPage
        if (failedPage == null) return current

        _state.value = if (current.items.isEmpty() || failedPage == 1) {
            current.copy(
                isLoading = true,
                error = null,
                paginationError = null
            )
        } else {
            current.copy(
                isLoadingMore = true,
                paginationError = null
            )
        }

        return requestPage(
            page = failedPage,
            mode = if (failedPage == 1 && current.items.isEmpty()) RequestMode.FIRST else RequestMode.NEXT
        )
    }

    suspend fun updateFilters(filters: F): PaginationState<T, F> {
        val current = _state.value
        if (filters == current.filters) {
            return if (
                loadingPage == null &&
                current.items.isEmpty() &&
                current.currentPage == 0 &&
                current.error == null
            ) {
                loadFirstPage(filters)
            } else {
                current
            }
        }
        if (loadingPage != null) {
            pendingFilters = filters
            loadedPages.clear()
            lastFailedPage = null
            _state.value = PaginationState(
                filters = filters,
                isLoading = true
            )

            return _state.value
        }

        return loadFirstPage(filters)
    }

    private suspend fun requestPage(page: Int, mode: RequestMode): PaginationState<T, F> {
        loadingPage = page
        val requestFilters = _state.value.filters

        return try {
            val result = loadPage(requestFilters, page)
            if (pendingFilters != null) {
                return _state.value
            }

            loadedPages.add(page)
            lastFailedPage = null

            val meta = result.meta
            val currentPage = meta?.current_page ?: page
            val mergedItems = when (mode) {
                RequestMode.FIRST,
                RequestMode.REFRESH -> deduplicate(result.data)
                RequestMode.NEXT -> deduplicate(_state.value.items + result.data)
            }

            _state.value = _state.value.copy(
                items = mergedItems,
                currentPage = currentPage,
                lastPage = meta?.last_page ?: _state.value.lastPage,
                nextPage = result.links?.next?.pageParameter(),
                totalItems = meta?.total ?: _state.value.totalItems,
                isLoading = false,
                isRefreshing = false,
                isLoadingMore = false,
                error = null,
                paginationError = null
            )
            _state.value
        } catch (error: Exception) {
            if (pendingFilters != null) {
                return _state.value
            }

            if (error.isSessionExpiredError()) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    isRefreshing = false,
                    isLoadingMore = false,
                    error = null,
                    paginationError = null
                )
                return _state.value
            }

            lastFailedPage = page
            _state.value = if (_state.value.items.isEmpty() || mode != RequestMode.NEXT) {
                _state.value.copy(
                    isLoading = false,
                    isRefreshing = false,
                    isLoadingMore = false,
                    error = error.message ?: "Failed to load data.",
                    paginationError = null
                )
            } else {
                _state.value.copy(
                    isLoading = false,
                    isRefreshing = false,
                    isLoadingMore = false,
                    paginationError = error.message ?: "Failed to load the next page."
                )
            }
            _state.value
        } finally {
            loadingPage = null
            val queuedFilters = pendingFilters
            if (queuedFilters != null) {
                pendingFilters = null
                loadFirstPage(queuedFilters)
            }
        }
    }

    private fun deduplicate(items: List<T>): List<T> {
        val byId = linkedMapOf<Any, T>()
        val withoutId = mutableListOf<T>()

        items.forEach { item ->
            val id = getId(item)
            if (id == null) {
                withoutId.add(item)
            } else {
                byId[id] = item
            }
        }

        return withoutId + byId.values
    }

    private fun String.pageParameter(): Int? {
        return runCatching {
            URI(this).rawQuery
                ?.split('&')
                ?.firstNotNullOfOrNull { part ->
                    val pieces = part.split('=', limit = 2)
                    if (pieces.firstOrNull() == "page") pieces.getOrNull(1)?.toIntOrNull() else null
                }
        }.getOrNull()
    }

    private enum class RequestMode {
        FIRST,
        NEXT,
        REFRESH
    }
}
