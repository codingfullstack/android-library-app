package com.example.libraryapp.ui.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.libraryapp.data.remote.dto.UserNotificationDto
import com.example.libraryapp.ui.common.LibraryAppScaffold
import com.example.libraryapp.ui.common.RefreshableContent
import com.example.libraryapp.ui.common.paginationBottomItem
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter

private enum class NotificationFilter {
    ALL,
    UNREAD,
    INFO,
    SUCCESS,
    WARNING,
    ERROR,
    BOOK,
    RESERVATION,
    LOAN
}

@Composable
fun NotificationsScreen(
    navController: NavController,
    viewModel: NotificationsViewModel = viewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedFilter by remember { mutableStateOf(NotificationFilter.ALL) }

    LaunchedEffect(state.actionMessage) {
        state.actionMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    LaunchedEffect(selectedFilter) {
        viewModel.updateFilters(
            category = selectedFilter.toCategoryKey(),
            unreadOnly = selectedFilter == NotificationFilter.UNREAD
        )
    }

    val filteredNotifications = state.notifications.filter { notification ->
        when (selectedFilter) {
            NotificationFilter.ALL -> true
            NotificationFilter.UNREAD -> notification.read_at == null
            NotificationFilter.INFO -> notification.toNotificationUiModel().categoryKey == "info"
            NotificationFilter.SUCCESS -> notification.toNotificationUiModel().categoryKey == "success"
            NotificationFilter.WARNING -> notification.toNotificationUiModel().categoryKey == "warning"
            NotificationFilter.ERROR -> notification.toNotificationUiModel().categoryKey == "error"
            NotificationFilter.BOOK -> notification.toNotificationUiModel().categoryKey == "book"
            NotificationFilter.RESERVATION -> notification.toNotificationUiModel().categoryKey == "reservation"
            NotificationFilter.LOAN -> notification.toNotificationUiModel().categoryKey == "loan"
        }
    }

    LibraryAppScaffold(
        navController = navController,
        selectedRoute = "notifications",
        title = "Pranešimai",
        subtitle = if (state.unreadCount > 0) {
            "Neskaityti: ${state.unreadCount}"
        } else {
            "Visi pranešimai peržiūrėti"
        },
        showAtgal = true,
        snackbarHostState = snackbarHostState,
        actions = {
            if (state.unreadCount > 0) {
                Box {
                    IconButton(
                        onClick = { viewModel.markAllRead() },
                        enabled = !state.isMarkingRead
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircleOutline,
                            contentDescription = "Pažymėti visus kaip perskaitytus"
                        )
                    }
                    Badge(
                        modifier = Modifier.align(Alignment.TopEnd),
                        containerColor = MaterialTheme.colorScheme.error
                    ) {
                        Text(state.unreadCount.coerceAtMost(99).toString())
                    }
                }
            }
        }
    ) { padding ->
        RefreshableContent(
            isRefreshing = state.isRefreshing,
            onRefresh = viewModel::refresh,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when {
                state.isLoading -> LoadingState()
                state.error != null && state.notifications.isEmpty() -> ErrorState(
                    message = state.error ?: "Nepavyko gauti pranešimų.",
                    onRetry = { viewModel.loadNotifications() }
                )
                else -> NotificationList(
                    pagination = state.pagination,
                    selectedFilter = selectedFilter,
                    notifications = state.notifications,
                    filteredNotifications = filteredNotifications,
                    onFilterSelected = { selectedFilter = it },
                    onNotificationClick = { viewModel.markRead(it) },
                    onLoadMore = viewModel::loadMore,
                    onRetry = viewModel::retry
                )
            }
        }
    }
}

@Composable
private fun LoadingState() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CircularProgressIndicator()
        Text("Kraunami pranešimai...")
    }
}

@Composable
private fun ErrorState(
    message: String,
    onRetry: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = message,
            color = MaterialTheme.colorScheme.error
        )
        Button(onClick = onRetry) {
            Text("Bandyti dar kartą")
        }
    }
}

@Composable
private fun NotificationList(
    pagination: com.example.libraryapp.data.pagination.PaginationState<UserNotificationDto, com.example.libraryapp.data.repository.NotificationListFilters>,
    selectedFilter: NotificationFilter,
    notifications: List<UserNotificationDto>,
    filteredNotifications: List<UserNotificationDto>,
    onFilterSelected: (NotificationFilter) -> Unit,
    onNotificationClick: (UserNotificationDto) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            NotificationFilterRow(
                selectedFilter = selectedFilter,
                notifications = notifications,
                onSelect = onFilterSelected
            )
        }

        if (filteredNotifications.isEmpty() && !pagination.isRefreshing) {
            item {
                EmptyNotificationsCard()
            }
        }

        items(filteredNotifications, key = { it.id }) { notification ->
            NotificationCard(
                notification = notification,
                onClick = { onNotificationClick(notification) }
            )
        }

        paginationBottomItem(
            pagination = pagination,
            onLoadMore = onLoadMore,
            onRetry = onRetry
        )
    }
}

@Composable
private fun NotificationFilterRow(
    selectedFilter: NotificationFilter,
    notifications: List<UserNotificationDto>,
    onSelect: (NotificationFilter) -> Unit
) {
    val counts = mapOf(
        NotificationFilter.ALL to notifications.size,
        NotificationFilter.UNREAD to notifications.count { it.read_at == null },
        NotificationFilter.INFO to notifications.count { it.toNotificationUiModel().categoryKey == "info" },
        NotificationFilter.SUCCESS to notifications.count { it.toNotificationUiModel().categoryKey == "success" },
        NotificationFilter.WARNING to notifications.count { it.toNotificationUiModel().categoryKey == "warning" },
        NotificationFilter.ERROR to notifications.count { it.toNotificationUiModel().categoryKey == "error" },
        NotificationFilter.BOOK to notifications.count { it.toNotificationUiModel().categoryKey == "book" },
        NotificationFilter.RESERVATION to notifications.count { it.toNotificationUiModel().categoryKey == "reservation" },
        NotificationFilter.LOAN to notifications.count { it.toNotificationUiModel().categoryKey == "loan" }
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        NotificationFilter.entries.forEach { filter ->
            FilterChip(
                selected = selectedFilter == filter,
                onClick = { onSelect(filter) },
                label = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = when (filter) {
                                NotificationFilter.ALL -> "Visi"
                                NotificationFilter.UNREAD -> "Neskaityti"
                                NotificationFilter.INFO -> "Informaciniai"
                                NotificationFilter.SUCCESS -> "Atlikta"
                                NotificationFilter.WARNING -> "Perspėjimai"
                                NotificationFilter.ERROR -> "Klaidos"
                                NotificationFilter.BOOK -> "Knygos"
                                NotificationFilter.RESERVATION -> "Rezervacijos"
                                NotificationFilter.LOAN -> "Paskolos"
                            }
                        )
                        Text(
                            text = counts[filter].toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selectedFilter == filter) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            )
        }
    }
}

@Composable
private fun NotificationCard(
    notification: UserNotificationDto,
    onClick: () -> Unit
) {
    val tone = notification.toNotificationUiModel()
    val isUnread = notification.read_at == null

    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = isUnread, onClick = onClick)
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .size(8.dp)
                    .background(
                        color = if (isUnread) tone.foreground else androidx.compose.ui.graphics.Color.Transparent,
                        shape = CircleShape
                    )
            )

            Surface(
                shape = CircleShape,
                color = tone.background.copy(alpha = 0.14f),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = tone.icon,
                        contentDescription = null,
                        tint = tone.foreground,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = notification.title ?: "Pranešimas",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = formatNotificationDate(notification.created_at),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 12.dp)
                    )
                }

                Text(
                    text = notification.message ?: "-",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )

                tone.branchDetail?.let { branch ->
                    Text(
                        text = "${branch.label}: ${branch.name}",
                        style = MaterialTheme.typography.bodySmall,
                        color = tone.foreground,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NotificationTypePill(
                            text = tone.category,
                            foreground = tone.foreground
                        )

                        if (notification.sender?.name != null) {
                            Text(
                                text = notification.sender.name,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationTypePill(
    text: String,
    foreground: Color
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = foreground.copy(alpha = 0.10f)
    ) {
        Text(
            text = text,
            color = foreground,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun EmptyNotificationsCard() {
    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.NotificationsNone,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(28.dp)
            )
            Text(
                text = "Pranešimų nerasta",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Nauji sistemos ir bibliotekos pranešimai bus rodomi čia.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun formatNotificationDate(value: String?): String {
    if (value.isNullOrBlank()) return "-"

    return try {
        val createdAt = OffsetDateTime.parse(value)
        val now = OffsetDateTime.now()
        val duration = java.time.Duration.between(createdAt, now)
        val localDate = createdAt.toLocalDate()

        when {
            duration.toMinutes() < 60 -> "Prieš ${duration.toMinutes().coerceAtLeast(1)} min."
            duration.toHours() < 24 && localDate == now.toLocalDate() -> "Prieš ${duration.toHours()} val."
            localDate == LocalDate.now().minusDays(1) -> {
                "Vakar ${createdAt.format(DateTimeFormatter.ofPattern("HH:mm"))}"
            }
            else -> createdAt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
        }
    } catch (_: Exception) {
        value
    }
}

private fun NotificationFilter.toCategoryKey(): String? {
    return when (this) {
        NotificationFilter.ALL,
        NotificationFilter.UNREAD -> null
        NotificationFilter.INFO -> "info"
        NotificationFilter.SUCCESS -> "success"
        NotificationFilter.WARNING -> "warning"
        NotificationFilter.ERROR -> "error"
        NotificationFilter.BOOK -> "book"
        NotificationFilter.RESERVATION -> "reservation"
        NotificationFilter.LOAN -> "loan"
    }
}
