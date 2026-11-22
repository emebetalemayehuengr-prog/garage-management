package com.garagems.app.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.garagems.app.R
import com.garagems.app.data.local.CustomerEntity
import com.garagems.app.data.local.UserEntity
import com.garagems.app.data.local.VehicleEntity
import com.garagems.app.data.model.GarageOptions
import com.garagems.app.data.model.UserRole
import com.garagems.app.ui.components.ConfirmDeleteDialog
import com.garagems.app.ui.components.DropdownSelector
import com.garagems.app.ui.components.EmptyStateCard
import com.garagems.app.ui.components.SearchField
import com.garagems.app.ui.components.StatusPill
import com.garagems.app.ui.theme.Emerald100
import com.garagems.app.ui.theme.Emerald600
import com.garagems.app.viewmodel.GarageViewModel

@Composable
fun VehiclesScreen(
    viewModel: GarageViewModel,
    currentUser: UserEntity
) {
    val vehicles by viewModel.vehicles.collectAsStateWithLifecycle()
    val customers by viewModel.customers.collectAsStateWithLifecycle()
    val canManage = currentUser.role == UserRole.OWNER || currentUser.role == UserRole.ADMIN

    var searchTerm by remember { mutableStateOf("") }
    var showFormDialog by remember { mutableStateOf(false) }
    var editingVehicle by remember { mutableStateOf<VehicleEntity?>(null) }
    var deletingVehicle by remember { mutableStateOf<VehicleEntity?>(null) }

    val filtered = remember(vehicles, searchTerm) {
        val q = searchTerm.trim().lowercase()
        if (q.isEmpty()) vehicles
        else vehicles.filter {
            it.plateNumber.lowercase().contains(q) ||
                it.manufacturer.lowercase().contains(q) ||
                it.model.lowercase().contains(q)
        }
    }

    Scaffold(
        floatingActionButton = {
            if (canManage) {
                ExtendedFloatingActionButton(
                    onClick = {
                        editingVehicle = null
                        showFormDialog = true
                    },
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text("Add Vehicle") },
                    modifier = Modifier.testTag("add_vehicle_fab")
                )
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SearchField(
                    value = searchTerm,
                    onValueChange = { searchTerm = it },
                    placeholder = "Search by plate number, make, or model...",
                    testTag = "vehicles_search_input"
                )
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.DirectionsCar,
                        title = if (searchTerm.isNotBlank()) "No vehicles found" else "No vehicles registered",
                        subtitle = "Register customer vehicles with plate number and mileage."
                    )
                }
            } else {
                items(filtered, key = { it.id }) { vehicle ->
                    val owner = customers.find { it.id == vehicle.customerId }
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
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Emerald100),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DirectionsCar,
                                    contentDescription = null,
                                    tint = Emerald600,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = vehicle.plateNumber,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (vehicle.color.isNotBlank()) {
                                        StatusPill(
                                            text = vehicle.color,
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    text = "${vehicle.manufacturer} ${vehicle.model} (${vehicle.year})",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = "Owner: ${owner?.name ?: "Unknown"} • ${vehicle.mileage} km",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (canManage) {
                                IconButton(
                                    onClick = {
                                        editingVehicle = vehicle
                                        showFormDialog = true
                                    },
                                    modifier = Modifier.testTag("edit_vehicle_${vehicle.id}")
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.cd_edit), tint = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(
                                    onClick = { deletingVehicle = vehicle },
                                    modifier = Modifier.testTag("delete_vehicle_${vehicle.id}")
                                ) {
                                    Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.cd_delete), tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFormDialog) {
        VehicleFormDialog(
            initial = editingVehicle,
            customers = customers,
            onDismiss = { showFormDialog = false },
            onSave = { entity ->
                if (editingVehicle != null) viewModel.updateVehicle(entity)
                else viewModel.addVehicle(entity)
                showFormDialog = false
            }
        )
    }

    deletingVehicle?.let { target ->
        ConfirmDeleteDialog(
            title = "Delete Vehicle",
            message = "Delete vehicle ${target.plateNumber} (${target.manufacturer} ${target.model})?",
            onConfirm = {
                viewModel.deleteVehicle(target.id)
                deletingVehicle = null
            },
            onDismiss = { deletingVehicle = null }
        )
    }
}

@Composable
private fun VehicleFormDialog(
    initial: VehicleEntity?,
    customers: List<CustomerEntity>,
    onDismiss: () -> Unit,
    onSave: (VehicleEntity) -> Unit
) {
    var selectedCustomer by remember { mutableStateOf(customers.find { it.id == initial?.customerId }) }
    var plateNumber by remember { mutableStateOf(initial?.plateNumber ?: "") }
    var manufacturer by remember { mutableStateOf(initial?.manufacturer ?: "Toyota") }
    var model by remember { mutableStateOf(initial?.model ?: "") }
    var year by remember { mutableStateOf(initial?.year ?: "2020") }
    var mileage by remember { mutableStateOf(initial?.mileage?.toString() ?: "") }
    var color by remember { mutableStateOf(initial?.color ?: "White") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial != null) "Edit Vehicle" else "Register Vehicle") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (errorText != null) {
                    Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                DropdownSelector(
                    label = "Customer *",
                    selectedText = selectedCustomer?.name ?: "",
                    options = customers,
                    optionLabel = { "${it.name} (${it.phone})" },
                    onSelected = { selectedCustomer = it },
                    placeholder = if (customers.isEmpty()) "Add a customer first" else "Select customer"
                )
                OutlinedTextField(
                    value = plateNumber,
                    onValueChange = { plateNumber = it },
                    label = { Text("Plate Number *") },
                    placeholder = { Text("e.g., AA 2-12345") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                DropdownSelector(
                    label = "Manufacturer *",
                    selectedText = manufacturer,
                    options = GarageOptions.MANUFACTURERS,
                    optionLabel = { it },
                    onSelected = { manufacturer = it }
                )
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text("Model *") },
                    placeholder = { Text("e.g., Corolla, Vitz") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                DropdownSelector(
                    label = "Year *",
                    selectedText = year,
                    options = GarageOptions.YEARS,
                    optionLabel = { it },
                    onSelected = { year = it }
                )
                OutlinedTextField(
                    value = mileage,
                    onValueChange = { mileage = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Mileage (km)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                DropdownSelector(
                    label = "Color",
                    selectedText = color,
                    options = GarageOptions.COMMON_COLORS,
                    optionLabel = { it },
                    onSelected = { color = it }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cust = selectedCustomer
                    when {
                        cust == null -> errorText = "Please select a customer"
                        plateNumber.trim().length < 4 -> errorText = "Enter a valid plate number"
                        model.trim().length < 2 -> errorText = "Enter vehicle model"
                        else -> onSave(
                            VehicleEntity(
                                id = initial?.id ?: 0,
                                customerId = cust.id,
                                plateNumber = plateNumber.trim().uppercase(),
                                manufacturer = manufacturer,
                                model = model.trim(),
                                year = year,
                                mileage = mileage.toIntOrNull() ?: 0,
                                color = color
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("save_vehicle_button")
            ) {
                Text(if (initial != null) "Update" else "Register")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
