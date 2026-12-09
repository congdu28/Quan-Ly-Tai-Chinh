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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.math.abs

private const val UNSTABLE_TEXT_KEY = "android.speech.extra.UNSTABLE_TEXT"

internal enum class SpeechStage(val statusLabel: String) {
    IDLE(""),
    PREPARING("Đang mở mic…"),
    READY("Hãy nói khoản chi ngay…"),
    SPEAKING("Đang nghe tiếng Việt…"),
    PROCESSING("Đang hoàn tất…")
}

internal fun normalizeRmsLevel(rmsdB: Float): Float =
    ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)

internal fun extractPartialTranscript(stable: String?, unstable: String?): Pair<String, String> {
    val cleanStable = stable?.trim().orEmpty()
    val cleanUnstable = unstable?.trim().orEmpty()
    if (cleanUnstable.isEmpty()) return cleanStable to ""
    if (cleanStable.isEmpty()) return "" to cleanUnstable
    val tail = if (cleanStable.endsWith(cleanUnstable, ignoreCase = true)) "" else cleanUnstable
    return cleanStable to tail
}

internal fun combineTranscriptParts(stable: String, unstable: String): String = when {
    stable.isEmpty() -> unstable
    unstable.isEmpty() -> stable
    else -> "$stable $unstable"
}

internal fun mergeSpeechTranscript(existing: String, spoken: String, maxLength: Int = 500): String {
    val cleanSpoken = spoken.trim()
    if (cleanSpoken.isEmpty()) return existing.take(maxLength)
    val cleanExisting = existing.trimEnd()
    if (cleanExisting.isEmpty()) return cleanSpoken.take(maxLength)
    val separator = if (cleanExisting.endsWith(",") || cleanExisting.endsWith(";") || cleanExisting.endsWith("\n")) " " else ", "
    return (cleanExisting + separator + cleanSpoken).take(maxLength)
}

@Composable
internal fun SpeechInputPanel(
    hasExistingInput: Boolean,
    onLivePartial: (String) -> Unit,
    onFinalTranscript: (String) -> Unit,
    onListeningChanged: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current.applicationContext
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val latestOnPartial by rememberUpdatedState(onLivePartial)
    val latestOnFinal by rememberUpdatedState(onFinalTranscript)
    val latestOnListening by rememberUpdatedState(onListeningChanged)

    val onDevice = remember { Build.VERSION.SDK_INT >= 31 && SpeechRecognizer.isOnDeviceRecognitionAvailable(context) }
    val systemAvailable = remember { SpeechRecognizer.isRecognitionAvailable(context) }
    var useSystemService by remember { mutableStateOf(!onDevice) }
    val local = onDevice && !useSystemService

    var recognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }
    var stage by remember { mutableStateOf(SpeechStage.IDLE) }
    var rmsLevel by remember { mutableFloatStateOf(0f) }
    var stablePartial by remember { mutableStateOf("") }
    var unstablePartial by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var autoSwitchedNotice by remember { mutableStateOf(false) }
    var sessionId by remember { mutableIntStateOf(0) }

    val listening = stage != SpeechStage.IDLE
    val liveText = remember(stablePartial, unstablePartial) { combineTranscriptParts(stablePartial, unstablePartial) }

    LaunchedEffect(listening) { latestOnListening(listening) }

    fun releaseRecognizer() {
        recognizer?.let { service ->
            recognizer = null
            runCatching { service.cancel() }
            runCatching { service.destroy() }
        }
    }

    fun ensureRecognizer(useLocal: Boolean): SpeechRecognizer? {
        recognizer?.let { return it }
        return try {
            val created = if (Build.VERSION.SDK_INT >= 31 && useLocal) {
                SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
            } else {
                SpeechRecognizer.createSpeechRecognizer(context)
            }
            recognizer = created
            created
        } catch (_: IllegalStateException) {
            null
        } catch (_: SecurityException) {
            null
        }
    }

    fun resetLiveState() {
        stage = SpeechStage.IDLE
        rmsLevel = 0f
        stablePartial = ""
        unstablePartial = ""
        latestOnPartial("")
    }

    fun cancelListening() {
        sessionId++
        runCatching { recognizer?.cancel() }
        resetLiveState()
    }

    fun buildIntent(useLocal: Boolean): Intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "vi-VN")
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "vi-VN")
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 1500L)
        putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1100L)
        putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1400L)
        if (useLocal) putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
    }

    fun startListening(forceSystem: Boolean = false) {
        val useLocal = onDevice && !useSystemService && !forceSystem
        if (forceSystem && !useSystemService) {
            useSystemService = true
            releaseRecognizer()
        }
        message = null
        val currentSession = ++sessionId
        stablePartial = ""
        unstablePartial = ""
        rmsLevel = 0f
        latestOnPartial("")

        val service = ensureRecognizer(useLocal)
        if (service == null) {
            resetLiveState()
            message = "Chưa mở được dịch vụ giọng nói. Bạn có thể gõ khoản chi."
            return
        }

        stage = SpeechStage.PREPARING
        service.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                if (currentSession != sessionId) return
                stage = SpeechStage.READY
            }

            override fun onBeginningOfSpeech() {
                if (currentSession != sessionId) return
                stage = SpeechStage.SPEAKING
            }

            override fun onRmsChanged(rmsdB: Float) {
                if (currentSession != sessionId) return
                rmsLevel = normalizeRmsLevel(rmsdB)
            }

            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                if (currentSession != sessionId) return
                rmsLevel = 0f
                stage = SpeechStage.PROCESSING
            }

            override fun onPartialResults(partialResults: Bundle?) {
                if (currentSession != sessionId) return
                val stable = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                val unstable = partialResults?.getStringArrayList(UNSTABLE_TEXT_KEY)?.firstOrNull()
                val (cleanStable, cleanUnstable) = extractPartialTranscript(stable, unstable)
                val combined = combineTranscriptParts(cleanStable, cleanUnstable)
                if (combined.isNotBlank()) {
                    stage = SpeechStage.SPEAKING
                    stablePartial = cleanStable
                    unstablePartial = cleanUnstable
                    latestOnPartial(combined)
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit

            override fun onResults(results: Bundle?) {
                if (currentSession != sessionId) return
                val finalValue = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    ?.takeIf { it.isNotBlank() }
                    ?: combineTranscriptParts(stablePartial, unstablePartial).takeIf { it.isNotBlank() }
                resetLiveState()
                if (finalValue.isNullOrBlank()) {
                    message = "Chưa nghe rõ. Hãy thử lại hoặc gõ khoản chi."
                } else {
                    latestOnFinal(finalValue)
                }
            }

            override fun onError(error: Int) {
                if (currentSession != sessionId) return
                val fallbackPartial = combineTranscriptParts(stablePartial, unstablePartial)
                if (useLocal && systemAvailable && (error == SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED ||
                        error == SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE)) {
                    autoSwitchedNotice = true
                    startListening(forceSystem = true)
                    return
                }
                if (fallbackPartial.isNotBlank() && (error == SpeechRecognizer.ERROR_NO_MATCH ||
                        error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT)) {
                    resetLiveState()
                    latestOnFinal(fallbackPartial)
                    return
                }
                if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY || error == SpeechRecognizer.ERROR_CLIENT) {
                    releaseRecognizer()
                }
                resetLiveState()
                message = when (error) {
                    SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED, SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE ->
                        "Dịch vụ này chưa hỗ trợ tiếng Việt. Bạn có thể đổi dịch vụ hoặc gõ khoản chi."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Hãy cho phép dùng mic hoặc gõ khoản chi."
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                        "Chưa kết nối được dịch vụ giọng nói. Bạn có thể gõ khoản chi."
                    SpeechRecognizer.ERROR_AUDIO -> "Không thu được âm thanh từ mic. Hãy thử lại."
                    else -> "Chưa nghe rõ. Hãy thử lại hoặc gõ khoản chi."
                }
            }
        })

        try {
            service.startListening(buildIntent(useLocal))
        } catch (_: IllegalStateException) {
            releaseRecognizer()
            resetLiveState()
            message = "Chưa mở được dịch vụ giọng nói. Bạn có thể gõ khoản chi."
        } catch (_: SecurityException) {
            releaseRecognizer()
            resetLiveState()
            message = "Hãy cho phép dùng mic hoặc gõ khoản chi."
        }
    }

    fun finishListeningNow() {
        val captured = liveText.trim()
        if (captured.isNotEmpty()) {
            sessionId++
            runCatching { recognizer?.cancel() }
            resetLiveState()
            latestOnFinal(captured)
        } else {
            stage = SpeechStage.PROCESSING
            runCatching { recognizer?.stopListening() }
        }
    }

    // Pre-warm the speech recognizer on dialog open when permission is already granted so the first tap is instant.
    LaunchedEffect(local) {
        if ((onDevice || systemAvailable) &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        ) {
            ensureRecognizer(local)
        }
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startListening() else message = "Bạn có thể gõ khoản chi khi chưa cấp quyền mic."
    }

    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) cancelListening()
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            sessionId++
            releaseRecognizer()
        }
    }

    if (onDevice || systemAvailable) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!listening) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(
                        onClick = {
                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                startListening()
                            } else {
                                permission.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("speech-start-button"),
                        shape = CircleShape
                    ) {
                        Icon(painterResource(R.drawable.ic_mic_outline), null, Modifier.size(18.dp))
                        Spacer(Modifier.width(7.dp))
                        Text(if (hasExistingInput) "Nói tiếp" else "Bật mic để nói")
                    }
                    if (onDevice && systemAvailable) {
                        TextButton(onClick = {
                            useSystemService = !useSystemService
                            autoSwitchedNotice = false
                            message = null
                            releaseRecognizer()
                        }) {
                            Text(if (local) "Dùng online" else "Dùng offline", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                if (!local) {
                    Text(
                        if (autoSwitchedNotice) "Đã tự chuyển sang dịch vụ giọng nói hệ thống để nhận tiếng Việt nhanh hơn."
                        else "Đang dùng dịch vụ giọng nói hệ thống (hỗ trợ hiển thị trực tiếp khi nói).",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AnimatedVisibility(visible = listening) {
                LiveVoiceCard(
                    stage = stage,
                    rmsLevel = rmsLevel,
                    stableText = stablePartial,
                    unstableText = unstablePartial,
                    onFinish = ::finishListeningNow,
                    onCancel = ::cancelListening
                )
            }

            message?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
        }
    } else {
        Text("Thiết bị chưa có dịch vụ giọng nói. Bạn có thể gõ khoản chi.", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun LiveVoiceCard(
    stage: SpeechStage,
    rmsLevel: Float,
    stableText: String,
    unstableText: String,
    onFinish: () -> Unit,
    onCancel: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val corners = LocalFinanceAppearance.current.corners
    val pulseTransition = rememberInfiniteTransition(label = "voice-pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
        label = "pulse-alpha"
    )
    val smoothRms by animateFloatAsState(
        targetValue = rmsLevel,
        animationSpec = tween(durationMillis = 80),
        label = "rms-smooth"
    )

    Surface(
        modifier = Modifier.fillMaxWidth().testTag("live-voice-card"),
        shape = RoundedCornerShape(corners.mediumDp.dp),
        color = colors.primaryContainer.copy(alpha = 0.52f),
        border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.45f))
    ) {
        Column(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    Modifier.size(10.dp)
                        .clip(CircleShape)
                        .background(colors.primary.copy(alpha = pulseAlpha))
                )
                Text(
                    stage.statusLabel,
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onPrimaryContainer
                )
                VoiceLevelBars(level = smoothRms, active = stage == SpeechStage.SPEAKING || stage == SpeechStage.READY)
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(corners.smallDp.dp),
                color = colors.surface.copy(alpha = 0.92f)
            ) {
                val hasText = stableText.isNotEmpty() || unstableText.isNotEmpty()
                if (hasText) {
                    Text(
                        text = buildAnnotatedString {
                            if (stableText.isNotEmpty()) {
                                withStyle(SpanStyle(color = colors.onSurface, fontWeight = FontWeight.Medium)) {
                                    append(stableText)
                                }
                            }
                            if (unstableText.isNotEmpty()) {
                                if (stableText.isNotEmpty()) append(" ")
                                withStyle(SpanStyle(color = colors.onSurfaceVariant)) {
                                    append(unstableText)
                                }
                            }
                        },
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp).testTag("live-voice-transcript"),
                        style = MaterialTheme.typography.bodyLarge
                    )
                } else {
                    Text(
                        "Ví dụ: \"Cơm trưa 45 nghìn, gửi xe 10 nghìn\"",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onCancel, modifier = Modifier.testTag("speech-cancel-button")) {
                    Text("Hủy")
                }
                Button(
                    onClick = onFinish,
                    shape = CircleShape,
                    modifier = Modifier.testTag("speech-finish-button")
                ) {
                    Text("Xong")
                }
            }
        }
    }
}

@Composable
private fun VoiceLevelBars(level: Float, active: Boolean) {
    val weights = listOf(0.45f, 0.72f, 1.0f, 0.85f, 0.62f, 0.92f, 0.5f)
    val barColor = MaterialTheme.colorScheme.primary
    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.height(22.dp)
    ) {
        weights.forEachIndexed { index, factor ->
            val target = if (!active) 0.18f else (0.22f + level * factor * 0.78f).coerceIn(0.18f, 1f)
            val animated by animateFloatAsState(
                targetValue = target,
                animationSpec = tween(durationMillis = 70 + abs(index - 3) * 18),
                label = "bar-$index"
            )
            Box(
                Modifier.width(3.5.dp)
                    .height((22f * animated).dp)
                    .clip(CircleShape)
                    .background(barColor.copy(alpha = 0.55f + animated * 0.45f))
            )
        }
    }
}
