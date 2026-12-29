package com.example.data.model

import androidx.annotation.Keep
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.CatBills
import com.example.ui.theme.CatBusiness
import com.example.ui.theme.CatEducation
import com.example.ui.theme.CatEntertainment
import com.example.ui.theme.CatFood
import com.example.ui.theme.CatGift
import com.example.ui.theme.CatHealth
import com.example.ui.theme.CatHousing
import com.example.ui.theme.CatInvestment
import com.example.ui.theme.CatOtherExpense
import com.example.ui.theme.CatOtherIncome
import com.example.ui.theme.CatSalary
import com.example.ui.theme.CatShopping
import com.example.ui.theme.CatTransport
import com.example.util.JalaliDate
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class TransactionType(val labelFa: String) {
  INCOME("درآمد"),
  EXPENSE("خرج");

  companion object {
    fun safeParse(raw: String): TransactionType =
      entries.firstOrNull { it.name == raw } ?: EXPENSE
  }
}

enum class TransactionCategory(
  val labelFa: String,
  val icon: ImageVector,
  val color: Color,
  val txType: TransactionType,
) {
  // Expense categories
  FOOD("خوراک", Icons.Rounded.Restaurant, CatFood, TransactionType.EXPENSE),
  TRANSPORT("حمل‌ونقل", Icons.Rounded.DirectionsCar, CatTransport, TransactionType.EXPENSE),
  SHOPPING("خرید", Icons.Rounded.ShoppingBag, CatShopping, TransactionType.EXPENSE),
  BILLS("قبوض", Icons.Rounded.ReceiptLong, CatBills, TransactionType.EXPENSE),
  HOUSING("مسکن", Icons.Rounded.Home, CatHousing, TransactionType.EXPENSE),
  HEALTH("سلامت", Icons.Rounded.Favorite, CatHealth, TransactionType.EXPENSE),
  ENTERTAINMENT("تفریح", Icons.Rounded.Movie, CatEntertainment, TransactionType.EXPENSE),
  EDUCATION("آموزش", Icons.Rounded.School, CatEducation, TransactionType.EXPENSE),
  OTHER_EXPENSE("سایر خرج", Icons.Rounded.MoreHoriz, CatOtherExpense, TransactionType.EXPENSE),

  // Income categories
  SALARY("حقوق", Icons.Rounded.AccountBalanceWallet, CatSalary, TransactionType.INCOME),
  BUSINESS("کسب‌وکار", Icons.Rounded.BusinessCenter, CatBusiness, TransactionType.INCOME),
  INVESTMENT("سرمایه‌گذاری", Icons.Rounded.TrendingUp, CatInvestment, TransactionType.INCOME),
  GIFT("هدیه/پاداش", Icons.Rounded.CardGiftcard, CatGift, TransactionType.INCOME),
  OTHER_INCOME("سایر درآمد", Icons.Rounded.MoreHoriz, CatOtherIncome, TransactionType.INCOME);

  companion object {
    fun forType(type: TransactionType): List<TransactionCategory> =
      entries.filter { it.txType == type }

    fun safeParse(raw: String): TransactionCategory =
      entries.firstOrNull { it.name == raw } ?: OTHER_EXPENSE
  }
}

@Keep
@IgnoreExtraProperties
data class TransactionRecord(
  @DocumentId val id: String = "",
  val type: String = TransactionType.EXPENSE.name,
  val amount: Long = 0L,
  val title: String = "",
  val category: String = TransactionCategory.FOOD.name,
  val dateMillis: Long = 0L,
  val jalaliYear: Int = 1405,
  val jalaliMonth: Int = 1,
  val jalaliDay: Int = 1,
  val note: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val parsedType: TransactionType get() = TransactionType.safeParse(type)
  val parsedCategory: TransactionCategory get() = TransactionCategory.safeParse(category)
  val jalaliDate: JalaliDate get() = JalaliDate(jalaliYear, jalaliMonth, jalaliDay)
}

@Keep
@IgnoreExtraProperties
data class UserSettings(
  val monthlyBudget: Long = 0L,
  val currency: String = "تومان",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

data class CategorySummary(
  val category: TransactionCategory,
  val total: Long,
  val count: Int,
  val percentage: Float,
)

data class MonthComparisonPoint(
  val year: Int,
  val month: Int,
  val label: String,
  val income: Long,
  val expense: Long,
)

data class DailyPoint(
  val day: Int,
  val label: String,
  val amount: Long,
)
