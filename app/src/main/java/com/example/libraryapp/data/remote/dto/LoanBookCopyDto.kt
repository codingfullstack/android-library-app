package com.example.libraryapp.data.remote.dto

import com.google.gson.annotations.SerializedName

data class LoanBookCopyDto(
    val id: Int,
    @SerializedName("inventory_code")
    val inventory_code: String?,
    val status: String?,
    val book: LoanBookDto?,
    val branch: BranchDto?,
    val location: LocationDto?
)






