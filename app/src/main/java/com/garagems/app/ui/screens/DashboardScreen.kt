package com.garagems.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.WorkHistory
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.garagems.app.data.local.UserEntity
import com.garagems.app.data.model.JobCardStatus
import com.garagems.app.data.model.UserRole
import com.garagems.app.ui.components.EmptyStateCard
import com.garagems.app.ui.components.KpiCard
import com.garagems.app.ui.components.StatusPill
import com.garagems.app.ui.components.jobCardStatusColors
import com.garagems.app.ui.navigation.NavDestination
import com.garagems.app.ui.theme.BlueContainer
import com.garagems.app.ui.theme.BluePrimary
import com.garagems.app.ui.theme.Cyan100
import com.garagems.app.ui.theme.Cyan600
import com.garagems.app.ui.theme.Emerald100
import com.garagems.app.ui.theme.Emerald600
import com.garagems.app.ui.theme.Orange100
import com.garagems.app.ui.theme.Orange600
import com.garagems.app.ui.theme.Rose100
import com.garagems.app.ui.theme.Rose600
import com.garagems.app.ui.theme.Slate800
import com.garagems.app.ui.theme.Slate900
import com.garagems.app.ui.theme.Violet100
import com.garagems.app.ui.theme.Violet600
import com.garagems.app.util.formatETB
import com.garagems.app.viewmodel.GarageViewModel

private data class DashboardStat(
    val title: String,
    val value: String,
    val icon: ImageVector,
    val bg: Color,
    val tint: Color,
    val roles: Set<String>,
    val destination: NavDestination
)

@Composable
fun DashboardScreen(
    viewModel: GarageViewModel,
    currentUser: UserEntity,
    onNavigate: (NavDestination) -> Unit
) {
    val customers by viewModel.customers.collectAsStateWithLifecycle()
    val vehicles by viewModel.vehicles.collectAsStateWithLifecycle()
    val jobCards by viewModel.jobCards.collectAsStateWithLifecycle()
    val mechanics by viewModel.mechanics.collectAsStateWithLifecycle()
    val spareParts by viewModel.spareParts.collectAsStateWithLifecycle()
    val invoices by viewModel.invoices.collectAsStateWithLifecycle()

    val activeJobs = jobCards.count { it.status != JobCardStatus.DELIVERED }
    val availableMechanics = mechanics.count { it.status == "available" }
    val lowStockItems = spareParts.count { it.stock < 10 }
    val totalRevenue = invoices.sumOf { it.paidAmount }

    val stats = listOf(
        DashboardStat(
            "Total Customers", customers.size.toString(), Icons.Rounded.People,
            BlueContainer, BluePrimary, setOf(UserRole.OWNER, UserRole.ADMIN, UserRole.MECHANIC, UserRole.FINANCE),
            NavDestination.CUSTOMERS
        ),
        DashboardStat(
            "Total Vehicles", vehicles.size.toString(), Icons.Rounded.DirectionsCar,
            Emerald100, Emerald600, setOf(UserRole.OWNER, UserRole.ADMIN, UserRole.MECHANIC, UserRole.FINANCE),
            NavDestination.VEHICLES
        ),
        DashboardStat(
            "Active Job Cards", activeJobs.toString(), Icons.Rounded.WorkHistory,
            Violet100, Violet600, setOf(UserRole.OWNER, UserRole.ADMIN, UserRole.MECHANIC, UserRole.FINANCE),
            NavDestination.JOB_CARDS
        ),
        DashboardStat(
            "Avail. Mechanics", availableMechanics.toString(), Icons.Rounded.Build,
            Orange100, Orange600, setOf(UserRole.OWNER, UserRole.ADMIN, UserRole.MECHANIC, UserRole.FINANCE),
            NavDestination.MECHANICS
        ),
        DashboardStat(
            "Low Stock Parts", lowStockItems.toString(), Icons.Rounded.Inventory2,
            Rose100, Rose600, setOf(UserRole.OWNER, UserRole.ADMIN, UserRole.FINANCE, UserRole.INVENTORY_MANAGER),
            NavDestination.INVENTORY
        ),
        DashboardStat(
            "Total Revenue", formatETB(totalRevenue), Icons.Rounded.AttachMoney,
            Cyan100, Cyan600, setOf(UserRole.OWNER, UserRole.ADMIN, UserRole.FINANCE),
            NavDestination.BILLING
        )
    ).filter { currentUser.role in it.roles }

    val recentJobCards = jobCards.take(5)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dashboard_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Welcome Banner
        item {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = Color.Transparent,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(Slate900, Slate800, Slate900)))
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Speed,
                                contentDescription = null,
                                tint = Color(0xFF60A5FA),
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Dashboard Overview",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Welcome back, ${currentUser.name}! Here's what's happening in your garage today.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }

        // KPI Grid (2 columns)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                stats.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { stat ->
                            KpiCard(
                                title = stat.title,
                                value = stat.value,
                                icon = stat.icon,
                                accentBg = stat.bg,
                                accentTint = stat.tint,
                                modifier = Modifier.weight(1f),
                                onClick = { onNavigate(stat.destination) }
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Quick Actions
        item {
            Text(
                text = "Quick Actions",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(10.dp))
            val actions = buildList {
                if (currentUser.role == UserRole.OWNER || currentUser.role == UserRole.ADMIN) {
                    add(Triple("Customers", Icons.Rounded.People, NavDestination.CUSTOMERS))
                }
                if (currentUser.role in setOf(UserRole.OWNER, UserRole.ADMIN, UserRole.MECHANIC)) {
                    add(Triple("Vehicles", Icons.Rounded.DirectionsCar, NavDestination.VEHICLES))
                    add(Triple("Job Cards", Icons.Rounded.WorkHistory, NavDestination.JOB_CARDS))
                }
                if (currentUser.role == UserRole.MECHANIC) {
                    add(Triple("Appointments", Icons.Rounded.CalendarMonth, NavDestination.APPOINTMENTS))
                } else if (currentUser.role in setOf(UserRole.OWNER, UserRole.ADMIN, UserRole.FINANCE, UserRole.INVENTORY_MANAGER)) {
                    add(Triple("Inventory", Icons.Rounded.Inventory2, NavDestination.INVENTORY))
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                actions.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { (title, icon, dest) ->
                            QuickActionTile(
                                title = title,
                                icon = icon,
                                onClick = { onNavigate(dest) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("quick_action_${dest.route}")
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        // Recent Job Cards
        item {
            Text(
                text = "Recent Job Cards",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(10.dp))
            if (recentJobCards.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Rounded.WorkHistory,
                    title = "No job cards yet",
                    subtitle = "Create your first job card to track repairs."
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    recentJobCards.forEach { jc ->
                        val (bg, fg) = jobCardStatusColors(jc.status)
                        val vehicle = vehicles.find { it.id == jc.vehicleId }
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onNavigate(NavDestination.JOB_CARDS) },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            shape = MaterialTheme.shapes.large
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Job #${jc.id}" + (vehicle?.let { " • ${it.plateNumber}" } ?: ""),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = jc.problemDescription,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                StatusPill(
                                    text = JobCardStatus.displayLabel(jc.status),
                                    containerColor = bg,
                                    contentColor = fg
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = MaterialTheme.shapes.large
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
