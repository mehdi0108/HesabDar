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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.data.local.AccountEntity
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalGlassTokens
import com.example.util.JalaliCalendar

@Composable
fun AccountsScreen(
  accounts: List<AccountEntity>,
  currency: String,
  hideAmounts: Boolean,
  onSaveAccount: (name: String, type: String, bankName: String, cardLast4: String, balance: Long, currency: String) -> Unit,
  onAdjustBalance: (AccountEntity, Long) -> Unit,
  onTransfer: (AccountEntity, AccountEntity, Long) -> Unit,
  onDeleteAccount: (String) -> Unit,
  onBack: () -> Unit,
) {
  val tokens = LocalGlassTokens.current
  var showAddDialog by remember { mutableStateOf(false) }
  var showTransferDialog by remember { mutableStateOf(false) }
  var adjustTarget by remember { mutableStateOf<Pair<AccountEntity, Boolean>?>(null) }

  val totalBalance = accounts.sumOf { it.balance }
  val cashTotal = accounts.filter { it.type == "CASH" }.sumOf { it.balance }
  val bankTotal = accounts.filter { it.type == "BANK" }.sumOf { it.balance }

  ModuleScaffold(
    title = "حساب‌ها و بانک‌ها",
    subtitle = "نقدی، کارت‌های بانکی و انتقال وجه",
    onBack = onBack,
    actionLabel = "حساب جدید",
    onAction = { showAddDialog = true },
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      SummaryMetricCard(
        label = "موجودی کل حساب‌ها",
        value = JalaliCalendar.formatAmountMasked(totalBalance, true, currency, hideAmounts),
        accent = tokens.primaryAccent,
        modifier = Modifier.weight(1.4f),
      )
      SummaryMetricCard(
        label = "بانکی",
        value = JalaliCalendar.formatAmountMasked(bankTotal, false, currency, hideAmounts),
        accent = tokens.incomeColor,
        modifier = Modifier.weight(1f),
      )
      SummaryMetricCard(
        label = "نقدی",
        value = JalaliCalendar.formatAmountMasked(cashTotal, false, currency, hideAmounts),
        accent = tokens.secondaryAccent,
        modifier = Modifier.weight(1f),
      )
    }

    if (accounts.size >= 2) {
      OutlinedButton(
        onClick = { showTransferDialog = true },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(48.dp),
      ) {
        Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("انتقال وجه بین حساب‌ها", fontWeight = FontWeight.Bold)
      }
      Spacer(Modifier.height(8.dp))
    }

    if (accounts.isEmpty()) {
      EmptyModuleState("هنوز حساب یا کارت بانکی ثبت نکرده‌اید.")
    } else {
      LazyColumn(
        contentPadding = PaddingValues(bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(accounts, key = { it.id }) { acc ->
          val icon = when (acc.type) {
            "CASH" -> Icons.Rounded.Payments
            "WALLET" -> Icons.Rounded.AccountBalanceWallet
            else -> Icons.Rounded.AccountBalance
          }
          val typeLabel = when (acc.type) {
            "CASH" -> "پول نقد"
            "WALLET" -> "کیف پول"
            else -> "بانکی"
          }
          GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(icon, contentDescription = typeLabel, tint = tokens.primaryAccent, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(acc.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = tokens.onGlassPrimary)
                  Text(
                    buildString {
                      append(typeLabel)
                      if (acc.bankName.isNotBlank()) append(" • ${acc.bankName}")
                      if (acc.cardLast4.isNotBlank()) append(" • ****${JalaliCalendar.toPersianDigits(acc.cardLast4)}")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.onGlassSecondary,
                  )
                }
                IconButton(onClick = { onDeleteAccount(acc.id) }) {
                  Icon(Icons.Rounded.Delete, contentDescription = "حذف حساب", tint = tokens.expenseColor)
                }
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  JalaliCalendar.formatAmountMasked(acc.balance, true, acc.currency, hideAmounts),
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = if (acc.balance >= 0) tokens.incomeColor else tokens.expenseColor,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  TextButton(onClick = { adjustTarget = acc to true }) {
                    Text("+ واریز", color = tokens.incomeColor, fontWeight = FontWeight.Bold)
                  }
                  TextButton(onClick = { adjustTarget = acc to false }) {
                    Text("− برداشت", color = tokens.expenseColor, fontWeight = FontWeight.Bold)
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  if (showAddDialog) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("BANK") }
    var bankName by remember { mutableStateOf("") }
    var cardLast4 by remember { mutableStateOf("") }
    var balanceText by remember { mutableStateOf("") }

    AlertDialog(
      onDismissRequest = { showAddDialog = false },
      containerColor = tokens.glassStrongFill,
      title = { Text("افزودن حساب جدید", fontWeight = FontWeight.Bold, color = tokens.onGlassPrimary) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          GlassChipRow(
            items = listOf("BANK" to "بانکی", "CASH" to "نقدی", "WALLET" to "کیف پول"),
            selectedKey = type,
            onSelect = { type = it },
          )
          GlassInputField(name, { name = it }, "نام حساب (مثلاً کارت ملت)")
          if (type == "BANK") {
            GlassInputField(bankName, { bankName = it }, "نام بانک")
            GlassInputField(cardLast4, { cardLast4 = it.take(4) }, "۴ رقم آخر کارت", isNumber = true)
          }
          GlassInputField(balanceText, { balanceText = it }, "موجودی اولیه ($currency)", isNumber = true)
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onSaveAccount(name, type, bankName, cardLast4, balanceText.toLongOrNull() ?: 0L, currency)
            showAddDialog = false
          },
          colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent, contentColor = Color.White),
        ) { Text("ذخیره") }
      },
      dismissButton = {
        TextButton(onClick = { showAddDialog = false }) { Text("انصراف", color = tokens.onGlassPrimary) }
      },
    )
  }

  adjustTarget?.let { (acc, isDeposit) ->
    var amountText by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { adjustTarget = null },
      containerColor = tokens.glassStrongFill,
      title = {
        Text(
          if (isDeposit) "واریز به ${acc.name}" else "برداشت از ${acc.name}",
          fontWeight = FontWeight.Bold,
          color = tokens.onGlassPrimary,
        )
      },
      text = { GlassInputField(amountText, { amountText = it }, "مبلغ (${acc.currency})", isNumber = true) },
      confirmButton = {
        Button(
          onClick = {
            val amt = amountText.toLongOrNull() ?: 0L
            if (amt > 0L) onAdjustBalance(acc, if (isDeposit) amt else -amt)
            adjustTarget = null
          },
          colors = ButtonDefaults.buttonColors(
            containerColor = if (isDeposit) tokens.incomeColor else tokens.expenseColor,
            contentColor = Color.White,
          ),
        ) { Text("ثبت") }
      },
      dismissButton = {
        TextButton(onClick = { adjustTarget = null }) { Text("انصراف", color = tokens.onGlassPrimary) }
      },
    )
  }

  if (showTransferDialog && accounts.size >= 2) {
    var fromIdx by remember { mutableStateOf(0) }
    var toIdx by remember { mutableStateOf(1) }
    var amountText by remember { mutableStateOf("") }

    AlertDialog(
      onDismissRequest = { showTransferDialog = false },
      containerColor = tokens.glassStrongFill,
      title = { Text("انتقال وجه بین حساب‌ها", fontWeight = FontWeight.Bold, color = tokens.onGlassPrimary) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("از حساب: ${accounts[fromIdx].name}", color = tokens.onGlassPrimary, fontWeight = FontWeight.Bold)
          GlassChipRow(
            items = accounts.take(3).mapIndexed { i, a -> i.toString() to a.name.take(10) },
            selectedKey = fromIdx.toString(),
            onSelect = { fromIdx = it.toIntOrNull() ?: 0 },
          )
          Text("به حساب: ${accounts[toIdx].name}", color = tokens.onGlassPrimary, fontWeight = FontWeight.Bold)
          GlassChipRow(
            items = accounts.take(3).mapIndexed { i, a -> i.toString() to a.name.take(10) },
            selectedKey = toIdx.toString(),
            onSelect = { toIdx = it.toIntOrNull() ?: 1 },
          )
          GlassInputField(amountText, { amountText = it }, "مبلغ انتقال ($currency)", isNumber = true)
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val amt = amountText.toLongOrNull() ?: 0L
            onTransfer(accounts[fromIdx], accounts[toIdx], amt)
            showTransferDialog = false
          },
          colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent, contentColor = Color.White),
        ) { Text("انجام انتقال") }
      },
      dismissButton = {
        TextButton(onClick = { showTransferDialog = false }) { Text("انصراف", color = tokens.onGlassPrimary) }
      },
    )
  }
}
