package com.example.libraryapp.data.remote.dto

data class MemberScanResponseDto(
    val message: String?,
    val member: MemberDto?,
    val library: LibrarySummaryDto?,
    val libraries: List<LibrarySummaryDto>?,
    val already_member: Boolean?
)







