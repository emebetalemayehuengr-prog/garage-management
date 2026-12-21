package com.garagems.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.garagems.app.R
import com.garagems.app.data.local.MechanicEntity
import com.garagems.app.data.model.GarageOptions
import com.garagems.app.ui.components.DropdownSelector
import com.garagems.app.ui.components.EmptyStateCard
import com.garagems.app.ui.components.StatusPill
import com.garagems.app.ui.theme.Emerald100
import com.garagems.app.ui.theme.Emerald600
import com.garagems.app.ui.theme.Rose100
import com.garagems.app.ui.theme.Rose600
import com.garagems.app.viewmodel.GarageViewModel

@Composable
fun MechanicsScreen(
    viewModel: GarageViewModel
) {
    val mechanics by viewModel.mechanics.collectAsStateWithLifecycle()
    var showFormDialog by remember { mutableStateOf(false) }
    var editingMechanic by remember { mutableStateOf<MechanicEntity?>(null) }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingMechanic = null
                    showFormDialog = true
                },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Add Mechanic") },
                modifier = Modifier.testTag("add_mechanic_fab")
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (mechanics.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Build,
                        title = "No mechanics added yet",
                        subtitle = "Add your mechanic team and track availability."
                    )
                }
            } else {
                items(mechanics, key = { it.id }) { mechanic ->
                    val available = mechanic.status == "available"
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (mechanic.photoUri.isNotBlank()) {
                                AsyncImage(
                                    model = mechanic.photoUri,
                                    contentDescription = mechanic.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(if (available) Emerald100 else Rose100),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Build,
                                        contentDescription = null,
                                        tint = if (available) Emerald600 else Rose600
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = mechanic.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Specialization: ${mechanic.specialization}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(4.dp))
                                StatusPill(
                                    text = if (available) "Available" else "Busy",
                                    containerColor = if (available) Emerald100 else Rose100,
                                    contentColor = if (available) Emerald600 else Rose600
                                )
                            }
                            IconButton(
                                onClick = {
                                    editingMechanic = mechanic
                                    showFormDialog = true
                                },
                                modifier = Modifier.testTag("edit_mechanic_${mechanic.id}")
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.cd_edit), tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFormDialog) {
        MechanicFormDialog(
            initial = editingMechanic,
            onDismiss = { showFormDialog = false },
            onSave = { name, spec, status, photoUri ->
                val current = editingMechanic
                if (current != null) {
                    viewModel.updateMechanic(current.copy(name = name, specialization = spec, status = status, photoUri = photoUri))
                } else {
                    viewModel.addMechanic(name, spec, status, photoUri)
                }
                showFormDialog = false
            }
        )
    }
}

@Composable
private fun MechanicFormDialog(
    initial: MechanicEntity?,
    onDismiss: () -> Unit,
    onSave: (name: String, specialization: String, status: String, photoUri: String) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var specialization by remember { mutableStateOf(initial?.specialization ?: "General") }
    var status by remember { mutableStateOf(initial?.status ?: "available") }
    var photoUri by remember { mutableStateOf(initial?.photoUri ?: "") }
    var errorText by remember { mutableStateOf<String?>(null) }

    // Play-Policy compliant zero-permission Android Photo Picker
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            photoUri = uri.toString()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial != null) "Edit Mechanic" else "Add New Mechanic") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (errorText != null) {
                    Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                DropdownSelector(
                    label = "Specialization *",
                    selectedText = specialization,
                    options = GarageOptions.SPECIALIZATIONS,
                    optionLabel = { it },
                    onSelected = { specialization = it }
                )
                DropdownSelector(
                    label = "Status",
                    selectedText = status.replaceFirstChar { it.uppercase() },
                    options = listOf("available", "busy"),
                    optionLabel = { it.replaceFirstChar { ch -> ch.uppercase() } },
                    onSelected = { status = it }
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    ) {
                        Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (photoUri.isBlank()) "Pick Photo" else "Change Photo")
                    }
                    if (photoUri.isNotBlank()) {
                        TextButton(onClick = { photoUri = "" }) { Text("Remove") }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) errorText = "Name is required"
                    else onSave(name.trim(), specialization, status, photoUri)
                },
                modifier = Modifier.testTag("save_mechanic_button")
            ) {
                Text(if (initial != null) "Update" else "Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
