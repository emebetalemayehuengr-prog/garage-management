package com.garagems.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.garagems.app.R
import com.garagems.app.data.local.UserEntity
import com.garagems.app.data.model.UserRole
import com.garagems.app.ui.components.ConfirmDeleteDialog
import com.garagems.app.ui.components.DropdownSelector
import com.garagems.app.ui.components.EmptyStateCard
import com.garagems.app.ui.components.StatusPill
import com.garagems.app.ui.theme.BlueContainer
import com.garagems.app.ui.theme.BluePrimary
import com.garagems.app.ui.theme.Emerald100
import com.garagems.app.ui.theme.Emerald600
import com.garagems.app.ui.theme.Rose100
import com.garagems.app.ui.theme.Rose600
import com.garagems.app.ui.theme.Violet100
import com.garagems.app.ui.theme.Violet600
import com.garagems.app.viewmodel.GarageViewModel

@Composable
fun UserManagementScreen(
    viewModel: GarageViewModel,
    currentUser: UserEntity
) {
    val allUsers by viewModel.users.collectAsStateWithLifecycle()
    val isAdmin = currentUser.role == UserRole.ADMIN
    val isOwner = currentUser.role == UserRole.OWNER

    val visibleUsers = remember(allUsers, currentUser) {
        when {
            isAdmin -> allUsers.filter { it.role in setOf(UserRole.OWNER, UserRole.FINANCE, UserRole.INVENTORY_MANAGER) }
            isOwner -> allUsers.filter { it.role in setOf(UserRole.MECHANIC, UserRole.FINANCE, UserRole.INVENTORY_MANAGER) }
            else -> emptyList()
        }
    }

    var showFormDialog by remember { mutableStateOf(false) }
    var editingUser by remember { mutableStateOf<UserEntity?>(null) }
    var deletingUser by remember { mutableStateOf<UserEntity?>(null) }

    Scaffold(
        floatingActionButton = {
            if (isAdmin || isOwner) {
                ExtendedFloatingActionButton(
                    onClick = {
                        editingUser = null
                        showFormDialog = true
                    },
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text("Add User") },
                    modifier = Modifier.testTag("add_user_fab")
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
            if (visibleUsers.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.ManageAccounts,
                        title = "No managed accounts yet",
                        subtitle = if (isAdmin) "Create garage owner accounts here." else "Create staff accounts for mechanics, finance, or inventory."
                    )
                }
            } else {
                items(visibleUsers, key = { it.id }) { user ->
                    val isDisabled = user.status == "disabled"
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
                                    Text(user.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text("@${user.username}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusPill(
                                        text = UserRole.displayLabel(user.role),
                                        containerColor = if (user.role == UserRole.OWNER) Violet100 else BlueContainer,
                                        contentColor = if (user.role == UserRole.OWNER) Violet600 else BluePrimary
                                    )
                                    StatusPill(
                                        text = if (isDisabled) "Disabled" else "Active",
                                        containerColor = if (isDisabled) Rose100 else Emerald100,
                                        contentColor = if (isDisabled) Rose600 else Emerald600
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(onClick = { viewModel.toggleUserStatus(user) }) {
                                    Text(if (isDisabled) "Enable" else "Disable")
                                }
                                IconButton(onClick = {
                                    editingUser = user
                                    showFormDialog = true
                                }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.cd_edit), tint = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(onClick = { deletingUser = user }) {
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
        val creatableRoles = if (isAdmin) {
            listOf(UserRole.OWNER)
        } else {
            listOf(UserRole.MECHANIC, UserRole.FINANCE, UserRole.INVENTORY_MANAGER)
        }
        UserFormDialog(
            initial = editingUser,
            allowedRoles = creatableRoles,
            onDismiss = { showFormDialog = false },
            onSubmit = { name, username, password, role, onError ->
                val current = editingUser
                if (current != null) {
                    viewModel.updateUser(current, name, username, password.ifBlank { null }) { err ->
                        onError(err)
                    }
                    showFormDialog = false
                } else {
                    viewModel.createUser(name, username, password, role) { err ->
                        onError(err)
                    }
                    showFormDialog = false
                }
            }
        )
    }

    deletingUser?.let { target ->
        ConfirmDeleteDialog(
            title = "Delete Account",
            message = "Delete user account ${target.name} (@${target.username})?",
            onConfirm = {
                viewModel.deleteUser(target)
                deletingUser = null
            },
            onDismiss = { deletingUser = null }
        )
    }
}

@Composable
private fun UserFormDialog(
    initial: UserEntity?,
    allowedRoles: List<String>,
    onDismiss: () -> Unit,
    onSubmit: (name: String, username: String, password: String, role: String, onError: (String) -> Unit) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var username by remember { mutableStateOf(initial?.username ?: "") }
    var password by remember { mutableStateOf("") }
    var role by remember { mutableStateOf(initial?.role ?: allowedRoles.first()) }
    var showPassword by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial != null) "Edit User Account" else "Add New User") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (errorText != null) {
                    Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Username *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(if (initial != null) "New Password (optional)" else "Password (min 6 chars) *") },
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = stringResource(R.string.cd_toggle_password)
                            )
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (initial == null) {
                    DropdownSelector(
                        label = "Role *",
                        selectedText = UserRole.displayLabel(role),
                        options = allowedRoles,
                        optionLabel = { UserRole.displayLabel(it) },
                        onSelected = { role = it }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        name.isBlank() -> errorText = "Full name is required"
                        username.trim().length < 3 -> errorText = "Username must be at least 3 characters"
                        initial == null && password.length < 6 -> errorText = "Password must be at least 6 characters"
                        initial != null && password.isNotEmpty() && password.length < 6 -> errorText = "New password must be at least 6 characters"
                        else -> onSubmit(name.trim(), username.trim(), password, role) { err -> errorText = err }
                    }
                },
                modifier = Modifier.testTag("save_user_button")
            ) {
                Text(if (initial != null) "Update" else "Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
