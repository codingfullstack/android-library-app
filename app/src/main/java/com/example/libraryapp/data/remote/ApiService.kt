package com.example.libraryapp.data.remote

import com.example.libraryapp.data.remote.dto.BookDetailsDto
import com.example.libraryapp.data.remote.dto.BookDto
import com.example.libraryapp.data.remote.dto.BorrowRequest
import com.example.libraryapp.data.remote.dto.LoginRequest
import com.example.libraryapp.data.remote.dto.LoginResponse
import com.example.libraryapp.data.remote.dto.MeResponse
import com.example.libraryapp.data.remote.dto.MemberDashboardDto
import com.example.libraryapp.data.remote.dto.MemberDto
import com.example.libraryapp.data.remote.dto.MessageResponse
import com.example.libraryapp.data.remote.dto.MemberScanResponseDto
import com.example.libraryapp.data.remote.dto.MembershipScanRequest
import com.example.libraryapp.data.remote.dto.NotificationsResponseDto
import com.example.libraryapp.data.remote.dto.ReservationsResponseDto
import com.example.libraryapp.data.remote.dto.UnreadCountResponse
import com.example.libraryapp.data.remote.dto.UserDto
import com.example.libraryapp.data.remote.dto.ActiveLoanListItemDto
import com.example.libraryapp.data.remote.dto.BookCopyByQrResponseDto
import com.example.libraryapp.data.remote.dto.BookCopyDto
import com.example.libraryapp.data.remote.dto.CancelReservationResponse
import com.example.libraryapp.data.remote.dto.CreateReservationRequest
import com.example.libraryapp.data.remote.dto.CreateReservationResponse
import com.example.libraryapp.data.remote.dto.DashboardSummaryResponseDto
import com.example.libraryapp.data.remote.dto.DeviceTokenRequest
import com.example.libraryapp.data.remote.dto.LifecycleRequest
import com.example.libraryapp.data.remote.dto.LifecycleResponse
import com.example.libraryapp.data.remote.dto.JoinLibraryResponse
import com.example.libraryapp.data.remote.dto.PaginatedResponseDto
import com.example.libraryapp.data.remote.dto.PublicLibrariesResponse
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.HTTP
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {

    @POST("auth/login")
    suspend fun login(
        @Body request: LoginRequest
    ): LoginResponse

    @POST("auth/logout")
    suspend fun logout(): MessageResponse

    @GET("auth/me")
    suspend fun getMe(): MeResponse

    @GET("auth/dashboard/summary")
    suspend fun getDashboardSummary(): DashboardSummaryResponseDto

    @POST("auth/device-token")
    suspend fun storeDeviceToken(
        @Body request: DeviceTokenRequest
    ): MessageResponse

    @HTTP(method = "DELETE", path = "auth/device-token", hasBody = true)
    suspend fun deleteDeviceToken(
        @Body request: DeviceTokenRequest
    ): MessageResponse

    @GET("auth/books")
    suspend fun getBooks(
        @Query("search") search: String? = null,
        @Query("availability") availability: String? = null,
        @Query("sort") sort: String? = null,
        @Query("direction") direction: String? = null,
        @Query("per_page") perPage: Int = 100,
        @Query("page") page: Int? = null,
        @Query("scope_to_assigned_branch") scopeToAssignedBranch: Int = 1
    ): PaginatedResponseDto<BookDto>

    @GET("auth/books/{id}")
    suspend fun getBookDetails(
        @Path("id") id: Int
    ): BookDetailsDto

    @GET("auth/members/search")
    suspend fun searchMembers(
        @Query("q") query: String
    ): List<MemberDto>

    @POST("auth/book-copies/{id}/borrow")
    suspend fun borrowBookCopy(
        @Path("id") id: Int,
        @Body request: BorrowRequest
    ): MessageResponse

    @POST("auth/book-copies/{id}/return")
    suspend fun returnBookCopy(
        @Path("id") id: Int
    ): MessageResponse

    @PATCH("auth/book-copies/{id}/lifecycle")
    suspend fun updateBookCopyLifecycle(
        @Path("id") id: Int,
        @Body request: LifecycleRequest
    ): LifecycleResponse

    @POST("auth/reservations")
    suspend fun createReservation(
        @Body request: CreateReservationRequest
    ): CreateReservationResponse

    @GET("auth/reservations")
    suspend fun getReservations(
        @Query("search") search: String? = null,
        @Query("status") status: String? = null,
        @Query("per_page") perPage: Int = 100,
        @Query("page") page: Int? = null
    ): ReservationsResponseDto

    @PATCH("auth/reservations/{reservation}/cancel")
    suspend fun cancelReservation(
        @Path("reservation") reservationId: Int
    ): CancelReservationResponse

    @GET("auth/loans/active")
    suspend fun getActiveLoans(
        @Query("search") search: String? = null,
        @Query("status") status: String? = null,
        @Query("per_page") perPage: Int = 100,
        @Query("page") page: Int? = null
    ): PaginatedResponseDto<ActiveLoanListItemDto>

    @GET("auth/member/dashboard")
    suspend fun getMemberDashboard(): MemberDashboardDto

    @GET("auth/libraries/public")
    suspend fun getPublicLibraries(): PublicLibrariesResponse

    @POST("auth/libraries/{id}/join")
    suspend fun joinPublicLibrary(
        @Path("id") id: Int
    ): JoinLibraryResponse

    @GET("auth/notifications")
    suspend fun getNotifications(
        @Query("per_page") perPage: Int = 100,
        @Query("page") page: Int? = null
    ): NotificationsResponseDto

    @GET("auth/notifications/unread-count")
    suspend fun getUnreadNotificationCount(): UnreadCountResponse

    @POST("auth/notifications/read-all")
    suspend fun markAllNotificationsRead(): MessageResponse

    @POST("auth/notifications/{id}/read")
    suspend fun markNotificationRead(
        @Path("id") id: String
    ): MessageResponse

    @GET("auth/book-copies/by-qr")
    suspend fun getBookCopyByQr(
        @Query("qr_code") qrCode: String
    ): BookCopyDto

    @GET("auth/members/by-membership/{membershipNumber}")
    suspend fun getMemberByMembershipNumber(
        @Path("membershipNumber") membershipNumber: String
    ): MemberScanResponseDto

    @POST("auth/memberships/scan")
    suspend fun addMemberByScannedMembership(
        @Body request: MembershipScanRequest
    ): MemberScanResponseDto
}








