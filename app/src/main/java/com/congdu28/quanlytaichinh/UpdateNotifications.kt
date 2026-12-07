package com.congdu28.quanlytaichinh

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.io.IOException
import java.util.concurrent.TimeUnit

internal object UpdateNotifications {
    const val OPEN_UPDATES = "com.congdu28.quanlytaichinh.OPEN_UPDATES"
    private const val CHANNEL = "app-updates"
    private const val NOTIFICATION_ID = 130

    fun schedule(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "Cập nhật ứng dụng", NotificationManager.IMPORTANCE_DEFAULT))
        val check = PeriodicWorkRequestBuilder<UpdateCheckWorker>(4, TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(CHANNEL, ExistingPeriodicWorkPolicy.KEEP, check)
        if (context.getSharedPreferences(CHANNEL, Context.MODE_PRIVATE).getInt("lastNotified", 0) <= BuildConfig.VERSION_CODE) {
            manager.cancel(NOTIFICATION_ID)
        }
    }

    fun enabled(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return false
        val channel = context.getSystemService(NotificationManager::class.java).getNotificationChannel(CHANNEL) ?: return false
        return NotificationManagerCompat.from(context).areNotificationsEnabled() && channel.importance != NotificationManager.IMPORTANCE_NONE
    }

    @Synchronized
    fun show(context: Context, update: AppUpdate) {
        if (!enabled(context)) return
        val preferences = context.getSharedPreferences(CHANNEL, Context.MODE_PRIVATE)
        if (update.versionCode <= preferences.getInt("lastNotified", 0)) return
        val intent = Intent(context, MainActivity::class.java).setAction(OPEN_UPDATES)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val tap = PendingIntent.getActivity(context, NOTIFICATION_ID, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_update)
            .setContentTitle("Có bản cập nhật v${update.versionName}")
            .setContentText("Chạm để mở bản cập nhật và tải APK từ GitHub.")
            .setContentIntent(tap)
            .setAutoCancel(true)
            .build()
        try {
            context.getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, notification)
            preferences.edit().putInt("lastNotified", update.versionCode).apply()
        } catch (_: SecurityException) {
            // The user may revoke permission while the check is running.
        }
    }
}

class UpdateCheckWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        if (!UpdateNotifications.enabled(applicationContext)) return Result.success()
        return try {
            latestGitHubUpdate()?.let { UpdateNotifications.show(applicationContext, it) }
            Result.success()
        } catch (_: IOException) {
            if (runAttemptCount < 2) Result.retry() else Result.success()
        }
    }
}
