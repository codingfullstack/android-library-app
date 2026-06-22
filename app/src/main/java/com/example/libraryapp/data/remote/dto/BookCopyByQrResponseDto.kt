package com.example.libraryapp.data.remote.dto

data class BookCopyByQrResponseDto(
    val id: Int,
    val inventory_code: String?,
    val qr_code: String?,
    val status: String?,
    val book: BookByQrDto?,
    val branch: String?
)







