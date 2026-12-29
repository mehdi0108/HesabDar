package com.example.ui.screens.modules

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.SavingsGoalEntity
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassProgressBar
import com.example.ui.theme.LocalGlassTokens
import com.example.util.JalaliCalendar

@Composable
fun SavingsAndGoalsScreen(
  goals: List<SavingsGoalEntity>,
  monthlyBudget: Long,
  currentMonthExpense: Long,
  averageDailyExpense: Long,
  currency: String,
  hideAmounts: Boolean,
  onSaveGoal: (title: String, target: Long, initial: Long, colorHex: Long, note: String) -> Unit,
  onUpdateGoal: (SavingsGoalEntity, Long) -> Unit,
  onDeleteGoal: (String) -> Unit,
  onOpenBudgetSheet: () -> Unit,
  onBack: () -> Unit,
) {
  val tokens = LocalGlassTokens.current
  var showAdd by remember { mutableStateOf(false) }
  var adjustTarget by remember { mutableStateOf<Pair<SavingsGoalEntity, Boolean>?>(null) }

  val totalSaved = goals.sumOf { it.currentAmount }
  val predictedMonthly = averageDailyExpense * 30L
  val budgetOver = monthlyBudget > 0L && currentMonthExpense > monthlyBudget

  ModuleScaffold(
    title = "پس‌انداز و بودجه",
    subtitle = "صندوق‌های هدف، پیشرفت پس‌انداز و پیش‌بینی هزینه",
    onBack = onBack,
    actionLabel = "صندوق جدید",
    onAction = { showAdd = true },
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      SummaryMetricCard(
        label = "کل پس‌انداز صندوق‌ها",
        value = JalaliCalendar.formatAmountMasked(totalSaved, true, currency, hideAmounts),
        accent = tokens.incomeColor,
        modifier = Modifier.weight(1f),
      )
      SummaryMetricCard(
        label = "پیش‌بینی خرج ماهانه",
        value = JalaliCalendar.formatAmountMasked(predictedMonthly, true, currency, hideAmounts),
        accent = if (budgetOver) tokens.expenseColor else tokens.secondaryAccent,
        modifier = Modifier.weight(1f),
      )
    }

    GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp, onClick = onOpenBudgetSheet) {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text("وضعیت بودجه ماه جاری", fontWeight = FontWeight.Bold, color = tokens.onGlassPrimary)
          Text(
            if (budgetOver) "عبور از بودجه!" else if (monthlyBudget > 0) "تنظیم‌شده" else "تنظیم بودجه",
            color = if (budgetOver) tokens.expenseColor else tokens.primaryAccent,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
          )
        }
        val ratio = if (monthlyBudget > 0) (currentMonthExpense.toFloat() / monthlyBudget.toFloat()).coerceIn(0f, 1f) else 0f
        GlassProgressBar(
          progress = ratio,
          accentColor = if (budgetOver) tokens.expenseColor else tokens.primaryAccent,
        )
        Text(
          "خرج تا امروز: ${JalaliCalendar.formatAmountMasked(currentMonthExpense, true, currency, hideAmounts)} / سقف: ${
            if (monthlyBudget > 0) JalaliCalendar.formatAmountMasked(monthlyBudget, true, currency, hideAmounts) else "تعریف نشده"
          }",
          style = MaterialTheme.typography.labelSmall,
          color = tokens.onGlassSecondary,
        )
      }
    }

    Spacer(Modifier.height(10.dp))

    if (goals.isEmpty()) {
      EmptyModuleState("هنوز صندوق پس‌اندازی تعریف نکرده‌اید.")
    } else {
      LazyColumn(
        contentPadding = PaddingValues(bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(goals, key = { it.id }) { goal ->
          val progress = if (goal.targetAmount > 0) {
            (goal.currentAmount.toFloat() / goal.targetAmount.toFloat()).coerceIn(0f, 1f)
          } else 0f
          val pct = (progress * 100f).toInt()
          val accent = Color(goal.colorHex)

          GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(goal.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = tokens.onGlassPrimary)
                  Text(
                    "${JalaliCalendar.formatAmountMasked(goal.currentAmount, false, currency, hideAmounts)} از ${JalaliCalendar.formatAmountMasked(goal.targetAmount, true, currency, hideAmounts)} (${JalaliCalendar.toPersianDigits(pct)}٪)",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                  )
                }
                IconButton(onClick = { onDeleteGoal(goal.id) }) {
                  Icon(Icons.Rounded.Delete, contentDescription = "حذف صندوق", tint = tokens.expenseColor)
                }
              }
              GlassProgressBar(progress = progress, accentColor = accent)
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { adjustTarget = goal to true }) {
                  Text("+ واریز به صندوق", color = tokens.incomeColor, fontWeight = FontWeight.Bold)
                }
                TextButton(onClick = { adjustTarget = goal to false }) {
                  Text("− برداشت", color = tokens.expenseColor, fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }
      }
    }
  }

  if (showAdd) {
    var title by remember { mutableStateOf("") }
    var target by remember { mutableStateOf("") }
    var initial by remember { mutableStateOf("0") }
    var note by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showAdd = false },
      containerColor = tokens.glassStrongFill,
      title = { Text("ایجاد صندوق پس‌انداز", fontWeight = FontWeight.Bold, color = tokens.onGlassPrimary) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          GlassInputField(title, { title = it }, "نام هدف (مثلاً خرید لپ‌تاپ / سفر)")
          GlassInputField(target, { target = it }, "مبلغ هدف ($currency)", isNumber = true)
          GlassInputField(initial, { initial = it }, "موجودی فعلی ($currency)", isNumber = true)
          GlassInputField(note, { note = it }, "یادداشت")
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onSaveGoal(title, target.toLongOrNull() ?: 0L, initial.toLongOrNull() ?: 0L, 0xFF10B981L, note)
            showAdd = false
          },
          colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent, contentColor = Color.White),
        ) { Text("ایجاد") }
      },
      dismissButton = { TextButton(onClick = { showAdd = false }) { Text("انصراف", color = tokens.onGlassPrimary) } },
    )
  }

  adjustTarget?.let { (goal, isDeposit) ->
    var amountText by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { adjustTarget = null },
      containerColor = tokens.glassStrongFill,
      title = { Text(if (isDeposit) "واریز به ${goal.title}" else "برداشت از ${goal.title}", color = tokens.onGlassPrimary, fontWeight = FontWeight.Bold) },
      text = { GlassInputField(amountText, { amountText = it }, "مبلغ ($currency)", isNumber = true) },
      confirmButton = {
        Button(
          onClick = {
            val amt = amountText.toLongOrNull() ?: 0L
            if (amt > 0L) onUpdateGoal(goal, if (isDeposit) amt else -amt)
            adjustTarget = null
          },
          colors = ButtonDefaults.buttonColors(
            containerColor = if (isDeposit) tokens.incomeColor else tokens.expenseColor,
            contentColor = Color.White,
          ),
        ) { Text("ثبت") }
      },
      dismissButton = { TextButton(onClick = { adjustTarget = null }) { Text("انصراف", color = tokens.onGlassPrimary) } },
    )
  }
}
