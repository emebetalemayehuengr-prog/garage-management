package com.garagems.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface GarageDao {
    @Query("SELECT * FROM users ORDER BY id DESC")
    fun observeUsers(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE LOWER(username) = LOWER(:username) LIMIT 1")
    suspend fun getUserByUsername(username: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getUserById(id: Long): UserEntity?

    @Query("SELECT COUNT(*) FROM users")
    suspend fun countUsers(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserEntity): Long

    @Update
    suspend fun updateUser(user: UserEntity)

    @Delete
    suspend fun deleteUser(user: UserEntity)

    @Query("SELECT * FROM customers ORDER BY id DESC")
    fun observeCustomers(): Flow<List<CustomerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomer(customer: CustomerEntity): Long

    @Update
    suspend fun updateCustomer(customer: CustomerEntity)

    @Query("DELETE FROM customers WHERE id = :id")
    suspend fun deleteCustomerById(id: Long)

    @Query("SELECT * FROM vehicles ORDER BY id DESC")
    fun observeVehicles(): Flow<List<VehicleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVehicle(vehicle: VehicleEntity): Long

    @Update
    suspend fun updateVehicle(vehicle: VehicleEntity)

    @Query("DELETE FROM vehicles WHERE id = :id")
    suspend fun deleteVehicleById(id: Long)

    @Query("SELECT * FROM mechanics ORDER BY id DESC")
    fun observeMechanics(): Flow<List<MechanicEntity>>

    @Query("SELECT * FROM mechanics WHERE id = :id LIMIT 1")
    suspend fun getMechanicById(id: Long): MechanicEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMechanic(mechanic: MechanicEntity): Long

    @Update
    suspend fun updateMechanic(mechanic: MechanicEntity)

    @Query("DELETE FROM mechanics WHERE id = :id")
    suspend fun deleteMechanicById(id: Long)

    @Query("SELECT * FROM job_cards ORDER BY id DESC")
    fun observeJobCards(): Flow<List<JobCardEntity>>

    @Query("SELECT * FROM job_cards WHERE id = :id LIMIT 1")
    suspend fun getJobCardById(id: Long): JobCardEntity?

    @Query("SELECT COUNT(*) FROM job_cards WHERE mechanicId = :mechanicId AND status != 'delivered'")
    suspend fun countActiveJobsForMechanic(mechanicId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJobCard(jobCard: JobCardEntity): Long

    @Update
    suspend fun updateJobCard(jobCard: JobCardEntity)

    @Query("SELECT * FROM spare_parts ORDER BY name ASC")
    fun observeSpareParts(): Flow<List<SparePartEntity>>

    @Query("SELECT * FROM spare_parts WHERE id = :id LIMIT 1")
    suspend fun getSparePartById(id: Long): SparePartEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSparePart(part: SparePartEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSpareParts(parts: List<SparePartEntity>)

    @Update
    suspend fun updateSparePart(part: SparePartEntity)

    @Query("DELETE FROM spare_parts WHERE id = :id")
    suspend fun deleteSparePartById(id: Long)

    @Query("SELECT * FROM invoices ORDER BY id DESC")
    fun observeInvoices(): Flow<List<InvoiceEntity>>

    @Query("SELECT * FROM invoices WHERE id = :id LIMIT 1")
    suspend fun getInvoiceById(id: Long): InvoiceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoice(invoice: InvoiceEntity): Long

    @Update
    suspend fun updateInvoice(invoice: InvoiceEntity)

    @Query("SELECT * FROM appointments ORDER BY date ASC, time ASC")
    fun observeAppointments(): Flow<List<AppointmentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAppointment(appointment: AppointmentEntity): Long

    @Update
    suspend fun updateAppointment(appointment: AppointmentEntity)

    @Query("DELETE FROM appointments WHERE id = :id")
    suspend fun deleteAppointmentById(id: Long)

    @Query("SELECT * FROM notifications ORDER BY createdAt DESC")
    fun observeNotifications(): Flow<List<AppNotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: AppNotificationEntity): Long

    @Query("UPDATE notifications SET read = 1 WHERE id = :id")
    suspend fun markNotificationRead(id: Long)

    @Query("UPDATE notifications SET read = 1")
    suspend fun markAllNotificationsRead()

    @Query("SELECT * FROM company_profile WHERE id = 1 LIMIT 1")
    fun observeCompanyProfile(): Flow<CompanyProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCompanyProfile(profile: CompanyProfileEntity)

    @Query("SELECT COUNT(*) FROM pending_sync")
    fun observePendingSyncCount(): Flow<Int>

    @Query("SELECT * FROM pending_sync ORDER BY id ASC")
    suspend fun getPendingSyncItems(): List<PendingSyncEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPendingSync(item: PendingSyncEntity): Long

    @Query("DELETE FROM pending_sync WHERE id = :id")
    suspend fun deletePendingSyncById(id: Long)

    @Query("DELETE FROM pending_sync")
    suspend fun clearPendingSync()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUsers(items: List<UserEntity>)

    @Query("DELETE FROM users")
    suspend fun clearUsers()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomers(items: List<CustomerEntity>)

    @Query("DELETE FROM customers")
    suspend fun clearCustomers()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVehicles(items: List<VehicleEntity>)

    @Query("DELETE FROM vehicles")
    suspend fun clearVehicles()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMechanics(items: List<MechanicEntity>)

    @Query("DELETE FROM mechanics")
    suspend fun clearMechanics()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJobCards(items: List<JobCardEntity>)

    @Query("DELETE FROM job_cards")
    suspend fun clearJobCards()

    @Query("DELETE FROM spare_parts")
    suspend fun clearSpareParts()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInvoices(items: List<InvoiceEntity>)

    @Query("DELETE FROM invoices")
    suspend fun clearInvoices()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAppointments(items: List<AppointmentEntity>)

    @Query("DELETE FROM appointments")
    suspend fun clearAppointments()

    @androidx.room.Transaction
    suspend fun replaceSyncedUsers(items: List<UserEntity>) {
        clearUsers()
        if (items.isNotEmpty()) upsertUsers(items)
    }

    @androidx.room.Transaction
    suspend fun replaceSyncedCustomers(items: List<CustomerEntity>) {
        clearCustomers()
        if (items.isNotEmpty()) upsertCustomers(items)
    }

    @androidx.room.Transaction
    suspend fun replaceSyncedVehicles(items: List<VehicleEntity>) {
        clearVehicles()
        if (items.isNotEmpty()) upsertVehicles(items)
    }

    @androidx.room.Transaction
    suspend fun replaceSyncedMechanics(items: List<MechanicEntity>) {
        clearMechanics()
        if (items.isNotEmpty()) upsertMechanics(items)
    }

    @androidx.room.Transaction
    suspend fun replaceSyncedJobCards(items: List<JobCardEntity>) {
        clearJobCards()
        if (items.isNotEmpty()) upsertJobCards(items)
    }

    @androidx.room.Transaction
    suspend fun replaceSyncedSpareParts(items: List<SparePartEntity>) {
        clearSpareParts()
        if (items.isNotEmpty()) insertSpareParts(items)
    }

    @androidx.room.Transaction
    suspend fun replaceSyncedInvoices(items: List<InvoiceEntity>) {
        clearInvoices()
        if (items.isNotEmpty()) upsertInvoices(items)
    }

    @androidx.room.Transaction
    suspend fun replaceSyncedAppointments(items: List<AppointmentEntity>) {
        clearAppointments()
        if (items.isNotEmpty()) upsertAppointments(items)
    }
}
