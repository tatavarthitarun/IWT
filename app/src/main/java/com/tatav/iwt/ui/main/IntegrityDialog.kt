package com.tatav.iwt.ui.main

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.tatav.iwt.IntegrityState

@Composable
fun IntegrityDialog(
    integrityState: IntegrityState,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Integrity Check") },
        text = {
            Text(
                when (integrityState) {
                    IntegrityState.UNKNOWN -> "Integrity check not performed."
                    IntegrityState.FAILED -> "Device integrity check failed!"
                    IntegrityState.CHECKING -> "Integrity check in progress..."
                    IntegrityState.VERIFIED -> "Device integrity verified."
                }
            )
        },
        confirmButton = {
            Button(onClick = onRefresh) { Text("Refresh") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
} 