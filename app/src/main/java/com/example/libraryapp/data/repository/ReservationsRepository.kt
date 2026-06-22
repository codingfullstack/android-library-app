package com.example.libraryapp.data.repository

import com.example.libraryapp.data.remote.ApiService
import com.example.libraryapp.data.remote.dto.ReservationsResponseDto

class ReservationsSaugykla(
    private val api: ApiService
) {
    suspend fun getReservations(
        search: String? = null,
        status: String? = null
    ): ReservationsResponseDto {
        return api.getReservations(
            search = search?.takeIf { it.isNotBlank() },
            status = status,
            perPage = 100
        )
    }
}







