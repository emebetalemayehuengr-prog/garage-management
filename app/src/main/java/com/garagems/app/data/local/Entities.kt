package com.garagems.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val username: String,
    val passwordHash: String,
    val role: String,
    val status: String = "active",
    val ownerId: Long? = null,
    val mechanicId: Long? = null
)

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String,
    val email: String = "",
    val address: String = ""
)

@Entity(tableName = "vehicles")
data class VehicleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerId: Long,
    val plateNumber: String,
    val manufacturer: String,
    val model: String,
    val year: String,
    val mileage: Int = 0,
    val color: String = ""
)

@Entity(tableName = "mechanics")
data class MechanicEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val specialization: String,
    val status: String = "available",
    val photoUri: String = "",
    val userId: Long? = null
)

@Entity(tableName = "job_cards")
data class JobCardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val vehicleId: Long,
    val problemDescription: String,
    val priority: String = "normal",
    val status: String = "created",
    val mechanicId: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "spare_parts")
data class SparePartEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String = "Mechanical",
    val make: String = "Generic",
    val model: String = "Generic Model",
    val year: String = "2024",
    val stock: Int = 0,
    val price: Double = 0.0
)

@Entity(tableName = "invoices")
data class InvoiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val jobCardId: Long,
    val serviceItemsJson: String = "[]",
    val partItemsJson: String = "[]",
    val laborCost: Double = 0.0,
    val discount: Double = 0.0,
    val vatRate: Double = 15.0,
    val totalAmount: Double = 0.0,
    val paidAmount: Double = 0.0,
    val status: String = "pending",
    val paymentMethod: String = "Cash",
    val paymentsJson: String = "[]",
    val printCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "appointments")
data class AppointmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerId: Long,
    val vehicleId: Long,
    val date: String,
    val time: String,
    val serviceType: String,
    val status: String = "scheduled"
)

@Entity(tableName = "notifications")
data class AppNotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String,
    val read: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "company_profile")
data class CompanyProfileEntity(
    @PrimaryKey val id: Int = 1,
    val companyName: String = "",
    val logoUri: String = "",
    val address: String = "",
    val phone: String = "",
    val email: String = "",
    val taxNumber: String = "",
    val registrationNumber: String = "",
    val bankInformation: String = "",
    val ownerManagerName: String = "",
    val stampUri: String = "",
    val invoiceFooter: String = ""
)

@Entity(tableName = "pending_sync")
data class PendingSyncEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val entityType: String,
    val operation: String,
    val targetId: Long = 0,
    val payloadJson: String = "{}",
    val createdAt: Long = System.currentTimeMillis()
)
