package com.example.libraryapp.ui.member

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.libraryapp.data.remote.ApiService
import com.example.libraryapp.data.remote.dto.LibrarySummaryDto
import com.example.libraryapp.data.remote.dto.MemberDto
import com.example.libraryapp.data.remote.dto.MembershipScanRequest
import com.example.libraryapp.data.remote.readDisplayableApiErrorMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MemberByQrState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isAdding: Boolean = false,
    val member: MemberDto? = null,
    val library: LibrarySummaryDto? = null,
    val libraries: List<LibrarySummaryDto> = emptyList(),
    val selectedLibraryId: Int? = null,
    val alreadyMember: Boolean = false,
    val message: String? = null,
    val error: String? = null,
    val added: Boolean = false
)

class MemberByQrViewModel(
    private val apiService: ApiService
) : ViewModel() {
    private val _state = MutableStateFlow(MemberByQrState())
    val state: StateFlow<MemberByQrState> = _state.asStateFlow()

    private var currentMembershipNumber: String? = null

    fun load(membershipNumber: String, isRefresh: Boolean = false) {
        if (membershipNumber.isBlank()) {
            _state.update {
                it.copy(
                    isLoading = false,
                    isRefreshing = false,
                    error = "Nario numeris tuščias."
                )
            }
            return
        }

        currentMembershipNumber = membershipNumber

        viewModelScope.launch {
            _state.update {
                it.copy(
                    isLoading = !isRefresh && it.member == null,
                    isRefreshing = isRefresh,
                    message = null,
                    error = null
                )
            }

            try {
                val response = apiService.getMemberByMembershipNumber(membershipNumber)
                _state.value = MemberByQrState(
                    isRefreshing = false,
                    member = response.member,
                    library = response.library,
                    libraries = response.libraries.orEmpty(),
                    selectedLibraryId = response.library?.id,
                    alreadyMember = response.already_member == true,
                    message = response.message
                )
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        error = e.readDisplayableApiErrorMessage("Nepavyko rasti vartotojo.")
                    )
                }
            }
        }
    }

    fun refresh() {
        if (_state.value.isRefreshing || _state.value.isLoading) return
        currentMembershipNumber?.let { load(it, isRefresh = true) }
    }

    fun selectLibrary(libraryId: Int) {
        _state.update {
            it.copy(
                selectedLibraryId = libraryId,
                library = it.libraries.firstOrNull { library -> library.id == libraryId },
                alreadyMember = false,
                message = null,
                error = null
            )
        }
    }

    fun add(membershipNumber: String) {
        viewModelScope.launch {
            _state.update { it.copy(isAdding = true, error = null, message = null) }

            try {
                val response = apiService.addMemberByScannedMembership(
                    MembershipScanRequest(membershipNumber, _state.value.selectedLibraryId)
                )

                _state.update {
                    it.copy(
                        isAdding = false,
                        member = response.member ?: it.member,
                        alreadyMember = response.already_member == true,
                        message = response.message ?: "Narystė pridėta.",
                        added = response.already_member != true
                    )
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isAdding = false,
                        error = e.readDisplayableApiErrorMessage("Nepavyko pridėti vartotojo prie bibliotekos.")
                    )
                }
            }
        }
    }

    companion object {
        fun factory(apiService: ApiService): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return MemberByQrViewModel(apiService) as T
                }
            }
        }
    }
}







