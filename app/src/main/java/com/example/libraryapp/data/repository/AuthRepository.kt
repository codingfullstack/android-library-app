package com.example.libraryapp.data.repository

import com.example.libraryapp.data.remote.ApiService
import com.example.libraryapp.data.remote.dto.LoginRequest
import com.example.libraryapp.data.remote.dto.LoginResponse
import com.example.libraryapp.data.remote.dto.UserDto
import com.example.libraryapp.data.remote.dto.MessageResponse

class AuthSaugykla(
    private val api: ApiService
) {

    suspend fun login(email: String, password: String): LoginResponse {
        return api.login(
            LoginRequest(
                email = email,
                password = password
            )
        )
    }

    suspend fun logout(): MessageResponse {
        return api.logout()
    }

    suspend fun getMe(): UserDto {
        return api.getMe().user
    }
}







