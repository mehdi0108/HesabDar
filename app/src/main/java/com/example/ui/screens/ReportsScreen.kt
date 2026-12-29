package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.TransactionCategory
import com.example.data.model.UserSettings
import com.example.ui.MonthlyDashboardStats
import com.example.ui.components.CategoryProgressRow
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassProgressBar
import com.example.ui.components.InteractiveDonutChart
import com.example.ui.components.SixMonthComparisonChart
import com.example.ui.theme.LocalGlassTokens
import com.example.util.JalaliCalendar

@Composable
fun ReportsScreen(
  stats: MonthlyDashboardStats,
  settings: UserSettings,
  onSelectCategoryForDaily: (TransactionCategory) -> Unit,
  onOpenBudgetSettings: () -> Unit,
  hideAmounts: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalGlassTokens.current
  val context = LocalContext.current
  val currency = settings.currency

  fun shareReport() {
    val lines = buildString {
      appendLine("📊 گزارش مالی ${stats.selectedMonth.formatMonthYear()} (حسابدار)")
      appendLine("• کل درآمد: ${JalaliCalendar.formatAmount(stats.totalIncome, true, currency)}")
      appendLine("• کل خرج: ${JalaliCalendar.formatAmount(stats.totalExpense, true, currency)}")
      appendLine("• تراز خالص: ${JalaliCalendar.formatAmount(stats.netBalance, true, currency)}")
      if (stats.totalIncome > 0L) {
        appendLine("• نرخ پس‌انداز: ${JalaliCalendar.toPersianDigits(stats.savingsRatePercent)}٪")
      }
      if (stats.expenseByCategory.isNotEmpty()) {
        appendLine("\nتفکیک هزینه‌ها:")
        stats.expenseByCategory.forEach { c ->
          appendLine(
            "- ${c.category.labelFa}: ${JalaliCalendar.formatAmount(c.total, true, currency)} (${JalaliCalendar.toPersianDigits(c.percentage.toInt())}٪)",
          )
        }
      }
    }
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(Intent.EXTRA_TEXT, lines)
    }
    context.startActivity(Intent.createChooser(sendIntent, "اشتراک‌گذاری گزارش ماهانه"))
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Summary Metrics Grid
    item {
      GlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 26.dp,
        contentPadding = 18.dp,
        tintColor = tokens.secondaryAccent,
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Rounded.Assessment,
                contentDescription = null,
                tint = tokens.primaryAccent,
                modifier = Modifier.size(22.dp),
              )
              Spacer(Modifier.width(8.dp))
              Text(
                text = "گزارش ${stats.selectedMonth.formatMonthYear()}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = tokens.onGlassPrimary,
              )
            }
            Text(
              text = "${JalaliCalendar.toPersianDigits(stats.monthTransactions.size)} تراکنش",
              style = MaterialTheme.typography.labelSmall,
              color = tokens.onGlassSecondary,
            )
          }

          Spacer(Modifier.height(14.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            ReportStatTile(
              icon = Icons.Rounded.TrendingUp,
              label = "مجموع درآمد",
              value = if (hideAmounts) "••••" else JalaliCalendar.formatCompactAmount(stats.totalIncome),
              sub = currency,
              tint = tokens.incomeColor,
              modifier = Modifier.weight(1f),
            )
            ReportStatTile(
              icon = Icons.Rounded.TrendingDown,
              label = "مجموع خرج",
              value = if (hideAmounts) "••••" else JalaliCalendar.formatCompactAmount(stats.totalExpense),
              sub = currency,
              tint = tokens.expenseColor,
              modifier = Modifier.weight(1f),
            )
          }

          Spacer(Modifier.height(10.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            ReportStatTile(
              icon = Icons.Rounded.Savings,
              label = "پس‌انداز خالص",
              value = if (hideAmounts) "••••" else JalaliCalendar.formatCompactAmount(stats.netBalance),
              sub = if (stats.totalIncome > 0) "${JalaliCalendar.toPersianDigits(stats.savingsRatePercent)}٪ از درآمد" else currency,
              tint = if (stats.netBalance >= 0) tokens.primaryAccent else tokens.expenseColor,
              modifier = Modifier.weight(1f),
            )
            ReportStatTile(
              icon = Icons.Rounded.CalendarMonth,
              label = "میانگین خرج روزانه",
              value = if (hideAmounts) "••••" else JalaliCalendar.formatCompactAmount(stats.averageDailyExpense),
              sub = stats.topExpenseDay?.let { "اوج: روز ${JalaliCalendar.toPersianDigits(it.first)}" } ?: "بدون خرج",
              tint = Color(0xFFF59E0B),
              modifier = Modifier.weight(1f),
            )
          }

          Spacer(Modifier.height(14.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Button(
              onClick = { shareReport() },
              shape = RoundedCornerShape(16.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = tokens.primaryAccent,
                contentColor = Color.White,
              ),
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("share_report_button"),
            ) {
              Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("اشتراک گزارش", style = MaterialTheme.typography.labelLarge)
            }
            Button(
              onClick = onOpenBudgetSettings,
              shape = RoundedCornerShape(16.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = tokens.onGlassPrimary.copy(alpha = 0.12f),
                contentColor = tokens.onGlassPrimary,
              ),
              modifier = Modifier
                .height(48.dp)
                .testTag("report_budget_button"),
            ) {
              Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("بودجه", style = MaterialTheme.typography.labelLarge)
            }
          }
        }
      }
    }

    // Budget Card if set
    if (settings.monthlyBudget > 0L) {
      val ratio = stats.totalExpense.toFloat() / settings.monthlyBudget.toFloat()
      val remaining = settings.monthlyBudget - stats.totalExpense
      item {
        GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp, contentPadding = 18.dp) {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "وضعیت بودجه ماهانه",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = tokens.onGlassPrimary,
              )
              Text(
                text = "${JalaliCalendar.toPersianDigits((ratio * 100).toInt())}٪ مصرف شده",
                style = MaterialTheme.typography.labelSmall,
                color = if (remaining >= 0) tokens.incomeColor else tokens.expenseColor,
                fontWeight = FontWeight.Bold,
              )
            }
            GlassProgressBar(
              progress = ratio,
              accentColor = when {
                ratio >= 1f -> tokens.expenseColor
                ratio >= 0.75f -> Color(0xFFF59E0B)
                else -> tokens.incomeColor
              },
            )
            Text(
              text = if (remaining >= 0) {
                "باقی‌مانده بودجه: ${JalaliCalendar.formatAmountMasked(remaining, true, currency, hideAmounts)}"
              } else {
                "اضافه‌خرج از بودجه: ${JalaliCalendar.formatAmountMasked(-remaining, true, currency, hideAmounts)}"
              },
              style = MaterialTheme.typography.labelMedium,
              color = tokens.onGlassSecondary,
            )
          }
        }
      }
    }

    // 6-Month Comparison Chart
    item {
      GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 26.dp, contentPadding = 18.dp) {
        Column(modifier = Modifier.fillMaxWidth()) {
          Text(
            text = "مقایسه ۶ ماه اخیر",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = tokens.onGlassPrimary,
          )
          Spacer(Modifier.height(4.dp))
          Text(
            text = "نسبت درآمد و خرج در هر ماه شمسی",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.onGlassSecondary,
          )
          Spacer(Modifier.height(14.dp))
          SixMonthComparisonChart(points = stats.sixMonthComparison)
        }
      }
    }

    // Expense Category Breakdown
    item {
      GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 26.dp, contentPadding = 18.dp) {
        Column(modifier = Modifier.fillMaxWidth()) {
          Text(
            text = "گزارش کامل هزینه‌ها بر اساس دسته",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = tokens.onGlassPrimary,
          )
          Spacer(Modifier.height(12.dp))
          if (stats.expenseByCategory.isEmpty()) {
            EmptyChartPlaceholder("در این ماه هزینه‌ای برای گزارش‌گیری ثبت نشده است.")
          } else {
            InteractiveDonutChart(
              summaries = stats.expenseByCategory,
              totalAmount = stats.totalExpense,
              currency = currency,
              centerLabel = "مجموع خرج",
            )
            Spacer(Modifier.height(14.dp))
            stats.expenseByCategory.forEach { summary ->
              CategoryProgressRow(
                summary = summary,
                currency = currency,
                onClick = { onSelectCategoryForDaily(summary.category) },
              )
            }
          }
        }
      }
    }

    // Income Category Breakdown
    if (stats.incomeByCategory.isNotEmpty()) {
      item {
        GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 26.dp, contentPadding = 18.dp) {
          Column(modifier = Modifier.fillMaxWidth()) {
            Text(
              text = "منابع درآمد ماه",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = tokens.onGlassPrimary,
            )
            Spacer(Modifier.height(10.dp))
            stats.incomeByCategory.forEach { summary ->
              CategoryProgressRow(
                summary = summary,
                currency = currency,
                onClick = { onSelectCategoryForDaily(summary.category) },
              )
            }
          }
        }
      }
    }
    item(key = "reports_creator_footer") {
      Text(
        text = "سازنده: مهدی رهنما",
        style = MaterialTheme.typography.labelSmall,
        color = tokens.onGlassSecondary.copy(alpha = 0.72f),
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 6.dp, bottom = 4.dp),
      )
    }
  }
}

@Composable
private fun ReportStatTile(
  icon: ImageVector,
  label: String,
  value: String,
  sub: String,
  tint: Color,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalGlassTokens.current
  Column(
    modifier = modifier
      .clip(RoundedCornerShape(18.dp))
      .background(tint.copy(alpha = if (tokens.isDark) 0.16f else 0.11f))
      .padding(12.dp),
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(16.dp))
      Spacer(Modifier.width(4.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = tokens.onGlassSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    Spacer(Modifier.height(6.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
      color = tint,
      maxLines = 1,
    )
    Text(
      text = sub,
      style = MaterialTheme.typography.labelSmall,
      color = tokens.onGlassSecondary,
      maxLines = 1,
    )
  }
}
