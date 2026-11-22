package com.garagems.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.WorkHistory
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.WorkHistory
import androidx.compose.ui.graphics.vector.ImageVector
import com.garagems.app.data.model.UserRole

enum class NavDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val allowedRoles: Set<String>
) {
    DASHBOARD(
        route = "dashboard",
        label = "Dashboard",
        selectedIcon = Icons.Rounded.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard,
        allowedRoles = setOf(UserRole.OWNER, UserRole.ADMIN, UserRole.MECHANIC, UserRole.FINANCE, UserRole.INVENTORY_MANAGER)
    ),
    CUSTOMERS(
        route = "customers",
        label = "Customers",
        selectedIcon = Icons.Rounded.People,
        unselectedIcon = Icons.Outlined.People,
        allowedRoles = setOf(UserRole.OWNER, UserRole.ADMIN)
    ),
    VEHICLES(
        route = "vehicles",
        label = "Vehicles",
        selectedIcon = Icons.Rounded.DirectionsCar,
        unselectedIcon = Icons.Outlined.DirectionsCar,
        allowedRoles = setOf(UserRole.OWNER, UserRole.ADMIN, UserRole.MECHANIC)
    ),
    JOB_CARDS(
        route = "jobcards",
        label = "Job Cards",
        selectedIcon = Icons.Rounded.WorkHistory,
        unselectedIcon = Icons.Outlined.WorkHistory,
        allowedRoles = setOf(UserRole.OWNER, UserRole.ADMIN, UserRole.MECHANIC)
    ),
    MECHANICS(
        route = "mechanics",
        label = "Mechanics",
        selectedIcon = Icons.Rounded.Build,
        unselectedIcon = Icons.Outlined.Build,
        allowedRoles = setOf(UserRole.OWNER, UserRole.ADMIN)
    ),
    INVENTORY(
        route = "inventory",
        label = "Inventory",
        selectedIcon = Icons.Rounded.Inventory2,
        unselectedIcon = Icons.Outlined.Inventory2,
        allowedRoles = setOf(UserRole.OWNER, UserRole.ADMIN, UserRole.FINANCE, UserRole.INVENTORY_MANAGER)
    ),
    BILLING(
        route = "billing",
        label = "Billing",
        selectedIcon = Icons.Rounded.ReceiptLong,
        unselectedIcon = Icons.Outlined.ReceiptLong,
        allowedRoles = setOf(UserRole.OWNER, UserRole.ADMIN, UserRole.FINANCE)
    ),
    APPOINTMENTS(
        route = "appointments",
        label = "Appointments",
        selectedIcon = Icons.Rounded.CalendarMonth,
        unselectedIcon = Icons.Outlined.CalendarMonth,
        allowedRoles = setOf(UserRole.OWNER, UserRole.ADMIN, UserRole.MECHANIC)
    ),
    REPORTS(
        route = "reports",
        label = "Reports",
        selectedIcon = Icons.Rounded.BarChart,
        unselectedIcon = Icons.Outlined.BarChart,
        allowedRoles = setOf(UserRole.OWNER, UserRole.ADMIN)
    ),
    USERS(
        route = "users",
        label = "Users",
        selectedIcon = Icons.Rounded.ManageAccounts,
        unselectedIcon = Icons.Outlined.ManageAccounts,
        allowedRoles = setOf(UserRole.OWNER, UserRole.ADMIN)
    ),
    COMPANY_PROFILE(
        route = "company-profile",
        label = "Company Profile",
        selectedIcon = Icons.Rounded.Business,
        unselectedIcon = Icons.Outlined.Business,
        allowedRoles = setOf(UserRole.OWNER)
    );

    companion object {
        fun forRole(role: String): List<NavDestination> =
            entries.filter { role in it.allowedRoles }

        fun bottomBarItemsForRole(role: String): List<NavDestination> {
            val allowed = forRole(role)
            val priorityOrder = listOf(DASHBOARD, JOB_CARDS, VEHICLES, BILLING, INVENTORY, CUSTOMERS, APPOINTMENTS)
            val selected = priorityOrder.filter { it in allowed }.take(4)
            return if (selected.isNotEmpty()) selected else allowed.take(4)
        }
    }
}
