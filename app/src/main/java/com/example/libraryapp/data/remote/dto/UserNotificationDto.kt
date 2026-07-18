package com.example.libraryapp.data.remote.dto

data class UserNotificationDto(
    val id: String,
    val type: String?,
    val kind: String? = null,
    val ui: NotificationUiDto? = null,
    val category: String? = null,
    val icon: String? = null,
    val color: String? = null,
    val badge: String? = null,
    val priority: String? = null,
    val title: String?,
    val message: String?,
    val metadata: NotificationMetadataDto? = null,
    val read_at: String? = null,
    val created_at: String? = null,
    val sender: NotificationSenderDto? = null
)

data class NotificationUiDto(
    val type: String? = null,
    val label: String? = null,
    val category_key: String? = null,
    val category: String? = null,
    val icon: String? = null,
    val color: String? = null
)

data class NotificationMetadataDto(
    val reservation_id: Int? = null,
    val book_id: Int? = null,
    val book_title: String? = null,
    val library_id: Int? = null,
    val scope: String? = null,
    val branch_id: Int? = null,
    val branch_name: String? = null,
    val pickup_branch_id: Int? = null,
    val pickup_branch_name: String? = null,
    val loan_id: Int? = null,
    val copy_id: Int? = null,
    val copy_inventory_code: String? = null,
    val old_queue_position: Int? = null,
    val new_queue_position: Int? = null,
    val queue_position: Int? = null,
    val old_position: Int? = null,
    val new_position: Int? = null,
    val book_copy_id: Int? = null,
    val inventory_code: String? = null,
    val due_at: String? = null,
    val returned_at: String? = null,
    val expires_at: String? = null,
    val reason: String? = null,
    val overdue_days: Int? = null,
    val was_ready: Boolean? = null,
    val is_first_in_queue: Boolean? = null
)







