package com.example.libraryapp.data.remote.dto
import com.google.gson.annotations.SerializedName

data class BookCopyDto(
    val id: Int,
    val library_id: Int?,

    @SerializedName("inventory_code")
    val inventory_code: String?,

    val qr_code: String?,
    val barcode: String?,
    val status: String?,

    @SerializedName("status_label")
    val statusLabel: String?,

    @SerializedName("condition_status")
    val condition_status: String?,

    @SerializedName("condition_label")
    val conditionLabel: String?,

    val notes: String?,
    val book: BookByQrDto?,
    val branch: BranchDto?,
    val location: LocationDto?,

    @SerializedName("active_loan")
    val activeLoan: ActiveLoanDto?,

    @SerializedName("current_reservation")
    val currentReservation: ReservationDto?,

    @SerializedName("can_borrow")
    val canBorrow: Boolean?,

    @SerializedName("can_return")
    val canReturn: Boolean?,

    @SerializedName("can_manage")
    val canManage: Boolean?,

    @SerializedName("available_lifecycle_transitions")
    val availableLifecycleTransitions: List<String>?,

    @SerializedName("lifecycle_transition_labels")
    val lifecycleTransitionLabels: Map<String, String>?
)







