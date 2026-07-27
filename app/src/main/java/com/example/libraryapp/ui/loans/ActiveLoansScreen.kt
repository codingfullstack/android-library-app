package com.example.libraryapp.ui.loans

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.libraryapp.data.remote.dto.ActiveLoanListItemDto
import com.example.libraryapp.ui.common.InfoCard
import com.example.libraryapp.ui.common.LibraryAppScaffold
import com.example.libraryapp.ui.common.RefreshableContent
import com.example.libraryapp.ui.common.formatApiDateTime
import com.example.libraryapp.ui.common.isApiDateTimeOverdue
import com.example.libraryapp.ui.common.normalizeStatus
import com.example.libraryapp.ui.common.paginationBottomItem

private enum class LoanFilter {
    ALL,
    ACTIVE,
    OVERDUE,
    RETURNED
}

private enum class LoanSortOption(val label: String) {
    NEWEST("Išdavimo data (naujausia)"),
    DUE_SOON("Grąžinimo terminas"),
    OVERDUE_FIRST("Pirma vėluojančios")
}

@Composable
fun ActiveLoansScreen(
    navController: NavController,
    viewModel: ActiveLoansViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()
    val unreadCount by viewModel.unreadCount.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedFilter by remember { mutableStateOf(LoanFilter.ALL) }
    var sortOption by remember { mutableStateOf(LoanSortOption.NEWEST) }
    var sortExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(state.actionMessage) {
        state.actionMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    LaunchedEffect(selectedFilter, sortOption) {
        viewModel.updateFilters(
            viewFilter = selectedFilter.name,
            status = selectedFilter.toApiStatus(),
            sort = sortOption.name
        )
    }

    fun isLoanOverdue(loan: ActiveLoanListItemDto): Boolean {
        return isApiDateTimeOverdue(
            dueAt = loan.due_at,
            returnedAt = loan.returned_at,
            status = loan.status
        )
    }

    fun matchesFilter(loan: ActiveLoanListItemDto, filter: LoanFilter): Boolean {
        val overdue = isLoanOverdue(loan)

        return when (filter) {
            LoanFilter.ALL -> true
            LoanFilter.ACTIVE -> loan.returned_at == null && !overdue
            LoanFilter.OVERDUE -> overdue
            LoanFilter.RETURNED -> loan.returned_at != null || normalizeStatus(loan.status) == "grąžinta"
        }
    }

    val filteredLoans = state.loans
        .filter { loan -> matchesFilter(loan, selectedFilter) }
        .sortedWith(
            when (sortOption) {
                LoanSortOption.NEWEST -> compareByDescending<ActiveLoanListItemDto> { it.borrowed_at.orEmpty() }
                LoanSortOption.DUE_SOON -> compareBy<ActiveLoanListItemDto> { it.due_at.orEmpty() }
                LoanSortOption.OVERDUE_FIRST -> compareByDescending<ActiveLoanListItemDto> { isLoanOverdue(it) }
                    .thenBy { it.due_at.orEmpty() }
            }
        )

    LibraryAppScaffold(
        navController = navController,
        selectedRoute = "active_loans",
        title = "Išduotos knygos",
        subtitle = "Išduotų knygų sąrašas ir grąžinimai",
        snackbarHostState = snackbarHostState,
        actions = {
            Box(contentAlignment = Alignment.TopEnd) {
                IconButton(onClick = { navController.navigate("notifications") }) {
                    Icon(
                        imageVector = Icons.Filled.NotificationsNone,
                        contentDescription = "Pranešimai"
                    )
                }
                if (unreadCount > 0) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFFE45757),
                        modifier = Modifier
                            .padding(top = 6.dp, end = 6.dp)
                            .size(18.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = minOf(unreadCount, 9).toString(),
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    ) { padding ->
        RefreshableContent(
            isRefreshing = state.isRefreshing,
            onRefresh = viewModel::refresh,
            modifier = Modifier.fillMaxSize(),
            indicatorTopPadding = padding.calculateTopPadding()
        ) {
        when {
            state.isLoading -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator()
                    Text("Kraunamos išduotos knygos...")
                }
            }

            state.error != null && state.loans.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    InfoCard("Klaida") {
                        Text(
                            text = state.error ?: "Nepavyko gauti išdavimų.",
                            color = MaterialTheme.colorScheme.error
                        )

                        Button(onClick = { viewModel.loadLoans() }) {
                            Text("Bandyti dar kartą")
                        }
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .background(Color(0xFFFAFAFA)),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        LoanFilterRow(
                            selectedFilter = selectedFilter,
                            onFilterSelected = { selectedFilter = it }
                        )
                    }

                    item {
                        SortRow(
                            sortOption = sortOption,
                            expanded = sortExpanded,
                            onExpandedChange = { sortExpanded = it },
                            onSelect = {
                                sortOption = it
                                sortExpanded = false
                            }
                        )
                    }

                    if (filteredLoans.isEmpty() && !state.pagination.isRefreshing) {
                        item {
                            InfoCard("Rezultatų nėra") {
                                Text("Pagal pasirinktą filtrą išduotų knygų nerasta.")
                            }
                        }
                    }

                    items(filteredLoans, key = { it.id ?: it.book_copy_id ?: it.hashCode() }) { loan ->
                        ActiveLoanCard(
                            loan = loan,
                            isOverdue = isLoanOverdue(loan),
                            isActionLoading = state.isActionLoading,
                            onOpenBook = {
                                loan.bookCopy?.book?.id?.let { bookId ->
                                    navController.navigate("book_details/$bookId") {
                                        launchSingleTop = true
                                    }
                                }
                            },
                            onReturn = { loan.book_copy_id?.let(viewModel::returnLoan) }
                        )
                    }

                    paginationBottomItem(
                        pagination = state.pagination,
                        onLoadMore = viewModel::loadMore,
                        onRetry = viewModel::retry
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun LoanFilterRow(
    selectedFilter: LoanFilter,
    onFilterSelected: (LoanFilter) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        LoanFilter.entries.forEach { filter ->
            val selected = selectedFilter == filter
            FilterChip(
                selected = selected,
                onClick = { onFilterSelected(filter) },
                label = {
                    Text(
                        when (filter) {
                            LoanFilter.ALL -> "Visos"
                            LoanFilter.ACTIVE -> "Aktyvios"
                            LoanFilter.OVERDUE -> "Vėluoja"
                            LoanFilter.RETURNED -> "Grąžintos"
                        },
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                    )
                },
                leadingIcon = {
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(
                                    color = when (filter) {
                                        LoanFilter.OVERDUE -> Color(0xFFE45757)
                                        LoanFilter.RETURNED -> Color(0xFF4F7FFF)
                                        else -> Color(0xFF17875B)
                                    },
                                    shape = CircleShape
                                )
                        )
                    }
                }
            )
        }
    }
}

@Composable
private fun SortRow(
    sortOption: LoanSortOption,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSelect: (LoanSortOption) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Rikiuoti pagal:",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.width(10.dp))

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 1.dp,
            modifier = Modifier.clickable { onExpandedChange(true) }
        ) {
            Box {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(sortOption.label, style = MaterialTheme.typography.bodyMedium)
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }

                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { onExpandedChange(false) }
                ) {
                    LoanSortOption.entries.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option.label) },
                            onClick = { onSelect(option) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveLoanCard(
    loan: ActiveLoanListItemDto,
    isOverdue: Boolean,
    isActionLoading: Boolean,
    onOpenBook: () -> Unit,
    onReturn: () -> Unit
) {
    val bookTitle = loan.bookCopy?.book?.title ?: "Be pavadinimo"
    val readerName = loan.user?.name ?: "-"
    val dueText = if (loan.due_at.isNullOrBlank()) "Be termino" else formatApiDateTime(loan.due_at)
    val returned = loan.returned_at != null || normalizeStatus(loan.status) == "grąžinta"
    val status = when {
        returned -> StatusTone("Grąžinta", Color(0xFFEAF2FF), Color(0xFF4F7FFF))
        isOverdue -> StatusTone("Vėluoja", Color(0xFFFFECEC), Color(0xFFE45757))
        else -> StatusTone("Aktyvi", Color(0xFFEAF7F2), Color(0xFF17875B))
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenBook),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                LoanCoverPlaceholder(title = bookTitle)

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = bookTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = readerName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Kopija: ${loan.bookCopy?.inventory_code ?: "-"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LoanStatusBadge(
                            text = status.label,
                            background = status.background,
                            foreground = status.foreground
                        )
                        IconButton(
                            onClick = onOpenBook,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = "Atidaryti",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LoanInfoBlock(
                    icon = Icons.Filled.CalendarMonth,
                    label = "Grąžinti iki",
                    value = dueText,
                    valueColor = if (isOverdue) Color(0xFFE45757) else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )

                Box(
                    modifier = Modifier
                        .height(44.dp)
                        .width(1.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                )

                Button(
                    onClick = onReturn,
                    enabled = !isActionLoading && !returned,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF008765),
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    Text("Grąžinti", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun LoanInfoBlock(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall,
                color = valueColor,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LoanCoverPlaceholder(title: String) {
    val initials = title
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.take(1).uppercase() }
        .ifBlank { "IK" }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color.Transparent,
        modifier = Modifier.size(width = 56.dp, height = 84.dp)
    ) {
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF00A36D), Color(0xFF00735F))
                    )
                )
                .padding(8.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .background(Color.White.copy(alpha = 0.7f), CircleShape)
            )
            Text(
                text = initials,
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Box(
                modifier = Modifier
                    .width(30.dp)
                    .height(3.dp)
                    .background(Color.White.copy(alpha = 0.22f), RoundedCornerShape(50))
            )
        }
    }
}

@Composable
private fun LoanStatusBadge(
    text: String,
    background: Color,
    foreground: Color
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = background
    ) {
        Text(
            text = text,
            color = foreground,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

private data class StatusTone(
    val label: String,
    val background: Color,
    val foreground: Color
)

private fun LoanFilter.toApiStatus(): String? {
    return when (this) {
        LoanFilter.ALL -> null
        LoanFilter.ACTIVE -> "aktyvi"
        LoanFilter.OVERDUE -> "vėluoja"
        LoanFilter.RETURNED -> "grąžinta"
    }
}
