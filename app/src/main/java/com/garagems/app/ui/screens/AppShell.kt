package com.garagems.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.garagems.app.R
import com.garagems.app.data.local.UserEntity
import com.garagems.app.data.model.UserRole
import com.garagems.app.ui.components.WebappSyncSheetContent
import com.garagems.app.ui.navigation.NavDestination
import com.garagems.app.ui.theme.BlueDark
import com.garagems.app.ui.theme.BlueDeep
import com.garagems.app.ui.theme.BluePrimary
import com.garagems.app.ui.theme.Emerald600
import com.garagems.app.util.formatDateTime
import com.garagems.app.viewmodel.GarageViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppShell(
    viewModel: GarageViewModel,
    currentUser: UserEntity,
    widthSizeClass: WindowWidthSizeClass,
    darkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    onLogout: () -> Unit
) {
    val allowedDestinations = remember(currentUser.role) { NavDestination.forRole(currentUser.role) }
    val bottomBarDestinations = remember(currentUser.role) { NavDestination.bottomBarItemsForRole(currentUser.role) }
    var currentDestination by remember(currentUser.id) {
        mutableStateOf(allowedDestinations.firstOrNull() ?: NavDestination.DASHBOARD)
    }

    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    val unreadCount = remember(notifications) { notifications.count { !it.read } }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showSyncSheet by remember { mutableStateOf(false) }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Return to primary destination on back press from secondary screens
    val homeDest = allowedDestinations.firstOrNull() ?: NavDestination.DASHBOARD
    BackHandler(enabled = currentDestination != homeDest) {
        currentDestination = homeDest
    }

    val isCompact = widthSizeClass == WindowWidthSizeClass.Compact

    fun navigateTo(dest: NavDestination) {
        if (dest in allowedDestinations) {
            currentDestination = dest
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = isCompact,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = BlueDark,
                drawerContentColor = Color.White,
                modifier = Modifier.width(292.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .background(Brush.verticalGradient(listOf(BlueDeep, BlueDark)))
                        .statusBarsPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(BluePrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DirectionsCar,
                                contentDescription = stringResource(R.string.cd_app_logo),
                                tint = Color.White
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "GarageMS",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "${currentUser.name} • ${UserRole.displayLabel(currentUser.role)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.75f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
                    Spacer(Modifier.height(12.dp))

                    allowedDestinations.forEach { dest ->
                        val selected = dest == currentDestination
                        NavigationDrawerItem(
                            label = { Text(dest.label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                            selected = selected,
                            onClick = {
                                navigateTo(dest)
                                scope.launch { drawerState.close() }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = null
                                )
                            },
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = BluePrimary,
                                unselectedContainerColor = Color.Transparent,
                                selectedIconColor = Color.White,
                                unselectedIconColor = Color.White.copy(alpha = 0.78f),
                                selectedTextColor = Color.White,
                                unselectedTextColor = Color.White.copy(alpha = 0.85f)
                            ),
                            modifier = Modifier
                                .padding(vertical = 2.dp)
                                .testTag("drawer_nav_${dest.route}")
                        )
                    }

                    Spacer(Modifier.weight(1f, fill = true))
                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = if (syncState.isAuthenticatedRemote) {
                            "Synced with Webapp • v1.0.0"
                        } else {
                            "Local Offline Mode • v1.0.0"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.65f),
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }
        }
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            if (!isCompact) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    Spacer(Modifier.height(8.dp))
                    IconButton(
                        onClick = { scope.launch { drawerState.open() } },
                        modifier = Modifier.testTag("rail_menu_button")
                    ) {
                        Icon(Icons.Rounded.Menu, contentDescription = stringResource(R.string.cd_open_menu))
                    }
                    Spacer(Modifier.height(8.dp))
                    allowedDestinations.take(7).forEach { dest ->
                        val selected = dest == currentDestination
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTo(dest) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = dest.label
                                )
                            },
                            label = { Text(dest.label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                    }
                }
            }

            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        title = {
                            Column {
                                Text(
                                    text = currentDestination.label,
                                    style = MaterialTheme.typography.titleLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${currentUser.name} (${UserRole.displayLabel(currentUser.role)})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        navigationIcon = {
                            if (isCompact) {
                                IconButton(
                                    onClick = { scope.launch { drawerState.open() } },
                                    modifier = Modifier.testTag("top_menu_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Menu,
                                        contentDescription = stringResource(R.string.cd_open_menu)
                                    )
                                }
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { showSyncSheet = true },
                                modifier = Modifier.testTag("top_sync_button")
                            ) {
                                if (syncState.isSyncing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    BadgedBox(
                                        badge = {
                                            if (syncState.pendingCount > 0) {
                                                Badge {
                                                    Text(syncState.pendingCount.toString())
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = when {
                                                syncState.isAuthenticatedRemote && syncState.pendingCount > 0 -> Icons.Rounded.CloudUpload
                                                syncState.isAuthenticatedRemote -> Icons.Rounded.CloudDone
                                                else -> Icons.Rounded.CloudOff
                                            },
                                            contentDescription = stringResource(R.string.cd_sync_status),
                                            tint = if (syncState.isAuthenticatedRemote && syncState.pendingCount == 0) {
                                                Emerald600
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = { showNotificationsSheet = true },
                                modifier = Modifier.testTag("top_notifications_button")
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (unreadCount > 0) {
                                            Badge {
                                                Text(if (unreadCount > 9) "9+" else unreadCount.toString())
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Notifications,
                                        contentDescription = stringResource(R.string.cd_notifications)
                                    )
                                }
                            }
                            IconButton(
                                onClick = onToggleDarkMode,
                                modifier = Modifier.testTag("top_theme_toggle_button")
                            ) {
                                Icon(
                                    imageVector = if (darkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                    contentDescription = stringResource(R.string.cd_toggle_theme)
                                )
                            }
                            IconButton(
                                onClick = onLogout,
                                modifier = Modifier.testTag("top_logout_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = stringResource(R.string.cd_logout),
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    )
                },
                bottomBar = {
                    if (isCompact && bottomBarDestinations.size > 1) {
                        NavigationBar(
                            windowInsets = WindowInsets.navigationBars,
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            bottomBarDestinations.forEach { dest ->
                                val selected = dest == currentDestination
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTo(dest) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = dest.label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.testTag("bottom_nav_${dest.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    when (currentDestination) {
                        NavDestination.DASHBOARD -> DashboardScreen(
                            viewModel = viewModel,
                            currentUser = currentUser,
                            onNavigate = ::navigateTo
                        )
                        NavDestination.CUSTOMERS -> CustomersScreen(
                            viewModel = viewModel,
                            currentUser = currentUser
                        )
                        NavDestination.VEHICLES -> VehiclesScreen(
                            viewModel = viewModel,
                            currentUser = currentUser
                        )
                        NavDestination.JOB_CARDS -> JobCardsScreen(
                            viewModel = viewModel,
                            currentUser = currentUser
                        )
                        NavDestination.MECHANICS -> MechanicsScreen(
                            viewModel = viewModel
                        )
                        NavDestination.INVENTORY -> InventoryScreen(
                            viewModel = viewModel,
                            currentUser = currentUser
                        )
                        NavDestination.BILLING -> BillingScreen(
                            viewModel = viewModel
                        )
                        NavDestination.APPOINTMENTS -> AppointmentsScreen(
                            viewModel = viewModel
                        )
                        NavDestination.REPORTS -> ReportsScreen(
                            viewModel = viewModel
                        )
                        NavDestination.USERS -> UserManagementScreen(
                            viewModel = viewModel,
                            currentUser = currentUser
                        )
                        NavDestination.COMPANY_PROFILE -> CompanyProfileScreen(
                            viewModel = viewModel
                        )
                    }
                }
            }
        }
    }

    if (showNotificationsSheet) {
        ModalBottomSheet(onDismissRequest = { showNotificationsSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Notifications", style = MaterialTheme.typography.titleLarge)
                    if (unreadCount > 0) {
                        TextButton(onClick = { viewModel.markAllNotificationsRead() }) {
                            Text("Mark all read")
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (notifications.isEmpty()) {
                    Text(
                        text = "No notifications yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(notifications, key = { it.id }) { item ->
                            Surface(
                                color = if (item.read) {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                },
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (!item.read) viewModel.markNotificationRead(item.id)
                                    }
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = item.body,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = formatDateTime(item.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSyncSheet) {
        ModalBottomSheet(onDismissRequest = { showSyncSheet = false }) {
            WebappSyncSheetContent(
                syncState = syncState,
                onConnect = viewModel::connectWebappServer,
                onDisconnect = {
                    viewModel.disconnectWebappServer()
                    showSyncSheet = false
                },
                onSyncNow = { viewModel.syncNow(silent = false) },
                onToggleAutoSync = viewModel::setAutoSyncEnabled
            )
        }
    }
}
