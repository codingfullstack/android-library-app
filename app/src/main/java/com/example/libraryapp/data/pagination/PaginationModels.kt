package com.example.libraryapp.data.pagination

import com.example.libraryapp.data.remote.dto.PaginationMetaDto
import com.example.libraryapp.data.remote.dto.PaginatorLinksDto

data class PagedResult<T>(
    val data: List<T> = emptyList(),
    val links: PaginatorLinksDto? = null,
    val meta: PaginationMetaDto? = null
)

data class PaginationState<T, F>(
    val items: List<T> = emptyList(),
    val filters: F,
    val currentPage: Int = 0,
    val lastPage: Int = 1,
    val nextPage: Int? = null,
    val totalItems: Int? = null,
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val error: String? = null,
    val paginationError: String? = null
) {
    val hasNextPage: Boolean
        get() = nextPage != null

    val isInitialLoading: Boolean
        get() = isLoading && items.isEmpty() && !isRefreshing

    val isEmpty: Boolean
        get() = !isLoading && !isRefreshing && items.isEmpty() && error == null

    val isContentLoaded: Boolean
        get() = items.isNotEmpty() && error == null
}
