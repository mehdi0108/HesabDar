package com.example.ui.screens.modules

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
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
import com.example.data.local.InventoryItemEntity
import com.example.data.local.InvoiceEntity
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalGlassTokens
import com.example.util.JalaliCalendar

@Composable
fun BusinessAndInventoryScreen(
  startInInventory: Boolean,
  invoices: List<InvoiceEntity>,
  inventory: List<InventoryItemEntity>,
  currency: String,
  hideAmounts: Boolean,
  useGregorian: Boolean,
  onSaveInvoice: (type: String, party: String, store: String, subtotal: Long, discount: Long, taxPct: Double, isCredit: Boolean, isOfficial: Boolean, summary: String) -> Unit,
  onDeleteInvoice: (String) -> Unit,
  onSaveItem: (name: String, sku: String, barcode: String, cat: String, warehouse: String, buy: Long, sell: Long, qty: Int, minAlert: Int) -> Unit,
  onAdjustStock: (InventoryItemEntity, Int, Boolean) -> Unit,
  onDeleteItem: (String) -> Unit,
  onShareText: (String, String) -> Unit,
  onBack: () -> Unit,
) {
  val tokens = LocalGlassTokens.current
  var tab by remember { mutableStateOf(if (startInInventory) "STOCK" else "INVOICES") }
  var showAdd by remember { mutableStateOf(false) }

  val totalSales = invoices.filter { it.invoiceType == "SALE" }.sumOf { it.total }
  val totalPurchase = invoices.filter { it.invoiceType == "PURCHASE" }.sumOf { it.total }
  val grossProfit = totalSales - totalPurchase
  val stockValue = inventory.sumOf { it.buyPrice * it.quantity }
  val lowStockCount = inventory.count { it.quantity <= it.minAlertQty }

  ModuleScaffold(
    title = if (tab == "INVOICES") "فروشگاه و فاکتور" else "کالا و انبار",
    subtitle = "فاکتور خرید/فروش، تخفیف، مالیات و مدیریت موجودی",
    onBack = onBack,
    actionLabel = if (tab == "INVOICES") "فاکتور جدید" else "کالای جدید",
    onAction = { showAdd = true },
  ) {
    GlassChipRow(
      items = listOf("INVOICES" to "فاکتورها", "STOCK" to "موجودی انبار"),
      selectedKey = tab,
      onSelect = { tab = it },
      modifier = Modifier.padding(vertical = 8.dp),
    )

    if (tab == "INVOICES") {
      Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        SummaryMetricCard("فروش کل", JalaliCalendar.formatAmountMasked(totalSales, false, currency, hideAmounts), tokens.incomeColor, Modifier.weight(1f))
        SummaryMetricCard("خرید کالا", JalaliCalendar.formatAmountMasked(totalPurchase, false, currency, hideAmounts), tokens.expenseColor, Modifier.weight(1f))
        SummaryMetricCard("سود ناخالص", JalaliCalendar.formatAmountMasked(grossProfit, false, currency, hideAmounts), tokens.primaryAccent, Modifier.weight(1f))
      }

      if (invoices.isEmpty()) {
        EmptyModuleState("هنوز فاکتوری ثبت نکرده‌اید.")
      } else {
        LazyColumn(
          contentPadding = PaddingValues(bottom = 110.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(invoices, key = { it.id }) { inv ->
            val typeLabel = when (inv.invoiceType) {
              "PURCHASE" -> "فاکتور خرید"
              "RETURN_SALE" -> "برگشت از فروش"
              "RETURN_PURCHASE" -> "برگشت از خرید"
              else -> "فاکتور فروش"
            }
            val color = if (inv.invoiceType == "SALE") tokens.incomeColor else tokens.expenseColor
            GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    "${inv.invoiceNumber} • $typeLabel (${if (inv.isOfficial) "رسمی" else "عادی"})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.onGlassPrimary,
                  )
                  Text(
                    "${inv.partyName} • ${inv.storeName} • ${if (inv.isCredit) "اعتباری" else "نقدی"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.onGlassSecondary,
                  )
                  Text(
                    "مبلغ نهایی: ${JalaliCalendar.formatAmountMasked(inv.total, true, currency, hideAmounts)} • ${JalaliCalendar.formatDisplayDate(inv.dateMillis, useGregorian)}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = color,
                  )
                  if (inv.itemsSummary.isNotBlank()) {
                    Text(inv.itemsSummary, style = MaterialTheme.typography.labelSmall, color = tokens.onGlassSecondary)
                  }
                }
                IconButton(onClick = {
                  val txt = """
                    $typeLabel (${if (inv.isOfficial) "رسمی" else "عادی"})
                    شماره: ${inv.invoiceNumber}
                    فروشگاه: ${inv.storeName}
                    طرف حساب: ${inv.partyName}
                    شرح اقلام: ${inv.itemsSummary.ifBlank { "—" }}
                    جمع کل: ${JalaliCalendar.formatAmount(inv.subtotal, true, currency)}
                    تخفیف: ${JalaliCalendar.formatAmount(inv.discount, true, currency)}
                    مالیات: ${JalaliCalendar.formatAmount(inv.tax, true, currency)}
                    قابل پرداخت: ${JalaliCalendar.formatAmount(inv.total, true, currency)}
                    تاریخ: ${JalaliCalendar.formatDisplayDate(inv.dateMillis, useGregorian)}
                  """.trimIndent()
                  onShareText("فاکتور ${inv.invoiceNumber}", txt)
                }) {
                  Icon(Icons.Rounded.Share, contentDescription = "اشتراک فاکتور", tint = tokens.primaryAccent)
                }
                IconButton(onClick = { onDeleteInvoice(inv.id) }) {
                  Icon(Icons.Rounded.Delete, contentDescription = "حذف فاکتور", tint = tokens.expenseColor)
                }
              }
            }
          }
        }
      }
    } else {
      Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        SummaryMetricCard("ارزش انبار", JalaliCalendar.formatAmountMasked(stockValue, true, currency, hideAmounts), tokens.primaryAccent, Modifier.weight(1.4f))
        SummaryMetricCard("اقلام کمبود", JalaliCalendar.toPersianDigits(lowStockCount), if (lowStockCount > 0) tokens.expenseColor else tokens.incomeColor, Modifier.weight(1f))
      }

      if (inventory.isEmpty()) {
        EmptyModuleState("هنوز کالایی در انبار ثبت نکرده‌اید.")
      } else {
        val topSold = inventory.maxByOrNull { it.soldCount }?.takeIf { it.soldCount > 0 }
        LazyColumn(
          contentPadding = PaddingValues(bottom = 110.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          if (topSold != null) {
            item {
              Text(
                "پرفروش‌ترین کالا: ${topSold.name} (${JalaliCalendar.toPersianDigits(topSold.soldCount)} فروش)",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = tokens.incomeColor,
              )
            }
          }
          items(inventory, key = { it.id }) { item ->
            val outOfStock = item.quantity == 0
            val lowStock = item.quantity <= item.minAlertQty
            GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
              Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(item.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = tokens.onGlassPrimary)
                    Text(
                      "${item.warehouse} • ${item.category}" +
                        if (item.barcode.isNotBlank()) " • بارکد: ${item.barcode}" else "",
                      style = MaterialTheme.typography.labelSmall,
                      color = tokens.onGlassSecondary,
                    )
                    Text(
                      "خرید: ${JalaliCalendar.formatAmountMasked(item.buyPrice, false, currency, hideAmounts)} | فروش: ${JalaliCalendar.formatAmountMasked(item.sellPrice, true, currency, hideAmounts)}",
                      style = MaterialTheme.typography.bodySmall,
                      color = tokens.primaryAccent,
                    )
                    if (outOfStock) {
                      Text("هشدار: اتمام موجودی کالا!", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = tokens.expenseColor)
                    } else if (lowStock) {
                      Text("هشدار: کمبود موجودی", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = tokens.expenseColor)
                    }
                  }
                  IconButton(onClick = { onDeleteItem(item.id) }) {
                    Icon(Icons.Rounded.Delete, contentDescription = "حذف کالا", tint = tokens.expenseColor)
                  }
                }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    "موجودی: ${JalaliCalendar.toPersianDigits(item.quantity)} عدد • فروش: ${JalaliCalendar.toPersianDigits(item.soldCount)}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = tokens.onGlassPrimary,
                  )
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onAdjustStock(item, 1, false) }) {
                      Icon(Icons.Rounded.Add, contentDescription = "ورود به انبار", tint = tokens.incomeColor)
                    }
                    Spacer(Modifier.width(4.dp))
                    IconButton(onClick = { onAdjustStock(item, -1, true) }) {
                      Icon(Icons.Rounded.Remove, contentDescription = "فروش و خروج", tint = tokens.expenseColor)
                    }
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
    if (tab == "INVOICES") {
      var type by remember { mutableStateOf("SALE") }
      var party by remember { mutableStateOf("") }
      var store by remember { mutableStateOf("فروشگاه اصلی") }
      var subtotal by remember { mutableStateOf("") }
      var discount by remember { mutableStateOf("0") }
      var taxPct by remember { mutableStateOf("0") }
      var summary by remember { mutableStateOf("") }
      var isCredit by remember { mutableStateOf(false) }
      var isOfficial by remember { mutableStateOf(false) }

      AlertDialog(
        onDismissRequest = { showAdd = false },
        containerColor = tokens.glassStrongFill,
        title = { Text("صدور فاکتور جدید", fontWeight = FontWeight.Bold, color = tokens.onGlassPrimary) },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            GlassChipRow(listOf("SALE" to "فروش", "PURCHASE" to "خرید", "RETURN_SALE" to "مرجوعی"), type, { type = it })
            GlassInputField(party, { party = it }, "نام مشتری / تأمین‌کننده")
            GlassInputField(store, { store = it }, "نام فروشگاه / شعبه")
            GlassInputField(subtotal, { subtotal = it }, "جمع کل ($currency)", isNumber = true)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              GlassInputField(discount, { discount = it }, "تخفیف", isNumber = true, modifier = Modifier.weight(1f))
              GlassInputField(taxPct, { taxPct = it }, "مالیات ٪", isNumber = true, modifier = Modifier.weight(1f))
            }
            GlassInputField(summary, { summary = it }, "شرح کالاها")
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
              Text("فروش اعتباری (نسیه)", color = tokens.onGlassPrimary)
              Switch(checked = isCredit, onCheckedChange = { isCredit = it })
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
              Text("فاکتور رسمی", color = tokens.onGlassPrimary)
              Switch(checked = isOfficial, onCheckedChange = { isOfficial = it })
            }
          }
        },
        confirmButton = {
          Button(
            onClick = {
              onSaveInvoice(
                type, party, store, subtotal.toLongOrNull() ?: 0L,
                discount.toLongOrNull() ?: 0L, taxPct.toDoubleOrNull() ?: 0.0,
                isCredit, isOfficial, summary,
              )
              showAdd = false
            },
            colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent, contentColor = Color.White),
          ) { Text("صدور") }
        },
        dismissButton = { TextButton(onClick = { showAdd = false }) { Text("انصراف", color = tokens.onGlassPrimary) } },
      )
    } else {
      var name by remember { mutableStateOf("") }
      var sku by remember { mutableStateOf("") }
      var barcode by remember { mutableStateOf("") }
      var warehouse by remember { mutableStateOf("انبار اصلی") }
      var buy by remember { mutableStateOf("") }
      var sell by remember { mutableStateOf("") }
      var qty by remember { mutableStateOf("1") }
      var alert by remember { mutableStateOf("3") }
      var showScanner by remember { mutableStateOf(false) }

      if (showScanner) {
        BarcodeScannerDialog(
          onBarcodeScanned = { code ->
            barcode = code
            showScanner = false
          },
          onDismiss = { showScanner = false },
        )
      }

      AlertDialog(
        onDismissRequest = { showAdd = false },
        containerColor = tokens.glassStrongFill,
        title = { Text("ثبت کالای جدید", fontWeight = FontWeight.Bold, color = tokens.onGlassPrimary) },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            GlassInputField(name, { name = it }, "نام کالا")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
              GlassInputField(sku, { sku = it }, "کد کالا", modifier = Modifier.weight(1f))
              GlassInputField(barcode, { barcode = it }, "بارکد", isNumber = true, modifier = Modifier.weight(1.2f))
              IconButton(onClick = { showScanner = true }) {
                Icon(Icons.Rounded.QrCodeScanner, contentDescription = "اسکن بارکد با دوربین", tint = tokens.primaryAccent)
              }
            }
            GlassInputField(warehouse, { warehouse = it }, "انبار")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              GlassInputField(buy, { buy = it }, "قیمت خرید", isNumber = true, modifier = Modifier.weight(1f))
              GlassInputField(sell, { sell = it }, "قیمت فروش", isNumber = true, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              GlassInputField(qty, { qty = it }, "موجودی", isNumber = true, modifier = Modifier.weight(1f))
              GlassInputField(alert, { alert = it }, "حد هشدار", isNumber = true, modifier = Modifier.weight(1f))
            }
          }
        },
        confirmButton = {
          Button(
            onClick = {
              onSaveItem(
                name, sku, barcode, "عمومی", warehouse,
                buy.toLongOrNull() ?: 0L, sell.toLongOrNull() ?: 0L,
                qty.toIntOrNull() ?: 0, alert.toIntOrNull() ?: 3,
              )
              showAdd = false
            },
            colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent, contentColor = Color.White),
          ) { Text("ثبت کالا") }
        },
        dismissButton = { TextButton(onClick = { showAdd = false }) { Text("انصراف", color = tokens.onGlassPrimary) } },
      )
    }
  }
}
