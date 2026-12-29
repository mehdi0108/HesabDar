package com.example.data

import com.example.data.local.LocalTransactionEntity
import com.example.data.model.TransactionCategory
import com.example.data.model.TransactionRecord
import com.example.data.model.TransactionType
import com.example.data.model.UserSettings
import com.example.util.JalaliDate
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AccountingRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  private fun requireUserId(expectedUid: String? = null): String {
    val uid = auth.currentUser?.uid
      ?: throw IllegalStateException("لطفاً ابتدا با حساب گوگل وارد شوید.")
    if (expectedUid != null && uid != expectedUid) {
      throw IllegalStateException("حساب کاربری تغییر کرده است.")
    }
    return uid
  }

  fun observeTransactions(userId: String): Flow<List<TransactionRecord>> = flow {
    val uid = requireUserId(userId)
    val path = "users/$uid/transactions"
    emitAll(
      db.collection("users").document(uid).collection("transactions")
        .orderBy("dateMillis", Query.Direction.DESCENDING)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(TransactionRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        },
    )
  }

  fun observeSettings(userId: String): Flow<UserSettings> = flow {
    val uid = requireUserId(userId)
    val path = "users/$uid/settings/preferences"
    emitAll(
      db.collection("users").document(uid)
        .collection("settings").document("preferences")
        .snapshots()
        .map { snapshot ->
          if (snapshot.exists()) {
            snapshot.toObject(UserSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
              ?: UserSettings()
          } else {
            UserSettings()
          }
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.GET, path)
          }
          throw error
        },
    )
  }

  suspend fun addTransaction(
    userId: String,
    type: TransactionType,
    amount: Long,
    title: String,
    category: TransactionCategory,
    dateMillis: Long,
    jalaliDate: JalaliDate,
    note: String?,
    explicitId: String? = null,
  ): Result<Unit> {
    var docPath = "users/$userId/transactions"
    return try {
      val uid = requireUserId(userId)
      val cleanTitle = title.trim()
      val cleanNote = note?.trim()?.take(300).orEmpty()
      require(amount in 1L..100_000_000_000L) { "مبلغ باید بین ۱ تا ۱۰۰ میلیارد باشد." }
      require(cleanTitle.length in 1..100) { "عنوان باید بین ۱ تا ۱۰۰ کاراکتر باشد." }
      require(dateMillis in 1L..4_102_444_800_000L) { "تاریخ نامعتبر است." }
      require(jalaliDate.year in 1300..1600) { "سال شمسی نامعتبر است." }
      require(jalaliDate.month in 1..12) { "ماه شمسی نامعتبر است." }
      require(jalaliDate.day in 1..31) { "روز شمسی نامعتبر است." }

      val colRef = db.collection("users").document(uid).collection("transactions")
      val docRef = if (!explicitId.isNullOrBlank()) colRef.document(explicitId) else colRef.document()
      docPath = docRef.path

      val payload = mutableMapOf<String, Any?>(
        "type" to type.name,
        "amount" to amount,
        "title" to cleanTitle,
        "category" to category.name,
        "dateMillis" to dateMillis,
        "jalaliYear" to jalaliDate.year,
        "jalaliMonth" to jalaliDate.month,
        "jalaliDay" to jalaliDate.day,
        "note" to cleanNote.ifBlank { null },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      ).filterValues { it != null }

      docRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  /**
   * Idempotently uploads a local Room transaction to Firestore using its stable UUID.
   * If a document with the same ID already exists in the cloud, skips overwriting createdAt.
   */
  suspend fun importLocalTransaction(
    userId: String,
    local: LocalTransactionEntity,
  ): Result<Unit> {
    val docPath = "users/$userId/transactions/${local.id}"
    return try {
      val uid = requireUserId(userId)
      val docRef = db.collection("users").document(uid)
        .collection("transactions").document(local.id)
      val existing = docRef.get().await()
      if (existing.exists()) {
        return Result.success(Unit)
      }
      val safeType = TransactionType.safeParse(local.type)
      val safeCategory = TransactionCategory.safeParse(local.category)
      val safeTitle = local.title.trim().take(100).ifEmpty { "تراکنش" }
      val safeNote = local.note?.trim()?.take(300).orEmpty()
      val safeAmount = local.amount.coerceIn(1L, 100_000_000_000L)
      val safeDateMillis = local.dateMillis.coerceIn(1L, 4_102_444_800_000L)
      val safeYear = local.jalaliYear.coerceIn(1300, 1600)
      val safeMonth = local.jalaliMonth.coerceIn(1, 12)
      val safeDay = local.jalaliDay.coerceIn(1, 31)

      val payload = mutableMapOf<String, Any?>(
        "type" to safeType.name,
        "amount" to safeAmount,
        "title" to safeTitle,
        "category" to safeCategory.name,
        "dateMillis" to safeDateMillis,
        "jalaliYear" to safeYear,
        "jalaliMonth" to safeMonth,
        "jalaliDay" to safeDay,
        "note" to safeNote.ifBlank { null },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      ).filterValues { it != null }

      docRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun importLocalSettingsIfCloudEmpty(
    userId: String,
    monthlyBudget: Long,
    currency: String,
  ): Result<Boolean> {
    val docPath = "users/$userId/settings/preferences"
    return try {
      val uid = requireUserId(userId)
      val docRef = db.collection("users").document(uid)
        .collection("settings").document("preferences")
      val existing = docRef.get().await()
      if (existing.exists()) {
        return Result.success(false)
      }
      val safeCurrency = if (currency == "ریال") "ریال" else "تومان"
      docRef.set(
        mapOf(
          "monthlyBudget" to monthlyBudget.coerceIn(0L, 100_000_000_000L),
          "currency" to safeCurrency,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      Result.success(true)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateTransaction(
    userId: String,
    transactionId: String,
    type: TransactionType,
    amount: Long,
    title: String,
    category: TransactionCategory,
    dateMillis: Long,
    jalaliDate: JalaliDate,
    note: String?,
  ): Result<Unit> {
    var docPath = "users/$userId/transactions/$transactionId"
    return try {
      val uid = requireUserId(userId)
      require(transactionId.isNotBlank()) { "شناسه تراکنش نامعتبر است." }
      val cleanTitle = title.trim()
      val cleanNote = note?.trim()?.take(300).orEmpty()
      require(amount in 1L..100_000_000_000L) { "مبلغ باید بین ۱ تا ۱۰۰ میلیارد باشد." }
      require(cleanTitle.length in 1..100) { "عنوان باید بین ۱ تا ۱۰۰ کاراکتر باشد." }
      require(dateMillis in 1L..4_102_444_800_000L) { "تاریخ نامعتبر است." }
      require(jalaliDate.year in 1300..1600) { "سال شمسی نامعتبر است." }
      require(jalaliDate.month in 1..12) { "ماه شمسی نامعتبر است." }
      require(jalaliDate.day in 1..31) { "روز شمسی نامعتبر است." }

      val docRef = db.collection("users").document(uid)
        .collection("transactions").document(transactionId)
      docPath = docRef.path

      val updatePayload = mutableMapOf<String, Any>(
        "type" to type.name,
        "amount" to amount,
        "title" to cleanTitle,
        "category" to category.name,
        "dateMillis" to dateMillis,
        "jalaliYear" to jalaliDate.year,
        "jalaliMonth" to jalaliDate.month,
        "jalaliDay" to jalaliDate.day,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      if (cleanNote.isNotBlank()) {
        updatePayload["note"] = cleanNote
      } else {
        updatePayload["note"] = FieldValue.delete()
      }

      docRef.update(updatePayload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteTransaction(userId: String, transactionId: String): Result<Unit> {
    var docPath = "users/$userId/transactions/$transactionId"
    return try {
      val uid = requireUserId(userId)
      require(transactionId.isNotBlank()) { "شناسه تراکنش نامعتبر است." }
      val docRef = db.collection("users").document(uid)
        .collection("transactions").document(transactionId)
      docPath = docRef.path
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  suspend fun saveSettings(
    userId: String,
    monthlyBudget: Long,
    currency: String,
  ): Result<Unit> {
    val docPath = "users/$userId/settings/preferences"
    return try {
      val uid = requireUserId(userId)
      val safeCurrency = if (currency == "ریال") "ریال" else "تومان"
      require(monthlyBudget in 0L..100_000_000_000L) { "بودجه ماهانه نامعتبر است." }

      val docRef = db.collection("users").document(uid)
        .collection("settings").document("preferences")
      val existing = docRef.get().await()
      if (existing.exists()) {
        docRef.update(
          mapOf(
            "monthlyBudget" to monthlyBudget,
            "currency" to safeCurrency,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      } else {
        docRef.set(
          mapOf(
            "monthlyBudget" to monthlyBudget,
            "currency" to safeCurrency,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }
}
