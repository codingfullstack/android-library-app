package com.example.libraryapp.data.remote.dto

data class UserDto(
    val id: Int,
    val library_id: Int?,
    val library_name: String?,
    val branch_id: Int?,
    val branch_name: String?,
    val name: String,
    val email: String,
    val role: String?,
    val phone: String?,
    val membership_number: String?,
    val is_active: Boolean
)







