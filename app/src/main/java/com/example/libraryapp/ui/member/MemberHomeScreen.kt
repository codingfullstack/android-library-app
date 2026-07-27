package com.example.libraryapp.ui.member

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.libraryapp.data.remote.dto.ActiveLoanListItemDto
import com.example.libraryapp.data.remote.dto.MemberDashboardDto
import com.example.libraryapp.data.remote.dto.ReservationDto
import com.example.libraryapp.ui.common.LibraryAppScaffold
import com.example.libraryapp.ui.common.LoanDisplayStatus
import com.example.libraryapp.ui.common.RefreshableContent
import com.example.libraryapp.ui.common.displayStatus
import com.example.libraryapp.ui.common.formatApiDateTime
import com.example.libraryapp.ui.common.foregroundColor
import com.example.libraryapp.ui.common.backgroundColor
import com.example.libraryapp.ui.common.uiStyle

@Composable
fun MemberHomeScreen(
    navController: NavController,
    viewModel: MemberHomeViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()
    val unreadCount by viewModel.unreadCount.collectAsStateWithLifecycle()
    val dashboard = state.dashboard

    LibraryAppScaffold(
        navController = navController,
        selectedRoute = "home",
        title = "LibraryApp",
        subtitle = state.user?.let { "Sveiki, ${it.name}!" } ?: "Jūsų bibliotekos informacija",
        actions = {
            NotificationBell(
                count = unreadCount,
                onClick = { navController.navigate("notifications") }
            )
        }
    ) { padding ->
        RefreshableContent(
            isRefreshing = state.isRefreshing,
            onRefresh = viewModel::refresh,
            modifier = Modifier.fillMaxSize(),
            indicatorTopPadding = padding.calculateTopPadding()
        ) {
        when {
            state.isLoading -> MemberLoadingState(padding)
            state.error != null && dashboard == null -> MemberErrorState(
                padding = padding,
                message = state.error ?: "Nepavyko gauti nario informacijos.",
                onRetry = viewModel::loadDashboard
            )
            dashboard != null -> MemberDashboardContent(
                padding = padding,
                dashboard = dashboard,
                unreadCount = unreadCount,
                memberName = state.user?.name ?: "Nary",
                onOpenBooks = { navController.navigate("books") { launchSingleTop = true } },
                onOpenLoans = { navController.navigate("my_loans") { launchSingleTop = true } },
                onOpenReservations = { navController.navigate("my_reservations") { launchSingleTop = true } },
                onOpenNotifications = { navController.navigate("notifications") }
            )
        }
        }
    }
}

@Composable
private fun MemberDashboardContent(
    padding: PaddingValues,
    dashboard: MemberDashboardDto,
    unreadCount: Int,
    memberName: String,
    onOpenBooks: () -> Unit,
    onOpenLoans: () -> Unit,
    onOpenReservations: () -> Unit,
    onOpenNotifications: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            MemberHeroCard(
                memberName = memberName
            )
        }

        item {
            SearchActionCard(onClick = onOpenBooks)
        }

        item {
            SectionHeader(
                title = "Apžvalga",
                actionText = "Ziureti daugiau",
                onActionClick = onOpenLoans
            )
        }

        item {
            StatsGrid(
                items = listOf(
                    StatUiItem(
                        title = "Išduotos",
                        value = dashboard.active_loans_count.toString(),
                        subtitle = "Aktyvios knygos",
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        tint = Color(0xFF1A936F),
                        background = Color(0xFFE8F7F1)
                    ),
                    StatUiItem(
                        title = "Rezervacijos",
                        value = dashboard.active_reservations_count.toString(),
                        subtitle = "Jūsų eilė",
                        icon = Icons.Filled.BookmarkBorder,
                        tint = Color(0xFF6C4BFF),
                        background = Color(0xFFF1EEFF)
                    ),
                    StatUiItem(
                        title = "Vėluoja",
                        value = dashboard.overdue_loans_count.toString(),
                        subtitle = "Reikia grąžinti",
                        icon = Icons.Filled.ErrorOutline,
                        tint = Color(0xFFE45757),
                        background = Color(0xFFFFECEC)
                    ),
                    StatUiItem(
                        title = "Pranešimai",
                        value = unreadCount.toString(),
                        subtitle = "Neskaityti",
                        icon = Icons.Filled.NotificationsNone,
                        tint = Color(0xFFEF9B0F),
                        background = Color(0xFFFFF5E3)
                    )
                )
            )
        }

        item {
            SectionHeader(title = "Greiti veiksmai")
        }

        item {
            MemberQuickActionsGrid(
                onOpenBooks = onOpenBooks,
                onOpenLoans = onOpenLoans,
                onOpenReservations = onOpenReservations,
                onOpenNotifications = onOpenNotifications
            )
        }

        item {
            SectionHeader(
                title = "Mano išduotos knygos",
                actionText = "Ziureti visas",
                onActionClick = onOpenLoans
            )
        }

        if (dashboard.active_loans.isEmpty()) {
            item {
                EmptyActivityCard("Šiandien neturite aktyvių išduotų knygų.")
            }
        } else {
            items(dashboard.recentLoans(), key = { it.id ?: it.hashCode() }) { loan ->
                MemberLoanPreviewCard(loan = loan, onClick = onOpenLoans)
            }
        }

        item {
            SectionHeader(
                title = "Mano rezervacijos",
                actionText = "Ziureti visas",
                onActionClick = onOpenReservations
            )
        }

        if (dashboard.active_reservations.isEmpty()) {
            item {
                EmptyActivityCard("Aktyvių rezervacijų šiuo metu nėra.")
            }
        } else {
            items(dashboard.recentReservations(), key = { it.id ?: it.hashCode() }) { reservation ->
                MemberReservationPreviewCard(reservation = reservation, onClick = onOpenReservations)
            }
        }
    }
}

@Composable
private fun MemberHeroCard(
    memberName: String
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF17875B)),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .size(180.dp)
                    .offset(x = 88.dp, y = (-24).dp)
                    .background(Color.White.copy(alpha = 0.06f), CircleShape)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.15f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier
                                .padding(12.dp)
                                .size(24.dp)
                        )
                    }

                    Text(
                        text = "Sveiki, $memberName",
                        color = Color.White,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                MemberHeroArtwork()
            }
        }
    }
}

@Composable
private fun MemberHeroArtwork() {
    BoxWithConstraints(
        modifier = Modifier.size(width = 126.dp, height = 118.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(28.dp))
        )

        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .size(width = 76.dp, height = 18.dp),
            shape = RoundedCornerShape(50.dp),
            color = Color.Black.copy(alpha = 0.10f)
        ) {}

        Column(
            modifier = Modifier.align(Alignment.BottomCenter),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                modifier = Modifier.size(width = 72.dp, height = 18.dp),
                shape = RoundedCornerShape(10.dp),
                color = Color.White
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = null,
                        tint = Color(0xFF17875B),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                Surface(
                    modifier = Modifier.size(width = 44.dp, height = 36.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFF7F7F2)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.BookmarkBorder,
                            contentDescription = null,
                            tint = Color(0xFF6C4BFF),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Surface(
                    modifier = Modifier.size(width = 44.dp, height = 44.dp),
                    shape = CircleShape,
                    color = Color(0xFFF4F4EE)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsNone,
                            contentDescription = null,
                            tint = Color(0xFFEF9B0F),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchActionCard(
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Ieškoti knygos, autoriaus ar ISBN",
                modifier = Modifier.weight(1f),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyLarge
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        if (actionText != null && onActionClick != null) {
            Row(
                modifier = Modifier.clickable(onClick = onActionClick),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = actionText,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

private data class StatUiItem(
    val title: String,
    val value: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color,
    val background: Color
)

@Composable
private fun StatsGrid(items: List<StatUiItem>) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard(items[0], Modifier.weight(1f))
            StatCard(items[1], Modifier.weight(1f))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard(items[2], Modifier.weight(1f))
            StatCard(items[3], Modifier.weight(1f))
        }
    }
}

@Composable
private fun StatCard(
    item: StatUiItem,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(shape = CircleShape, color = item.background) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.title,
                    tint = item.tint,
                    modifier = Modifier
                        .padding(10.dp)
                        .size(20.dp)
                )
            }
            Text(
                text = item.value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun MemberQuickActionsGrid(
    onOpenBooks: () -> Unit,
    onOpenLoans: () -> Unit,
    onOpenReservations: () -> Unit,
    onOpenNotifications: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            QuickActionCard(
                modifier = Modifier.weight(1f),
                title = "Katalogas",
                subtitle = "Ziureti knygas",
                icon = Icons.AutoMirrored.Filled.MenuBook,
                background = Color(0xFFEAF7F2),
                tint = Color(0xFF17875B),
                onClick = onOpenBooks
            )
            QuickActionCard(
                modifier = Modifier.weight(1f),
                title = "Mano knygos",
                subtitle = "Aktyvios išduotos",
                icon = Icons.Filled.Person,
                background = Color(0xFFEFF8F4),
                tint = Color(0xFF17875B),
                onClick = onOpenLoans
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            QuickActionCard(
                modifier = Modifier.weight(1f),
                title = "Rezervacijos",
                subtitle = "Mano eile",
                icon = Icons.Filled.BookmarkBorder,
                background = Color(0xFFFFF5E3),
                tint = Color(0xFFEF9B0F),
                onClick = onOpenReservations
            )
            QuickActionCard(
                modifier = Modifier.weight(1f),
                title = "Pranešimai",
                subtitle = "Svarbus priminimai",
                icon = Icons.Filled.NotificationsNone,
                background = Color(0xFFF1EEFF),
                tint = Color(0xFF6C4BFF),
                onClick = onOpenNotifications
            )
        }
    }
}

@Composable
private fun QuickActionCard(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String,
    icon: ImageVector,
    background: Color,
    tint: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.White.copy(alpha = 0.55f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = tint,
                    modifier = Modifier
                        .padding(10.dp)
                        .size(20.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun MemberLoanPreviewCard(
    loan: ActiveLoanListItemDto,
    onClick: () -> Unit
) {
    val statusStyle = loan.displayStatus().uiStyle()
    val overdue = loan.displayStatus() == LoanDisplayStatus.OVERDUE

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                shape = CircleShape,
                color = statusStyle.colorToken.backgroundColor(),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = loan.bookCopy?.book?.title?.take(1)?.uppercase() ?: "?",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = statusStyle.colorToken.foregroundColor()
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = loan.bookCopy?.book?.title ?: "Be pavadinimo",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Kopija: ${loan.bookCopy?.inventory_code ?: "-"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (loan.due_at.isNullOrBlank()) "Grąžinimo terminas neribojamas" else "Grąžinti iki ${formatApiDateTime(loan.due_at)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (overdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun MemberReservationPreviewCard(
    reservation: ReservationDto,
    onClick: () -> Unit
) {
    val statusStyle = reservation.displayStatus().uiStyle()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                shape = CircleShape,
                color = statusStyle.colorToken.backgroundColor(),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.BookmarkBorder,
                        contentDescription = null,
                        tint = statusStyle.colorToken.foregroundColor(),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = reservation.book?.title ?: "Be pavadinimo",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (reservation.is_ready == true) {
                    Text(
                        text = "Būsena: Paruošta atsiimti",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = "Jūsų vieta: ${reservation.queuePosition ?: "-"}${reservation.queueSize?.let { " iš $it" } ?: ""}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                reservation.expires_at?.takeIf { reservation.is_ready == true }?.let {
                    Text(
                        text = "Atsiimti iki ${formatApiDateTime(it)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                reservation.ready_at?.takeIf { reservation.is_ready == true }?.let {
                    Text(
                        text = "Paruošta nuo ${formatApiDateTime(it)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                reservation.pickup_branch?.name?.takeIf { reservation.is_ready == true }?.let {
                    Text(
                        text = "Atsiimti: $it",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF6C4BFF),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun EmptyActivityCard(text: String) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Kol kas nieko naujo",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = text,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MemberLoadingState(padding: PaddingValues) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CircularProgressIndicator()
        Text("Kraunama nario informacija...")
    }
}

@Composable
private fun MemberErrorState(
    padding: PaddingValues,
    message: String,
    onRetry: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(text = message, color = MaterialTheme.colorScheme.error)
        Button(onClick = onRetry) {
            Text("Bandyti dar karta")
        }
    }
}

@Composable
private fun NotificationBell(
    count: Int,
    onClick: () -> Unit
) {
    Box {
        IconButton(onClick = onClick) {
            Icon(imageVector = Icons.Filled.NotificationsNone, contentDescription = "Pranešimai")
        }

        if (count > 0) {
            Badge(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 4.dp, end = 2.dp),
                containerColor = Color(0xFFE45757),
                contentColor = Color.White
            ) {
                Text(text = count.coerceAtMost(9).toString())
            }
        }
    }
}








