package com.example.libraryapp.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.libraryapp.MainActivity
import com.example.libraryapp.data.remote.dto.ActiveLoanListItemDto
import com.example.libraryapp.data.remote.dto.UserDto
import com.example.libraryapp.ui.common.LibraryAppScaffold
import com.example.libraryapp.ui.common.RefreshableContent
import com.example.libraryapp.ui.common.backgroundColor
import com.example.libraryapp.ui.common.displayStatus
import com.example.libraryapp.ui.common.SessionViewModel
import com.example.libraryapp.ui.common.formatApiDateTime
import com.example.libraryapp.ui.common.foregroundColor
import com.example.libraryapp.ui.common.uiStyle

@Composable
fun HomeScreen(
    navController: NavController,
    viewModel: HomeViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()
    val unreadCount by viewModel.unreadCount.collectAsStateWithLifecycle()
    val activity = LocalContext.current as MainActivity
    val sessionViewModel: SessionViewModel = viewModel(viewModelStoreOwner = activity)
    val sessionState by sessionViewModel.state.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.loadDashboard()
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val user = sessionState.user
    val greetingRole = user?.staffGreetingRole()

    val summary = state.dashboardSummary
    val bookCopiesCount = summary?.book_copies_count ?: 0
    val activeLoans = summary?.active_loans_count ?: 0
    val activeReservations = summary?.active_reservations_count ?: 0
    val overdueLoans = summary?.overdue_loans_count ?: 0
    val notificationsCount = unreadCount
    val recentLoans = state.loans
        .sortedByDescending { it.borrowed_at.orEmpty() }
        .take(4)

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            launchSingleTop = true
            restoreState = true
        }
    }

    LibraryAppScaffold(
        navController = navController,
        selectedRoute = "home",
        title = "LibraryApp",
        subtitle = user?.let { "Sveiki, ${it.name}!" } ?: "Kraunama paskyra...",
        actions = {
            NotificationAction(
                count = notificationsCount,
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
            item {
                HeroCard(
                    libraryName = user?.library_name ?: "Jūsų biblioteka",
                    greetingRole = greetingRole
                )
            }

            item {
                SearchActionCard(
                    onClick = { navigateTopLevel("books") }
                )
            }

            item {
                SectionHeader(
                    title = "Apžvalga",
                    actionText = "Ziureti daugiau",
                    onActionClick = { navigateTopLevel("active_loans") }
                )
            }

            item {
                StatsGrid(
                    items = listOf(
                        StatUiItem(
                            title = "Egzemplioriai",
                            value = bookCopiesCount.toString(),
                            subtitle = "Iš viso",
                            icon = Icons.AutoMirrored.Filled.MenuBook,
                            tint = Color(0xFF1A936F),
                            background = Color(0xFFE8F7F1)
                        ),
                        StatUiItem(
                            title = "Aktyvu",
                            value = activeLoans.toString(),
                            subtitle = "Išduotos knygos",
                            icon = Icons.Filled.BookmarkBorder,
                            tint = Color(0xFF5568FE),
                            background = Color(0xFFEEF1FF)
                        ),
                        StatUiItem(
                            title = "Rezervacijos",
                            value = activeReservations.toString(),
                            subtitle = "Aktyvios",
                            icon = Icons.Filled.AccessTime,
                            tint = Color(0xFFEF9B0F),
                            background = Color(0xFFFFF5E3)
                        ),
                        StatUiItem(
                            title = "Vėluoja",
                            value = overdueLoans.toString(),
                            subtitle = "Reikia demesio",
                            icon = Icons.Filled.ErrorOutline,
                            tint = Color(0xFFE45757),
                            background = Color(0xFFFFECEC)
                        )
                    )
                )
            }

            item {
                SectionHeader(title = "Greiti veiksmai")
            }

            item {
                QuickActionsGrid(
                    onScan = { navigateTopLevel("qr_scanner") },
                    onBorrow = { navigateTopLevel("qr_scanner") },
                    onReserve = { navigateTopLevel("books") },
                    onReturn = { navigateTopLevel("active_loans") }
                )
            }

            item {
                SectionHeader(
                    title = "Naujausia veikla",
                    actionText = "Ziureti viska",
                    onActionClick = { navigateTopLevel("active_loans") }
                )
            }

            if (state.isLoading) {
                item {
                    LoadingCard()
                }
            } else if (state.error != null) {
                item {
                    ErrorCard(
                        message = state.error ?: "Nepavyko gauti duomenu.",
                        onRetry = { viewModel.loadDashboard() }
                    )
                }
            } else if (recentLoans.isEmpty()) {
                item {
                    EmptyActivityCard()
                }
            } else {
                items(recentLoans) { loan ->
                    RecentLoanCard(
                        loan = loan,
                        onClick = { navigateTopLevel("active_loans") }
                    )
                }
            }

            item {
                BottomPromptCard(
                    user = user,
                    onPrimaryClick = { navigateTopLevel("qr_scanner") }
                )
            }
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

internal fun UserDto.staffGreetingRole(): String? {
    return when (role) {
        "superadministratorius" -> "Superadministratorius"
        "administratorius" -> "Admin"
        "darbuotojas" -> "Darbuotojas"
        else -> null
    }
}

@Composable
private fun HeroCard(
    libraryName: String,
    greetingRole: String?
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF17875B)),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .size(180.dp)
                    .offset(x = 90.dp, y = (-26).dp)
                    .background(
                        color = Color.White.copy(alpha = 0.06f),
                        shape = CircleShape
                    ),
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
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier
                                .padding(12.dp)
                                .size(24.dp)
                        )
                    }

                    Text(
                        text = greetingRole?.let { "Sveiki sugrize, $it" } ?: "Kraunama paskyra...",
                        color = Color.White,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$libraryName valdymas vienoje vietoje: skenavimas, išdavimas, grąžinimas ir rezervacijos.",
                        color = Color.White.copy(alpha = 0.88f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                HeroArtwork()
            }
        }
    }
}

@Composable
private fun HeroArtwork() {
    BoxWithConstraints(
        modifier = Modifier.size(width = 126.dp, height = 118.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    color = Color.White.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(28.dp)
                )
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
            Box {
                Surface(
                    modifier = Modifier
                        .offset(x = 8.dp, y = 10.dp)
                        .size(width = 64.dp, height = 16.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF355B4A)
                ) {}

                Surface(
                    modifier = Modifier
                        .size(width = 68.dp, height = 18.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            modifier = Modifier.size(width = 10.dp, height = 10.dp),
                            shape = RoundedCornerShape(3.dp),
                            color = Color(0xFFD5EEDB)
                        ) {}
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                Surface(
                    modifier = Modifier.size(width = 48.dp, height = 38.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFF7F7F2)
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.BookmarkBorder,
                            contentDescription = null,
                            tint = Color(0xFF17875B),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        modifier = Modifier.size(width = 36.dp, height = 50.dp),
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFFF4F4EE)
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Surface(
                                modifier = Modifier
                                    .padding(top = 4.dp)
                                    .size(width = 18.dp, height = 14.dp),
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFFD7D7CD)
                            ) {}
                        }
                    }
                    Box(
                        modifier = Modifier.size(width = 44.dp, height = 40.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .size(36.dp),
                            shape = CircleShape,
                            color = Color(0xFF2D6C4E)
                        ) {}
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .size(width = 18.dp, height = 28.dp),
                            shape = RoundedCornerShape(
                                topStart = 12.dp,
                                topEnd = 12.dp,
                                bottomStart = 12.dp,
                                bottomEnd = 2.dp
                            ),
                            color = Color(0xFF88C26F)
                        ) {}
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(width = 18.dp, height = 28.dp),
                            shape = RoundedCornerShape(
                                topStart = 12.dp,
                                topEnd = 12.dp,
                                bottomStart = 2.dp,
                                bottomEnd = 12.dp
                            ),
                            color = Color(0xFF65A953)
                        ) {}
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
            Surface(
                shape = CircleShape,
                color = item.background
            ) {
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
private fun QuickActionsGrid(
    onScan: () -> Unit,
    onBorrow: () -> Unit,
    onReserve: () -> Unit,
    onReturn: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            QuickActionCard(
                modifier = Modifier.weight(1f),
                title = "Skenuoti QR",
                subtitle = "Greitas skenavimas",
                icon = Icons.Filled.QrCodeScanner,
                background = Color(0xFFEAF7F2),
                tint = Color(0xFF17875B),
                onClick = onScan
            )
            QuickActionCard(
                modifier = Modifier.weight(1f),
                title = "Naujas išdavimas",
                subtitle = "Išduoti knygą",
                icon = Icons.Filled.AddCircleOutline,
                background = Color(0xFFEFF8F4),
                tint = Color(0xFF17875B),
                onClick = onBorrow
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            QuickActionCard(
                modifier = Modifier.weight(1f),
                title = "Rezervacija",
                subtitle = "Kurti rezervaciją",
                icon = Icons.Filled.BookmarkBorder,
                background = Color(0xFFFFF6E6),
                tint = Color(0xFFEF9B0F),
                onClick = onReserve
            )
            QuickActionCard(
                modifier = Modifier.weight(1f),
                title = "Grąžinimas",
                subtitle = "Grąžinti knygą",
                icon = Icons.Filled.SwapHoriz,
                background = Color(0xFFF1EEFF),
                tint = Color(0xFF6C4BFF),
                onClick = onReturn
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
private fun RecentLoanCard(
    loan: ActiveLoanListItemDto,
    onClick: () -> Unit
) {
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
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(
                        color = statusDotAtgalground(loan),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = loan.user?.name?.take(1)?.uppercase() ?: "?",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = statusDotColor(loan)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = loan.user?.name ?: "Nežinomas skaitytojas",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = loan.bookCopy?.book?.title ?: "Be pavadinimo",
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Kopija: ${loan.bookCopy?.inventory_code ?: "-"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = formatApiDateTime(loan.borrowed_at),
                style = MaterialTheme.typography.bodySmall,
                color = if (loan.is_overdue == true) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}

@Composable
private fun NotificationAction(
    count: Int,
    onClick: () -> Unit
) {
    Box {
        IconButton(onClick = onClick) {
            Icon(
                imageVector = Icons.Filled.NotificationsNone,
                contentDescription = "Pranešimai"
            )
        }

        if (count > 0) {
            Badge(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-4).dp, y = 4.dp),
                containerColor = Color(0xFFE45757),
                contentColor = Color.White
            ) {
                Text(
                    text = count.coerceAtMost(9).toString(),
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

@Composable
private fun LoadingCard() {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
            Text("Krauname bibliotekos suvestine...")
        }
    }
}

@Composable
private fun ErrorCard(
    message: String,
    onRetry: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = message,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            Button(onClick = onRetry) {
                Text("Bandyti dar karta")
            }
        }
    }
}

@Composable
private fun EmptyActivityCard() {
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
                text = "Kol kas aktyvios veiklos nėra",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Kai bus išduotų knygų, čia matysite naujausius įrašus.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun BottomPromptCard(
    user: UserDto?,
    onPrimaryClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF1FAF6))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Naudokite QR kodą",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${user?.library_name ?: "Bibliotekoje"} greičiausias kelias išduoti, grąžinti arba patikrinti kopiją yra skenavimas.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(onClick = onPrimaryClick) {
                    Text("Skenuoti dabar")
                }
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.White
            ) {
                Icon(
                    imageVector = Icons.Filled.QrCodeScanner,
                    contentDescription = null,
                    tint = Color(0xFF17875B),
                    modifier = Modifier
                        .padding(18.dp)
                        .size(54.dp)
                )
            }
        }
    }
}

@Composable
private fun statusDotAtgalground(loan: ActiveLoanListItemDto): Color {
    return loan.displayStatus().uiStyle().colorToken.backgroundColor()
}

@Composable
private fun statusDotColor(loan: ActiveLoanListItemDto): Color {
    return loan.displayStatus().uiStyle().colorToken.foregroundColor()
}









