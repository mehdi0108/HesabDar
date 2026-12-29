package com.example.ui.screens.modules

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.example.data.local.CurrencyWalletEntity
import com.example.data.local.FamilyMemberEntity
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalGlassTokens
import com.example.util.JalaliCalendar

@Composable
fun FamilyAndCurrenciesScreen(
  startInCurrencies: Boolean,
  familyMembers: List<FamilyMemberEntity>,
  currencies: List<CurrencyWalletEntity>,
  baseCurrency: String,
  hideAmounts: Boolean,
  onSaveFamily: (name: String, role: String, income: Long, expense: Long, sharePct: Int) -> Unit,
  onDeleteFamily: (String) -> Unit,
  onSaveCurrency: (code: String, titleFa: String, symbol: String, rate: Double, balance: Double) -> Unit,
  onDeleteCurrency: (String) -> Unit,
  onBack: () -> Unit,
) {
  val tokens = LocalGlassTokens.current
  var tab by remember { mutableStateOf(if (startInCurrencies) "CURR" else "FAMILY") }
  var showAdd by remember { mutableStateOf(false) }

  val totalFamIncome = familyMembers.sumOf { it.monthlyIncome }
  val totalFamExpense = familyMembers.sumOf { it.monthlyExpense }
  val totalConverted = currencies.sumOf { (it.balance * it.rateToBase).toLong() }

  ModuleScaffold(
    title = if (tab == "FAMILY") "حسابداری خانوادگی" else "چندارزی و تبدیل",
    subtitle = if (tab == "FAMILY") "اعضای خانواده، تقسیم خرج و بودجه خانه" else "مدیریت کیف پول‌های ارزی و ارزش تبدیل‌شده",
    onBack = onBack,
    actionLabel = "افزودن",
    onAction = { showAdd = true },
  ) {
    GlassChipRow(
      items = listOf("FAMILY" to "اعضای خانواده", "CURR" to "کیف پول ارزی"),
      selectedKey = tab,
      onSelect = { tab = it },
      modifier = Modifier.padding(vertical = 8.dp),
    )

    if (tab == "FAMILY") {
      Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SummaryMetricCard("درآمد خانواده", JalaliCalendar.formatAmountMasked(totalFamIncome, false, baseCurrency, hideAmounts), tokens.incomeColor, Modifier.weight(1f))
        SummaryMetricCard("خرج خانه", JalaliCalendar.formatAmountMasked(totalFamExpense, false, baseCurrency, hideAmounts), tokens.expenseColor, Modifier.weight(1f))
        SummaryMetricCard("باقیمانده", JalaliCalendar.formatAmountMasked(totalFamIncome - totalFamExpense, false, baseCurrency, hideAmounts), tokens.primaryAccent, Modifier.weight(1f))
      }
      if (familyMembers.isEmpty()) {
        EmptyModuleState("هنوز عضوی در حساب خانوادگی ثبت نکرده‌اید.")
      } else {
        LazyColumn(contentPadding = PaddingValues(bottom = 110.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          items(familyMembers, key = { it.id }) { m ->
            val fairShare = (totalFamExpense * m.sharePercent) / 100L
            GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("${m.name} (${m.role})", fontWeight = FontWeight.Bold, color = tokens.onGlassPrimary)
                  Text(
                    "درآمد: ${JalaliCalendar.formatAmountMasked(m.monthlyIncome, false, baseCurrency, hideAmounts)} • خرج: ${JalaliCalendar.formatAmountMasked(m.monthlyExpense, true, baseCurrency, hideAmounts)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.onGlassSecondary,
                  )
                  Text(
                    "سهم از هزینه مشترک (${JalaliCalendar.toPersianDigits(m.sharePercent)}٪): ${JalaliCalendar.formatAmountMasked(fairShare, true, baseCurrency, hideAmounts)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.primaryAccent,
                  )
                }
                IconButton(onClick = { onDeleteFamily(m.id) }) {
                  Icon(Icons.Rounded.Delete, contentDescription = "حذف عضو", tint = tokens.expenseColor)
                }
              }
            }
          }
        }
      }
    } else {
      SummaryMetricCard(
        label = "ارزش کل دارایی‌های ارزی به $baseCurrency",
        value = JalaliCalendar.formatAmountMasked(totalConverted, true, baseCurrency, hideAmounts),
        accent = tokens.incomeColor,
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
      )
      if (currencies.isEmpty()) {
        EmptyModuleState("هنوز ارز یا طلایی ثبت نکرده‌اید.")
      } else {
        LazyColumn(contentPadding = PaddingValues(bottom = 110.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          items(currencies, key = { it.id }) { c ->
            val valueInBase = (c.balance * c.rateToBase).toLong()
            GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("${c.titleFa} (${c.code})", fontWeight = FontWeight.Bold, color = tokens.onGlassPrimary)
                  Text(
                    "موجودی: ${if (hideAmounts) "••••" else c.balance} ${c.symbol} • نرخ: ${JalaliCalendar.formatAmount(c.rateToBase.toLong(), true, baseCurrency)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.onGlassSecondary,
                  )
                  Text(
                    "معادل: ${JalaliCalendar.formatAmountMasked(valueInBase, true, baseCurrency, hideAmounts)}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.incomeColor,
                  )
                }
                IconButton(onClick = { onDeleteCurrency(c.id) }) {
                  Icon(Icons.Rounded.Delete, contentDescription = "حذف ارز", tint = tokens.expenseColor)
                }
              }
            }
          }
        }
      }
    }
  }

  if (showAdd) {
    if (tab == "FAMILY") {
      var name by remember { mutableStateOf("") }
      var role by remember { mutableStateOf("عضو خانواده") }
      var inc by remember { mutableStateOf("0") }
      var exp by remember { mutableStateOf("0") }
      var pct by remember { mutableStateOf("50") }
      AlertDialog(
        onDismissRequest = { showAdd = false },
        containerColor = tokens.glassStrongFill,
        title = { Text("افزودن عضو خانواده", fontWeight = FontWeight.Bold, color = tokens.onGlassPrimary) },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            GlassInputField(name, { name = it }, "نام")
            GlassInputField(role, { role = it }, "نقش (مثلاً همسر، فرزند)")
            GlassInputField(inc, { inc = it }, "درآمد ماهانه ($baseCurrency)", isNumber = true)
            GlassInputField(exp, { exp = it }, "خرج ماهانه ($baseCurrency)", isNumber = true)
            GlassInputField(pct, { pct = it }, "درصد سهم هزینه مشترک (۰ تا ۱۰۰)", isNumber = true)
          }
        },
        confirmButton = {
          Button(
            onClick = {
              onSaveFamily(name, role, inc.toLongOrNull() ?: 0L, exp.toLongOrNull() ?: 0L, pct.toIntOrNull() ?: 50)
              showAdd = false
            },
            colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent, contentColor = Color.White),
          ) { Text("ثبت") }
        },
        dismissButton = { TextButton(onClick = { showAdd = false }) { Text("انصراف", color = tokens.onGlassPrimary) } },
      )
    } else {
      var code by remember { mutableStateOf("USD") }
      var title by remember { mutableStateOf("دلار آمریکا") }
      var symbol by remember { mutableStateOf("$") }
      var rate by remember { mutableStateOf("") }
      var bal by remember { mutableStateOf("") }
      AlertDialog(
        onDismissRequest = { showAdd = false },
        containerColor = tokens.glassStrongFill,
        title = { Text("افزودن کیف پول ارزی", fontWeight = FontWeight.Bold, color = tokens.onGlassPrimary) },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            GlassInputField(code, { code = it }, "کد ارز (USD, EUR, GOLD...)")
            GlassInputField(title, { title = it }, "نام فارسی")
            GlassInputField(symbol, { symbol = it }, "نماد")
            GlassInputField(rate, { rate = it }, "نرخ تبدیل به $baseCurrency", isNumber = true)
            GlassInputField(bal, { bal = it }, "موجودی")
          }
        },
        confirmButton = {
          Button(
            onClick = {
              onSaveCurrency(code, title, symbol, rate.toDoubleOrNull() ?: 0.0, bal.toDoubleOrNull() ?: 0.0)
              showAdd = false
            },
            colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent, contentColor = Color.White),
          ) { Text("ثبت") }
        },
        dismissButton = { TextButton(onClick = { showAdd = false }) { Text("انصراف", color = tokens.onGlassPrimary) } },
      )
    }
  }
}
