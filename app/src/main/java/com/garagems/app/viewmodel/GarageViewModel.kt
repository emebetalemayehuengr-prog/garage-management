package com.garagems.app.viewmodel

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.garagems.app.data.local.AppNotificationEntity
import com.garagems.app.data.local.AppointmentEntity
import com.garagems.app.data.local.CompanyProfileEntity
import com.garagems.app.data.local.CustomerEntity
import com.garagems.app.data.local.InvoiceEntity
import com.garagems.app.data.local.JobCardEntity
import com.garagems.app.data.local.MechanicEntity
import com.garagems.app.data.local.SparePartEntity
import com.garagems.app.data.local.UserEntity
import com.garagems.app.data.local.VehicleEntity
import com.garagems.app.data.model.InvoiceLineItem
import com.garagems.app.data.model.PaymentRecord
import com.garagems.app.data.remote.SyncStatusState
import com.garagems.app.data.repository.GarageRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class GarageViewModel(
    private val repository: GarageRepository,
    private val dataStore: DataStore<Preferences>
) : ViewModel() {

    private val darkModeKey = booleanPreferencesKey("dark_mode")
    private var autoSyncJob: Job? = null

    val darkMode: StateFlow<Boolean> = dataStore.data
        .map { prefs -> prefs[darkModeKey] ?: false }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val syncState: StateFlow<SyncStatusState> = repository.syncState
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SyncStatusState())

    private val _currentUser = MutableStateFlow<UserEntity?>(null)
    val currentUser: StateFlow<UserEntity?> = _currentUser.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _isAuthLoading = MutableStateFlow(false)
    val isAuthLoading: StateFlow<Boolean> = _isAuthLoading.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    val users: StateFlow<List<UserEntity>> = repository.users
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customers: StateFlow<List<CustomerEntity>> = repository.customers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val vehicles: StateFlow<List<VehicleEntity>> = repository.vehicles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val mechanics: StateFlow<List<MechanicEntity>> = repository.mechanics
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val jobCards: StateFlow<List<JobCardEntity>> = repository.jobCards
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val spareParts: StateFlow<List<SparePartEntity>> = repository.spareParts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val invoices: StateFlow<List<InvoiceEntity>> = repository.invoices
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val appointments: StateFlow<List<AppointmentEntity>> = repository.appointments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notifications: StateFlow<List<AppNotificationEntity>> = repository.notifications
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val companyProfile: StateFlow<CompanyProfileEntity?> = repository.companyProfile
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    init {
        viewModelScope.launch { repository.ensureSeeded() }
    }

    private fun startAutoSyncLoop() {
        autoSyncJob?.cancel()
        autoSyncJob = viewModelScope.launch {
            while (isActive) {
                delay(20_000L)
                val state = syncState.value
                if (_currentUser.value != null && state.isAuthenticatedRemote && state.autoSyncEnabled && !state.isSyncing) {
                    repository.syncNow()
                }
            }
        }
    }

    private fun stopAutoSyncLoop() {
        autoSyncJob?.cancel()
        autoSyncJob = null
    }

    fun toggleDarkMode() {
        viewModelScope.launch {
            dataStore.edit { prefs -> prefs[darkModeKey] = !(prefs[darkModeKey] ?: false) }
        }
    }

    fun clearAuthError() {
        _authError.value = null
    }

    fun connectWebappServer(rawUrl: String, onResult: (Result<String>) -> Unit = {}) {
        viewModelScope.launch {
            val result = repository.testAndSaveServerUrl(rawUrl)
            result.onSuccess { cleanUrl ->
                notify("Connected to webapp: $cleanUrl")
                if (_currentUser.value != null && syncState.value.isAuthenticatedRemote) {
                    repository.syncNow()
                }
            }.onFailure { err ->
                notify(err.message ?: "Could not connect to webapp")
            }
            onResult(result)
        }
    }

    fun disconnectWebappServer() {
        viewModelScope.launch {
            stopAutoSyncLoop()
            repository.disconnectServer()
            notify("Switched to local offline mode")
        }
    }

    fun setAutoSyncEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAutoSyncEnabled(enabled)
        }
    }

    fun syncNow(silent: Boolean = false) {
        viewModelScope.launch {
            val result = repository.syncNow()
            if (!silent) {
                result.onSuccess { notify("Synced with webapp database") }
                    .onFailure { notify(it.message ?: "Sync failed") }
            }
        }
    }

    fun login(username: String, password: String) {
        viewModelScope.launch {
            _isAuthLoading.value = true
            _authError.value = null
            repository.ensureSeeded()
            repository.login(username, password)
                .onSuccess { user ->
                    _currentUser.value = user
                    startAutoSyncLoop()
                }
                .onFailure { _authError.value = it.message ?: "Login failed" }
            _isAuthLoading.value = false
        }
    }

    fun logout() {
        stopAutoSyncLoop()
        viewModelScope.launch { repository.clearSessionToken() }
        _currentUser.value = null
        _authError.value = null
    }

    fun notify(message: String) {
        _toastMessage.tryEmit(message)
    }

    fun addCustomer(name: String, phone: String, email: String, address: String) = viewModelScope.launch {
        repository.addCustomer(name, phone, email, address)
        notify("Customer added")
    }

    fun updateCustomer(customer: CustomerEntity) = viewModelScope.launch {
        repository.updateCustomer(customer)
        notify("Customer updated")
    }

    fun deleteCustomer(id: Long) = viewModelScope.launch {
        repository.deleteCustomer(id)
        notify("Customer deleted")
    }

    fun addVehicle(vehicle: VehicleEntity) = viewModelScope.launch {
        repository.addVehicle(vehicle)
        notify("Vehicle registered")
    }

    fun updateVehicle(vehicle: VehicleEntity) = viewModelScope.launch {
        repository.updateVehicle(vehicle)
        notify("Vehicle updated")
    }

    fun deleteVehicle(id: Long) = viewModelScope.launch {
        repository.deleteVehicle(id)
        notify("Vehicle deleted")
    }

    fun addMechanic(name: String, specialization: String, status: String, photoUri: String) = viewModelScope.launch {
        repository.addMechanic(name, specialization, status, photoUri)
        notify("Mechanic added")
    }

    fun updateMechanic(mechanic: MechanicEntity) = viewModelScope.launch {
        repository.updateMechanic(mechanic)
        notify("Mechanic updated")
    }

    fun createJobCard(vehicleId: Long, description: String, priority: String) = viewModelScope.launch {
        repository.createJobCard(vehicleId, description, priority)
        notify("Job card created")
    }

    fun assignMechanic(jobCardId: Long, mechanicId: Long) = viewModelScope.launch {
        repository.assignMechanic(jobCardId, mechanicId)
        notify("Mechanic assigned")
    }

    fun updateJobCardStatus(jobCardId: Long, newStatus: String) = viewModelScope.launch {
        repository.updateJobCardStatus(jobCardId, newStatus)
        notify("Job card updated to ${newStatus.replace("_", " ")}")
    }

    fun addSparePart(part: SparePartEntity) = viewModelScope.launch {
        repository.addSparePart(part)
        notify("Spare part added")
    }

    fun updateSparePart(part: SparePartEntity) = viewModelScope.launch {
        repository.updateSparePart(part)
        notify("Spare part updated")
    }

    fun deleteSparePart(id: Long) = viewModelScope.launch {
        repository.deleteSparePart(id)
        notify("Spare part deleted")
    }

    fun adjustSparePartStock(id: Long, delta: Int) = viewModelScope.launch {
        repository.adjustSparePartStock(id, delta)
    }

    fun decodeLineItems(rawJson: String): List<InvoiceLineItem> = repository.decodeLineItems(rawJson)
    fun decodePayments(rawJson: String): List<PaymentRecord> = repository.decodePayments(rawJson)

    fun createInvoice(
        jobCardId: Long,
        serviceItems: List<InvoiceLineItem>,
        partItems: List<InvoiceLineItem>,
        laborCost: Double,
        discount: Double,
        vatRate: Double,
        paymentMethod: String
    ) = viewModelScope.launch {
        repository.createInvoice(jobCardId, serviceItems, partItems, laborCost, discount, vatRate, paymentMethod)
        notify("Invoice created")
    }

    fun recordPayment(invoiceId: Long, amount: Double, paymentMethod: String) = viewModelScope.launch {
        repository.recordPayment(invoiceId, amount, paymentMethod)
            .onSuccess { notify("Payment recorded (${it.receiptNumber})") }
            .onFailure { notify(it.message ?: "Unable to record payment") }
    }

    fun registerInvoicePrint(invoiceId: Long, onReady: (Boolean) -> Unit) = viewModelScope.launch {
        onReady(repository.incrementInvoicePrintCount(invoiceId))
    }

    fun registerReceiptPrint(invoiceId: Long, paymentId: String, onReady: (Boolean) -> Unit) = viewModelScope.launch {
        onReady(repository.incrementReceiptPrintCount(invoiceId, paymentId))
    }

    fun addAppointment(customerId: Long, vehicleId: Long, date: String, time: String, serviceType: String) =
        viewModelScope.launch {
            repository.addAppointment(customerId, vehicleId, date, time, serviceType)
            notify("Appointment booked")
        }

    fun deleteAppointment(id: Long) = viewModelScope.launch {
        repository.deleteAppointment(id)
        notify("Appointment cancelled")
    }

    fun markNotificationRead(id: Long) = viewModelScope.launch { repository.markNotificationRead(id) }
    fun markAllNotificationsRead() = viewModelScope.launch { repository.markAllNotificationsRead() }

    fun saveCompanyProfile(profile: CompanyProfileEntity) = viewModelScope.launch {
        repository.saveCompanyProfile(profile)
        notify("Company profile saved")
    }

    fun createUser(name: String, username: String, password: String, role: String, onError: (String) -> Unit) =
        viewModelScope.launch {
            val actor = _currentUser.value ?: return@launch
            repository.createUser(actor, name, username, password, role)
                .onSuccess { notify("User account created") }
                .onFailure { onError(it.message ?: "Failed to create user") }
        }

    fun updateUser(target: UserEntity, name: String, username: String, newPassword: String?, onError: (String) -> Unit) =
        viewModelScope.launch {
            repository.updateUser(target, name, username, newPassword)
                .onSuccess { notify("User updated") }
                .onFailure { onError(it.message ?: "Failed to update user") }
        }

    fun toggleUserStatus(user: UserEntity) = viewModelScope.launch {
        repository.toggleUserStatus(user)
        notify(if (user.status == "disabled") "Account enabled" else "Account disabled")
    }

    fun deleteUser(user: UserEntity) = viewModelScope.launch {
        repository.deleteUser(user)
            .onSuccess { notify("User deleted") }
            .onFailure { notify(it.message ?: "Cannot delete user") }
    }

    class Factory(
        private val repository: GarageRepository,
        private val dataStore: DataStore<Preferences>
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return GarageViewModel(repository, dataStore) as T
        }
    }
}
