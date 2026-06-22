package com.example.libraryapp.data.repository

import com.example.libraryapp.data.remote.ApiService
import com.example.libraryapp.data.remote.dto.ActiveLoanListItemDto
import com.example.libraryapp.data.remote.dto.MessageResponse

class LoansSaugykla(
    private val api: ApiService
) {
    suspend fun getActiveLoans(): List<ActiveLoanListItemDto> {
        return api.getActiveLoans()
    }

    suspend fun returnBookCopy(copyId: Int): MessageResponse {
        return api.returnBookCopy(copyId)
    }
}






