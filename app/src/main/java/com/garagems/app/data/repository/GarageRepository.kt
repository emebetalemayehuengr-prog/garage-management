package com.garagems.app.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.garagems.app.data.local.AppNotificationEntity
import com.garagems.app.data.local.AppointmentEntity
import com.garagems.app.data.local.CompanyProfileEntity
import com.garagems.app.data.local.CustomerEntity
import com.garagems.app.data.local.GarageDao
import com.garagems.app.data.local.GarageDatabase
import com.garagems.app.data.local.InvoiceEntity
import com.garagems.app.data.local.JobCardEntity
import com.garagems.app.data.local.MechanicEntity
import com.garagems.app.data.local.PendingSyncEntity
import com.garagems.app.data.local.SparePartEntity
import com.garagems.app.data.local.UserEntity
import com.garagems.app.data.local.VehicleEntity
import com.garagems.app.data.model.InvoiceLineItem
import com.garagems.app.data.model.JobCardStatus
import com.garagems.app.data.model.PaymentRecord
import com.garagems.app.data.model.PaymentStatus
import com.garagems.app.data.model.UserRole
import com.garagems.app.data.remote.GarageApiClient
import com.garagems.app.data.remote.PendingMutationPayload
import com.garagems.app.data.remote.SyncStatusState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.math.max

class GarageRepository(
    private val dao: GarageDao,
    private val apiClient: GarageApiClient,
    private val dataStore: DataStore<Preferences>
) {
    private val json = Json { ignoreUnknownKeys = true }

    private val serverUrlKey = stringPreferencesKey("webapp_server_url")
    private val authTokenKey = stringPreferencesKey("webapp_auth_token")
    private val lastSyncAtKey = longPreferencesKey("webapp_last_sync_at")
    private val autoSyncKey = booleanPreferencesKey("webapp_auto_sync")

    private val isSyncingFlow = MutableStateFlow(false)
    private val isTestingFlow = MutableStateFlow(false)
    private val lastErrorFlow = MutableStateFlow<String?>(null)

    val users: Flow<List<UserEntity>> = dao.observeUsers()
    val customers: Flow<List<CustomerEntity>> = dao.observeCustomers()
    val vehicles: Flow<List<VehicleEntity>> = dao.observeVehicles()
    val mechanics: Flow<List<MechanicEntity>> = dao.observeMechanics()
    val jobCards: Flow<List<JobCardEntity>> = dao.observeJobCards()
    val spareParts: Flow<List<SparePartEntity>> = dao.observeSpareParts()
    val invoices: Flow<List<InvoiceEntity>> = dao.observeInvoices()
    val appointments: Flow<List<AppointmentEntity>> = dao.observeAppointments()
    val notifications: Flow<List<AppNotificationEntity>> = dao.observeNotifications()
    val companyProfile: Flow<CompanyProfileEntity?> = dao.observeCompanyProfile()

    val syncState: Flow<SyncStatusState> = combine(
        dataStore.data,
        dao.observePendingSyncCount(),
        isSyncingFlow,
        isTestingFlow,
        lastErrorFlow
    ) { prefs, pendingCount, isSyncing, isTesting, lastError ->
        val url = prefs[serverUrlKey].orEmpty()
        val token = prefs[authTokenKey].orEmpty()
        SyncStatusState(
            serverUrl = url,
            isAuthenticatedRemote = url.isNotBlank() && token.isNotBlank(),
            isSyncing = isSyncing,
            isTestingConnection = isTesting,
            lastSyncAt = prefs[lastSyncAtKey] ?: 0L,
            pendingCount = pendingCount,
            autoSyncEnabled = prefs[autoSyncKey] ?: true,
            lastError = lastError
        )
    }

    private suspend fun getServerUrl(): String = dataStore.data.first()[serverUrlKey].orEmpty()
    private suspend fun getAuthToken(): String = dataStore.data.first()[authTokenKey].orEmpty()

    private suspend fun isRemoteActive(): Boolean {
        val prefs = dataStore.data.first()
        return !prefs[serverUrlKey].isNullOrBlank() && !prefs[authTokenKey].isNullOrBlank()
    }

    suspend fun ensureSeeded() {
        if (getServerUrl().isBlank()) {
            GarageDatabase.seedIfEmpty(dao)
        }
    }

    suspend fun testAndSaveServerUrl(rawUrl: String): Result<String> {
        isTestingFlow.value = true
        lastErrorFlow.value = null
        return try {
            val check = apiClient.checkHealth(rawUrl)
            check.onSuccess { normalizedApiBase ->
                val cleanDisplayUrl = normalizedApiBase.removeSuffix("/api")
                dataStore.edit { prefs ->
                    prefs[serverUrlKey] = cleanDisplayUrl
                }
            }.onFailure { err ->
                lastErrorFlow.value = err.message ?: "Unable to connect"
            }
            check.map { it.removeSuffix("/api") }
        } finally {
            isTestingFlow.value = false
        }
    }

    suspend fun disconnectServer() {
        dataStore.edit { prefs ->
            prefs.remove(serverUrlKey)
            prefs.remove(authTokenKey)
            prefs.remove(lastSyncAtKey)
        }
        dao.clearPendingSync()
        lastErrorFlow.value = null
        GarageDatabase.seedIfEmpty(dao)
    }

    suspend fun setAutoSyncEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[autoSyncKey] = enabled }
    }

    suspend fun clearSessionToken() {
        dataStore.edit { prefs -> prefs.remove(authTokenKey) }
    }

    suspend fun login(username: String, password: String): Result<UserEntity> {
        val serverUrl = getServerUrl()
        if (serverUrl.isNotBlank()) {
            val remote = apiClient.login(serverUrl, username, password)
            return remote.fold(
                onSuccess = { auth ->
                    dataStore.edit { prefs -> prefs[authTokenKey] = auth.token }
                    lastErrorFlow.value = null
                    dao.upsertUsers(listOf(auth.user))
                    // Immediately mirror shared webapp database on login
                    syncNow()
                    Result.success(auth.user)
                },
                onFailure = { err ->
                    lastErrorFlow.value = err.message
                    Result.failure(err)
                }
            )
        }

        // Local demo mode fallback when no webapp backend URL is configured
        GarageDatabase.seedIfEmpty(dao)
        val user = dao.getUserByUsername(username.trim())
            ?: return Result.failure(IllegalArgumentException("Invalid username or password"))
        if (user.status == "disabled") {
            return Result.failure(IllegalStateException("Account is disabled"))
        }
        val hash = GarageDatabase.hashPassword(password)
        if (user.passwordHash != hash) {
            return Result.failure(IllegalArgumentException("Invalid username or password"))
        }
        return Result.success(user)
    }

    suspend fun syncNow(): Result<Unit> {
        val serverUrl = getServerUrl()
        val token = getAuthToken()
        if (serverUrl.isBlank() || token.isBlank()) {
            return Result.failure(IllegalStateException("Connect to the GarageMS webapp and sign in to sync"))
        }
        if (isSyncingFlow.value) return Result.success(Unit)

        isSyncingFlow.value = true
        return try {
            // 1. Flush any locally queued offline changes to the shared webapp DB first
            flushPendingQueue(serverUrl, token)

            // 2. Pull fresh authoritative snapshot from the shared webapp DB
            val snapshotRes = apiClient.fetchSnapshot(serverUrl, token)
            snapshotRes.fold(
                onSuccess = { snap ->
                    snap.users?.let { dao.replaceSyncedUsers(it) }
                    snap.customers?.let { dao.replaceSyncedCustomers(it) }
                    snap.vehicles?.let { dao.replaceSyncedVehicles(it) }
                    snap.mechanics?.let { dao.replaceSyncedMechanics(it) }
                    snap.jobCards?.let { dao.replaceSyncedJobCards(it) }
                    snap.spareParts?.let { dao.replaceSyncedSpareParts(it) }
                    snap.invoices?.let { dao.replaceSyncedInvoices(it) }
                    snap.appointments?.let { dao.replaceSyncedAppointments(it) }
                    snap.companyProfile?.let { dao.upsertCompanyProfile(it) }

                    dataStore.edit { prefs -> prefs[lastSyncAtKey] = System.currentTimeMillis() }
                    lastErrorFlow.value = null
                    Result.success(Unit)
                },
                onFailure = { err ->
                    lastErrorFlow.value = err.message ?: "Sync failed"
                    Result.failure(err)
                }
            )
        } finally {
            isSyncingFlow.value = false
        }
    }

    private suspend fun flushPendingQueue(serverUrl: String, token: String) {
        val items = dao.getPendingSyncItems()
        for (item in items) {
            val payload = runCatching {
                json.decodeFromString<PendingMutationPayload>(item.payloadJson)
            }.getOrNull() ?: continue

            val result: Result<*> = when ("${item.entityType}:${item.operation}") {
                "customer:CREATE" -> apiClient.createCustomer(
                    serverUrl, token,
                    CustomerEntity(name = payload.name, phone = payload.phone, email = payload.email, address = payload.address)
                )
                "customer:UPDATE" -> apiClient.updateCustomer(
                    serverUrl, token,
                    CustomerEntity(id = item.targetId, name = payload.name, phone = payload.phone, email = payload.email, address = payload.address)
                )
                "customer:DELETE" -> apiClient.deleteCustomer(serverUrl, token, item.targetId)

                "vehicle:CREATE" -> apiClient.createVehicle(
                    serverUrl, token,
                    VehicleEntity(
                        customerId = payload.customerId,
                        plateNumber = payload.plateNumber,
                        manufacturer = payload.manufacturer,
                        model = payload.model,
                        year = payload.year,
                        mileage = payload.mileage,
                        color = payload.color
                    )
                )
                "vehicle:UPDATE" -> apiClient.updateVehicle(
                    serverUrl, token,
                    VehicleEntity(
                        id = item.targetId,
                        customerId = payload.customerId,
                        plateNumber = payload.plateNumber,
                        manufacturer = payload.manufacturer,
                        model = payload.model,
                        year = payload.year,
                        mileage = payload.mileage,
                        color = payload.color
                    )
                )
                "vehicle:DELETE" -> apiClient.deleteVehicle(serverUrl, token, item.targetId)

                "mechanic:CREATE" -> apiClient.createMechanic(
                    serverUrl, token,
                    MechanicEntity(name = payload.name, specialization = payload.specialization, status = payload.status, photoUri = payload.photoUri)
                )
                "mechanic:UPDATE" -> apiClient.updateMechanic(
                    serverUrl, token,
                    MechanicEntity(id = item.targetId, name = payload.name, specialization = payload.specialization, status = payload.status, photoUri = payload.photoUri)
                )

                "job_card:CREATE" -> apiClient.createJobCard(
                    serverUrl, token,
                    JobCardEntity(vehicleId = payload.vehicleId, problemDescription = payload.problemDescription, priority = payload.priority, status = payload.status)
                )
                "job_card:UPDATE" -> apiClient.updateJobCard(
                    serverUrl, token,
                    JobCardEntity(
                        id = item.targetId,
                        vehicleId = payload.vehicleId,
                        problemDescription = payload.problemDescription,
                        priority = payload.priority,
                        status = payload.status,
                        mechanicId = payload.mechanicId
                    )
                )

                "spare_part:CREATE" -> apiClient.createSparePart(
                    serverUrl, token,
                    SparePartEntity(
                        name = payload.name,
                        category = payload.category,
                        make = payload.make,
                        model = payload.model,
                        year = payload.year,
                        stock = payload.stock,
                        price = payload.price
                    )
                )
                "spare_part:UPDATE" -> apiClient.updateSparePart(
                    serverUrl, token,
                    SparePartEntity(
                        id = item.targetId,
                        name = payload.name,
                        category = payload.category,
                        make = payload.make,
                        model = payload.model,
                        year = payload.year,
                        stock = payload.stock,
                        price = payload.price
                    )
                )
                "spare_part:DELETE" -> apiClient.deleteSparePart(serverUrl, token, item.targetId)

                "appointment:CREATE" -> apiClient.createAppointment(
                    serverUrl, token,
                    AppointmentEntity(
                        customerId = payload.customerId,
                        vehicleId = payload.vehicleId,
                        date = payload.date,
                        time = payload.time,
                        serviceType = payload.serviceType
                    )
                )
                "appointment:DELETE" -> apiClient.deleteAppointment(serverUrl, token, item.targetId)

                "company_profile:UPDATE" -> apiClient.saveCompanyProfile(
                    serverUrl, token,
                    CompanyProfileEntity(
                        id = 1,
                        companyName = payload.companyName,
                        logoUri = payload.logoUri,
                        address = payload.address,
                        phone = payload.phone,
                        email = payload.email,
                        taxNumber = payload.taxNumber,
                        registrationNumber = payload.registrationNumber,
                        bankInformation = payload.bankInformation,
                        ownerManagerName = payload.ownerManagerName,
                        stampUri = payload.stampUri,
                        invoiceFooter = payload.invoiceFooter
                    )
                )
                else -> Result.success(Unit)
            }

            if (result.isSuccess) {
                dao.deletePendingSyncById(item.id)
            } else {
                // Stop flushing if connectivity dropped mid-batch; keep FIFO order
                break
            }
        }
    }

    private suspend fun queueOffline(entityType: String, operation: String, targetId: Long, payload: PendingMutationPayload) {
        dao.insertPendingSync(
            PendingSyncEntity(
                entityType = entityType,
                operation = operation,
                targetId = targetId,
                payloadJson = json.encodeToString(payload)
            )
        )
    }

    // --- Customers ---
    suspend fun addCustomer(name: String, phone: String, email: String, address: String) {
        val entity = CustomerEntity(name = name.trim(), phone = phone.trim(), email = email.trim(), address = address.trim())
        if (isRemoteActive()) {
            val remote = apiClient.createCustomer(getServerUrl(), getAuthToken(), entity)
            remote.onSuccess { saved ->
                dao.insertCustomer(if (saved.id > 0) saved else entity)
                return
            }.onFailure { err ->
                lastErrorFlow.value = "Queued offline: ${err.message}"
                val localId = dao.insertCustomer(entity)
                queueOffline("customer", "CREATE", localId, PendingMutationPayload(name = entity.name, phone = entity.phone, email = entity.email, address = entity.address))
                return
            }
        }
        dao.insertCustomer(entity)
    }

    suspend fun updateCustomer(customer: CustomerEntity) {
        dao.updateCustomer(customer)
        if (isRemoteActive()) {
            apiClient.updateCustomer(getServerUrl(), getAuthToken(), customer).onFailure {
                queueOffline("customer", "UPDATE", customer.id, PendingMutationPayload(name = customer.name, phone = customer.phone, email = customer.email, address = customer.address))
            }
        }
    }

    suspend fun deleteCustomer(id: Long) {
        dao.deleteCustomerById(id)
        if (isRemoteActive()) {
            apiClient.deleteCustomer(getServerUrl(), getAuthToken(), id).onFailure {
                queueOffline("customer", "DELETE", id, PendingMutationPayload())
            }
        }
    }

    // --- Vehicles ---
    suspend fun addVehicle(vehicle: VehicleEntity) {
        if (isRemoteActive()) {
            apiClient.createVehicle(getServerUrl(), getAuthToken(), vehicle)
                .onSuccess { saved ->
                    dao.insertVehicle(if (saved.id > 0) saved else vehicle)
                    return
                }
                .onFailure {
                    val localId = dao.insertVehicle(vehicle)
                    queueOffline(
                        "vehicle", "CREATE", localId,
                        PendingMutationPayload(
                            customerId = vehicle.customerId,
                            plateNumber = vehicle.plateNumber,
                            manufacturer = vehicle.manufacturer,
                            model = vehicle.model,
                            year = vehicle.year,
                            mileage = vehicle.mileage,
                            color = vehicle.color
                        )
                    )
                    return
                }
        }
        dao.insertVehicle(vehicle)
    }

    suspend fun updateVehicle(vehicle: VehicleEntity) {
        dao.updateVehicle(vehicle)
        if (isRemoteActive()) {
            apiClient.updateVehicle(getServerUrl(), getAuthToken(), vehicle).onFailure {
                queueOffline(
                    "vehicle", "UPDATE", vehicle.id,
                    PendingMutationPayload(
                        customerId = vehicle.customerId,
                        plateNumber = vehicle.plateNumber,
                        manufacturer = vehicle.manufacturer,
                        model = vehicle.model,
                        year = vehicle.year,
                        mileage = vehicle.mileage,
                        color = vehicle.color
                    )
                )
            }
        }
    }

    suspend fun deleteVehicle(id: Long) {
        dao.deleteVehicleById(id)
        if (isRemoteActive()) {
            apiClient.deleteVehicle(getServerUrl(), getAuthToken(), id).onFailure {
                queueOffline("vehicle", "DELETE", id, PendingMutationPayload())
            }
        }
    }

    // --- Mechanics ---
    suspend fun addMechanic(name: String, specialization: String, status: String, photoUri: String) {
        val mech = MechanicEntity(name = name.trim(), specialization = specialization, status = status, photoUri = photoUri)
        if (isRemoteActive()) {
            apiClient.createMechanic(getServerUrl(), getAuthToken(), mech)
                .onSuccess { saved ->
                    dao.insertMechanic(if (saved.id > 0) saved else mech)
                    return
                }
                .onFailure {
                    val localId = dao.insertMechanic(mech)
                    queueOffline("mechanic", "CREATE", localId, PendingMutationPayload(name = mech.name, specialization = mech.specialization, status = mech.status, photoUri = mech.photoUri))
                    return
                }
        }
        dao.insertMechanic(mech)
    }

    suspend fun updateMechanic(mechanic: MechanicEntity) {
        dao.updateMechanic(mechanic)
        if (isRemoteActive()) {
            apiClient.updateMechanic(getServerUrl(), getAuthToken(), mechanic).onFailure {
                queueOffline("mechanic", "UPDATE", mechanic.id, PendingMutationPayload(name = mechanic.name, specialization = mechanic.specialization, status = mechanic.status, photoUri = mechanic.photoUri))
            }
        }
    }

    // --- Job Cards ---
    suspend fun createJobCard(vehicleId: Long, problemDescription: String, priority: String) {
        val jc = JobCardEntity(
            vehicleId = vehicleId,
            problemDescription = problemDescription.trim(),
            priority = priority,
            status = JobCardStatus.CREATED
        )
        var finalId = 0L
        if (isRemoteActive()) {
            apiClient.createJobCard(getServerUrl(), getAuthToken(), jc)
                .onSuccess { saved ->
                    finalId = dao.insertJobCard(if (saved.id > 0) saved else jc)
                }
                .onFailure {
                    finalId = dao.insertJobCard(jc)
                    queueOffline(
                        "job_card", "CREATE", finalId,
                        PendingMutationPayload(vehicleId = jc.vehicleId, problemDescription = jc.problemDescription, priority = jc.priority, status = jc.status)
                    )
                }
        } else {
            finalId = dao.insertJobCard(jc)
        }
        dao.insertNotification(AppNotificationEntity(title = "New Job Card #$finalId", body = problemDescription.trim()))
    }

    suspend fun assignMechanic(jobCardId: Long, mechanicId: Long) {
        val jobCard = dao.getJobCardById(jobCardId) ?: return
        val mechanic = dao.getMechanicById(mechanicId) ?: return
        val updatedJc = jobCard.copy(mechanicId = mechanicId, status = JobCardStatus.ASSIGNED)
        val updatedMech = mechanic.copy(status = "busy")
        dao.updateJobCard(updatedJc)
        dao.updateMechanic(updatedMech)

        if (isRemoteActive()) {
            val url = getServerUrl()
            val token = getAuthToken()
            apiClient.updateJobCard(url, token, updatedJc).onFailure {
                queueOffline(
                    "job_card", "UPDATE", updatedJc.id,
                    PendingMutationPayload(
                        vehicleId = updatedJc.vehicleId,
                        problemDescription = updatedJc.problemDescription,
                        priority = updatedJc.priority,
                        status = updatedJc.status,
                        mechanicId = updatedJc.mechanicId
                    )
                )
            }
            apiClient.updateMechanic(url, token, updatedMech)
        }

        dao.insertNotification(
            AppNotificationEntity(
                title = "Mechanic Assigned — Job #$jobCardId",
                body = "${mechanic.name} assigned to Job #$jobCardId."
            )
        )
    }

    suspend fun updateJobCardStatus(jobCardId: Long, newStatus: String) {
        val jobCard = dao.getJobCardById(jobCardId) ?: return
        val updated = jobCard.copy(status = newStatus)
        dao.updateJobCard(updated)

        if (isRemoteActive()) {
            apiClient.updateJobCard(getServerUrl(), getAuthToken(), updated).onFailure {
                queueOffline(
                    "job_card", "UPDATE", updated.id,
                    PendingMutationPayload(
                        vehicleId = updated.vehicleId,
                        problemDescription = updated.problemDescription,
                        priority = updated.priority,
                        status = updated.status,
                        mechanicId = updated.mechanicId
                    )
                )
            }
        }

        when (newStatus) {
            JobCardStatus.QUALITY_CHECK -> dao.insertNotification(
                AppNotificationEntity(
                    title = "Repair Complete — Job #$jobCardId",
                    body = "Job #$jobCardId is ready for owner quality check and approval."
                )
            )
            JobCardStatus.READY_FOR_INVOICING -> dao.insertNotification(
                AppNotificationEntity(
                    title = "Approved for Invoicing — Job #$jobCardId",
                    body = "Owner approved Job #$jobCardId. Ready to create invoice in Billing."
                )
            )
            JobCardStatus.DELIVERED -> jobCard.mechanicId?.let { mechId ->
                dao.getMechanicById(mechId)?.let { mech ->
                    val freeMech = mech.copy(status = "available")
                    dao.updateMechanic(freeMech)
                    if (isRemoteActive()) {
                        apiClient.updateMechanic(getServerUrl(), getAuthToken(), freeMech)
                    }
                }
            }
        }
    }

    // --- Spare Parts ---
    suspend fun addSparePart(part: SparePartEntity) {
        if (isRemoteActive()) {
            apiClient.createSparePart(getServerUrl(), getAuthToken(), part)
                .onSuccess { saved ->
                    dao.insertSparePart(if (saved.id > 0) saved else part)
                    return
                }
                .onFailure {
                    val localId = dao.insertSparePart(part)
                    queueOffline(
                        "spare_part", "CREATE", localId,
                        PendingMutationPayload(
                            name = part.name, category = part.category, make = part.make,
                            model = part.model, year = part.year, stock = part.stock, price = part.price
                        )
                    )
                    return
                }
        }
        dao.insertSparePart(part)
    }

    suspend fun updateSparePart(part: SparePartEntity) {
        dao.updateSparePart(part)
        if (isRemoteActive()) {
            apiClient.updateSparePart(getServerUrl(), getAuthToken(), part).onFailure {
                queueOffline(
                    "spare_part", "UPDATE", part.id,
                    PendingMutationPayload(
                        name = part.name, category = part.category, make = part.make,
                        model = part.model, year = part.year, stock = part.stock, price = part.price
                    )
                )
            }
        }
    }

    suspend fun deleteSparePart(id: Long) {
        dao.deleteSparePartById(id)
        if (isRemoteActive()) {
            apiClient.deleteSparePart(getServerUrl(), getAuthToken(), id).onFailure {
                queueOffline("spare_part", "DELETE", id, PendingMutationPayload())
            }
        }
    }

    suspend fun adjustSparePartStock(id: Long, delta: Int) {
        val part = dao.getSparePartById(id) ?: return
        val updated = part.copy(stock = max(0, part.stock + delta))
        updateSparePart(updated)
    }

    // --- Billing & Payments ---
    fun decodeLineItems(rawJson: String): List<InvoiceLineItem> =
        runCatching { json.decodeFromString<List<InvoiceLineItem>>(rawJson) }.getOrDefault(emptyList())

    fun decodePayments(rawJson: String): List<PaymentRecord> =
        runCatching { json.decodeFromString<List<PaymentRecord>>(rawJson) }.getOrDefault(emptyList())

    suspend fun createInvoice(
        jobCardId: Long,
        serviceItems: List<InvoiceLineItem>,
        partItems: List<InvoiceLineItem>,
        laborCost: Double,
        discount: Double,
        vatRate: Double,
        paymentMethod: String
    ): Long {
        val lineSubtotal = (serviceItems + partItems).sumOf { it.quantity * it.unitPrice } + laborCost
        val discounted = max(0.0, lineSubtotal - discount)
        val total = discounted * (1.0 + vatRate / 100.0)

        val draft = InvoiceEntity(
            jobCardId = jobCardId,
            serviceItemsJson = json.encodeToString(serviceItems),
            partItemsJson = json.encodeToString(partItems),
            laborCost = laborCost,
            discount = discount,
            vatRate = vatRate,
            totalAmount = total,
            paidAmount = 0.0,
            status = PaymentStatus.PENDING,
            paymentMethod = paymentMethod
        )

        val invoiceId = if (isRemoteActive()) {
            val remote = apiClient.createInvoice(getServerUrl(), getAuthToken(), draft, serviceItems, partItems)
            remote.fold(
                onSuccess = { saved -> dao.insertInvoice(if (saved.id > 0) saved else draft) },
                onFailure = { dao.insertInvoice(draft) }
            )
        } else {
            dao.insertInvoice(draft)
        }

        partItems.forEach { item ->
            val partId = item.partNumber.toLongOrNull()
            if (partId != null) {
                adjustSparePartStock(partId, -item.quantity.toInt().coerceAtLeast(1))
            }
        }

        dao.getJobCardById(jobCardId)?.let { jobCard ->
            val invoicedJc = jobCard.copy(status = JobCardStatus.INVOICED)
            dao.updateJobCard(invoicedJc)
            if (isRemoteActive()) {
                apiClient.updateJobCard(getServerUrl(), getAuthToken(), invoicedJc)
            }
        }

        dao.insertNotification(
            AppNotificationEntity(
                title = "Invoice INV-$invoiceId Created",
                body = "Invoice generated for Job #$jobCardId."
            )
        )
        return invoiceId
    }

    suspend fun recordPayment(invoiceId: Long, amount: Double, paymentMethod: String): Result<PaymentRecord> {
        val invoice = dao.getInvoiceById(invoiceId)
            ?: return Result.failure(IllegalArgumentException("Invoice not found"))
        if (amount <= 0.0) {
            return Result.failure(IllegalArgumentException("Enter a valid payment amount"))
        }

        val existingPayments = decodePayments(invoice.paymentsJson)
        val nextIndex = existingPayments.size + 1
        val payment = PaymentRecord(
            id = "PAY-$invoiceId-$nextIndex-${System.currentTimeMillis() % 10000}",
            receiptNumber = "RCP-$invoiceId-${nextIndex.toString().padStart(2, '0')}",
            amount = amount,
            paymentMethod = paymentMethod,
            paidAt = System.currentTimeMillis(),
            printCount = 0
        )
        val updatedPayments = existingPayments + payment
        val newPaid = invoice.paidAmount + amount
        val newStatus = if (newPaid + 0.01 >= invoice.totalAmount) PaymentStatus.PAID else PaymentStatus.PARTIAL

        val updatedInvoice = invoice.copy(
            paidAmount = newPaid,
            status = newStatus,
            paymentsJson = json.encodeToString(updatedPayments)
        )
        dao.updateInvoice(updatedInvoice)

        if (isRemoteActive()) {
            apiClient.recordPayment(getServerUrl(), getAuthToken(), updatedInvoice, payment, updatedPayments)
        }

        if (newStatus == PaymentStatus.PAID) {
            dao.getJobCardById(invoice.jobCardId)?.let { jc ->
                val paidJc = jc.copy(status = JobCardStatus.PAID)
                dao.updateJobCard(paidJc)
                if (isRemoteActive()) {
                    apiClient.updateJobCard(getServerUrl(), getAuthToken(), paidJc)
                }
                jc.mechanicId?.let { mechId ->
                    dao.getMechanicById(mechId)?.let { mech ->
                        val freeMech = mech.copy(status = "available")
                        dao.updateMechanic(freeMech)
                        if (isRemoteActive()) {
                            apiClient.updateMechanic(getServerUrl(), getAuthToken(), freeMech)
                        }
                    }
                }
            }
        }
        return Result.success(payment)
    }

    suspend fun incrementInvoicePrintCount(invoiceId: Long): Boolean {
        val invoice = dao.getInvoiceById(invoiceId) ?: return false
        val isDuplicate = invoice.printCount > 0
        dao.updateInvoice(invoice.copy(printCount = invoice.printCount + 1))
        return isDuplicate
    }

    suspend fun incrementReceiptPrintCount(invoiceId: Long, paymentId: String): Boolean {
        val invoice = dao.getInvoiceById(invoiceId) ?: return false
        val payments = decodePayments(invoice.paymentsJson)
        var isDuplicate = false
        val updated = payments.map { record ->
            if (record.id == paymentId) {
                isDuplicate = record.printCount > 0
                record.copy(printCount = record.printCount + 1)
            } else record
        }
        dao.updateInvoice(invoice.copy(paymentsJson = json.encodeToString(updated)))
        return isDuplicate
    }

    // --- Appointments ---
    suspend fun addAppointment(customerId: Long, vehicleId: Long, date: String, time: String, serviceType: String) {
        val appt = AppointmentEntity(customerId = customerId, vehicleId = vehicleId, date = date, time = time, serviceType = serviceType)
        if (isRemoteActive()) {
            apiClient.createAppointment(getServerUrl(), getAuthToken(), appt)
                .onSuccess { saved ->
                    dao.insertAppointment(if (saved.id > 0) saved else appt)
                    return
                }
                .onFailure {
                    val localId = dao.insertAppointment(appt)
                    queueOffline(
                        "appointment", "CREATE", localId,
                        PendingMutationPayload(customerId = customerId, vehicleId = vehicleId, date = date, time = time, serviceType = serviceType)
                    )
                    return
                }
        }
        dao.insertAppointment(appt)
    }

    suspend fun deleteAppointment(id: Long) {
        dao.deleteAppointmentById(id)
        if (isRemoteActive()) {
            apiClient.deleteAppointment(getServerUrl(), getAuthToken(), id).onFailure {
                queueOffline("appointment", "DELETE", id, PendingMutationPayload())
            }
        }
    }

    // --- Notifications & Company Profile ---
    suspend fun markNotificationRead(id: Long) = dao.markNotificationRead(id)
    suspend fun markAllNotificationsRead() = dao.markAllNotificationsRead()

    suspend fun saveCompanyProfile(profile: CompanyProfileEntity) {
        val normalized = profile.copy(id = 1)
        dao.upsertCompanyProfile(normalized)
        if (isRemoteActive()) {
            apiClient.saveCompanyProfile(getServerUrl(), getAuthToken(), normalized).onFailure {
                queueOffline(
                    "company_profile", "UPDATE", 1L,
                    PendingMutationPayload(
                        companyName = normalized.companyName,
                        logoUri = normalized.logoUri,
                        address = normalized.address,
                        phone = normalized.phone,
                        email = normalized.email,
                        taxNumber = normalized.taxNumber,
                        registrationNumber = normalized.registrationNumber,
                        bankInformation = normalized.bankInformation,
                        ownerManagerName = normalized.ownerManagerName,
                        stampUri = normalized.stampUri,
                        invoiceFooter = normalized.invoiceFooter
                    )
                )
            }
        }
    }

    // --- Users ---
    suspend fun createUser(actor: UserEntity, name: String, username: String, password: String, role: String): Result<Unit> {
        if (isRemoteActive()) {
            val remote = apiClient.createUser(getServerUrl(), getAuthToken(), name.trim(), username.trim(), password, role)
            return remote.fold(
                onSuccess = {
                    syncNow()
                    Result.success(Unit)
                },
                onFailure = { Result.failure(it) }
            )
        }

        if (dao.getUserByUsername(username.trim()) != null) {
            return Result.failure(IllegalArgumentException("Username is already in use"))
        }
        val ownerId = if (actor.role == UserRole.OWNER) actor.id else null
        val userId = dao.insertUser(
            UserEntity(
                name = name.trim(),
                username = username.trim(),
                passwordHash = GarageDatabase.hashPassword(password),
                role = role,
                status = "active",
                ownerId = ownerId
            )
        )
        if (role == UserRole.MECHANIC) {
            val mechId = dao.insertMechanic(MechanicEntity(name = name.trim(), specialization = "General", status = "available", userId = userId))
            dao.getUserById(userId)?.let { created -> dao.updateUser(created.copy(mechanicId = mechId)) }
        }
        return Result.success(Unit)
    }

    suspend fun updateUser(target: UserEntity, name: String, username: String, newPassword: String?): Result<Unit> {
        val updated = target.copy(
            name = name.trim(),
            username = username.trim(),
            passwordHash = if (!newPassword.isNullOrBlank()) GarageDatabase.hashPassword(newPassword) else target.passwordHash
        )
        if (isRemoteActive()) {
            return apiClient.updateUser(getServerUrl(), getAuthToken(), updated, newPassword)
                .fold(
                    onSuccess = {
                        dao.updateUser(updated)
                        syncNow()
                        Result.success(Unit)
                    },
                    onFailure = { Result.failure(it) }
                )
        }

        val existing = dao.getUserByUsername(username.trim())
        if (existing != null && existing.id != target.id) {
            return Result.failure(IllegalArgumentException("Username is already in use"))
        }
        dao.updateUser(updated)
        if (target.role == UserRole.MECHANIC && target.mechanicId != null) {
            dao.getMechanicById(target.mechanicId)?.let { mech -> dao.updateMechanic(mech.copy(name = name.trim())) }
        }
        return Result.success(Unit)
    }

    suspend fun toggleUserStatus(user: UserEntity) {
        val next = if (user.status == "disabled") "active" else "disabled"
        val updated = user.copy(status = next)
        dao.updateUser(updated)
        if (isRemoteActive()) {
            apiClient.updateUser(getServerUrl(), getAuthToken(), updated, null)
        }
    }

    suspend fun deleteUser(user: UserEntity): Result<Unit> {
        if (isRemoteActive()) {
            return apiClient.deleteUser(getServerUrl(), getAuthToken(), user.id).fold(
                onSuccess = {
                    dao.deleteUser(user)
                    syncNow()
                    Result.success(Unit)
                },
                onFailure = { Result.failure(it) }
            )
        }

        if (user.role == UserRole.MECHANIC && user.mechanicId != null) {
            val activeJobs = dao.countActiveJobsForMechanic(user.mechanicId)
            if (activeJobs > 0) {
                return Result.failure(IllegalStateException("Cannot delete a mechanic with active job cards"))
            }
            dao.deleteMechanicById(user.mechanicId)
        }
        dao.deleteUser(user)
        return Result.success(Unit)
    }
}
