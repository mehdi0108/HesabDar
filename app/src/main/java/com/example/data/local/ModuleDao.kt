package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ModuleDao {
  // Accounts
  @Query("SELECT * FROM accounts ORDER BY updatedAtMillis DESC")
  fun observeAccounts(): Flow<List<AccountEntity>>
  @Query("SELECT * FROM accounts")
  suspend fun getAccountsOnce(): List<AccountEntity>
  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAccount(entity: AccountEntity)
  @Query("DELETE FROM accounts WHERE id = :id")
  suspend fun deleteAccount(id: String)

  // Debts & Credits
  @Query("SELECT * FROM debts ORDER BY isSettled ASC, dueDateMillis ASC")
  fun observeDebts(): Flow<List<DebtEntity>>
  @Query("SELECT * FROM debts")
  suspend fun getDebtsOnce(): List<DebtEntity>
  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertDebt(entity: DebtEntity)
  @Query("DELETE FROM debts WHERE id = :id")
  suspend fun deleteDebt(id: String)

  // Checks
  @Query("SELECT * FROM checks ORDER BY dueDateMillis ASC")
  fun observeChecks(): Flow<List<CheckEntity>>
  @Query("SELECT * FROM checks")
  suspend fun getChecksOnce(): List<CheckEntity>
  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCheck(entity: CheckEntity)
  @Query("DELETE FROM checks WHERE id = :id")
  suspend fun deleteCheck(id: String)

  // Installments
  @Query("SELECT * FROM installments ORDER BY nextDueDateMillis ASC")
  fun observeInstallments(): Flow<List<InstallmentEntity>>
  @Query("SELECT * FROM installments")
  suspend fun getInstallmentsOnce(): List<InstallmentEntity>
  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertInstallment(entity: InstallmentEntity)
  @Query("DELETE FROM installments WHERE id = :id")
  suspend fun deleteInstallment(id: String)

  // Savings Goals
  @Query("SELECT * FROM savings_goals ORDER BY title ASC")
  fun observeSavingsGoals(): Flow<List<SavingsGoalEntity>>
  @Query("SELECT * FROM savings_goals")
  suspend fun getSavingsGoalsOnce(): List<SavingsGoalEntity>
  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSavingsGoal(entity: SavingsGoalEntity)
  @Query("DELETE FROM savings_goals WHERE id = :id")
  suspend fun deleteSavingsGoal(id: String)

  // Inventory
  @Query("SELECT * FROM inventory_items ORDER BY updatedAtMillis DESC")
  fun observeInventory(): Flow<List<InventoryItemEntity>>
  @Query("SELECT * FROM inventory_items")
  suspend fun getInventoryOnce(): List<InventoryItemEntity>
  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertInventoryItem(entity: InventoryItemEntity)
  @Query("DELETE FROM inventory_items WHERE id = :id")
  suspend fun deleteInventoryItem(id: String)

  // Invoices
  @Query("SELECT * FROM invoices ORDER BY dateMillis DESC")
  fun observeInvoices(): Flow<List<InvoiceEntity>>
  @Query("SELECT * FROM invoices")
  suspend fun getInvoicesOnce(): List<InvoiceEntity>
  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertInvoice(entity: InvoiceEntity)
  @Query("DELETE FROM invoices WHERE id = :id")
  suspend fun deleteInvoice(id: String)

  // Vehicle Logs
  @Query("SELECT * FROM vehicle_logs ORDER BY dateMillis DESC")
  fun observeVehicleLogs(): Flow<List<VehicleLogEntity>>
  @Query("SELECT * FROM vehicle_logs")
  suspend fun getVehicleLogsOnce(): List<VehicleLogEntity>
  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertVehicleLog(entity: VehicleLogEntity)
  @Query("DELETE FROM vehicle_logs WHERE id = :id")
  suspend fun deleteVehicleLog(id: String)

  // Employees & Payroll
  @Query("SELECT * FROM employees ORDER BY fullName ASC")
  fun observeEmployees(): Flow<List<EmployeeEntity>>
  @Query("SELECT * FROM employees")
  suspend fun getEmployeesOnce(): List<EmployeeEntity>
  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertEmployee(entity: EmployeeEntity)
  @Query("DELETE FROM employees WHERE id = :id")
  suspend fun deleteEmployee(id: String)

  // Double-entry Journal
  @Query("SELECT * FROM journal_entries ORDER BY dateMillis DESC")
  fun observeJournalEntries(): Flow<List<JournalEntryEntity>>
  @Query("SELECT * FROM journal_entries")
  suspend fun getJournalEntriesOnce(): List<JournalEntryEntity>
  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertJournalEntry(entity: JournalEntryEntity)
  @Query("DELETE FROM journal_entries WHERE id = :id")
  suspend fun deleteJournalEntry(id: String)

  // Family Members
  @Query("SELECT * FROM family_members ORDER BY name ASC")
  fun observeFamilyMembers(): Flow<List<FamilyMemberEntity>>
  @Query("SELECT * FROM family_members")
  suspend fun getFamilyMembersOnce(): List<FamilyMemberEntity>
  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertFamilyMember(entity: FamilyMemberEntity)
  @Query("DELETE FROM family_members WHERE id = :id")
  suspend fun deleteFamilyMember(id: String)

  // Currencies
  @Query("SELECT * FROM currencies ORDER BY code ASC")
  fun observeCurrencies(): Flow<List<CurrencyWalletEntity>>
  @Query("SELECT * FROM currencies")
  suspend fun getCurrenciesOnce(): List<CurrencyWalletEntity>
  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCurrency(entity: CurrencyWalletEntity)
  @Query("DELETE FROM currencies WHERE id = :id")
  suspend fun deleteCurrency(id: String)

  // Reminders
  @Query("SELECT * FROM reminders ORDER BY isDone ASC, dueDateMillis ASC")
  fun observeReminders(): Flow<List<ReminderEntity>>
  @Query("SELECT * FROM reminders")
  suspend fun getRemindersOnce(): List<ReminderEntity>
  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertReminder(entity: ReminderEntity)
  @Query("DELETE FROM reminders WHERE id = :id")
  suspend fun deleteReminder(id: String)

  // Custom Categories
  @Query("SELECT * FROM custom_categories ORDER BY name ASC")
  fun observeCustomCategories(): Flow<List<CustomCategoryEntity>>
  @Query("SELECT * FROM custom_categories")
  suspend fun getCustomCategoriesOnce(): List<CustomCategoryEntity>
  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCustomCategory(entity: CustomCategoryEntity)
  @Query("DELETE FROM custom_categories WHERE id = :id")
  suspend fun deleteCustomCategory(id: String)
}
