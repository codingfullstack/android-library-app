package com.example.libraryapp.data.repository

import com.example.libraryapp.data.remote.ApiService
import com.example.libraryapp.data.remote.dto.DeviceTokenRequest
import com.example.libraryapp.data.remote.dto.MessageResponse

class DeviceTokenRepository(
    private val apiService: ApiService
) {
    suspend fun store(token: String, deviceName: String?): MessageResponse {
        return apiService.storeDeviceToken(
            DeviceTokenRequest(
                token = token,
                device_name = deviceName
            )
        )
    }

    suspend fun delete(token: String): MessageResponse {
        return apiService.deleteDeviceToken(
            DeviceTokenRequest(token = token)
        )
    }
}
