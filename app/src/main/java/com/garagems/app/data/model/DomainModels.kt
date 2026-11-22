package com.garagems.app.data.model

import kotlinx.serialization.Serializable

object GarageOptions {
    val MANUFACTURERS = listOf(
        "Toyota", "Honda", "Hyundai", "Kia", "Mazda", "Nissan", "Subaru", "Mitsubishi",
        "Suzuki", "Isuzu", "Ford", "Chevrolet", "Volkswagen", "Mercedes-Benz", "BMW",
        "Audi", "Lexus", "Land Rover", "Jeep", "Renault", "Peugeot", "Other"
    )

    val COMMON_COLORS = listOf(
        "White", "Black", "Silver", "Gray", "Red", "Blue", "Green", "Yellow",
        "Brown", "Beige", "Gold", "Orange", "Purple", "Other"
    )

    val SERVICE_TYPES = listOf(
        "Oil Change", "Brake Service", "Engine Repair", "Transmission Service",
        "Electrical Repair", "AC Service", "Tire Service", "Battery Replacement",
        "General Inspection", "Body Work", "Paint Job", "Suspension Repair",
        "Cooling System", "Fuel System", "Exhaust Repair", "Other"
    )

    val SPECIALIZATIONS = listOf(
        "Engine", "Transmission", "Electrical", "Brakes", "Suspension",
        "AC & Heating", "Body & Paint", "Tires", "General", "Diagnostics"
    )

    val PART_CATEGORIES = listOf("Mechanical", "Electric", "General")

    val PAYMENT_METHODS = listOf("Cash", "Bank Transfer", "Mobile Money", "Card", "Credit")

    val PRIORITIES = listOf("low", "normal", "high", "urgent")

    val YEARS: List<String> = (2026 downTo 1995).map { it.toString() }
}

object JobCardStatus {
    const val CREATED = "created"
    const val INSPECTED = "inspected"
    const val ASSIGNED = "assigned"
    const val DIAGNOSED = "diagnosed"
    const val REPAIRING = "repairing"
    const val QUALITY_CHECK = "quality_check"
    const val READY_FOR_INVOICING = "ready_for_invoicing"
    const val INVOICED = "invoiced"
    const val PAID = "paid"
    const val DELIVERED = "delivered"

    fun displayLabel(status: String): String = status
        .split("_")
        .joinToString(" ") { part ->
            part.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        }
}

object PaymentStatus {
    const val PENDING = "pending"
    const val PARTIAL = "partial"
    const val PAID = "paid"
}

object UserRole {
    const val OWNER = "owner"
    const val ADMIN = "admin"
    const val MECHANIC = "mechanic"
    const val FINANCE = "finance"
    const val INVENTORY_MANAGER = "inventory_manager"
    const val CUSTOMER = "customer"

    fun displayLabel(role: String): String = when (role) {
        OWNER -> "Owner"
        ADMIN -> "Admin"
        MECHANIC -> "Mechanic"
        FINANCE -> "Finance"
        INVENTORY_MANAGER -> "Inventory Manager"
        CUSTOMER -> "Customer"
        else -> role.replaceFirstChar { it.uppercase() }
    }
}

@Serializable
data class InvoiceLineItem(
    val description: String = "",
    val quantity: Double = 1.0,
    val unitPrice: Double = 0.0,
    val partNumber: String = ""
)

@Serializable
data class PaymentRecord(
    val id: String,
    val receiptNumber: String,
    val amount: Double,
    val paymentMethod: String,
    val paidAt: Long,
    val printCount: Int = 0
)
