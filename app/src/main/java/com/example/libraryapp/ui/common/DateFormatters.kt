package com.example.libraryapp.ui.common

import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter

fun formatApiDateTime(value: String?): String {
    if (value.isNullOrBlank()) return "-"

    return try {
        val parsed = OffsetDateTime.parse(value)
        parsed.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
    } catch (_: Exception) {
        value
    }
}

fun isApiDateTimeOverdue(
    dueAt: String?,
    returnedAt: String?,
    status: String?
): Boolean {
    if (returnedAt != null) return false
    if (dueAt.isNullOrBlank()) return false

    return try {
        OffsetDateTime.parse(dueAt).isBefore(OffsetDateTime.now())
    } catch (_: Exception) {
        normalizeStatus(status) == "vėluoja"
    }
}







