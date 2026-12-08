package com.example.subapp

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var sellerViewModel: SellerViewModel? = null

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        SellerUpdateNotifier.ensureChannels(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !SellerUpdateNotifier.hasNotificationPermission(this)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        tts = TextToSpeech(this, this)
        val viewModel = SellerViewModel(application)
        sellerViewModel = viewModel
        viewModel.handleNotificationIntent(intent)

        lifecycleScope.launch {
            viewModel.speakEvents.collect { (text, repeatCount) ->
                if (ttsReady) {
                    repeat(repeatCount.coerceIn(1, 3)) { idx ->
                        tts?.speak(
                            text,
                            if (idx == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD,
                            null,
                            "seller_alert_$idx"
                        )
                        delay(250L)
                    }
                }
            }
        }

        lifecycleScope.launch {
            viewModel.closeAppEvents.collect {
                finishAndRemoveTask()
            }
        }

        val scheme = lightColorScheme(
            primary = Color(0xFF1D4ED8),
            secondary = Color(0xFF047857),
            tertiary = Color(0xFFD97706)
        )

        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MaterialTheme(colorScheme = scheme) {
                    SellerSubAppRoot(viewModel = viewModel)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        sellerViewModel?.handleNotificationIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        sellerViewModel?.onResumeAfterExternalAction()
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val arResult = tts?.setLanguage(Locale.forLanguageTag("ar"))
            ttsReady = arResult != TextToSpeech.LANG_MISSING_DATA && arResult != TextToSpeech.LANG_NOT_SUPPORTED
        }
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
