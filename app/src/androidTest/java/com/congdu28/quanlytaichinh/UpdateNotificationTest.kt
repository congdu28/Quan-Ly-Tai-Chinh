package com.congdu28.quanlytaichinh

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UpdateNotificationTest {
    @Test fun postsOneNotificationForTheSameUpdate() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        if (Build.VERSION.SDK_INT >= 33) {
            instrumentation.uiAutomation.grantRuntimePermission(context.packageName, Manifest.permission.POST_NOTIFICATIONS)
        }
        UpdateNotifications.schedule(context)
        val manager = context.getSystemService(NotificationManager::class.java)
        val preferences = context.getSharedPreferences("app-updates", Context.MODE_PRIVATE)
        val previous = preferences.getInt("lastNotified", 0)
        val newer = AppUpdate("1.4", BuildConfig.VERSION_CODE + 1, ReleaseAsset("", 1, ""))
        val title = "Có bản cập nhật v1.4"
        try {
            UpdateNotifications.show(context, newer)
            val deadline = SystemClock.elapsedRealtime() + 5000
            while (manager.activeNotifications.none { it.notification.extras.getString(Notification.EXTRA_TITLE) == title } &&
                SystemClock.elapsedRealtime() < deadline) SystemClock.sleep(50)
            val first = manager.activeNotifications.single { it.notification.extras.getString(Notification.EXTRA_TITLE) == title }
            assertNotNull(first.notification.contentIntent)
            UpdateNotifications.show(context, newer)
            assertEquals(first.postTime, manager.activeNotifications.single { it.id == first.id }.postTime)
        } finally {
            manager.activeNotifications.filter { it.notification.extras.getString(Notification.EXTRA_TITLE) == title }
                .forEach { manager.cancel(it.id) }
            preferences.edit().putInt("lastNotified", previous).commit()
        }
    }
}
