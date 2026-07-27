package com.example.libraryapp.ui.books

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.libraryapp.data.remote.dto.BookDto
import com.example.libraryapp.ui.common.LibraryAppScaffold
import com.example.libraryapp.ui.common.paginationBottomItem
import com.example.libraryapp.ui.common.RefreshableContent
import com.example.libraryapp.ui.common.SessionViewModel
import com.example.libraryapp.MainActivity
import androidx.compose.ui.platform.LocalContext

private enum class BookFilter {
    ALL,
    AVAILABLE,
    ISSUED,
    RESERVED
}

private enum class BookSort(
    val label: String
) {
    TITLE_ASC("Pavadinimas A-Z"),
    TITLE_DESC("Pavadinimas Z-A"),
    COPIES_DESC("Daugiausia kopijų"),
    YEAR_DESC("Naujausios")
}

@Composable
fun BooksScreen(
    navController: NavController,
    viewModel: BooksViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()
    val activity = LocalContext.current as MainActivity
    val sessionViewModel: SessionViewModel = viewModel(viewModelStoreOwner = activity)
    val currentUser = sessionViewModel.state.collectAsState().value.user
    val isMember = currentUser?.role == "narys"
    var search by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(BookFilter.ALL) }
    var selectedSort by remember { mutableStateOf(BookSort.TITLE_ASC) }
    val summary = state.dashboardSummary

    LaunchedEffect(search, selectedFilter, selectedSort) {
        viewModel.updateFilters(
            search = search,
            viewFilter = selectedFilter.name,
            availability = selectedFilter.toApiAvailability(),
            sort = selectedSort.apiSort,
            direction = selectedSort.apiDirection
        )
    }

    val availableBooks = state.books.filter { it.availableCopiesCount() > 0 }
    val reservedBooks = state.books.filter { it.activeReservationsCount() > 0 }
    val issuedBooks = state.books.filter { it.issuedCopiesCount() > 0 }

    val filteredBooks = state.books
        .filter { book ->
            val queryMatches = if (search.isBlank()) {
                true
            } else {
                val query = search.trim().lowercase()
                book.title.lowercase().contains(query) ||
                    book.subtitle?.lowercase()?.contains(query) == true ||
                    book.isbn?.lowercase()?.contains(query) == true ||
                    book.authors?.any { it.name.lowercase().contains(query) } == true ||
                    book.publisher?.name?.lowercase()?.contains(query) == true ||
                    book.categories?.any { it.name.lowercase().contains(query) } == true
            }

            val filterMatches = when (selectedFilter) {
                BookFilter.ALL -> true
                BookFilter.AVAILABLE -> book.availableCopiesCount() > 0
                BookFilter.ISSUED -> !isMember && book.issuedCopiesCount() > 0
                BookFilter.RESERVED -> !isMember && book.activeReservationsCount() > 0
            }

            queryMatches && filterMatches
        }
        .sortedWith(selectedSort.toComparator())

    LibraryAppScaffold(
        navController = navController,
        selectedRoute = "books",
        title = "Knygos",
        subtitle = if (currentUser?.role == "narys") {
            "Peržiūrėkite savo bibliotekos knygas"
        } else {
            "Valdykite ir peržiūrėkite visas bibliotekos knygas"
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
                LoadingState(padding)
            }

            state.error != null && state.books.isEmpty() -> {
                ErrorState(
                    padding = padding,
                    message = state.error ?: "Nepavyko gauti knygų.",
                    onRetry = { viewModel.loadBooks() }
                )
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        SearchCard(
                            value = search,
                            onValueChange = { search = it }
                        )
                    }

                    item {
                        FilterRow(
                            isMember = isMember,
                            selectedFilter = selectedFilter,
                            onFilterSelected = { selectedFilter = it }
                        )
                    }

                    item {
                        SummaryRow(
                            isMember = isMember,
                            total = summary?.book_copies_count ?: 0,
                            available = summary?.available_book_copies_count ?: 0,
                            issued = summary?.active_loans_count ?: 0,
                            reserved = summary?.active_reservations_count ?: 0
                        )
                    }

                    item {
                        SortAndViewRow(
                            selectedSort = selectedSort,
                            onSortChange = { selectedSort = it }
                        )
                    }

                    if (filteredBooks.isEmpty() && !state.pagination.isRefreshing) {
                        item {
                            EmptyResultsCard()
                        }
                    }

                    items(filteredBooks, key = { it.id }) { book ->
                        BookListCard(
                            book = book,
                            isMember = isMember,
                            onClick = { navController.navigate("book_details/${book.id}") }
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
private fun LoadingState(padding: PaddingValues) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CircularProgressIndicator()
        Text("Kraunamas knygų sąrašas...")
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
        ElevatedCard(shape = RoundedCornerShape(20.dp)) {
            Column(
                modifier = Modifier.padding(18.dp),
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
    }
}

@Composable
private fun SearchCard(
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
                Text("Ieškoti pagal pavadinimą, autorių ar ISBN...")
            },
            singleLine = true,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null
                )
            },
            trailingIcon = {
                Icon(
                    imageVector = Icons.Filled.FilterList,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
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
private fun FilterRow(
    isMember: Boolean,
    selectedFilter: BookFilter,
    onFilterSelected: (BookFilter) -> Unit
) {
    val visibleFilters = if (isMember) {
        listOf(BookFilter.ALL, BookFilter.AVAILABLE)
    } else {
        BookFilter.entries.toList()
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        visibleFilters.forEach { filter ->
            FilterChip(
                selected = selectedFilter == filter,
                onClick = { onFilterSelected(filter) },
                label = {
                    Text(
                        when (filter) {
                            BookFilter.ALL -> "Visos"
                            BookFilter.AVAILABLE -> "Galimos"
                            BookFilter.ISSUED -> "Išduotos"
                            BookFilter.RESERVED -> "Rezervuotos"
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
                                        BookFilter.ALL -> Color(0xFF17875B)
                                        BookFilter.AVAILABLE -> Color(0xFF17875B)
                                        BookFilter.ISSUED -> Color(0xFFEF9B0F)
                                        BookFilter.RESERVED -> Color(0xFF6C4BFF)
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
private fun SummaryRow(
    isMember: Boolean,
    total: Int,
    available: Int,
    issued: Int,
    reserved: Int
) {
    ElevatedCard(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isMember) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SummaryStat(
                        modifier = Modifier.weight(1f),
                        title = "Iš viso egz.",
                        value = total.toString(),
                        color = Color(0xFF1B1F23),
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        iconBackground = Color(0xFFE8F7F1),
                        iconTint = Color(0xFF17875B)
                    )
                    SummaryStat(
                        modifier = Modifier.weight(1f),
                        title = "Galimos",
                        value = available.toString(),
                        color = Color(0xFF17875B),
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        iconBackground = Color(0xFFEAF7F2),
                        iconTint = Color(0xFF17875B)
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SummaryStat(
                        modifier = Modifier.weight(1f),
                        title = "Iš viso egz.",
                        value = total.toString(),
                        color = Color(0xFF1B1F23),
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        iconBackground = Color(0xFFE8F7F1),
                        iconTint = Color(0xFF17875B)
                    )
                    SummaryStat(
                        modifier = Modifier.weight(1f),
                        title = "Galimos",
                        value = available.toString(),
                        color = Color(0xFF17875B),
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        iconBackground = Color(0xFFEAF7F2),
                        iconTint = Color(0xFF17875B)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SummaryStat(
                        modifier = Modifier.weight(1f),
                        title = "Išduotos",
                        value = issued.toString(),
                        color = Color(0xFFEF9B0F),
                        icon = Icons.Filled.AccessTime,
                        iconBackground = Color(0xFFFFF5E3),
                        iconTint = Color(0xFFEF9B0F)
                    )
                    SummaryStat(
                        modifier = Modifier.weight(1f),
                        title = "Rezervuotos",
                        value = reserved.toString(),
                        color = Color(0xFF6C4BFF),
                        icon = Icons.Filled.BookmarkBorder,
                        iconBackground = Color(0xFFF1EEFF),
                        iconTint = Color(0xFF6C4BFF)
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryStat(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    color: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconBackground: Color,
    iconTint: Color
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
                    tint = iconTint,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SortAndViewRow(
    selectedSort: BookSort,
    onSortChange: (BookSort) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Rikiuoti pagal:",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = !expanded },
            modifier = Modifier.weight(1f)
        ) {
            OutlinedTextField(
                value = selectedSort.label,
                onValueChange = {},
                modifier = Modifier
                    .menuAnchor()
                    .fillMaxWidth(),
                readOnly = true,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium,
                trailingIcon = {
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                },
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedContainerColor = MaterialTheme.colorScheme.surface
                )
            )

            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                BookSort.entries.forEach { sort ->
                    DropdownMenuItem(
                        text = { Text(sort.label) },
                        onClick = {
                            onSortChange(sort)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun BookListCard(
    book: BookDto,
    isMember: Boolean,
    onClick: () -> Unit
) {
    val authors = book.authors?.joinToString(", ") { it.name } ?: "-"
    val status = book.primaryStatus()
    val shelfCount = book.copies_count.coerceAtLeast(0)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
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
            BookCoverPlaceholder(
                title = book.title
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
                            text = book.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = authors,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    BookStatusPill(status = status)
                }

                Text(
                    text = "ISBN: ${book.isbn ?: "-"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Kopiju: ${book.copies_count}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = primaryMeta(book, isMember),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun BookCoverPlaceholder(
    title: String
) {
    val width = 58.dp
    val height = 86.dp
    val initials = title
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.take(1).uppercase() }
        .ifBlank { "BK" }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF123245),
        modifier = Modifier.size(width = width, height = height)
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
private fun BookStatusPill(status: BookPrimaryStatus) {
    val (label, background, foreground) = when (status) {
        BookPrimaryStatus.AVAILABLE -> Triple("Aktyvi", Color(0xFFEAF7F2), Color(0xFF17875B))
        BookPrimaryStatus.ISSUED -> Triple("Išduota", Color(0xFFFFF5E3), Color(0xFFEF9B0F))
        BookPrimaryStatus.UNAVAILABLE -> Triple("Neprieinama", Color(0xFFFFECEC), Color(0xFFE45757))
    }

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = background
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .background(foreground, CircleShape)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = foreground,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun EmptyResultsCard() {
    ElevatedCard(shape = RoundedCornerShape(20.dp)) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Nieko nerasta",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Pabandykite pakeisti paiešką arba filtro tipą.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private enum class BookPrimaryStatus {
    AVAILABLE,
    ISSUED,
    UNAVAILABLE
}

private fun BookDto.availableCopiesCount(): Int = available_copies_count ?: 0

private fun BookDto.loanedCopiesCount(): Int = loaned_copies_count ?: 0

private fun BookDto.unavailableCopiesCount(): Int = unavailable_copies_count ?: 0

private fun BookDto.activeReservationsCount(): Int = active_reservations_count ?: 0

private fun BookDto.issuedCopiesCount(): Int = loanedCopiesCount()

private fun BookDto.primaryStatus(): BookPrimaryStatus {
    return when {
        availableCopiesCount() > 0 -> BookPrimaryStatus.AVAILABLE
        issuedCopiesCount() > 0 -> BookPrimaryStatus.ISSUED
        copies_count > 0 && unavailableCopiesCount() >= copies_count -> BookPrimaryStatus.UNAVAILABLE
        else -> BookPrimaryStatus.UNAVAILABLE
    }
}

private fun primaryMeta(book: BookDto, isMember: Boolean): String {
    if (isMember) {
        return when {
            book.availableCopiesCount() > 0 -> "${book.availableCopiesCount()} laisvos"
            book.copies_count > 0 && book.unavailableCopiesCount() >= book.copies_count -> "Šiuo metu neprieinama"
            book.copies_count > 0 -> "Šiuo metu laisvų kopijų nėra"
            else -> "${book.copies_count} kop."
        }
    }

    return when {
        book.availableCopiesCount() > 0 -> "${book.availableCopiesCount()} laisvos"
        book.issuedCopiesCount() > 0 -> "${book.issuedCopiesCount()} išduotos"
        book.activeReservationsCount() > 0 -> "${book.activeReservationsCount()} rezerv."
        book.copies_count > 0 && book.unavailableCopiesCount() >= book.copies_count -> "${book.unavailableCopiesCount()} nepriein."
        book.unavailableCopiesCount() > 0 -> "${book.unavailableCopiesCount()} nepriein."
        else -> "${book.copies_count} kop."
    }
}

private fun BookSort.toComparator(): Comparator<BookDto> {
    return when (this) {
        BookSort.TITLE_ASC -> compareBy<BookDto> { it.title.lowercase() }
        BookSort.TITLE_DESC -> compareByDescending<BookDto> { it.title.lowercase() }
        BookSort.COPIES_DESC -> compareByDescending<BookDto> { it.copies_count }
            .thenBy { it.title.lowercase() }
        BookSort.YEAR_DESC -> compareByDescending<BookDto> { it.publication_year ?: 0 }
            .thenBy { it.title.lowercase() }
    }
}

private fun BookFilter.toApiAvailability(): String? {
    return when (this) {
        BookFilter.ALL -> null
        BookFilter.AVAILABLE -> "laisva"
        BookFilter.ISSUED,
        BookFilter.RESERVED -> null
    }
}

private val BookSort.apiSort: String
    get() = when (this) {
        BookSort.TITLE_ASC,
        BookSort.TITLE_DESC -> "title"
        BookSort.COPIES_DESC -> "copies_count"
        BookSort.YEAR_DESC -> "publication_year"
    }

private val BookSort.apiDirection: String
    get() = when (this) {
        BookSort.TITLE_ASC -> "asc"
        BookSort.TITLE_DESC,
        BookSort.COPIES_DESC,
        BookSort.YEAR_DESC -> "desc"
    }







