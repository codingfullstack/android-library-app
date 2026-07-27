package com.example.libraryapp

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.rememberNavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.example.libraryapp.data.local.TokenManager
import com.example.libraryapp.data.remote.ApiClient
import com.example.libraryapp.data.repository.NotificationsSaugykla
import com.example.libraryapp.notifications.FcmTokenRegistrar
import com.example.libraryapp.notifications.LibraryNotificationHelper
import com.example.libraryapp.ui.common.SessionViewModel
import com.example.libraryapp.ui.auth.LoginScreen
import com.example.libraryapp.ui.home.HomeScreen
import com.example.libraryapp.ui.books.BooksScreen
import com.example.libraryapp.ui.books.BookDetailsScreen
import com.example.libraryapp.ui.loans.ActiveLoansScreen
import com.example.libraryapp.ui.member.MemberHomeScreen
import com.example.libraryapp.ui.member.MemberByQrScreen
import com.example.libraryapp.ui.member.MemberLoansScreen
import com.example.libraryapp.ui.member.MemberReservationsScreen
import com.example.libraryapp.ui.member.PublicLibrariesScreen
import com.example.libraryapp.ui.scan.QrScannerScreen
import com.example.libraryapp.ui.books.BookByQrScreen
import com.example.libraryapp.ui.notifications.NotificationsScreen
import com.example.libraryapp.ui.settings.SettingsScreen
import com.example.libraryapp.ui.theme.LibraryAppTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private lateinit var tokenManager: TokenManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        LibraryNotificationHelper.createNotificationChannel(this)
        requestNotificationPermissionIfNeeded()

        tokenManager = TokenManager(this)
        val startDestination = if (tokenManager.isLoggedIn()) "home" else "login"

        if (tokenManager.isLoggedIn()) {
            FcmTokenRegistrar.syncCurrentToken(this)
        }

        setContent {
            LibraryAppTheme(darkTheme = false) {
                val navController = rememberNavController()
                val sessionViewModel: SessionViewModel = viewModel(viewModelStoreOwner = this@MainActivity)

                NavHost(
                    navController = navController,
                    startDestination = startDestination
                ) {
                    composable("login") {
                        LoginScreen(
                            navController = navController,
                            onLoginSuccess = { user ->
                                sessionViewModel.prepareForLoginSuccess(user)
                                navController.navigate("home") {
                                    popUpTo("login") { inclusive = true }
                                    launchSingleTop = true
                                }
                            }
                        )
                    }

                    composable("home") {
                        val sessionState = sessionViewModel.state.collectAsState().value
                        val user = sessionState.user

                        LaunchedEffect(Unit) {
                            sessionViewModel.loadIfNeeded()
                        }

                        if (sessionState.isLoading) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator()
                                    Text(
                                        text = "Kraunama paskyra...",
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                }
                            }
                        } else if (sessionState.authExpired) {
                            LaunchedEffect(sessionState.authExpired) {
                                tokenManager.clearToken()
                                navController.navigate("login") {
                                    popUpTo("home") { inclusive = true }
                                }
                            }
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        } else if (sessionState.error != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = sessionState.error,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    Button(onClick = { sessionViewModel.refresh() }) {
                                        Text("Bandyti dar kartą")
                                    }
                                }
                            }
                        } else {
                            when (user?.role) {
                                "narys" -> MemberHomeScreen(navController = navController)
                                "superadministratorius", "administratorius", "darbuotojas" -> HomeScreen(navController = navController)
                                else -> {
                                    LaunchedEffect(user?.role) {
                                        tokenManager.clearToken()
                                        navController.navigate("login") {
                                            popUpTo("home") { inclusive = true }
                                        }
                                    }

                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator()
                                    }
                                }
                            }
                        }
                    }
                    composable("books") {
                        BooksScreen(navController = navController)
                    }
                    composable("settings") {
                        SettingsScreen(navController = navController)
                    }
                    composable("my_loans") {
                        MemberLoansScreen(navController = navController)
                    }
                    composable("my_reservations") {
                        MemberReservationsScreen(navController = navController)
                    }
                    composable("reservations") {
                        MemberReservationsScreen(
                            navController = navController,
                            selectedRoute = "reservations",
                            title = "Rezervacijos",
                            subtitle = "Bibliotekos aktyvios ir ankstesnės rezervacijos",
                            loadingMessage = "Kraunamos bibliotekos rezervacijos..."
                        )
                    }
                    composable("public_libraries") {
                        PublicLibrariesScreen(navController = navController)
                    }
                    composable("notifications") {
                        NotificationsScreen(navController = navController)
                    }
                    composable("book_details/{bookId}") { backStackEntry ->
                        val bookId = backStackEntry.arguments?.getString("bookId")?.toIntOrNull()

                        if (bookId != null) {
                            BookDetailsScreen(
                                navController = navController,
                                bookId = bookId
                            )
                        }
                    }
                    composable("active_loans") {
                        ActiveLoansScreen(navController = navController)
                    }
                    composable("qr_scanner") {
                        QrScannerScreen(navController = navController)
                    }

                    composable("book_by_qr/{qrCode}") { backStackEntry ->
                        val qrCode = backStackEntry.arguments?.getString("qrCode").orEmpty()
                        BookByQrScreen(
                            navController = navController,
                            qrCode = qrCode
                        )
                    }

                    composable("member_by_qr/{membershipNumber}") { backStackEntry ->
                        val membershipNumber = backStackEntry.arguments?.getString("membershipNumber").orEmpty()
                        MemberByQrScreen(
                            navController = navController,
                            membershipNumber = membershipNumber
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshUnreadNotificationsCount()
    }

    private fun refreshUnreadNotificationsCount() {
        if (!::tokenManager.isInitialized || !tokenManager.isLoggedIn()) {
            return
        }

        lifecycleScope.launch {
            runCatching {
                NotificationsSaugykla(ApiClient.create(this@MainActivity))
                    .refreshUnreadCount()
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return
        }

        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
            return
        }

        requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1001)
    }
}







