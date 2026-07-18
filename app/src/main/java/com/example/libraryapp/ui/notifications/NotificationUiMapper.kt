package com.example.libraryapp.ui.notifications

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.libraryapp.data.remote.dto.UserNotificationDto

data class NotificationUiModel(
    val category: String,
    val categoryKey: String,
    val icon: ImageVector,
    val foreground: Color,
    val background: Color,
    val branchDetail: NotificationBranchDetail? = null
)

data class NotificationBranchDetail(
    val label: String,
    val name: String
)

fun UserNotificationDto.toNotificationUiModel(): NotificationUiModel {
    val colorToken = ui?.color ?: color ?: "Blue"
    val palette = notificationPalette(colorToken)

    return NotificationUiModel(
        category = ui?.category ?: category ?: "Informacinis",
        categoryKey = ui?.category_key ?: "info",
        icon = notificationIcon(ui?.icon ?: icon ?: "info"),
        foreground = palette.first,
        background = palette.second,
        branchDetail = notificationBranchDetail()
    )
}

private fun UserNotificationDto.notificationBranchDetail(): NotificationBranchDetail? {
    val metadata = metadata ?: return null
    val typeKey = kind ?: type ?: ui?.type ?: return null

    val detail = when (typeKey) {
        "reservation_created", "reservation.created" -> {
            metadata.branch_name
                ?.takeIf { metadata.scope == "branch" }
                ?.let { NotificationBranchDetail("Pasirinktas filialas", it) }
        }

        "reservation_ready", "reservation.ready",
        "reservation_expired", "reservation.expired" -> {
            metadata.pickup_branch_name
                ?.let { NotificationBranchDetail("Atsiėmimo filialas", it) }
        }

        "reservation_cancelled", "reservation.cancelled" -> {
            metadata.pickup_branch_name
                ?.takeIf { metadata.was_ready == true }
                ?.let { NotificationBranchDetail("Atsiėmimo filialas buvo", it) }
        }

        "reservation_fulfilled", "reservation.fulfilled" -> {
            metadata.branch_name
                ?.let { NotificationBranchDetail("Išduota filiale", it) }
        }

        "book_returned", "book.returned" -> {
            metadata.branch_name
                ?.let { NotificationBranchDetail("Grąžinta filiale", it) }
        }

        else -> null
    }

    return detail?.takeUnless { branch ->
        message?.contains(branch.name, ignoreCase = true) == true
    }
}

private fun notificationPalette(color: String): Pair<Color, Color> {
    return when (color.lowercase()) {
        "blue" -> Color(0xFF2563EB) to Color(0xFFEFF6FF)
        "green" -> Color(0xFF16A34A) to Color(0xFFF0FDF4)
        "orange" -> Color(0xFFEA580C) to Color(0xFFFFF7ED)
        "red" -> Color(0xFFDC2626) to Color(0xFFFEF2F2)
        "purple" -> Color(0xFF7C3AED) to Color(0xFFF5F3FF)
        "indigo" -> Color(0xFF4F46E5) to Color(0xFFEEF2FF)
        "teal" -> Color(0xFF0D9488) to Color(0xFFF0FDFA)
        else -> Color(0xFF2563EB) to Color(0xFFEFF6FF)
    }
}

private fun notificationIcon(icon: String): ImageVector {
    return when (icon) {
        "info" -> Icons.Filled.Info
        "check_circle" -> Icons.Filled.CheckCircleOutline
        "warning" -> Icons.Filled.WarningAmber
        "error" -> Icons.Filled.ErrorOutline
        "book" -> Icons.AutoMirrored.Filled.MenuBook
        "bookmark" -> Icons.Filled.BookmarkBorder
        "schedule" -> Icons.Filled.Schedule
        else -> Icons.Filled.Info
    }
}
