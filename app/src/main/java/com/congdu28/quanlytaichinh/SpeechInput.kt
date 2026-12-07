package com.congdu28.quanlytaichinh

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

@Composable
internal fun SpeechInputButton(update: (String) -> Unit) {
    val context = LocalContext.current.applicationContext
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val onTranscript by rememberUpdatedState(update)
    var recognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var useSystemService by remember { mutableStateOf(false) }
    val onDevice = remember { Build.VERSION.SDK_INT >= 31 && SpeechRecognizer.isOnDeviceRecognitionAvailable(context) }
    val systemAvailable = remember { SpeechRecognizer.isRecognitionAvailable(context) }
    val local = onDevice && !useSystemService

    fun stop() {
        recognizer?.let { service ->
            recognizer = null
            service.destroy()
        }
    }

    fun start() {
        message = null
        try {
            val service = if (Build.VERSION.SDK_INT >= 31 && local) SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
                else SpeechRecognizer.createSpeechRecognizer(context)
            recognizer = service
            service.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) = Unit
                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() = Unit
                override fun onPartialResults(partialResults: Bundle?) = Unit
                override fun onEvent(eventType: Int, params: Bundle?) = Unit
                override fun onResults(results: Bundle?) {
                    if (recognizer !== service) return
                    val value = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    stop()
                    if (value.isNullOrBlank()) message = "Chưa nghe rõ. Hãy thử lại hoặc gõ khoản chi."
                    else onTranscript(value)
                }
                override fun onError(error: Int) {
                    if (recognizer !== service) return
                    stop()
                    message = when (error) {
                        SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED, SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE ->
                            "Dịch vụ này chưa nhận dạng được tiếng Việt. Bạn có thể đổi dịch vụ hoặc gõ khoản chi."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Hãy cho phép dùng mic hoặc gõ khoản chi."
                        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Chưa kết nối được dịch vụ giọng nói. Bạn có thể gõ khoản chi."
                        else -> "Chưa nghe rõ. Hãy thử lại hoặc gõ khoản chi."
                    }
                }
            })
            service.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "vi-VN")
                .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1))
        } catch (_: IllegalStateException) {
            stop()
            message = "Chưa mở được dịch vụ giọng nói. Bạn có thể gõ khoản chi."
        } catch (_: SecurityException) {
            stop()
            message = "Hãy cho phép dùng mic hoặc gõ khoản chi."
        }
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) start() else message = "Bạn có thể gõ khoản chi khi chưa cấp quyền mic."
    }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_STOP) stop() }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer); stop() }
    }

    if (onDevice || systemAvailable) {
        OutlinedButton(onClick = {
            if (recognizer != null) stop()
            else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) start()
            else permission.launch(Manifest.permission.RECORD_AUDIO)
        }) { Text(if (recognizer == null) "Bật mic để nói" else "Hủy nghe") }
        if (recognizer != null) Text("Đang nghe tiếng Việt…")
        else if (!local) Text("Dịch vụ giọng nói của điện thoại có thể dùng internet.", style = MaterialTheme.typography.bodySmall)
        if (local && systemAvailable && message != null) OutlinedButton(onClick = { useSystemService = true; message = null }) {
            Text("Đổi sang dịch vụ của điện thoại")
        }
    } else Text("Thiết bị chưa có dịch vụ giọng nói. Bạn có thể gõ khoản chi.")
    message?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
}
