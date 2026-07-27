package com.example.libraryapp.ui.member

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.libraryapp.data.pagination.PaginationState
import com.example.libraryapp.data.remote.ApiClient
import com.example.libraryapp.data.remote.dto.ActiveLoanListItemDto
import com.example.libraryapp.data.remote.readApiErrorMessage
import com.example.libraryapp.data.repository.LoanListFilters
import com.example.libraryapp.data.repository.LoansSaugykla
import com.example.libraryapp.ui.common.LibraryAppScaffold
import com.example.libraryapp.ui.common.RefreshableContent
import com.example.libraryapp.ui.common.formatApiDateTime
import com.example.libraryapp.ui.common.paginationBottomItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private enum class LoanFilter {
    ALL,
    ACTIVE,
    OVERDUE,
    DUE_SOON
}

@Composable
fun MemberLoansScreen(
    navController: NavController,
    viewModel: MemberLoansViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()
    var selectedFilter by remember { mutableStateOf(LoanFilter.ALL) }

    val filteredLoans = state.loans.filter { loan ->
        when (selectedFilter) {
            LoanFilter.ALL -> true
            LoanFilter.ACTIVE -> loan.is_overdue != true
            LoanFilter.OVERDUE -> loan.is_overdue == true
            LoanFilter.DUE_SOON -> loan.is_due_soon == true
        }
    }

    LaunchedEffect(selectedFilter) {
        viewModel.updateFilters(viewFilter = selectedFilter.name, status = selectedFilter.toApiStatus())
    }

    LibraryAppScaffold(
        navController = navController,
        selectedRoute = "my_loans",
        title = "Mano knygos",
        subtitle = "Aktyvios išduotos knygos"
    ) { padding ->
        RefreshableContent(
            isRefreshing = state.isRefreshing,
            onRefresh = viewModel::refresh,
            modifier = Modifier.fillMaxSize(),
            indicatorTopPadding = padding.calculateTopPadding()
        ) {
        when {
            state.isLoading -> LoadingState(padding, "Kraunamos jūsų išduotos knygos...")
            state.error != null && state.loans.isEmpty() -> ErrorState(
                padding,
                state.error ?: "Nepavyko gauti išduotų knygų.",
                viewModel::loadLoans
            )

            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    LoansSummaryRow(state.loans)
                }

                item {
                    LoanFilterRow(
                        selectedFilter = selectedFilter,
                        loans = state.loans,
                        onFilterSelected = { selectedFilter = it }
                    )
                }

                if (filteredLoans.isEmpty() && !state.pagination.isRefreshing) {
                    item { LoansEmptyCard("Pagal šį filtrą aktyvių knygų nerasta.") }
                }

                items(filteredLoans, key = { it.id ?: it.hashCode() }) { loan ->
                    MemberLoanListCard(loan = loan)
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

data class MemberLoansState(
    val pagination: PaginationState<ActiveLoanListItemDto, LoanListFilters> = PaginationState(filters = LoanListFilters(), isLoading = true),
    val error: String? = null
) {
    val loans: List<ActiveLoanListItemDto>
        get() = pagination.items

    val isLoading: Boolean
        get() = pagination.isLoading

    val isRefreshing: Boolean
        get() = pagination.isRefreshing
}

class MemberLoansViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = LoansSaugykla(ApiClient.create(application))
    private val _state = MutableStateFlow(MemberLoansState())
    val state: StateFlow<MemberLoansState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repository.pagedLoans.collect { pagination ->
                _state.update { current -> current.copy(pagination = pagination, error = pagination.error) }
            }
        }
        loadLoans()
    }

    fun loadLoans(isRefresh: Boolean = false) {
        viewModelScope.launch {
            try {
                if (isRefresh) repository.refresh() else repository.loadFirstPage()
            } catch (e: Exception) {
                _state.update { it.copy(error = e.readApiErrorMessage("Nepavyko gauti isduotu knygu.")) }
            }
        }
    }

    fun loadMore() {
        viewModelScope.launch {
            repository.loadNextPage()
        }
    }

    fun retry() {
        viewModelScope.launch {
            repository.retry()
        }
    }

    fun updateFilters(
        viewFilter: String = _state.value.pagination.filters.viewFilter,
        status: String? = _state.value.pagination.filters.status
    ) {
        viewModelScope.launch {
            repository.updateFilters(_state.value.pagination.filters.copy(viewFilter = viewFilter, status = status))
        }
    }

    fun refresh() {
        if (_state.value.isRefreshing) return
        loadLoans(isRefresh = true)
    }
}

@Composable
private fun LoansSummaryRow(loans: List<ActiveLoanListItemDto>) {
    val total = loans.size
    val active = loans.count { it.is_overdue != true }
    val overdue = loans.count { it.is_overdue == true }
    val dueSoon = loans.count { it.is_due_soon == true }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LoansSummaryStat(
                    modifier = Modifier.weight(1f),
                    title = "Visos",
                    value = total.toString(),
                    color = Color(0xFF17875B),
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    iconBackground = Color(0xFFE8F7F1)
                )
                LoansSummaryStat(
                    modifier = Modifier.weight(1f),
                    title = "Aktyvios",
                    value = active.toString(),
                    color = Color(0xFF17875B),
                    icon = Icons.Filled.Schedule,
                    iconBackground = Color(0xFFEAF7F2)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LoansSummaryStat(
                    modifier = Modifier.weight(1f),
                    title = "Greitai grąžinti",
                    value = dueSoon.toString(),
                    color = Color(0xFFEF9B0F),
                    icon = Icons.Filled.AccessTime,
                    iconBackground = Color(0xFFFFF5E3)
                )
                LoansSummaryStat(
                    modifier = Modifier.weight(1f),
                    title = "Vėluoja",
                    value = overdue.toString(),
                    color = Color(0xFFE45757),
                    icon = Icons.Filled.ErrorOutline,
                    iconBackground = Color(0xFFFFECEC)
                )
            }
        }
    }
}

@Composable
private fun LoansSummaryStat(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    color: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconBackground: Color
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = iconBackground,
            modifier = Modifier.size(34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2
        )

        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            color = color,
            fontWeight = FontWeight.Bold
        )

        Box(
            modifier = Modifier
                .size(width = 28.dp, height = 1.dp)
                .background(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(999.dp)
                )
        )
    }
}

@Composable
private fun LoanFilterRow(
    selectedFilter: LoanFilter,
    loans: List<ActiveLoanListItemDto>,
    onFilterSelected: (LoanFilter) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LoanFilter.entries.forEach { filter ->
            FilterChip(
                selected = selectedFilter == filter,
                onClick = { onFilterSelected(filter) },
                label = {
                    Text(
                        when (filter) {
                            LoanFilter.ALL -> "Visos"
                            LoanFilter.ACTIVE -> "Aktyvios"
                            LoanFilter.OVERDUE -> "Vėluoja"
                            LoanFilter.DUE_SOON -> "Greitai grąžinti"
                        }
                    )
                },
                leadingIcon = {
                    if (selectedFilter == filter) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(
                                    color = when (filter) {
                                        LoanFilter.ALL -> Color(0xFF17875B)
                                        LoanFilter.ACTIVE -> Color(0xFF17875B)
                                        LoanFilter.OVERDUE -> Color(0xFFE45757)
                                        LoanFilter.DUE_SOON -> Color(0xFFEF9B0F)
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
private fun MemberLoanListCard(loan: ActiveLoanListItemDto) {
    val overdue = loan.is_overdue == true
    val status = when {
        overdue -> Triple(loan.status_label ?: "Vėluoja", Color(0xFFFFECEC), Color(0xFFE45757))
        loan.is_due_soon == true -> Triple(loan.status_label ?: "Greitai grąžinti", Color(0xFFFFF5E3), Color(0xFFEF9B0F))
        else -> Triple(loan.status_label ?: "Aktyvi", Color(0xFFEAF7F2), Color(0xFF17875B))
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            LoanCoverPlaceholder(
                title = loan.bookCopy?.book?.title ?: "Knyga"
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = loan.bookCopy?.book?.title ?: "Be pavadinimo",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = loan.bookCopy?.book?.isbn?.let { "ISBN: $it" } ?: "Bibliotekos knyga",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    LoanStatusPill(
                        label = status.first,
                        background = status.second,
                        foreground = status.third
                    )
                }

                Text(
                    text = "Kopija: ${loan.bookCopy?.inventory_code ?: "-"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = if (loan.due_at.isNullOrBlank()) {
                        "Grąžinimo terminas neribojamas"
                    } else {
                        "Grąžinti iki: ${formatApiDateTime(loan.due_at)}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (overdue) status.third else MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = "Išduota: ${formatApiDateTime(loan.borrowed_at)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun LoanCoverPlaceholder(
    title: String
) {
    val initials = title
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.take(1).uppercase() }
        .ifBlank { "KN" }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF123245),
        modifier = Modifier.size(width = 58.dp, height = 86.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(width = 18.dp, height = 3.dp)
                    .background(Color.White.copy(alpha = 0.55f), RoundedCornerShape(50))
            )
            Text(
                text = initials,
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .background(Color(0xFF1A936F), RoundedCornerShape(50))
            )
        }
    }
}

@Composable
private fun LoanStatusPill(
    label: String,
    background: Color,
    foreground: Color
) {
    Surface(shape = RoundedCornerShape(999.dp), color = background) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = foreground,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun LoadingState(padding: PaddingValues, text: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CircularProgressIndicator()
        Text(text)
    }
}

@Composable
private fun ErrorState(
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
private fun LoansEmptyCard(text: String) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(16.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun LoanFilter.toApiStatus(): String? {
    return when (this) {
        LoanFilter.ALL -> null
        LoanFilter.ACTIVE -> "aktyvi"
        LoanFilter.OVERDUE -> "vėluoja"
        LoanFilter.DUE_SOON -> null
    }
}







