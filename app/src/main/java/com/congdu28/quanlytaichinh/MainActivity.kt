package com.congdu28.quanlytaichinh

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.app.NotificationManagerCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModelProvider

class MainActivity : FragmentActivity() {
    private lateinit var model: FinanceModel
    private lateinit var updates: UpdateModel
    private lateinit var prompt: BiometricPrompt
    private var locked by mutableStateOf(false)
    private var authMessage by mutableStateOf<String?>(null)
    private var afterAuthentication: (() -> Unit)? = null
    private var openUpdates by mutableStateOf(false)
    private var openBills by mutableStateOf(false)
    private var openReceivables by mutableStateOf(false)
    private var notificationsEnabled by mutableStateOf(false)
    private var billNotificationsEnabled by mutableStateOf(false)
    private var receivableNotificationsEnabled by mutableStateOf(false)
    private var notificationAccessGranted by mutableStateOf(false)
    private var backgroundedAtMs: Long? = null
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        notificationsEnabled = UpdateNotifications.enabled(this)
        billNotificationsEnabled = BillNotifications.enabled(this)
        receivableNotificationsEnabled = ReceivableNotifications.enabled(this)
        if (billNotificationsEnabled) BillNotifications.checkSoon(this)
        if (receivableNotificationsEnabled) ReceivableNotifications.checkSoon(this)
        if (notificationsEnabled) updates.check(force = true)
    }
    private val installPermissionSettings = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        openUpdates = true
    }
    private val qrPicker = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { photo ->
        photo?.let(model::scanVietQrPhoto)
    }
    private val receiptPicker = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { photo ->
        photo?.let(model::scanReceiptPhoto)
    }
    private val backupPicker = registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) {
        it?.let { uri -> model.openDataFile(uri, FinanceFileAction.BACKUP) }
    }
    private val csvPicker = registerForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) {
        it?.let { uri -> model.openDataFile(uri, FinanceFileAction.CSV) }
    }
    private val restorePicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) {
        it?.let { uri -> model.openDataFile(uri, FinanceFileAction.RESTORE) }
    }
    private val methods: Int
        get() = if (Build.VERSION.SDK_INT >= 30) BIOMETRIC_STRONG or DEVICE_CREDENTIAL
        else BIOMETRIC_WEAK or DEVICE_CREDENTIAL

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        model = ViewModelProvider(this)[FinanceModel::class.java]
        updates = ViewModelProvider(this)[UpdateModel::class.java]
        UpdateNotifications.schedule(this)
        BillNotifications.schedule(this)
        ReceivableNotifications.schedule(this)
        openUpdates = savedInstanceState == null && intent.action == UpdateNotifications.OPEN_UPDATES
        openBills = savedInstanceState == null && intent.action == BillNotifications.OPEN_BILLS
        openReceivables = savedInstanceState == null && intent.action == ReceivableNotifications.OPEN_RECEIVABLES
        if (openUpdates) updates.check(force = true)
        locked = model.lockEnabled.value
        prompt = BiometricPrompt(this, ContextCompat.getMainExecutor(this), object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                afterAuthentication?.invoke()
                afterAuthentication = null
                locked = false
                authMessage = null
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                afterAuthentication = null
                authMessage = if (errorCode == BiometricPrompt.ERROR_USER_CANCELED || errorCode == BiometricPrompt.ERROR_CANCELED) {
                    null
                } else errString.toString()
            }
        })
        setContent {
            val appearance by model.appearance.collectAsStateWithLifecycle()
            val dark = appearance.resolveDark(isSystemInDarkTheme())
            DisposableEffect(dark) {
                enableEdgeToEdge(
                    statusBarStyle = if (dark) SystemBarStyle.dark(Color.TRANSPARENT)
                        else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                    navigationBarStyle = if (dark) SystemBarStyle.dark(Color.TRANSPARENT)
                        else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                )
                onDispose {}
            }
            FinanceTheme(appearance) {
                FinanceApp(model, locked, authMessage, { authenticate {} }, ::unlockWithPassword, ::toggleLock, ::toggleBiometric,
                    ::pickVietQr, updates, openUpdates, { openUpdates = false }, notificationsEnabled, { enableNotifications() },
                    ::requestInstall, openBills, { openBills = false }, billNotificationsEnabled, { enableNotifications(BillNotifications.CHANNEL) },
                    openReceivables, { openReceivables = false }, receivableNotificationsEnabled,
                    { enableNotifications(ReceivableNotifications.CHANNEL) },
                    notificationAccessGranted, ::openNotificationAccess, ::pickDataFile, ::pickReceipt)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val config = model.lockConfig.value
        val pausedAt = backgroundedAtMs
        if (config.active && pausedAt != null) {
            val elapsed = SystemClock.elapsedRealtime() - pausedAt
            if (shouldLockAfterBackground(elapsed, config.timeout)) locked = true
            backgroundedAtMs = null
        }
        updates.check()
    }

    override fun onResume() {
        super.onResume()
        model.today.value = java.time.LocalDate.now()
        notificationsEnabled = UpdateNotifications.enabled(this)
        billNotificationsEnabled = BillNotifications.enabled(this)
        receivableNotificationsEnabled = ReceivableNotifications.enabled(this)
        notificationAccessGranted = BankNotificationListener.isAccessGranted(this)
        model.refreshPendingTransactions()
        if (billNotificationsEnabled) BillNotifications.checkSoon(this)
        if (receivableNotificationsEnabled) ReceivableNotifications.checkSoon(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.action == UpdateNotifications.OPEN_UPDATES) {
            openUpdates = true
            updates.check(force = true)
        }
        if (intent.action == BillNotifications.OPEN_BILLS) openBills = true
        if (intent.action == ReceivableNotifications.OPEN_RECEIVABLES) openReceivables = true
    }

    override fun onStop() {
        super.onStop()
        val config = model.lockConfig.value
        if (config.active) {
            if (config.timeout == LockTimeout.IMMEDIATE) {
                locked = true
                backgroundedAtMs = null
            } else {
                backgroundedAtMs = SystemClock.elapsedRealtime()
            }
        }
    }

    private fun openNotificationAccess() {
        try {
            startActivity(BankNotificationListener.settingsIntent())
        } catch (_: ActivityNotFoundException) {
            startActivity(Intent(Settings.ACTION_SETTINGS))
        }
    }

    private fun unlockWithPassword(password: String): Boolean {
        val ok = model.verifyAppPassword(password)
        if (ok) {
            locked = false
            authMessage = null
        }
        return ok
    }

    private fun toggleLock() {
        authMessage = null
        val config = model.lockConfig.value
        if (config.active) {
            if (config.biometricEnabled && canUseDeviceBiometric()) {
                authenticate { model.updateLock(false) }
            } else {
                model.updateLock(false)
            }
        } else {
            when {
                config.hasPassword -> model.updateLock(true)
                canUseDeviceBiometric() -> authenticate { model.updateLock(true) }
                else -> authMessage = "Điện thoại chưa có khóa màn hình. Hãy đặt mật khẩu ứng dụng bên dưới để bật khóa."
            }
        }
    }

    private fun toggleBiometric(enabled: Boolean) {
        authMessage = null
        if (enabled) {
            authenticate { model.updateBiometricLock(true) }
        } else {
            model.updateBiometricLock(false)
        }
    }

    private fun canUseDeviceBiometric(): Boolean =
        BiometricManager.from(this).canAuthenticate(methods) == BiometricManager.BIOMETRIC_SUCCESS

    private fun pickDataFile(action: FinanceFileAction) {
        try {
            val today = model.today.value
            when (action) {
                FinanceFileAction.BACKUP -> backupPicker.launch("tai-chinh-$today.json")
                FinanceFileAction.CSV -> csvPicker.launch("giao-dich-$today.csv")
                FinanceFileAction.RESTORE -> restorePicker.launch(arrayOf("*/*"))
            }
        } catch (_: ActivityNotFoundException) {
            model.dataFilePickerUnavailable()
        }
    }

    private fun pickVietQr() {
        try {
            qrPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        } catch (_: ActivityNotFoundException) {
            model.vietQrImport.value = VietQrImport.Issue("Thiết bị chưa có ứng dụng chọn ảnh.")
        }
    }

    private fun pickReceipt() {
        try {
            receiptPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        } catch (_: ActivityNotFoundException) {
            model.receiptImport.value = ReceiptImport.Issue("Thiết bị chưa có ứng dụng chọn ảnh.")
        }
    }

    private fun enableNotifications(channel: String? = null) {
        val preferences = getSharedPreferences("app-updates", MODE_PRIVATE)
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
            (!preferences.getBoolean("notificationRequested", false) || shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS))) {
            preferences.edit().putBoolean("notificationRequested", true).apply()
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            val canOpenChannel = channel != null && NotificationManagerCompat.from(this).areNotificationsEnabled()
            val action = if (canOpenChannel) Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS else Settings.ACTION_APP_NOTIFICATION_SETTINGS
            val intent = Intent(action).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            if (canOpenChannel) intent.putExtra(Settings.EXTRA_CHANNEL_ID, channel)
            startActivity(intent)
        }
    }

    private fun requestInstall() {
        val apk = updates.readyToInstall()
        if (apk == null) {
            updates.installationMessage("APK đã được dọn khỏi bộ nhớ đệm. Hãy tải lại.")
            return
        }
        if (!packageManager.canRequestPackageInstalls()) {
            updates.installationMessage("Bật Cho phép từ nguồn này, quay lại ứng dụng rồi bấm Cài đặt.")
            try {
                installPermissionSettings.launch(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.fromParts("package", packageName, null)))
            } catch (_: ActivityNotFoundException) {
                updates.installationMessage("Thiết bị chưa mở được phần cấp quyền cài APK.")
            }
            return
        }
        try {
            val uri = FileProvider.getUriForFile(this, "$packageName.updates", apk)
            startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
        } catch (_: ActivityNotFoundException) {
            updates.installationMessage("Thiết bị chưa mở được trình cài đặt APK.")
        } catch (_: SecurityException) {
            updates.installationMessage("Thiết bị chưa cho phép mở APK. Hãy kiểm tra cài đặt Android.")
        }
    }

    private fun authenticate(onSuccess: () -> Unit) {
        authMessage = null
        if (BiometricManager.from(this).canAuthenticate(methods) != BiometricManager.BIOMETRIC_SUCCESS) {
            authMessage = "Hãy thiết lập vân tay, khuôn mặt hoặc mã khóa trong Cài đặt Android, rồi thử lại."
            return
        }
        afterAuthentication = onSuccess
        prompt.authenticate(BiometricPrompt.PromptInfo.Builder()
            .setTitle("Xác thực để tiếp tục")
            .setSubtitle("Quản lý tài chính")
            .setAllowedAuthenticators(methods)
            .build())
    }
}
