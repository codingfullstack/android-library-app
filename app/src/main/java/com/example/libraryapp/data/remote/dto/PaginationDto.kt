package com.example.libraryapp.data.remote.dto

data class PaginatedResponseDto<T>(
    val data: List<T> = emptyList(),
    val links: PaginatorLinksDto? = null,
    val meta: PaginationMetaDto? = null
)

data class PaginatorLinksDto(
    val first: String? = null,
    val last: String? = null,
    val prev: String? = null,
    val next: String? = null
)

data class PaginationMetaDto(
    val current_page: Int = 1,
    val from: Int? = null,
    val last_page: Int = 1,
    val links: List<PaginationMetaLinkDto> = emptyList(),
    val path: String? = null,
    val per_page: Int = 0,
    val to: Int? = null,
    val total: Int = 0
)

data class PaginationMetaLinkDto(
    val url: String? = null,
    val label: String = "",
    val active: Boolean = false
)
