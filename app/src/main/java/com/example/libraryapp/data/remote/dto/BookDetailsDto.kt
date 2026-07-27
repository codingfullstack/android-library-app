package com.example.libraryapp.data.remote.dto

import com.google.gson.annotations.SerializedName

data class BookDetailsDto(
    val id: Int,
    val title: String,
    val subtitle: String?,
    val isbn: String?,
    val description: String?,
    val publication_year: Int?,
    val language: String?,
    val page_count: Int?,
    val edition: String? = null,
    val cover_image: String? = null,
    val copies_count: Int,
    val available_copies_count: Int? = null,
    val is_available: Boolean? = null,
    val can_reserve: Boolean? = null,
    val display_status: String? = null,
    val publisher: PublisherDto?,
    val category: CategoryDto?,
    val authors: List<AuthorDto>?,
    val reservations: List<ReservationDto>?,

    @SerializedName("book_copies")
    val bookCopies: List<BookCopyDto>?
)







