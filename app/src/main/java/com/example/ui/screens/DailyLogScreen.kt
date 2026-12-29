package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterListOff
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.TransactionCategory
import com.example.data.model.TransactionRecord
import com.example.data.model.TransactionType
import com.example.data.model.UserSettings
import com.example.ui.MonthlyDashboardStats
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalGlassTokens
import com.example.util.JalaliCalendar

@Composable
fun DailyLogScreen(
  stats: MonthlyDashboardStats,
  settings: UserSettings,
  searchQuery: String,
  typeFilter: TransactionType?,
  categoryFilter: TransactionCategory?,
  onSearchChange: (String) -> Unit,
  onTypeFilterChange: (TransactionType?) -> Unit,
  onCategoryFilterChange: (TransactionCategory?) -> Unit,
  onEditTransaction: (TransactionRecord) -> Unit,
  onDeleteTransaction: (TransactionRecord) -> Unit,
  hideAmounts: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalGlassTokens.current
  val currency = settings.currency

  val availableCategories = remember(typeFilter) {
    if (typeFilter == null) TransactionCategory.entries
    else TransactionCategory.forType(typeFilter)
  }

  val filteredTransactions = remember(stats.monthTransactions, searchQuery, typeFilter, categoryFilter) {
    val q = searchQuery.trim().lowercase()
    stats.monthTransactions.filter { tx ->
      val matchesType = typeFilter == null || tx.parsedType == typeFilter
      val matchesCategory = categoryFilter == null || tx.parsedCategory == categoryFilter
      val matchesQuery = q.isEmpty() ||
        tx.title.lowercase().contains(q) ||
        tx.parsedCategory.labelFa.contains(q) ||
        (tx.note?.lowercase()?.contains(q) == true)
      matchesType && matchesCategory && matchesQuery
    }
  }

  val groupedByDay = remember(filteredTransactions) {
    filteredTransactions.groupBy { it.jalaliDay }.toSortedMap(compareByDescending { it })
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Search & filter card
    item {
      GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp, contentPadding = 14.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = {
              Text(
                "جست‌وجو در عنوان، دسته‌بندی یا یادداشت...",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.onGlassSecondary,
              )
            },
            leadingIcon = {
              Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "جست‌وجو",
                tint = tokens.onGlassSecondary,
              )
            },
            trailingIcon = {
              if (searchQuery.isNotEmpty()) {
                IconButton(onClick = { onSearchChange("") }) {
                  Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "پاک کردن جست‌وجو",
                    tint = tokens.onGlassSecondary,
                  )
                }
              }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = tokens.primaryAccent,
              unfocusedBorderColor = tokens.glassBorderStart.copy(alpha = 0.4f),
              focusedTextColor = tokens.onGlassPrimary,
              unfocusedTextColor = tokens.onGlassPrimary,
              focusedContainerColor = Color.Transparent,
              unfocusedContainerColor = Color.Transparent,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("daily_search_input"),
          )

          // Type filter pills
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            FilterChipGlass(
              label = "همه",
              selected = typeFilter == null,
              accent = tokens.primaryAccent,
              onClick = { onTypeFilterChange(null) },
              modifier = Modifier.weight(1f),
            )
            FilterChipGlass(
              label = "خرج‌ها",
              selected = typeFilter == TransactionType.EXPENSE,
              accent = tokens.expenseColor,
              onClick = { onTypeFilterChange(TransactionType.EXPENSE) },
              modifier = Modifier.weight(1f),
            )
            FilterChipGlass(
              label = "درآمدها",
              selected = typeFilter == TransactionType.INCOME,
              accent = tokens.incomeColor,
              onClick = { onTypeFilterChange(TransactionType.INCOME) },
              modifier = Modifier.weight(1f),
            )
          }

          // Horizontal Category Chips
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            availableCategories.forEach { cat ->
              val selected = categoryFilter == cat
              Row(
                modifier = Modifier
                  .height(48.dp)
                  .clip(RoundedCornerShape(16.dp))
                  .background(
                    if (selected) cat.color.copy(alpha = 0.28f)
                    else tokens.onGlassPrimary.copy(alpha = 0.06f),
                  )
                  .border(
                    width = 1.dp,
                    color = if (selected) cat.color else Color.Transparent,
                    shape = RoundedCornerShape(16.dp),
                  )
                  .clickable { onCategoryFilterChange(cat) }
                  .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = cat.icon,
                  contentDescription = cat.labelFa,
                  tint = cat.color,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                  text = cat.labelFa,
                  style = MaterialTheme.typography.labelMedium,
                  color = tokens.onGlassPrimary,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                )
              }
            }
          }
        }
      }
    }

    if (groupedByDay.isEmpty()) {
      item {
        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 28.dp) {
          Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Icon(
              imageVector = Icons.Rounded.FilterListOff,
              contentDescription = null,
              tint = tokens.onGlassSecondary,
              modifier = Modifier.size(36.dp),
            )
            Spacer(Modifier.height(10.dp))
            Text(
              text = "تراکنشی با این فیلتر پیدا نشد.\nمی‌توانید فیلترها را پاک کنید یا تراکنش جدید ثبت کنید.",
              style = MaterialTheme.typography.bodyMedium,
              color = tokens.onGlassSecondary,
              textAlign = TextAlign.Center,
            )
          }
        }
      }
    } else {
      groupedByDay.forEach { (day, dayTxs) ->
        val dayIncome = dayTxs.filter { it.parsedType == TransactionType.INCOME }.sumOf { it.amount }
        val dayExpense = dayTxs.filter { it.parsedType == TransactionType.EXPENSE }.sumOf { it.amount }

        item(key = "day_header_$day") {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 6.dp, start = 4.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Rounded.CalendarToday,
                contentDescription = null,
                tint = tokens.primaryAccent,
                modifier = Modifier.size(16.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(
                text = "${JalaliCalendar.toPersianDigits(day)} ${stats.selectedMonth.monthName()}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = tokens.onGlassPrimary,
              )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              if (dayIncome > 0L) {
                Text(
                  text = if (hideAmounts) "••••" else "+${JalaliCalendar.formatCompactAmount(dayIncome)}",
                  style = MaterialTheme.typography.labelSmall,
                  color = tokens.incomeColor,
                  fontWeight = FontWeight.Bold,
                )
              }
              if (dayExpense > 0L) {
                Text(
                  text = if (hideAmounts) "••••" else "−${JalaliCalendar.formatCompactAmount(dayExpense)}",
                  style = MaterialTheme.typography.labelSmall,
                  color = tokens.expenseColor,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
        }

        items(dayTxs, key = { it.id }) { tx ->
          TransactionRowCard(
            tx = tx,
            currency = currency,
            hideAmounts = hideAmounts,
            onClick = { onEditTransaction(tx) },
            onDelete = { onDeleteTransaction(tx) },
          )
        }
      }
    }
  }
}

@Composable
private fun FilterChipGlass(
  label: String,
  selected: Boolean,
  accent: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalGlassTokens.current
  Box(
    modifier = modifier
      .height(48.dp)
      .clip(RoundedCornerShape(14.dp))
      .background(if (selected) accent else tokens.onGlassPrimary.copy(alpha = 0.06f))
      .border(
        width = 1.dp,
        color = if (selected) Color.White.copy(alpha = 0.35f) else Color.Transparent,
        shape = RoundedCornerShape(14.dp),
      )
      .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
      color = if (selected) Color.White else tokens.onGlassSecondary,
    )
  }
}
