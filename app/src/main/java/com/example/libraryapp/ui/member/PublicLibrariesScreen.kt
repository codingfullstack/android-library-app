package com.example.libraryapp.ui.member

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.libraryapp.data.remote.dto.PublicLibraryDto
import com.example.libraryapp.ui.common.LibraryAppScaffold
import com.example.libraryapp.ui.common.RefreshableContent

@Composable
fun PublicLibrariesScreen(
    navController: NavController,
    viewModel: PublicLibrariesViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()

    LibraryAppScaffold(
        navController = navController,
        selectedRoute = "public_libraries",
        title = "Bibliotekos",
        subtitle = "Prisijunkite prie viešų bibliotekų"
    ) { padding ->
        RefreshableContent(
            isRefreshing = state.isRefreshing,
            onRefresh = viewModel::refresh,
            modifier = Modifier.fillMaxSize(),
            indicatorTopPadding = padding.calculateTopPadding()
        ) {
        when {
            state.isLoading -> PublicLibrariesLoading(padding)
            state.error != null && state.libraries.isEmpty() -> PublicLibrariesError(
                padding = padding,
                message = state.error ?: "Nepavyko gauti viešų bibliotekų.",
                onRetry = viewModel::loadLibraries
            )
            else -> PublicLibrariesContent(
                padding = padding,
                libraries = state.libraries,
                joiningLibraryId = state.joiningLibraryId,
                message = state.message,
                error = state.error,
                isRefreshing = state.isRefreshing,
                onJoin = viewModel::joinLibrary,
                onRetry = viewModel::loadLibraries
            )
        }
        }
    }
}

@Composable
private fun PublicLibrariesContent(
    padding: PaddingValues,
    libraries: List<PublicLibraryDto>,
    joiningLibraryId: Int?,
    message: String?,
    error: String?,
    isRefreshing: Boolean,
    onJoin: (Int) -> Unit,
    onRetry: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        message?.let {
            item {
                StatusCard(text = it, isError = false)
            }
        }

        error?.let {
            item {
                StatusCard(text = it, isError = true)
            }
        }

        if (libraries.isEmpty() && !isRefreshing) {
            item {
                EmptyPublicLibrariesCard(onRetry = onRetry)
            }
        } else {
            items(libraries, key = { it.id }) { library ->
                PublicLibraryCard(
                    library = library,
                    isJoining = joiningLibraryId == library.id,
                    onJoin = { onJoin(library.id) }
                )
            }
        }
    }
}

@Composable
private fun PublicLibraryCard(
    library: PublicLibraryDto,
    isJoining: Boolean,
    onJoin: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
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
                color = Color(0xFFEAF7F1)
            ) {
                Icon(
                    imageVector = Icons.Outlined.AccountBalance,
                    contentDescription = null,
                    tint = Color(0xFF007A5A),
                    modifier = Modifier.padding(12.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = library.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = listOfNotNull(library.city, library.address).joinToString(", ").ifBlank { library.code ?: "-" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (library.is_member) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF007A5A)
                        )
                        Text(
                            text = "Jau prisijungta",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFF007A5A),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    Button(
                        onClick = onJoin,
                        enabled = !isJoining
                    ) {
                        if (isJoining) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp,
                                modifier = Modifier
                                    .padding(end = 8.dp)
                                    .size(18.dp)
                            )
                        }
                        Text(if (isJoining) "Jungiama..." else "Prisijungti")
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusCard(text: String, isError: Boolean) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = if (isError) MaterialTheme.colorScheme.errorContainer else Color(0xFFEAF7F1)
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(16.dp),
            color = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun EmptyPublicLibrariesCard(onRetry: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Viešų bibliotekų nėra", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Kai bibliotekos bus pažymėtos kaip viešos, jas matysite čia.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedButton(onClick = onRetry) {
                Text("Atnaujinti")
            }
        }
    }
}

@Composable
private fun PublicLibrariesLoading(padding: PaddingValues) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CircularProgressIndicator()
        Text("Kraunamos viešos bibliotekos...")
    }
}

@Composable
private fun PublicLibrariesError(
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
        Text(message, color = MaterialTheme.colorScheme.error)
        Button(onClick = onRetry) {
            Text("Bandyti dar kartą")
        }
    }
}
