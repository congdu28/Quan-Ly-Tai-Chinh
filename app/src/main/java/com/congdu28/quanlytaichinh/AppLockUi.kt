package com.congdu28.quanlytaichinh

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

internal enum class PasswordDialogMode { SET, CHANGE, REMOVE }

@Composable
internal fun AppLockScreen(
    config: AppLockConfig,
    authMessage: String?,
    onBiometricUnlock: () -> Unit,
    onPasswordUnlock: (String) -> Boolean
) {
    var password by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    var passwordError by remember { mutableStateOf<String?>(null) }

    fun submitPassword() {
        if (password.isBlank()) {
            passwordError = "Hãy nhập mật khẩu ứng dụng."
            return
        }
        if (onPasswordUnlock(password)) {
            password = ""
            passwordError = null
        } else {
            passwordError = "Mật khẩu chưa đúng. Hãy thử lại."
        }
    }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        FinanceBackdrop()
        Box(Modifier.safeDrawingPadding().padding(22.dp).widthIn(max = 440.dp).fillMaxWidth()) {
            FinanceCard {
                Column(
                    Modifier.fillMaxWidth().padding(26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    FinanceSymbol(
                        Icons.Default.Lock,
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text("Ứng dụng đã khóa", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                    Text(
                        when {
                            config.hasPassword && config.biometricEnabled ->
                                "Nhập mật khẩu ứng dụng hoặc dùng sinh trắc học để tiếp tục."
                            config.hasPassword ->
                                "Nhập mật khẩu ứng dụng để mở khóa."
                            else ->
                                "Xác thực bằng phương thức đã thiết lập trên điện thoại."
                        },
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (config.hasPassword) {
                        PasswordInputField(
                            value = password,
                            onValueChange = {
                                password = it.take(32)
                                passwordError = null
                            },
                            label = "Mật khẩu ứng dụng",
                            visible = visible,
                            onToggleVisible = { visible = !visible },
                            imeAction = ImeAction.Done,
                            onDone = ::submitPassword,
                            modifier = Modifier.testTag("lock-password-input")
                        )
                        Button(
                            onClick = ::submitPassword,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("lock-password-submit")
                        ) { Text("Mở khóa bằng mật khẩu") }
                    }

                    if (config.biometricEnabled || !config.hasPassword) {
                        if (config.hasPassword) {
                            OutlinedButton(
                                onClick = onBiometricUnlock,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) { Text("Dùng sinh trắc học / khóa máy") }
                        } else {
                            Button(
                                onClick = onBiometricUnlock,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)
                            ) { Text("Mở khóa") }
                        }
                    }

                    (passwordError ?: authMessage)?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

@Composable
internal fun AppPasswordSheet(
    mode: PasswordDialogMode,
    verifyCurrent: (String) -> Boolean,
    onSave: (String) -> Unit,
    onRemove: () -> Unit,
    dismiss: () -> Unit
) {
    var current by remember { mutableStateOf("") }
    var next by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun submit() {
        when (mode) {
            PasswordDialogMode.SET -> {
                val issue = AppPasswordHasher.validateNewPassword(next, confirm)
                if (issue != null) {
                    error = issue
                    return
                }
                onSave(next)
            }
            PasswordDialogMode.CHANGE -> {
                if (!verifyCurrent(current)) {
                    error = "Mật khẩu hiện tại chưa đúng."
                    return
                }
                val issue = AppPasswordHasher.validateNewPassword(next, confirm)
                if (issue != null) {
                    error = issue
                    return
                }
                onSave(next)
            }
            PasswordDialogMode.REMOVE -> {
                if (!verifyCurrent(current)) {
                    error = "Mật khẩu hiện tại chưa đúng."
                    return
                }
                onRemove()
            }
        }
    }

    FinanceSheet(
        onDismissRequest = dismiss,
        title = {
            Text(
                when (mode) {
                    PasswordDialogMode.SET -> "Đặt mật khẩu ứng dụng"
                    PasswordDialogMode.CHANGE -> "Đổi mật khẩu ứng dụng"
                    PasswordDialogMode.REMOVE -> "Xóa mật khẩu ứng dụng"
                }
            )
        },
        text = {
            DialogFields {
                Text(
                    when (mode) {
                        PasswordDialogMode.SET -> "Tạo mật khẩu từ 4 đến 32 ký tự để mở khóa ứng dụng ngay cả khi không dùng sinh trắc học."
                        PasswordDialogMode.CHANGE -> "Nhập mật khẩu hiện tại và đặt mật khẩu mới (4–32 ký tự)."
                        PasswordDialogMode.REMOVE -> "Nhập mật khẩu hiện tại để gỡ mật khẩu ứng dụng."
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (mode != PasswordDialogMode.SET) {
                    PasswordInputField(
                        value = current,
                        onValueChange = { current = it.take(32); error = null },
                        label = "Mật khẩu hiện tại",
                        visible = visible,
                        onToggleVisible = { visible = !visible },
                        imeAction = if (mode == PasswordDialogMode.REMOVE) ImeAction.Done else ImeAction.Next,
                        onDone = { if (mode == PasswordDialogMode.REMOVE) submit() },
                        modifier = Modifier.testTag("password-current-input")
                    )
                }
                if (mode != PasswordDialogMode.REMOVE) {
                    PasswordInputField(
                        value = next,
                        onValueChange = { next = it.take(32); error = null },
                        label = if (mode == PasswordDialogMode.SET) "Mật khẩu mới" else "Mật khẩu mới",
                        visible = visible,
                        onToggleVisible = { visible = !visible },
                        imeAction = ImeAction.Next,
                        onDone = {},
                        modifier = Modifier.testTag("password-new-input")
                    )
                    PasswordInputField(
                        value = confirm,
                        onValueChange = { confirm = it.take(32); error = null },
                        label = "Nhập lại mật khẩu",
                        visible = visible,
                        onToggleVisible = { visible = !visible },
                        imeAction = ImeAction.Done,
                        onDone = ::submit,
                        modifier = Modifier.testTag("password-confirm-input")
                    )
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        dismissButton = { TextButton(onClick = dismiss) { Text("Hủy") } },
        confirmButton = {
            Button(
                onClick = ::submit,
                modifier = Modifier.testTag("password-save-button")
            ) {
                Text(
                    when (mode) {
                        PasswordDialogMode.SET -> "Lưu mật khẩu"
                        PasswordDialogMode.CHANGE -> "Cập nhật"
                        PasswordDialogMode.REMOVE -> "Xóa mật khẩu"
                    }
                )
            }
        }
    )
}

@Composable
private fun PasswordInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    visible: Boolean,
    onToggleVisible: () -> Unit,
    imeAction: ImeAction,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val corners = LocalFinanceAppearance.current.corners
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = imeAction,
            autoCorrectEnabled = false
        ),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        trailingIcon = {
            TextButton(onClick = onToggleVisible) {
                Text(if (visible) "Ẩn" else "Hiện", style = MaterialTheme.typography.labelMedium)
            }
        },
        shape = RoundedCornerShape(corners.mediumDp.dp),
        modifier = modifier.fillMaxWidth()
    )
}
