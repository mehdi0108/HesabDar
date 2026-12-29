package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.TransactionRecord
import com.example.data.model.TransactionType
import com.example.data.model.UserSettings
import com.example.ui.MonthlyDashboardStats
import com.example.ui.components.CategoryProgressRow
import com.example.ui.components.DailyExpenseBarChart
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassProgressBar
import com.example.ui.components.InteractiveDonutChart
import com.example.ui.theme.LocalGlassTokens
import com.example.util.JalaliCalendar

@Composable
fun DashboardScreen(
  stats: MonthlyDashboardStats,
  settings: UserSettings,
  onEditTransaction: (TransactionRecord) -> Unit,
  onDeleteTransaction: (TransactionRecord) -> Unit,
  onSeeAllDaily: () -> Unit,
  onOpenBudgetSettings: () -> Unit,
  hideAmounts: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalGlassTokens.current
  var chartMode by remember { mutableStateOf(TransactionType.EXPENSE) }
  val currency = settings.currency

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Hero Glass Balance Card
    item {
      GlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 28.dp,
        contentPadding = 20.dp,
        tintColor = tokens.primaryAccent,
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Box(
                modifier = Modifier
                  .size(38.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(
                    Brush.linearGradient(listOf(tokens.primaryAccent, tokens.secondaryAccent)),
                  ),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Rounded.AccountBalanceWallet,
                  contentDescription = "تراز مالی",
                  tint = Color.White,
                  modifier = Modifier.size(20.dp),
                )
              }
              Spacer(Modifier.width(10.dp))
              Text(
                text = "تراز ${stats.selectedMonth.formatMonthYear()}",
                style = MaterialTheme.typography.titleMedium,
                color = tokens.onGlassSecondary,
              )
            }

            IconButton(
              onClick = onOpenBudgetSettings,
              modifier = Modifier
                .clip(CircleShape)
                .background(tokens.onGlassPrimary.copy(alpha = 0.08f))
                .testTag("budget_settings_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = "تنظیم بودجه ماهانه",
                tint = tokens.onGlassPrimary,
                modifier = Modifier.size(20.dp),
              )
            }
          }

          Spacer(Modifier.height(14.dp))

          Text(
            text = JalaliCalendar.formatAmountMasked(stats.netBalance, showCurrency = true, currency = currency, hideAmounts = hideAmounts),
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = if (stats.netBalance >= 0) tokens.onGlassPrimary else tokens.expenseColor,
          )

          if (stats.totalIncome > 0L) {
            Spacer(Modifier.height(4.dp))
            val rateText = if (stats.savingsRatePercent >= 0) {
              "نرخ پس‌انداز: ${JalaliCalendar.toPersianDigits(stats.savingsRatePercent)}٪"
            } else {
              "کسری ماهانه: ${JalaliCalendar.toPersianDigits(-stats.savingsRatePercent)}٪"
            }
            Text(
              text = rateText,
              style = MaterialTheme.typography.labelMedium,
              color = if (stats.savingsRatePercent >= 0) tokens.incomeColor else tokens.expenseColor,
              fontWeight = FontWeight.Medium,
            )
          }

          Spacer(Modifier.height(18.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            MiniMetricTile(
              label = "درآمد ماه",
              value = JalaliCalendar.formatAmountMasked(stats.totalIncome, showCurrency = true, currency = currency, hideAmounts = hideAmounts),
              accent = tokens.incomeColor,
              bgColor = tokens.incomeSurface,
              isIncome = true,
              modifier = Modifier.weight(1f),
            )
            MiniMetricTile(
              label = "خرج ماه",
              value = JalaliCalendar.formatAmountMasked(stats.totalExpense, showCurrency = true, currency = currency, hideAmounts = hideAmounts),
              accent = tokens.expenseColor,
              bgColor = tokens.expenseSurface,
              isIncome = false,
              modifier = Modifier.weight(1f),
            )
          }

          if (settings.monthlyBudget > 0L) {
            val usedRatio = stats.totalExpense.toFloat() / settings.monthlyBudget.toFloat()
            Spacer(Modifier.height(16.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "مصرف بودجه ماهانه (${JalaliCalendar.toPersianDigits((usedRatio * 100).toInt())}٪)",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.onGlassSecondary,
              )
              Text(
                text = JalaliCalendar.formatAmountMasked(settings.monthlyBudget, showCurrency = true, currency = currency, hideAmounts = hideAmounts),
                style = MaterialTheme.typography.labelSmall,
                color = tokens.onGlassPrimary,
                fontWeight = FontWeight.SemiBold,
              )
            }
            Spacer(Modifier.height(6.dp))
            GlassProgressBar(
              progress = usedRatio,
              accentColor = when {
                usedRatio >= 1f -> tokens.expenseColor
                usedRatio >= 0.75f -> Color(0xFFF59E0B)
                else -> tokens.incomeColor
              },
            )
          }
        }
      }
    }

    // Colorful Donut Chart Card
    item {
      val activeList = if (chartMode == TransactionType.EXPENSE) stats.expenseByCategory else stats.incomeByCategory
      val activeTotal = if (chartMode == TransactionType.EXPENSE) stats.totalExpense else stats.totalIncome

      GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 26.dp, contentPadding = 18.dp) {
        Column(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Rounded.PieChart,
                contentDescription = null,
                tint = tokens.primaryAccent,
                modifier = Modifier.size(20.dp),
              )
              Spacer(Modifier.width(8.dp))
              Text(
                text = "تفکیک دسته‌بندی",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = tokens.onGlassPrimary,
              )
            }

            // Toggle Expense / Income
            Row(
              modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(tokens.onGlassPrimary.copy(alpha = 0.08f))
                .padding(3.dp),
            ) {
              ChartModePill(
                label = "خرج",
                selected = chartMode == TransactionType.EXPENSE,
                accent = tokens.expenseColor,
                onClick = { chartMode = TransactionType.EXPENSE },
              )
              ChartModePill(
                label = "درآمد",
                selected = chartMode == TransactionType.INCOME,
                accent = tokens.incomeColor,
                onClick = { chartMode = TransactionType.INCOME },
              )
            }
          }

          Spacer(Modifier.height(12.dp))

          if (activeList.isEmpty()) {
            EmptyChartPlaceholder(
              message = if (chartMode == TransactionType.EXPENSE) {
                "هنوز هزینه‌ای در این ماه ثبت نشده است.\nاز دکمه «خرج» پایین صفحه استفاده کنید."
              } else {
                "هنوز درآمدی در این ماه ثبت نشده است.\nاز دکمه «درآمد» پایین صفحه استفاده کنید."
              },
            )
          } else {
            InteractiveDonutChart(
              summaries = activeList,
              totalAmount = activeTotal,
              currency = currency,
              centerLabel = if (chartMode == TransactionType.EXPENSE) "کل خرج" else "کل درآمد",
            )
          }
        }
      }
    }

    // Colorful Daily Bar Chart
    item {
      GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 26.dp, contentPadding = 18.dp) {
        Column(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Rounded.BarChart,
                contentDescription = null,
                tint = tokens.secondaryAccent,
                modifier = Modifier.size(20.dp),
              )
              Spacer(Modifier.width(8.dp))
              Text(
                text = "روند خرج روزانه",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = tokens.onGlassPrimary,
              )
            }
            Text(
              text = "۷ روز اخیر",
              style = MaterialTheme.typography.labelSmall,
              color = tokens.onGlassSecondary,
            )
          }
          Spacer(Modifier.height(14.dp))
          DailyExpenseBarChart(points = stats.dailyExpensePoints)
        }
      }
    }

    // Top Spending Categories preview
    if (stats.expenseByCategory.isNotEmpty()) {
      item {
        GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 26.dp, contentPadding = 18.dp) {
          Column(modifier = Modifier.fillMaxWidth()) {
            Text(
              text = "بیشترین دسته‌های هزینه",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = tokens.onGlassPrimary,
            )
            Spacer(Modifier.height(10.dp))
            stats.expenseByCategory.take(4).forEach { catSummary ->
              CategoryProgressRow(
                summary = catSummary,
                currency = currency,
                onClick = onSeeAllDaily,
              )
            }
          }
        }
      }
    }

    // Recent transactions header
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "تراکنش‌های اخیر ماه",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = tokens.onGlassPrimary,
        )
        if (stats.monthTransactions.isNotEmpty()) {
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(50))
              .clickable(onClick = onSeeAllDaily)
              .padding(horizontal = 12.dp, vertical = 8.dp),
          ) {
            Text(
              text = "مشاهده همه",
              style = MaterialTheme.typography.labelMedium,
              color = tokens.primaryAccent,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }
    }

    if (stats.recentTransactions.isEmpty()) {
      item {
        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 24.dp) {
          Text(
            text = "هنوز هیچ تراکنشی ثبت نشده است.\nبا دکمه‌های «درآمد» و «خرج» در پایین صفحه شروع کنید.",
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.onGlassSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }
    } else {
      items(stats.recentTransactions, key = { it.id }, contentType = { "tx_row" }) { tx ->
        TransactionRowCard(
          tx = tx,
          currency = currency,
          onClick = { onEditTransaction(tx) },
          onDelete = { onDeleteTransaction(tx) },
        )
      }
    }

    item(key = "creator_footer", contentType = "footer") {
      Text(
        text = "سازنده: مهدی رهنما",
        style = MaterialTheme.typography.labelSmall,
        color = tokens.onGlassSecondary.copy(alpha = 0.72f),
        textAlign = TextAlign.Center,
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 6.dp, bottom = 4.dp),
      )
    }
  }
}

@Composable
private fun MiniMetricTile(
  label: String,
  value: String,
  accent: Color,
  bgColor: Color,
  isIncome: Boolean,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalGlassTokens.current
  Column(
    modifier = modifier
      .clip(RoundedCornerShape(18.dp))
      .background(bgColor)
      .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
      .padding(12.dp),
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Icon(
        imageVector = if (isIncome) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
        contentDescription = label,
        tint = accent,
        modifier = Modifier.size(16.dp),
      )
      Spacer(Modifier.width(4.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = tokens.onGlassSecondary,
      )
    }
    Spacer(Modifier.height(6.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Bold,
      color = accent,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun ChartModePill(
  label: String,
  selected: Boolean,
  accent: Color,
  onClick: () -> Unit,
) {
  val tokens = LocalGlassTokens.current
  Box(
    modifier = Modifier
      .clip(RoundedCornerShape(50))
      .background(if (selected) accent else Color.Transparent)
      .clickable(onClick = onClick)
      .padding(horizontal = 14.dp, vertical = 7.dp),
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

@Composable
fun EmptyChartPlaceholder(message: String) {
  val tokens = LocalGlassTokens.current
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 26.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = message,
      style = MaterialTheme.typography.bodyMedium,
      color = tokens.onGlassSecondary,
      textAlign = TextAlign.Center,
    )
  }
}

@Composable
fun TransactionRowCard(
  tx: TransactionRecord,
  currency: String,
  onClick: () -> Unit,
  onDelete: () -> Unit,
  hideAmounts: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalGlassTokens.current
  val category = tx.parsedCategory
  val isIncome = tx.parsedType == TransactionType.INCOME
  val amountColor = if (isIncome) tokens.incomeColor else tokens.expenseColor
  val sign = if (isIncome) "+" else "−"

  GlassCard(
    modifier = modifier
      .fillMaxWidth()
      .testTag("transaction_card_${tx.id}"),
    cornerRadius = 20.dp,
    contentPadding = 12.dp,
    onClick = onClick,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .size(44.dp)
          .clip(RoundedCornerShape(14.dp))
          .background(category.color.copy(alpha = 0.22f))
          .border(1.dp, category.color.copy(alpha = 0.32f), RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = category.icon,
          contentDescription = category.labelFa,
          tint = category.color,
          modifier = Modifier.size(22.dp),
        )
      }

      Spacer(Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = tx.title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          color = tokens.onGlassPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(
          text = "${category.labelFa} • ${tx.jalaliDate.formatShort()}",
          style = MaterialTheme.typography.labelSmall,
          color = tokens.onGlassSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Spacer(Modifier.width(8.dp))

      Column(horizontalAlignment = Alignment.End) {
        Text(
          text = if (hideAmounts) "••••••" else "$sign${JalaliCalendar.formatAmount(tx.amount)}",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = amountColor,
        )
        Text(
          text = currency,
          style = MaterialTheme.typography.labelSmall,
          color = tokens.onGlassSecondary,
        )
      }

      IconButton(
        onClick = onDelete,
        modifier = Modifier.testTag("delete_tx_${tx.id}"),
      ) {
        Icon(
          imageVector = Icons.Rounded.DeleteOutline,
          contentDescription = "حذف تراکنش",
          tint = tokens.onGlassSecondary.copy(alpha = 0.72f),
          modifier = Modifier.size(20.dp),
        )
      }
    }
  }
}
