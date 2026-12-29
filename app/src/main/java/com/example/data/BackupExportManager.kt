package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.local.AccountEntity
import com.example.data.local.AccountingDao
import com.example.data.local.CheckEntity
import com.example.data.local.CurrencyWalletEntity
import com.example.data.local.CustomCategoryEntity
import com.example.data.local.DebtEntity
import com.example.data.local.EmployeeEntity
import com.example.data.local.FamilyMemberEntity
import com.example.data.local.InstallmentEntity
import com.example.data.local.InventoryItemEntity
import com.example.data.local.InvoiceEntity
import com.example.data.local.JournalEntryEntity
import com.example.data.local.LocalSettingsEntity
import com.example.data.local.LocalTransactionEntity
import com.example.data.local.ModuleDao
import com.example.data.local.ReminderEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.VehicleLogEntity
import com.example.data.model.TransactionRecord
import com.example.util.JalaliCalendar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class BackupExportManager(
  private val context: Context,
  private val accountingDao: AccountingDao,
  private val moduleDao: ModuleDao,
) {
  suspend fun buildFullBackupJson(): String = withContext(Dispatchers.IO) {
    val root = JSONObject()
    root.put("app", "hesabdar")
    root.put("version", 2)
    root.put("exportedAtMillis", System.currentTimeMillis())

    val txs = JSONArray()
    accountingDao.getAllTransactionsOnce().forEach { t ->
      txs.put(
        JSONObject()
          .put("id", t.id)
          .put("type", t.type)
          .put("amount", t.amount)
          .put("title", t.title)
          .put("category", t.category)
          .put("dateMillis", t.dateMillis)
          .put("jalaliYear", t.jalaliYear)
          .put("jalaliMonth", t.jalaliMonth)
          .put("jalaliDay", t.jalaliDay)
          .put("note", t.note ?: "")
          .put("createdAtMillis", t.createdAtMillis)
          .put("updatedAtMillis", t.updatedAtMillis),
      )
    }
    root.put("transactions", txs)

    accountingDao.getSettingsOnce()?.let { s ->
      root.put(
        "settings",
        JSONObject()
          .put("monthlyBudget", s.monthlyBudget)
          .put("currency", s.currency)
          .put("updatedAtMillis", s.updatedAtMillis),
      )
    }

    root.put("accounts", JSONArray().apply {
      moduleDao.getAccountsOnce().forEach { a ->
        put(JSONObject().put("id", a.id).put("name", a.name).put("type", a.type)
          .put("bankName", a.bankName).put("cardLast4", a.cardLast4)
          .put("balance", a.balance).put("currency", a.currency).put("updatedAtMillis", a.updatedAtMillis))
      }
    })
    root.put("debts", JSONArray().apply {
      moduleDao.getDebtsOnce().forEach { d ->
        put(JSONObject().put("id", d.id).put("partyName", d.partyName).put("phone", d.phone)
          .put("kind", d.kind).put("totalAmount", d.totalAmount).put("paidAmount", d.paidAmount)
          .put("dueDateMillis", d.dueDateMillis).put("guarantee", d.guarantee)
          .put("note", d.note).put("isSettled", d.isSettled).put("createdAtMillis", d.createdAtMillis))
      }
    })
    root.put("checks", JSONArray().apply {
      moduleDao.getChecksOnce().forEach { c ->
        put(JSONObject().put("id", c.id).put("direction", c.direction).put("partyName", c.partyName)
          .put("bankName", c.bankName).put("checkNumber", c.checkNumber).put("amount", c.amount)
          .put("dueDateMillis", c.dueDateMillis).put("status", c.status).put("note", c.note))
      }
    })
    root.put("installments", JSONArray().apply {
      moduleDao.getInstallmentsOnce().forEach { i ->
        put(JSONObject().put("id", i.id).put("title", i.title).put("partyName", i.partyName)
          .put("direction", i.direction).put("installmentAmount", i.installmentAmount)
          .put("totalCount", i.totalCount).put("paidCount", i.paidCount)
          .put("nextDueDateMillis", i.nextDueDateMillis).put("note", i.note))
      }
    })
    root.put("savings_goals", JSONArray().apply {
      moduleDao.getSavingsGoalsOnce().forEach { g ->
        put(JSONObject().put("id", g.id).put("title", g.title).put("targetAmount", g.targetAmount)
          .put("currentAmount", g.currentAmount).put("deadlineMillis", g.deadlineMillis)
          .put("colorHex", g.colorHex).put("note", g.note))
      }
    })
    root.put("inventory_items", JSONArray().apply {
      moduleDao.getInventoryOnce().forEach { item ->
        put(JSONObject().put("id", item.id).put("name", item.name).put("sku", item.sku)
          .put("barcode", item.barcode).put("category", item.category).put("warehouse", item.warehouse)
          .put("buyPrice", item.buyPrice).put("sellPrice", item.sellPrice).put("quantity", item.quantity)
          .put("minAlertQty", item.minAlertQty).put("soldCount", item.soldCount)
          .put("updatedAtMillis", item.updatedAtMillis))
      }
    })
    root.put("invoices", JSONArray().apply {
      moduleDao.getInvoicesOnce().forEach { inv ->
        put(JSONObject().put("id", inv.id).put("invoiceNumber", inv.invoiceNumber)
          .put("invoiceType", inv.invoiceType).put("partyName", inv.partyName)
          .put("partyType", inv.partyType).put("storeName", inv.storeName)
          .put("subtotal", inv.subtotal).put("discount", inv.discount).put("tax", inv.tax)
          .put("total", inv.total).put("isCredit", inv.isCredit).put("isOfficial", inv.isOfficial)
          .put("itemsSummary", inv.itemsSummary).put("dateMillis", inv.dateMillis))
      }
    })
    root.put("vehicle_logs", JSONArray().apply {
      moduleDao.getVehicleLogsOnce().forEach { v ->
        put(JSONObject().put("id", v.id).put("vehicleName", v.vehicleName).put("logType", v.logType)
          .put("amount", v.amount).put("odometerKm", v.odometerKm).put("nextServiceKm", v.nextServiceKm)
          .put("dateMillis", v.dateMillis).put("note", v.note))
      }
    })
    root.put("employees", JSONArray().apply {
      moduleDao.getEmployeesOnce().forEach { e ->
        put(JSONObject().put("id", e.id).put("fullName", e.fullName).put("role", e.role)
          .put("baseSalary", e.baseSalary).put("overtimePay", e.overtimePay).put("bonus", e.bonus)
          .put("deductions", e.deductions).put("advance", e.advance).put("leavesCount", e.leavesCount)
          .put("lastPaidMonth", e.lastPaidMonth))
      }
    })
    root.put("journal_entries", JSONArray().apply {
      moduleDao.getJournalEntriesOnce().forEach { j ->
        put(JSONObject().put("id", j.id).put("dateMillis", j.dateMillis).put("description", j.description)
          .put("debitAccount", j.debitAccount).put("creditAccount", j.creditAccount)
          .put("amount", j.amount).put("costCenter", j.costCenter).put("isReversed", j.isReversed))
      }
    })
    root.put("family_members", JSONArray().apply {
      moduleDao.getFamilyMembersOnce().forEach { f ->
        put(JSONObject().put("id", f.id).put("name", f.name).put("role", f.role)
          .put("monthlyIncome", f.monthlyIncome).put("monthlyExpense", f.monthlyExpense)
          .put("sharePercent", f.sharePercent))
      }
    })
    root.put("currencies", JSONArray().apply {
      moduleDao.getCurrenciesOnce().forEach { c ->
        put(JSONObject().put("id", c.id).put("code", c.code).put("titleFa", c.titleFa)
          .put("symbol", c.symbol).put("rateToBase", c.rateToBase).put("balance", c.balance))
      }
    })
    root.put("reminders", JSONArray().apply {
      moduleDao.getRemindersOnce().forEach { r ->
        put(JSONObject().put("id", r.id).put("title", r.title).put("amount", r.amount)
          .put("dueDateMillis", r.dueDateMillis).put("category", r.category).put("isDone", r.isDone))
      }
    })
    root.put("custom_categories", JSONArray().apply {
      moduleDao.getCustomCategoriesOnce().forEach { c ->
        put(JSONObject().put("id", c.id).put("name", c.name).put("txType", c.txType)
          .put("colorHex", c.colorHex))
      }
    })

    root.toString(2)
  }

  suspend fun restoreFromBackupJson(jsonText: String): Int = withContext(Dispatchers.IO) {
    val root = JSONObject(jsonText)
    var count = 0

    root.optJSONArray("transactions")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        accountingDao.upsertTransaction(
          LocalTransactionEntity(
            id = o.getString("id"),
            type = o.getString("type"),
            amount = o.getLong("amount"),
            title = o.getString("title"),
            category = o.getString("category"),
            dateMillis = o.getLong("dateMillis"),
            jalaliYear = o.getInt("jalaliYear"),
            jalaliMonth = o.getInt("jalaliMonth"),
            jalaliDay = o.getInt("jalaliDay"),
            note = o.optString("note").ifBlank { null },
            createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
            updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis()),
          ),
        )
        count++
      }
    }

    root.optJSONObject("settings")?.let { s ->
      accountingDao.upsertSettings(
        LocalSettingsEntity(
          id = 1,
          monthlyBudget = s.optLong("monthlyBudget", 0L),
          currency = s.optString("currency", "تومان"),
          updatedAtMillis = s.optLong("updatedAtMillis", System.currentTimeMillis()),
        ),
      )
    }

    root.optJSONArray("accounts")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        moduleDao.upsertAccount(
          AccountEntity(
            o.getString("id"), o.getString("name"), o.getString("type"),
            o.optString("bankName"), o.optString("cardLast4"), o.getLong("balance"),
            o.optString("currency", "تومان"), o.optLong("updatedAtMillis", System.currentTimeMillis()),
          ),
        )
        count++
      }
    }
    root.optJSONArray("debts")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        moduleDao.upsertDebt(
          DebtEntity(
            o.getString("id"), o.getString("partyName"), o.optString("phone"),
            o.getString("kind"), o.getLong("totalAmount"), o.optLong("paidAmount", 0L),
            o.optLong("dueDateMillis", 0L), o.optString("guarantee"), o.optString("note"),
            o.optBoolean("isSettled", false), o.optLong("createdAtMillis", System.currentTimeMillis()),
          ),
        )
        count++
      }
    }
    root.optJSONArray("checks")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        moduleDao.upsertCheck(
          CheckEntity(
            o.getString("id"), o.getString("direction"), o.getString("partyName"),
            o.optString("bankName"), o.optString("checkNumber"), o.getLong("amount"),
            o.getLong("dueDateMillis"), o.optString("status", "PENDING"), o.optString("note"),
          ),
        )
        count++
      }
    }
    root.optJSONArray("installments")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        moduleDao.upsertInstallment(
          InstallmentEntity(
            o.getString("id"), o.getString("title"), o.optString("partyName"),
            o.getString("direction"), o.getLong("installmentAmount"), o.getInt("totalCount"),
            o.optInt("paidCount", 0), o.getLong("nextDueDateMillis"), o.optString("note"),
          ),
        )
        count++
      }
    }
    root.optJSONArray("savings_goals")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        moduleDao.upsertSavingsGoal(
          SavingsGoalEntity(
            o.getString("id"), o.getString("title"), o.getLong("targetAmount"),
            o.optLong("currentAmount", 0L), o.optLong("deadlineMillis", 0L),
            o.optLong("colorHex", 0xFF10B981L), o.optString("note"),
          ),
        )
        count++
      }
    }
    root.optJSONArray("inventory_items")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        moduleDao.upsertInventoryItem(
          InventoryItemEntity(
            o.getString("id"), o.getString("name"), o.optString("sku"),
            o.optString("barcode"), o.optString("category", "عمومی"), o.optString("warehouse", "انبار اصلی"),
            o.optLong("buyPrice", 0L), o.optLong("sellPrice", 0L), o.optInt("quantity", 0),
            o.optInt("minAlertQty", 3), o.optInt("soldCount", 0),
            o.optLong("updatedAtMillis", System.currentTimeMillis()),
          ),
        )
        count++
      }
    }
    root.optJSONArray("invoices")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        moduleDao.upsertInvoice(
          InvoiceEntity(
            o.getString("id"), o.optString("invoiceNumber"), o.getString("invoiceType"),
            o.getString("partyName"), o.optString("partyType", "CUSTOMER"),
            o.optString("storeName", "فروشگاه اصلی"), o.getLong("subtotal"),
            o.optLong("discount", 0L), o.optLong("tax", 0L), o.getLong("total"),
            o.optBoolean("isCredit", false), o.optBoolean("isOfficial", false),
            o.optString("itemsSummary"), o.optLong("dateMillis", System.currentTimeMillis()),
          ),
        )
        count++
      }
    }
    root.optJSONArray("vehicle_logs")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        moduleDao.upsertVehicleLog(
          VehicleLogEntity(
            o.getString("id"), o.optString("vehicleName", "خودرو اصلی"), o.getString("logType"),
            o.getLong("amount"), o.optInt("odometerKm", 0), o.optInt("nextServiceKm", 0),
            o.optLong("dateMillis", System.currentTimeMillis()), o.optString("note"),
          ),
        )
        count++
      }
    }
    root.optJSONArray("employees")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        moduleDao.upsertEmployee(
          EmployeeEntity(
            o.getString("id"), o.getString("fullName"), o.optString("role", "کارمند"),
            o.optLong("baseSalary", 0L), o.optLong("overtimePay", 0L), o.optLong("bonus", 0L),
            o.optLong("deductions", 0L), o.optLong("advance", 0L), o.optInt("leavesCount", 0),
            o.optString("lastPaidMonth"),
          ),
        )
        count++
      }
    }
    root.optJSONArray("journal_entries")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        moduleDao.upsertJournalEntry(
          JournalEntryEntity(
            o.getString("id"), o.optLong("dateMillis", System.currentTimeMillis()),
            o.getString("description"), o.getString("debitAccount"), o.getString("creditAccount"),
            o.getLong("amount"), o.optString("costCenter", "عمومی"), o.optBoolean("isReversed", false),
          ),
        )
        count++
      }
    }
    root.optJSONArray("family_members")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        moduleDao.upsertFamilyMember(
          FamilyMemberEntity(
            o.getString("id"), o.getString("name"), o.optString("role", "عضو خانواده"),
            o.optLong("monthlyIncome", 0L), o.optLong("monthlyExpense", 0L), o.optInt("sharePercent", 50),
          ),
        )
        count++
      }
    }
    root.optJSONArray("currencies")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        moduleDao.upsertCurrency(
          CurrencyWalletEntity(
            o.getString("id"), o.getString("code"), o.getString("titleFa"),
            o.optString("symbol"), o.optDouble("rateToBase", 1.0), o.optDouble("balance", 0.0),
          ),
        )
        count++
      }
    }
    root.optJSONArray("reminders")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        moduleDao.upsertReminder(
          ReminderEntity(
            o.getString("id"), o.getString("title"), o.optLong("amount", 0L),
            o.getLong("dueDateMillis"), o.optString("category", "یادآوری"), o.optBoolean("isDone", false),
          ),
        )
        count++
      }
    }
    root.optJSONArray("custom_categories")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        moduleDao.upsertCustomCategory(
          CustomCategoryEntity(
            o.getString("id"), o.getString("name"), o.getString("txType"),
            o.optLong("colorHex", 0xFF06B6D4L),
          ),
        )
        count++
      }
    }
    count
  }

  fun buildTransactionsCsv(transactions: List<TransactionRecord>, currency: String): String {
    val sb = StringBuilder()
    sb.append('\uFEFF') // UTF-8 BOM for Persian support in Excel
    sb.appendLine("تاریخ,نوع,عنوان,دسته‌بندی,مبلغ ($currency),توضیحات")
    for (tx in transactions) {
      val safeTitle = tx.title.replace("\"", "\"\"")
      val safeNote = (tx.note ?: "").replace("\"", "\"\"")
      sb.appendLine(
        "\"${tx.jalaliDate.formatFull()}\",\"${tx.parsedType.labelFa}\",\"$safeTitle\",\"${tx.parsedCategory.labelFa}\",${tx.amount},\"$safeNote\"",
      )
    }
    return sb.toString()
  }

  suspend fun createPdfReport(
    title: String,
    lines: List<String>,
  ): File = withContext(Dispatchers.IO) {
    val dir = File(context.cacheDir, "exports").apply { mkdirs() }
    val outFile = File(dir, "hesabdar_report_${System.currentTimeMillis()}.pdf")
    val doc = PdfDocument()
    var pageNum = 1
    var page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNum).create())
    var canvas = page.canvas
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      textSize = 18f
      isFakeBoldText = true
      textAlign = Paint.Align.RIGHT
    }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      textSize = 12f
      textAlign = Paint.Align.RIGHT
    }
    var y = 60f
    canvas.drawText(title, 555f, y, titlePaint)
    y += 28f
    canvas.drawText("تاریخ گزارش: ${JalaliCalendar.today().formatFull()}", 555f, y, bodyPaint)
    y += 24f

    for (line in lines) {
      if (y > 790f) {
        doc.finishPage(page)
        pageNum++
        page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNum).create())
        canvas = page.canvas
        y = 50f
      }
      canvas.drawText(line.take(90), 555f, y, bodyPaint)
      y += 20f
    }
    doc.finishPage(page)
    outFile.outputStream().use { doc.writeTo(it) }
    doc.close()
    outFile
  }

  fun shareText(subject: String, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(Intent.EXTRA_SUBJECT, subject)
      putExtra(Intent.EXTRA_TEXT, text)
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(Intent.createChooser(intent, subject).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
  }

  fun shareFile(file: File, mimeType: String, chooserTitle: String) {
    val authority = "${context.packageName}.fileprovider"
    val uri = FileProvider.getUriForFile(context, authority, file)
    val intent = Intent(Intent.ACTION_SEND).apply {
      type = mimeType
      putExtra(Intent.EXTRA_STREAM, uri)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(Intent.createChooser(intent, chooserTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
  }

  suspend fun writeCacheExportFile(fileName: String, content: String): File = withContext(Dispatchers.IO) {
    val dir = File(context.cacheDir, "exports").apply { mkdirs() }
    val file = File(dir, fileName)
    file.writeText(content, Charsets.UTF_8)
    file
  }
}
