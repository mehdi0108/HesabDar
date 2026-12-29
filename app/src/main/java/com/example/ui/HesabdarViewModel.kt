package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccountingRepository
import com.example.data.local.LocalAccountingRepository
import com.example.data.local.LocalTransactionEntity
import com.example.data.model.CategorySummary
import com.example.data.model.DailyPoint
import com.example.data.model.MonthComparisonPoint
import com.example.data.model.TransactionCategory
import com.example.data.model.TransactionRecord
import com.example.data.model.TransactionType
import com.example.data.model.UiState
import com.example.data.model.UserSettings
import com.example.util.JalaliCalendar
import com.example.util.JalaliDate
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

enum class DashboardTab(val labelFa: String) {
  DASHBOARD("داشبورد"),
  DAILY("روزانه"),
  REPORTS("گزارش"),
  MODULES("امکانات"),
}

data class MonthlyDashboardStats(
  val selectedMonth: JalaliDate,
  val totalIncome: Long,
  val totalExpense: Long,
  val netBalance: Long,
  val savingsRatePercent: Int,
  val expenseByCategory: List<CategorySummary>,
  val incomeByCategory: List<CategorySummary>,
  val recentTransactions: List<TransactionRecord>,
  val monthTransactions: List<TransactionRecord>,
  val dailyExpensePoints: List<DailyPoint>,
  val sixMonthComparison: List<MonthComparisonPoint>,
  val averageDailyExpense: Long,
  val topExpenseDay: Pair<Int, Long>?,
)

class HesabdarViewModel(
  private val localRepository: LocalAccountingRepository,
  private val cloudRepository: AccountingRepository,
  private val currentUserId: String?,
) : ViewModel() {

  val isCloudMode: Boolean get() = !currentUserId.isNullOrBlank()

  private val _selectedMonth = MutableStateFlow(JalaliCalendar.today())
  val selectedMonth: StateFlow<JalaliDate> = _selectedMonth.asStateFlow()

  private val _activeTab = MutableStateFlow(DashboardTab.DASHBOARD)
  val activeTab: StateFlow<DashboardTab> = _activeTab.asStateFlow()

  private val _searchQuery = MutableStateFlow("")
  val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

  private val _dailyTypeFilter = MutableStateFlow<TransactionType?>(null)
  val dailyTypeFilter: StateFlow<TransactionType?> = _dailyTypeFilter.asStateFlow()

  private val _dailyCategoryFilter = MutableStateFlow<TransactionCategory?>(null)
  val dailyCategoryFilter: StateFlow<TransactionCategory?> = _dailyCategoryFilter.asStateFlow()

  private val _isSaving = MutableStateFlow(false)
  val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

  private val _isSyncing = MutableStateFlow(false)
  val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

  private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 6)
  val messages: SharedFlow<String> = _messages.asSharedFlow()

  val localPendingCount: StateFlow<Int> = localRepository.observeTransactionCount()
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = 0,
    )

  val transactionsState: StateFlow<UiState<List<TransactionRecord>>> =
    if (!currentUserId.isNullOrBlank()) {
      cloudRepository.observeTransactions(currentUserId)
        .map<List<TransactionRecord>, UiState<List<TransactionRecord>>> { UiState.Success(it) }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val rootError = firestoreError ?: error
          Log.w(TAG, "Error observing cloud transactions", rootError)
          emit(UiState.Error(rootError.localizedMessage ?: "خطا در دریافت تراکنش‌های ابری"))
        }
        .stateIn(
          scope = viewModelScope,
          started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
          initialValue = UiState.Loading,
        )
    } else {
      localRepository.observeTransactions()
        .map<List<TransactionRecord>, UiState<List<TransactionRecord>>> { UiState.Success(it) }
        .catch { error ->
          if (error is CancellationException) throw error
          Log.w(TAG, "Error observing local transactions", error)
          emit(UiState.Error("خطا در خواندن اطلاعات محلی"))
        }
        .stateIn(
          scope = viewModelScope,
          started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
          initialValue = UiState.Loading,
        )
    }

  val settingsState: StateFlow<UserSettings> =
    if (!currentUserId.isNullOrBlank()) {
      cloudRepository.observeSettings(currentUserId)
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          Log.w(TAG, "Error observing cloud settings", firestoreError ?: error)
          emit(UserSettings())
        }
        .stateIn(
          scope = viewModelScope,
          started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
          initialValue = UserSettings(),
        )
    } else {
      localRepository.observeSettings()
        .catch { error ->
          if (error is CancellationException) throw error
          emit(UserSettings())
        }
        .stateIn(
          scope = viewModelScope,
          started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
          initialValue = UserSettings(),
        )
    }

  val monthlyStats: StateFlow<MonthlyDashboardStats> =
    combine(transactionsState, selectedMonth) { state, month ->
      val list = (state as? UiState.Success)?.data.orEmpty()
      computeMonthlyStats(list, month)
    }
      .flowOn(Dispatchers.Default)
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = computeMonthlyStats(emptyList(), _selectedMonth.value),
      )

  init {
    // Whenever a user enters cloud mode (e.g. just signed in inside Settings),
    // automatically migrate any existing local Room transactions & settings into their email account.
    if (!currentUserId.isNullOrBlank()) {
      syncLocalDataToCloud()
    }
  }

  fun syncLocalDataToCloud() {
    val uid = currentUserId ?: return
    if (_isSyncing.value) return

    viewModelScope.launch {
      _isSyncing.value = true
      try {
        val localItems = localRepository.getAllLocalTransactions()
        var uploadedCount = 0
        var failedCount = 0

        for (item in localItems) {
          val res = cloudRepository.importLocalTransaction(uid, item)
          if (res.isSuccess) {
            localRepository.deleteLocalTransaction(item.id)
            uploadedCount++
          } else {
            failedCount++
          }
        }

        val localSettings = localRepository.getLocalSettingsOnce()
        var settingsImported = false
        if (localSettings != null) {
          val sRes = cloudRepository.importLocalSettingsIfCloudEmpty(
            uid,
            localSettings.monthlyBudget,
            localSettings.currency,
          )
          if (sRes.isSuccess) {
            settingsImported = sRes.getOrDefault(false)
            localRepository.clearLocalSettings()
          }
        }

        when {
          uploadedCount > 0 && failedCount == 0 ->
            _messages.tryEmit("${JalaliCalendar.toPersianDigits(uploadedCount)} تراکنش محلی به حساب ابری شما منتقل شد")
          uploadedCount > 0 && failedCount > 0 ->
            _messages.tryEmit("${JalaliCalendar.toPersianDigits(uploadedCount)} تراکنش منتقل شد، ${JalaliCalendar.toPersianDigits(failedCount)} مورد نیاز به تلاش مجدد دارد")
          failedCount > 0 ->
            _messages.tryEmit("خطا در انتقال برخی تراکنش‌ها به فضای ابری")
          settingsImported ->
            _messages.tryEmit("تنظیمات بودجه شما به فضای ابری منتقل شد")
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Migration to cloud failed", e)
        _messages.tryEmit("خطا در همگام‌سازی با فضای ابری")
      } finally {
        _isSyncing.value = false
      }
    }
  }

  fun setTab(tab: DashboardTab) {
    _activeTab.value = tab
  }

  fun shiftMonth(delta: Int) {
    _selectedMonth.value = _selectedMonth.value.shiftMonths(delta)
  }

  fun resetToCurrentMonth() {
    _selectedMonth.value = JalaliCalendar.today()
  }

  fun setSearchQuery(query: String) {
    _searchQuery.value = query
  }

  fun setDailyTypeFilter(type: TransactionType?) {
    _dailyTypeFilter.value = type
    if (type != null && _dailyCategoryFilter.value?.txType != type) {
      _dailyCategoryFilter.value = null
    }
  }

  fun setDailyCategoryFilter(category: TransactionCategory?) {
    _dailyCategoryFilter.value = if (_dailyCategoryFilter.value == category) null else category
  }

  fun saveTransaction(
    editingId: String?,
    type: TransactionType,
    amount: Long,
    title: String,
    category: TransactionCategory,
    jalaliDate: JalaliDate,
    note: String,
    onSuccess: () -> Unit,
  ) {
    if (_isSaving.value) return
    val cleanTitle = title.trim()
    if (amount <= 0L) {
      _messages.tryEmit("لطفاً مبلغ معتبری وارد کنید")
      return
    }
    if (cleanTitle.isEmpty()) {
      _messages.tryEmit("لطفاً عنوان تراکنش را وارد کنید")
      return
    }

    viewModelScope.launch {
      _isSaving.value = true
      val millis = JalaliCalendar.toMillis(jalaliDate)
      val uid = currentUserId

      if (!uid.isNullOrBlank()) {
        val result = if (editingId.isNullOrBlank()) {
          cloudRepository.addTransaction(
            userId = uid,
            type = type,
            amount = amount,
            title = cleanTitle,
            category = category,
            dateMillis = millis,
            jalaliDate = jalaliDate,
            note = note.ifBlank { null },
          )
        } else {
          cloudRepository.updateTransaction(
            userId = uid,
            transactionId = editingId,
            type = type,
            amount = amount,
            title = cleanTitle,
            category = category,
            dateMillis = millis,
            jalaliDate = jalaliDate,
            note = note.ifBlank { null },
          )
        }
        _isSaving.value = false
        result.fold(
          onSuccess = {
            _messages.tryEmit(
              if (editingId.isNullOrBlank()) "${type.labelFa} در فضای ابری ثبت شد"
              else "تراکنش با موفقیت ویرایش شد",
            )
            onSuccess()
          },
          onFailure = { error ->
            _messages.tryEmit(error.localizedMessage ?: "خطا در ذخیره‌سازی ابری")
          },
        )
      } else {
        try {
          val now = System.currentTimeMillis()
          val id = editingId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
          localRepository.saveLocalTransaction(
            LocalTransactionEntity(
              id = id,
              type = type.name,
              amount = amount,
              title = cleanTitle,
              category = category.name,
              dateMillis = millis,
              jalaliYear = jalaliDate.year,
              jalaliMonth = jalaliDate.month,
              jalaliDay = jalaliDate.day,
              note = note.trim().take(300).ifBlank { null },
              createdAtMillis = now,
              updatedAtMillis = now,
            ),
          )
          _messages.tryEmit(
            if (editingId.isNullOrBlank()) "${type.labelFa} روی دستگاه ذخیره شد"
            else "تراکنش ویرایش شد",
          )
          onSuccess()
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          _messages.tryEmit("خطا در ذخیره محلی")
        } finally {
          _isSaving.value = false
        }
      }
    }
  }

  fun deleteTransaction(transactionId: String, onSuccess: () -> Unit = {}) {
    viewModelScope.launch {
      _isSaving.value = true
      val uid = currentUserId
      if (!uid.isNullOrBlank()) {
        val result = cloudRepository.deleteTransaction(uid, transactionId)
        _isSaving.value = false
        result.fold(
          onSuccess = {
            _messages.tryEmit("تراکنش حذف شد")
            onSuccess()
          },
          onFailure = { error ->
            _messages.tryEmit(error.localizedMessage ?: "خطا در حذف تراکنش")
          },
        )
      } else {
        try {
          localRepository.deleteLocalTransaction(transactionId)
          _messages.tryEmit("تراکنش حذف شد")
          onSuccess()
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          _messages.tryEmit("خطا در حذف محلی")
        } finally {
          _isSaving.value = false
        }
      }
    }
  }

  fun saveSettings(monthlyBudget: Long, currency: String, onSuccess: () -> Unit) {
    viewModelScope.launch {
      _isSaving.value = true
      val uid = currentUserId
      if (!uid.isNullOrBlank()) {
        val result = cloudRepository.saveSettings(uid, monthlyBudget.coerceAtLeast(0L), currency)
        _isSaving.value = false
        result.fold(
          onSuccess = {
            _messages.tryEmit("تنظیمات بودجه در فضای ابری ذخیره شد")
            onSuccess()
          },
          onFailure = { error ->
            _messages.tryEmit(error.localizedMessage ?: "خطا در ذخیره تنظیمات")
          },
        )
      } else {
        try {
          localRepository.saveLocalSettings(monthlyBudget.coerceAtLeast(0L), currency)
          _messages.tryEmit("تنظیمات بودجه روی دستگاه ذخیره شد")
          onSuccess()
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          _messages.tryEmit("خطا در ذخیره تنظیمات محلی")
        } finally {
          _isSaving.value = false
        }
      }
    }
  }

  fun updateCurrency(currency: String) {
    val currentBudget = settingsState.value.monthlyBudget
    saveSettings(currentBudget, currency) {}
  }

  fun computeMonthlyStats(
    allTransactions: List<TransactionRecord>,
    month: JalaliDate,
  ): MonthlyDashboardStats {
    val byYearMonth = allTransactions.groupBy { it.jalaliYear to it.jalaliMonth }
    val monthTxs = byYearMonth[month.year to month.month].orEmpty().sortedWith(
      compareByDescending<TransactionRecord> { it.jalaliDay }
        .thenByDescending { it.dateMillis },
    )

    var totalIncome = 0L
    var totalExpense = 0L
    val expenseTxs = ArrayList<TransactionRecord>(monthTxs.size)
    val incomeTxs = ArrayList<TransactionRecord>(monthTxs.size / 2 + 1)
    val expenseByDayMap = HashMap<Int, Long>()

    for (tx in monthTxs) {
      if (tx.parsedType == TransactionType.INCOME) {
        totalIncome += tx.amount
        incomeTxs.add(tx)
      } else {
        totalExpense += tx.amount
        expenseTxs.add(tx)
        expenseByDayMap[tx.jalaliDay] = (expenseByDayMap[tx.jalaliDay] ?: 0L) + tx.amount
      }
    }

    val netBalance = totalIncome - totalExpense
    val savingsRate = if (totalIncome > 0L) {
      (((totalIncome - totalExpense).toDouble() / totalIncome.toDouble()) * 100.0)
        .toInt()
        .coerceIn(-999, 100)
    } else 0

    val expenseByCategory = buildCategorySummaries(expenseTxs, totalExpense)
    val incomeByCategory = buildCategorySummaries(incomeTxs, totalIncome)

    val daysCount = JalaliCalendar.daysInMonth(month.year, month.month)

    val today = JalaliCalendar.today()
    val endDay = if (month.year == today.year && month.month == today.month) {
      today.day.coerceIn(7, daysCount)
    } else {
      val maxTxDay = expenseByDayMap.keys.maxOrNull() ?: 7
      maxTxDay.coerceIn(7, daysCount)
    }
    val startDay = (endDay - 6).coerceAtLeast(1)
    val dailyPoints = (startDay..endDay).map { d ->
      DailyPoint(
        day = d,
        label = JalaliCalendar.toPersianDigits(d),
        amount = expenseByDayMap[d] ?: 0L,
      )
    }

    val activeDaysCount = if (month.year == today.year && month.month == today.month) {
      today.day.coerceAtLeast(1)
    } else {
      daysCount
    }
    val averageDailyExpense = if (activeDaysCount > 0) totalExpense / activeDaysCount else 0L
    val topExpenseDay = expenseByDayMap.maxByOrNull { it.value }?.let { it.key to it.value }

    val sixMonths = (-5..0).map { offset ->
      val m = month.shiftMonths(offset)
      val txs = byYearMonth[m.year to m.month].orEmpty()
      var inc = 0L
      var exp = 0L
      for (t in txs) {
        if (t.parsedType == TransactionType.INCOME) inc += t.amount else exp += t.amount
      }
      MonthComparisonPoint(
        year = m.year,
        month = m.month,
        label = m.monthName().take(3),
        income = inc,
        expense = exp,
      )
    }

    return MonthlyDashboardStats(
      selectedMonth = month,
      totalIncome = totalIncome,
      totalExpense = totalExpense,
      netBalance = netBalance,
      savingsRatePercent = savingsRate,
      expenseByCategory = expenseByCategory,
      incomeByCategory = incomeByCategory,
      recentTransactions = monthTxs.take(8),
      monthTransactions = monthTxs,
      dailyExpensePoints = dailyPoints,
      sixMonthComparison = sixMonths,
      averageDailyExpense = averageDailyExpense,
      topExpenseDay = topExpenseDay,
    )
  }

  private fun buildCategorySummaries(
    txs: List<TransactionRecord>,
    total: Long,
  ): List<CategorySummary> {
    if (txs.isEmpty() || total <= 0L) return emptyList()
    return txs.groupBy { it.parsedCategory }
      .map { (cat, list) ->
        val sum = list.sumOf { it.amount }
        CategorySummary(
          category = cat,
          total = sum,
          count = list.size,
          percentage = (sum.toFloat() / total.toFloat()) * 100f,
        )
      }
      .sortedByDescending { it.total }
  }

  private companion object {
    const val TAG = "HesabdarVM"
    const val STOP_TIMEOUT_MILLIS = 5000L
  }
}
