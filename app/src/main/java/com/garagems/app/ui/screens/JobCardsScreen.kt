package com.garagems.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.WorkHistory
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.garagems.app.data.local.CustomerEntity
import com.garagems.app.data.local.MechanicEntity
import com.garagems.app.data.local.UserEntity
import com.garagems.app.data.local.VehicleEntity
import com.garagems.app.data.model.GarageOptions
import com.garagems.app.data.model.JobCardStatus
import com.garagems.app.data.model.UserRole
import com.garagems.app.ui.components.DropdownSelector
import com.garagems.app.ui.components.EmptyStateCard
import com.garagems.app.ui.components.SearchField
import com.garagems.app.ui.components.StatusPill
import com.garagems.app.ui.components.jobCardStatusColors
import com.garagems.app.ui.components.priorityColors
import com.garagems.app.ui.theme.Amber100
import com.garagems.app.ui.theme.Amber600
import com.garagems.app.util.DocumentHelper
import com.garagems.app.viewmodel.GarageViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JobCardsScreen(
    viewModel: GarageViewModel,
    currentUser: UserEntity
) {
    val context = LocalContext.current
    val jobCards by viewModel.jobCards.collectAsStateWithLifecycle()
    val vehicles by viewModel.vehicles.collectAsStateWithLifecycle()
    val customers by viewModel.customers.collectAsStateWithLifecycle()
    val mechanics by viewModel.mechanics.collectAsStateWithLifecycle()
    val companyProfile by viewModel.companyProfile.collectAsStateWithLifecycle()

    val isOwner = currentUser.role == UserRole.OWNER || currentUser.role == UserRole.ADMIN
    val isMechanic = currentUser.role == UserRole.MECHANIC

    var searchTerm by remember { mutableStateOf("") }
    var showCreateDialog by remember { mutableStateOf(false) }

    val filtered = remember(jobCards, searchTerm, currentUser) {
        val q = searchTerm.trim().lowercase()
        jobCards.filter { jc ->
            val roleMatches = if (isMechanic) {
                jc.mechanicId == (currentUser.mechanicId ?: currentUser.id)
            } else {
                true
            }
            val searchMatches = q.isEmpty() ||
                jc.problemDescription.lowercase().contains(q) ||
                jc.id.toString().contains(q) ||
                jc.status.lowercase().contains(q)
            roleMatches && searchMatches
        }
    }

    val availableMechanics = remember(mechanics) { mechanics.filter { it.status == "available" } }

    Scaffold(
        floatingActionButton = {
            if (isOwner) {
                ExtendedFloatingActionButton(
                    onClick = { showCreateDialog = true },
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text("Create Job Card") },
                    modifier = Modifier.testTag("create_jobcard_fab")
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
                    placeholder = "Search job cards by ID, issue, or status...",
                    testTag = "jobcards_search_input"
                )
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.WorkHistory,
                        title = "No job cards found",
                        subtitle = if (isMechanic) "No assigned jobs yet." else "Create a job card to begin tracking service requests."
                    )
                }
            } else {
                items(filtered, key = { it.id }) { jc ->
                    val vehicle = vehicles.find { it.id == jc.vehicleId }
                    val customer = vehicle?.let { v -> customers.find { it.id == v.customerId } }
                    val mechanic = jc.mechanicId?.let { mId -> mechanics.find { it.id == mId } }
                    val (statusBg, statusFg) = jobCardStatusColors(jc.status)
                    val (prioBg, prioFg) = priorityColors(jc.priority)

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Job #${jc.id}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusPill(
                                        text = jc.priority.uppercase(),
                                        containerColor = prioBg,
                                        contentColor = prioFg
                                    )
                                    StatusPill(
                                        text = JobCardStatus.displayLabel(jc.status),
                                        containerColor = statusBg,
                                        contentColor = statusFg
                                    )
                                }
                            }

                            if (jc.status == JobCardStatus.QUALITY_CHECK) {
                                StatusPill(
                                    text = if (isOwner) "Awaiting Your Approval" else "Awaiting Owner Approval",
                                    containerColor = Amber100,
                                    contentColor = Amber600
                                )
                            }

                            Text(
                                text = jc.problemDescription,
                                style = MaterialTheme.typography.bodyMedium
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                if (vehicle != null) {
                                    Text(
                                        text = "Vehicle: ${vehicle.plateNumber} — ${vehicle.manufacturer} ${vehicle.model}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (customer != null) {
                                    Text(
                                        text = "Customer: ${customer.name}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "Mechanic: ${mechanic?.name ?: "Unassigned"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            // Assign mechanic dropdown when unassigned
                            if (jc.mechanicId == null && isOwner && availableMechanics.isNotEmpty()) {
                                DropdownSelector(
                                    label = "Assign Available Mechanic",
                                    selectedText = "",
                                    options = availableMechanics,
                                    optionLabel = { "${it.name} (${it.specialization})" },
                                    onSelected = { selectedMech ->
                                        viewModel.assignMechanic(jc.id, selectedMech.id)
                                    },
                                    placeholder = "Choose mechanic..."
                                )
                            }

                            // Workflow Action Chips/Buttons
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (isOwner && jc.status == JobCardStatus.CREATED) {
                                    AssistChip(
                                        onClick = { viewModel.updateJobCardStatus(jc.id, JobCardStatus.INSPECTED) },
                                        label = { Text("Mark Inspected") },
                                        leadingIcon = { Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    )
                                }
                                if (jc.status in setOf(JobCardStatus.ASSIGNED, JobCardStatus.INSPECTED, JobCardStatus.DIAGNOSED)) {
                                    FilledTonalButton(
                                        onClick = { viewModel.updateJobCardStatus(jc.id, JobCardStatus.REPAIRING) },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Rounded.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Start Repair")
                                    }
                                }
                                if (jc.status == JobCardStatus.REPAIRING) {
                                    Button(
                                        onClick = { viewModel.updateJobCardStatus(jc.id, JobCardStatus.QUALITY_CHECK) },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Repair Complete")
                                    }
                                }
                                if (isOwner && jc.status == JobCardStatus.QUALITY_CHECK) {
                                    Button(
                                        onClick = { viewModel.updateJobCardStatus(jc.id, JobCardStatus.READY_FOR_INVOICING) },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Rounded.ThumbUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Approve for Billing")
                                    }
                                }
                                if (isOwner && jc.status == JobCardStatus.PAID) {
                                    Button(
                                        onClick = { viewModel.updateJobCardStatus(jc.id, JobCardStatus.DELIVERED) },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Rounded.LocalShipping, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Mark Delivered")
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        val html = DocumentHelper.buildJobCardHtml(
                                            jobCard = jc,
                                            vehicle = vehicle,
                                            customer = customer,
                                            mechanicName = mechanic?.name,
                                            profile = companyProfile
                                        )
                                        DocumentHelper.printHtml(context, "JobCard_${jc.id}", html)
                                    },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Print")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateJobCardDialog(
            vehicles = vehicles,
            customers = customers,
            onDismiss = { showCreateDialog = false },
            onCreate = { vehicleId, desc, priority ->
                viewModel.createJobCard(vehicleId, desc, priority)
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun CreateJobCardDialog(
    vehicles: List<VehicleEntity>,
    customers: List<CustomerEntity>,
    onDismiss: () -> Unit,
    onCreate: (vehicleId: Long, description: String, priority: String) -> Unit
) {
    var selectedVehicle by remember { mutableStateOf<VehicleEntity?>(null) }
    var priority by remember { mutableStateOf("normal") }
    var description by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create New Job Card") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (errorText != null) {
                    Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                DropdownSelector(
                    label = "Vehicle *",
                    selectedText = selectedVehicle?.let { "${it.plateNumber} - ${it.manufacturer} ${it.model}" } ?: "",
                    options = vehicles,
                    optionLabel = { v ->
                        val c = customers.find { it.id == v.customerId }
                        "${v.plateNumber} - ${v.manufacturer} ${v.model} (${c?.name ?: "Unknown"})"
                    },
                    onSelected = { selectedVehicle = it },
                    placeholder = if (vehicles.isEmpty()) "Register a vehicle first" else "Select vehicle"
                )
                DropdownSelector(
                    label = "Priority",
                    selectedText = priority.replaceFirstChar { it.uppercase() },
                    options = GarageOptions.PRIORITIES,
                    optionLabel = { it.replaceFirstChar { ch -> ch.uppercase() } },
                    onSelected = { priority = it }
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Problem Description *") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val v = selectedVehicle
                    when {
                        v == null -> errorText = "Select a vehicle"
                        description.isBlank() -> errorText = "Describe the problem"
                        else -> onCreate(v.id, description.trim(), priority)
                    }
                },
                modifier = Modifier.testTag("save_jobcard_button")
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
