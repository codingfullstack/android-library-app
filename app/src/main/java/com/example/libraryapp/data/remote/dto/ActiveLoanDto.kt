package com.example.libraryapp.data.remote.dto

data class ActiveLoanDto(
    val id: Int?,
    val book_copy_id: Int?,
    val user_id: Int?,
    val status: String,
    val status_label: String? = null,
    val display_status: String? = null,
    val is_overdue: Boolean? = null,
    val is_due_soon: Boolean? = null,
    val overdue_days: Int? = null,
    val can_renew: Boolean? = null,
    val can_return: Boolean? = null,
    val due_at: String?,
    val borrowed_at: String?,
    val returned_at: String?,
    val user: LoanUserDto?
)







