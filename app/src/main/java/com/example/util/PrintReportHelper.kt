package com.example.util

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.data.model.TransactionRecord

object PrintReportHelper {
  private var activeWebView: WebView? = null

  fun printTransactionsReport(
    context: Context,
    title: String,
    totalIncome: Long,
    totalExpense: Long,
    netBalance: Long,
    currency: String,
    transactions: List<TransactionRecord>,
  ) {
    val rowsHtml = transactions.joinToString("\n") { tx ->
      val safeTitle = tx.title.replace("<", "&lt;").replace(">", "&gt;")
      val safeCat = tx.parsedCategory.labelFa
      val color = if (tx.parsedType.name == "INCOME") "#059669" else "#e11d48"
      """
      <tr>
        <td>${tx.jalaliDate.formatFull()}</td>
        <td>$safeTitle</td>
        <td>$safeCat</td>
        <td style="color:$color;font-weight:bold;">${JalaliCalendar.formatAmount(tx.amount, true, currency)}</td>
      </tr>
      """.trimIndent()
    }

    val html = """
      <!DOCTYPE html>
      <html lang="fa" dir="rtl">
      <head>
        <meta charset="UTF-8">
        <style>
          body { font-family: sans-serif; padding: 20px; color: #111827; direction: rtl; }
          h1 { font-size: 20px; margin-bottom: 4px; color: #0f172a; }
          .meta { color: #64748b; font-size: 12px; margin-bottom: 16px; }
          .summary { display: flex; gap: 12px; margin-bottom: 16px; }
          .card { flex: 1; border: 1px solid #cbd5e1; border-radius: 10px; padding: 10px; }
          table { width: 100%; border-collapse: collapse; font-size: 12px; }
          th, td { border: 1px solid #e2e8f0; padding: 8px; text-align: right; }
          th { background: #f1f5f9; }
          footer { margin-top: 20px; font-size: 11px; color: #64748b; text-align: center; }
        </style>
      </head>
      <body>
        <h1>$title</h1>
        <div class="meta">تاریخ چاپ: ${JalaliCalendar.today().formatFull()} • برنامه حسابدار</div>
        <div class="summary">
          <div class="card">درآمد: <b style="color:#059669">${JalaliCalendar.formatAmount(totalIncome, true, currency)}</b></div>
          <div class="card">هزینه: <b style="color:#e11d48">${JalaliCalendar.formatAmount(totalExpense, true, currency)}</b></div>
          <div class="card">تراز خالص: <b>${JalaliCalendar.formatAmount(netBalance, true, currency)}</b></div>
        </div>
        <table>
          <thead><tr><th>تاریخ</th><th>عنوان</th><th>دسته‌بندی</th><th>مبلغ</th></tr></thead>
          <tbody>$rowsHtml</tbody>
        </table>
        <footer>سازنده: مهدی رهنما</footer>
      </body>
      </html>
    """.trimIndent()

    val webView = WebView(context)
    activeWebView = webView
    webView.webViewClient = object : WebViewClient() {
      override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = false
      override fun onPageFinished(view: WebView?, url: String?) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = webView.createPrintDocumentAdapter("Hesabdar_Report")
        printManager.print(title, adapter, PrintAttributes.Builder().build())
        activeWebView = null
      }
    }
    webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
  }
}
