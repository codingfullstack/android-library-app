package com.example.libraryapp.ui.books.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.libraryapp.ui.common.statusLabel

@Composable
fun LifecycleDialog(
    visible: Boolean,
    targetStatus: String?,
    targetLabel: String? = null,
    reason: String,
    onReasonChange: (String) -> Unit,
    onPatvirtinti: () -> Unit,
    onDismiss: () -> Unit
) {
    if (!visible || targetStatus == null) return

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Keisti kopijos būseną") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(targetLabel ?: "Nauja būsena: ${statusLabel(targetStatus)}")
                OutlinedTextField(
                    value = reason,
                    onValueChange = onReasonChange,
                    label = { Text("Priežastis") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onPatvirtinti,
                enabled = reason.isNotBlank()
            ) {
                Text("Patvirtinti")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Atšaukti")
            }
        }
    )
}








