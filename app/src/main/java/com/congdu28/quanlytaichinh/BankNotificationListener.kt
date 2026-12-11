package com.congdu28.quanlytaichinh

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class BankNotificationListener : NotificationListenerService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null || sbn.packageName == packageName) return
        if ((sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return
        val prefs = applicationContext.getSharedPreferences("finance_settings", Context.MODE_PRIVATE)
        if (!PendingTransactionStore.isEnabled(prefs)) return

        val extras = sbn.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE_BIG)?.toString()
            ?.takeIf { it.isNotBlank() }
            ?: extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
        val textLines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
            ?.joinToString("\n") { it.toString().trim() }
            ?.takeIf { it.isNotBlank() }
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()
        val body = bigText?.takeIf { it.isNotBlank() }
            ?: textLines
            ?: text?.takeIf { it.isNotBlank() }
            ?: subText
        val catalog = CategoryCatalog.load(prefs)
        val balanceKey = BankNotificationParser.balanceKey(sbn.packageName, title, body)
        val previousBalance = balanceKey?.let { PendingTransactionStore.lastBalance(prefs, it) }

        val parsed = BankNotificationParser.parse(
            packageName = sbn.packageName,
            title = title,
            body = body,
            timestampMs = sbn.postTime,
            categoryCatalog = catalog,
            previousBalance = previousBalance
        ) ?: return

        if (!PendingTransactionStore.markSeenIfNew(prefs, parsed.dedupKey)) return
        if (parsed.remainingBalance != null && parsed.accountKey != null) {
            PendingTransactionStore.saveLastBalance(prefs, parsed.accountKey, parsed.remainingBalance)
        }

        if (!PendingTransactionStore.isAutoSaveEnabled(prefs) || !parsed.highConfidence) {
            PendingTransactionStore.enqueue(prefs, parsed)
            return
        }

        val appContext = applicationContext
        serviceScope.launch {
            val savedDefaultId = prefs.getLong("default_wallet_id", -1L).takeIf { it > 0L }
            val db = FinanceDatabase.get(appContext)
            val targetWalletId = runCatching {
                selectAutoCaptureWalletId(db.finance().wallets(), savedDefaultId)
            }.getOrNull()
            val saved = if (targetWalletId != null) {
                runCatching { db.saveLedgerEntry(parsed.toEntry(targetWalletId)) }.getOrDefault(false)
            } else {
                false
            }
            if (!saved) {
                PendingTransactionStore.enqueue(prefs, parsed)
            }
        }
    }

    companion object {
        fun isAccessGranted(context: Context): Boolean {
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ) ?: return false
            val target = ComponentName(context, BankNotificationListener::class.java)
            return enabled.split(':').any { entry ->
                ComponentName.unflattenFromString(entry) == target
            }
        }

        fun settingsIntent(): Intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
    }
}
