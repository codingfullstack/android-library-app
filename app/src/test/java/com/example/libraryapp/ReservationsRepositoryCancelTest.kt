package com.example.libraryapp

import com.example.libraryapp.data.remote.ApiService
import com.example.libraryapp.data.remote.dto.CancelReservationResponse
import com.example.libraryapp.data.remote.dto.ReservationDto
import com.example.libraryapp.data.repository.ReservationCancellationException
import com.example.libraryapp.data.repository.ReservationsSaugykla
import java.io.IOException
import java.lang.reflect.Proxy
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class ReservationsRepositoryCancelTest {
    @Test
    fun cancelReservationReturnsServerReservation() = runBlocking {
        val serverReservation = reservation(id = 42, status = "atsaukta", canCancel = false)
        val repository = ReservationsSaugykla(
            api = apiReturning(CancelReservationResponse("Rezervacija atsaukta.", serverReservation))
        )

        val result = repository.cancelReservation(42)

        assertEquals("Rezervacija atsaukta.", result.message)
        assertEquals(serverReservation, result.reservation)
        assertFalse(result.reservation.can_cancel == true)
    }

    @Test
    fun cancelReservationMaps403() = runBlocking {
        assertCancelError(403, "Neturite teises.", "Neturite")
    }

    @Test
    fun cancelReservationMaps409() = runBlocking {
        assertCancelError(409, "Busena pasikeite.", "pasikeit")
    }

    @Test
    fun cancelReservationMaps422() = runBlocking {
        assertCancelError(422, "Rezervacijos atsaukti negalima.", "negalima")
    }

    @Test
    fun cancelReservationMapsNetworkError() = runBlocking {
        val repository = ReservationsSaugykla(apiThrowing(IOException("offline")))

        try {
            repository.cancelReservation(42)
            fail("Expected ReservationCancellationException")
        } catch (error: ReservationCancellationException) {
            assertEquals(null, error.statusCode)
            assertEquals("Nepavyko prisijungti prie serverio. Patikrinkite interneto ryšį.", error.message)
        }
    }

    private suspend fun assertCancelError(statusCode: Int, serverMessage: String, expectedMessagePart: String) {
        val repository = ReservationsSaugykla(apiThrowing(httpException(statusCode, serverMessage)))

        try {
            repository.cancelReservation(42)
            fail("Expected ReservationCancellationException")
        } catch (error: ReservationCancellationException) {
            assertEquals(statusCode, error.statusCode)
            assertTrue(error.message.orEmpty().contains(expectedMessagePart))
        }
    }

    private fun apiReturning(response: CancelReservationResponse): ApiService {
        return apiProxy { response }
    }

    private fun apiThrowing(error: Throwable): ApiService {
        return apiProxy { throw error }
    }

    private fun apiProxy(cancel: () -> Any?): ApiService {
        return Proxy.newProxyInstance(
            ApiService::class.java.classLoader,
            arrayOf(ApiService::class.java)
        ) { _, method, args ->
            when (method.name) {
                "cancelReservation" -> cancel()
                "getReservations" -> error("getReservations was not expected")
                "toString" -> "FakeApiService"
                "hashCode" -> System.identityHashCode(args)
                "equals" -> false
                else -> error("${method.name} was not expected")
            }
        } as ApiService
    }

    private fun httpException(statusCode: Int, message: String): HttpException {
        val body = """{"message":"$message"}"""
            .toResponseBody("application/json".toMediaType())
        return HttpException(Response.error<CancelReservationResponse>(statusCode, body))
    }

    private fun reservation(
        id: Int,
        status: String = "laukia",
        canCancel: Boolean = true
    ): ReservationDto {
        return ReservationDto(
            id = id,
            library_id = 1,
            book_id = 7,
            user_id = 9,
            scope = "library",
            branch_id = null,
            status = status,
            status_label = status,
            reserved_at = "2026-07-27T10:00:00Z",
            ready_at = null,
            expires_at = null,
            notes = null,
            is_pending = status != "atsaukta",
            is_ready = false,
            is_current = status != "atsaukta",
            can_cancel = canCancel,
            display_status = status,
            reservation_scope = "library",
            book = null,
            user = null,
            branch = null,
            pickup_branch = null,
            queuePosition = 1,
            queueSize = 1
        )
    }
}
