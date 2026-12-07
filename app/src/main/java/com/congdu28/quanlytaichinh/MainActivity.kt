package com.congdu28.quanlytaichinh

import android.content.ActivityNotFoundException
import android.graphics.Color
import android.os.Build
import android.os.Bundle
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModelProvider

class MainActivity : FragmentActivity() {
    private lateinit var model: FinanceModel
    private lateinit var prompt: BiometricPrompt
    private var locked by mutableStateOf(false)
    private var authMessage by mutableStateOf<String?>(null)
    private var afterAuthentication: (() -> Unit)? = null
    private val qrPicker = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { photo ->
        photo?.let(model::scanVietQrPhoto)
    }
    private val methods: Int
        get() = if (Build.VERSION.SDK_INT >= 30) BIOMETRIC_STRONG or DEVICE_CREDENTIAL
        else BIOMETRIC_WEAK or DEVICE_CREDENTIAL

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.BLACK),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.BLACK)
        )
        model = ViewModelProvider(this)[FinanceModel::class.java]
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
            FinanceTheme {
                FinanceApp(model, locked, authMessage, { authenticate {} }, ::toggleLock, ::pickVietQr)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (model.lockEnabled.value) locked = true
    }

    private fun toggleLock() = authenticate { model.updateLock(!model.lockEnabled.value) }

    private fun pickVietQr() {
        try {
            qrPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        } catch (_: ActivityNotFoundException) {
            model.vietQrImport.value = VietQrImport.Issue("Thiết bị chưa có ứng dụng chọn ảnh.")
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
