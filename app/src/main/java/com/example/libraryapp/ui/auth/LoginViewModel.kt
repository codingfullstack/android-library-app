package com.example.libraryapp.ui.auth

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.libraryapp.BuildConfig
import com.example.libraryapp.data.local.TokenManager
import com.example.libraryapp.data.remote.ApiClient
import com.example.libraryapp.data.remote.readApiErrorMessage
import com.example.libraryapp.data.repository.AuthSaugykla
import com.example.libraryapp.notifications.FcmTokenRegistrar
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class LoginViewModel(application: Application) : AndroidViewModel(application) {

    private val tokenManager = TokenManager(application)
    private val api = ApiClient.create(application)
    private val repository = AuthSaugykla(api)

    private val _state = MutableStateFlow(LoginState())
    val state: StateFlow<LoginState> = _state.asStateFlow()

    fun login(email: String, password: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(
                isLoading = true,
                error = null
            )

            try {
                val response = repository.login(email, password)

                tokenManager.saveToken(response.token)
                if (BuildConfig.DEBUG) {
                    Log.d("AUTH", "TOKEN READ AFTER SAVE = ${tokenManager.getToken()}")
                }
                FcmTokenRegistrar.syncCurrentToken(getApplication())

                _state.value = _state.value.copy(
                    isLoading = false,
                    isSuccess = true,
                    user = response.user
                )
            } catch (e: IOException) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    error = "Nepavyko prisijungti prie serverio."
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    error = e.readApiErrorMessage("Nezinoma klaida.")
                )
            }
        }
    }

    fun resetState() {
        _state.value = LoginState()
    }
}







