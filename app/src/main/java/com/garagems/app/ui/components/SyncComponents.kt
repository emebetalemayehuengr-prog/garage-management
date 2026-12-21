package com.garagems.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.garagems.app.data.remote.SyncStatusState
import com.garagems.app.ui.theme.Amber100
import com.garagems.app.ui.theme.Amber600
import com.garagems.app.ui.theme.Emerald100
import com.garagems.app.ui.theme.Emerald600
import com.garagems.app.ui.theme.Rose100
import com.garagems.app.ui.theme.Rose600
import com.garagems.app.util.formatDateTime

@Composable
fun WebappConnectionDialog(
    syncState: SyncStatusState,
    onConnect: (String, (Result<String>) -> Unit) -> Unit,
    onDisconnect: () -> Unit,
    onDismiss: () -> Unit
) {
    var urlInput by remember(syncState.serverUrl) { mutableStateOf(syncState.serverUrl) }
    var feedbackError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = if (syncState.isRemoteConfigured) Icons.Rounded.CloudDone else Icons.Rounded.CloudSync,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("Connect Webapp Database") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Enter your deployed GarageMS webapp server URL so the mobile app and webapp share the exact same database in real time.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = urlInput,
                    onValueChange = {
                        urlInput = it
                        feedbackError = null
                    },
                    label = { Text("Webapp Server URL") },
                    placeholder = { Text("https://your-garagems.onrender.com") },
                    leadingIcon = { Icon(Icons.Rounded.Link, contentDescription = null) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("webapp_server_url_input")
                )

                Text(
                    text = "Examples: https://your-app.onrender.com (cloud) or http://10.0.2.2:5000 (local PC server)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val errorToShow = feedbackError ?: syncState.lastError
                if (!errorToShow.isNullOrBlank()) {
                    Surface(
                        color = Rose100,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = Rose600,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(errorToShow, style = MaterialTheme.typography.bodySmall, color = Rose600)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = urlInput.trim()
                    if (trimmed.isEmpty()) {
                        feedbackError = "Enter your webapp URL"
                    } else {
                        onConnect(trimmed) { result ->
                            result.onSuccess { onDismiss() }
                                .onFailure { feedbackError = it.message ?: "Connection failed" }
                        }
                    }
                },
                enabled = !syncState.isTestingConnection,
                modifier = Modifier.testTag("connect_webapp_confirm_button")
            ) {
                if (syncState.isTestingConnection) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(if (syncState.isTestingConnection) "Testing..." else "Test & Connect")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (syncState.isRemoteConfigured) {
                    TextButton(
                        onClick = {
                            onDisconnect()
                            onDismiss()
                        },
                        modifier = Modifier.testTag("disconnect_webapp_button")
                    ) {
                        Text("Use Local")
                    }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}

@Composable
fun WebappSyncSheetContent(
    syncState: SyncStatusState,
    onConnect: (String, (Result<String>) -> Unit) -> Unit,
    onDisconnect: () -> Unit,
    onSyncNow: () -> Unit,
    onToggleAutoSync: (Boolean) -> Unit
) {
    var urlInput by remember(syncState.serverUrl) { mutableStateOf(syncState.serverUrl) }
    var localError by remember { mutableStateOf<String?>(null) }

    val (pillLabel, pillBg, pillFg) = when {
        syncState.isSyncing -> Triple("SYNCING", Amber100, Amber600)
        syncState.isAuthenticatedRemote && syncState.pendingCount > 0 ->
            Triple("${syncState.pendingCount} PENDING", Amber100, Amber600)
        syncState.isAuthenticatedRemote -> Triple("WEBAPP SYNCED", Emerald100, Emerald600)
        syncState.isRemoteConfigured -> Triple("RE-LOGIN TO SYNC", Amber100, Amber600)
        else -> Triple("LOCAL MODE", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (syncState.isAuthenticatedRemote) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                    contentDescription = null,
                    tint = if (syncState.isAuthenticatedRemote) Emerald600 else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.width(10.dp))
                Text("Webapp Database Sync", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            StatusPill(text = pillLabel, containerColor = pillBg, contentColor = pillFg)
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = if (syncState.isAuthenticatedRemote) {
                        "Connected to shared GarageMS webapp database"
                    } else if (syncState.isRemoteConfigured) {
                        "Server configured — log out and sign in with your webapp credentials to begin syncing."
                    } else {
                        "Currently using local on-device storage. Enter your webapp URL below to share one live database with your browser app."
                    },
                    style = MaterialTheme.typography.bodySmall
                )
                if (syncState.lastSyncAt > 0L) {
                    Text(
                        text = "Last synced: ${formatDateTime(syncState.lastSyncAt)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (syncState.pendingCount > 0) {
                    Text(
                        text = "${syncState.pendingCount} offline change(s) waiting to push to webapp",
                        style = MaterialTheme.typography.labelMedium,
                        color = Amber600
                    )
                }
            }
        }

        OutlinedTextField(
            value = urlInput,
            onValueChange = {
                urlInput = it
                localError = null
            },
            label = { Text("Webapp Backend URL") },
            placeholder = { Text("https://your-garagems.onrender.com") },
            leadingIcon = { Icon(Icons.Rounded.Link, contentDescription = null) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("sheet_webapp_url_input")
        )

        val err = localError ?: syncState.lastError
        if (!err.isNullOrBlank()) {
            Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = {
                    val trimmed = urlInput.trim()
                    if (trimmed.isEmpty()) {
                        localError = "Enter a valid webapp URL"
                    } else {
                        onConnect(trimmed) { res ->
                            res.onFailure { localError = it.message ?: "Connection failed" }
                        }
                    }
                },
                enabled = !syncState.isTestingConnection,
                modifier = Modifier
                    .weight(1f)
                    .testTag("sheet_save_server_button")
            ) {
                if (syncState.isTestingConnection) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    Spacer(Modifier.width(8.dp))
                }
                Text(if (syncState.isTestingConnection) "Testing..." else "Test & Save")
            }

            if (syncState.isAuthenticatedRemote) {
                OutlinedButton(
                    onClick = onSyncNow,
                    enabled = !syncState.isSyncing,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sheet_sync_now_button")
                ) {
                    if (syncState.isSyncing) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text("Sync Now")
                }
            }
        }

        HorizontalDivider()

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Auto-Sync with Webapp", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    text = "Refresh shared data automatically every 20 seconds",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = syncState.autoSyncEnabled,
                onCheckedChange = onToggleAutoSync,
                modifier = Modifier.testTag("auto_sync_switch")
            )
        }

        if (syncState.isRemoteConfigured) {
            OutlinedButton(
                onClick = onDisconnect,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sheet_disconnect_button")
            ) {
                Icon(Icons.Rounded.CloudOff, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Disconnect Webapp (Use Local Mode)")
            }
        }
    }
}
