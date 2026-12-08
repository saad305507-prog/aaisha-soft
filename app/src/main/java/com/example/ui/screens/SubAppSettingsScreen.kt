package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PhonelinkSetup
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.SubAppPackageExporter
import com.example.data.local.SubAppSellerAccount
import com.example.data.local.SubAppSettings
import com.example.data.local.SubAppSyncLog
import com.example.data.model.AaishaConstants
import com.example.data.model.AaishaCustomer
import com.example.data.model.AaishaEmployee
import com.example.ui.components.AaishaEmptyState
import com.example.ui.components.AaishaScreenHeader
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueDark
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SubAppSettingsScreen(
    settings: SubAppSettings,
    sellers: List<SubAppSellerAccount>,
    syncLogs: List<SubAppSyncLog>,
    loudRepeatedAlert: String,
    masterBridgeEndpoint: String = "",
    customers: List<AaishaCustomer> = emptyList(),
    employees: List<AaishaEmployee> = emptyList(),
    onSaveSettings: (SubAppSettings) -> Unit,
    onToggleAllServices: (Boolean) -> Unit = {},
    onPublishUpdate: (versionName: String, notes: String) -> Unit = { _, _ -> },
    onSyncSellersFromEmployees: () -> Unit = {},
    onOpenSentReceivedReport: () -> Unit = {},
    onLinkAutomatically: (String) -> Unit,
    onRefreshBridgeEndpoint: () -> Unit = {},
    onExportAndShareAbk: () -> Unit,
    buildAbkJson: () -> String,
    onSaveSeller: (SubAppSellerAccount) -> Unit,
    onControlSellerDevice: (sellerId: String, status: String) -> Unit,
    onDeleteSeller: (String) -> Unit,
    onPushSyncEvent: (direction: String, dataScope: String, bulkMode: Boolean) -> Unit,
    onToggleLogChecked: (logId: String, checked: Boolean) -> Unit,
    onDispatchLoudAlert3x: (String) -> Unit,
    onNotify: (String, Boolean) -> Unit,
    onBackClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onLockClick: () -> Unit,
    onExitAppClick: () -> Unit
) {
    BackHandler { onBackClick() }

    val context = LocalContext.current

    var serialInput by remember { mutableStateOf("") }
    var serverProtocol by remember(settings.serverProtocol) { mutableStateOf(settings.serverProtocol) }
    var brokerUri by remember(settings.brokerUri) { mutableStateOf(settings.brokerUri) }
    var assignedWarehouse by remember(settings.assignedWarehouse) { mutableStateOf(settings.assignedWarehouse) }

    var masterServicesEnabled by remember(settings.masterServicesEnabled) { mutableStateOf(settings.masterServicesEnabled) }
    var allowSales by remember(settings.allowSales) { mutableStateOf(settings.allowSales) }
    var allowPurchases by remember(settings.allowPurchases) { mutableStateOf(settings.allowPurchases) }
    var allowPrices by remember(settings.allowPrices) { mutableStateOf(settings.allowPrices) }
    var allowSafe by remember(settings.allowSafe) { mutableStateOf(settings.allowSafe) }
    var allowReports by remember(settings.allowReports) { mutableStateOf(settings.allowReports) }
    var allowSubWarehouseOnly by remember(settings.allowSubWarehouseOnly) { mutableStateOf(settings.allowSubWarehouseOnly) }

    var syncBulkMode by remember(settings.syncBulkMode) { mutableStateOf(settings.syncBulkMode) }
    var selectedScope by remember(settings.selectedScope) { mutableStateOf(settings.selectedScope) }
    var wirelessIntercomEnabled by remember(settings.wirelessIntercomEnabled) { mutableStateOf(settings.wirelessIntercomEnabled) }
    var voiceRepeat3xEnabled by remember(settings.voiceRepeat3xEnabled) { mutableStateOf(settings.voiceRepeat3xEnabled) }
    var whatsappEnabled by remember(settings.whatsappIntegrationEnabled) { mutableStateOf(settings.whatsappIntegrationEnabled) }
    var alertText by remember(settings.lastAlertMessage) { mutableStateOf(settings.lastAlertMessage) }
    var updateVersionNameInput by remember(settings.updateVersionName) { mutableStateOf(settings.updateVersionName) }
    var updateNotesInput by remember(settings.updateNotes) { mutableStateOf(settings.updateNotes) }

    var newSellerName by remember { mutableStateOf("") }
    var newSellerPhone by remember { mutableStateOf("") }

    var protocolExpanded by remember { mutableStateOf(false) }
    var warehouseExpanded by remember { mutableStateOf(false) }
    var syncModeExpanded by remember { mutableStateOf(false) }
    var scopeExpanded by remember { mutableStateOf(false) }
    var phonePickerExpanded by remember { mutableStateOf(false) }

    val protocolPresets = remember {
        listOf(
            "MQTT Broker + Client (EMQX / Mosquitto) + REST API / WebSockets (Node.js / FastAPI)",
            "Firebase Cloud Firestore Live Sync",
            "REST API + WebSockets Local LAN"
        )
    }
    val scopeOptions = remember { listOf("مبيعات", "مشتريات", "أسعار", "خزنة", "تقارير", "المخزن الفرعي") }

    val availablePhones = remember(sellers, employees, customers) {
        buildList {
            sellers.filter { it.phone.isNotBlank() }.forEach { add("${it.sellerName} (بائع) — ${it.phone}" to it.phone) }
            employees.filter { it.phone.isNotBlank() }.forEach { add("${it.name} (موظف) — ${it.phone}" to it.phone) }
            customers.filter { it.phone.isNotBlank() }.forEach { add("${it.name} (عميل) — ${it.phone}" to it.phone) }
            add("الدعم الفني — 01030550754" to "01030550754")
        }.distinctBy { it.second }
    }

    LaunchedEffect(settings) {
        serverProtocol = settings.serverProtocol
        brokerUri = settings.brokerUri
        assignedWarehouse = settings.assignedWarehouse
        masterServicesEnabled = settings.masterServicesEnabled
        allowSales = settings.allowSales
        allowPurchases = settings.allowPurchases
        allowPrices = settings.allowPrices
        allowSafe = settings.allowSafe
        allowReports = settings.allowReports
        allowSubWarehouseOnly = settings.allowSubWarehouseOnly
        syncBulkMode = settings.syncBulkMode
        selectedScope = settings.selectedScope
        wirelessIntercomEnabled = settings.wirelessIntercomEnabled
        voiceRepeat3xEnabled = settings.voiceRepeat3xEnabled
        whatsappEnabled = settings.whatsappIntegrationEnabled
        alertText = settings.lastAlertMessage
        updateVersionNameInput = settings.updateVersionName
        updateNotesInput = settings.updateNotes
    }

    val scope = rememberCoroutineScope()

    val saveAbkLocallyLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.android.package-archive")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val copiedBytes = withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            SubAppPackageExporter.copyRealSignedApkToStream(context, out)
                        } ?: throw IllegalStateException("تعذر فتح مسار الحفظ")
                    }
                    val sizeMb = String.format(Locale.US, "%.1f", copiedBytes / (1024.0 * 1024.0))
                    onNotify("تم حفظ ملف التثبيت الحقيقي (.apk) بحجم $sizeMb MB — جاهز للتثبيت بدون أخطاء", false)
                } catch (e: Exception) {
                    onNotify("تعذر حفظ ملف .apk: ${e.localizedMessage}", true)
                }
            }
        }
    }

    val saveConfigJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val payload = buildAbkJson()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(payload.toByteArray(Charsets.UTF_8))
                        } ?: throw IllegalStateException("تعذر فتح مسار الحفظ")
                    }
                    onNotify("تم حفظ ملف إعدادات الربط وبيانات المخزن (.json) بنجاح", false)
                } catch (e: Exception) {
                    onNotify("تعذر حفظ ملف الإعدادات: ${e.localizedMessage}", true)
                }
            }
        }
    }

    fun currentDraftSettings(): SubAppSettings = settings.copy(
        activationSerial = serialInput.trim().ifBlank { settings.activationSerial },
        serverProtocol = serverProtocol.trim(),
        brokerUri = brokerUri.trim(),
        assignedWarehouse = assignedWarehouse,
        masterServicesEnabled = masterServicesEnabled,
        allowSales = allowSales,
        allowPurchases = allowPurchases,
        allowPrices = allowPrices,
        allowSafe = allowSafe,
        allowReports = allowReports,
        allowSubWarehouseOnly = allowSubWarehouseOnly,
        syncBulkMode = syncBulkMode,
        selectedScope = selectedScope,
        wirelessIntercomEnabled = wirelessIntercomEnabled,
        voiceRepeat3xEnabled = voiceRepeat3xEnabled,
        whatsappIntegrationEnabled = whatsappEnabled,
        lastAlertMessage = alertText.trim(),
        updateVersionName = updateVersionNameInput.trim().ifBlank { settings.updateVersionName },
        updateNotes = updateNotesInput.trim()
    )

    Column(modifier = Modifier.fillMaxSize()) {
        AaishaScreenHeader(
            title = "إعدادات التطبيق الفرعي (.apk)",
            subtitle = "الربط بالسريل، صلاحيات الموظفين، وبروتوكول السيرفر",
            onBackClick = onBackClick,
            onLockClick = onLockClick,
            onSettingsClick = onSettingsClick,
            onExitAppClick = onExitAppClick
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Distribution & Export Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(RoyalBlue, RoyalBlueDark)
                                )
                            )
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    imageVector = Icons.Filled.PhonelinkSetup,
                                    contentDescription = null,
                                    tint = AmberGold,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "توزيع ملف تطبيق الموظف (.apk)",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "ربط تلقائي آمن بالسيرفر (السريل مخفي للأمان)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                }
                            }
                            Surface(
                                color = if (settings.autoLinked) EmeraldDark else AmberGold,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = if (settings.autoLinked) "مربوط تلقائياً" else "بانتظار الربط",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        Text(
                            text = serverProtocol,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.82f)
                        )

                        if (masterBridgeEndpoint.isNotBlank()) {
                            Surface(
                                color = Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "IP الواي فاي السريع: $masterBridgeEndpoint • ${SubAppPackageExporter.SELLER_PACKAGE_NAME}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = onRefreshBridgeEndpoint,
                                        modifier = Modifier.size(36.dp).testTag("subapp_refresh_wifi_ip_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Sync,
                                            contentDescription = "تحديث عنوان الواي فاي IP",
                                            tint = AmberGold,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                onSaveSettings(currentDraftSettings())
                                onExportAndShareAbk()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AmberGold,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 54.dp)
                                .testTag("subapp_send_abk_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "إنشاء وإرسال ملف تطبيق الموظف (.apk)",
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                onSaveSettings(currentDraftSettings())
                                saveAbkLocallyLauncher.launch("aaisha_seller_subapp_${System.currentTimeMillis()}.apk")
                            },
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("subapp_save_abk_local_button")
                        ) {
                            Icon(Icons.Filled.FileDownload, contentDescription = null, tint = Color.White)
                            Spacer(Modifier.width(8.dp))
                            Text("حفظ ملف التثبيت الحقيقي (.apk) على الجهاز", color = Color.White, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = {
                                onSaveSettings(currentDraftSettings())
                                saveConfigJsonLauncher.launch("aaisha_sub_config_${System.currentTimeMillis()}.json")
                            },
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("subapp_save_config_json_button")
                        ) {
                            Icon(Icons.Filled.Save, contentDescription = null, tint = Color.White.copy(alpha = 0.9f))
                            Spacer(Modifier.width(8.dp))
                            Text("حفظ إعدادات الربط والبيانات (.json)", color = Color.White.copy(alpha = 0.9f), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // Serial Linking & Server Configuration
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Link, contentDescription = null, tint = RoyalBlue)
                            Spacer(Modifier.width(8.dp))
                            Text("الربط التلقائي بالسريل وبروتوكول السيرفر", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }

                        OutlinedTextField(
                            value = serialInput,
                            onValueChange = { if (it.length <= 15) serialInput = it },
                            label = { Text("أدخل سريل التفعيل الرئيسي (يُكتب للأمان)") },
                            placeholder = { Text("أدخل السريل المكون من 11 رقماً") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("subapp_serial_input")
                        )

                        Button(
                            onClick = { onLinkAutomatically(serialInput) },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("subapp_auto_link_button")
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("ربط تلقائي بالسريل الآن", fontWeight = FontWeight.Bold)
                        }

                        ExposedDropdownMenuBox(
                            expanded = protocolExpanded,
                            onExpandedChange = { protocolExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = serverProtocol,
                                onValueChange = { serverProtocol = it },
                                label = { Text("بروتوكول السيرفر المعتمد") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = protocolExpanded) },
                                modifier = Modifier
                                    .menuAnchor()
                                    .fillMaxWidth()
                                    .testTag("subapp_protocol_input")
                            )
                            ExposedDropdownMenu(
                                expanded = protocolExpanded,
                                onDismissRequest = { protocolExpanded = false }
                            ) {
                                protocolPresets.forEach { preset ->
                                    DropdownMenuItem(
                                        text = { Text(preset) },
                                        onClick = {
                                            serverProtocol = preset
                                            protocolExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = brokerUri,
                            onValueChange = { brokerUri = it },
                            label = { Text("عنوان الوسيط (MQTT Broker URI)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("subapp_broker_uri_input")
                        )

                        ExposedDropdownMenuBox(
                            expanded = warehouseExpanded,
                            onExpandedChange = { warehouseExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = assignedWarehouse,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("المخزن المربوط بالتطبيق الفرعي") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = warehouseExpanded) },
                                modifier = Modifier
                                    .menuAnchor()
                                    .fillMaxWidth()
                                    .testTag("subapp_warehouse_dropdown")
                            )
                            ExposedDropdownMenu(
                                expanded = warehouseExpanded,
                                onDismissRequest = { warehouseExpanded = false }
                            ) {
                                AaishaConstants.WAREHOUSES.forEach { wh ->
                                    DropdownMenuItem(
                                        text = { Text(wh) },
                                        onClick = {
                                            assignedWarehouse = wh
                                            warehouseExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Permissions & Sync Scope
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Security, contentDescription = null, tint = EmeraldDark)
                            Spacer(Modifier.width(8.dp))
                            Text("صلاحيات وأنظمة التطبيق الفرعي", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }

                        Surface(
                            color = if (masterServicesEnabled) EmeraldDark.copy(alpha = 0.1f) else CrimsonAlert.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (masterServicesEnabled) "كافة خدمات الرئيسي مفعلة للفرعي" else "كافة خدمات الرئيسي متوقفة مؤقتاً",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (masterServicesEnabled) EmeraldDark else CrimsonAlert,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = masterServicesEnabled,
                                    onCheckedChange = { enabled ->
                                        masterServicesEnabled = enabled
                                        onToggleAllServices(enabled)
                                    },
                                    modifier = Modifier.testTag("subapp_toggle_all_services_switch")
                                )
                            }
                        }

                        SubAppSwitchRow("المبيعات السريعة (POS)", allowSales) { allowSales = it }
                        SubAppSwitchRow("المشتريات", allowPurchases) { allowPurchases = it }
                        SubAppSwitchRow("الأسعار والضرائب", allowPrices) { allowPrices = it }
                        SubAppSwitchRow("الخزنة والمالية", allowSafe) { allowSafe = it }
                        SubAppSwitchRow("التقارير السريعة", allowReports) { allowReports = it }
                        SubAppSwitchRow("قصر الأصناف على المخزن الفرعي فقط", allowSubWarehouseOnly) { allowSubWarehouseOnly = it }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                        ExposedDropdownMenuBox(
                            expanded = syncModeExpanded,
                            onExpandedChange = { syncModeExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = if (syncBulkMode) "جماعي (كافة السجلات معاً)" else "فردي (عملية بعملية)",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("وضع الإرسال والاستقبال") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = syncModeExpanded) },
                                modifier = Modifier
                                    .menuAnchor()
                                    .fillMaxWidth()
                                    .testTag("subapp_sync_mode_dropdown")
                            )
                            ExposedDropdownMenu(
                                expanded = syncModeExpanded,
                                onDismissRequest = { syncModeExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("جماعي (كافة السجلات معاً)") },
                                    onClick = { syncBulkMode = true; syncModeExpanded = false }
                                )
                                DropdownMenuItem(
                                    text = { Text("فردي (عملية بعملية)") },
                                    onClick = { syncBulkMode = false; syncModeExpanded = false }
                                )
                            }
                        }

                        ExposedDropdownMenuBox(
                            expanded = scopeExpanded,
                            onExpandedChange = { scopeExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = selectedScope,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("نطاق المزامنة الفورية") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = scopeExpanded) },
                                modifier = Modifier
                                    .menuAnchor()
                                    .fillMaxWidth()
                                    .testTag("subapp_scope_dropdown")
                            )
                            ExposedDropdownMenu(
                                expanded = scopeExpanded,
                                onDismissRequest = { scopeExpanded = false }
                            ) {
                                scopeOptions.forEach { scopeItem ->
                                    DropdownMenuItem(
                                        text = { Text(scopeItem) },
                                        onClick = {
                                            selectedScope = scopeItem
                                            scopeExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onPushSyncEvent("sent", selectedScope, syncBulkMode) },
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 52.dp)
                                    .testTag("subapp_sync_send_button")
                            ) {
                                Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("إرسال (${if (syncBulkMode) "جماعي" else "فردي"})", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { onPushSyncEvent("received", selectedScope, syncBulkMode) },
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 52.dp)
                                    .testTag("subapp_sync_receive_button")
                            ) {
                                Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("استقبال (${if (syncBulkMode) "جماعي" else "فردي"})", maxLines = 1)
                            }
                        }

                        OutlinedButton(
                            onClick = onOpenSentReceivedReport,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("subapp_open_sent_received_report_button")
                        ) {
                            Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("عرض تقرير الصادر والمستلم التفصيلي", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Publish Update to Seller Sub-App
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "نشر تحديث للتطبيق الفرعي",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                color = RoyalBlue.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "v${settings.updateVersionCode} • ${settings.updateVersionName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RoyalBlue,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        OutlinedTextField(
                            value = updateVersionNameInput,
                            onValueChange = { updateVersionNameInput = it },
                            label = { Text("رقم / اسم الإصدار") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("subapp_update_version_input")
                        )

                        OutlinedTextField(
                            value = updateNotesInput,
                            onValueChange = { updateNotesInput = it },
                            label = { Text("ملاحظات التحديث المرسلة للبائعين") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("subapp_update_notes_input")
                        )

                        Button(
                            onClick = { onPublishUpdate(updateVersionNameInput, updateNotesInput) },
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("subapp_publish_update_button")
                        ) {
                            Icon(Icons.Filled.CloudUpload, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("نشر وإرسال التحديث للفرعي الآن", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Wireless Intercom, 3x Voice Alert & WhatsApp
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.VolumeUp, contentDescription = null, tint = AmberGold)
                            Spacer(Modifier.width(8.dp))
                            Text("التواصل الصوتي اللاسلكي والتنبيه الفوري", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }

                        SubAppSwitchRow("تفعيل التواصل الصوتي اللاسلكي", wirelessIntercomEnabled) { wirelessIntercomEnabled = it }
                        SubAppSwitchRow("تكرار الرسالة الصوتية الفورية (×3)", voiceRepeat3xEnabled) { voiceRepeat3xEnabled = it }
                        SubAppSwitchRow("ربط واتساب لإرسال الملفات والتقارير", whatsappEnabled) { whatsappEnabled = it }

                        OutlinedTextField(
                            value = alertText,
                            onValueChange = { alertText = it },
                            label = { Text("نص الرسالة الصوتية الفورية للفرعي") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("subapp_alert_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    wirelessIntercomEnabled = !wirelessIntercomEnabled
                                    onSaveSettings(currentDraftSettings())
                                },
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 52.dp)
                                    .testTag("subapp_toggle_wireless_button")
                            ) {
                                Icon(
                                    imageVector = if (wirelessIntercomEnabled) Icons.Filled.Mic else Icons.Filled.MicOff,
                                    contentDescription = null
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(if (wirelessIntercomEnabled) "لاسلكي نشط" else "لاسلكي متوقف", maxLines = 1)
                            }
                            Button(
                                onClick = { onDispatchLoudAlert3x(alertText) },
                                colors = ButtonDefaults.buttonColors(containerColor = AmberGold),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 52.dp)
                                    .testTag("subapp_loud_alert_3x_button")
                            ) {
                                Icon(Icons.Filled.VolumeUp, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("صوت فوري (×3)", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }

                        if (loudRepeatedAlert.isNotBlank()) {
                            Surface(
                                color = CrimsonAlert.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = loudRepeatedAlert,
                                    color = CrimsonAlert,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Save All Settings Action
            item {
                Button(
                    onClick = { onSaveSettings(currentDraftSettings()) },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .testTag("subapp_save_settings_button")
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("حفظ إعدادات التطبيق الفرعي", fontWeight = FontWeight.ExtraBold)
                }
            }

            // Three Sellers Quick Rules Manager
            item {
                val threeSlots = remember(sellers) {
                    (1..3).map { slotNum ->
                        sellers.firstOrNull { it.slot == slotNum }
                            ?: sellers.getOrNull(slotNum - 1)
                            ?: SubAppSellerAccount(
                                id = "s-$slotNum",
                                slot = slotNum,
                                sellerName = "بائع $slotNum"
                            )
                    }
                }
                var activeSlotNum by remember { mutableIntStateOf(1) }
                val activeSeller = threeSlots.firstOrNull { it.slot == activeSlotNum } ?: threeSlots.first()
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "إدارة البائعين الثلاثة وصلاحياتهم",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            threeSlots.forEach { slotItem ->
                                FilterChip(
                                    selected = slotItem.slot == activeSlotNum,
                                    onClick = { activeSlotNum = slotItem.slot },
                                    label = { Text(slotItem.sellerName, maxLines = 1) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Text(
                            text = "صلاحيات: ${activeSeller.sellerName} (مقعد #${activeSeller.slot})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = RoyalBlue
                        )

                        SubAppSwitchRow("تفعيل حساب البائع", activeSeller.enabled) { v ->
                            onSaveSeller(activeSeller.copy(enabled = v, slot = activeSlotNum))
                        }
                        SubAppSwitchRow("قفل شاشة البائع عن بُعد", activeSeller.screenLocked) { v ->
                            onSaveSeller(activeSeller.copy(screenLocked = v, slot = activeSlotNum))
                        }
                        SubAppSwitchRow("السماح بالخصم في الفاتورة", activeSeller.allowDiscount) { v ->
                            onSaveSeller(activeSeller.copy(allowDiscount = v, slot = activeSlotNum))
                        }
                        Text(
                            text = "أقصى نسبة خصم مسموحة: ${activeSeller.maxDiscountPercent.toInt()}%",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Slider(
                            value = activeSeller.maxDiscountPercent.toFloat(),
                            onValueChange = { v ->
                                onSaveSeller(activeSeller.copy(maxDiscountPercent = v.toDouble(), slot = activeSlotNum))
                            },
                            valueRange = 0f..50f
                        )
                        SubAppSwitchRow("السماح بتنفيذ المرتجع", activeSeller.allowReturns) { v ->
                            onSaveSeller(activeSeller.copy(allowReturns = v, slot = activeSlotNum))
                        }
                        SubAppSwitchRow("إظهار التكلفة والربح للبائع", activeSeller.showCostProfit) { v ->
                            onSaveSeller(activeSeller.copy(showCostProfit = v, slot = activeSlotNum))
                        }
                        SubAppSwitchRow("إظهار المديونية للبائع", activeSeller.showDebt) { v ->
                            onSaveSeller(activeSeller.copy(showDebt = v, slot = activeSlotNum))
                        }

                        Button(
                            onClick = {
                                onSaveSeller(activeSeller.copy(slot = activeSlotNum))
                                onNotify("تم حفظ وبث صلاحيات ${activeSeller.sellerName} فوراً", false)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("حفظ وبث الصلاحيات الآن", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Sellers & Remote Device Control
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Devices, contentDescription = null, tint = RoyalBlue)
                            Spacer(Modifier.width(8.dp))
                            Text("حسابات البائعين والتحكم بأجهزة الفرعي (${sellers.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = onSyncSellersFromEmployees,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("subapp_sync_sellers_from_hr_button")
                        ) {
                            Icon(Icons.Filled.Sync, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("جلب ومزامنة البائعين من شاشة الموظفين", fontWeight = FontWeight.Bold, color = RoyalBlue)
                        }

                        OutlinedTextField(
                            value = newSellerName,
                            onValueChange = { newSellerName = it },
                            label = { Text("اسم البائع الجديد") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("subapp_new_seller_name")
                        )

                        ExposedDropdownMenuBox(
                            expanded = phonePickerExpanded,
                            onExpandedChange = { phonePickerExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = availablePhones.firstOrNull { it.second == newSellerPhone }?.first ?: "اختر هاتف سريع من المسجلين...",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("قائمة اختيارات الهاتف السريعة") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = phonePickerExpanded) },
                                modifier = Modifier
                                    .menuAnchor()
                                    .fillMaxWidth()
                                    .testTag("subapp_phone_dropdown")
                            )
                            ExposedDropdownMenu(
                                expanded = phonePickerExpanded,
                                onDismissRequest = { phonePickerExpanded = false }
                            ) {
                                availablePhones.forEach { (label, phoneVal) ->
                                    DropdownMenuItem(
                                        text = { Text(label) },
                                        onClick = {
                                            newSellerPhone = phoneVal
                                            phonePickerExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = newSellerPhone,
                                onValueChange = { newSellerPhone = it },
                                label = { Text("هاتف البائع / واتساب") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("subapp_new_seller_phone")
                            )
                            Button(
                                onClick = {
                                    if (newSellerName.trim().isNotEmpty()) {
                                        onSaveSeller(
                                            SubAppSellerAccount(
                                                id = "",
                                                sellerName = newSellerName.trim(),
                                                phone = newSellerPhone.trim()
                                            )
                                        )
                                        newSellerName = ""
                                        newSellerPhone = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("subapp_add_seller_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "إضافة بائع")
                                Spacer(Modifier.width(4.dp))
                                Text("إضافة")
                            }
                        }
                    }
                }
            }

            items(sellers, key = { it.id }) { seller ->
                SellerDeviceControlCard(
                    seller = seller,
                    onUpdateSeller = onSaveSeller,
                    onControlDevice = { status -> onControlSellerDevice(seller.id, status) },
                    onDelete = { onDeleteSeller(seller.id) }
                )
            }

            // Live Sync Logs
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Sync, contentDescription = null, tint = RoyalBlue)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "سجل مزامنة التطبيق الفرعي (${syncLogs.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (syncLogs.isEmpty()) {
                item {
                    AaishaEmptyState(
                        title = "لا توجد عمليات مزامنة مسجلة بعد",
                        hint = "اضغط على «ربط تلقائي بالسريل» أو «إرسال ملف .apk» لتسجيل العمليات هنا."
                    )
                }
            } else {
                items(syncLogs, key = { it.id }) { logItem ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = logItem.checked,
                                onCheckedChange = { onToggleLogChecked(logItem.id, it) }
                            )
                            Column(Modifier.weight(1f)) {
                                val dirLabel = if (logItem.direction == "sent") "مرسل" else "مستقبل"
                                Text(
                                    text = "[$dirLabel • ${logItem.dataScope}] ${logItem.detail}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (logItem.atIso.isNotBlank()) {
                                    Text(
                                        text = logItem.atIso,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SubAppSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SellerDeviceControlCard(
    seller: SubAppSellerAccount,
    onUpdateSeller: (SubAppSellerAccount) -> Unit,
    onControlDevice: (String) -> Unit,
    onDelete: () -> Unit
) {
    val statusColor = when (seller.deviceStatus) {
        "active" -> EmeraldDark
        "frozen" -> AmberGold
        else -> CrimsonAlert
    }
    val statusText = when (seller.deviceStatus) {
        "active" -> "نشط"
        "frozen" -> "مجمّد"
        else -> "مطفأ"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(seller.sellerName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (seller.phone.isNotBlank()) {
                        Text(seller.phone, style = MaterialTheme.typography.bodySmall, color = RoyalBlue)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = statusColor.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = statusText,
                            color = statusColor,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Filled.Delete, contentDescription = "حذف البائع", tint = CrimsonAlert)
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = seller.trackEmployee,
                    onClick = { onUpdateSeller(seller.copy(trackEmployee = !seller.trackEmployee)) },
                    label = { Text("تتبع الموظف") }
                )
                FilterChip(
                    selected = seller.miniChatMedia,
                    onClick = { onUpdateSeller(seller.copy(miniChatMedia = !seller.miniChatMedia)) },
                    label = { Text("شات (نص/صور/صوت)") }
                )
                FilterChip(
                    selected = seller.deviceControl,
                    onClick = { onUpdateSeller(seller.copy(deviceControl = !seller.deviceControl)) },
                    label = { Text("تحكم بالجهاز") }
                )
                FilterChip(
                    selected = seller.voiceAlert3x,
                    onClick = { onUpdateSeller(seller.copy(voiceAlert3x = !seller.voiceAlert3x)) },
                    label = { Text("صوت فوري ×3") }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onControlDevice("active") },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldDark, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("تشغيل", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onControlDevice("frozen") },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Filled.PauseCircle, contentDescription = null, tint = AmberGold, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("تجميد", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onControlDevice("off") },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Filled.PowerSettingsNew, contentDescription = null, tint = CrimsonAlert, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("إطفاء", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
            }
        }
    }
}
