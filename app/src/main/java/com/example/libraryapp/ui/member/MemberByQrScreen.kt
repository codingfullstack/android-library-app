package com.example.libraryapp.ui.member

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.libraryapp.data.remote.ApiClient
import com.example.libraryapp.data.remote.dto.MemberDto
import com.example.libraryapp.ui.common.LibraryAppScaffold
import com.example.libraryapp.ui.common.RefreshableContent

private val AccentGreen = Color(0xFF007A5A)
private val SoftGreen = Color(0xFFEAF7F1)
private val SuccessAtgalground = Color(0xFFF0FBF7)
private val SuccessBorder = Color(0xFFD0ECE2)
private val TextMuted = Color(0xFF6B7280)

@Composable
fun MemberByQrScreen(
    navController: NavController,
    membershipNumber: String
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val apiService = ApiClient.create(context)
    val viewModel: MemberByQrViewModel = viewModel(factory = MemberByQrViewModel.factory(apiService))
    val state by viewModel.state.collectAsState()

    LaunchedEffect(membershipNumber) {
        viewModel.load(membershipNumber)
    }

    LibraryAppScaffold(
        navController = navController,
        selectedRoute = "qr_scanner",
        title = "Vartotojo QR",
        subtitle = "Patikrinkite narystės prieigą",
        showAtgal = true
    ) { padding ->
        RefreshableContent(
            isRefreshing = state.isRefreshing,
            onRefresh = viewModel::refresh,
            modifier = Modifier.fillMaxSize(),
            indicatorTopPadding = padding.calculateTopPadding()
        ) {
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (state.isLoading) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 48.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(color = AccentGreen)
                }
                return@RefreshableContent
            }

            state.error?.let {
                StatusCard(text = it, isError = true)
            }

            state.member?.let { member ->
                MemberDetailsCard(member = member)

                if (state.library == null && state.libraries.isNotEmpty()) {
                    LibraryPickerCard(
                        libraries = state.libraries,
                        onSelect = viewModel::selectLibrary
                    )
                } else {
                    LibraryCard(name = state.library?.name ?: "Aktyvi biblioteka")
                }

                when {
                    state.alreadyMember -> {
                        StatusCard(
                            text = "Vartotojas jau priklauso šiai bibliotekai.",
                            isError = false
                        )
                    }

                    state.added -> {
                        StatusCard(
                            text = state.message ?: "Vartotojas pridėtas prie bibliotekos.",
                            isError = false
                        )
                    }

                    state.selectedLibraryId != null -> {
                        Button(
                            onClick = { viewModel.add(membershipNumber) },
                            enabled = !state.isAdding,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AccentGreen)
                        ) {
                            if (state.isAdding) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(Icons.Outlined.PersonAdd, contentDescription = null)
                                Spacer(Modifier.width(10.dp))
                                Text("Pridėti prie bibliotekos", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = { navController.navigate("qr_scanner") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, AccentGreen),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentGreen)
                ) {
                    Icon(Icons.Outlined.QrCodeScanner, contentDescription = null)
                    Spacer(Modifier.width(10.dp))
                    Text("Skenuoti kitą", fontWeight = FontWeight.Bold)
                }
            }
        }
        }
    }
}

@Composable
private fun MemberDetailsCard(member: MemberDto) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.Top
        ) {
            IconBadge(icon = { Icon(Icons.Outlined.Person, contentDescription = null) })

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Text(
                    text = member.name,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                DetailLine("NARIO NR.", member.membership_number ?: "-")
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                DetailLine("EL. PAŠTAS", member.email ?: "-")
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                DetailLine("TELEFONAS", member.phone ?: "-")
            }
        }
    }
}

@Composable
private fun LibraryCard(name: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconBadge(icon = { Icon(Icons.Outlined.AccountBalance, contentDescription = null) })

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "BIBLIOTEKA",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextMuted,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun LibraryPickerCard(
    libraries: List<com.example.libraryapp.data.remote.dto.LibrarySummaryDto>,
    onSelect: (Int) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Pasirinkite biblioteką",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            libraries.forEach { library ->
                OutlinedButton(
                    onClick = { onSelect(library.id) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentGreen)
                ) {
                    Text(library.name, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun StatusCard(text: String, isError: Boolean) {
    val background = if (isError) MaterialTheme.colorScheme.errorContainer else SuccessAtgalground
    val border = if (isError) MaterialTheme.colorScheme.error else SuccessBorder
    val content = if (isError) MaterialTheme.colorScheme.onErrorContainer else AccentGreen

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, border, RoundedCornerShape(12.dp))
            .background(background, RoundedCornerShape(12.dp))
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!isError) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(AccentGreen, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = if (isError) content else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun IconBadge(icon: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(58.dp)
            .background(SoftGreen, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier.size(30.dp),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.material3.LocalContentColor provides AccentGreen,
                content = icon
            )
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = TextMuted,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}







