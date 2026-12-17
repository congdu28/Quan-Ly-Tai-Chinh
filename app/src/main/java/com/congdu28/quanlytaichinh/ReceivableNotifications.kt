package com.congdu28.quanlytaichinh

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.sqlite.SQLiteException
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.time.LocalDate
import java.util.concurrent.TimeUnit

internal object ReceivableNotifications {
    const val CHANNEL = "receivable-reminders"
    const val OPEN_RECEIVABLES = "com.congdu28.quanlytaichinh.OPEN_RECEIVABLES"
    private const val NOTIFICATION_ID = 161

    fun schedule(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, "Nhắc khoản chờ thu", NotificationManager.IMPORTANCE_DEFAULT)
        )
        val check = PeriodicWorkRequestBuilder<ReceivableReminderWorker>(6, TimeUnit.HOURS).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(CHANNEL, ExistingPeriodicWorkPolicy.KEEP, check)
    }

    fun checkSoon(context: Context) {
        if (!enabled(context)) return
        val check = OneTimeWorkRequestBuilder<ReceivableReminderWorker>().build()
        WorkManager.getInstance(context).enqueueUniqueWork("receivable-check-now", ExistingWorkPolicy.REPLACE, check)
    }

    fun enabled(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            return false
        }
        val channel = context.getSystemService(NotificationManager::class.java).getNotificationChannel(CHANNEL) ?: return false
        return NotificationManagerCompat.from(context).areNotificationsEnabled() && channel.importance != NotificationManager.IMPORTANCE_NONE
    }

    @Synchronized
    fun notifyDue(context: Context, today: Long, count: Int) {
        val manager = context.getSystemService(NotificationManager::class.java)
        if (count == 0) {
            manager.cancel(NOTIFICATION_ID)
            return
        }
        if (!enabled(context)) return
        val prefs = context.getSharedPreferences(CHANNEL, Context.MODE_PRIVATE)
        if (prefs.getLong("lastDay", Long.MIN_VALUE) >= today) return
        val intent = Intent(context, MainActivity::class.java).setAction(OPEN_RECEIVABLES)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val tap = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_wallet_outline)
            .setContentTitle("Khoản chờ thu đến hạn")
            .setContentText("$count khoản chờ thu đến ngày nhận")
            .setContentIntent(tap)
            .setAutoCancel(true)
            .build()
        try {
            manager.notify(NOTIFICATION_ID, notification)
            prefs.edit().putLong("lastDay", today).apply()
        } catch (_: SecurityException) {
            // Notification permission may have changed while the worker was running.
        }
    }
}

class ReceivableReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        if (!ReceivableNotifications.enabled(applicationContext)) return Result.success()
        return try {
            val today = LocalDate.now().toEpochDay()
            val count = FinanceDatabase.get(applicationContext).finance().dueReceivableCount(today)
            ReceivableNotifications.notifyDue(applicationContext, today, count)
            Result.success()
        } catch (_: SQLiteException) {
            if (runAttemptCount < 2) Result.retry() else Result.failure()
        }
    }
}
