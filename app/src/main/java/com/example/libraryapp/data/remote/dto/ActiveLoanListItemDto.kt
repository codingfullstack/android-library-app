package com.example.libraryapp.data.remote.dto

import com.google.gson.annotations.SerializedName

data class ActiveLoanListItemDto(
    val id: Int?,
    val library_id: Int?,
    val book_copy_id: Int?,
    val user_id: Int?,
    val borrowed_at: String?,
    val due_at: String?,
    val returned_at: String?,
    val status: String,
    val status_label: String?,
    val display_status: String?,
    val is_overdue: Boolean?,
    val is_due_soon: Boolean?,
    val overdue_days: Int?,
    val can_renew: Boolean?,
    val can_return: Boolean?,
    val renewal_count: Int?,
    val notes: String?,
    val user: LoanUserDto?,
    @SerializedName("book_copy")
    val bookCopy: LoanBookCopyDto?
)






