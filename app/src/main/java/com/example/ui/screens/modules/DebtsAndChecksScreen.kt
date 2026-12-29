package com.example.ui.screens.modules

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Share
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
import com.example.data.local.CheckEntity
import com.example.data.local.DebtEntity
import com.example.data.local.InstallmentEntity
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalGlassTokens
import com.example.util.JalaliCalendar

@Composable
fun DebtsAndChecksScreen(
  startInChecksTab: Boolean,
  debts: List<DebtEntity>,
  checks: List<CheckEntity>,
  installments: List<InstallmentEntity>,
  currency: String,
  hideAmounts: Boolean,
  useGregorian: Boolean,
  onSaveDebt: (party: String, phone: String, kind: String, total: Long, dueMillis: Long, guarantee: String, note: String) -> Unit,
  onPayDebt: (DebtEntity, Long) -> Unit,
  onSettleDebt: (DebtEntity) -> Unit,
  onDeleteDebt: (String) -> Unit,
  onSaveCheck: (dir: String, party: String, bank: String, number: String, amount: Long, dueMillis: Long, note: String) -> Unit,
  onUpdateCheckStatus: (CheckEntity, String) -> Unit,
  onDeleteCheck: (String) -> Unit,
  onSaveInstallment: (title: String, party: String, dir: String, amount: Long, totalCount: Int, dueMillis: Long, note: String) -> Unit,
  onPayInstallment: (InstallmentEntity) -> Unit,
  onDeleteInstallment: (String) -> Unit,
  onShareReminder: (String, String) -> Unit,
  onBack: () -> Unit,
) {
  val tokens = LocalGlassTokens.current
  var activeSubTab by remember { mutableStateOf(if (startInChecksTab) "CHECKS" else "DEBTS") }
  var showAddDialog by remember { mutableStateOf(false) }
  var payDebtTarget by remember { mutableStateOf<DebtEntity?>(null) }

  val totalCredit = debts.filter { it.kind == "CREDIT" && !it.isSettled }.sumOf { it.totalAmount - it.paidAmount }
  val totalDebt = debts.filter { it.kind == "DEBT" && !it.isSettled }.sumOf { it.totalAmount - it.paidAmount }

  ModuleScaffold(
    title = if (activeSubTab == "DEBTS") "بدهکاری و طلبکاری" else "چک و اقساط",
    subtitle = "پیگیری سررسیدها، پرداخت مرحله‌ای و ارسال یادآوری",
    onBack = onBack,
    actionLabel = "ثبت جدید",
    onAction = { showAddDialog = true },
  ) {
    GlassChipRow(
      items = listOf("DEBTS" to "بدهی/طلب", "CHECKS" to "چک‌ها", "INST" to "اقساط"),
      selectedKey = activeSubTab,
      onSelect = { activeSubTab = it },
      modifier = Modifier.padding(vertical = 8.dp),
    )

    when (activeSubTab) {
      "DEBTS" -> {
        Row(
          modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          SummaryMetricCard(
            label = "طلب‌های باقیمانده",
            value = JalaliCalendar.formatAmountMasked(totalCredit, true, currency, hideAmounts),
            accent = tokens.incomeColor,
            modifier = Modifier.weight(1f),
          )
          SummaryMetricCard(
            label = "بدهی‌های باقیمانده",
            value = JalaliCalendar.formatAmountMasked(totalDebt, true, currency, hideAmounts),
            accent = tokens.expenseColor,
            modifier = Modifier.weight(1f),
          )
        }
        if (debts.isEmpty()) {
          EmptyModuleState("موردی برای بدهکاری یا طلبکاری ثبت نشده است.")
        } else {
          LazyColumn(
            contentPadding = PaddingValues(bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            items(debts, key = { it.id }) { d ->
              val remaining = (d.totalAmount - d.paidAmount).coerceAtLeast(0L)
              val accent = if (d.isSettled) tokens.onGlassSecondary else if (d.kind == "CREDIT") tokens.incomeColor else tokens.expenseColor
              GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        "${d.partyName} (${if (d.kind == "CREDIT") "طلب" else "بدهی"})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = tokens.onGlassPrimary,
                      )
                      val due = if (d.dueDateMillis > 0) JalaliCalendar.formatDisplayDate(d.dueDateMillis, useGregorian) else "بدون سررسید"
                      Text("سررسید: $due • مانده: ${JalaliCalendar.formatAmountMasked(remaining, true, currency, hideAmounts)}",
                        style = MaterialTheme.typography.labelSmall, color = accent)
                      if (d.guarantee.isNotBlank() || d.note.isNotBlank()) {
                        Text("${d.guarantee} ${d.note}".trim(), style = MaterialTheme.typography.bodySmall, color = tokens.onGlassSecondary)
                      }
                    }
                    IconButton(onClick = {
                      val statement = "صورت‌حساب ${d.partyName}\nنوع: ${if (d.kind == "CREDIT") "طلب" else "بدهی"}\n" +
                        "مبلغ کل: ${JalaliCalendar.formatAmount(d.totalAmount, true, currency)}\n" +
                        "پرداخت‌شده: ${JalaliCalendar.formatAmount(d.paidAmount, true, currency)}\n" +
                        "مانده: ${JalaliCalendar.formatAmount(remaining, true, currency)}"
                      onShareReminder("یادآوری حساب ${d.partyName}", statement)
                    }) {
                      Icon(Icons.Rounded.Share, contentDescription = "ارسال یادآوری", tint = tokens.primaryAccent)
                    }
                    IconButton(onClick = { onDeleteDebt(d.id) }) {
                      Icon(Icons.Rounded.Delete, contentDescription = "حذف", tint = tokens.expenseColor)
                    }
                  }
                  if (!d.isSettled) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                      TextButton(onClick = { payDebtTarget = d }) {
                        Text("پرداخت مرحله‌ای", color = tokens.primaryAccent, fontWeight = FontWeight.Bold)
                      }
                      TextButton(onClick = { onSettleDebt(d) }) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp), tint = tokens.incomeColor)
                        Spacer(Modifier.width(4.dp))
                        Text("تسویه کامل", color = tokens.incomeColor, fontWeight = FontWeight.Bold)
                      }
                    }
                  } else {
                    Text("تسویه شده", style = MaterialTheme.typography.labelSmall, color = tokens.incomeColor, fontWeight = FontWeight.Bold)
                  }
                }
              }
            }
          }
        }
      }

      "CHECKS" -> {
        val now = System.currentTimeMillis()
        if (checks.isEmpty()) {
          EmptyModuleState("هیچ چک دریافتی یا پرداختی ثبت نشده است.")
        } else {
          LazyColumn(
            contentPadding = PaddingValues(bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            items(checks, key = { it.id }) { c ->
              val isSoon = c.status == "PENDING" && c.dueDateMillis - now < 7L * 24 * 60 * 60 * 1000
              GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        "${c.partyName} • ${if (c.direction == "RECEIVED") "دریافتی" else "پرداختی"}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.onGlassPrimary,
                      )
                      Text(
                        "بانک ${c.bankName} • شماره ${c.checkNumber}",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.onGlassSecondary,
                      )
                      Text(
                        "${JalaliCalendar.formatAmountMasked(c.amount, true, currency, hideAmounts)} • سررسید ${JalaliCalendar.formatDisplayDate(c.dueDateMillis, useGregorian)}" +
                          if (isSoon) " (نزدیک سررسید)" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isSoon) tokens.expenseColor else tokens.primaryAccent,
                        fontWeight = FontWeight.SemiBold,
                      )
                    }
                    IconButton(onClick = { onDeleteCheck(c.id) }) {
                      Icon(Icons.Rounded.Delete, contentDescription = "حذف چک", tint = tokens.expenseColor)
                    }
                  }
                  GlassChipRow(
                    items = listOf("PENDING" to "در انتظار", "CLEARED" to "پاس شده", "BOUNCED" to "برگشتی"),
                    selectedKey = c.status,
                    onSelect = { onUpdateCheckStatus(c, it) },
                  )
                }
              }
            }
          }
        }
      }

      else -> {
        val now = System.currentTimeMillis()
        if (installments.isEmpty()) {
          EmptyModuleState("هیچ قسطی ثبت نشده است.")
        } else {
          LazyColumn(
            contentPadding = PaddingValues(bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            items(installments, key = { it.id }) { inst ->
              val remainingCount = (inst.totalCount - inst.paidCount).coerceAtLeast(0)
              val overdue = remainingCount > 0 && inst.nextDueDateMillis < now
              GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(inst.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = tokens.onGlassPrimary)
                      Text(
                        "${if (inst.direction == "RECEIVABLE") "دریافتی" else "پرداختی"} • ${inst.partyName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.onGlassSecondary,
                      )
                      Text(
                        "قسط: ${JalaliCalendar.formatAmountMasked(inst.installmentAmount, true, currency, hideAmounts)} • باقیمانده: ${JalaliCalendar.toPersianDigits(remainingCount)} از ${JalaliCalendar.toPersianDigits(inst.totalCount)}" +
                          if (overdue) " (عقب‌افتاده)" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (overdue) tokens.expenseColor else tokens.incomeColor,
                      )
                    }
                    IconButton(onClick = { onDeleteInstallment(inst.id) }) {
                      Icon(Icons.Rounded.Delete, contentDescription = "حذف قسط", tint = tokens.expenseColor)
                    }
                  }
                  if (remainingCount > 0) {
                    Button(
                      onClick = { onPayInstallment(inst) },
                      colors = ButtonDefaults.buttonColors(containerColor = tokens.incomeColor, contentColor = Color.White),
                      modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) { Text("ثبت پرداخت قسط بعدی") }
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  payDebtTarget?.let { target ->
    var payText by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { payDebtTarget = null },
      containerColor = tokens.glassStrongFill,
      title = { Text("پرداخت مرحله‌ای (${target.partyName})", color = tokens.onGlassPrimary, fontWeight = FontWeight.Bold) },
      text = { GlassInputField(payText, { payText = it }, "مبلغ پرداخت ($currency)", isNumber = true) },
      confirmButton = {
        Button(
          onClick = {
            onPayDebt(target, payText.toLongOrNull() ?: 0L)
            payDebtTarget = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent, contentColor = Color.White),
        ) { Text("ثبت") }
      },
      dismissButton = {
        TextButton(onClick = { payDebtTarget = null }) { Text("انصراف", color = tokens.onGlassPrimary) }
      },
    )
  }

  if (showAddDialog) {
    when (activeSubTab) {
      "DEBTS" -> {
        var party by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var kind by remember { mutableStateOf("CREDIT") }
        var amount by remember { mutableStateOf("") }
        var daysLater by remember { mutableStateOf("30") }
        var guarantee by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        AlertDialog(
          onDismissRequest = { showAddDialog = false },
          containerColor = tokens.glassStrongFill,
          title = { Text("ثبت بدهی / طلب", fontWeight = FontWeight.Bold, color = tokens.onGlassPrimary) },
          text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              GlassChipRow(listOf("CREDIT" to "طلب از دیگران", "DEBT" to "بدهی ما"), kind, { kind = it })
              GlassInputField(party, { party = it }, "نام شخص یا فروشگاه")
              GlassInputField(phone, { phone = it }, "شماره تماس (اختیاری)", isNumber = true)
              GlassInputField(amount, { amount = it }, "مبلغ ($currency)", isNumber = true)
              GlassInputField(daysLater, { daysLater = it }, "سررسید چند روز دیگر؟", isNumber = true)
              GlassInputField(guarantee, { guarantee = it }, "ضمانت (مثلاً سفته / چک)")
              GlassInputField(note, { note = it }, "توضیحات")
            }
          },
          confirmButton = {
            Button(
              onClick = {
                val due = System.currentTimeMillis() + (daysLater.toLongOrNull() ?: 30L) * 86_400_000L
                onSaveDebt(party, phone, kind, amount.toLongOrNull() ?: 0L, due, guarantee, note)
                showAddDialog = false
              },
              colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent, contentColor = Color.White),
            ) { Text("ذخیره") }
          },
          dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("انصراف", color = tokens.onGlassPrimary) } },
        )
      }

      "CHECKS" -> {
        var dir by remember { mutableStateOf("RECEIVED") }
        var party by remember { mutableStateOf("") }
        var bank by remember { mutableStateOf("") }
        var num by remember { mutableStateOf("") }
        var amount by remember { mutableStateOf("") }
        var daysLater by remember { mutableStateOf("15") }
        AlertDialog(
          onDismissRequest = { showAddDialog = false },
          containerColor = tokens.glassStrongFill,
          title = { Text("ثبت چک جدید", fontWeight = FontWeight.Bold, color = tokens.onGlassPrimary) },
          text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              GlassChipRow(listOf("RECEIVED" to "دریافتی", "ISSUED" to "پرداختی"), dir, { dir = it })
              GlassInputField(party, { party = it }, "نام طرف حساب")
              GlassInputField(bank, { bank = it }, "نام بانک")
              GlassInputField(num, { num = it }, "شماره چک / صیاد", isNumber = true)
              GlassInputField(amount, { amount = it }, "مبلغ چک ($currency)", isNumber = true)
              GlassInputField(daysLater, { daysLater = it }, "سررسید چند روز دیگر؟", isNumber = true)
            }
          },
          confirmButton = {
            Button(
              onClick = {
                val due = System.currentTimeMillis() + (daysLater.toLongOrNull() ?: 15L) * 86_400_000L
                onSaveCheck(dir, party, bank, num, amount.toLongOrNull() ?: 0L, due, "")
                showAddDialog = false
              },
              colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent, contentColor = Color.White),
            ) { Text("ذخیره") }
          },
          dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("انصراف", color = tokens.onGlassPrimary) } },
        )
      }

      else -> {
        var title by remember { mutableStateOf("") }
        var party by remember { mutableStateOf("") }
        var dir by remember { mutableStateOf("PAYABLE") }
        var amount by remember { mutableStateOf("") }
        var count by remember { mutableStateOf("12") }
        AlertDialog(
          onDismissRequest = { showAddDialog = false },
          containerColor = tokens.glassStrongFill,
          title = { Text("ثبت اقساط جدید", fontWeight = FontWeight.Bold, color = tokens.onGlassPrimary) },
          text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              GlassChipRow(listOf("PAYABLE" to "پرداختی", "RECEIVABLE" to "دریافتی"), dir, { dir = it })
              GlassInputField(title, { title = it }, "عنوان (مثلاً وام مسکن)")
              GlassInputField(party, { party = it }, "بانک یا طرف حساب")
              GlassInputField(amount, { amount = it }, "مبلغ هر قسط ($currency)", isNumber = true)
              GlassInputField(count, { count = it }, "تعداد کل اقساط", isNumber = true)
            }
          },
          confirmButton = {
            Button(
              onClick = {
                onSaveInstallment(
                  title, party, dir, amount.toLongOrNull() ?: 0L, count.toIntOrNull() ?: 1,
                  System.currentTimeMillis() + 30L * 86_400_000L, "",
                )
                showAddDialog = false
              },
              colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent, contentColor = Color.White),
            ) { Text("ذخیره") }
          },
          dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("انصراف", color = tokens.onGlassPrimary) } },
        )
      }
    }
  }
}
