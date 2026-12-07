package com.congdu28.quanlytaichinh

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BillNotificationTest {
    @Test fun postsAtMostOneBillReminderPerDayAndClearsItWhenPaid() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        if (Build.VERSION.SDK_INT >= 33) {
            instrumentation.uiAutomation.grantRuntimePermission(context.packageName, Manifest.permission.POST_NOTIFICATIONS)
        }
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(BillNotifications.CHANNEL, "Nhắc hóa đơn", NotificationManager.IMPORTANCE_DEFAULT))
        val preferences = context.getSharedPreferences(BillNotifications.CHANNEL, Context.MODE_PRIVATE)
        val previous = preferences.getLong("lastDay", Long.MIN_VALUE)
        val today = LocalDate.now().toEpochDay()
        fun billNotification() = manager.activeNotifications.singleOrNull { it.notification.channelId == BillNotifications.CHANNEL }

        try {
            BillNotifications.notifyDue(context, today, 2)
            val deadline = SystemClock.elapsedRealtime() + 5000
            while (billNotification() == null && SystemClock.elapsedRealtime() < deadline) SystemClock.sleep(50)
            assertNotNull(requireNotNull(billNotification()).notification.contentIntent)
            BillNotifications.notifyDue(context, today, 3)
            assertEquals("2 hóa đơn cần thanh toán", requireNotNull(billNotification()).notification.extras.getCharSequence(Notification.EXTRA_TEXT).toString())
            BillNotifications.notifyDue(context, today, 0)
            val clearedDeadline = SystemClock.elapsedRealtime() + 5000
            while (billNotification() != null && SystemClock.elapsedRealtime() < clearedDeadline) SystemClock.sleep(50)
            assertEquals(null, billNotification())
        } finally {
            billNotification()?.let { manager.cancel(it.id) }
            preferences.edit().putLong("lastDay", previous).commit()
        }
    }
}
