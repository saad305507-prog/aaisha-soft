package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ai.AutoListenPhase
import com.example.ai.VoiceAssistantUiState
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueDark
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AaishaVoiceAssistantDialog(
    voiceState: VoiceAssistantUiState,
    onTriggerListenNow: () -> Unit,
    onStopSpeaking: () -> Unit,
    onSubmitTextCommand: (String) -> Unit,
    onToggleAutoListen: (Boolean) -> Unit,
    onChangeVoiceVolume: (Float) -> Unit,
    onRequestMicPermission: () -> Unit,
    onDismiss: () -> Unit
) {
    var typedCommand by remember { mutableStateOf("") }

    val phaseText = when (voiceState.phase) {
        AutoListenPhase.ACTIVE_COMMAND -> "أستمع لأمرك الآن مباشرة..."
        AutoListenPhase.THINKING -> "جاري المعالجة وتنفيذ الأمر..."
        AutoListenPhase.SPEAKING -> "يرد صوتياً الآن..."
        AutoListenPhase.PASSIVE_WAKE -> "نشط دائماً • تحدث بأمرك مباشرة بدون نطق الاسم"
        AutoListenPhase.PERMISSION_NEEDED -> "مطلوب إذن الميكروفون للاستماع"
        AutoListenPhase.UNAVAILABLE -> "التعرف الصوتي غير مدعوم على هذا الجهاز"
        AutoListenPhase.OFF -> "الاستماع التلقائي متوقف حالياً"
    }

    val phaseColor = when (voiceState.phase) {
        AutoListenPhase.ACTIVE_COMMAND -> EmeraldDark
        AutoListenPhase.THINKING -> AmberGold
        AutoListenPhase.SPEAKING -> RoyalBlue
        AutoListenPhase.PASSIVE_WAKE -> EmeraldDark
        AutoListenPhase.PERMISSION_NEEDED, AutoListenPhase.UNAVAILABLE -> CrimsonAlert
        AutoListenPhase.OFF -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val quickPrompts = listOf(
        "ملخص اليوم",
        "كم إجمالي المبيعات؟",
        "كم رصيد الخزينة؟",
        "ما هي الأصناف المنخفضة؟",
        "افتح نقطة البيع",
        "افتح المخازن",
        "افتح التطبيق الفرعي"
    )

    val volumePresets = listOf(
        0.0f to "صامت",
        0.35f to "هادئ (افتراضي)",
        0.65f to "متوسط",
        1.0f to "عالي"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 20.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // Header Gradient
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.horizontalGradient(listOf(RoyalBlue, RoyalBlueDark)))
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Filled.RecordVoiceOver,
                            contentDescription = null,
                            tint = AmberGold,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "المساعد الصوتي السريع — عائشة",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Text(
                                text = "يعمل بالفتح وحتى عند إغلاق التطبيق بصوت هادئ",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("voice_dialog_close_button")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "إغلاق المساعد الصوتي", tint = Color.White)
                    }
                }

                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Status Badge
                    Surface(
                        color = phaseColor.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, phaseColor.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = phaseColor)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = phaseText,
                                color = phaseColor,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Primary Mic & Stop Controls (Wide & Well-padded)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (voiceState.phase == AutoListenPhase.PERMISSION_NEEDED) {
                                    onRequestMicPermission()
                                } else {
                                    onTriggerListenNow()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 54.dp)
                                .testTag("voice_dialog_mic_button")
                        ) {
                            Icon(Icons.Filled.Mic, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (voiceState.phase == AutoListenPhase.PERMISSION_NEEDED) {
                                    "تفعيل إذن الميكروفون"
                                } else {
                                    "تحدث مع عائشة الآن"
                                },
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        if (voiceState.phase == AutoListenPhase.SPEAKING) {
                            OutlinedButton(
                                onClick = onStopSpeaking,
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .heightIn(min = 54.dp)
                                    .testTag("voice_dialog_stop_speaking_button")
                            ) {
                                Icon(Icons.Filled.StopCircle, contentDescription = "إيقاف الصوت", tint = CrimsonAlert)
                                Spacer(Modifier.width(4.dp))
                                Text("إيقاف", color = CrimsonAlert, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Heard transcript & Instant reply output
                    if (voiceState.heardTranscript.isNotBlank() || voiceState.lastCommand.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "الأمر المسموع:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = voiceState.lastCommand.ifBlank { voiceState.heardTranscript },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    if (voiceState.lastReply.isNotBlank()) {
                        Surface(
                            color = RoyalBlue.copy(alpha = 0.10f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.30f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "رد عائشة الفوري:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RoyalBlue,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = voiceState.lastReply,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.testTag("voice_dialog_last_reply")
                                )
                            }
                        }
                    }

                    if (!voiceState.errorMessage.isNullOrBlank()) {
                        Surface(
                            color = CrimsonAlert.copy(alpha = 0.10f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = voiceState.errorMessage,
                                color = CrimsonAlert,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    HorizontalDivider()

                    // Quiet Voice Volume Presets
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (voiceState.voiceVolume <= 0.02f) {
                                Icons.AutoMirrored.Filled.VolumeOff
                            } else {
                                Icons.AutoMirrored.Filled.VolumeUp
                            },
                            contentDescription = null,
                            tint = RoyalBlue
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "مستوى صوت نطق التطبيق:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        volumePresets.forEach { (level, label) ->
                            FilterChip(
                                selected = abs(voiceState.voiceVolume - level) < 0.08f,
                                onClick = { onChangeVoiceVolume(level) },
                                label = { Text(label) }
                            )
                        }
                    }

                    // Background Continuous Execution Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "تنفيذ الأوامر حتى عند إغلاق التطبيق",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "استماع هادئ في الخلفية وتنفيذ فوري للأوامر",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = voiceState.autoListenEnabled,
                            onCheckedChange = onToggleAutoListen,
                            modifier = Modifier.testTag("voice_dialog_auto_listen_switch")
                        )
                    }

                    HorizontalDivider()

                    // Quick 1-Tap Prompts
                    Text(
                        text = "أوامر واستفسارات فورية (ضغطة واحدة):",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickPrompts.forEach { prompt ->
                            FilterChip(
                                selected = false,
                                onClick = { onSubmitTextCommand(prompt) },
                                label = { Text(prompt) }
                            )
                        }
                    }

                    // Direct Text Input + Wide Send Button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = typedCommand,
                            onValueChange = { typedCommand = it },
                            label = { Text("اكتب سؤالك أو أمرك هنا...") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("voice_dialog_text_input")
                        )
                        Button(
                            onClick = {
                                val clean = typedCommand.trim()
                                if (clean.isNotEmpty()) {
                                    onSubmitTextCommand(clean)
                                    typedCommand = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                            modifier = Modifier
                                .heightIn(min = 54.dp)
                                .testTag("voice_dialog_send_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "إرسال الأمر")
                            Spacer(Modifier.width(6.dp))
                            Text("تنفيذ", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
