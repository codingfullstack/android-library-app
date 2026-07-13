package com.example.libraryapp.data.remote.dto

data class ActiveLoanDto(
    val id: Int?,
    val book_copy_id: Int?,
    val user_id: Int?,
    val status: String,
    val due_at: String?,
    val borrowed_at: String?,
    val returned_at: String?,
    val user: LoanUserDto?
)







