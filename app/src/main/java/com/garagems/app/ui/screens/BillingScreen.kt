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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.garagems.app.data.local.InvoiceEntity
import com.garagems.app.data.local.JobCardEntity
import com.garagems.app.data.local.SparePartEntity
import com.garagems.app.data.model.GarageOptions
import com.garagems.app.data.model.InvoiceLineItem
import com.garagems.app.data.model.JobCardStatus
import com.garagems.app.data.model.PaymentRecord
import com.garagems.app.data.model.PaymentStatus
import com.garagems.app.ui.components.DropdownSelector
import com.garagems.app.ui.components.EmptyStateCard
import com.garagems.app.ui.components.SearchField
import com.garagems.app.ui.components.StatusPill
import com.garagems.app.ui.components.paymentStatusColors
import com.garagems.app.util.DocumentHelper
import com.garagems.app.util.formatDateTime
import com.garagems.app.util.formatETB
import com.garagems.app.viewmodel.GarageViewModel
import kotlin.math.max

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BillingScreen(
    viewModel: GarageViewModel
) {
    val context = LocalContext.current
    val invoices by viewModel.invoices.collectAsStateWithLifecycle()
    val jobCards by viewModel.jobCards.collectAsStateWithLifecycle()
    val vehicles by viewModel.vehicles.collectAsStateWithLifecycle()
    val customers by viewModel.customers.collectAsStateWithLifecycle()
    val spareParts by viewModel.spareParts.collectAsStateWithLifecycle()
    val companyProfile by viewModel.companyProfile.collectAsStateWithLifecycle()

    var searchTerm by remember { mutableStateOf("") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var paymentDialogInvoice by remember { mutableStateOf<InvoiceEntity?>(null) }
    var previewDialogInvoice by remember { mutableStateOf<InvoiceEntity?>(null) }

    val filtered = remember(invoices, searchTerm) {
        val q = searchTerm.trim().lowercase()
        if (q.isEmpty()) invoices
        else invoices.filter {
            "inv-${it.id}".contains(q) || it.jobCardId.toString().contains(q) || it.status.lowercase().contains(q)
        }
    }

    val eligibleJobCards = remember(jobCards, invoices) {
        val invoicedIds = invoices.map { it.jobCardId }.toSet()
        val ready = jobCards.filter { it.id !in invoicedIds && it.status == JobCardStatus.READY_FOR_INVOICING }
        ready.ifEmpty { jobCards.filter { it.id !in invoicedIds && it.status != JobCardStatus.DELIVERED } }
    }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreateDialog = true },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Create Invoice") },
                modifier = Modifier.testTag("create_invoice_fab")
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
                    placeholder = "Search invoice number or status...",
                    testTag = "billing_search_input"
                )
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.ReceiptLong,
                        title = "No invoices yet",
                        subtitle = "Approve a job card and create your first invoice."
                    )
                }
            } else {
                items(filtered, key = { it.id }) { invoice ->
                    val balance = max(0.0, invoice.totalAmount - invoice.paidAmount)
                    val (bg, fg) = paymentStatusColors(invoice.status)
                    val payments = viewModel.decodePayments(invoice.paymentsJson)
                    val latestPayment = payments.lastOrNull()
                    val jc = jobCards.find { it.id == invoice.jobCardId }
                    val vehicle = jc?.let { vJc -> vehicles.find { it.id == vJc.vehicleId } }
                    val customer = vehicle?.let { v -> customers.find { it.id == v.customerId } }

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
                                    text = "INV-${invoice.id}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                StatusPill(
                                    text = invoice.status.uppercase(),
                                    containerColor = bg,
                                    contentColor = fg
                                )
                            }

                            Text(
                                text = "Job #${invoice.jobCardId}" + (customer?.let { " • ${it.name}" } ?: "") + (vehicle?.let { " (${it.plateNumber})" } ?: ""),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Total", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(formatETB(invoice.totalAmount), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Balance Due", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        text = formatETB(balance),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (balance > 0.01) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { previewDialogInvoice = invoice },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Preview")
                                }
                                OutlinedButton(
                                    onClick = {
                                        viewModel.registerInvoicePrint(invoice.id) { isDuplicate ->
                                            val html = DocumentHelper.buildInvoiceHtml(
                                                invoice = invoice,
                                                services = viewModel.decodeLineItems(invoice.serviceItemsJson),
                                                parts = viewModel.decodeLineItems(invoice.partItemsJson),
                                                vehicle = vehicle,
                                                customer = customer,
                                                profile = companyProfile,
                                                isDuplicate = isDuplicate
                                            )
                                            DocumentHelper.printHtml(context, "INV-${invoice.id}", html)
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Print / PDF")
                                }
                                if (invoice.status != PaymentStatus.PAID) {
                                    Button(
                                        onClick = { paymentDialogInvoice = invoice },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.testTag("record_payment_button_${invoice.id}")
                                    ) {
                                        Icon(Icons.Rounded.AttachMoney, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Record Payment")
                                    }
                                }
                            }

                            if (latestPayment != null) {
                                HorizontalDivider()
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Latest Receipt: ${latestPayment.receiptNumber}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "${formatETB(latestPayment.amount)} via ${latestPayment.paymentMethod}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    TextButton(
                                        onClick = {
                                            viewModel.registerReceiptPrint(invoice.id, latestPayment.id) { isDuplicate ->
                                                val html = DocumentHelper.buildReceiptHtml(
                                                    invoice = invoice,
                                                    payment = latestPayment,
                                                    customer = customer,
                                                    profile = companyProfile,
                                                    isDuplicate = isDuplicate
                                                )
                                                DocumentHelper.printHtml(context, latestPayment.receiptNumber, html)
                                            }
                                        }
                                    ) {
                                        Text("Print Receipt")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateInvoiceDialog(
            eligibleJobCards = eligibleJobCards,
            spareParts = spareParts,
            onDismiss = { showCreateDialog = false },
            onCreate = { jobCardId, services, parts, labor, discount, vat, method ->
                viewModel.createInvoice(jobCardId, services, parts, labor, discount, vat, method)
                showCreateDialog = false
            }
        )
    }

    paymentDialogInvoice?.let { inv ->
        val balance = max(0.0, inv.totalAmount - inv.paidAmount)
        RecordPaymentDialog(
            invoice = inv,
            remainingBalance = balance,
            onDismiss = { paymentDialogInvoice = null },
            onRecord = { amount, method ->
                viewModel.recordPayment(inv.id, amount, method)
                paymentDialogInvoice = null
            }
        )
    }

    previewDialogInvoice?.let { inv ->
        val services = viewModel.decodeLineItems(inv.serviceItemsJson)
        val parts = viewModel.decodeLineItems(inv.partItemsJson)
        val payments = viewModel.decodePayments(inv.paymentsJson)
        InvoicePreviewDialog(
            invoice = inv,
            services = services,
            parts = parts,
            payments = payments,
            companyName = companyProfile?.companyName ?: "GarageMS",
            onDismiss = { previewDialogInvoice = null }
        )
    }
}

@Composable
private fun CreateInvoiceDialog(
    eligibleJobCards: List<JobCardEntity>,
    spareParts: List<SparePartEntity>,
    onDismiss: () -> Unit,
    onCreate: (Long, List<InvoiceLineItem>, List<InvoiceLineItem>, Double, Double, Double, String) -> Unit
) {
    var selectedJobCard by remember { mutableStateOf<JobCardEntity?>(eligibleJobCards.firstOrNull()) }
    val serviceItems = remember {
        mutableStateListOf(
            InvoiceLineItem(description = eligibleJobCards.firstOrNull()?.problemDescription ?: "General Service", quantity = 1.0, unitPrice = 0.0)
        )
    }
    val partItems = remember { mutableStateListOf<InvoiceLineItem>() }
    var laborCost by remember { mutableStateOf("0") }
    var discount by remember { mutableStateOf("0") }
    var vatRate by remember { mutableStateOf("15") }
    var paymentMethod by remember { mutableStateOf("Cash") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val subtotal = (serviceItems + partItems).sumOf { it.quantity * it.unitPrice } + (laborCost.toDoubleOrNull() ?: 0.0)
    val discounted = max(0.0, subtotal - (discount.toDoubleOrNull() ?: 0.0))
    val estimatedTotal = discounted * (1.0 + (vatRate.toDoubleOrNull() ?: 0.0) / 100.0)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create New Invoice") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (errorText != null) {
                    Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                DropdownSelector(
                    label = "Job Card *",
                    selectedText = selectedJobCard?.let { "Job #${it.id} — ${it.problemDescription}" } ?: "",
                    options = eligibleJobCards,
                    optionLabel = { "Job #${it.id} — ${it.problemDescription}" },
                    onSelected = { jc ->
                        selectedJobCard = jc
                        if (serviceItems.isNotEmpty() && serviceItems[0].unitPrice == 0.0) {
                            serviceItems[0] = serviceItems[0].copy(description = jc.problemDescription)
                        }
                    },
                    placeholder = if (eligibleJobCards.isEmpty()) "No un-invoiced job cards" else "Select Job Card"
                )
                DropdownSelector(
                    label = "Default Payment Method",
                    selectedText = paymentMethod,
                    options = GarageOptions.PAYMENT_METHODS,
                    optionLabel = { it },
                    onSelected = { paymentMethod = it }
                )

                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Services", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { serviceItems.add(InvoiceLineItem()) }) { Text("+ Add Service") }
                }
                serviceItems.forEachIndexed { idx, item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = item.description,
                            onValueChange = { serviceItems[idx] = item.copy(description = it) },
                            label = { Text("Service") },
                            singleLine = true,
                            modifier = Modifier.weight(2f)
                        )
                        OutlinedTextField(
                            value = if (item.unitPrice == 0.0) "" else item.unitPrice.toString(),
                            onValueChange = { serviceItems[idx] = item.copy(unitPrice = it.toDoubleOrNull() ?: 0.0) },
                            label = { Text("Price") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        if (serviceItems.size > 1) {
                            IconButton(onClick = { serviceItems.removeAt(idx) }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove")
                            }
                        }
                    }
                }

                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Spare Parts", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                if (spareParts.isNotEmpty()) {
                    DropdownSelector(
                        label = "Add Part from Inventory",
                        selectedText = "",
                        options = spareParts,
                        optionLabel = { "${it.name} — ${formatETB(it.price)} (${it.stock} left)" },
                        onSelected = { part ->
                            partItems.add(
                                InvoiceLineItem(
                                    description = part.name,
                                    quantity = 1.0,
                                    unitPrice = part.price,
                                    partNumber = part.id.toString()
                                )
                            )
                        },
                        placeholder = "Pick a spare part..."
                    )
                }
                partItems.forEachIndexed { idx, item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${item.description} (${formatETB(item.unitPrice)})",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { partItems.removeAt(idx) }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remove", modifier = Modifier.size(18.dp))
                        }
                    }
                }

                HorizontalDivider()
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = laborCost,
                        onValueChange = { laborCost = it },
                        label = { Text("Labor (ETB)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = discount,
                        onValueChange = { discount = it },
                        label = { Text("Discount") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = vatRate,
                    onValueChange = { vatRate = it },
                    label = { Text("VAT Rate (%)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Estimated Total: ${formatETB(estimatedTotal)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val jc = selectedJobCard
                    val validServices = serviceItems.filter { it.description.isNotBlank() }
                    when {
                        jc == null -> errorText = "Select an eligible job card"
                        validServices.isEmpty() -> errorText = "Add at least one service line"
                        else -> onCreate(
                            jc.id,
                            validServices,
                            partItems.toList(),
                            laborCost.toDoubleOrNull() ?: 0.0,
                            discount.toDoubleOrNull() ?: 0.0,
                            vatRate.toDoubleOrNull() ?: 15.0,
                            paymentMethod
                        )
                    }
                },
                modifier = Modifier.testTag("save_invoice_button")
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun RecordPaymentDialog(
    invoice: InvoiceEntity,
    remainingBalance: Double,
    onDismiss: () -> Unit,
    onRecord: (amount: Double, method: String) -> Unit
) {
    var amountText by remember { mutableStateOf("%.2f".format(remainingBalance)) }
    var method by remember { mutableStateOf(invoice.paymentMethod) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Payment — INV-${invoice.id}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Remaining Balance: ${formatETB(remainingBalance)}", style = MaterialTheme.typography.bodyMedium)
                if (errorText != null) {
                    Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Amount (ETB) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                DropdownSelector(
                    label = "Payment Method",
                    selectedText = method,
                    options = GarageOptions.PAYMENT_METHODS,
                    optionLabel = { it },
                    onSelected = { method = it }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    if (amt <= 0.0) errorText = "Enter a valid positive amount"
                    else onRecord(amt, method)
                },
                modifier = Modifier.testTag("confirm_payment_button")
            ) {
                Text("Record Payment")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun InvoicePreviewDialog(
    invoice: InvoiceEntity,
    services: List<InvoiceLineItem>,
    parts: List<InvoiceLineItem>,
    payments: List<PaymentRecord>,
    companyName: String,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("INV-${invoice.id} Preview") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(companyName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Created: ${formatDateTime(invoice.createdAt)}", style = MaterialTheme.typography.bodySmall)
                HorizontalDivider()
                Text("Line Items", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                (services + parts).forEach { item ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${item.description} x${item.quantity}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Text(formatETB(item.quantity * item.unitPrice), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                    }
                }
                HorizontalDivider()
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Labor Cost", style = MaterialTheme.typography.bodySmall)
                    Text(formatETB(invoice.laborCost), style = MaterialTheme.typography.bodySmall)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Discount", style = MaterialTheme.typography.bodySmall)
                    Text("-${formatETB(invoice.discount)}", style = MaterialTheme.typography.bodySmall)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("VAT", style = MaterialTheme.typography.bodySmall)
                    Text("${invoice.vatRate}%", style = MaterialTheme.typography.bodySmall)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(formatETB(invoice.totalAmount), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Paid", style = MaterialTheme.typography.bodySmall)
                    Text(formatETB(invoice.paidAmount), style = MaterialTheme.typography.bodySmall)
                }
                if (payments.isNotEmpty()) {
                    HorizontalDivider()
                    Text("Receipts", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    payments.forEach { p ->
                        Text(
                            "${p.receiptNumber}: ${formatETB(p.amount)} (${p.paymentMethod})",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
