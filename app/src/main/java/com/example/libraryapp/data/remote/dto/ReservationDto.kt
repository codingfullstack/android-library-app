package com.example.libraryapp.data.remote.dto

import com.google.gson.annotations.SerializedName

data class ReservationDto(
    val id: Int?,
    val library_id: Int?,
    val book_id: Int?,
    val user_id: Int?,
    val scope: String?,
    val branch_id: Int?,
    val status: String?,
    val status_label: String?,
    val reserved_at: String?,
    val ready_at: String?,
    val expires_at: String?,
    val notes: String?,
    val is_pending: Boolean?,
    val is_ready: Boolean?,
    val is_current: Boolean?,
    val can_cancel: Boolean?,
    val display_status: String?,
    val reservation_scope: String?,
    val book: BookByQrDto?,
    val user: LoanUserDto?,
    val branch: BranchDto?,
    val pickup_branch: BranchDto?,
    @SerializedName("queue_position")
    val queuePosition: Int?,
    @SerializedName("queue_size")
    val queueSize: Int?
)







