package com.example.libraryapp.data.remote.dto

data class PublicLibraryDto(
    val id: Int,
    val name: String,
    val code: String?,
    val address: String?,
    val city: String?,
    val is_member: Boolean
)
