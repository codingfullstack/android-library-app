package com.example.libraryapp.ui.books

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Numbers
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.libraryapp.data.remote.dto.BookCopyDto
import com.example.libraryapp.data.remote.dto.BookDetailsDto
import com.example.libraryapp.data.remote.dto.BranchDto
import com.example.libraryapp.data.remote.dto.MemberDto
import com.example.libraryapp.data.remote.dto.ReservationDto
import com.example.libraryapp.ui.books.components.BorrowCopyDialog
import com.example.libraryapp.ui.books.components.ReserveBookDialog
import com.example.libraryapp.ui.common.LibraryAppScaffold
import com.example.libraryapp.ui.common.RefreshableContent
import com.example.libraryapp.ui.common.conditionLabel
import com.example.libraryapp.ui.common.formatApiDateTime
import com.example.libraryapp.ui.common.isApiDateTimeOverdue
import com.example.libraryapp.ui.common.normalizeStatus
import com.example.libraryapp.ui.common.statusLabel
import com.example.libraryapp.ui.member.CancelReservationDialog
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookDetailsScreen(
    navController: NavController,
    bookId: Int,
    viewModel: BookDetailsViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()
    val book = state.book
    val snackbarHostState = remember { SnackbarHostState() }

    val currentUser = state.currentUser
    val canManageLoans = currentUser?.role in listOf("administratorius", "darbuotojas", "superadministratorius", "superadministratorius")
    val isStaff = currentUser?.role == "darbuotojas"
    val isMember = currentUser?.role == "narys"

    var showBorrowDialog by remember { mutableStateOf(false) }
    var selectedCopyId by remember { mutableStateOf<Int?>(null) }
    var memberQuery by remember { mutableStateOf("") }
    var selectedMember by remember { mutableStateOf<MemberDto?>(null) }
    var dueDateInput by remember { mutableStateOf("") }
    var noDueDate by remember { mutableStateOf(false) }
    var showReserveDialog by remember { mutableStateOf(false) }
    var reservationScope by remember { mutableStateOf("library") }
    var reservationBranchId by remember { mutableStateOf<Int?>(null) }
    var reservationNotes by remember { mutableStateOf("") }
    var reservationToCancel by remember { mutableStateOf<ReservationDto?>(null) }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("yyyy-MM-dd") }
    val selectedCopy = book?.bookCopies.orEmpty().firstOrNull { it.id == selectedCopyId }

    LaunchedEffect(bookId) {
        viewModel.loadBook(bookId)
    }

    LaunchedEffect(state.actionMessage) {
        state.actionMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    BorrowCopyDialog(
        visible = showBorrowDialog && selectedCopyId != null,
        memberQuery = memberQuery,
        onMemberQueryChange = {
            memberQuery = it
            viewModel.searchMembers(it)
        },
        selectedMember = selectedMember,
        onSelectMember = {
            selectedMember = it
        },
        onClearSelectedMember = {
            selectedMember = null
        },
        dueDateInput = dueDateInput,
        onDueDateInputChange = { dueDateInput = it },
        noDueDate = noDueDate,
        onNoDueDateChange = { noDueDate = it },
        preferredReservation = selectedCopy?.currentReservation,
        isSearchingMembers = state.isSearchingMembers,
        members = state.members,
        onPatvirtinti = {
            val member = selectedMember ?: return@BorrowCopyDialog
            viewModel.borrowCopy(
                bookId = bookId,
                copyId = selectedCopyId!!,
                readerUserId = member.id,
                dueAt = if (noDueDate || dueDateInput.isBlank()) null else dueDateInput,
                noDueDate = noDueDate,
            )

            showBorrowDialog = false
            selectedCopyId = null
            memberQuery = ""
            selectedMember = null
            dueDateInput = ""
            noDueDate = false
        },
        onDismiss = {
            showBorrowDialog = false
            selectedCopyId = null
            memberQuery = ""
            selectedMember = null
            dueDateInput = ""
            noDueDate = false
            viewModel.clearMembers()
        }
    )

    ReserveBookDialog(
        visible = showReserveDialog,
        memberQuery = memberQuery,
        onMemberQueryChange = {
            memberQuery = it
            viewModel.searchMembers(it)
        },
        notes = reservationNotes,
        onNotesChange = { reservationNotes = it },
        scope = reservationScope,
        onScopeChange = { reservationScope = it },
        selectedBranchId = reservationBranchId,
        onBranchSelected = { reservationBranchId = it },
        branchOptions = book?.reservationBranchOptions().orEmpty(),
        isStaff = isStaff,
        staffBranchName = currentUser?.branch_name,
        isSearchingMembers = state.isSearchingMembers,
        members = state.members,
        selectedMember = selectedMember,
        onMemberSelected = { member ->
            selectedMember = member
        },
        onClearSelectedMember = {
            selectedMember = null
        },
        onConfirm = {
            val member = selectedMember ?: return@ReserveBookDialog
            viewModel.reserveBook(
                bookId = bookId,
                memberId = member.id,
                scope = reservationScope,
                branchId = if (reservationScope == "branch" && !isStaff) reservationBranchId else null,
                notes = reservationNotes.ifBlank { null }
            )
            showReserveDialog = false
            memberQuery = ""
            selectedMember = null
            reservationScope = if (isStaff) "branch" else "library"
            reservationBranchId = null
            reservationNotes = ""
        },
        onDismiss = {
            showReserveDialog = false
            memberQuery = ""
            selectedMember = null
            reservationScope = if (isStaff) "branch" else "library"
            reservationBranchId = null
            reservationNotes = ""
            viewModel.clearMembers()
        }
    )

    CancelReservationDialog(
        reservation = reservationToCancel,
        isLoading = state.cancelReservationId == reservationToCancel?.id,
        onConfirm = {
            val reservationId = reservationToCancel?.id ?: return@CancelReservationDialog
            viewModel.cancelReservation(bookId, reservationId)
            reservationToCancel = null
        },
        onDismiss = {
            if (state.cancelReservationId == null) {
                reservationToCancel = null
            }
        }
    )

    LibraryAppScaffold(
        navController = navController,
        selectedRoute = "books",
        title = "Knygos informacija",
        subtitle = book?.title,
        showAtgal = true,
        snackbarHostState = snackbarHostState
    ) { padding ->
        RefreshableContent(
            isRefreshing = state.isRefreshing,
            onRefresh = viewModel::refresh,
            modifier = Modifier.fillMaxSize(),
            indicatorTopPadding = padding.calculateTopPadding()
        ) {
        when {
            state.isLoading -> {
                LoadingState(padding)
            }

            state.error != null && book == null -> {
                ErrorState(
                    padding = padding,
                    message = state.error ?: "Nepavyko gauti knygos informacijos.",
                    onRetry = { viewModel.loadBook(bookId) }
                )
            }

            book != null -> {
                val activeReservations = book.activeReservations()
                val reservationBranchOptions = book.reservationBranchOptions()
                val firstReservation = activeReservations.firstOrNull()
                val memberPendingReservations = activeReservations.filter { it.user_id == currentUser?.id }
                val memberHasPendingReservation = memberPendingReservations.isNotEmpty()
                val scopedCopies = if (reservationScope == "branch" && reservationBranchId != null) {
                    book.bookCopies.orEmpty().filter { it.branch?.id == reservationBranchId }
                } else {
                    book.bookCopies.orEmpty()
                }
                val hasAvailableCopies = scopedCopies.any { it.status == "laisva" }
                val hasCopiesInReservationScope = scopedCopies.isNotEmpty()
                val canReserveForSelf = isMember && !memberHasPendingReservation && hasCopiesInReservationScope && !hasAvailableCopies

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        BookHeroCard(
                            book = book,
                            isMember = isMember
                        )
                    }

                    item {
                        BookStatsGrid(
                            isMember = isMember,
                            totalCopies = book.bookCopies.orEmpty().size,
                            availableCopies = book.bookCopies.orEmpty().count { it.status == "laisva" },
                            issuedCopies = book.bookCopies.orEmpty().count { normalizeStatus(it.status) in listOf("išduota", "vėluoja") },
                            queuedReservations = activeReservations.size,
                            myReservations = memberPendingReservations.size
                        )
                    }

                    if (canManageLoans) {
                        item {
                            QuickActionsCard(
                                isActionLoading = state.isActionLoading,
                                onReserve = {
                                    showReserveDialog = true
                                    memberQuery = ""
                                    reservationScope = if (isStaff) "branch" else "library"
                                    reservationBranchId = null
                                    reservationNotes = ""
                                    viewModel.searchMembers("")
                                },
                                onScanQr = { navController.navigate("qr_scanner") }
                            )
                        }
                    }

                    if (isMember) {
                        item {
                            MemberBookActionsCard(
                                canReserve = canReserveForSelf,
                                hasPendingReservation = memberHasPendingReservation,
                                hasAvailableCopies = hasAvailableCopies,
                                hasCopiesInScope = hasCopiesInReservationScope,
                                scope = reservationScope,
                                onScopeChange = {
                                    reservationScope = it
                                    if (it == "library") reservationBranchId = null
                                },
                                selectedBranchId = reservationBranchId,
                                onBranchSelected = {
                                    reservationBranchId = it
                                    reservationScope = "branch"
                                },
                                branchOptions = reservationBranchOptions,
                                isActionLoading = state.isActionLoading,
                                onReserve = {
                                    viewModel.reserveBook(
                                        bookId = bookId,
                                        memberId = currentUser?.id,
                                        scope = reservationScope,
                                        branchId = if (reservationScope == "branch") reservationBranchId else null
                                    )
                                }
                            )
                        }
                    }

                    item {
                        if (isMember) {
                            MemberReservationInfoCard(
                                memberReservations = memberPendingReservations,
                                cancelReservationId = state.cancelReservationId,
                                onCancelReservation = { reservationToCancel = it }
                            )
                        } else {
                            ReservationSummaryCard(
                                reservations = activeReservations,
                                firstReservation = firstReservation
                            )
                        }
                    }

                    if (!book.description.isNullOrBlank()) {
                        item {
                            AboutBookCard(
                                description = book.description,
                                category = book.category?.name,
                                publisher = book.publisher?.name
                            )
                        }
                    }

                    if (canManageLoans) {
                        item {
                            SectionTitle("Kopiju informacija")
                        }

                        items(book.bookCopies.orEmpty(), key = { it.id }) { copy ->
                            BookCopyCard(
                                copy = copy,
                                preferredReservation = copy.currentReservation,
                                canManageLoans = canManageLoans,
                                isActionLoading = state.isActionLoading,
                                onBorrowForReservedUser = { reservedUserId ->
                                    viewModel.borrowCopy(
                                        bookId = bookId,
                                        copyId = copy.id,
                                        readerUserId = reservedUserId,
                                        dueAt = LocalDate.now().plusDays(14).format(dateFormatter),
                                        noDueDate = false,
                                    )
                                },
                                onOpenBorrowDialog = {
                                    selectedCopyId = copy.id
                                    showBorrowDialog = true
                                    memberQuery = ""
                                    selectedMember = null
                                    dueDateInput = LocalDate.now().plusDays(14).format(dateFormatter)
                                    noDueDate = false
                                    viewModel.searchMembers("")
                                },
                                onReturn = {
                                    viewModel.returnCopy(bookId = bookId, copyId = copy.id)
                                }
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun LoadingState(padding: PaddingValues) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CircularProgressIndicator()
        Text("Kraunama knygos informacija...")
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
        Text(
            text = message,
            color = MaterialTheme.colorScheme.error
        )

        Button(onClick = onRetry) {
            Text("Bandyti dar karta")
        }
    }
}

@Composable
private fun BookHeroCard(
    book: BookDetailsDto,
    isMember: Boolean = false
) {
    val authors = book.authors?.joinToString(", ") { it.name } ?: "-"
    val copies = book.bookCopies.orEmpty()
    val hasAvailableCopies = copies.any { it.status == "laisva" }
    val hasLoanedCopies = copies.any { normalizeStatus(it.status) in listOf("išduota", "vėluoja") }
    val hasOnlyUnavailableCopies = copies.isNotEmpty() && copies.all {
        normalizeStatus(it.status) in listOf("prarasta", "tvarkoma", "nurašyta")
    }
    val heroStatus = when {
        hasAvailableCopies -> Triple("Galima", Color(0xFFEAF7F2), Color(0xFF17875B))
        hasLoanedCopies -> Triple("Išduota", Color(0xFFFFF5E3), Color(0xFFEF9B0F))
        hasOnlyUnavailableCopies -> Triple("Neprieinama", Color(0xFFFFECEC), Color(0xFFE45757))
        !isMember && book.activeReservations().isNotEmpty() -> Triple("Yra rezervacijų eilė", Color(0xFFF1EEFF), Color(0xFF6C4BFF))
        else -> Triple("Neprieinama", Color(0xFFFFECEC), Color(0xFFE45757))
    }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            BookCoverBlock(title = book.title)

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusBadge(
                    text = heroStatus.first,
                    background = heroStatus.second,
                    foreground = heroStatus.third
                )

                Text(
                    text = book.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = authors,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                DetailMetaRow(Icons.Filled.Numbers, "ISBN", book.isbn ?: "-")
                DetailMetaRow(Icons.AutoMirrored.Filled.MenuBook, "Kategorija", book.category?.name ?: "-")
                DetailMetaRow(Icons.Filled.Language, "Kalba", book.language ?: "-")
                DetailMetaRow(Icons.Filled.AccessTime, "Metai", book.publication_year?.toString() ?: "-")
                DetailMetaRow(Icons.Filled.Business, "Leidykla", book.publisher?.name ?: "-")
                DetailMetaRow(Icons.Filled.Inventory2, "Puslapiai", book.page_count?.toString() ?: "-")
                DetailMetaRow(Icons.Filled.BookmarkBorder, "Leidimas", book.edition ?: "-")
            }
        }
    }
}

@Composable
private fun BookCoverBlock(title: String) {
    val initials = title
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.take(1).uppercase() }
        .ifBlank { "BK" }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF123245),
        modifier = Modifier.size(width = 104.dp, height = 152.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = initials,
                color = Color.White,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .background(Color(0xFF1A936F), RoundedCornerShape(999.dp))
            )
        }
    }
}

@Composable
private fun DetailMetaRow(
    icon: ImageVector,
    label: String,
    value: String
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "$label:",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun BookStatsGrid(
    isMember: Boolean,
    totalCopies: Int,
    availableCopies: Int,
    issuedCopies: Int,
    queuedReservations: Int,
    myReservations: Int
) {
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
            SectionCaption("Kopiju informacija")
            if (isMember) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    StatTile("Kopiju", totalCopies.toString(), Color(0xFFEAF7F2), Color(0xFF17875B), Icons.AutoMirrored.Filled.MenuBook, Modifier.weight(1f))
                    VerticalDivider()
                    StatTile("Galimos", availableCopies.toString(), Color(0xFFEAF7F2), Color(0xFF17875B), Icons.Filled.Inventory2, Modifier.weight(1f))
                    VerticalDivider()
                    StatTile("Mano rezerv.", myReservations.toString(), Color(0xFFF1EEFF), Color(0xFF6C4BFF), Icons.Filled.BookmarkBorder, Modifier.weight(1f))
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    StatTile("Kopiju", totalCopies.toString(), Color(0xFFEAF7F2), Color(0xFF17875B), Icons.AutoMirrored.Filled.MenuBook, Modifier.weight(1f))
                    VerticalDivider()
                    StatTile("Galimos", availableCopies.toString(), Color(0xFFEAF7F2), Color(0xFF17875B), Icons.Filled.Inventory2, Modifier.weight(1f))
                    VerticalDivider()
                    StatTile("Išduotos", issuedCopies.toString(), Color(0xFFFFF5E3), Color(0xFFEF9B0F), Icons.Filled.AccessTime, Modifier.weight(1f))
                    VerticalDivider()
                    StatTile("Eileje", queuedReservations.toString(), Color(0xFFF1EEFF), Color(0xFF6C4BFF), Icons.Filled.BookmarkBorder, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun MemberBookActionsCard(
    canReserve: Boolean,
    hasPendingReservation: Boolean,
    hasAvailableCopies: Boolean,
    hasCopiesInScope: Boolean,
    scope: String,
    onScopeChange: (String) -> Unit,
    selectedBranchId: Int?,
    onBranchSelected: (Int?) -> Unit,
    branchOptions: List<BranchDto>,
    isActionLoading: Boolean,
    onReserve: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val helperText = when {
                hasPendingReservation -> "Jūs jau turite aktyvią rezervaciją šiai knygai."
                hasAvailableCopies -> "Šiuo metu bibliotekoje yra laisvų kopijų, todėl rezervacija nereikalinga."
                canReserve -> "Kai laisvų kopijų nėra, galite palikti rezervaciją sau."
                else -> "Rezervacijos šiuo metu sukurti negalima."
            }

            Text(
                text = helperText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = "Rezervacijos apimtis",
                style = MaterialTheme.typography.labelLarge
            )
            ReservationScopeRow(
                selected = scope == "branch",
                title = "Konkretus filialas",
                subtitle = branchOptions.firstOrNull { it.id == selectedBranchId }?.name ?: "Pasirinkite filiala",
                onClick = { onScopeChange("branch") }
            )
            if (scope == "branch") {
                branchOptions.forEach { branch ->
                    ReservationScopeRow(
                        selected = selectedBranchId == branch.id,
                        title = branch.name,
                        subtitle = null,
                        onClick = { onBranchSelected(branch.id) }
                    )
                }
            }
            ReservationScopeRow(
                selected = scope == "library",
                title = "Visa biblioteka",
                subtitle = "Galite buti pakviesti pasiimti knyga is bet kurio sios bibliotekos filialo.",
                onClick = {
                    onScopeChange("library")
                    onBranchSelected(null)
                }
            )

            Button(
                onClick = onReserve,
                enabled = canReserve && !isActionLoading && (scope != "branch" || selectedBranchId != null),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Rezervuoti")
            }
        }
    }
}

@Composable
private fun MemberReservationInfoCard(
    memberReservations: List<ReservationDto>,
    cancelReservationId: Int?,
    onCancelReservation: (ReservationDto) -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SectionCaption("Rezervacijos")
            Text(
                text = if (memberReservations.isNotEmpty()) {
                    "Jūs jau turite aktyvią rezervaciją šiai knygai."
                } else {
                    "Šiuo metu aktyvios jūsų rezervacijos šiai knygai nėra."
                },
                style = MaterialTheme.typography.bodyMedium
            )
            memberReservations.firstOrNull()?.let { reservation ->
                StatusBadge(
                    text = if (reservation.is_ready == true) "Paruošta atsiimti" else "Jūs jau esate eilėje",
                    background = Color(0xFFF1EEFF),
                    foreground = Color(0xFF6C4BFF)
                )
                if (reservation.is_ready != true) {
                    Text(
                        text = "Jūsų vieta: ${reservation.queuePosition ?: "-"}${reservation.queueSize?.let { " iš $it" } ?: ""}",
                        style = MaterialTheme.typography.bodySmall,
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
                if (reservation.can_cancel == true) {
                    val isCancelLoading = cancelReservationId == reservation.id
                    OutlinedButton(
                        onClick = { onCancelReservation(reservation) },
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
private fun ReservationScopeRow(
    selected: Boolean,
    title: String,
    subtitle: String?,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
        ) {
            RadioButton(selected = selected, onClick = onClick)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.bodyMedium)
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    background: Color,
    foreground: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = background,
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = foreground,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = foreground,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun QuickActionsCard(
    isActionLoading: Boolean,
    onReserve: () -> Unit,
    onScanQr: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = onReserve,
                enabled = !isActionLoading,
                modifier = Modifier.weight(1f)
            ) {
                Text("Rezervuoti")
            }
            OutlinedButton(
                onClick = onScanQr,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Filled.QrCodeScanner,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Text("Skenuoti QR", modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}

@Composable
private fun ReservationSummaryCard(
    reservations: List<ReservationDto>,
    firstReservation: ReservationDto?
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionCaption("Rezervacijos informacija")

            if (reservations.isEmpty()) {
                Text(
                    text = "Šiai knygai šiuo metu nėra aktyvių rezervacijų.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                firstReservation?.let { reservation ->
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFFF6F3FF)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFFEDE7FF),
                                    modifier = Modifier.size(36.dp)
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
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = if (reservation.is_ready == true) "Paruošta atsiimti" else "Pirma rezervacija eilėje",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Rezervuota nuo: ${formatApiDateTime(reservation.reserved_at)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    reservation.expires_at?.takeIf { reservation.is_ready == true }?.let {
                                        Text(
                                            text = "Atsiimti iki: ${formatApiDateTime(it)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                            color = Color(0xFF6C4BFF),
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                modifier = Modifier.weight(0.75f),
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 18.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = if (reservation.is_ready == true) "Paruošta" else "${reservation.queuePosition ?: "-"}${reservation.queueSize?.let { " iš $it" } ?: ""}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (reservation.is_ready == true) "Atsiėmimas" else "Vieta eilėje",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }

                            Surface(
                                modifier = Modifier.weight(1.25f),
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0xFFDDEBE6),
                                        modifier = Modifier.size(42.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Filled.Person,
                                                contentDescription = null,
                                                tint = Color(0xFF17875B),
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = reservation.user?.name ?: "-",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = reservation.user?.membership_number ?: "-",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (!reservation.notes.isNullOrBlank()) {
                                            Text(
                                                text = reservation.notes,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutBookCard(
    description: String,
    category: String?,
    publisher: String?
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SectionCaption("Apie knygą")
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = "Žanrai",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                category?.let {
                    StatusBadge(
                        text = it,
                        background = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        foreground = MaterialTheme.colorScheme.onSurface
                    )
                }
                publisher?.let {
                    StatusBadge(
                        text = it,
                        background = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        foreground = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun BookCopyCard(
    copy: BookCopyDto,
    preferredReservation: ReservationDto?,
    canManageLoans: Boolean,
    isActionLoading: Boolean,
    onBorrowForReservedUser: (Int) -> Unit,
    onOpenBorrowDialog: () -> Unit,
    onReturn: () -> Unit
) {
    var expanded by rememberSaveable(copy.id) { mutableStateOf(false) }
    val status = normalizeStatus(copy.status)
    val canBorrow = copy.canBorrow == true
    val canReturn = copy.canReturn == true
    val activeLoan = copy.activeLoan
    val locationText = listOfNotNull(
        copy.location?.name,
        copy.location?.room,
        copy.location?.shelf
    ).joinToString(" / ").ifBlank { "-" }
    val statusTone = when (status) {
        "laisva" -> Triple(copy.statusLabel ?: "Galima", Color(0xFFEAF7F2), Color(0xFF17875B))
        "išduota", "vėluoja" -> Triple(copy.statusLabel ?: "Išduota", Color(0xFFFFF5E3), Color(0xFFEF9B0F))
        "prarasta", "tvarkoma", "nurašyta" -> Triple(copy.statusLabel ?: statusLabel(status), Color(0xFFFFECEC), Color(0xFFE45757))
        else -> Triple(copy.statusLabel ?: status ?: "-", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFCFCFD)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = when (status) {
                        "laisva" -> Color(0xFFEAF7F2)
                        "išduota", "vėluoja" -> Color(0xFFFFF5E3)
                        else -> Color(0xFFF1EEFF)
                    },
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = copy.id.toString(),
                            color = statusTone.third,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Inventorinis nr.: ${copy.inventory_code ?: "-"}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(
                                        when (normalizeStatus(copy.condition_status)) {
                                            "nauja", "gera" -> Color(0xFF17875B)
                                            "padėvėta" -> Color(0xFFEF9B0F)
                                            else -> Color(0xFFE45757)
                                        },
                                        CircleShape
                                    )
                            )
                            Text(
                                text = "Būklė: ${copy.conditionLabel ?: conditionLabel(copy.condition_status)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (!expanded) {
                        Text(
                            text = "Vieta: $locationText",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    preferredReservation?.takeIf { it.is_ready == true }?.let { reservation ->
                        Text(
                            text = "Rezervuota iki: ${formatApiDateTime(reservation.expires_at)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF6C4BFF)
                        )
                        reservation.pickup_branch?.name?.let {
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

                    activeLoan?.let {
                        val dueText = if (it.due_at.isNullOrBlank()) "Be limito" else formatApiDateTime(it.due_at)
                        Text(
                            text = "Grąžinti iki: $dueText",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (
                                isApiDateTimeOverdue(
                                    dueAt = it.due_at,
                                    returnedAt = it.returned_at,
                                    status = it.status
                                )
                            ) Color(0xFFE45757) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatusBadge(
                        text = statusTone.first,
                        background = statusTone.second,
                        foreground = statusTone.third
                    )
                    IconButton(
                        onClick = { expanded = !expanded },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = if (expanded) {
                                Icons.Filled.KeyboardArrowDown
                            } else {
                                Icons.Filled.ChevronRight
                            },
                            contentDescription = if (expanded) "Suskleisti" else "Išskleisti",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (expanded && (!copy.notes.isNullOrBlank() || activeLoan != null || preferredReservation != null || copy.branch != null || locationText != "-")) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                )
            }

            if (expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    copy.branch?.name?.let { branchName ->
                        InfoLine("Filialas", branchName)
                    }

                    InfoLine("Vieta", locationText)

                    activeLoan?.user?.let { user ->
                        InfoLine("Narys", user.name)
                        InfoLine("Nario nr.", user.membership_number ?: "-")
                    }

                    preferredReservation?.user?.let { user ->
                        InfoLine("Rezervavo", user.name)
                        InfoLine("Rezervavusio nario nr.", user.membership_number ?: "-")
                    }

                    preferredReservation?.expires_at?.takeIf { preferredReservation.is_ready == true }?.let {
                        InfoLine("Atsiimti iki", formatApiDateTime(it))
                    }

                    preferredReservation?.ready_at?.takeIf { preferredReservation.is_ready == true }?.let {
                        InfoLine("Paruošta nuo", formatApiDateTime(it))
                    }

                    preferredReservation?.pickup_branch?.name?.takeIf { preferredReservation.is_ready == true }?.let {
                        InfoLine("Atsiimti", it)
                    }

                    activeLoan?.let {
                        val dueText = if (it.due_at.isNullOrBlank()) "Be limito" else formatApiDateTime(it.due_at)
                        InfoLine("Aktyvus išdavimas", "Taip")
                        InfoLine("Grąžinti iki", dueText)
                    } ?: InfoLine("Aktyvus išdavimas", "Ne")

                    if (!copy.notes.isNullOrBlank()) {
                        InfoLine("Pastabos", copy.notes)
                    }
                }
            }

            if (canManageLoans) {
                CopyActionBlock(
                    copy = copy,
                    preferredReservation = preferredReservation,
                    isActionLoading = isActionLoading,
                    onBorrowForReservedUser = onBorrowForReservedUser,
                    onOpenBorrowDialog = onOpenBorrowDialog,
                    onReturn = onReturn
                )
            }
        }
    }
}

@Composable
private fun CopyActionBlock(
    copy: BookCopyDto,
    preferredReservation: ReservationDto?,
    isActionLoading: Boolean,
    onBorrowForReservedUser: (Int) -> Unit,
    onOpenBorrowDialog: () -> Unit,
    onReturn: () -> Unit
) {
    val status = normalizeStatus(copy.status)
    val canBorrow = copy.canBorrow == true
    val canReturn = copy.canReturn == true
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (status) {
                "laisva" -> if (canBorrow) {
                    if (preferredReservation?.user != null) {
                        val reservedUser = preferredReservation.user
                        Button(
                            onClick = { onBorrowForReservedUser(reservedUser.id) },
                            enabled = !isActionLoading,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Išduoti jam")
                        }
                    } else {
                        OutlinedButton(
                            onClick = onOpenBorrowDialog,
                            enabled = !isActionLoading,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Išduoti")
                        }
                    }
                }

                "išduota", "vėluoja" -> if (canReturn) {
                    Button(
                        onClick = onReturn,
                        enabled = !isActionLoading,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Grąžinti")
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionCaption(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun VerticalDivider() {
    Box(
        modifier = Modifier
            .padding(vertical = 8.dp)
            .width(1.dp)
            .height(56.dp)
            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    )
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold
    )
}

@Composable
private fun SectionDividerLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun InfoLine(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(start = 12.dp),
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun StatusBadge(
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
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

private fun BookDetailsDto.activeReservations(): List<ReservationDto> {
    return reservations
        ?.filter { it.is_pending == true || it.is_ready == true }
        ?.sortedBy { it.queuePosition ?: Int.MAX_VALUE }
        .orEmpty()
}

private fun BookDetailsDto.reservationBranchOptions(): List<BranchDto> {
    return bookCopies
        .orEmpty()
        .mapNotNull { it.branch }
        .distinctBy { it.id }
        .sortedBy { it.name }
}







