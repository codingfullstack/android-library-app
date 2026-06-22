package com.example.libraryapp.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.libraryapp.ui.common.InfoCard
import com.example.libraryapp.ui.common.LibraryAppScaffold

@Composable
fun SettingsScreen(
    navController: NavController
) {
    LibraryAppScaffold(
        navController = navController,
        selectedRoute = "settings",
        title = "Settings",
        subtitle = "Programos ir paskyros nustatymai",
        showAtgal = true
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            InfoCard("Settings") {
                Text(
                    text = "Sita vieta paruosta tolesniems nustatymams.",
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }
    }
}







