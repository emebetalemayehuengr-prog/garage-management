package com.garagems.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.garagems.app.R
import com.garagems.app.data.local.SparePartEntity
import com.garagems.app.data.local.UserEntity
import com.garagems.app.data.model.GarageOptions
import com.garagems.app.data.model.UserRole
import com.garagems.app.ui.components.ConfirmDeleteDialog
import com.garagems.app.ui.components.DropdownSelector
import com.garagems.app.ui.components.EmptyStateCard
import com.garagems.app.ui.components.SearchField
import com.garagems.app.ui.components.StatusPill
import com.garagems.app.ui.theme.Emerald100
import com.garagems.app.ui.theme.Emerald600
import com.garagems.app.ui.theme.Orange100
import com.garagems.app.ui.theme.Orange600
import com.garagems.app.ui.theme.Rose100
import com.garagems.app.ui.theme.Rose600
import com.garagems.app.util.formatETB
import com.garagems.app.viewmodel.GarageViewModel

@Composable
fun InventoryScreen(
    viewModel: GarageViewModel,
    currentUser: UserEntity
) {
    val spareParts by viewModel.spareParts.collectAsStateWithLifecycle()
    val canManage = currentUser.role in setOf(UserRole.OWNER, UserRole.ADMIN, UserRole.INVENTORY_MANAGER)

    var searchTerm by remember { mutableStateOf("") }
    var selectedMake by remember { mutableStateOf("") }
    var showFormDialog by remember { mutableStateOf(false) }
    var editingPart by remember { mutableStateOf<SparePartEntity?>(null) }
    var deletingPart by remember { mutableStateOf<SparePartEntity?>(null) }

    val availableMakes = remember(spareParts) {
        spareParts.map { it.make }.filter { it.isNotBlank() }.distinct().sorted()
    }

    val filtered = remember(spareParts, searchTerm, selectedMake) {
        val q = searchTerm.trim().lowercase()
        spareParts.filter { part ->
            val matchSearch = q.isEmpty() ||
                part.name.lowercase().contains(q) ||
                part.category.lowercase().contains(q) ||
                part.make.lowercase().contains(q) ||
                part.model.lowercase().contains(q)
            val matchMake = selectedMake.isEmpty() || part.make.equals(selectedMake, ignoreCase = true)
            matchSearch && matchMake
        }
    }

    Scaffold(
        floatingActionButton = {
            if (canManage) {
                ExtendedFloatingActionButton(
                    onClick = {
                        editingPart = null
                        showFormDialog = true
                    },
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text("Add Part") },
                    modifier = Modifier.testTag("add_part_fab")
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
                    placeholder = "Search spare parts, make, or model...",
                    testTag = "inventory_search_input"
                )
                if (availableMakes.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedMake.isEmpty(),
                            onClick = { selectedMake = "" },
                            label = { Text("All Makes") }
                        )
                        availableMakes.forEach { make ->
                            FilterChip(
                                selected = selectedMake == make,
                                onClick = { selectedMake = if (selectedMake == make) "" else make },
                                label = { Text(make) }
                            )
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Inventory2,
                        title = "No spare parts found",
                        subtitle = "Add spare parts to monitor stock levels and pricing."
                    )
                }
            } else {
                items(filtered, key = { it.id }) { part ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = part.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${part.make} ${part.model} (${part.year}) • ${part.category}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = formatETB(part.price),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (part.stock < 10) {
                                        StatusPill("Low Stock (${part.stock})", Rose100, Rose600)
                                    } else {
                                        StatusPill("In Stock (${part.stock})", Emerald100, Emerald600)
                                    }
                                    if (part.price < 500) {
                                        StatusPill("Low Cost", Orange100, Orange600)
                                    }
                                }
                                if (canManage) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = { viewModel.adjustSparePartStock(part.id, -1) }) {
                                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease stock", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { viewModel.adjustSparePartStock(part.id, 1) }) {
                                            Icon(Icons.Rounded.Add, contentDescription = "Increase stock", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = {
                                            editingPart = part
                                            showFormDialog = true
                                        }) {
                                            Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.cd_edit), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { deletingPart = part }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.cd_delete), tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFormDialog) {
        SparePartFormDialog(
            initial = editingPart,
            onDismiss = { showFormDialog = false },
            onSave = { entity ->
                if (editingPart != null) viewModel.updateSparePart(entity)
                else viewModel.addSparePart(entity)
                showFormDialog = false
            }
        )
    }

    deletingPart?.let { target ->
        ConfirmDeleteDialog(
            title = "Delete Spare Part",
            message = "Remove ${target.name} from inventory?",
            onConfirm = {
                viewModel.deleteSparePart(target.id)
                deletingPart = null
            },
            onDismiss = { deletingPart = null }
        )
    }
}

@Composable
private fun SparePartFormDialog(
    initial: SparePartEntity?,
    onDismiss: () -> Unit,
    onSave: (SparePartEntity) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: "Mechanical") }
    var make by remember { mutableStateOf(initial?.make ?: "Toyota") }
    var model by remember { mutableStateOf(initial?.model ?: "") }
    var year by remember { mutableStateOf(initial?.year ?: "2024") }
    var stock by remember { mutableStateOf(initial?.stock?.toString() ?: "0") }
    var price by remember { mutableStateOf(initial?.price?.toString() ?: "0") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial != null) "Edit Spare Part" else "Add New Spare Part") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (errorText != null) {
                    Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Part Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                DropdownSelector("Category", category, GarageOptions.PART_CATEGORIES, { it }, { category = it })
                DropdownSelector("Make", make, GarageOptions.MANUFACTURERS, { it }, { make = it })
                OutlinedTextField(value = model, onValueChange = { model = it }, label = { Text("Model *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                DropdownSelector("Year", year, GarageOptions.YEARS, { it }, { year = it })
                OutlinedTextField(
                    value = stock,
                    onValueChange = { stock = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Stock Quantity") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = price,
                    onValueChange = { price = it },
                    label = { Text("Price (ETB)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        name.isBlank() -> errorText = "Part name is required"
                        model.isBlank() -> errorText = "Model is required"
                        else -> onSave(
                            SparePartEntity(
                                id = initial?.id ?: 0,
                                name = name.trim(),
                                category = category,
                                make = make,
                                model = model.trim(),
                                year = year,
                                stock = stock.toIntOrNull() ?: 0,
                                price = price.toDoubleOrNull() ?: 0.0
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("save_part_button")
            ) {
                Text(if (initial != null) "Update" else "Add Part")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
