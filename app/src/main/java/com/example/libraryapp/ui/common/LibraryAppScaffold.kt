package com.example.libraryapp.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import com.example.libraryapp.MainActivity
import kotlinx.coroutines.launch

data class DrawerDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private val mainDrawerDestinations = listOf(
    DrawerDestination("home", "Pagrindinis", Icons.Filled.Home),
    DrawerDestination("qr_scanner", "QR", Icons.Filled.QrCodeScanner),
    DrawerDestination("books", "Knygos", Icons.AutoMirrored.Filled.MenuBook),
    DrawerDestination("active_loans", "Išduotos", Icons.Filled.Assignment),
    DrawerDestination("reservations", "Rezervacijos", Icons.Filled.Bookmarks)
)

private val memberDrawerDestinations = listOf(
    DrawerDestination("home", "Pagrindinis", Icons.Filled.Home),
    DrawerDestination("books", "Knygos", Icons.AutoMirrored.Filled.MenuBook),
    DrawerDestination("public_libraries", "Bibliotekos", Icons.Outlined.AccountBalance),
    DrawerDestination("my_loans", "Mano knygos", Icons.Filled.Assignment),
    DrawerDestination("my_reservations", "Rezervacijos", Icons.Filled.Bookmarks)
)

private val footerDrawerDestinations = listOf(
    DrawerDestination("settings", "Settings", Icons.Filled.Settings)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryAppScaffold(
    navController: NavController,
    title: String,
    subtitle: String? = null,
    selectedRoute: String,
    showAtgal: Boolean = false,
    snackbarHostState: SnackbarHostState? = null,
    actions: @Composable (() -> Unit)? = null,
    content: @Composable (PaddingValues) -> Unit
) {
    val activity = LocalContext.current as MainActivity
    val sessionViewModel: SessionViewModel = viewModel(viewModelStoreOwner = activity)
    val sessionState by sessionViewModel.state.collectAsState()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val user = sessionState.user
    val headerName = user?.library_name ?: "LibraryApp"
    val headerRole = when (user?.role) {
        "superadministratorius" -> "Superadministratorius"
        "administratorius" -> "Admin"
        "darbuotojas" -> "Darbuotojas"
        "narys" -> "Narys"
        else -> if (sessionState.isLoading) "Kraunama..." else "Paskyra"
    }
    val isStaff = user?.role in listOf("superadministratorius", "administratorius", "darbuotojas")
    val avatarText = user?.name
        ?.split(" ")
        ?.filter { it.isNotBlank() }
        ?.take(2)
        ?.joinToString("") { it.take(1).uppercase() }
        ?.ifBlank { "L" }
        ?: "L"
    val mainDestinations = when {
        user?.role == "narys" -> memberDrawerDestinations
        isStaff -> mainDrawerDestinations
        else -> listOf(
            DrawerDestination("home", "Pagrindinis", Icons.Filled.Home),
            DrawerDestination("books", "Knygos", Icons.AutoMirrored.Filled.MenuBook)
        )
    }

    fun navigate(route: String) {
        scope.launch {
            drawerState.close()

            if (route == selectedRoute) return@launch

            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    fun logout() {
        scope.launch {
            drawerState.close()
            sessionViewModel.logout {
                navController.navigate("login") {
                    popUpTo("home") { inclusive = true }
                }
            }
        }
    }

    @Composable
    fun DrawerItem(
        label: String,
        icon: ImageVector,
        selected: Boolean,
        onClick: () -> Unit
    ) {
        val backgroundColor = if (selected) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
        } else {
            MaterialTheme.colorScheme.surface
        }
        val contentColor = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurface
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = backgroundColor,
            onClick = onClick
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = contentColor,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = label,
                    color = contentColor,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(336.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 24.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(52.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = avatarText,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = headerName,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = headerRole,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        HorizontalDivider()

                        Column(
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            mainDestinations.forEach { destination ->
                                DrawerItem(
                                    label = destination.label,
                                    icon = destination.icon,
                                    selected = selectedRoute == destination.route,
                                    onClick = { navigate(destination.route) }
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f))

                    Column(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        HorizontalDivider()

                        footerDrawerDestinations.forEach { destination ->
                            DrawerItem(
                                label = destination.label,
                                icon = destination.icon,
                                selected = selectedRoute == destination.route,
                                onClick = { navigate(destination.route) }
                            )
                        }

                        DrawerItem(
                            label = "Atsijungti",
                            icon = Icons.AutoMirrored.Filled.Logout,
                            selected = false,
                            onClick = { logout() }
                        )
                    }
                }
            }
        }
    ) {
        Scaffold(
            snackbarHost = {
                snackbarHostState?.let { SnackbarHost(it) }
            },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    navigationIcon = {
                        if (showAtgal) {
                            IconButton(onClick = { navController.popBackStack() }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Grįžti atgal",
                                    modifier = Modifier.size(18.dp)
                                )
                            } 
                        } else {
                            IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                Icon(
                                    imageVector = Icons.Filled.Menu,
                                    contentDescription = "Atidaryti meniu"
                                )
                            }
                        }
                    },
                    title = {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(title)
                            subtitle?.let {
                                Text(
                                    text = it,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    },
                    actions = {
                        actions?.invoke()
                    }
                )
            },
            content = content
        )
    }
}








