package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.TransactionCategory
import com.example.data.model.TransactionType
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class ParsedTransactionDraft(
  val type: TransactionType,
  val amount: Long,
  val title: String,
  val category: TransactionCategory,
  val note: String,
)

class FinancialAiService {
  private val chatSystemInstruction = content {
    text(
      "تو یک دستیار هوشمند حسابداری و مشاور مالی شخصی و کسب‌وکار به زبان فارسی هستی. " +
        "پاسخ‌هایت دقیق، محترمانه، کاربردی، کوتاه و بر اساس اعداد واقعی کاربر باشد. " +
        "همیشه واحد پول کاربر (تومان یا ریال) را رعایت کن و از دادن وعده‌های تضمینی سرمایه‌گذاری پرهیز کن.",
    )
  }

  private val parserSystemInstruction = content {
    text(
      "متن فارسی یا تصویر فاکتور را تحلیل کن و دقیقاً یک تراکنش مالی در قالب JSON مطابق اسکیما برگردان. " +
        "type فقط INCOME یا EXPENSE باشد. " +
        "category برای EXPENSE فقط یکی از FOOD, TRANSPORT, SHOPPING, BILLS, HOUSING, HEALTH, ENTERTAINMENT, EDUCATION, OTHER_EXPENSE " +
        "و برای INCOME فقط یکی از SALARY, BUSINESS, INVESTMENT, GIFT, OTHER_INCOME باشد. " +
        "amount یک عدد صحیح مثبت بدون کاما باشد (مثلا ۵۰۰ هزار تومان = 500000).",
    )
  }

  private val transactionSchema = Schema.obj(
    properties = mapOf(
      "type" to Schema.enumeration(listOf("INCOME", "EXPENSE")),
      "amount" to Schema.integer(),
      "title" to Schema.string(),
      "category" to Schema.enumeration(TransactionCategory.entries.map { it.name }),
      "note" to Schema.string(),
    ),
  )

  private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
    Firebase.ai.generativeModel(
      modelName = modelName,
      systemInstruction = chatSystemInstruction,
      generationConfig = generationConfig {
        thinkingConfig = thinkingConfig {
          thinkingLevel = level
        }
      },
    )

  private fun createParserModel(modelName: String, level: ThinkingLevel): GenerativeModel =
    Firebase.ai.generativeModel(
      modelName = modelName,
      systemInstruction = parserSystemInstruction,
      generationConfig = generationConfig {
        responseMimeType = "application/json"
        responseSchema = transactionSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
          thinkingLevel = level
        }
      },
    )

  private val primaryChatModel by lazy {
    createChatModel(PRIMARY_MODEL, ThinkingLevel.LOW)
  }

  private val fallbackChatModel by lazy {
    createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
  }

  private val primaryParserModel by lazy {
    createParserModel(PRIMARY_MODEL, ThinkingLevel.LOW)
  }

  private val fallbackParserModel by lazy {
    createParserModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
  }

  suspend fun streamFinancialAdvice(
    prompt: String,
    financialContext: String,
    onChunk: (String) -> Unit,
  ): String {
    val fullPrompt = "خلاصه وضعیت مالی فعلی کاربر:\n$financialContext\n\nدرخواست کاربر:\n$prompt"
    return runWithFallback(primaryChatModel, fallbackChatModel) { model ->
      val accumulated = StringBuilder()
      model.generateContentStream(fullPrompt).collect { chunk ->
        val delta = chunk.text
        if (!delta.isNullOrEmpty()) {
          accumulated.append(delta)
          onChunk(accumulated.toString())
        }
      }
      val result = accumulated.toString()
      if (result.isBlank()) {
        throw IllegalStateException("پاسخی از مدل هوشمند دریافت نشد.")
      }
      result
    }
  }

  suspend fun parseTransactionFromText(text: String, currency: String): ParsedTransactionDraft {
    val prompt = "این متن را به یک تراکنش مالی تبدیل کن (واحد پول: $currency):\n$text"
    val jsonString = runWithFallback(primaryParserModel, fallbackParserModel) { model ->
      val accumulated = StringBuilder()
      model.generateContentStream(prompt).collect { chunk ->
        val delta = chunk.text
        if (!delta.isNullOrEmpty()) accumulated.append(delta)
      }
      accumulated.toString()
    }
    return decodeDraft(jsonString)
  }

  suspend fun parseTransactionFromInvoiceImage(
    bitmap: Bitmap,
    currency: String,
  ): ParsedTransactionDraft {
    val input = content {
      image(bitmap)
      text(
        "مبلغ کل، نام فروشگاه یا عنوان خرید، دسته‌بندی مناسب و یادداشت کوتاه را از این فاکتور/رسید استخراج کن (واحد پول ترجیحی: $currency).",
      )
    }
    val jsonString = runWithFallback(primaryParserModel, fallbackParserModel) { model ->
      val accumulated = StringBuilder()
      model.generateContentStream(input).collect { chunk ->
        val delta = chunk.text
        if (!delta.isNullOrEmpty()) accumulated.append(delta)
      }
      accumulated.toString()
    }
    return decodeDraft(jsonString)
  }

  private fun decodeDraft(rawJson: String): ParsedTransactionDraft {
    if (rawJson.isBlank()) {
      throw IllegalStateException("خروجی ساختاریافته خالی دریافت شد.")
    }
    val obj = JSONObject(rawJson)
    val type = TransactionType.safeParse(obj.optString("type", "EXPENSE"))
    val rawAmount = obj.optLong("amount", 0L).coerceAtLeast(0L)
    val title = obj.optString("title", "تراکنش").trim().ifBlank { "تراکنش" }
    val rawCat = obj.optString("category", "")
    val parsedCat = TransactionCategory.entries.firstOrNull {
      it.name == rawCat && it.txType == type
    } ?: if (type == TransactionType.INCOME) TransactionCategory.OTHER_INCOME else TransactionCategory.OTHER_EXPENSE
    val note = obj.optString("note", "").trim()
    return ParsedTransactionDraft(
      type = type,
      amount = rawAmount,
      title = title,
      category = parsedCat,
      note = note,
    )
  }

  private fun isTransientAiFailure(e: Exception): Boolean {
    if (e is RequestTimeoutException || e is QuotaExceededException) {
      return true
    }
    if (e is ServerException) {
      val message = e.message.orEmpty().lowercase()
      if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
        return false
      }
      return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
        TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
    }
    return false
  }

  private suspend fun <T> runWithFallback(
    primary: GenerativeModel,
    fallback: GenerativeModel,
    block: suspend (GenerativeModel) -> T,
  ): T {
    try {
      return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
    } catch (e: TimeoutCancellationException) {
      currentCoroutineContext().ensureActive()
      Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (!isTransientAiFailure(e)) {
        Log.e(TAG, "Non-transient AI error", e)
        throw e
      }
      Log.w(TAG, "Primary model transient failure; falling back", e)
    }
    return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
  }

  private companion object {
    const val TAG = "FinancialAiService"
    const val PRIMARY_MODEL = "gemini-4-hydrogen"
    const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
    const val PRIMARY_TIMEOUT_MS = 25_000L
    const val FALLBACK_TIMEOUT_MS = 35_000L
    val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
    val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
    val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
      "unavailable",
      "overloaded",
      "high demand",
      "resource exhausted",
      "resource_exhausted",
      "quota",
      "rate limit",
      "too many requests",
      "deadline exceeded",
    )
  }
}
