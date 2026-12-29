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
import com.example.data.local.EmployeeEntity
import com.example.data.local.VehicleLogEntity
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalGlassTokens
import com.example.util.JalaliCalendar

@Composable
fun VehicleAndPayrollScreen(
  startInPayroll: Boolean,
  vehicleLogs: List<VehicleLogEntity>,
  employees: List<EmployeeEntity>,
  currency: String,
  hideAmounts: Boolean,
  useGregorian: Boolean,
  onSaveVehicleLog: (vehicle: String, type: String, amount: Long, odo: Int, nextService: Int, note: String) -> Unit,
  onDeleteVehicleLog: (String) -> Unit,
  onSaveEmployee: (name: String, role: String, base: Long, overtime: Long, bonus: Long, deduct: Long, advance: Long, leaves: Int) -> Unit,
  onMarkPaid: (EmployeeEntity, String) -> Unit,
  onDeleteEmployee: (String) -> Unit,
  onShareText: (String, String) -> Unit,
  onBack: () -> Unit,
) {
  val tokens = LocalGlassTokens.current
  var tab by remember { mutableStateOf(if (startInPayroll) "PAYROLL" else "VEHICLE") }
  var showAdd by remember { mutableStateOf(false) }

  val vIncome = vehicleLogs.filter { it.logType == "INCOME" }.sumOf { it.amount }
  val vExpense = vehicleLogs.filter { it.logType != "INCOME" }.sumOf { it.amount }
  val maxOdo = vehicleLogs.maxOfOrNull { it.odometerKm } ?: 0
  val nextService = vehicleLogs.filter { it.nextServiceKm > 0 }.minOfOrNull { it.nextServiceKm } ?: 0

  ModuleScaffold(
    title = if (tab == "VEHICLE") "خودرو و رانندگان" else "حقوق و کارمندان",
    subtitle = if (tab == "VEHICLE") "درآمد روزانه، سوخت، تعمیرات و سرویس دوره‌ای" else "محاسبه حقوق خالص، مساعده، مرخصی و فیش حقوقی",
    onBack = onBack,
    actionLabel = "ثبت جدید",
    onAction = { showAdd = true },
  ) {
    GlassChipRow(
      items = listOf("VEHICLE" to "مدیریت خودرو", "PAYROLL" to "حقوق و دستمزد"),
      selectedKey = tab,
      onSelect = { tab = it },
      modifier = Modifier.padding(vertical = 8.dp),
    )

    if (tab == "VEHICLE") {
      Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SummaryMetricCard("درآمد خودرو", JalaliCalendar.formatAmountMasked(vIncome, false, currency, hideAmounts), tokens.incomeColor, Modifier.weight(1f))
        SummaryMetricCard("هزینه سوخت/تعمیر", JalaliCalendar.formatAmountMasked(vExpense, false, currency, hideAmounts), tokens.expenseColor, Modifier.weight(1f))
        SummaryMetricCard("سود خالص", JalaliCalendar.formatAmountMasked(vIncome - vExpense, false, currency, hideAmounts), tokens.primaryAccent, Modifier.weight(1f))
      }
      if (nextService > 0 && maxOdo > 0) {
        val remain = nextService - maxOdo
        Text(
          if (remain <= 500) "هشدار سرویس: تعویض روغن/سرویس بعدی نزدیک است (${JalaliCalendar.toPersianDigits(remain)} کیلومتر مانده)"
          else "کیلومتر فعلی: ${JalaliCalendar.toPersianDigits(maxOdo)} • سرویس بعدی: ${JalaliCalendar.toPersianDigits(nextService)}",
          style = MaterialTheme.typography.labelMedium,
          color = if (remain <= 500) tokens.expenseColor else tokens.primaryAccent,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(bottom = 8.dp),
        )
      }

      if (vehicleLogs.isEmpty()) {
        EmptyModuleState("هنوز گزارشی برای خودرو ثبت نکرده‌اید.")
      } else {
        LazyColumn(contentPadding = PaddingValues(bottom = 110.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          items(vehicleLogs, key = { it.id }) { log ->
            val label = when (log.logType) {
              "INCOME" -> "درآمد روزانه"
              "FUEL" -> "سوخت / بنزین"
              "REPAIR" -> "تعمیرات"
              "INSURANCE" -> "بیمه"
              "TIRE" -> "لاستیک"
              else -> "تعویض روغن / سرویس"
            }
            GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("${log.vehicleName} • $label", fontWeight = FontWeight.Bold, color = tokens.onGlassPrimary)
                  Text(
                    "${JalaliCalendar.formatAmountMasked(log.amount, true, currency, hideAmounts)} • ${JalaliCalendar.formatDisplayDate(log.dateMillis, useGregorian)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (log.logType == "INCOME") tokens.incomeColor else tokens.expenseColor,
                  )
                  if (log.odometerKm > 0 || log.note.isNotBlank()) {
                    Text(
                      buildString {
                        if (log.odometerKm > 0) append("کیلومتر: ${JalaliCalendar.toPersianDigits(log.odometerKm)} ")
                        if (log.note.isNotBlank()) append(log.note)
                      },
                      style = MaterialTheme.typography.labelSmall,
                      color = tokens.onGlassSecondary,
                    )
                  }
                }
                IconButton(onClick = { onDeleteVehicleLog(log.id) }) {
                  Icon(Icons.Rounded.Delete, contentDescription = "حذف", tint = tokens.expenseColor)
                }
              }
            }
          }
        }
      }
    } else {
      val totalPayroll = employees.sumOf { it.baseSalary + it.overtimePay + it.bonus - it.deductions - it.advance }
      SummaryMetricCard(
        label = "مجموع حقوق قابل پرداخت ماهانه",
        value = JalaliCalendar.formatAmountMasked(totalPayroll, true, currency, hideAmounts),
        accent = tokens.primaryAccent,
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
      )

      if (employees.isEmpty()) {
        EmptyModuleState("هنوز کارمندی ثبت نکرده‌اید.")
      } else {
        LazyColumn(contentPadding = PaddingValues(bottom = 110.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          items(employees, key = { it.id }) { emp ->
            val net = emp.baseSalary + emp.overtimePay + emp.bonus - emp.deductions - emp.advance
            GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
              Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text("${emp.fullName} (${emp.role})", fontWeight = FontWeight.Bold, color = tokens.onGlassPrimary)
                    Text(
                      "حقوق خالص: ${JalaliCalendar.formatAmountMasked(net, true, currency, hideAmounts)} • مرخصی: ${JalaliCalendar.toPersianDigits(emp.leavesCount)} روز",
                      style = MaterialTheme.typography.bodySmall,
                      color = tokens.incomeColor,
                    )
                    if (emp.lastPaidMonth.isNotBlank()) {
                      Text("آخرین پرداخت: ${emp.lastPaidMonth}", style = MaterialTheme.typography.labelSmall, color = tokens.onGlassSecondary)
                    }
                  }
                  IconButton(onClick = {
                    val slip = """
                      فیش حقوقی — ${emp.fullName} (${emp.role})
                      حقوق پایه: ${JalaliCalendar.formatAmount(emp.baseSalary, true, currency)}
                      اضافه‌کاری: ${JalaliCalendar.formatAmount(emp.overtimePay, true, currency)}
                      پاداش: ${JalaliCalendar.formatAmount(emp.bonus, true, currency)}
                      کسورات: ${JalaliCalendar.formatAmount(emp.deductions, true, currency)}
                      مساعده: ${JalaliCalendar.formatAmount(emp.advance, true, currency)}
                      خالص پرداختی: ${JalaliCalendar.formatAmount(net, true, currency)}
                    """.trimIndent()
                    onShareText("فیش حقوقی ${emp.fullName}", slip)
                  }) {
                    Icon(Icons.Rounded.Share, contentDescription = "فیش حقوقی", tint = tokens.primaryAccent)
                  }
                  IconButton(onClick = { onDeleteEmployee(emp.id) }) {
                    Icon(Icons.Rounded.Delete, contentDescription = "حذف کارمند", tint = tokens.expenseColor)
                  }
                }
                TextButton(onClick = { onMarkPaid(emp, JalaliCalendar.today().formatMonthYear()) }) {
                  Text("ثبت پرداخت حقوق ماه جاری", color = tokens.primaryAccent, fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }
      }
    }
  }

  if (showAdd) {
    if (tab == "VEHICLE") {
      var vehicle by remember { mutableStateOf("خودرو اصلی") }
      var type by remember { mutableStateOf("INCOME") }
      var amount by remember { mutableStateOf("") }
      var odo by remember { mutableStateOf("") }
      var nextS by remember { mutableStateOf("") }
      var note by remember { mutableStateOf("") }
      AlertDialog(
        onDismissRequest = { showAdd = false },
        containerColor = tokens.glassStrongFill,
        title = { Text("ثبت گزارش خودرو", fontWeight = FontWeight.Bold, color = tokens.onGlassPrimary) },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            GlassChipRow(listOf("INCOME" to "درآمد", "FUEL" to "سوخت", "REPAIR" to "تعمیر"), type, { type = it })
            GlassChipRow(listOf("INSURANCE" to "بیمه", "TIRE" to "لاستیک", "SERVICE" to "سرویس"), type, { type = it })
            GlassInputField(vehicle, { vehicle = it }, "نام خودرو")
            GlassInputField(amount, { amount = it }, "مبلغ ($currency)", isNumber = true)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              GlassInputField(odo, { odo = it }, "کیلومتر فعلی", isNumber = true, modifier = Modifier.weight(1f))
              GlassInputField(nextS, { nextS = it }, "سرویس بعدی", isNumber = true, modifier = Modifier.weight(1f))
            }
            GlassInputField(note, { note = it }, "توضیحات")
          }
        },
        confirmButton = {
          Button(
            onClick = {
              onSaveVehicleLog(vehicle, type, amount.toLongOrNull() ?: 0L, odo.toIntOrNull() ?: 0, nextS.toIntOrNull() ?: 0, note)
              showAdd = false
            },
            colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent, contentColor = Color.White),
          ) { Text("ثبت") }
        },
        dismissButton = { TextButton(onClick = { showAdd = false }) { Text("انصراف", color = tokens.onGlassPrimary) } },
      )
    } else {
      var name by remember { mutableStateOf("") }
      var role by remember { mutableStateOf("کارمند") }
      var base by remember { mutableStateOf("") }
      var ot by remember { mutableStateOf("0") }
      var bonus by remember { mutableStateOf("0") }
      var ded by remember { mutableStateOf("0") }
      var adv by remember { mutableStateOf("0") }
      var leaves by remember { mutableStateOf("0") }
      AlertDialog(
        onDismissRequest = { showAdd = false },
        containerColor = tokens.glassStrongFill,
        title = { Text("افزودن کارمند و حقوق", fontWeight = FontWeight.Bold, color = tokens.onGlassPrimary) },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            GlassInputField(name, { name = it }, "نام و نام خانوادگی")
            GlassInputField(role, { role = it }, "سمت")
            GlassInputField(base, { base = it }, "حقوق پایه ($currency)", isNumber = true)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              GlassInputField(ot, { ot = it }, "اضافه‌کاری", isNumber = true, modifier = Modifier.weight(1f))
              GlassInputField(bonus, { bonus = it }, "پاداش", isNumber = true, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              GlassInputField(ded, { ded = it }, "کسورات", isNumber = true, modifier = Modifier.weight(1f))
              GlassInputField(adv, { adv = it }, "مساعده", isNumber = true, modifier = Modifier.weight(1f))
            }
            GlassInputField(leaves, { leaves = it }, "روزهای مرخصی", isNumber = true)
          }
        },
        confirmButton = {
          Button(
            onClick = {
              onSaveEmployee(
                name, role, base.toLongOrNull() ?: 0L, ot.toLongOrNull() ?: 0L,
                bonus.toLongOrNull() ?: 0L, ded.toLongOrNull() ?: 0L,
                adv.toLongOrNull() ?: 0L, leaves.toIntOrNull() ?: 0,
              )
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
