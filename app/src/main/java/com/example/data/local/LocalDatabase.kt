package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.TransactionRecord
import com.example.data.model.UserSettings
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Date

@Entity(tableName = "local_transactions")
data class LocalTransactionEntity(
  @PrimaryKey val id: String,
  val type: String,
  val amount: Long,
  val title: String,
  val category: String,
  val dateMillis: Long,
  val jalaliYear: Int,
  val jalaliMonth: Int,
  val jalaliDay: Int,
  val note: String?,
  val createdAtMillis: Long,
  val updatedAtMillis: Long,
) {
  fun toTransactionRecord(): TransactionRecord = TransactionRecord(
    id = id,
    type = type,
    amount = amount,
    title = title,
    category = category,
    dateMillis = dateMillis,
    jalaliYear = jalaliYear,
    jalaliMonth = jalaliMonth,
    jalaliDay = jalaliDay,
    note = note,
    createdAt = Timestamp(Date(createdAtMillis)),
    updatedAt = Timestamp(Date(updatedAtMillis)),
  )
}

@Entity(tableName = "local_settings")
data class LocalSettingsEntity(
  @PrimaryKey val id: Int = 1,
  val monthlyBudget: Long = 0L,
  val currency: String = "تومان",
  val updatedAtMillis: Long = System.currentTimeMillis(),
) {
  fun toUserSettings(): UserSettings = UserSettings(
    monthlyBudget = monthlyBudget,
    currency = currency,
    updatedAt = Timestamp(Date(updatedAtMillis)),
  )
}

@Dao
interface AccountingDao {
  @Query("SELECT * FROM local_transactions ORDER BY dateMillis DESC")
  fun observeTransactions(): Flow<List<LocalTransactionEntity>>

  @Query("SELECT * FROM local_transactions ORDER BY dateMillis DESC")
  suspend fun getAllTransactionsOnce(): List<LocalTransactionEntity>

  @Query("SELECT COUNT(*) FROM local_transactions")
  fun observeTransactionCount(): Flow<Int>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertTransaction(entity: LocalTransactionEntity)

  @Query("DELETE FROM local_transactions WHERE id = :id")
  suspend fun deleteTransactionById(id: String)

  @Query("SELECT * FROM local_settings WHERE id = 1")
  fun observeSettings(): Flow<LocalSettingsEntity?>

  @Query("SELECT * FROM local_settings WHERE id = 1")
  suspend fun getSettingsOnce(): LocalSettingsEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSettings(entity: LocalSettingsEntity)

  @Query("DELETE FROM local_settings")
  suspend fun clearSettings()
}

@Database(
  entities = [
    LocalTransactionEntity::class,
    LocalSettingsEntity::class,
    AccountEntity::class,
    DebtEntity::class,
    CheckEntity::class,
    InstallmentEntity::class,
    SavingsGoalEntity::class,
    InventoryItemEntity::class,
    InvoiceEntity::class,
    VehicleLogEntity::class,
    EmployeeEntity::class,
    JournalEntryEntity::class,
    FamilyMemberEntity::class,
    CurrencyWalletEntity::class,
    ReminderEntity::class,
    CustomCategoryEntity::class,
  ],
  version = 2,
  exportSchema = false,
)
abstract class HesabdarDatabase : RoomDatabase() {
  abstract fun accountingDao(): AccountingDao
  abstract fun moduleDao(): ModuleDao

  companion object {
    @Volatile
    private var INSTANCE: HesabdarDatabase? = null

    val MIGRATION_1_2 = object : Migration(1, 2) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """CREATE TABLE IF NOT EXISTS `accounts` (
            `id` TEXT NOT NULL PRIMARY KEY,
            `name` TEXT NOT NULL,
            `type` TEXT NOT NULL,
            `bankName` TEXT NOT NULL,
            `cardLast4` TEXT NOT NULL,
            `balance` INTEGER NOT NULL,
            `currency` TEXT NOT NULL,
            `updatedAtMillis` INTEGER NOT NULL
          )""",
        )
        db.execSQL(
          """CREATE TABLE IF NOT EXISTS `debts` (
            `id` TEXT NOT NULL PRIMARY KEY,
            `partyName` TEXT NOT NULL,
            `phone` TEXT NOT NULL,
            `kind` TEXT NOT NULL,
            `totalAmount` INTEGER NOT NULL,
            `paidAmount` INTEGER NOT NULL,
            `dueDateMillis` INTEGER NOT NULL,
            `guarantee` TEXT NOT NULL,
            `note` TEXT NOT NULL,
            `isSettled` INTEGER NOT NULL,
            `createdAtMillis` INTEGER NOT NULL
          )""",
        )
        db.execSQL(
          """CREATE TABLE IF NOT EXISTS `checks` (
            `id` TEXT NOT NULL PRIMARY KEY,
            `direction` TEXT NOT NULL,
            `partyName` TEXT NOT NULL,
            `bankName` TEXT NOT NULL,
            `checkNumber` TEXT NOT NULL,
            `amount` INTEGER NOT NULL,
            `dueDateMillis` INTEGER NOT NULL,
            `status` TEXT NOT NULL,
            `note` TEXT NOT NULL
          )""",
        )
        db.execSQL(
          """CREATE TABLE IF NOT EXISTS `installments` (
            `id` TEXT NOT NULL PRIMARY KEY,
            `title` TEXT NOT NULL,
            `partyName` TEXT NOT NULL,
            `direction` TEXT NOT NULL,
            `installmentAmount` INTEGER NOT NULL,
            `totalCount` INTEGER NOT NULL,
            `paidCount` INTEGER NOT NULL,
            `nextDueDateMillis` INTEGER NOT NULL,
            `note` TEXT NOT NULL
          )""",
        )
        db.execSQL(
          """CREATE TABLE IF NOT EXISTS `savings_goals` (
            `id` TEXT NOT NULL PRIMARY KEY,
            `title` TEXT NOT NULL,
            `targetAmount` INTEGER NOT NULL,
            `currentAmount` INTEGER NOT NULL,
            `deadlineMillis` INTEGER NOT NULL,
            `colorHex` INTEGER NOT NULL,
            `note` TEXT NOT NULL
          )""",
        )
        db.execSQL(
          """CREATE TABLE IF NOT EXISTS `inventory_items` (
            `id` TEXT NOT NULL PRIMARY KEY,
            `name` TEXT NOT NULL,
            `sku` TEXT NOT NULL,
            `barcode` TEXT NOT NULL,
            `category` TEXT NOT NULL,
            `warehouse` TEXT NOT NULL,
            `buyPrice` INTEGER NOT NULL,
            `sellPrice` INTEGER NOT NULL,
            `quantity` INTEGER NOT NULL,
            `minAlertQty` INTEGER NOT NULL,
            `soldCount` INTEGER NOT NULL,
            `updatedAtMillis` INTEGER NOT NULL
          )""",
        )
        db.execSQL(
          """CREATE TABLE IF NOT EXISTS `invoices` (
            `id` TEXT NOT NULL PRIMARY KEY,
            `invoiceNumber` TEXT NOT NULL,
            `invoiceType` TEXT NOT NULL,
            `partyName` TEXT NOT NULL,
            `partyType` TEXT NOT NULL,
            `storeName` TEXT NOT NULL,
            `subtotal` INTEGER NOT NULL,
            `discount` INTEGER NOT NULL,
            `tax` INTEGER NOT NULL,
            `total` INTEGER NOT NULL,
            `isCredit` INTEGER NOT NULL,
            `isOfficial` INTEGER NOT NULL,
            `itemsSummary` TEXT NOT NULL,
            `dateMillis` INTEGER NOT NULL
          )""",
        )
        db.execSQL(
          """CREATE TABLE IF NOT EXISTS `vehicle_logs` (
            `id` TEXT NOT NULL PRIMARY KEY,
            `vehicleName` TEXT NOT NULL,
            `logType` TEXT NOT NULL,
            `amount` INTEGER NOT NULL,
            `odometerKm` INTEGER NOT NULL,
            `nextServiceKm` INTEGER NOT NULL,
            `dateMillis` INTEGER NOT NULL,
            `note` TEXT NOT NULL
          )""",
        )
        db.execSQL(
          """CREATE TABLE IF NOT EXISTS `employees` (
            `id` TEXT NOT NULL PRIMARY KEY,
            `fullName` TEXT NOT NULL,
            `role` TEXT NOT NULL,
            `baseSalary` INTEGER NOT NULL,
            `overtimePay` INTEGER NOT NULL,
            `bonus` INTEGER NOT NULL,
            `deductions` INTEGER NOT NULL,
            `advance` INTEGER NOT NULL,
            `leavesCount` INTEGER NOT NULL,
            `lastPaidMonth` TEXT NOT NULL
          )""",
        )
        db.execSQL(
          """CREATE TABLE IF NOT EXISTS `journal_entries` (
            `id` TEXT NOT NULL PRIMARY KEY,
            `dateMillis` INTEGER NOT NULL,
            `description` TEXT NOT NULL,
            `debitAccount` TEXT NOT NULL,
            `creditAccount` TEXT NOT NULL,
            `amount` INTEGER NOT NULL,
            `costCenter` TEXT NOT NULL,
            `isReversed` INTEGER NOT NULL
          )""",
        )
        db.execSQL(
          """CREATE TABLE IF NOT EXISTS `family_members` (
            `id` TEXT NOT NULL PRIMARY KEY,
            `name` TEXT NOT NULL,
            `role` TEXT NOT NULL,
            `monthlyIncome` INTEGER NOT NULL,
            `monthlyExpense` INTEGER NOT NULL,
            `sharePercent` INTEGER NOT NULL
          )""",
        )
        db.execSQL(
          """CREATE TABLE IF NOT EXISTS `currencies` (
            `id` TEXT NOT NULL PRIMARY KEY,
            `code` TEXT NOT NULL,
            `titleFa` TEXT NOT NULL,
            `symbol` TEXT NOT NULL,
            `rateToBase` REAL NOT NULL,
            `balance` REAL NOT NULL
          )""",
        )
        db.execSQL(
          """CREATE TABLE IF NOT EXISTS `reminders` (
            `id` TEXT NOT NULL PRIMARY KEY,
            `title` TEXT NOT NULL,
            `amount` INTEGER NOT NULL,
            `dueDateMillis` INTEGER NOT NULL,
            `category` TEXT NOT NULL,
            `isDone` INTEGER NOT NULL
          )""",
        )
        db.execSQL(
          """CREATE TABLE IF NOT EXISTS `custom_categories` (
            `id` TEXT NOT NULL PRIMARY KEY,
            `name` TEXT NOT NULL,
            `txType` TEXT NOT NULL,
            `colorHex` INTEGER NOT NULL
          )""",
        )
      }
    }

    fun getInstance(context: Context): HesabdarDatabase =
      INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          HesabdarDatabase::class.java,
          "hesabdar_local.db",
        )
          .addMigrations(MIGRATION_1_2)
          .build()
          .also { INSTANCE = it }
      }
  }
}

class LocalAccountingRepository(private val dao: AccountingDao) {
  fun observeTransactions(): Flow<List<TransactionRecord>> =
    dao.observeTransactions().map { list -> list.map { it.toTransactionRecord() } }

  fun observeTransactionCount(): Flow<Int> = dao.observeTransactionCount()

  fun observeSettings(): Flow<UserSettings> =
    dao.observeSettings().map { entity -> entity?.toUserSettings() ?: UserSettings() }

  suspend fun getAllLocalTransactions(): List<LocalTransactionEntity> =
    dao.getAllTransactionsOnce()

  suspend fun getLocalSettingsOnce(): LocalSettingsEntity? =
    dao.getSettingsOnce()

  suspend fun saveLocalTransaction(entity: LocalTransactionEntity) {
    dao.upsertTransaction(entity)
  }

  suspend fun deleteLocalTransaction(id: String) {
    dao.deleteTransactionById(id)
  }

  suspend fun saveLocalSettings(monthlyBudget: Long, currency: String) {
    val safeCurrency = if (currency == "ریال") "ریال" else "تومان"
    dao.upsertSettings(
      LocalSettingsEntity(
        id = 1,
        monthlyBudget = monthlyBudget.coerceAtLeast(0L),
        currency = safeCurrency,
        updatedAtMillis = System.currentTimeMillis(),
      ),
    )
  }

  suspend fun clearLocalSettings() {
    dao.clearSettings()
  }
}
