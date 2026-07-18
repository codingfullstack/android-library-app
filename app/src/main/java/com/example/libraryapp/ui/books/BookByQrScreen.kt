package com.example.libraryapp.ui.books

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Numbers
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.libraryapp.data.remote.ApiClient
import com.example.libraryapp.data.remote.dto.BookByQrDto
import com.example.libraryapp.data.remote.dto.BookCopyDto
import com.example.libraryapp.data.remote.dto.MemberDto
import com.example.libraryapp.data.remote.dto.ReservationDto
import com.example.libraryapp.ui.books.components.BorrowCopyDialog
import com.example.libraryapp.ui.common.LibraryAppScaffold
import com.example.libraryapp.ui.common.RefreshableContent
import com.example.libraryapp.ui.common.formatApiDateTime
import com.example.libraryapp.ui.common.isApiDateTimeOverdue
import com.example.libraryapp.ui.common.normalizeStatus
import com.example.libraryapp.ui.common.statusLabel
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun BookByQrScreen(
    navController: NavController,
    qrCode: String
) {
    val context = LocalContext.current

    val viewModel: BookByQrViewModel = viewModel(
        factory = BookByQrViewModel.factory(ApiClient.create(context))
    )

    val uiState by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    var showBorrowDialog by remember { mutableStateOf(false) }
    var memberQuery by remember { mutableStateOf("") }
    var selectedMember by remember { mutableStateOf<MemberDto?>(null) }
    var dueDateInput by remember { mutableStateOf("") }
    var noDueDate by remember { mutableStateOf(false) }
    var overrideReservation by remember { mutableStateOf(false) }
    var overrideReason by remember { mutableStateOf("") }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("yyyy-MM-dd") }

    LaunchedEffect(qrCode) {
        viewModel.loadByQr(qrCode)
    }

    LaunchedEffect(uiState.actionMessage) {
        uiState.actionMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    BorrowCopyDialog(
        visible = showBorrowDialog && uiState.data != null,
        memberQuery = memberQuery,
        onMemberQueryChange = {
            memberQuery = it
            viewModel.searchMembers(it)
        },
        selectedMember = selectedMember,
        onSelectMember = {
            selectedMember = it
            overrideReservation = false
            overrideReason = ""
        },
        onClearSelectedMember = {
            selectedMember = null
            overrideReservation = false
            overrideReason = ""
        },
        dueDateInput = dueDateInput,
        onDueDateInputChange = { dueDateInput = it },
        noDueDate = noDueDate,
        onNoDueDateChange = { noDueDate = it },
        preferredReservation = uiState.data?.currentReservation,
        overrideReservation = overrideReservation,
        onOverrideReservationChange = { overrideReservation = it },
        overrideReason = overrideReason,
        onOverrideReasonChange = { overrideReason = it },
        isSearchingMembers = uiState.isSearchingMembers,
        members = uiState.members,
        onPatvirtinti = {
            val copy = uiState.data ?: return@BorrowCopyDialog
            val member = selectedMember ?: return@BorrowCopyDialog

            viewModel.borrowCopyByQr(
                copyId = copy.id,
                readerUserId = member.id,
                dueAt = if (noDueDate || dueDateInput.isBlank()) null else dueDateInput,
                noDueDate = noDueDate,
                overrideReservation = overrideReservation,
                overrideReason = overrideReason.ifBlank { null }
            )

            showBorrowDialog = false
            memberQuery = ""
            selectedMember = null
            dueDateInput = ""
            noDueDate = false
            overrideReservation = false
            overrideReason = ""
        },
        onDismiss = {
            showBorrowDialog = false
            memberQuery = ""
            selectedMember = null
            dueDateInput = ""
            noDueDate = false
            overrideReservation = false
            overrideReason = ""
            viewModel.clearMembers()
        }
    )

    LibraryAppScaffold(
        navController = navController,
        selectedRoute = "qr_scanner",
        title = "QR rezultatas",
        subtitle = uiState.data?.book?.title ?: "Rezultato peržiūra",
        showAtgal = true,
        snackbarHostState = snackbarHostState
    ) { padding ->
        RefreshableContent(
            isRefreshing = uiState.isRefreshing,
            onRefresh = viewModel::refresh,
            modifier = Modifier.fillMaxSize()
        ) {
        when {
            uiState.isLoading -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator()
                    Text("Kraunami kopijos duomenys...")
                }
            }

            uiState.error != null && uiState.data == null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(horizontal = 44.dp, vertical = 42.dp),
                    verticalArrangement = Arrangement.spacedBy(26.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    InvalidQrIllustration()

                    Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
                        Text(
                            text = uiState.error ?: "Nuskenuotas QR kodas neatitinka sistemos, prašome bandyti dar kartą.",
                            color = Color(0xFFD91E18),
                            style = MaterialTheme.typography.titleMedium
                        )

                        Button(
                            onClick = { viewModel.loadByQr(qrCode) },
                            shape = RoundedCornerShape(9.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF00886F)
                            ),
                            modifier = Modifier
                                .width(203.dp)
                                .height(56.dp)
                        ) {
                            Text(
                                text = "Bandyti dar kartą",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            uiState.data != null -> {
                val copy = uiState.data!!

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        QrBookHeroCard(
                            book = copy.book,
                            copyStatus = copy.status,
                            hasReservationQueue = copy.currentReservation != null
                        )
                    }

                    item {
                        QrCopyStatsCard(
                            hasActiveLoan = copy.activeLoan != null,
                            hasReservation = copy.currentReservation != null,
                            condition = conditionLabel(copy.condition_status)
                        )
                    }

                    item {
                        SectionTitle("Kopijos informacija")
                    }

                    item {
                        QrCopyCard(
                            copy = copy,
                            isActionLoading = uiState.isActionLoading,
                            onBorrowForReservedUser = { reservedUserId ->
                                viewModel.borrowCopyByQr(
                                    copyId = copy.id,
                                    readerUserId = reservedUserId,
                                    dueAt = LocalDate.now().plusDays(14).format(dateFormatter),
                                    noDueDate = false,
                                    overrideReservation = false,
                                    overrideReason = null
                                )
                            },
                            onOpenBorrowDialog = {
                                showBorrowDialog = true
                                memberQuery = ""
                                selectedMember = null
                                dueDateInput = LocalDate.now().plusDays(14).format(dateFormatter)
                                noDueDate = false
                                overrideReservation = false
                                overrideReason = ""
                                viewModel.searchMembers("")
                            },
                            onReturn = {
                                viewModel.returnCopyByQr(copy.id)
                            }
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun InvalidQrIllustration() {
    Canvas(modifier = Modifier.size(156.dp)) {
        val red = Color(0xFFC92828)
        val paleRed = Color(0xFFFFEDED)
        val stroke = 4.dp.toPx()
        val cornerLength = 21.dp.toPx()
        val cornerRadius = 4.dp.toPx()
        val inset = 32.dp.toPx()
        val iconLeft = inset
        val iconTop = inset
        val iconRight = size.width - inset
        val iconBottom = size.height - inset

        drawCircle(
            color = paleRed,
            radius = size.minDimension * 0.47f,
            center = center.copy(x = center.x - 2.dp.toPx(), y = center.y + 1.dp.toPx())
        )

        fun drawCorner(x: Float, y: Float, horizontalDirection: Float, verticalDirection: Float) {
            val horizontalStart = if (horizontalDirection > 0) x else x - cornerLength
            val verticalStart = if (verticalDirection > 0) y else y - cornerLength

            drawRoundRect(
                color = red,
                topLeft = androidx.compose.ui.geometry.Offset(horizontalStart, y - stroke / 2f),
                size = androidx.compose.ui.geometry.Size(cornerLength, stroke),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(cornerRadius, cornerRadius)
            )
            drawRoundRect(
                color = red,
                topLeft = androidx.compose.ui.geometry.Offset(x - stroke / 2f, verticalStart),
                size = androidx.compose.ui.geometry.Size(stroke, cornerLength),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(cornerRadius, cornerRadius)
            )
        }

        drawCorner(iconLeft, iconTop, horizontalDirection = 1f, verticalDirection = 1f)
        drawCorner(iconRight, iconTop, horizontalDirection = -1f, verticalDirection = 1f)
        drawCorner(iconLeft, iconBottom, horizontalDirection = 1f, verticalDirection = -1f)
        drawCorner(iconRight, iconBottom, horizontalDirection = -1f, verticalDirection = -1f)

        drawCircle(
            color = red,
            radius = 26.dp.toPx(),
            center = center,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke)
        )
        drawLine(
            color = red,
            start = center.copy(y = center.y - 13.dp.toPx()),
            end = center.copy(y = center.y + 3.dp.toPx()),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = red,
            radius = 2.7.dp.toPx(),
            center = center.copy(y = center.y + 15.dp.toPx())
        )
    }
}

@Composable
private fun QrBookHeroCard(
    book: BookByQrDto?,
    copyStatus: String?,
    hasReservationQueue: Boolean
) {
    val status = normalizeStatus(copyStatus)
    val statusText = when {
        status == "laisva" -> "Galima"
        status in listOf("išduota", "vėluoja") -> "Išduota"
        status in listOf("prarasta", "sugadinta", "tvarkoma", "nurašyta") -> statusLabel(status)
        hasReservationQueue -> "Yra rezervacijų eilė"
        else -> statusLabel(status)
    }
    val statusColors = when {
        status == "laisva" -> Pair(Color(0xFFEAF7F2), Color(0xFF17875B))
        status in listOf("išduota", "vėluoja") -> Pair(Color(0xFFFFF5E3), Color(0xFFEF9B0F))
        status in listOf("prarasta", "sugadinta", "tvarkoma", "nurašyta") -> Pair(Color(0xFFFFECEC), Color(0xFFE45757))
        hasReservationQueue -> Pair(Color(0xFFF1EEFF), Color(0xFF6C4BFF))
        else -> Pair(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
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
            QrBookCoverBlock(title = book?.title ?: "Knyga")

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusBadge(
                    text = statusText,
                    background = statusColors.first,
                    foreground = statusColors.second
                )

                Text(
                    text = book?.title ?: "Be pavadinimo",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )

                if (!book?.subtitle.isNullOrBlank()) {
                    Text(
                        text = book?.subtitle ?: "",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                QrMetaRow(Icons.Filled.Numbers, "ISBN", book?.isbn ?: "-")
                QrMetaRow(Icons.Filled.Inventory2, "Tipas", "QR nuskaityta kopija")
            }
        }
    }
}

@Composable
private fun QrCopyStatsCard(
    hasActiveLoan: Boolean,
    hasReservation: Boolean,
    condition: String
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
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            QrStatItem(
                label = "Kopija",
                value = "1",
                icon = Icons.Filled.Inventory2,
                iconColor = Color(0xFF17875B),
                iconBackground = Color(0xFFEAF7F2)
            )
            VerticalDivider()
            QrStatItem(
                label = "Rezervacija",
                value = if (hasReservation) "Taip" else "Ne",
                icon = Icons.Filled.BookmarkBorder,
                iconColor = Color(0xFF6C4BFF),
                iconBackground = Color(0xFFF1EEFF)
            )
            VerticalDivider()
            QrStatItem(
                label = "Išduota",
                value = if (hasActiveLoan) "Taip" else "Ne",
                icon = Icons.Filled.AccessTime,
                iconColor = Color(0xFFEF9B0F),
                iconBackground = Color(0xFFFFF5E3)
            )
            VerticalDivider()
            QrStatItem(
                label = "Bukle",
                value = condition,
                icon = Icons.AutoMirrored.Filled.MenuBook,
                iconColor = Color(0xFF17875B),
                iconBackground = Color(0xFFEAF7F2)
            )
        }
    }
}

@Composable
private fun QrStatItem(
    label: String,
    value: String,
    icon: ImageVector,
    iconColor: Color,
    iconBackground: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = iconBackground,
            modifier = Modifier.size(36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun QrCopyCard(
    copy: BookCopyDto,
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
    val reservation = copy.currentReservation
    val locationText = listOfNotNull(
        copy.location?.name,
        copy.location?.room,
        copy.location?.shelf
    ).joinToString(" / ").ifBlank { "-" }
    val statusTone = when (status) {
        "laisva" -> Triple("Galima", Color(0xFFEAF7F2), Color(0xFF17875B))
        "išduota", "vėluoja" -> Triple("Išduota", Color(0xFFFFF5E3), Color(0xFFEF9B0F))
        "prarasta", "sugadinta", "tvarkoma", "nurašyta" -> Triple(statusLabel(status), Color(0xFFFFECEC), Color(0xFFE45757))
        else -> Triple(status ?: "-", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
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
                                text = "Būklė: ${conditionLabel(copy.condition_status)}",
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

                    reservation?.takeIf { it.is_ready == true }?.let {
                        Text(
                            text = "Rezervuota iki: ${formatApiDateTime(it.expires_at)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF6C4BFF)
                        )
                        it.pickup_branch?.name?.let { branchName ->
                            Text(
                                text = "Atsiimti: $branchName",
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
                            imageVector = if (expanded) Icons.Filled.KeyboardArrowDown else Icons.Filled.ChevronRight,
                            contentDescription = if (expanded) "Suskleisti" else "Išskleisti",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (expanded && (!copy.notes.isNullOrBlank() || activeLoan != null || reservation != null || copy.branch != null || locationText != "-")) {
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
                    InfoLine("QR reikšmė", copy.qr_code ?: "-")

                    activeLoan?.user?.let { user ->
                        InfoLine("Narys", user.name)
                        InfoLine("Nario nr.", user.membership_number ?: "-")
                    }

                    reservation?.user?.let { user ->
                        InfoLine("Rezervavo", user.name)
                        InfoLine("Rezervavusio nario nr.", user.membership_number ?: "-")
                    }

                    reservation?.expires_at?.takeIf { reservation.is_ready == true }?.let {
                        InfoLine("Atsiimti iki", formatApiDateTime(it))
                    }

                    reservation?.ready_at?.takeIf { reservation.is_ready == true }?.let {
                        InfoLine("Paruošta nuo", formatApiDateTime(it))
                    }

                    reservation?.pickup_branch?.name?.takeIf { reservation.is_ready == true }?.let {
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

            QrCopyActionBlock(
                copy = copy,
                isActionLoading = isActionLoading,
                onBorrowForReservedUser = onBorrowForReservedUser,
                onOpenBorrowDialog = onOpenBorrowDialog,
                onReturn = onReturn
            )
        }
    }
}

@Composable
private fun QrCopyActionBlock(
    copy: BookCopyDto,
    isActionLoading: Boolean,
    onBorrowForReservedUser: (Int) -> Unit,
    onOpenBorrowDialog: () -> Unit,
    onReturn: () -> Unit
) {
    val status = normalizeStatus(copy.status)
    val canBorrow = copy.canBorrow == true
    val canReturn = copy.canReturn == true
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        when (status) {
            "laisva" -> if (canBorrow) {
                copy.currentReservation?.user?.let { reservedUser ->
                    Button(
                        onClick = { onBorrowForReservedUser(reservedUser.id) },
                        enabled = !isActionLoading,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Išduoti jam")
                    }
                }

                OutlinedButton(
                    onClick = onOpenBorrowDialog,
                    enabled = !isActionLoading,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (copy.currentReservation != null) "Išduoti kitam" else "Išduoti")
                }
            }

            "išduota", "vėluoja" -> if (canReturn) {
                Button(
                    onClick = onReturn,
                    enabled = !isActionLoading,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Grąžinti")
                }
            }

            else -> {
                OutlinedButton(
                    onClick = {},
                    enabled = false,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Veiksmas negalimas")
                }
            }
        }
    }
}

@Composable
private fun QrBookCoverBlock(title: String) {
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
private fun QrMetaRow(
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
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold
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

private fun conditionLabel(value: String?): String {
    return when (val normalized = normalizeStatus(value)) {
        "nauja" -> "Nauja"
        "gera" -> "Puiki"
        "padėvėta" -> "Gera"
        "sugadinta" -> "Pažeista"
        else -> normalized ?: "-"
    }
}
