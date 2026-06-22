package com.example.libraryapp.ui.auth

import com.example.libraryapp.data.remote.dto.UserDto

data class LoginState(
    val isLoading: Boolean = false,
    val isSuccess: Boolean = false,
    val error: String? = null,
    val user: UserDto? = null
)






