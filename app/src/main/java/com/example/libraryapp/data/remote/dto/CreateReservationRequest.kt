package com.example.libraryapp.data.remote.dto

data class CreateReservationRequest(
    val book_id: Int,
    val user_id: Int? = null,
    val scope: String? = null,
    val branch_id: Int? = null,
    val expires_at: String? = null,
    val notes: String? = null
)







