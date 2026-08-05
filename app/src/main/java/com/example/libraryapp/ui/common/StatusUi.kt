package com.example.libraryapp.ui.common

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.libraryapp.R
import com.example.libraryapp.data.remote.dto.ActiveLoanDto
import com.example.libraryapp.data.remote.dto.ActiveLoanListItemDto
import com.example.libraryapp.data.remote.dto.BookCopyDto
import com.example.libraryapp.data.remote.dto.ReservationDto

enum class ReservationDisplayStatus {
    ACTIVE,
    READY,
    FULFILLED,
    CANCELLED,
    EXPIRED,
    UNKNOWN
}

enum class LoanDisplayStatus {
    ACTIVE,
    DUE_SOON,
    OVERDUE,
    RETURNED,
    UNKNOWN
}

enum class BookCopyDisplayStatus {
    AVAILABLE,
    ISSUED,
    LOST,
    MAINTENANCE,
    WITHDRAWN,
    RETURNED,
    UNKNOWN
}

enum class StatusColorToken {
    SUCCESS,
    WARNING,
    DANGER,
    INFO,
    PRIMARY,
    NEUTRAL
}

enum class StatusIconToken {
    BOOKMARK,
    CHECK,
    CLOCK,
    WARNING,
    INVENTORY,
    SCHEDULE
}

enum class BadgeStyle {
    SOFT,
    STRONG
}

data class StatusUiStyle(
    @param:StringRes val labelRes: Int,
    val colorToken: StatusColorToken,
    val iconToken: StatusIconToken,
    val badgeStyle: BadgeStyle = BadgeStyle.SOFT
)

fun ReservationDto.displayStatus(): ReservationDisplayStatus {
    if (is_ready == true) return ReservationDisplayStatus.READY

    return when (normalizeStatus(status)) {
        "laukia", "aktyvi", "active" -> ReservationDisplayStatus.ACTIVE
        "paruošta", "paruosta", "ready" -> ReservationDisplayStatus.READY
        "įvykdyta", "ivykdyta", "fulfilled" -> ReservationDisplayStatus.FULFILLED
        "atšaukta", "atsaukta", "cancelled", "canceled" -> ReservationDisplayStatus.CANCELLED
        "pasibaigusi", "expired" -> ReservationDisplayStatus.EXPIRED
        else -> when {
            is_pending == true || is_current == true -> ReservationDisplayStatus.ACTIVE
            else -> ReservationDisplayStatus.UNKNOWN
        }
    }
}

fun ReservationDisplayStatus.uiStyle(): StatusUiStyle {
    return when (this) {
        ReservationDisplayStatus.ACTIVE -> StatusUiStyle(
            labelRes = R.string.reservation_status_active,
            colorToken = StatusColorToken.PRIMARY,
            iconToken = StatusIconToken.BOOKMARK
        )
        ReservationDisplayStatus.READY -> StatusUiStyle(
            labelRes = R.string.reservation_status_ready,
            colorToken = StatusColorToken.INFO,
            iconToken = StatusIconToken.CLOCK
        )
        ReservationDisplayStatus.FULFILLED -> StatusUiStyle(
            labelRes = R.string.reservation_status_fulfilled,
            colorToken = StatusColorToken.SUCCESS,
            iconToken = StatusIconToken.CHECK
        )
        ReservationDisplayStatus.CANCELLED -> StatusUiStyle(
            labelRes = R.string.reservation_status_cancelled,
            colorToken = StatusColorToken.DANGER,
            iconToken = StatusIconToken.WARNING
        )
        ReservationDisplayStatus.EXPIRED -> StatusUiStyle(
            labelRes = R.string.reservation_status_expired,
            colorToken = StatusColorToken.NEUTRAL,
            iconToken = StatusIconToken.CLOCK
        )
        ReservationDisplayStatus.UNKNOWN -> StatusUiStyle(
            labelRes = R.string.status_unknown,
            colorToken = StatusColorToken.NEUTRAL,
            iconToken = StatusIconToken.BOOKMARK
        )
    }
}

fun ActiveLoanListItemDto.displayStatus(): LoanDisplayStatus {
    return loanDisplayStatus(
        status = status,
        returnedAt = returned_at,
        isOverdue = is_overdue,
        isDueSoon = is_due_soon
    )
}

fun ActiveLoanDto.displayStatus(): LoanDisplayStatus {
    return loanDisplayStatus(
        status = status,
        returnedAt = returned_at,
        isOverdue = is_overdue,
        isDueSoon = is_due_soon
    )
}

fun loanDisplayStatus(
    status: String?,
    returnedAt: String?,
    isOverdue: Boolean?,
    isDueSoon: Boolean?
): LoanDisplayStatus {
    val normalized = normalizeStatus(status)

    return when {
        returnedAt != null || normalized == "grąžinta" || normalized == "grazinta" -> LoanDisplayStatus.RETURNED
        isOverdue == true || normalized == "vėluoja" || normalized == "veluoja" -> LoanDisplayStatus.OVERDUE
        isDueSoon == true -> LoanDisplayStatus.DUE_SOON
        normalized == "aktyvi" || normalized == "active" || normalized == "išduota" || normalized == "isduota" -> LoanDisplayStatus.ACTIVE
        else -> LoanDisplayStatus.UNKNOWN
    }
}

fun LoanDisplayStatus.uiStyle(): StatusUiStyle {
    return when (this) {
        LoanDisplayStatus.ACTIVE -> StatusUiStyle(
            labelRes = R.string.loan_status_active,
            colorToken = StatusColorToken.SUCCESS,
            iconToken = StatusIconToken.SCHEDULE
        )
        LoanDisplayStatus.DUE_SOON -> StatusUiStyle(
            labelRes = R.string.loan_status_due_soon,
            colorToken = StatusColorToken.WARNING,
            iconToken = StatusIconToken.CLOCK
        )
        LoanDisplayStatus.OVERDUE -> StatusUiStyle(
            labelRes = R.string.loan_status_overdue,
            colorToken = StatusColorToken.DANGER,
            iconToken = StatusIconToken.WARNING
        )
        LoanDisplayStatus.RETURNED -> StatusUiStyle(
            labelRes = R.string.loan_status_returned,
            colorToken = StatusColorToken.INFO,
            iconToken = StatusIconToken.CHECK
        )
        LoanDisplayStatus.UNKNOWN -> StatusUiStyle(
            labelRes = R.string.status_unknown,
            colorToken = StatusColorToken.NEUTRAL,
            iconToken = StatusIconToken.SCHEDULE
        )
    }
}

fun BookCopyDto.displayStatus(): BookCopyDisplayStatus {
    return bookCopyDisplayStatus(status)
}

fun bookCopyDisplayStatus(status: String?): BookCopyDisplayStatus {
    return when (normalizeStatus(status)) {
        "laisva" -> BookCopyDisplayStatus.AVAILABLE
        "išduota", "isduota", "vėluoja", "veluoja" -> BookCopyDisplayStatus.ISSUED
        "prarasta" -> BookCopyDisplayStatus.LOST
        "tvarkoma" -> BookCopyDisplayStatus.MAINTENANCE
        "nurašyta", "nurasyta" -> BookCopyDisplayStatus.WITHDRAWN
        "grąžinta", "grazinta" -> BookCopyDisplayStatus.RETURNED
        else -> BookCopyDisplayStatus.UNKNOWN
    }
}

fun BookCopyDisplayStatus.uiStyle(): StatusUiStyle {
    return when (this) {
        BookCopyDisplayStatus.AVAILABLE -> StatusUiStyle(
            labelRes = R.string.book_copy_status_available,
            colorToken = StatusColorToken.SUCCESS,
            iconToken = StatusIconToken.INVENTORY
        )
        BookCopyDisplayStatus.ISSUED -> StatusUiStyle(
            labelRes = R.string.book_copy_status_issued,
            colorToken = StatusColorToken.WARNING,
            iconToken = StatusIconToken.INVENTORY
        )
        BookCopyDisplayStatus.LOST -> StatusUiStyle(
            labelRes = R.string.book_copy_status_lost,
            colorToken = StatusColorToken.DANGER,
            iconToken = StatusIconToken.WARNING
        )
        BookCopyDisplayStatus.MAINTENANCE -> StatusUiStyle(
            labelRes = R.string.book_copy_status_maintenance,
            colorToken = StatusColorToken.DANGER,
            iconToken = StatusIconToken.WARNING
        )
        BookCopyDisplayStatus.WITHDRAWN -> StatusUiStyle(
            labelRes = R.string.book_copy_status_withdrawn,
            colorToken = StatusColorToken.DANGER,
            iconToken = StatusIconToken.WARNING
        )
        BookCopyDisplayStatus.RETURNED -> StatusUiStyle(
            labelRes = R.string.loan_status_returned,
            colorToken = StatusColorToken.INFO,
            iconToken = StatusIconToken.CHECK
        )
        BookCopyDisplayStatus.UNKNOWN -> StatusUiStyle(
            labelRes = R.string.status_unknown,
            colorToken = StatusColorToken.NEUTRAL,
            iconToken = StatusIconToken.INVENTORY
        )
    }
}

@Composable
fun StatusColorToken.backgroundColor(): Color {
    return when (this) {
        StatusColorToken.SUCCESS -> Color(0xFFEAF7F2)
        StatusColorToken.WARNING -> Color(0xFFFFF5E3)
        StatusColorToken.DANGER -> Color(0xFFFFECEC)
        StatusColorToken.INFO -> Color(0xFFEAF2FF)
        StatusColorToken.PRIMARY -> Color(0xFFF1EEFF)
        StatusColorToken.NEUTRAL -> Color(0xFFF3F4F6)
    }
}

@Composable
fun StatusColorToken.foregroundColor(): Color {
    return when (this) {
        StatusColorToken.SUCCESS -> Color(0xFF17875B)
        StatusColorToken.WARNING -> Color(0xFFEF9B0F)
        StatusColorToken.DANGER -> Color(0xFFE45757)
        StatusColorToken.INFO -> Color(0xFF2563EB)
        StatusColorToken.PRIMARY -> Color(0xFF6C4BFF)
        StatusColorToken.NEUTRAL -> Color(0xFF6B7280)
    }
}

@Composable
fun StatusIconToken.imageVector(): ImageVector {
    return when (this) {
        StatusIconToken.BOOKMARK -> Icons.Filled.BookmarkBorder
        StatusIconToken.CHECK -> Icons.Filled.CheckCircleOutline
        StatusIconToken.CLOCK -> Icons.Filled.AccessTime
        StatusIconToken.WARNING -> Icons.Filled.ErrorOutline
        StatusIconToken.INVENTORY -> Icons.Filled.Inventory2
        StatusIconToken.SCHEDULE -> Icons.Filled.Schedule
    }
}

@Composable
fun StatusBadge(
    style: StatusUiStyle,
    modifier: Modifier = Modifier,
    fontWeight: FontWeight = FontWeight.SemiBold,
    showIcon: Boolean = false
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = style.colorToken.backgroundColor()
    ) {
        androidx.compose.foundation.layout.Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            if (showIcon) {
                Icon(
                    imageVector = style.iconToken.imageVector(),
                    contentDescription = null,
                    tint = style.colorToken.foregroundColor()
                )
            }
            Text(
                text = stringResource(style.labelRes),
                color = style.colorToken.foregroundColor(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = fontWeight
            )
        }
    }
}
