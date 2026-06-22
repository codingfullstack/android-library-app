package com.example.libraryapp.data.remote.dto

data class BorrowRequest(
    val user_id: Int,
    val due_at: String? = null,
    val no_due_date: Boolean = false,
    val notes: String? = null,
    val override_reservation: Boolean = false,
    val override_reason: String? = null
)







