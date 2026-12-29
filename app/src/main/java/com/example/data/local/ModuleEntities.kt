package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "accounts")
data class AccountEntity(
  @PrimaryKey val id: String,
  val name: String,
  val type: String, // CASH, BANK, WALLET
  val bankName: String = "",
  val cardLast4: String = "",
  val balance: Long = 0L,
  val currency: String = "تومان",
  val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "debts")
data class DebtEntity(
  @PrimaryKey val id: String,
  val partyName: String,
  val phone: String = "",
  val kind: String, // DEBT (بدهی ما) or CREDIT (طلب ما)
  val totalAmount: Long,
  val paidAmount: Long = 0L,
  val dueDateMillis: Long = 0L,
  val guarantee: String = "",
  val note: String = "",
  val isSettled: Boolean = false,
  val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "checks")
data class CheckEntity(
  @PrimaryKey val id: String,
  val direction: String, // RECEIVED (دریافتی) or ISSUED (پرداختی)
  val partyName: String,
  val bankName: String,
  val checkNumber: String,
  val amount: Long,
  val dueDateMillis: Long,
  val status: String = "PENDING", // PENDING, CLEARED, BOUNCED
  val note: String = "",
)

@Entity(tableName = "installments")
data class InstallmentEntity(
  @PrimaryKey val id: String,
  val title: String,
  val partyName: String,
  val direction: String, // PAYABLE or RECEIVABLE
  val installmentAmount: Long,
  val totalCount: Int,
  val paidCount: Int = 0,
  val nextDueDateMillis: Long,
  val note: String = "",
)

@Entity(tableName = "savings_goals")
data class SavingsGoalEntity(
  @PrimaryKey val id: String,
  val title: String,
  val targetAmount: Long,
  val currentAmount: Long = 0L,
  val deadlineMillis: Long = 0L,
  val colorHex: Long = 0xFF10B981L,
  val note: String = "",
)

@Entity(tableName = "inventory_items")
data class InventoryItemEntity(
  @PrimaryKey val id: String,
  val name: String,
  val sku: String = "",
  val barcode: String = "",
  val category: String = "عمومی",
  val warehouse: String = "انبار اصلی",
  val buyPrice: Long = 0L,
  val sellPrice: Long = 0L,
  val quantity: Int = 0,
  val minAlertQty: Int = 3,
  val soldCount: Int = 0,
  val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "invoices")
data class InvoiceEntity(
  @PrimaryKey val id: String,
  val invoiceNumber: String,
  val invoiceType: String, // SALE, PURCHASE, RETURN_SALE, RETURN_PURCHASE
  val partyName: String,
  val partyType: String, // CUSTOMER, SUPPLIER
  val storeName: String = "فروشگاه اصلی",
  val subtotal: Long,
  val discount: Long = 0L,
  val tax: Long = 0L,
  val total: Long,
  val isCredit: Boolean = false,
  val isOfficial: Boolean = false,
  val itemsSummary: String = "",
  val dateMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "vehicle_logs")
data class VehicleLogEntity(
  @PrimaryKey val id: String,
  val vehicleName: String = "خودرو اصلی",
  val logType: String, // INCOME, FUEL, REPAIR, INSURANCE, TIRE, SERVICE
  val amount: Long,
  val odometerKm: Int = 0,
  val nextServiceKm: Int = 0,
  val dateMillis: Long = System.currentTimeMillis(),
  val note: String = "",
)

@Entity(tableName = "employees")
data class EmployeeEntity(
  @PrimaryKey val id: String,
  val fullName: String,
  val role: String = "کارمند",
  val baseSalary: Long = 0L,
  val overtimePay: Long = 0L,
  val bonus: Long = 0L,
  val deductions: Long = 0L,
  val advance: Long = 0L,
  val leavesCount: Int = 0,
  val lastPaidMonth: String = "",
)

@Entity(tableName = "journal_entries")
data class JournalEntryEntity(
  @PrimaryKey val id: String,
  val dateMillis: Long = System.currentTimeMillis(),
  val description: String,
  val debitAccount: String,
  val creditAccount: String,
  val amount: Long,
  val costCenter: String = "عمومی",
  val isReversed: Boolean = false,
)

@Entity(tableName = "family_members")
data class FamilyMemberEntity(
  @PrimaryKey val id: String,
  val name: String,
  val role: String = "عضو خانواده",
  val monthlyIncome: Long = 0L,
  val monthlyExpense: Long = 0L,
  val sharePercent: Int = 50,
)

@Entity(tableName = "currencies")
data class CurrencyWalletEntity(
  @PrimaryKey val id: String,
  val code: String, // USD, EUR, AED, GOLD
  val titleFa: String,
  val symbol: String,
  val rateToBase: Double,
  val balance: Double = 0.0,
)

@Entity(tableName = "reminders")
data class ReminderEntity(
  @PrimaryKey val id: String,
  val title: String,
  val amount: Long = 0L,
  val dueDateMillis: Long,
  val category: String = "یادآوری",
  val isDone: Boolean = false,
)

@Entity(tableName = "custom_categories")
data class CustomCategoryEntity(
  @PrimaryKey val id: String,
  val name: String,
  val txType: String, // INCOME or EXPENSE
  val colorHex: Long = 0xFF06B6D4L,
)
