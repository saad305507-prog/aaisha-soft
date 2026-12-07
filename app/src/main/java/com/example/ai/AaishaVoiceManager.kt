package com.example.ai

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

enum class AutoListenPhase {
    OFF,
    PERMISSION_NEEDED,
    UNAVAILABLE,
    PASSIVE_WAKE,
    ACTIVE_COMMAND,
    THINKING,
    SPEAKING
}

data class VoiceAssistantUiState(
    val phase: AutoListenPhase = AutoListenPhase.OFF,
    val autoListenEnabled: Boolean = true,
    val voiceVolume: Float = 0.35f,
    val heardTranscript: String = "",
    val lastCommand: String = "",
    val lastReply: String = "",
    val errorMessage: String? = null
)

class AaishaVoiceManager(
    private val context: Context,
    @Volatile var onWakeCommandCaptured: (String) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val _state = MutableStateFlow(VoiceAssistantUiState())
    val state: StateFlow<VoiceAssistantUiState> = _state.asStateFlow()

    private var pendingStartupGreeting: String? = null
    private var startupGreetingDelivered: Boolean = false

    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady: Boolean = false
    private var activeSessionToken: Long = 0L
    private var isListeningActiveSession: Boolean = false
    private var awaitingDirectCommand: Boolean = false
    private var isPausedExternally: Boolean = false
    private var isDestroyed: Boolean = false
    private var activeFocusRequest: AudioFocusRequest? = null

    @Volatile private var webrtcLiveEnabled: Boolean = true
    @Volatile private var webrtcBargeInEnabled: Boolean = true
    @Volatile private var webrtcNoiseSuppressionEnabled: Boolean = true
    @Volatile private var webrtcStreamQuality: String = "LOW_LATENCY"

    private val restartRunnable = Runnable {
        if (!isDestroyed && !isPausedExternally && _state.value.autoListenEnabled) {
            if (_state.value.phase != AutoListenPhase.THINKING && _state.value.phase != AutoListenPhase.SPEAKING) {
                startListeningInternal()
            }
        }
    }

    private val activeWindowExpiryRunnable = Runnable {
        if (awaitingDirectCommand && _state.value.phase == AutoListenPhase.ACTIVE_COMMAND) {
            awaitingDirectCommand = false
            _state.value = _state.value.copy(phase = AutoListenPhase.PASSIVE_WAKE)
        }
    }

    init {
        initTextToSpeech()
    }

    private inline fun runOnMain(crossinline block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post { block() }
        }
    }

    private fun initTextToSpeech() {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val engine = tts ?: return@TextToSpeech
                val arabicEgypt = Locale.forLanguageTag("ar-EG")
                val res = engine.setLanguage(arabicEgypt)
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    engine.setLanguage(Locale.forLanguageTag("ar"))
                }
                engine.setSpeechRate(1.18f)
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        runOnMain {
                            abandonTtsAudioFocus()
                            if (isDestroyed) return@runOnMain
                            if (_state.value.phase == AutoListenPhase.SPEAKING) {
                                val nextPhase = if (awaitingDirectCommand) AutoListenPhase.ACTIVE_COMMAND else AutoListenPhase.PASSIVE_WAKE
                                _state.value = _state.value.copy(phase = nextPhase)
                                scheduleRestart(120L)
                            }
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        runOnMain {
                            abandonTtsAudioFocus()
                            if (isDestroyed) return@runOnMain
                            if (_state.value.phase == AutoListenPhase.SPEAKING) {
                                _state.value = _state.value.copy(
                                    phase = if (awaitingDirectCommand) AutoListenPhase.ACTIVE_COMMAND else AutoListenPhase.PASSIVE_WAKE
                                )
                                scheduleRestart(160L)
                            }
                        }
                    }
                })
                ttsReady = true
                val pending = pendingStartupGreeting
                if (!pending.isNullOrBlank() && !startupGreetingDelivered) {
                    pendingStartupGreeting = null
                    startupGreetingDelivered = true
                    runOnMain { speakGreetingNow(pending) }
                }
            }
        }
    }

    private fun requestTtsAudioFocus() {
        val am = audioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .build()
            activeFocusRequest = req
            runCatching { am.requestAudioFocus(req) }
        } else {
            @Suppress("DEPRECATION")
            runCatching { am.requestAudioFocus(null, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK) }
        }
    }

    private fun abandonTtsAudioFocus() {
        val am = audioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            activeFocusRequest?.let { req -> runCatching { am.abandonAudioFocusRequest(req) } }
            activeFocusRequest = null
        } else {
            @Suppress("DEPRECATION")
            runCatching { am.abandonAudioFocus(null) }
        }
    }

    fun queueStartupGreetingOnce(greetingText: String) {
        if (startupGreetingDelivered || isDestroyed) return
        if (ttsReady) {
            startupGreetingDelivered = true
            runOnMain { speakGreetingNow(greetingText) }
        } else {
            pendingStartupGreeting = greetingText
        }
    }

    private fun buildTtsParams(): Bundle = Bundle().apply {
        putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, _state.value.voiceVolume.coerceIn(0.0f, 1.0f))
    }

    fun setVoiceVolume(volume: Float) {
        runOnMain {
            _state.value = _state.value.copy(voiceVolume = volume.coerceIn(0.0f, 1.0f))
        }
    }

    fun applyWebRtcSettings(
        liveStreamEnabled: Boolean,
        bargeInEnabled: Boolean,
        noiseSuppressionEnabled: Boolean,
        streamQuality: String
    ) {
        webrtcLiveEnabled = liveStreamEnabled
        webrtcBargeInEnabled = bargeInEnabled
        webrtcNoiseSuppressionEnabled = noiseSuppressionEnabled
        webrtcStreamQuality = streamQuality
        runOnMain {
            val rate = when (streamQuality) {
                "LOW_LATENCY" -> 1.24f
                "HD_STREAM" -> 1.08f
                else -> 1.15f
            }
            runCatching { tts?.setSpeechRate(rate) }
            if (!liveStreamEnabled) {
                setAutoListenEnabled(false)
            }
        }
    }

    private fun speakGreetingNow(greetingText: String) {
        if (isDestroyed) return
        val engine = tts ?: return
        stopListeningInternal()
        if (_state.value.voiceVolume <= 0.02f) {
            _state.value = _state.value.copy(
                phase = if (_state.value.autoListenEnabled) AutoListenPhase.PASSIVE_WAKE else AutoListenPhase.OFF,
                lastReply = greetingText
            )
            scheduleRestart(250L)
            return
        }
        requestTtsAudioFocus()
        _state.value = _state.value.copy(phase = AutoListenPhase.SPEAKING, lastReply = greetingText)
        val uid = UUID.randomUUID().toString()
        engine.speak(greetingText, TextToSpeech.QUEUE_FLUSH, buildTtsParams(), uid)
        mainHandler.postDelayed({
            if (!isDestroyed && _state.value.phase == AutoListenPhase.SPEAKING) {
                abandonTtsAudioFocus()
                _state.value = _state.value.copy(
                    phase = if (_state.value.autoListenEnabled) AutoListenPhase.PASSIVE_WAKE else AutoListenPhase.OFF
                )
                scheduleRestart(120L)
            }
        }, 5_000L)
    }

    fun hasRecordPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    fun setAutoListenEnabled(enabled: Boolean) {
        runOnMain {
            _state.value = _state.value.copy(autoListenEnabled = enabled, errorMessage = null)
            if (!enabled) {
                awaitingDirectCommand = false
                stopListeningInternal()
                _state.value = _state.value.copy(phase = AutoListenPhase.OFF)
            } else {
                syncAndStartIfAllowed()
            }
        }
    }

    fun setExternalPause(paused: Boolean) {
        runOnMain {
            isPausedExternally = paused
            if (paused) {
                stopListeningInternal()
            } else if (_state.value.autoListenEnabled) {
                scheduleRestart(160L)
            }
        }
    }

    fun stopSpeaking() {
        runOnMain {
            runCatching { tts?.stop() }
            abandonTtsAudioFocus()
            if (_state.value.phase == AutoListenPhase.SPEAKING) {
                _state.value = _state.value.copy(
                    phase = if (awaitingDirectCommand) AutoListenPhase.ACTIVE_COMMAND else AutoListenPhase.PASSIVE_WAKE
                )
            }
        }
    }

    fun triggerManualActiveListen() {
        runOnMain {
            if (!hasRecordPermission()) {
                _state.value = _state.value.copy(phase = AutoListenPhase.PERMISSION_NEEDED)
                return@runOnMain
            }
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                _state.value = _state.value.copy(
                    phase = AutoListenPhase.UNAVAILABLE,
                    errorMessage = "محرك التعرف الصوتي غير متوفر على هذا الجهاز"
                )
                return@runOnMain
            }
            runCatching { tts?.stop() }
            abandonTtsAudioFocus()
            awaitingDirectCommand = true
            mainHandler.removeCallbacks(activeWindowExpiryRunnable)
            mainHandler.postDelayed(activeWindowExpiryRunnable, 18_000L)
            stopListeningInternal()
            _state.value = _state.value.copy(
                autoListenEnabled = true,
                phase = AutoListenPhase.ACTIVE_COMMAND,
                heardTranscript = "",
                errorMessage = null
            )
            scheduleRestart(80L)
        }
    }

    fun syncAndStartIfAllowed() {
        runOnMain {
            if (isDestroyed || isPausedExternally) return@runOnMain
            if (!_state.value.autoListenEnabled) {
                _state.value = _state.value.copy(phase = AutoListenPhase.OFF)
                return@runOnMain
            }
            if (!hasRecordPermission()) {
                _state.value = _state.value.copy(phase = AutoListenPhase.PERMISSION_NEEDED)
                return@runOnMain
            }
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                _state.value = _state.value.copy(
                    phase = AutoListenPhase.UNAVAILABLE,
                    errorMessage = "محرك التعرف الصوتي غير متوفر على هذا الجهاز"
                )
                return@runOnMain
            }
            if (_state.value.phase != AutoListenPhase.THINKING && _state.value.phase != AutoListenPhase.SPEAKING) {
                startListeningInternal()
            }
        }
    }

    fun markThinking(command: String) {
        runOnMain {
            awaitingDirectCommand = false
            mainHandler.removeCallbacks(activeWindowExpiryRunnable)
            stopListeningInternal()
            _state.value = _state.value.copy(
                phase = AutoListenPhase.THINKING,
                lastCommand = command,
                errorMessage = null
            )
        }
    }

    fun speakInstantReply(replyText: String, keepCommandWindowOpen: Boolean = false) {
        runOnMain {
            awaitingDirectCommand = keepCommandWindowOpen
            mainHandler.removeCallbacks(activeWindowExpiryRunnable)
            if (keepCommandWindowOpen) {
                mainHandler.postDelayed(activeWindowExpiryRunnable, 14_000L)
            }
            stopListeningInternal()
            _state.value = _state.value.copy(
                phase = AutoListenPhase.SPEAKING,
                lastReply = replyText,
                errorMessage = null
            )

            val engine = tts
            if (ttsReady && engine != null && _state.value.voiceVolume > 0.02f) {
                requestTtsAudioFocus()
                val uid = UUID.randomUUID().toString()
                engine.speak(replyText, TextToSpeech.QUEUE_FLUSH, buildTtsParams(), uid)
                mainHandler.postDelayed({
                    if (!isDestroyed && _state.value.phase == AutoListenPhase.SPEAKING) {
                        abandonTtsAudioFocus()
                        _state.value = _state.value.copy(
                            phase = if (awaitingDirectCommand) AutoListenPhase.ACTIVE_COMMAND else AutoListenPhase.PASSIVE_WAKE
                        )
                        scheduleRestart(120L)
                    }
                }, 6_500L)
            } else {
                mainHandler.postDelayed({
                    if (!isDestroyed) {
                        _state.value = _state.value.copy(
                            phase = if (awaitingDirectCommand) AutoListenPhase.ACTIVE_COMMAND else AutoListenPhase.PASSIVE_WAKE
                        )
                        scheduleRestart(120L)
                    }
                }, 900L)
            }
        }
    }

    fun reportError(message: String) {
        runOnMain {
            awaitingDirectCommand = false
            _state.value = _state.value.copy(
                phase = if (_state.value.autoListenEnabled) AutoListenPhase.PASSIVE_WAKE else AutoListenPhase.OFF,
                errorMessage = message
            )
            scheduleRestart(500L)
        }
    }

    private fun startListeningInternal() {
        runOnMain {
            if (isDestroyed || isPausedExternally || !_state.value.autoListenEnabled) return@runOnMain
            if (!hasRecordPermission() || !SpeechRecognizer.isRecognitionAvailable(context)) return@runOnMain
            if (isListeningActiveSession) return@runOnMain
            if (_state.value.phase == AutoListenPhase.THINKING || _state.value.phase == AutoListenPhase.SPEAKING) return@runOnMain

            try {
                val sessionId = ++activeSessionToken
                if (speechRecognizer == null) {
                    speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context.applicationContext).apply {
                        setRecognitionListener(createListener(sessionIdProvider = { activeSessionToken }))
                    }
                }
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-EG")
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "ar")
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
                    putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
                    // Reduce or mute listening start/end chime beep where supported by speech engine
                    putExtra("android.speech.extra.MUTE_AUDIO", true)
                    if (webrtcNoiseSuppressionEnabled) {
                        putExtra("android.speech.extra.PREFER_OFFLINE", false)
                    }
                    val silenceTargetMs = when (webrtcStreamQuality) {
                        "LOW_LATENCY" -> 580L
                        "HD_STREAM" -> 950L
                        else -> 780L
                    }
                    if (awaitingDirectCommand) {
                        putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 220L)
                        putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, silenceTargetMs)
                        putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, silenceTargetMs - 140L)
                    } else {
                        putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 750L)
                        putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, silenceTargetMs + 320L)
                        putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, silenceTargetMs + 120L)
                    }
                }
                isListeningActiveSession = true
                _state.value = _state.value.copy(
                    phase = if (awaitingDirectCommand) AutoListenPhase.ACTIVE_COMMAND else AutoListenPhase.PASSIVE_WAKE,
                    errorMessage = null
                )
                speechRecognizer?.startListening(intent)
                Log.d(TAG, "Listening session #$sessionId started (awaitingDirect=$awaitingDirectCommand)")
            } catch (e: Exception) {
                Log.w(TAG, "Failed to start continuous listener", e)
                isListeningActiveSession = false
                recreateRecognizerNow()
                scheduleRestart(500L)
            }
        }
    }

    private fun stopListeningInternal() {
        mainHandler.removeCallbacks(restartRunnable)
        runOnMain {
            activeSessionToken++
            isListeningActiveSession = false
            try {
                speechRecognizer?.cancel()
            } catch (_: Exception) {
            }
        }
    }

    private fun scheduleRestart(delayMs: Long) {
        mainHandler.removeCallbacks(restartRunnable)
        if (!isDestroyed && !isPausedExternally && _state.value.autoListenEnabled) {
            mainHandler.postDelayed(restartRunnable, delayMs)
        }
    }

    private fun createListener(sessionIdProvider: () -> Long): RecognitionListener = object : RecognitionListener {
        private var boundToken = sessionIdProvider()

        override fun onReadyForSpeech(params: Bundle?) {
            boundToken = sessionIdProvider()
        }

        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {
            if (boundToken != activeSessionToken) return
            isListeningActiveSession = false
        }

        override fun onError(error: Int) {
            if (boundToken != activeSessionToken) return
            isListeningActiveSession = false
            if (isDestroyed || isPausedExternally || !_state.value.autoListenEnabled) return
            if (_state.value.phase == AutoListenPhase.THINKING || _state.value.phase == AutoListenPhase.SPEAKING) return

            when (error) {
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                    _state.value = _state.value.copy(
                        phase = AutoListenPhase.PERMISSION_NEEDED,
                        errorMessage = "يرجى منح إذن الميكروفون للاستماع الصوتي"
                    )
                }
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY,
                SpeechRecognizer.ERROR_CLIENT,
                SpeechRecognizer.ERROR_AUDIO -> {
                    recreateRecognizerNow()
                    scheduleRestart(350L)
                }
                SpeechRecognizer.ERROR_NETWORK,
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> {
                    _state.value = _state.value.copy(errorMessage = "الشبكة بطيئة، جاري إعادة الاستماع تلقائياً...")
                    scheduleRestart(600L)
                }
                SpeechRecognizer.ERROR_NO_MATCH,
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                    scheduleRestart(if (awaitingDirectCommand) 100L else 480L)
                }
                else -> {
                    scheduleRestart(400L)
                }
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            if (boundToken != activeSessionToken) return
            val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION) ?: return
            val top = matches.firstOrNull()?.trim().orEmpty()
            if (top.isBlank()) return
            // IMPORTANT: Only display live heard transcript; NEVER interrupt mid-sentence during partial results.
            _state.value = _state.value.copy(heardTranscript = top)
        }

        override fun onResults(results: Bundle?) {
            if (boundToken != activeSessionToken) return
            isListeningActiveSession = false
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION) ?: emptyList()
            if (matches.isEmpty()) {
                scheduleRestart(250L)
                return
            }
            val best = matches.firstOrNull { it.isNotBlank() }.orEmpty().trim()

            if (best.isBlank()) {
                scheduleRestart(250L)
                return
            }
            _state.value = _state.value.copy(heardTranscript = best, errorMessage = null)
            handleFinalTranscript(best)
        }

        override fun onEvent(eventType: Int, params: Bundle?) {}
    }

    private fun handleFinalTranscript(rawText: String) {
        val parsed = parseWakeAndCommand(rawText)
        if (parsed != null && parsed.second.isBlank() && !awaitingDirectCommand) {
            speakInstantReply("نعم", keepCommandWindowOpen = true)
            return
        }
        val cleanCommand = (parsed?.second?.ifBlank { rawText } ?: rawText).trim()
        if (cleanCommand.length >= 2) {
            markThinking(cleanCommand)
            onWakeCommandCaptured(cleanCommand)
        } else {
            scheduleRestart(250L)
        }
    }

    private fun recreateRecognizerNow() {
        runOnMain {
            isListeningActiveSession = false
            try {
                speechRecognizer?.destroy()
            } catch (_: Exception) {
            }
            speechRecognizer = null
        }
    }

    fun release() {
        isDestroyed = true
        mainHandler.removeCallbacksAndMessages(null)
        abandonTtsAudioFocus()
        try {
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        }
        speechRecognizer = null
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
    }

    companion object {
        private const val TAG = "AaishaVoiceMgr"

        private val WAKE_PREFIXES = listOf(
            "اهلا يا عائشة سوفت",
            "اهلا عائشة سوفت",
            "يا عائشة سوفت",
            "عائشة سوفت",
            "اهلا يا عائشة",
            "اهلا عائشة",
            "هي عائشة",
            "يا عائشة",
            "يا عايشة",
            "يا عائشه",
            "يا عايشه",
            "يا عيشة",
            "يا عيشه",
            "يا ايشة",
            "عائشة",
            "عائشه",
            "عايشة",
            "عايشه",
            "عائش",
            "عيشة",
            "عيشه",
            "أيشة",
            "ايشة",
            "ايشه",
            "عائشتي",
            "aaisha",
            "aisha",
            "aysha",
            "ayesha"
        )

        private fun normalizeArabic(input: String): String {
            return input
                .replace(Regex("[\\u064B-\\u065F\\u0670]"), "")
                .replace('أ', 'ا')
                .replace('إ', 'ا')
                .replace('آ', 'ا')
                .replace('ى', 'ي')
                .replace('ة', 'ه')
                .replace(Regex("[،,.؟?!:]"), " ")
                .lowercase(Locale.ROOT)
                .trim()
        }

        fun parseWakeAndCommand(raw: String): Pair<Boolean, String>? {
            val normRaw = normalizeArabic(raw)
            if (normRaw.isBlank()) return null
            val rawWords = raw.trim().split(Regex("\\s+"))
            val normWords = normRaw.split(Regex("\\s+"))

            for (phrase in WAKE_PREFIXES) {
                val normPhrase = normalizeArabic(phrase)
                val phraseWords = normPhrase.split(Regex("\\s+"))
                val idx = findSubsequenceIndex(normWords, phraseWords)
                if (idx >= 0) {
                    val afterIndex = idx + phraseWords.size
                    val remaining = if (afterIndex < rawWords.size) {
                        rawWords.drop(afterIndex).joinToString(" ").trim(' ', '،', ',', '.', '؟', '!')
                    } else {
                        ""
                    }
                    return true to remaining
                }
            }
            // Fuzzy prefix check for joined words like "وعائشة" or "عائشتنا"
            for (i in normWords.indices) {
                val w = normWords[i].trimStart('و', 'ف', 'ب', 'ل')
                if (w.startsWith("عايشه") || w.startsWith("عائش") || w == "عيشه") {
                    val remaining = rawWords.drop(i + 1).joinToString(" ").trim(' ', '،', ',', '.', '؟', '!')
                    return true to remaining
                }
            }
            return null
        }

        private fun findSubsequenceIndex(haystack: List<String>, needle: List<String>): Int {
            if (needle.isEmpty() || needle.size > haystack.size) return -1
            for (i in 0..(haystack.size - needle.size)) {
                var match = true
                for (j in needle.indices) {
                    if (haystack[i + j] != needle[j]) {
                        match = false
                        break
                    }
                }
                if (match) return i
            }
            return -1
        }
    }
}
