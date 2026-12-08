package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MarkChatUnread
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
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
import com.example.data.local.LicenseTrialState
import com.example.data.local.SubAppSettings
import com.example.data.local.SubAppSyncLog
import com.example.data.model.AaishaProduct
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.RoyalBlue

enum class MessageCentralFilter(val label: String) {
    ALL("الكل"),
    MASTER("الرئيسي"),
    SUB_APP("الفرعي"),
    UNREAD("غير مقروء")
}

private data class MessageCentralEntry(
    val id: String,
    val logId: String? = null,
    val isMaster: Boolean,
    val isUrgent: Boolean = false,
    val isRead: Boolean = false,
    val scope: String,
    val detail: String,
    val timestamp: String,
    val targetSystemId: String,
    val actionLabel: String
)

private fun mapScopeToSystemId(scope: String, detail: String): Pair<String, String> {
    return when {
        scope.contains("مبيعات") || detail.contains("بيع") || detail.contains("فاتورة بيع") -> "pos" to "المبيعات"
        scope.contains("مشتريات") || detail.contains("مشتريات") -> "purchases" to "المشتريات"
        scope.contains("مرتجع") || detail.contains("مرتجع") -> "returns" to "المرتجع"
        scope.contains("خزنة") || detail.contains("خزنة") || detail.contains("قسط") -> "treasury" to "الخزنة"
        scope.contains("الأقساط") -> "installments" to "الأقساط"
        scope.contains("الموظفين") -> "employees" to "الموظفين"
        scope.contains("نواقص") || scope.contains("المخزن") -> "inventory" to "المخازن"
        else -> "sub_app" to "الفرعي"
    }
}

@Composable
fun MessageCentralPanel(
    licenseState: LicenseTrialState,
    subAppSettings: SubAppSettings,
    syncLogs: List<SubAppSyncLog>,
    loudRepeatedAlert: String,
    lowStockProducts: List<AaishaProduct>,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onOpenLowStockInventory: () -> Unit,
    onOpenSystem: (String) -> Unit,
    onToggleSyncLogChecked: (String, Boolean) -> Unit,
    onMarkAllRead: () -> Unit,
    onSendVoiceBroadcast3x: (String) -> Unit,
    onOpenFullMessageCenter: () -> Unit,
    onOpenSentReceivedReport: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    var activeFilter by remember { mutableStateOf(MessageCentralFilter.ALL) }
    var quickReply by remember { mutableStateOf("") }

    val aggregatedEntries = remember(
        licenseState,
        syncLogs,
        loudRepeatedAlert,
        lowStockProducts,
        hasNotificationPermission
    ) {
        buildList {
            if (loudRepeatedAlert.isNotBlank()) {
                add(
                    MessageCentralEntry(
                        id = "live-loud-alert",
                        isMaster = !loudRepeatedAlert.contains("البائع"),
                        isUrgent = true,
                        isRead = false,
                        scope = "نداء فوري",
                        detail = loudRepeatedAlert,
                        timestamp = "الآن",
                        targetSystemId = "sub_app",
                        actionLabel = "إدارة الفرعي"
                    )
                )
            }
            if (!hasNotificationPermission) {
                add(
                    MessageCentralEntry(
                        id = "sys-notif-perm",
                        isMaster = true,
                        isUrgent = true,
                        isRead = false,
                        scope = "صلاحيات النظام",
                        detail = "صلاحية إشعارات أندرويد غير مفعّلة — فعّلها لاستقبال تنبيهات المبيعات والنواقص فورياً.",
                        timestamp = "النظام",
                        targetSystemId = "perm_notif",
                        actionLabel = "تفعيل"
                    )
                )
            }
            if (lowStockProducts.isNotEmpty()) {
                val outCount = lowStockProducts.count { it.quantity <= 0.0 }
                val namesPreview = lowStockProducts.take(2).joinToString("، ") { it.name }
                add(
                    MessageCentralEntry(
                        id = "sys-low-stock",
                        isMaster = true,
                        isUrgent = outCount > 0,
                        isRead = false,
                        scope = "نواقص المخزون",
                        detail = "${lowStockProducts.size} صنف منخفض الرصيد ($namesPreview${if (lowStockProducts.size > 2) "..." else ""})",
                        timestamp = "تلقائي",
                        targetSystemId = "low_stock",
                        actionLabel = "عرض النواقص"
                    )
                )
            }
            val renewalMsg = licenseState.renewalAlertMessage
            if (!renewalMsg.isNullOrBlank()) {
                add(
                    MessageCentralEntry(
                        id = "sys-license",
                        isMaster = true,
                        isUrgent = licenseState.isLicenseExpired,
                        isRead = false,
                        scope = "الترخيص والتفعيل",
                        detail = renewalMsg,
                        timestamp = "النظام",
                        targetSystemId = "settings",
                        actionLabel = "الإعدادات"
                    )
                )
            }
            syncLogs.forEach { log ->
                val isMaster = log.direction == "sent"
                val (targetId, targetTitle) = mapScopeToSystemId(log.dataScope, log.detail)
                add(
                    MessageCentralEntry(
                        id = log.id,
                        logId = log.id,
                        isMaster = isMaster,
                        isUrgent = !log.checked && !isMaster,
                        isRead = log.checked,
                        scope = log.dataScope,
                        detail = log.detail,
                        timestamp = log.atIso.takeLast(8),
                        targetSystemId = targetId,
                        actionLabel = targetTitle
                    )
                )
            }
        }
    }

    val masterCount = remember(aggregatedEntries) { aggregatedEntries.count { it.isMaster } }
    val subAppCount = remember(aggregatedEntries) { aggregatedEntries.count { !it.isMaster } }
    val unreadCount = remember(aggregatedEntries) { aggregatedEntries.count { !it.isRead } }

    val filteredEntries = remember(aggregatedEntries, activeFilter) {
        when (activeFilter) {
            MessageCentralFilter.ALL -> aggregatedEntries
            MessageCentralFilter.MASTER -> aggregatedEntries.filter { it.isMaster }
            MessageCentralFilter.SUB_APP -> aggregatedEntries.filter { !it.isMaster }
            MessageCentralFilter.UNREAD -> aggregatedEntries.filter { !it.isRead }
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_message_central_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = 1.25.dp,
            color = if (unreadCount > 0) RoyalBlue.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header Row (Compact Toggle Button when collapsed)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = RoyalBlue.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = "MessageCentral",
                            tint = RoyalBlue,
                            modifier = Modifier.padding(8.dp).size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "MessageCentral",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (expanded) {
                                if (subAppSettings.autoLinked) "متصل بالفرعي • الإشعارات الموحدة" else "إشعارات النظام الرئيسي والفرعي"
                            } else {
                                if (unreadCount > 0) "$unreadCount تنبيه غير مقروء — اضغط للعرض" else "اضغط لفتح مركز الإشعارات الموحد"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (!expanded && unreadCount > 0) AmberGold else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (!expanded && unreadCount > 0) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (expanded && unreadCount > 0) {
                        TextButton(
                            onClick = onMarkAllRead,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("message_central_mark_all_read")
                        ) {
                            Icon(Icons.Filled.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("تأكيد الكل", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                    OutlinedButton(
                        onClick = { expanded = !expanded },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            1.dp,
                            if (!expanded && unreadCount > 0) AmberGold else RoyalBlue.copy(alpha = 0.45f)
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("message_central_toggle_expand")
                    ) {
                        Icon(
                            imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = if (expanded) "إخفاء MessageCentral" else "فتح MessageCentral",
                            tint = RoyalBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (expanded) "إخفاء" else if (unreadCount > 0) "فتح ($unreadCount)" else "فتح",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = RoyalBlue
                        )
                    }
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Summary KPI Strip (hidden until user opens MessageCentral)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MessageCentralMetricChip(
                            label = "الرئيسي",
                            count = masterCount,
                            tint = RoyalBlue,
                            modifier = Modifier.weight(1f)
                        )
                        MessageCentralMetricChip(
                            label = "الفرعي",
                            count = subAppCount,
                            tint = EmeraldDark,
                            modifier = Modifier.weight(1f)
                        )
                        MessageCentralMetricChip(
                            label = "غير مقروء",
                            count = unreadCount,
                            tint = if (unreadCount > 0) AmberGold else EmeraldDark,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Filter Chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MessageCentralFilter.entries.forEach { filter ->
                            FilterChip(
                                selected = activeFilter == filter,
                                onClick = { activeFilter = filter },
                                label = {
                                    Text(
                                        text = filter.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                modifier = Modifier.testTag("message_central_filter_${filter.name.lowercase()}")
                            )
                        }
                    }

                    // Unified Feed (Top 5 items inline + Full Center Button)
                    if (filteredEntries.isEmpty()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "لا توجد إشعارات مطابقة للفلتر الحالي.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else {
                        val visibleEntries = filteredEntries.take(5)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            visibleEntries.forEach { entry ->
                                val badgeColor = when {
                                    entry.isUrgent -> CrimsonAlert
                                    entry.isMaster -> RoyalBlue
                                    else -> EmeraldDark
                                }
                                Surface(
                                    color = badgeColor.copy(alpha = if (entry.isRead) 0.04f else 0.09f),
                                    border = BorderStroke(
                                        1.dp,
                                        badgeColor.copy(alpha = if (entry.isRead) 0.16f else 0.35f)
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (entry.logId != null) {
                                            Checkbox(
                                                checked = entry.isRead,
                                                onCheckedChange = { checked ->
                                                    onToggleSyncLogChecked(entry.logId, checked)
                                                },
                                                modifier = Modifier.testTag("message_central_check_${entry.logId}")
                                            )
                                        }
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(horizontal = 4.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Surface(
                                                    color = badgeColor,
                                                    shape = RoundedCornerShape(6.dp)
                                                ) {
                                                    Text(
                                                        text = if (entry.isMaster) "رئيسي" else "فرعي",
                                                        color = Color.White,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                    )
                                                }
                                                Text(
                                                    text = entry.scope,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = badgeColor,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = entry.timestamp,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(
                                                text = entry.detail,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = if (entry.isRead) FontWeight.Normal else FontWeight.SemiBold,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        TextButton(
                                            onClick = {
                                                when (entry.targetSystemId) {
                                                    "perm_notif" -> onRequestNotificationPermission()
                                                    "low_stock" -> onOpenLowStockInventory()
                                                    "settings" -> onOpenSystem("sub_app")
                                                    else -> onOpenSystem(entry.targetSystemId)
                                                }
                                            },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text(
                                                text = entry.actionLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = badgeColor
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider()

                    // Inline Response & 3x Voice Broadcast Composer
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("تم الاستلام ✓", "اعتمد الفاتورة", "راجع السعر", "أغلق الوردية").forEach { preset ->
                            SuggestionChip(
                                onClick = { quickReply = preset },
                                label = { Text(preset, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = quickReply,
                            onValueChange = { quickReply = it },
                            placeholder = { Text("رد سريع أو نداء للفرعي...", style = MaterialTheme.typography.bodySmall) },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("message_central_reply_input")
                        )
                        Button(
                            onClick = {
                                val msg = quickReply.trim()
                                if (msg.isNotEmpty()) {
                                    onSendVoiceBroadcast3x(msg)
                                    quickReply = ""
                                }
                            },
                            enabled = quickReply.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("message_central_send_voice_button")
                        ) {
                            Icon(Icons.Filled.VolumeUp, contentDescription = "بث صوتي", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("إرسال ×3", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Action Footer: Full Message Center + Sent/Received Report
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenFullMessageCenter,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("home_message_center_button")
                        ) {
                            Icon(Icons.Filled.MarkChatUnread, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (filteredEntries.size > 5) "السجل الكامل (${filteredEntries.size})" else "مركز الرسائل",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = onOpenSentReceivedReport,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("home_sent_received_report_button")
                        ) {
                            Icon(Icons.Filled.Assessment, contentDescription = null, tint = EmeraldDark, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "الصادر والمستلم",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageCentralMetricChip(
    label: String,
    count: Int,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = tint.copy(alpha = 0.09f),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = tint,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(
                text = "$count",
                style = MaterialTheme.typography.labelMedium,
                color = tint,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}
