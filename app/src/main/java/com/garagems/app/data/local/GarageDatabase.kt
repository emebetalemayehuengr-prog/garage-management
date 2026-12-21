package com.garagems.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.garagems.app.data.model.JobCardStatus
import com.garagems.app.data.model.UserRole
import java.security.MessageDigest

@Database(
    entities = [
        UserEntity::class,
        CustomerEntity::class,
        VehicleEntity::class,
        MechanicEntity::class,
        JobCardEntity::class,
        SparePartEntity::class,
        InvoiceEntity::class,
        AppointmentEntity::class,
        AppNotificationEntity::class,
        CompanyProfileEntity::class,
        PendingSyncEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class GarageDatabase : RoomDatabase() {
    abstract fun garageDao(): GarageDao

    companion object {
        @Volatile
        private var INSTANCE: GarageDatabase? = null

        fun getInstance(context: Context): GarageDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GarageDatabase::class.java,
                    "garagems_database.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build().also { INSTANCE = it }
            }
        }

        fun hashPassword(plain: String): String {
            val bytes = MessageDigest.getInstance("SHA-256").digest(plain.toByteArray(Charsets.UTF_8))
            return bytes.joinToString("") { "%02x".format(it) }
        }

        suspend fun seedIfEmpty(dao: GarageDao) {
            if (dao.countUsers() > 0) return

            val ownerId = dao.insertUser(
                UserEntity(
                    name = "Garage Owner",
                    username = "owner",
                    passwordHash = hashPassword("owner123"),
                    role = UserRole.OWNER,
                    status = "active"
                )
            )
            dao.insertUser(
                UserEntity(
                    name = "Admin User",
                    username = "admin",
                    passwordHash = hashPassword("admin123"),
                    role = UserRole.ADMIN,
                    status = "active"
                )
            )
            val mechUserId = dao.insertUser(
                UserEntity(
                    name = "John Smith",
                    username = "mechanic",
                    passwordHash = hashPassword("mech123"),
                    role = UserRole.MECHANIC,
                    status = "active",
                    ownerId = ownerId
                )
            )
            val johnMechId = dao.insertMechanic(
                MechanicEntity(
                    name = "John Smith",
                    specialization = "General",
                    status = "available",
                    userId = mechUserId
                )
            )
            dao.updateUser(dao.getUserById(mechUserId)!!.copy(mechanicId = johnMechId))

            dao.insertUser(
                UserEntity(
                    name = "Finance Officer",
                    username = "finance",
                    passwordHash = hashPassword("fin123"),
                    role = UserRole.FINANCE,
                    status = "active",
                    ownerId = ownerId
                )
            )
            dao.insertUser(
                UserEntity(
                    name = "Inventory Manager",
                    username = "inventory",
                    passwordHash = hashPassword("inv123"),
                    role = UserRole.INVENTORY_MANAGER,
                    status = "active",
                    ownerId = ownerId
                )
            )

            dao.insertMechanic(MechanicEntity(name = "አበበ ክቡር", specialization = "Engine", status = "available"))
            dao.insertMechanic(MechanicEntity(name = "ማርታ መንገሻ", specialization = "Brakes", status = "available"))
            dao.insertMechanic(MechanicEntity(name = "ሰላም እሸቱ", specialization = "Electrical", status = "available"))
            dao.insertMechanic(MechanicEntity(name = "ዮሀንስ ታደሰ", specialization = "General", status = "available"))

            val customerId = dao.insertCustomer(
                CustomerEntity(
                    name = "Abebe Belew",
                    phone = "+251 911 789 809",
                    email = "abebe.belew@example.com",
                    address = "Bole, Addis Ababa"
                )
            )
            val vehicleId = dao.insertVehicle(
                VehicleEntity(
                    customerId = customerId,
                    plateNumber = "AA 2-45821",
                    manufacturer = "Toyota",
                    model = "Corolla",
                    year = "2018",
                    mileage = 84500,
                    color = "Silver"
                )
            )

            dao.insertJobCard(
                JobCardEntity(
                    vehicleId = vehicleId,
                    problemDescription = "Periodic 85,000 km engine oil & brake pad inspection",
                    priority = "normal",
                    status = JobCardStatus.ASSIGNED,
                    mechanicId = johnMechId
                )
            )

            dao.insertSpareParts(
                listOf(
                    SparePartEntity(name = "Oil Filter", category = "Mechanical", make = "Toyota", model = "Vitz", year = "2001", stock = 24, price = 650.0),
                    SparePartEntity(name = "Air Filter", category = "Mechanical", make = "Toyota", model = "Corolla", year = "2007", stock = 18, price = 890.0),
                    SparePartEntity(name = "Fuel Filter", category = "Mechanical", make = "Toyota", model = "Camry", year = "2015", stock = 7, price = 1450.0),
                    SparePartEntity(name = "Brake Pads (Front Set)", category = "Mechanical", make = "Toyota", model = "Corolla", year = "2015", stock = 6, price = 3200.0),
                    SparePartEntity(name = "Brake Rotor", category = "Mechanical", make = "Honda", model = "Civic", year = "2012", stock = 4, price = 5400.0),
                    SparePartEntity(name = "Spark Plug (Iridium)", category = "Mechanical", make = "Toyota", model = "Vitz", year = "2010", stock = 40, price = 420.0),
                    SparePartEntity(name = "Starter Motor", category = "Electric", make = "Toyota", model = "Corolla", year = "2012", stock = 3, price = 12500.0),
                    SparePartEntity(name = "Alternator", category = "Electric", make = "Hyundai", model = "Tucson", year = "2018", stock = 5, price = 14800.0),
                    SparePartEntity(name = "Engine Oil 5W-30 (4L)", category = "Mechanical", make = "Toyota", model = "Universal", year = "2024", stock = 32, price = 4800.0),
                    SparePartEntity(name = "Brake Fluid DOT-4", category = "Mechanical", make = "Honda", model = "Civic", year = "2020", stock = 15, price = 780.0),
                    SparePartEntity(name = "Timing Belt", category = "Mechanical", make = "Toyota", model = "Hilux", year = "2016", stock = 8, price = 4100.0),
                    SparePartEntity(name = "Headlight Bulb H4", category = "Electric", make = "Suzuki", model = "Dzire", year = "2021", stock = 22, price = 350.0)
                )
            )

            dao.upsertCompanyProfile(
                CompanyProfileEntity(
                    id = 1,
                    companyName = "GarageMS Auto Service Center",
                    address = "Bole Sub-City, Woreda 03, Addis Ababa",
                    phone = "+251 11 662 0000",
                    email = "service@garagems.local",
                    taxNumber = "TIN-0048291034",
                    registrationNumber = "BL-AA-2024-8821",
                    bankInformation = "Commercial Bank of Ethiopia\nAccount: 1000234567890",
                    ownerManagerName = "Garage Owner",
                    invoiceFooter = "Thank you for trusting GarageMS with your vehicle."
                )
            )

            dao.insertNotification(
                AppNotificationEntity(
                    title = "Welcome to GarageMS",
                    body = "Your mobile garage workspace is initialized with sample inventory, team, and company profile."
                )
            )
        }
    }
}
