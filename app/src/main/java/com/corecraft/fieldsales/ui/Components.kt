package com.corecraft.fieldsales.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import com.corecraft.fieldsales.SyncStatus

@Composable
fun ScreenHeader(title: String, onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = onBack) { Text("‹ Back") }
        Text(title, style = MaterialTheme.typography.titleMedium)
    }
}

/** Plain-language upload state for the rep. */
fun syncLabel(status: String): String = when (status) {
    SyncStatus.SYNCED -> "Uploaded"
    SyncStatus.FAILED -> "Upload failed"
    else -> "Waiting to upload"
}
