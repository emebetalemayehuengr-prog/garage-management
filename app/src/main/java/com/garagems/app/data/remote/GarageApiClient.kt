package com.garagems.app.data.remote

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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

data class RemoteAuthResponse(
    val token: String,
    val user: UserEntity
)

data class RemoteGarageSnapshot(
    val users: List<UserEntity>?,
    val customers: List<CustomerEntity>?,
    val vehicles: List<VehicleEntity>?,
    val mechanics: List<MechanicEntity>?,
    val jobCards: List<JobCardEntity>?,
    val spareParts: List<SparePartEntity>?,
    val invoices: List<InvoiceEntity>?,
    val appointments: List<AppointmentEntity>?,
    val companyProfile: CompanyProfileEntity?
)

class GarageApiClient {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    fun normalizeApiBase(rawUrl: String): String {
        val trimmed = rawUrl.trim().trimEnd('/')
        if (trimmed.isEmpty()) return ""
        val withScheme = if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
        return if (withScheme.endsWith("/api", ignoreCase = true)) {
            withScheme
        } else {
            "$withScheme/api"
        }
    }

    suspend fun checkHealth(rawBaseUrl: String): Result<String> = withContext(Dispatchers.IO) {
        val apiBase = normalizeApiBase(rawBaseUrl)
        if (apiBase.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Enter a valid webapp URL"))
        }
        val rootBase = apiBase.removeSuffix("/api")
        val candidates = listOf("$apiBase/health", "$rootBase/health", "$apiBase/auth/me", rootBase)
        var lastError: String? = null

        for (url in candidates) {
            val req = Request.Builder().url(url).get().build()
            try {
                client.newCall(req).execute().use { response ->
                    // 200..299 or 401/403 from /api/auth/me means the Express backend is alive
                    if (response.isSuccessful || response.code == 401 || response.code == 403) {
                        return@withContext Result.success(apiBase)
                    }
                    lastError = "Server responded with HTTP ${response.code}"
                }
            } catch (e: IOException) {
                lastError = e.message ?: "Unable to reach server"
            }
        }
        Result.failure(IOException(lastError ?: "Could not connect to GarageMS webapp backend"))
    }

    suspend fun login(rawBaseUrl: String, username: String, password: String): Result<RemoteAuthResponse> =
        withContext(Dispatchers.IO) {
            val apiBase = normalizeApiBase(rawBaseUrl)
            val body = buildJsonObject {
                put("username", username.trim())
                put("password", password)
            }
            val result = executeJsonRequest(
                method = "POST",
                url = "$apiBase/auth/login",
                token = null,
                body = body
            )
            result.fold(
                onSuccess = { element ->
                    val root = unwrapObject(element)
                    val token = root.str("token", "accessToken", "access_token")
                    val userObj = root["user"] as? JsonObject ?: root
                    val user = parseUser(userObj)
                    if (token.isBlank() || user.username.isBlank()) {
                        Result.failure(IllegalStateException("Unexpected login response from webapp server"))
                    } else {
                        Result.success(RemoteAuthResponse(token = token, user = user))
                    }
                },
                onFailure = { Result.failure(it) }
            )
        }

    suspend fun fetchSnapshot(rawBaseUrl: String, token: String): Result<RemoteGarageSnapshot> =
        coroutineScope {
            val apiBase = normalizeApiBase(rawBaseUrl)
            val usersDef = async { getListWithFallback(apiBase, token, listOf("/users")) { parseUser(it) } }
            val customersDef = async { getListWithFallback(apiBase, token, listOf("/customers")) { parseCustomer(it) } }
            val vehiclesDef = async { getListWithFallback(apiBase, token, listOf("/vehicles")) { parseVehicle(it) } }
            val mechanicsDef = async { getListWithFallback(apiBase, token, listOf("/mechanics")) { parseMechanic(it) } }
            val jobCardsDef = async { getListWithFallback(apiBase, token, listOf("/job-cards", "/jobcards")) { parseJobCard(it) } }
            val partsDef = async { getListWithFallback(apiBase, token, listOf("/spare-parts", "/inventory", "/parts")) { parseSparePart(it) } }
            val invoicesDef = async { getListWithFallback(apiBase, token, listOf("/invoices", "/billing")) { parseInvoice(it) } }
            val appointmentsDef = async { getListWithFallback(apiBase, token, listOf("/appointments")) { parseAppointment(it) } }
            val profileDef = async { fetchCompanyProfile(apiBase, token) }

            val results = listOf(
                customersDef.await(),
                vehiclesDef.await(),
                mechanicsDef.await(),
                jobCardsDef.await(),
                partsDef.await(),
                invoicesDef.await(),
                appointmentsDef.await()
            )
            // If all core requests failed (e.g. server unreachable or 401), surface the error
            val anySucceeded = results.any { it.isSuccess }
            if (!anySucceeded) {
                val err = results.firstNotNullOfOrNull { it.exceptionOrNull() }
                    ?: IOException("Unable to sync with webapp server")
                return@coroutineScope Result.failure(err)
            }

            Result.success(
                RemoteGarageSnapshot(
                    users = usersDef.await().getOrNull(),
                    customers = results[0].getOrNull() as? List<CustomerEntity>,
                    vehicles = results[1].getOrNull() as? List<VehicleEntity>,
                    mechanics = results[2].getOrNull() as? List<MechanicEntity>,
                    jobCards = results[3].getOrNull() as? List<JobCardEntity>,
                    spareParts = results[4].getOrNull() as? List<SparePartEntity>,
                    invoices = results[5].getOrNull() as? List<InvoiceEntity>,
                    appointments = results[6].getOrNull() as? List<AppointmentEntity>,
                    companyProfile = profileDef.await().getOrNull()
                )
            )
        }

    // --- Customers ---
    suspend fun createCustomer(baseUrl: String, token: String, customer: CustomerEntity): Result<CustomerEntity> {
        val body = buildJsonObject {
            put("name", customer.name)
            put("phone", customer.phone)
            put("email", customer.email)
            put("address", customer.address)
        }
        return executeJsonRequest("POST", "${normalizeApiBase(baseUrl)}/customers", token, body)
            .map { parseCustomer(unwrapObject(it)) }
    }

    suspend fun updateCustomer(baseUrl: String, token: String, customer: CustomerEntity): Result<CustomerEntity> {
        val body = buildJsonObject {
            put("name", customer.name)
            put("phone", customer.phone)
            put("email", customer.email)
            put("address", customer.address)
        }
        return executeJsonRequest("PUT", "${normalizeApiBase(baseUrl)}/customers/${customer.id}", token, body)
            .map { parseCustomer(unwrapObject(it)) }
    }

    suspend fun deleteCustomer(baseUrl: String, token: String, id: Long): Result<Unit> =
        executeJsonRequest("DELETE", "${normalizeApiBase(baseUrl)}/customers/$id", token, null).map { }

    // --- Vehicles ---
    suspend fun createVehicle(baseUrl: String, token: String, v: VehicleEntity): Result<VehicleEntity> {
        val body = buildJsonObject {
            put("customerId", v.customerId)
            put("customer_id", v.customerId)
            put("plateNumber", v.plateNumber)
            put("plate_number", v.plateNumber)
            put("manufacturer", v.manufacturer)
            put("model", v.model)
            put("year", v.year)
            put("mileage", v.mileage)
            put("color", v.color)
        }
        return executeJsonRequest("POST", "${normalizeApiBase(baseUrl)}/vehicles", token, body)
            .map { parseVehicle(unwrapObject(it)) }
    }

    suspend fun updateVehicle(baseUrl: String, token: String, v: VehicleEntity): Result<VehicleEntity> {
        val body = buildJsonObject {
            put("customerId", v.customerId)
            put("customer_id", v.customerId)
            put("plateNumber", v.plateNumber)
            put("plate_number", v.plateNumber)
            put("manufacturer", v.manufacturer)
            put("model", v.model)
            put("year", v.year)
            put("mileage", v.mileage)
            put("color", v.color)
        }
        return executeJsonRequest("PUT", "${normalizeApiBase(baseUrl)}/vehicles/${v.id}", token, body)
            .map { parseVehicle(unwrapObject(it)) }
    }

    suspend fun deleteVehicle(baseUrl: String, token: String, id: Long): Result<Unit> =
        executeJsonRequest("DELETE", "${normalizeApiBase(baseUrl)}/vehicles/$id", token, null).map { }

    // --- Mechanics ---
    suspend fun createMechanic(baseUrl: String, token: String, m: MechanicEntity): Result<MechanicEntity> {
        val body = buildJsonObject {
            put("name", m.name)
            put("specialization", m.specialization)
            put("status", m.status)
            if (m.photoUri.isNotBlank()) put("photo", m.photoUri)
        }
        return executeJsonRequest("POST", "${normalizeApiBase(baseUrl)}/mechanics", token, body)
            .map { parseMechanic(unwrapObject(it)) }
    }

    suspend fun updateMechanic(baseUrl: String, token: String, m: MechanicEntity): Result<MechanicEntity> {
        val body = buildJsonObject {
            put("name", m.name)
            put("specialization", m.specialization)
            put("status", m.status)
            if (m.photoUri.isNotBlank()) put("photo", m.photoUri)
        }
        return executeJsonRequest("PUT", "${normalizeApiBase(baseUrl)}/mechanics/${m.id}", token, body)
            .map { parseMechanic(unwrapObject(it)) }
    }

    // --- Job Cards ---
    suspend fun createJobCard(baseUrl: String, token: String, jc: JobCardEntity): Result<JobCardEntity> {
        val body = buildJsonObject {
            put("vehicleId", jc.vehicleId)
            put("vehicle_id", jc.vehicleId)
            put("problemDescription", jc.problemDescription)
            put("problem_description", jc.problemDescription)
            put("description", jc.problemDescription)
            put("priority", jc.priority)
            put("status", jc.status)
        }
        return executeWithPathFallback("POST", normalizeApiBase(baseUrl), token, listOf("/job-cards", "/jobcards"), body)
            .map { parseJobCard(unwrapObject(it)) }
    }

    suspend fun updateJobCard(baseUrl: String, token: String, jc: JobCardEntity): Result<JobCardEntity> {
        val body = buildJsonObject {
            put("vehicleId", jc.vehicleId)
            put("vehicle_id", jc.vehicleId)
            put("problemDescription", jc.problemDescription)
            put("problem_description", jc.problemDescription)
            put("priority", jc.priority)
            put("status", jc.status)
            jc.mechanicId?.let {
                put("mechanicId", it)
                put("mechanic_id", it)
            }
        }
        return executeWithPathFallback(
            "PUT",
            normalizeApiBase(baseUrl),
            token,
            listOf("/job-cards/${jc.id}", "/jobcards/${jc.id}"),
            body
        ).map { parseJobCard(unwrapObject(it)) }
    }

    // --- Spare Parts ---
    suspend fun createSparePart(baseUrl: String, token: String, part: SparePartEntity): Result<SparePartEntity> {
        val body = buildJsonObject {
            put("name", part.name)
            put("category", part.category)
            put("make", part.make)
            put("model", part.model)
            put("year", part.year)
            put("stock", part.stock)
            put("quantity", part.stock)
            put("price", part.price)
            put("unitPrice", part.price)
        }
        return executeWithPathFallback("POST", normalizeApiBase(baseUrl), token, listOf("/spare-parts", "/inventory", "/parts"), body)
            .map { parseSparePart(unwrapObject(it)) }
    }

    suspend fun updateSparePart(baseUrl: String, token: String, part: SparePartEntity): Result<SparePartEntity> {
        val body = buildJsonObject {
            put("name", part.name)
            put("category", part.category)
            put("make", part.make)
            put("model", part.model)
            put("year", part.year)
            put("stock", part.stock)
            put("quantity", part.stock)
            put("price", part.price)
            put("unitPrice", part.price)
        }
        return executeWithPathFallback(
            "PUT",
            normalizeApiBase(baseUrl),
            token,
            listOf("/spare-parts/${part.id}", "/inventory/${part.id}", "/parts/${part.id}"),
            body
        ).map { parseSparePart(unwrapObject(it)) }
    }

    suspend fun deleteSparePart(baseUrl: String, token: String, id: Long): Result<Unit> =
        executeWithPathFallback(
            "DELETE",
            normalizeApiBase(baseUrl),
            token,
            listOf("/spare-parts/$id", "/inventory/$id", "/parts/$id"),
            null
        ).map { }

    // --- Invoices & Payments ---
    suspend fun createInvoice(
        baseUrl: String,
        token: String,
        invoice: InvoiceEntity,
        services: List<InvoiceLineItem>,
        parts: List<InvoiceLineItem>
    ): Result<InvoiceEntity> {
        val body = buildJsonObject {
            put("jobCardId", invoice.jobCardId)
            put("job_card_id", invoice.jobCardId)
            put("serviceItems", encodeLineItemsArray(services))
            put("partItems", encodeLineItemsArray(parts))
            put("laborCost", invoice.laborCost)
            put("labor_cost", invoice.laborCost)
            put("discount", invoice.discount)
            put("vatRate", invoice.vatRate)
            put("vat_rate", invoice.vatRate)
            put("totalAmount", invoice.totalAmount)
            put("total_amount", invoice.totalAmount)
            put("paidAmount", invoice.paidAmount)
            put("paid_amount", invoice.paidAmount)
            put("status", invoice.status)
            put("paymentMethod", invoice.paymentMethod)
            put("payment_method", invoice.paymentMethod)
        }
        return executeWithPathFallback("POST", normalizeApiBase(baseUrl), token, listOf("/invoices", "/billing"), body)
            .map { parseInvoice(unwrapObject(it)) }
    }

    suspend fun recordPayment(
        baseUrl: String,
        token: String,
        invoice: InvoiceEntity,
        payment: PaymentRecord,
        allPayments: List<PaymentRecord>
    ): Result<InvoiceEntity> {
        val apiBase = normalizeApiBase(baseUrl)
        val paymentBody = buildJsonObject {
            put("amount", payment.amount)
            put("paymentMethod", payment.paymentMethod)
            put("payment_method", payment.paymentMethod)
            put("receiptNumber", payment.receiptNumber)
        }
        val dedicated = executeJsonRequest("POST", "$apiBase/invoices/${invoice.id}/payments", token, paymentBody)
        if (dedicated.isSuccess) {
            return dedicated.map { parseInvoice(unwrapObject(it)) }
        }
        val updateBody = buildJsonObject {
            put("paidAmount", invoice.paidAmount)
            put("paid_amount", invoice.paidAmount)
            put("status", invoice.status)
            put("paymentMethod", payment.paymentMethod)
            put("payments", encodePaymentsArray(allPayments))
        }
        return executeWithPathFallback(
            "PUT",
            apiBase,
            token,
            listOf("/invoices/${invoice.id}", "/billing/${invoice.id}"),
            updateBody
        ).map { parseInvoice(unwrapObject(it)) }
    }

    // --- Appointments ---
    suspend fun createAppointment(baseUrl: String, token: String, appt: AppointmentEntity): Result<AppointmentEntity> {
        val body = buildJsonObject {
            put("customerId", appt.customerId)
            put("customer_id", appt.customerId)
            put("vehicleId", appt.vehicleId)
            put("vehicle_id", appt.vehicleId)
            put("date", appt.date)
            put("time", appt.time)
            put("serviceType", appt.serviceType)
            put("service_type", appt.serviceType)
            put("status", appt.status)
        }
        return executeJsonRequest("POST", "${normalizeApiBase(baseUrl)}/appointments", token, body)
            .map { parseAppointment(unwrapObject(it)) }
    }

    suspend fun deleteAppointment(baseUrl: String, token: String, id: Long): Result<Unit> =
        executeJsonRequest("DELETE", "${normalizeApiBase(baseUrl)}/appointments/$id", token, null).map { }

    // --- Users ---
    suspend fun createUser(
        baseUrl: String,
        token: String,
        name: String,
        username: String,
        password: String,
        role: String
    ): Result<UserEntity> {
        val body = buildJsonObject {
            put("name", name)
            put("username", username)
            put("password", password)
            put("role", role)
        }
        return executeJsonRequest("POST", "${normalizeApiBase(baseUrl)}/users", token, body)
            .map { parseUser(unwrapObject(it)) }
    }

    suspend fun updateUser(
        baseUrl: String,
        token: String,
        user: UserEntity,
        newPassword: String?
    ): Result<UserEntity> {
        val body = buildJsonObject {
            put("name", user.name)
            put("username", user.username)
            put("role", user.role)
            put("status", user.status)
            if (!newPassword.isNullOrBlank()) put("password", newPassword)
        }
        return executeJsonRequest("PUT", "${normalizeApiBase(baseUrl)}/users/${user.id}", token, body)
            .map { parseUser(unwrapObject(it)) }
    }

    suspend fun deleteUser(baseUrl: String, token: String, id: Long): Result<Unit> =
        executeJsonRequest("DELETE", "${normalizeApiBase(baseUrl)}/users/$id", token, null).map { }

    // --- Company Profile ---
    suspend fun fetchCompanyProfile(apiBase: String, token: String): Result<CompanyProfileEntity> {
        return executeWithPathFallback("GET", apiBase, token, listOf("/company-profile", "/company"), null)
            .map { parseCompanyProfile(unwrapObject(it)) }
    }

    suspend fun saveCompanyProfile(baseUrl: String, token: String, p: CompanyProfileEntity): Result<CompanyProfileEntity> {
        val body = buildJsonObject {
            put("companyName", p.companyName)
            put("company_name", p.companyName)
            put("logo", p.logoUri)
            put("logoUri", p.logoUri)
            put("address", p.address)
            put("phone", p.phone)
            put("email", p.email)
            put("taxNumber", p.taxNumber)
            put("tax_number", p.taxNumber)
            put("registrationNumber", p.registrationNumber)
            put("registration_number", p.registrationNumber)
            put("bankInformation", p.bankInformation)
            put("bank_information", p.bankInformation)
            put("ownerManagerName", p.ownerManagerName)
            put("owner_manager_name", p.ownerManagerName)
            put("stamp", p.stampUri)
            put("stampUri", p.stampUri)
            put("invoiceFooter", p.invoiceFooter)
            put("invoice_footer", p.invoiceFooter)
        }
        return executeWithPathFallback("PUT", normalizeApiBase(baseUrl), token, listOf("/company-profile", "/company"), body)
            .map { parseCompanyProfile(unwrapObject(it)) }
    }

    // --- Low-level HTTP helpers ---
    private suspend fun <T> getListWithFallback(
        apiBase: String,
        token: String,
        paths: List<String>,
        mapper: (JsonObject) -> T
    ): Result<List<T>> {
        val result = executeWithPathFallback("GET", apiBase, token, paths, null)
        return result.map { elem ->
            extractArray(elem).mapNotNull { item ->
                (item as? JsonObject)?.let { runCatching { mapper(it) }.getOrNull() }
            }
        }
    }

    private suspend fun executeWithPathFallback(
        method: String,
        apiBase: String,
        token: String?,
        paths: List<String>,
        body: JsonObject?
    ): Result<JsonElement> {
        var lastResult: Result<JsonElement> = Result.failure(IOException("No endpoint configured"))
        for (path in paths) {
            val res = executeJsonRequest(method, "$apiBase$path", token, body)
            if (res.isSuccess) return res
            val msg = res.exceptionOrNull()?.message.orEmpty()
            lastResult = res
            // Only fall back on 404 Route Not Found
            if (!msg.contains("HTTP 404")) break
        }
        return lastResult
    }

    private suspend fun executeJsonRequest(
        method: String,
        url: String,
        token: String?,
        body: JsonObject?
    ): Result<JsonElement> = withContext(Dispatchers.IO) {
        try {
            val builder = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
            if (!token.isNullOrBlank()) {
                builder.header("Authorization", "Bearer $token")
            }

            val reqBody = body?.toString()?.toRequestBody(jsonMediaType)
            when (method) {
                "GET" -> builder.get()
                "POST" -> builder.post(reqBody ?: "{}".toRequestBody(jsonMediaType))
                "PUT" -> builder.put(reqBody ?: "{}".toRequestBody(jsonMediaType))
                "PATCH" -> builder.patch(reqBody ?: "{}".toRequestBody(jsonMediaType))
                "DELETE" -> if (reqBody != null) builder.delete(reqBody) else builder.delete()
                else -> builder.get()
            }

            client.newCall(builder.build()).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val serverMsg = runCatching {
                        val obj = json.parseToJsonElement(raw).jsonObject
                        obj.str("error", "message", "msg")
                    }.getOrNull().orEmpty()
                    val detail = serverMsg.ifBlank { "HTTP ${response.code}" }
                    return@withContext Result.failure(IOException("HTTP ${response.code}: $detail"))
                }
                if (raw.isBlank()) {
                    return@withContext Result.success(JsonObject(emptyMap()))
                }
                Result.success(json.parseToJsonElement(raw))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Resilient JSON Mappers (supports camelCase + snake_case + envelopes) ---
    private fun unwrapObject(element: JsonElement): JsonObject {
        val obj = element as? JsonObject ?: return JsonObject(emptyMap())
        val nested = obj["data"] as? JsonObject
        return nested ?: obj
    }

    private fun extractArray(element: JsonElement): JsonArray {
        if (element is JsonArray) return element
        if (element is JsonObject) {
            val candidateKeys = listOf(
                "data", "items", "results", "users", "customers", "vehicles",
                "mechanics", "jobCards", "job_cards", "spareParts", "spare_parts",
                "parts", "inventory", "invoices", "appointments"
            )
            for (k in candidateKeys) {
                val v = element[k]
                if (v is JsonArray) return v
                if (v is JsonObject) {
                    val inner = v["items"] ?: v["data"] ?: v["rows"]
                    if (inner is JsonArray) return inner
                }
            }
        }
        return JsonArray(emptyList())
    }

    private fun parseUser(o: JsonObject): UserEntity = UserEntity(
        id = o.lng("id") ?: 0L,
        name = o.str("name", "fullName", "full_name"),
        username = o.str("username", "email"),
        passwordHash = o.str("passwordHash", "password_hash", "password"),
        role = o.str("role").ifBlank { "customer" },
        status = o.str("status").ifBlank { "active" },
        ownerId = o.lng("ownerId", "owner_id"),
        mechanicId = o.lng("mechanicId", "mechanic_id")
    )

    private fun parseCustomer(o: JsonObject): CustomerEntity = CustomerEntity(
        id = o.lng("id") ?: 0L,
        name = o.str("name"),
        phone = o.str("phone", "phoneNumber", "phone_number"),
        email = o.str("email"),
        address = o.str("address")
    )

    private fun parseVehicle(o: JsonObject): VehicleEntity = VehicleEntity(
        id = o.lng("id") ?: 0L,
        customerId = o.lng("customerId", "customer_id") ?: 0L,
        plateNumber = o.str("plateNumber", "plate_number", "licensePlate", "license_plate"),
        manufacturer = o.str("manufacturer", "make"),
        model = o.str("model"),
        year = o.str("year"),
        mileage = o.intVal("mileage") ?: 0,
        color = o.str("color")
    )

    private fun parseMechanic(o: JsonObject): MechanicEntity = MechanicEntity(
        id = o.lng("id") ?: 0L,
        name = o.str("name"),
        specialization = o.str("specialization", "specialty").ifBlank { "General" },
        status = o.str("status").ifBlank { "available" },
        photoUri = o.str("photoUri", "photo_uri", "photo"),
        userId = o.lng("userId", "user_id")
    )

    private fun parseJobCard(o: JsonObject): JobCardEntity = JobCardEntity(
        id = o.lng("id") ?: 0L,
        vehicleId = o.lng("vehicleId", "vehicle_id") ?: 0L,
        problemDescription = o.str("problemDescription", "problem_description", "description"),
        priority = o.str("priority").ifBlank { "normal" },
        status = o.str("status").ifBlank { "created" },
        mechanicId = o.lng("mechanicId", "mechanic_id"),
        createdAt = o.timestamp("createdAt", "created_at")
    )

    private fun parseSparePart(o: JsonObject): SparePartEntity = SparePartEntity(
        id = o.lng("id") ?: 0L,
        name = o.str("name"),
        category = o.str("category").ifBlank { "Mechanical" },
        make = o.str("make", "manufacturer").ifBlank { "Generic" },
        model = o.str("model").ifBlank { "Generic Model" },
        year = o.str("year").ifBlank { "2024" },
        stock = o.intVal("stock", "quantity") ?: 0,
        price = o.dbl("price", "unitPrice", "unit_price") ?: 0.0
    )

    private fun parseInvoice(o: JsonObject): InvoiceEntity {
        val serviceItems = parseLineItems(o["serviceItems"] ?: o["service_items"] ?: o["services"])
        val partItems = parseLineItems(o["partItems"] ?: o["part_items"] ?: o["parts"])
        val payments = parsePayments(o["payments"])
        return InvoiceEntity(
            id = o.lng("id") ?: 0L,
            jobCardId = o.lng("jobCardId", "job_card_id") ?: 0L,
            serviceItemsJson = json.encodeToString(serviceItems),
            partItemsJson = json.encodeToString(partItems),
            laborCost = o.dbl("laborCost", "labor_cost") ?: 0.0,
            discount = o.dbl("discount") ?: 0.0,
            vatRate = o.dbl("vatRate", "vat_rate", "taxRate") ?: 15.0,
            totalAmount = o.dbl("totalAmount", "total_amount", "total") ?: 0.0,
            paidAmount = o.dbl("paidAmount", "paid_amount") ?: 0.0,
            status = o.str("status", "paymentStatus", "payment_status").ifBlank { "pending" },
            paymentMethod = o.str("paymentMethod", "payment_method").ifBlank { "Cash" },
            paymentsJson = json.encodeToString(payments),
            printCount = o.intVal("printCount", "print_count") ?: 0,
            createdAt = o.timestamp("createdAt", "created_at")
        )
    }

    private fun parseAppointment(o: JsonObject): AppointmentEntity = AppointmentEntity(
        id = o.lng("id") ?: 0L,
        customerId = o.lng("customerId", "customer_id") ?: 0L,
        vehicleId = o.lng("vehicleId", "vehicle_id") ?: 0L,
        date = o.str("date", "appointmentDate", "appointment_date"),
        time = o.str("time", "appointmentTime", "appointment_time"),
        serviceType = o.str("serviceType", "service_type", "service"),
        status = o.str("status").ifBlank { "scheduled" }
    )

    private fun parseCompanyProfile(o: JsonObject): CompanyProfileEntity = CompanyProfileEntity(
        id = 1,
        companyName = o.str("companyName", "company_name", "name"),
        logoUri = o.str("logoUri", "logo_uri", "logo"),
        address = o.str("address"),
        phone = o.str("phone"),
        email = o.str("email"),
        taxNumber = o.str("taxNumber", "tax_number", "tin"),
        registrationNumber = o.str("registrationNumber", "registration_number"),
        bankInformation = o.str("bankInformation", "bank_information", "bankDetails"),
        ownerManagerName = o.str("ownerManagerName", "owner_manager_name", "ownerName"),
        stampUri = o.str("stampUri", "stamp_uri", "stamp"),
        invoiceFooter = o.str("invoiceFooter", "invoice_footer", "footer")
    )

    private fun parseLineItems(element: JsonElement?): List<InvoiceLineItem> {
        val array = when (element) {
            is JsonArray -> element
            is JsonPrimitive -> runCatching { json.parseToJsonElement(element.content) as? JsonArray }.getOrNull()
            else -> null
        } ?: return emptyList()
        return array.mapNotNull { item ->
            val obj = item as? JsonObject ?: return@mapNotNull null
            InvoiceLineItem(
                description = obj.str("description", "name", "service"),
                quantity = obj.dbl("quantity", "qty") ?: 1.0,
                unitPrice = obj.dbl("unitPrice", "unit_price", "price") ?: 0.0,
                partNumber = obj.str("partNumber", "part_number", "partId", "part_id")
            )
        }
    }

    private fun parsePayments(element: JsonElement?): List<PaymentRecord> {
        val array = when (element) {
            is JsonArray -> element
            is JsonPrimitive -> runCatching { json.parseToJsonElement(element.content) as? JsonArray }.getOrNull()
            else -> null
        } ?: return emptyList()
        return array.mapIndexedNotNull { idx, item ->
            val obj = item as? JsonObject ?: return@mapIndexedNotNull null
            PaymentRecord(
                id = obj.str("id").ifBlank { "PAY-${idx + 1}" },
                receiptNumber = obj.str("receiptNumber", "receipt_number").ifBlank { "RCP-${idx + 1}" },
                amount = obj.dbl("amount") ?: 0.0,
                paymentMethod = obj.str("paymentMethod", "payment_method", "method").ifBlank { "Cash" },
                paidAt = obj.timestamp("paidAt", "paid_at", "date", "createdAt"),
                printCount = obj.intVal("printCount", "print_count") ?: 0
            )
        }
    }

    private fun encodeLineItemsArray(items: List<InvoiceLineItem>): JsonArray = buildJsonArray {
        items.forEach { item ->
            add(
                buildJsonObject {
                    put("description", item.description)
                    put("quantity", item.quantity)
                    put("unitPrice", item.unitPrice)
                    put("price", item.unitPrice)
                    if (item.partNumber.isNotBlank()) put("partNumber", item.partNumber)
                }
            )
        }
    }

    private fun encodePaymentsArray(items: List<PaymentRecord>): JsonArray = buildJsonArray {
        items.forEach { p ->
            add(
                buildJsonObject {
                    put("id", p.id)
                    put("receiptNumber", p.receiptNumber)
                    put("amount", p.amount)
                    put("paymentMethod", p.paymentMethod)
                    put("paidAt", p.paidAt)
                    put("printCount", p.printCount)
                }
            )
        }
    }

    private fun JsonObject.str(vararg keys: String): String {
        for (k in keys) {
            val v = this[k]
            if (v != null && v !is JsonNull && v is JsonPrimitive) {
                val c = v.content
                if (c != "null") return c
            }
        }
        return ""
    }

    private fun JsonObject.lng(vararg keys: String): Long? {
        for (k in keys) {
            val v = this[k]
            if (v is JsonPrimitive && v !is JsonNull) {
                v.longOrNull?.let { return it }
                v.content.toLongOrNull()?.let { return it }
            }
        }
        return null
    }

    private fun JsonObject.intVal(vararg keys: String): Int? {
        for (k in keys) {
            val v = this[k]
            if (v is JsonPrimitive && v !is JsonNull) {
                v.intOrNull?.let { return it }
                v.content.toIntOrNull()?.let { return it }
                v.doubleOrNull?.toInt()?.let { return it }
            }
        }
        return null
    }

    private fun JsonObject.dbl(vararg keys: String): Double? {
        for (k in keys) {
            val v = this[k]
            if (v is JsonPrimitive && v !is JsonNull) {
                v.doubleOrNull?.let { return it }
                v.content.toDoubleOrNull()?.let { return it }
            }
        }
        return null
    }

    private fun JsonObject.timestamp(vararg keys: String): Long {
        for (k in keys) {
            val v = this[k]
            if (v is JsonPrimitive && v !is JsonNull) {
                v.longOrNull?.let { return it }
                val raw = v.content
                raw.toLongOrNull()?.let { return it }
                parseIsoMillis(raw)?.let { return it }
            }
        }
        return System.currentTimeMillis()
    }

    private fun parseIsoMillis(iso: String): Long? {
        val formats = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd"
        )
        for (pattern in formats) {
            runCatching {
                val sdf = SimpleDateFormat(pattern, Locale.US)
                sdf.timeZone = TimeZone.getTimeZone("UTC")
                sdf.parse(iso)?.time
            }.getOrNull()?.let { return it }
        }
        return null
    }
}
