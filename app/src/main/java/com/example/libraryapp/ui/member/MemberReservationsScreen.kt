package com.example.libraryapp.ui.member

import android.app.Application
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
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.libraryapp.data.remote.dto.ReservationDto
import com.example.libraryapp.data.remote.dto.ReservationSummaryDto
import com.example.libraryapp.data.remote.readApiErrorMessage
import com.example.libraryapp.data.repository.ReservationCancellationException
import com.example.libraryapp.data.repository.ReservationListFilters
import com.example.libraryapp.data.repository.ReservationsRepository
import com.example.libraryapp.data.repository.ReservationsSaugykla
import com.example.libraryapp.ui.common.LibraryAppScaffold
import com.example.libraryapp.ui.common.RefreshableContent
import com.example.libraryapp.ui.common.formatApiDateTime
import com.example.libraryapp.ui.common.paginationBottomItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private enum class ReservationFilter {
    ALL,
    ACTIVE,
    FULFILLED,
    CANCELLED,
    EXPIRED
}

private val ReservationFilter.apiStatus: String?
    get() = when (this) {
        ReservationFilter.ALL -> null
        ReservationFilter.ACTIVE -> "active"
        ReservationFilter.FULFILLED -> "įvykdyta"
        ReservationFilter.CANCELLED -> "atšaukta"
        ReservationFilter.EXPIRED -> "pasibaigusi"
    }

@Composable
fun MemberReservationsScreen(
    navController: NavController,
    viewModel: MemberReservationsViewModel = viewModel(),
    selectedRoute: String = "my_reservations",
    title: String = "Mano rezervacijos",
    subtitle: String = "Jūsų aktyvios ir ankstesnės rezervacijos",
    loadingMessage: String = "Kraunamos jūsų rezervacijos..."
) {
    val state by viewModel.state.collectAsState()
    var search by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(ReservationFilter.ALL) }
    var reservationToCancel by remember { mutableStateOf<ReservationDto?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(search, selectedFilter) {
        viewModel.loadReservations(
            search = search,
            status = selectedFilter.apiStatus
        )
    }

    LaunchedEffect(state.actionMessage) {
        state.actionMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearActionMessage()
        }
    }

    CancelReservationDialog(
        reservation = reservationToCancel,
        isLoading = state.cancelMutation.pendingReservationId == reservationToCancel?.id,
        onConfirm = {
            val reservationId = reservationToCancel?.id ?: return@CancelReservationDialog
            viewModel.cancelReservation(reservationId)
            reservationToCancel = null
        },
        onDismiss = {
            if (state.cancelMutation.pendingReservationId == null) {
                reservationToCancel = null
            }
        }
    )

    LibraryAppScaffold(
        navController = navController,
        selectedRoute = selectedRoute,
        title = title,
        subtitle = subtitle,
        snackbarHostState = snackbarHostState
    ) { padding ->
        RefreshableContent(
            isRefreshing = state.isRefreshing,
            onRefresh = viewModel::refresh,
            modifier = Modifier.fillMaxSize(),
            indicatorTopPadding = padding.calculateTopPadding()
        ) {
        when {
            state.isLoading -> LoadingState(padding, loadingMessage)
            state.error != null && state.reservations.isEmpty() -> ErrorState(
                padding,
                state.error ?: "Nepavyko gauti rezervacijų.",
                onRetry = { viewModel.loadReservations() }
            )

            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    ReservationSummaryRow(state.summary)
                }

                item {
                    ReservationSearchCard(
                        value = search,
                        onValueChange = { search = it }
                    )
                }

                item {
                    ReservationFilterRow(
                        selectedFilter = selectedFilter,
                        onFilterSelected = { selectedFilter = it }
                    )
                }

                if (state.reservations.isEmpty() && !state.pagination.isRefreshing) {
                    item { ReservationsEmptyCard("Pagal šią paiešką arba filtrą rezervacijų nerasta.") }
                }

                items(state.reservations, key = { it.id ?: it.hashCode() }) { reservation ->
                    MemberReservationListCard(
                        reservation = reservation,
                        isCancelLoading = state.cancelMutation.pendingReservationId == reservation.id,
                        onCancelClick = { reservationToCancel = reservation },
                        onOpenBook = {
                            val bookId = reservation.book?.id ?: reservation.book_id

                            if (bookId != null) {
                                navController.navigate("book_details/$bookId") {
                                    launchSingleTop = true
                                }
                            }
                        }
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

data class MemberReservationsState(
    val pagination: PaginationState<ReservationDto, ReservationListFilters> = PaginationState(filters = ReservationListFilters(), isLoading = true),
    val summary: ReservationSummaryDto? = null,
    val cancelMutation: ReservationCancelMutationState = ReservationCancelMutationState(),
    val error: String? = null,
    val actionMessage: String? = null
) {
    val reservations: List<ReservationDto>
        get() = pagination.items

    val isLoading: Boolean
        get() = pagination.isLoading

    val isRefreshing: Boolean
        get() = pagination.isRefreshing
}

data class ReservationCancelMutationState(
    val pendingReservationId: Int? = null
) {
    fun isLoading(reservationId: Int?): Boolean {
        return reservationId != null && reservationId == pendingReservationId
    }
}

class MemberReservationsViewModel internal constructor(
    application: Application,
    private val repository: ReservationsRepository
) : AndroidViewModel(application) {
    constructor(application: Application) : this(
        application,
        ReservationsSaugykla(ApiClient.create(application))
    )

    private val _state = MutableStateFlow(MemberReservationsState())
    val state: StateFlow<MemberReservationsState> = _state.asStateFlow()
    private var currentSearch: String = ""
    private var currentStatus: String? = null

    init {
        viewModelScope.launch {
            repository.pagedReservations.collect { pagination ->
                _state.update { current -> current.copy(pagination = pagination, error = pagination.error) }
            }
        }
        viewModelScope.launch {
            repository.summary.collect { summary ->
                _state.update { current -> current.copy(summary = summary) }
            }
        }
        loadReservations()
    }

    fun loadReservations(
        search: String = currentSearch,
        status: String? = currentStatus,
        isRefresh: Boolean = false
    ) {
        currentSearch = search
        currentStatus = status

        viewModelScope.launch {
            try {
                val filters = _state.value.pagination.filters.copy(search = search, status = status)
                if (isRefresh) repository.refresh() else repository.updateFilters(filters)
            } catch (e: Exception) {
                _state.update { it.copy(error = e.readApiErrorMessage("Nepavyko gauti rezervaciju.")) }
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

    fun refresh() {
        if (_state.value.isRefreshing) return
        loadReservations(isRefresh = true)
    }

    fun cancelReservation(reservationId: Int) {
        if (_state.value.cancelMutation.pendingReservationId != null) return

        viewModelScope.launch {
            _state.update {
                it.copy(
                    cancelMutation = ReservationCancelMutationState(pendingReservationId = reservationId),
                    error = null,
                    actionMessage = null
                )
            }

            try {
                val result = repository.cancelReservation(reservationId)
                _state.update { current ->
                    current.copy(
                        pagination = current.pagination.copy(
                            items = current.reservations.map { reservation ->
                                if (reservation.id == result.reservation.id) result.reservation else reservation
                            }
                        ),
                        cancelMutation = ReservationCancelMutationState(),
                        actionMessage = result.message
                    )
                }
                runCatching { repository.refresh() }
            } catch (e: ReservationCancellationException) {
                _state.update {
                    it.copy(
                        cancelMutation = ReservationCancelMutationState(),
                        error = e.message
                    )
                }
                runCatching { repository.refresh() }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        cancelMutation = ReservationCancelMutationState(),
                        error = e.readApiErrorMessage("Nepavyko atsaukti rezervacijos.")
                    )
                }
            }
        }
    }

    fun clearActionMessage() {
        _state.update { it.copy(actionMessage = null) }
    }
}

@Composable
private fun ReservationSummaryRow(summary: ReservationSummaryDto?) {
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
                ReservationSummaryStat(
                    modifier = Modifier.weight(1f),
                    title = "Aktyvios",
                    value = (summary?.active_count ?: 0).toString(),
                    color = Color(0xFF6C4BFF),
                    icon = Icons.Filled.BookmarkBorder,
                    iconBackground = Color(0xFFF1EEFF)
                )
                ReservationSummaryStat(
                    modifier = Modifier.weight(1f),
                    title = "Pasibaigusios",
                    value = (summary?.expired_count ?: 0).toString(),
                    color = Color(0xFF17875B),
                    icon = Icons.Filled.AccessTime,
                    iconBackground = Color(0xFFEAF7F2)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ReservationSummaryStat(
                    modifier = Modifier.weight(1f),
                    title = "Įvykdytos",
                    value = (summary?.fulfilled_count ?: 0).toString(),
                    color = Color(0xFF1A936F),
                    icon = Icons.Filled.CheckCircleOutline,
                    iconBackground = Color(0xFFE8F7F1)
                )
                ReservationSummaryStat(
                    modifier = Modifier.weight(1f),
                    title = "Atšauktos",
                    value = (summary?.cancelled_count ?: 0).toString(),
                    color = Color(0xFFE45757),
                    icon = Icons.Filled.Search,
                    iconBackground = Color(0xFFFFECEC)
                )
            }
        }
    }
}

@Composable
private fun ReservationSummaryStat(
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
private fun ReservationSearchCard(
    value: String,
    onValueChange: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shadowElevation = 1.dp
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text("Ieškoti pagal knygą, ISBN, narį ar nario nr.")
            },
            singleLine = true,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null
                )
            },
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = Color.Transparent,
                focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedContainerColor = MaterialTheme.colorScheme.surface
            )
        )
    }
}

@Composable
private fun ReservationFilterRow(
    selectedFilter: ReservationFilter,
    onFilterSelected: (ReservationFilter) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ReservationFilter.entries.forEach { filter ->
            FilterChip(
                selected = selectedFilter == filter,
                onClick = { onFilterSelected(filter) },
                label = {
                    Text(
                        when (filter) {
                            ReservationFilter.ALL -> "Visos"
                            ReservationFilter.ACTIVE -> "Aktyvios"
                            ReservationFilter.FULFILLED -> "Įvykdytos"
                            ReservationFilter.CANCELLED -> "Atšauktos"
                            ReservationFilter.EXPIRED -> "Pasibaigusios"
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
                                        ReservationFilter.ALL -> Color(0xFF17875B)
                                        ReservationFilter.ACTIVE -> Color(0xFF6C4BFF)
                                        ReservationFilter.FULFILLED -> Color(0xFF1A936F)
                                        ReservationFilter.CANCELLED -> Color(0xFFE45757)
                                        ReservationFilter.EXPIRED -> Color(0xFF6B7280)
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
fun MemberReservationListCard(
    reservation: ReservationDto,
    isCancelLoading: Boolean = false,
    onCancelClick: () -> Unit = {},
    onOpenBook: () -> Unit
) {
    val tone = reservationTone(reservation)

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenBook)
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            ReservationCoverPlaceholder(
                title = reservation.book?.title ?: "Rezervacija"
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
                            text = reservation.book?.title ?: "Be pavadinimo",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = reservation.book?.isbn?.let { "ISBN: $it" } ?: "Bibliotekos rezervacija",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    ReservationStatusPill(
                        label = tone.first,
                        background = tone.second,
                        foreground = tone.third
                    )
                }

                if (reservation.is_ready == true) {
                    Text(
                        text = "Būsena: Paruošta atsiimti",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = "Vieta eilėje: ${reservation.queuePosition ?: "-"}${reservation.queueSize?.let { " iš $it" } ?: ""}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Text(
                    text = "Rezervuota: ${formatApiDateTime(reservation.reserved_at)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                reservation.expires_at?.takeIf { reservation.is_ready == true }?.let {
                    Text(
                        text = "Atsiimti iki: ${formatApiDateTime(it)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (reservation.is_current == true) tone.third else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                reservation.ready_at?.takeIf { reservation.is_ready == true }?.let {
                    Text(
                        text = "Paruošta nuo: ${formatApiDateTime(it)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                reservation.pickup_branch?.name?.takeIf { reservation.is_ready == true }?.let {
                    Text(
                        text = "Atsiimti: $it",
                        style = MaterialTheme.typography.bodySmall,
                        color = tone.third,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (reservation.can_cancel == true) {
                    OutlinedButton(
                        onClick = onCancelClick,
                        enabled = !isCancelLoading,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isCancelLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = if (isCancelLoading) "Atsaukiama..." else "Atsaukti rezervacija",
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CancelReservationDialog(
    reservation: ReservationDto?,
    isLoading: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    if (reservation == null) return

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Atsaukti rezervacija?") },
        text = {
            Text(
                text = "Rezervacija bus atsaukta tik jei serveris vis dar leidzia si veiksma."
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !isLoading
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                }
                Text(
                    text = if (isLoading) "Atsaukiama..." else "Atsaukti",
                    modifier = Modifier.padding(start = if (isLoading) 8.dp else 0.dp)
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isLoading
            ) {
                Text("Grizti")
            }
        }
    )
}

@Composable
private fun ReservationCoverPlaceholder(
    title: String
) {
    val initials = title
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.take(1).uppercase() }
        .ifBlank { "RZ" }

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
                    .background(Color(0xFF6C4BFF), RoundedCornerShape(50))
            )
        }
    }
}

@Composable
private fun ReservationStatusPill(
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

private fun reservationTone(reservation: ReservationDto): Triple<String, Color, Color> {
    val label = reservation.status_label ?: reservation.status ?: "-"

    return when (reservation.status_label) {
        "Aktyvi" -> Triple(label, Color(0xFFF1EEFF), Color(0xFF6C4BFF))
        "Paruošta atsiimti" -> Triple(label, Color(0xFFEFF6FF), Color(0xFF2563EB))
        "Įvykdyta" -> Triple(label, Color(0xFFE8F7F1), Color(0xFF1A936F))
        "Atšaukta" -> Triple(label, Color(0xFFFFECEC), Color(0xFFE45757))
        "Pasibaigusi" -> Triple(label, Color(0xFFF3F4F6), Color(0xFF6B7280))
        else -> Triple(label, Color(0xFFF3F4F6), Color(0xFF6B7280))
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
            Text("Bandyti dar kartą")
        }
    }
}

@Composable
private fun ReservationsEmptyCard(text: String) {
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







