package com.example.ui.screens.modules

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Undo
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.JournalEntryEntity
import com.example.data.local.ReminderEntity
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalGlassTokens
import com.example.util.JalaliCalendar
import com.example.util.ReminderNotificationHelper

@Composable
fun AccountingProScreen(
  startInReminders: Boolean,
  journalEntries: List<JournalEntryEntity>,
  reminders: List<ReminderEntity>,
  totalAssets: Long,
  totalLiabilities: Long,
  currency: String,
  hideAmounts: Boolean,
  useGregorian: Boolean,
  onSaveJournal: (desc: String, debit: String, credit: String, amount: Long, costCenter: String) -> Unit,
  onToggleReverse: (JournalEntryEntity) -> Unit,
  onDeleteJournal: (String) -> Unit,
  onSaveReminder: (title: String, amount: Long, dueMillis: Long, cat: String) -> Unit,
  onToggleReminderDone: (ReminderEntity) -> Unit,
  onDeleteReminder: (String) -> Unit,
  onBack: () -> Unit,
) {
  val tokens = LocalGlassTokens.current
  val context = LocalContext.current
  var tab by remember { mutableStateOf(if (startInReminders) "REM" else "JOURNAL") }
  var showAdd by remember { mutableStateOf(false) }

  val notifPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { }

  val activeEntries = journalEntries.filter { !it.isReversed }
  val totalJournal = activeEntries.sumOf { it.amount }
  val equity = totalAssets - totalLiabilities

  ModuleScaffold(
    title = if (tab == "REM") "یادآورهای مالی" else "حسابداری پیشرفته",
    subtitle = if (tab == "REM") "پیگیری موعد قبوض، اقساط و تعهدات" else "سند دوبل، تراز آزمایشی، دفتر کل و ترازنامه",
    onBack = onBack,
    actionLabel = "ثبت جدید",
    onAction = { showAdd = true },
  ) {
    GlassChipRow(
      items = listOf("JOURNAL" to "سند دوبل", "TRIAL" to "تراز/ترازنامه", "REM" to "یادآورها"),
      selectedKey = tab,
      onSelect = { tab = it },
      modifier = Modifier.padding(vertical = 8.dp),
    )

    when (tab) {
      "JOURNAL" -> {
        SummaryMetricCard(
          label = "جمع گردش بدهکار = بستانکار (متوازن)",
          value = JalaliCalendar.formatAmountMasked(totalJournal, true, currency, hideAmounts),
          accent = tokens.incomeColor,
          modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        )
        if (journalEntries.isEmpty()) {
          EmptyModuleState("هنوز سند حسابداری دوبل ثبت نشده است.")
        } else {
          LazyColumn(contentPadding = PaddingValues(bottom = 110.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(journalEntries, key = { it.id }) { e ->
              GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      e.description + if (e.isReversed) " (اصلاح/معکوس شده)" else "",
                      fontWeight = FontWeight.Bold,
                      color = if (e.isReversed) tokens.onGlassSecondary else tokens.onGlassPrimary,
                    )
                    Text("بدهکار: ${e.debitAccount} | بستانکار: ${e.creditAccount}", style = MaterialTheme.typography.labelSmall, color = tokens.primaryAccent)
                    Text(
                      "${JalaliCalendar.formatAmountMasked(e.amount, true, currency, hideAmounts)} • مرکز هزینه: ${e.costCenter} • ${JalaliCalendar.formatDisplayDate(e.dateMillis, useGregorian)}",
                      style = MaterialTheme.typography.bodySmall,
                      color = tokens.onGlassSecondary,
                    )
                  }
                  IconButton(onClick = { onToggleReverse(e) }) {
                    Icon(Icons.Rounded.Undo, contentDescription = "سند اصلاحی", tint = tokens.secondaryAccent)
                  }
                  IconButton(onClick = { onDeleteJournal(e.id) }) {
                    Icon(Icons.Rounded.Delete, contentDescription = "حذف سند", tint = tokens.expenseColor)
                  }
                }
              }
            }
          }
        }
      }

      "TRIAL" -> {
        val ledger = remember(activeEntries) {
          val map = linkedMapOf<String, Pair<Long, Long>>()
          for (e in activeEntries) {
            val dPrev = map[e.debitAccount] ?: (0L to 0L)
            map[e.debitAccount] = (dPrev.first + e.amount) to dPrev.second
            val cPrev = map[e.creditAccount] ?: (0L to 0L)
            map[e.creditAccount] = cPrev.first to (cPrev.second + e.amount)
          }
          map.entries.toList()
        }

        LazyColumn(contentPadding = PaddingValues(bottom = 110.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          item {
            GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
              Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("خلاصه ترازنامه", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = tokens.onGlassPrimary)
                Text("کل دارایی‌ها (حساب‌ها + طلب + موجودی انبار): ${JalaliCalendar.formatAmountMasked(totalAssets, true, currency, hideAmounts)}", color = tokens.incomeColor)
                Text("کل بدهی‌ها: ${JalaliCalendar.formatAmountMasked(totalLiabilities, true, currency, hideAmounts)}", color = tokens.expenseColor)
                Text("حقوق صاحبان سرمایه (خالص دارایی): ${JalaliCalendar.formatAmountMasked(equity, true, currency, hideAmounts)}", fontWeight = FontWeight.Bold, color = tokens.primaryAccent)
              }
            }
          }
          item {
            Text("تراز آزمایشی و دفتر کل حساب‌ها", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = tokens.onGlassPrimary)
          }
          if (ledger.isEmpty()) {
            item { EmptyModuleState("برای مشاهده تراز آزمایشی ابتدا سند دوبل ثبت کنید.") }
          } else {
            items(ledger, key = { it.key }) { (account, pair) ->
              GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text(account, fontWeight = FontWeight.Bold, color = tokens.onGlassPrimary)
                  Column(horizontalAlignment = Alignment.End) {
                    Text("بد: ${JalaliCalendar.formatAmountMasked(pair.first, false, currency, hideAmounts)}", style = MaterialTheme.typography.labelSmall, color = tokens.incomeColor)
                    Text("بس: ${JalaliCalendar.formatAmountMasked(pair.second, false, currency, hideAmounts)}", style = MaterialTheme.typography.labelSmall, color = tokens.expenseColor)
                  }
                }
              }
            }
          }
        }
      }

      else -> {
        if (reminders.isEmpty()) {
          EmptyModuleState("هیچ یادآور مالی ثبت نشده است.")
        } else {
          LazyColumn(contentPadding = PaddingValues(bottom = 110.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(reminders, key = { it.id }) { r ->
              GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  IconButton(onClick = { onToggleReminderDone(r) }) {
                    Icon(
                      if (r.isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                      contentDescription = "تغییر وضعیت",
                      tint = if (r.isDone) tokens.incomeColor else tokens.primaryAccent,
                    )
                  }
                  Column(modifier = Modifier.weight(1f)) {
                    Text(r.title, fontWeight = FontWeight.Bold, color = if (r.isDone) tokens.onGlassSecondary else tokens.onGlassPrimary)
                    Text(
                      "${r.category} • سررسید: ${JalaliCalendar.formatDisplayDate(r.dueDateMillis, useGregorian)}" +
                        if (r.amount > 0) " • ${JalaliCalendar.formatAmountMasked(r.amount, true, currency, hideAmounts)}" else "",
                      style = MaterialTheme.typography.labelSmall,
                      color = tokens.onGlassSecondary,
                    )
                  }
                  IconButton(onClick = { onDeleteReminder(r.id) }) {
                    Icon(Icons.Rounded.Delete, contentDescription = "حذف یادآور", tint = tokens.expenseColor)
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  if (showAdd) {
    if (tab == "REM") {
      var title by remember { mutableStateOf("") }
      var amount by remember { mutableStateOf("0") }
      var days by remember { mutableStateOf("7") }
      var cat by remember { mutableStateOf("قبض / قسط") }
      AlertDialog(
        onDismissRequest = { showAdd = false },
        containerColor = tokens.glassStrongFill,
        title = { Text("ثبت یادآور جدید", fontWeight = FontWeight.Bold, color = tokens.onGlassPrimary) },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            GlassInputField(title, { title = it }, "عنوان یادآور")
            GlassInputField(amount, { amount = it }, "مبلغ ($currency)", isNumber = true)
            GlassInputField(days, { days = it }, "چند روز دیگر؟", isNumber = true)
            GlassInputField(cat, { cat = it }, "دسته‌بندی")
          }
        },
        confirmButton = {
          Button(
            onClick = {
              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !ReminderNotificationHelper.hasNotificationPermission(context)
              ) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
              }
              val due = System.currentTimeMillis() + (days.toLongOrNull() ?: 7L) * 86_400_000L
              val amt = amount.toLongOrNull() ?: 0L
              onSaveReminder(title, amt, due, cat)
              if (title.isNotBlank()) {
                ReminderNotificationHelper.scheduleReminder(
                  context = context,
                  requestCode = (due % 100000L).toInt(),
                  triggerAtMillis = due,
                  title = "یادآور مالی: $title",
                  body = if (amt > 0L) "مبلغ: ${JalaliCalendar.formatAmount(amt, true, currency)}" else cat,
                )
              }
              showAdd = false
            },
            colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent, contentColor = Color.White),
          ) { Text("ثبت") }
        },
        dismissButton = { TextButton(onClick = { showAdd = false }) { Text("انصراف", color = tokens.onGlassPrimary) } },
      )
    } else {
      var desc by remember { mutableStateOf("") }
      var debit by remember { mutableStateOf("بانک") }
      var credit by remember { mutableStateOf("درآمد فروش") }
      var amount by remember { mutableStateOf("") }
      var cost by remember { mutableStateOf("عمومی") }
      AlertDialog(
        onDismissRequest = { showAdd = false },
        containerColor = tokens.glassStrongFill,
        title = { Text("ثبت سند حسابداری دوبل", fontWeight = FontWeight.Bold, color = tokens.onGlassPrimary) },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            GlassInputField(desc, { desc = it }, "شرح سند")
            GlassInputField(debit, { debit = it }, "حساب بدهکار")
            GlassInputField(credit, { credit = it }, "حساب بستانکار")
            GlassInputField(amount, { amount = it }, "مبلغ ($currency)", isNumber = true)
            GlassInputField(cost, { cost = it }, "مرکز هزینه / پروژه")
          }
        },
        confirmButton = {
          Button(
            onClick = {
              onSaveJournal(desc, debit, credit, amount.toLongOrNull() ?: 0L, cost)
              showAdd = false
            },
            colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent, contentColor = Color.White),
          ) { Text("ثبت سند") }
        },
        dismissButton = { TextButton(onClick = { showAdd = false }) { Text("انصراف", color = tokens.onGlassPrimary) } },
      )
    }
  }
}
