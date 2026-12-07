package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.MarkChatUnread
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ai.NotificationOperationPayload
import com.example.data.local.SubAppSyncLog
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.RoyalBlue

@Composable
fun NotificationOperationDialog(
    payload: NotificationOperationPayload,
    onOpenSystem: (String) -> Unit,
    onOpenMessageCenter: () -> Unit,
    onOpenSentReceivedReport: () -> Unit,
    onQuickVoiceReply: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var quickReply by remember { mutableStateOf("") }

    val badgeColor = when (payload.actionType) {
        "sale" -> EmeraldDark
        "purchase", "return" -> RoyalBlue
        "safe" -> AmberGold
        "low_stock" -> CrimsonAlert
        else -> RoyalBlue
    }
    val actionTitle = when (payload.actionType) {
        "sale" -> "عملية بيع واردة من البائع"
        "purchase" -> "عملية مشتريات من الفرعي"
        "return" -> "عملية مرتجع من الفرعي"
        "safe" -> "حركة خزنة / تحصيل فرعي"
        "message" -> "رسالة فورية من البائع"
        "pair" -> "ربط جهاز فرعي جديد"
        "low_stock" -> "تنبيه نواقص المخزون"
        else -> "إشعار عملية النظام"
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .widthIn(max = 520.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = badgeColor)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = actionTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = badgeColor
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "إغلاق")
                    }
                }

                Surface(
                    color = badgeColor.copy(alpha = 0.09f),
                    border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (payload.title.isNotBlank()) {
                            Text(payload.title, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.bodyMedium)
                        }
                        Text(payload.detail.ifBlank { "تم تنفيذ العملية وتحديث السجلات تلقائياً." }, style = MaterialTheme.typography.bodySmall)
                        if (payload.refId.isNotBlank()) {
                            Text("رقم المرجع: #${payload.refId}", style = MaterialTheme.typography.labelSmall, color = badgeColor, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Text(
                    text = "الخيارات المطلوبة لهذه العملية:",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )

                when (payload.actionType) {
                    "sale" -> {
                        Button(
                            onClick = { onDismiss(); onOpenSystem("pos") },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Filled.PointOfSale, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("فتح نقطة البيع ومراجعة الفواتير", fontWeight = FontWeight.Bold)
                        }
                    }
                    "purchase" -> {
                        Button(
                            onClick = { onDismiss(); onOpenSystem("purchases") },
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Filled.ShoppingBag, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("فتح شاشة المشتريات والفواتير", fontWeight = FontWeight.Bold)
                        }
                    }
                    "return" -> {
                        Button(
                            onClick = { onDismiss(); onOpenSystem("returns") },
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Filled.Inventory2, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("فتح شاشة المرتجعات والمخزن", fontWeight = FontWeight.Bold)
                        }
                    }
                    "safe" -> {
                        Button(
                            onClick = { onDismiss(); onOpenSystem("treasury") },
                            colors = ButtonDefaults.buttonColors(containerColor = AmberGold),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("فتح الخزنة والمالية لمراجعة الرصيد", fontWeight = FontWeight.Bold)
                        }
                    }
                    "low_stock" -> {
                        Button(
                            onClick = { onDismiss(); onOpenSystem("inventory") },
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonAlert),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Filled.Inventory2, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("عرض نواقص المخزون وطلب التوريد", fontWeight = FontWeight.Bold)
                        }
                    }
                    "message" -> {
                        OutlinedTextField(
                            value = quickReply,
                            onValueChange = { quickReply = it },
                            label = { Text("رد سريع وبث صوتي (×3) للبائع") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                if (quickReply.isNotBlank()) {
                                    onQuickVoiceReply(quickReply.trim())
                                    onDismiss()
                                }
                            },
                            enabled = quickReply.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = AmberGold),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Filled.VolumeUp, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("إرسال رد صوتي فوري للفرعي", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { onDismiss(); onOpenSentReceivedReport() },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.Assessment, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("تقرير الصادر/الوارد", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = { onDismiss(); onOpenMessageCenter() },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.MarkChatUnread, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("مركز الرسائل", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
fun MessageCenterDialog(
    syncLogs: List<SubAppSyncLog>,
    loudAlertBanner: String,
    lowStockCount: Int,
    onSendVoiceBroadcast3x: (String) -> Unit,
    onToggleChecked: (String, Boolean) -> Unit,
    onOpenSentReceivedReport: () -> Unit,
    onOpenSubAppSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    var messageInput by remember { mutableStateOf("") }
    var filterTab by remember { mutableStateOf("messages") } // messages | all

    val displayedLogs = remember(syncLogs, filterTab) {
        if (filterTab == "messages") {
            syncLogs.filter {
                it.detail.contains("رسالة") ||
                    it.detail.contains("صوت") ||
                    it.detail.contains("ربط") ||
                    it.dataScope == "تقارير" ||
                    it.dataScope == "الربط"
            }.ifEmpty { syncLogs }
        } else {
            syncLogs
        }
    }
    val receivedCount = remember(syncLogs) { syncLogs.count { it.direction == "received" } }
    val sentCount = remember(syncLogs) { syncLogs.count { it.direction == "sent" } }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
                .widthIn(max = 580.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.MarkChatUnread, contentDescription = null, tint = RoyalBlue)
                        Spacer(Modifier.width(8.dp))
                        Text("مركز الرسائل والتنبيهات المجمّع", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "إغلاق")
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    SummaryChipBox("مستلم", "$receivedCount", EmeraldDark, Modifier.weight(1f))
                    SummaryChipBox("صادر", "$sentCount", RoyalBlue, Modifier.weight(1f))
                    SummaryChipBox("نواقص", "$lowStockCount", if (lowStockCount > 0) CrimsonAlert else EmeraldDark, Modifier.weight(1f))
                }

                if (loudAlertBanner.isNotBlank()) {
                    Surface(
                        color = AmberGold.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.VolumeUp, contentDescription = null, tint = AmberGold)
                            Spacer(Modifier.width(6.dp))
                            Text(loudAlertBanner, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = AmberGold)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = messageInput,
                        onValueChange = { messageInput = it },
                        label = { Text("اكتب رسالة أو تنبيه فوري للبائعين...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("message_center_input")
                    )
                    Button(
                        onClick = {
                            if (messageInput.isNotBlank()) {
                                onSendVoiceBroadcast3x(messageInput.trim())
                                messageInput = ""
                            }
                        },
                        enabled = messageInput.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = AmberGold),
                        modifier = Modifier.heightIn(min = 52.dp).testTag("message_center_send_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "إرسال وبث ×3")
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = filterTab == "messages",
                        onClick = { filterTab = "messages" },
                        label = { Text("الرسائل والتنبيهات") }
                    )
                    FilterChip(
                        selected = filterTab == "all",
                        onClick = { filterTab = "all" },
                        label = { Text("كل السجلات (${syncLogs.size})") }
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (displayedLogs.isEmpty()) {
                        item {
                            Text(
                                text = "لا توجد رسائل أو تنبيهات مسجلة حتى الآن.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else {
                        items(displayedLogs, key = { it.id }) { logItem ->
                            val isReceived = logItem.direction == "received"
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isReceived) EmeraldDark.copy(alpha = 0.08f) else RoyalBlue.copy(alpha = 0.08f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = logItem.checked,
                                        onCheckedChange = { onToggleChecked(logItem.id, it) }
                                    )
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = logItem.detail,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${if (isReceived) "مستلم من الفرعي" else "صادر للفرعي"} • ${logItem.dataScope} • ${logItem.atIso}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onDismiss(); onOpenSentReceivedReport() },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.Assessment, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("تقارير الصادر/المستلم", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = { onDismiss(); onOpenSubAppSettings() },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("إعدادات الفرعي", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
fun SentReceivedReportDialog(
    syncLogs: List<SubAppSyncLog>,
    onToggleChecked: (String, Boolean) -> Unit,
    onPushSyncNow: (direction: String, scope: String) -> Unit,
    onDismiss: () -> Unit
) {
    var filterDir by remember { mutableStateOf("all") } // all | received | sent

    val receivedLogs = remember(syncLogs) { syncLogs.filter { it.direction == "received" } }
    val sentLogs = remember(syncLogs) { syncLogs.filter { it.direction == "sent" } }
    val shown = remember(syncLogs, filterDir) {
        when (filterDir) {
            "received" -> receivedLogs
            "sent" -> sentLogs
            else -> syncLogs
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
                .widthIn(max = 600.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.Assessment, contentDescription = null, tint = RoyalBlue)
                        Spacer(Modifier.width(8.dp))
                        Text("تقارير المستلم والصادر بالتفصيل", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "إغلاق")
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    SummaryChipBox("المستلم من الفرعي", "${receivedLogs.size}", EmeraldDark, Modifier.weight(1f))
                    SummaryChipBox("الصادر للفرعي", "${sentLogs.size}", RoyalBlue, Modifier.weight(1f))
                    SummaryChipBox("الإجمالي", "${syncLogs.size}", AmberGold, Modifier.weight(1f))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = filterDir == "all",
                        onClick = { filterDir = "all" },
                        label = { Text("الكل (${syncLogs.size})") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = filterDir == "received",
                        onClick = { filterDir = "received" },
                        label = { Text("مستلم (${receivedLogs.size})") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = filterDir == "sent",
                        onClick = { filterDir = "sent" },
                        label = { Text("صادر (${sentLogs.size})") },
                        modifier = Modifier.weight(1f)
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (shown.isEmpty()) {
                        item {
                            Text(
                                text = "لا توجد عمليات مسجلة في هذا التصنيف حالياً.",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    } else {
                        items(shown, key = { it.id }) { item ->
                            val isReceived = item.direction == "received"
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isReceived) EmeraldDark.copy(alpha = 0.08f) else RoyalBlue.copy(alpha = 0.08f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (isReceived) Icons.Filled.CloudDownload else Icons.Filled.CloudUpload,
                                        contentDescription = null,
                                        tint = if (isReceived) EmeraldDark else RoyalBlue,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(item.detail, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = "${if (isReceived) "مستلم" else "صادر"} • ${item.dataScope} • ${item.atIso}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Checkbox(
                                        checked = item.checked,
                                        onCheckedChange = { onToggleChecked(item.id, it) }
                                    )
                                }
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onPushSyncNow("sent", "المخزن الفرعي") },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("تسجيل صادر", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { onPushSyncNow("received", "تقارير") },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("تحديث الوارد", maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryChipBox(
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = tint.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = tint)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}
