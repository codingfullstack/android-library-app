package com.example.libraryapp.ui.member

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.libraryapp.data.remote.ApiClient
import com.example.libraryapp.data.remote.dto.PublicLibraryDto
import com.example.libraryapp.data.remote.readDisplayableApiErrorMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PublicLibrariesState(
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val joiningLibraryId: Int? = null,
    val libraries: List<PublicLibraryDto> = emptyList(),
    val message: String? = null,
    val error: String? = null
)

class PublicLibrariesViewModel(application: Application) : AndroidViewModel(application) {
    private val api = ApiClient.create(application)

    private val _state = MutableStateFlow(PublicLibrariesState(isLoading = true))
    val state: StateFlow<PublicLibrariesState> = _state.asStateFlow()

    init {
        loadLibraries()
    }

    fun loadLibraries(isRefresh: Boolean = false) {
        viewModelScope.launch {
            _state.update {
                it.copy(
                    isLoading = !isRefresh && it.libraries.isEmpty(),
                    isRefreshing = isRefresh,
                    error = null,
                    message = null
                )
            }

            try {
                val response = api.getPublicLibraries()

                _state.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        libraries = response.libraries,
                        error = null
                    )
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        error = e.readDisplayableApiErrorMessage("Nepavyko gauti viešų bibliotekų.")
                    )
                }
            }
        }
    }

    fun refresh() {
        if (_state.value.isRefreshing || _state.value.isLoading) return
        loadLibraries(isRefresh = true)
    }

    fun joinLibrary(libraryId: Int) {
        viewModelScope.launch {
            _state.update { it.copy(joiningLibraryId = libraryId, error = null, message = null) }

            try {
                val response = api.joinPublicLibrary(libraryId)

                _state.update { state ->
                    state.copy(
                        joiningLibraryId = null,
                        message = response.message,
                        libraries = state.libraries.map { library ->
                            if (library.id == response.library.id) response.library else library
                        }
                    )
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        joiningLibraryId = null,
                        error = e.readDisplayableApiErrorMessage("Nepavyko prisijungti prie bibliotekos.")
                    )
                }
            }
        }
    }
}
