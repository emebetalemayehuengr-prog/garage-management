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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.garagems.app.data.model.JobCardStatus
import com.garagems.app.ui.theme.BlueDark
import com.garagems.app.ui.theme.BluePrimary
import com.garagems.app.ui.theme.Emerald600
import com.garagems.app.ui.theme.Orange600
import com.garagems.app.ui.theme.Violet600
import com.garagems.app.util.DocumentHelper
import com.garagems.app.util.formatETB
import com.garagems.app.viewmodel.GarageViewModel
import kotlin.math.max

@Composable
fun ReportsScreen(
    viewModel: GarageViewModel
) {
    val context = LocalContext.current
    val invoices by viewModel.invoices.collectAsStateWithLifecycle()
    val customers by viewModel.customers.collectAsStateWithLifecycle()
    val vehicles by viewModel.vehicles.collectAsStateWithLifecycle()
    val jobCards by viewModel.jobCards.collectAsStateWithLifecycle()
    val spareParts by viewModel.spareParts.collectAsStateWithLifecycle()

    val totalRevenue = invoices.sumOf { it.paidAmount }
    val pendingPayments = invoices.sumOf { max(0.0, it.totalAmount - it.paidAmount) }
    val activeJobs = jobCards.count { it.status != JobCardStatus.DELIVERED }
    val completedJobs = jobCards.count { it.status == JobCardStatus.DELIVERED }
    val lowStockItems = spareParts.count { it.stock < 10 }
    val inventoryValue = spareParts.sumOf { it.stock * it.price }
    val avgVehicles = if (customers.isNotEmpty()) "%.1f".format(vehicles.size.toDouble() / customers.size) else "0.0"

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Business Analytics", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Live summary across operations", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(
                    onClick = {
                        val html = DocumentHelper.buildReportsHtml(
                            totalRevenue = totalRevenue,
                            pendingPayments = pendingPayments,
                            customerCount = customers.size,
                            vehicleCount = vehicles.size,
                            activeJobs = activeJobs,
                            completedJobs = completedJobs,
                            totalJobs = jobCards.size,
                            partsCount = spareParts.size,
                            lowStockCount = lowStockItems,
                            inventoryValue = inventoryValue,
                            invoiceCount = invoices.size
                        )
                        DocumentHelper.printHtml(context, "GarageMS_Report", html)
                    },
                    modifier = Modifier.testTag("print_reports_button")
                ) {
                    Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Print")
                }
            }
        }

        // Gradient Summary Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GradientSummaryCard(
                        title = "Total Revenue",
                        value = formatETB(totalRevenue),
                        icon = Icons.Rounded.AttachMoney,
                        colors = listOf(Color(0xFF10B981), Emerald600),
                        modifier = Modifier.weight(1f)
                    )
                    GradientSummaryCard(
                        title = "Customers",
                        value = customers.size.toString(),
                        icon = Icons.Rounded.People,
                        colors = listOf(BluePrimary, BlueDark),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GradientSummaryCard(
                        title = "Active Jobs",
                        value = activeJobs.toString(),
                        icon = Icons.Rounded.DirectionsCar,
                        colors = listOf(Color(0xFF8B5CF6), Violet600),
                        modifier = Modifier.weight(1f)
                    )
                    GradientSummaryCard(
                        title = "Pending Dues",
                        value = formatETB(pendingPayments),
                        icon = Icons.Rounded.TrendingUp,
                        colors = listOf(Color(0xFFF97316), Orange600),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Breakdown sections
        item {
            ReportBreakdownCard(
                title = "Vehicle Statistics",
                icon = Icons.Rounded.DirectionsCar,
                iconTint = BluePrimary,
                rows = listOf(
                    "Total Vehicles" to vehicles.size.toString(),
                    "Total Customers" to customers.size.toString(),
                    "Avg Vehicles / Customer" to avgVehicles
                )
            )
        }
        item {
            ReportBreakdownCard(
                title = "Inventory Status",
                icon = Icons.Rounded.Inventory2,
                iconTint = Orange600,
                rows = listOf(
                    "Total Parts" to spareParts.size.toString(),
                    "Low Stock Items (<10)" to lowStockItems.toString(),
                    "Total Inventory Value" to formatETB(inventoryValue)
                )
            )
        }
        item {
            ReportBreakdownCard(
                title = "Job Card Summary",
                icon = Icons.Rounded.BarChart,
                iconTint = Violet600,
                rows = listOf(
                    "Total Job Cards" to jobCards.size.toString(),
                    "Active Jobs" to activeJobs.toString(),
                    "Delivered Jobs" to completedJobs.toString()
                )
            )
        }
        item {
            ReportBreakdownCard(
                title = "Financial Summary",
                icon = Icons.Rounded.AttachMoney,
                iconTint = Emerald600,
                rows = listOf(
                    "Total Revenue Collected" to formatETB(totalRevenue),
                    "Pending Payments" to formatETB(pendingPayments),
                    "Total Invoices Issued" to invoices.size.toString()
                )
            )
        }
    }
}

@Composable
private fun GradientSummaryCard(
    title: String,
    value: String,
    icon: ImageVector,
    colors: List<Color>,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = Color.Transparent,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(colors))
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(title, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.85f))
                    Icon(icon, contentDescription = null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(20.dp))
                }
                Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

@Composable
private fun ReportBreakdownCard(
    title: String,
    icon: ImageVector,
    iconTint: Color,
    rows: List<Pair<String, String>>
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            rows.forEach { (label, value) ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
