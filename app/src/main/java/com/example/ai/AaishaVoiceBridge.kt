package com.example.ai

import android.content.Context
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

data class NotificationOperationPayload(
    val actionType: String,
    val title: String,
    val detail: String,
    val refId: String,
    val targetScreen: String
)

/**
 * Shared singleton bridge uniting foreground UI, background microphone service,
 * startup TTS greeting, voice-driven screen/app commands, and notification operation routing.
 */
object AaishaVoiceBridge {
    const val STARTUP_GREETING = "أهلاً وسهلاً بك يا غالي، لا تنسَ الصلاة على النبي"

    @Volatile
    private var managerInstance: AaishaVoiceManager? = null

    private val _isUiAttached = MutableStateFlow(false)
    val isUiAttached = _isUiAttached.asStateFlow()

    private val _pendingNavScreen = MutableStateFlow<String?>(null)
    val pendingNavScreen = _pendingNavScreen.asStateFlow()

    private val _pendingNotificationAction = MutableStateFlow<NotificationOperationPayload?>(null)
    val pendingNotificationAction = _pendingNotificationAction.asStateFlow()

    private val _foregroundCommandEvents = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val foregroundCommandEvents = _foregroundCommandEvents.asSharedFlow()

    private val _backgroundFallbackCommands = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val backgroundFallbackCommands = _backgroundFallbackCommands.asSharedFlow()

    private val _closeAppEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val closeAppEvents = _closeAppEvents.asSharedFlow()

    fun obtainManager(context: Context): AaishaVoiceManager {
        val existing = managerInstance
        if (existing != null) return existing
        return synchronized(this) {
            managerInstance ?: AaishaVoiceManager(context.applicationContext) { capturedCommand ->
                if (_isUiAttached.value) {
                    _foregroundCommandEvents.tryEmit(capturedCommand)
                } else {
                    _backgroundFallbackCommands.tryEmit(capturedCommand)
                }
            }.also { managerInstance = it }
        }
    }

    fun setUiAttached(attached: Boolean) {
        _isUiAttached.value = attached
    }

    fun resumeBackgroundServiceListening(context: Context, keepListening: Boolean) {
        _isUiAttached.value = false
        val mgr = obtainManager(context.applicationContext)
        if (keepListening) {
            mgr.setExternalPause(false)
            mgr.setAutoListenEnabled(true)
            mgr.syncAndStartIfAllowed()
            AaishaBackgroundVoiceService.startFromForeground(context.applicationContext)
        }
    }

    fun postPendingNavScreen(screenRoute: String?) {
        if (!screenRoute.isNullOrBlank() && screenRoute != "none") {
            _pendingNavScreen.value = screenRoute
        }
    }

    fun consumePendingNavScreen() {
        _pendingNavScreen.value = null
    }

    fun postNotificationAction(payload: NotificationOperationPayload) {
        _pendingNotificationAction.value = payload
    }

    fun consumeNotificationAction() {
        _pendingNotificationAction.value = null
    }

    fun requestCloseApp() {
        _closeAppEvents.tryEmit(Unit)
    }

    fun triggerStartupGreeting(context: Context) {
        obtainManager(context).queueStartupGreetingOnce(STARTUP_GREETING)
    }
}
