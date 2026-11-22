package com.garagems.app.data.remote

import kotlinx.serialization.Serializable

data class SyncStatusState(
    val serverUrl: String = "",
    val isAuthenticatedRemote: Boolean = false,
    val isSyncing: Boolean = false,
    val isTestingConnection: Boolean = false,
    val lastSyncAt: Long = 0L,
    val pendingCount: Int = 0,
    val autoSyncEnabled: Boolean = true,
    val lastError: String? = null
) {
    val isRemoteConfigured: Boolean get() = serverUrl.isNotBlank()
}

@Serializable
data class PendingMutationPayload(
    val name: String = "",
    val phone: String = "",
    val email: String = "",
    val address: String = "",
    val customerId: Long = 0L,
    val plateNumber: String = "",
    val manufacturer: String = "",
    val model: String = "",
    val year: String = "",
    val mileage: Int = 0,
    val color: String = "",
    val specialization: String = "",
    val status: String = "",
    val photoUri: String = "",
    val vehicleId: Long = 0L,
    val problemDescription: String = "",
    val priority: String = "normal",
    val mechanicId: Long? = null,
    val category: String = "",
    val make: String = "",
    val stock: Int = 0,
    val price: Double = 0.0,
    val date: String = "",
    val time: String = "",
    val serviceType: String = "",
    val username: String = "",
    val password: String = "",
    val role: String = "",
    val companyName: String = "",
    val logoUri: String = "",
    val taxNumber: String = "",
    val registrationNumber: String = "",
    val bankInformation: String = "",
    val ownerManagerName: String = "",
    val stampUri: String = "",
    val invoiceFooter: String = ""
)
