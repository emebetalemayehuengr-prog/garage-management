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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Schedule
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.garagems.app.R
import com.garagems.app.data.local.AppointmentEntity
import com.garagems.app.data.local.CustomerEntity
import com.garagems.app.data.local.VehicleEntity
import com.garagems.app.data.model.GarageOptions
import com.garagems.app.ui.components.ConfirmDeleteDialog
import com.garagems.app.ui.components.DropdownSelector
import com.garagems.app.ui.components.EmptyStateCard
import com.garagems.app.ui.components.SearchField
import com.garagems.app.ui.components.StatusPill
import com.garagems.app.ui.theme.BlueContainer
import com.garagems.app.ui.theme.BluePrimary
import com.garagems.app.util.formatDateShort
import com.garagems.app.viewmodel.GarageViewModel

@Composable
fun AppointmentsScreen(
    viewModel: GarageViewModel
) {
    val appointments by viewModel.appointments.collectAsStateWithLifecycle()
    val customers by viewModel.customers.collectAsStateWithLifecycle()
    val vehicles by viewModel.vehicles.collectAsStateWithLifecycle()

    var searchTerm by remember { mutableStateOf("") }
    var showBookDialog by remember { mutableStateOf(false) }
    var deletingAppointment by remember { mutableStateOf<AppointmentEntity?>(null) }

    val filtered = remember(appointments, searchTerm) {
        val q = searchTerm.trim().lowercase()
        if (q.isEmpty()) appointments
        else appointments.filter {
            it.serviceType.lowercase().contains(q) || it.date.contains(q)
        }
    }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showBookDialog = true },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Book Appointment") },
                modifier = Modifier.testTag("book_appointment_fab")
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
            item {
                SearchField(
                    value = searchTerm,
                    onValueChange = { searchTerm = it },
                    placeholder = "Search appointments by service or date...",
                    testTag = "appointments_search_input"
                )
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.CalendarMonth,
                        title = "No appointments scheduled",
                        subtitle = "Tap Book Appointment to schedule a service slot."
                    )
                }
            } else {
                items(filtered, key = { it.id }) { apt ->
                    val customer = customers.find { it.id == apt.customerId }
                    val vehicle = vehicles.find { it.id == apt.vehicleId }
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
                                    .background(BlueContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = BluePrimary)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                StatusPill(apt.serviceType, BlueContainer, BluePrimary)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = customer?.name ?: "Unknown Customer",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = vehicle?.let { "${it.plateNumber} — ${it.manufacturer} ${it.model}" } ?: "No vehicle linked",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(2.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "${apt.date} at ${apt.time}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(onClick = { deletingAppointment = apt }) {
                                Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.cd_delete), tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBookDialog) {
        BookAppointmentDialog(
            customers = customers,
            vehicles = vehicles,
            onDismiss = { showBookDialog = false },
            onBook = { customerId, vehicleId, date, time, serviceType ->
                viewModel.addAppointment(customerId, vehicleId, date, time, serviceType)
                showBookDialog = false
            }
        )
    }

    deletingAppointment?.let { target ->
        ConfirmDeleteDialog(
            title = "Cancel Appointment",
            message = "Cancel ${target.serviceType} scheduled for ${target.date} at ${target.time}?",
            onConfirm = {
                viewModel.deleteAppointment(target.id)
                deletingAppointment = null
            },
            onDismiss = { deletingAppointment = null }
        )
    }
}

@Composable
private fun BookAppointmentDialog(
    customers: List<CustomerEntity>,
    vehicles: List<VehicleEntity>,
    onDismiss: () -> Unit,
    onBook: (customerId: Long, vehicleId: Long, date: String, time: String, serviceType: String) -> Unit
) {
    var selectedCustomer by remember { mutableStateOf<CustomerEntity?>(null) }
    var selectedVehicle by remember { mutableStateOf<VehicleEntity?>(null) }
    var date by remember { mutableStateOf(formatDateShort(System.currentTimeMillis())) }
    var time by remember { mutableStateOf("09:00") }
    var serviceType by remember { mutableStateOf("Oil Change") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val customerVehicles = remember(selectedCustomer, vehicles) {
        selectedCustomer?.let { c -> vehicles.filter { it.customerId == c.id } } ?: emptyList()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Book New Appointment") },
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
                    onSelected = {
                        selectedCustomer = it
                        selectedVehicle = null
                    },
                    placeholder = "Select customer"
                )
                DropdownSelector(
                    label = "Vehicle *",
                    selectedText = selectedVehicle?.let { "${it.plateNumber} - ${it.manufacturer} ${it.model}" } ?: "",
                    options = customerVehicles,
                    optionLabel = { "${it.plateNumber} - ${it.manufacturer} ${it.model}" },
                    onSelected = { selectedVehicle = it },
                    enabled = selectedCustomer != null,
                    placeholder = if (selectedCustomer == null) "Choose customer first" else if (customerVehicles.isEmpty()) "No vehicles for customer" else "Select vehicle"
                )
                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text("Date (YYYY-MM-DD) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = time,
                    onValueChange = { time = it },
                    label = { Text("Time (HH:MM) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                DropdownSelector(
                    label = "Service Type *",
                    selectedText = serviceType,
                    options = GarageOptions.SERVICE_TYPES,
                    optionLabel = { it },
                    onSelected = { serviceType = it }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val c = selectedCustomer
                    val v = selectedVehicle
                    when {
                        c == null -> errorText = "Select a customer"
                        v == null -> errorText = "Select a vehicle"
                        date.isBlank() || time.isBlank() -> errorText = "Enter date and time"
                        else -> onBook(c.id, v.id, date.trim(), time.trim(), serviceType)
                    }
                },
                modifier = Modifier.testTag("save_appointment_button")
            ) {
                Text("Book")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
