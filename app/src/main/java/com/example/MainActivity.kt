package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.AaishaBackgroundVoiceService
import com.example.ai.AaishaVoiceBridge
import com.example.ai.NotificationOperationPayload
import com.example.ai.configureAppCheck
import com.example.data.local.AppUiAppearance
import com.example.data.local.AppUiPreferences
import com.example.ui.AaishaAppRoot
import com.example.ui.components.AaishaStockAlertNotifier
import com.example.ui.theme.AaishaSoftTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        handleIncomingVoiceIntent(intent)
        AaishaVoiceBridge.triggerStartupGreeting(applicationContext)
        enableEdgeToEdge()
        setContent {
            val uiPrefs = remember { AppUiPreferences(applicationContext) }
            val appearance by uiPrefs.appearance.collectAsStateWithLifecycle(initialValue = AppUiAppearance())

            LaunchedEffect(Unit) {
                AaishaVoiceBridge.closeAppEvents.collect {
                    finishAndRemoveTask()
                }
            }

            AaishaSoftTheme(appearance = appearance) {
                AaishaAppRoot()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingVoiceIntent(intent)
    }

    private fun handleIncomingVoiceIntent(intent: Intent?) {
        val voiceTarget = intent?.getStringExtra(AaishaBackgroundVoiceService.EXTRA_TARGET_SCREEN)
        if (!voiceTarget.isNullOrBlank()) {
            AaishaVoiceBridge.postPendingNavScreen(voiceTarget)
        }
        val notifAction = intent?.getStringExtra(AaishaStockAlertNotifier.EXTRA_NOTIF_ACTION_TYPE)
        if (!notifAction.isNullOrBlank()) {
            val notifTarget = intent.getStringExtra(AaishaStockAlertNotifier.EXTRA_NOTIF_TARGET_SCREEN).orEmpty()
            AaishaVoiceBridge.postNotificationAction(
                NotificationOperationPayload(
                    actionType = notifAction,
                    title = intent.getStringExtra(AaishaStockAlertNotifier.EXTRA_NOTIF_TITLE).orEmpty(),
                    detail = intent.getStringExtra(AaishaStockAlertNotifier.EXTRA_NOTIF_DETAIL).orEmpty(),
                    refId = intent.getStringExtra(AaishaStockAlertNotifier.EXTRA_NOTIF_REF_ID).orEmpty(),
                    targetScreen = notifTarget.ifBlank { "sub_app" }
                )
            )
            if (notifTarget.isNotBlank()) {
                AaishaVoiceBridge.postPendingNavScreen(notifTarget)
            }
        }
    }

    override fun onDestroy() {
        val manager = AaishaVoiceBridge.obtainManager(applicationContext)
        AaishaVoiceBridge.resumeBackgroundServiceListening(
            context = applicationContext,
            keepListening = manager.state.value.autoListenEnabled
        )
        super.onDestroy()
    }
}
