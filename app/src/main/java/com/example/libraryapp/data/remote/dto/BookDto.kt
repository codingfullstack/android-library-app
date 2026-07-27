package com.example.libraryapp.data.remote.dto

data class BookDto(
    val id: Int,
    val title: String,
    val subtitle: String?,
    val isbn: String?,
    val cover_image: String? = null,
    val publication_year: Int?,
    val language: String?,
    val page_count: Int?,
    val copies_count: Int,
    val available_copies_count: Int? = null,
    val loaned_copies_count: Int? = null,
    val unavailable_copies_count: Int? = null,
    val active_reservations_count: Int? = null,
    val is_available: Boolean? = null,
    val can_reserve: Boolean? = null,
    val display_status: String? = null,

    val publisher: PublisherDto?,
    val category: CategoryDto?,
    val categories: List<CategoryDto>? = null,
    val authors: List<AuthorDto>?
)







