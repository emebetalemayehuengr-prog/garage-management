package com.garagems.app.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatETB(amount: Double): String {
    val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }
    return "ETB ${formatter.format(amount)}"
}

fun formatDateTime(epochMillis: Long): String {
    val formatter = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
    return formatter.format(Date(epochMillis))
}

fun formatDateShort(epochMillis: Long): String {
    val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    return formatter.format(Date(epochMillis))
}

fun validateEmail(email: String): String? {
    if (email.isBlank()) return null
    val regex = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    return if (regex.matches(email.trim())) null else "Please enter a valid email address"
}

fun validatePhone(phone: String): String? {
    val digits = phone.filter { it.isDigit() }
    return if (digits.length >= 7) null else "Please enter a valid phone number"
}
