package com.example.libraryapp.data.remote.dto

data class DeviceTokenRequest(
    val token: String,
    val device_name: String? = null
)
