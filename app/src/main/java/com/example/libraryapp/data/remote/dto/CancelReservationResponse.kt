package com.example.libraryapp.data.remote.dto

data class CancelReservationResponse(
    val message: String,
    val reservation: ReservationDto?
)
