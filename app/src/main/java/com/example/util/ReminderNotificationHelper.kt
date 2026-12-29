package com.example.util

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity

private const val CHANNEL_ID = "hesabdar_reminders"
private const val EXTRA_TITLE = "reminder_title"
private const val EXTRA_BODY = "reminder_body"
private const val EXTRA_ID = "reminder_id"

class ReminderReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val title = intent.getStringExtra(EXTRA_TITLE) ?: "یادآور مالی حسابدار"
    val body = intent.getStringExtra(EXTRA_BODY) ?: "زمان بررسی تعهد مالی شما فرا رسیده است."
    val id = intent.getIntExtra(EXTRA_ID, (System.currentTimeMillis() % 100000).toInt())
    ReminderNotificationHelper.showNotificationNow(context, id, title, body)
  }
}

object ReminderNotificationHelper {
  fun ensureChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(NotificationManager::class.java)
      val channel = NotificationChannel(
        CHANNEL_ID,
        "یادآورهای مالی حسابدار",
        NotificationManager.IMPORTANCE_HIGH,
      ).apply {
        description = "اعلان موعد پرداخت چک، اقساط، بدهی و قبوض"
      }
      manager?.createNotificationChannel(channel)
    }
  }

  fun hasNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    } else true
  }

  fun showNotificationNow(context: Context, id: Int, title: String, body: String) {
    ensureChannel(context)
    if (!hasNotificationPermission(context)) return
    val openIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val pendingOpen = PendingIntent.getActivity(
      context,
      id,
      openIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    val notification = NotificationCompat.Builder(context, CHANNEL_ID)
      .setSmallIcon(android.R.drawable.ic_dialog_info)
      .setContentTitle(title)
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setAutoCancel(true)
      .setContentIntent(pendingOpen)
      .build()

    runCatching {
      NotificationManagerCompat.from(context).notify(id, notification)
    }.onFailure { e ->
      Log.w("ReminderNotify", "Failed to show notification", e)
    }
  }

  fun scheduleReminder(
    context: Context,
    requestCode: Int,
    triggerAtMillis: Long,
    title: String,
    body: String,
  ) {
    ensureChannel(context)
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val intent = Intent(context, ReminderReceiver::class.java).apply {
      putExtra(EXTRA_TITLE, title)
      putExtra(EXTRA_BODY, body)
      putExtra(EXTRA_ID, requestCode)
    }
    val pending = PendingIntent.getBroadcast(
      context,
      requestCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    val safeTime = triggerAtMillis.coerceAtLeast(System.currentTimeMillis() + 5_000L)
    runCatching {
      alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTime, pending)
    }.onFailure { e ->
      Log.w("ReminderNotify", "Failed to schedule alarm", e)
    }
  }
}
