package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.AutoListenPhase
import com.example.ai.VoiceAssistantUiState
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.RoyalBlue

@Composable
fun AaishaVoiceStatusBar(
    voiceState: VoiceAssistantUiState,
    onOpenAssistantDialog: () -> Unit,
    onQuickSpeakClick: () -> Unit,
    onRequestMicPermissionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = when (voiceState.phase) {
            AutoListenPhase.ACTIVE_COMMAND -> EmeraldDark.copy(alpha = 0.16f)
            AutoListenPhase.THINKING -> AmberGold.copy(alpha = 0.20f)
            AutoListenPhase.SPEAKING -> RoyalBlue.copy(alpha = 0.16f)
            AutoListenPhase.PASSIVE_WAKE -> RoyalBlue.copy(alpha = 0.10f)
            AutoListenPhase.PERMISSION_NEEDED -> CrimsonAlert.copy(alpha = 0.12f)
            AutoListenPhase.UNAVAILABLE, AutoListenPhase.OFF -> MaterialTheme.colorScheme.surfaceVariant
        },
        label = "voice_bar_bg"
    )

    val accent = when (voiceState.phase) {
        AutoListenPhase.ACTIVE_COMMAND -> EmeraldDark
        AutoListenPhase.THINKING -> AmberGold
        AutoListenPhase.SPEAKING -> RoyalBlue
        AutoListenPhase.PASSIVE_WAKE -> RoyalBlue
        AutoListenPhase.PERMISSION_NEEDED -> CrimsonAlert
        AutoListenPhase.UNAVAILABLE, AutoListenPhase.OFF -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val statusLabel = when (voiceState.phase) {
        AutoListenPhase.OFF -> "الاستماع التلقائي متوقف — اضغط لفتح المساعد «عائشة»"
        AutoListenPhase.PERMISSION_NEEDED -> "انقر هنا لتفعيل الميكروفون والنداء التلقائي «يا عائشة»"
        AutoListenPhase.UNAVAILABLE -> "اكتب طلبك للمساعد «عائشة» للرد والتنفيذ الفوري"
        AutoListenPhase.PASSIVE_WAKE -> "عائشة تستمع تلقائياً — قل «عائشة» متبوعاً بطلبك"
        AutoListenPhase.ACTIVE_COMMAND -> "عائشة معك الآن! تحدث بطلبك للتنفيذ الفوري..."
        AutoListenPhase.THINKING -> "عائشة تفكر وتنفذ طلبك..."
        AutoListenPhase.SPEAKING -> voiceState.lastReply.ifBlank { "عائشة ترد عليك..." }
    }

    Surface(
        onClick = {
            if (voiceState.phase == AutoListenPhase.PERMISSION_NEEDED) {
                onRequestMicPermissionClick()
            } else {
                onOpenAssistantDialog()
            }
        },
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .testTag("aaisha_voice_status_bar"),
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (voiceState.phase) {
                    AutoListenPhase.THINKING -> CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = accent
                    )
                    AutoListenPhase.ACTIVE_COMMAND -> Icon(
                        imageVector = Icons.Filled.GraphicEq,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                    AutoListenPhase.SPEAKING -> Icon(
                        imageVector = Icons.Filled.RecordVoiceOver,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                    AutoListenPhase.PASSIVE_WAKE -> Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                    else -> Icon(
                        imageVector = Icons.Filled.MicOff,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (voiceState.lastReply.isNotBlank() && voiceState.phase != AutoListenPhase.SPEAKING) {
                        Text(
                            text = "آخر رد: ${voiceState.lastReply}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(Modifier.width(8.dp))
            Button(
                onClick = {
                    if (voiceState.phase == AutoListenPhase.PERMISSION_NEEDED) {
                        onRequestMicPermissionClick()
                    } else {
                        onQuickSpeakClick()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = accent),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("aaisha_voice_quick_trigger_button")
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = "تحدث مع عائشة", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("نداء", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun AaishaVoiceAssistantDialog(
    voiceState: VoiceAssistantUiState,
    onDismiss: () -> Unit,
    onToggleAutoListen: (Boolean) -> Unit,
    onTriggerListenNow: () -> Unit,
    onRequestMicPermission: () -> Unit,
    onSubmitTextCommand: (String) -> Unit
) {
    var textCommand by remember { mutableStateOf("") }
    val samplePrompts = listOf(
        "افتحي نقطة البيع",
        "كم إجمالي المبيعات؟",
        "كم رصيد الخزينة؟",
        "سجلي مصروف كهرباء 350 جنيه",
        "افتحي شاشة الموظفين"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = RoyalBlue,
                modifier = Modifier.size(34.dp)
            )
        },
        title = {
            Text("المساعد الذكي الفوري «عائشة»", fontWeight = FontWeight.ExtraBold)
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = RoyalBlue.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("الاستماع التلقائي لنداء «عائشة»", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = "انده «عائشة» في أي وقت لترد عليك وتنفذ طلبك فوراً",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = voiceState.autoListenEnabled,
                            onCheckedChange = onToggleAutoListen,
                            modifier = Modifier.testTag("voice_assistant_auto_listen_switch")
                        )
                    }
                }

                if (voiceState.phase == AutoListenPhase.PERMISSION_NEEDED) {
                    OutlinedButton(
                        onClick = onRequestMicPermission,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Mic, contentDescription = null, tint = CrimsonAlert)
                        Spacer(Modifier.width(6.dp))
                        Text("السماح بصلاحية الميكروفون للاستماع التلقائي", color = CrimsonAlert)
                    }
                }

                if (voiceState.heardTranscript.isNotBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "ما تم سماعه: «${voiceState.heardTranscript}»",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                if (voiceState.lastReply.isNotBlank()) {
                    Surface(
                        color = EmeraldDark.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "رد عائشة: ${voiceState.lastReply}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldDark,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                if (!voiceState.errorMessage.isNullOrBlank()) {
                    Text(
                        text = voiceState.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = CrimsonAlert
                    )
                }

                Text("أوامر سريعة للتجربة:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    samplePrompts.forEach { sample ->
                        AssistChip(
                            onClick = { onSubmitTextCommand(sample) },
                            label = { Text(sample, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                OutlinedTextField(
                    value = textCommand,
                    onValueChange = { textCommand = it },
                    label = { Text("أو اكتب طلبك لـ عائشة الآن") },
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                if (textCommand.isNotBlank()) {
                                    onSubmitTextCommand(textCommand.trim())
                                    textCommand = ""
                                }
                            },
                            modifier = Modifier.testTag("voice_assistant_send_text_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "إرسال", tint = RoyalBlue)
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("voice_assistant_text_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (voiceState.phase == AutoListenPhase.PERMISSION_NEEDED) {
                        onRequestMicPermission()
                    } else {
                        onTriggerListenNow()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                modifier = Modifier.testTag("voice_assistant_listen_now_button")
            ) {
                Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("تحدث مع عائشة الآن")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إغلاق")
            }
        }
    )
}
