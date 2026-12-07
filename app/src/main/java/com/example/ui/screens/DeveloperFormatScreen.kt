package com.example.ui.screens

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeveloperMode
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PhonelinkSetup
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.DeveloperFirewallConfig
import com.example.data.local.DeveloperUpdatePolicy
import com.example.data.local.LicenseTrialState
import com.example.data.local.SubAppPackageExporter
import com.example.data.local.WebRtcVoiceSettings
import com.example.data.model.AaishaConstants
import com.example.ui.components.AaishaScreenHeader
import com.example.ui.components.LicenseCalendarCard
import com.example.ui.components.formatDateTime
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.RoyalBlue
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DeveloperFormatScreen(
    firewallConfig: DeveloperFirewallConfig,
    licenseState: LicenseTrialState,
    webRtcConfig: WebRtcVoiceSettings = WebRtcVoiceSettings(),
    updatePolicy: DeveloperUpdatePolicy = DeveloperUpdatePolicy(),
    onSaveWebRtcConfig: (WebRtcVoiceSettings) -> Unit = {},
    onToggleLiveAudioStream: (Boolean) -> Unit = {},
    onSaveUpdatePolicy: (DeveloperUpdatePolicy) -> Unit = {},
    onOpenSubAppSettings: () -> Unit = {},
    onExportAndShareSubAbk: () -> Unit = {},
    onSaveFirewallConfig: (DeveloperFirewallConfig) -> Unit,
    onRunFirewallScan: (Context) -> Unit,
    onSetLicensePlan: (String) -> Unit,
    onRenewTrial: () -> Unit,
    onRenewLicenseSerial: (String, String) -> Unit,
    buildSelectiveJson: (Boolean, Boolean, Boolean, Boolean, Boolean) -> String,
    onDeleteSelectedSections: (Boolean, Boolean, Boolean, Boolean, Boolean) -> Unit,
    onBack: () -> Unit,
    onExecuteFormat: (onDone: () -> Unit) -> Unit,
    onNotify: (String, Boolean) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    var devUnlocked by remember { mutableStateOf(false) }
    var devPinInput by remember { mutableStateOf("") }
    var completedStages by remember { mutableIntStateOf(0) }
    var formatPinInput by remember { mutableStateOf("") }
    var showFirewallPanel by remember { mutableStateOf(false) }
    var serialDraft by remember { mutableStateOf("") }

    var selProducts by remember { mutableStateOf(true) }
    var selCustomers by remember { mutableStateOf(false) }
    var selSuppliers by remember { mutableStateOf(false) }
    var selSales by remember { mutableStateOf(false) }
    var selFinance by remember { mutableStateOf(false) }
    var showConfirmDeleteSections by remember { mutableStateOf(false) }

    val exportSelectiveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            try {
                val json = buildSelectiveJson(selProducts, selCustomers, selSuppliers, selSales, selFinance)
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
                onNotify("تم نقل الأقسام المحددة وحفظ الملف بنجاح", false)
            } catch (e: Exception) {
                onNotify("فشل نقل الأقسام المحددة: ${e.localizedMessage}", true)
            }
        }
    }

    var fwEnabled by remember(firewallConfig.firewallEnabled) { mutableStateOf(firewallConfig.firewallEnabled) }
    var fwSqlXss by remember(firewallConfig.sqlXssSanitizeEnabled) { mutableStateOf(firewallConfig.sqlXssSanitizeEnabled) }
    var fwBruteForce by remember(firewallConfig.bruteForceGuardEnabled) { mutableStateOf(firewallConfig.bruteForceGuardEnabled) }
    var fwMaxAttemptsText by remember(firewallConfig.maxFailedAttempts) { mutableStateOf(firewallConfig.maxFailedAttempts.toString()) }
    var fwLockoutSecText by remember(firewallConfig.lockoutSeconds) { mutableStateOf(firewallConfig.lockoutSeconds.toString()) }
    var fwRootCheck by remember(firewallConfig.rootTamperCheckEnabled) { mutableStateOf(firewallConfig.rootTamperCheckEnabled) }
    var fwIdleShield by remember(firewallConfig.idleLockShieldEnabled) { mutableStateOf(firewallConfig.idleLockShieldEnabled) }

    var updLatestVersion by remember(updatePolicy.latestVersionName) { mutableStateOf(updatePolicy.latestVersionName) }
    var updMinCode by remember(updatePolicy.minSupportedVersionCode) { mutableStateOf(updatePolicy.minSupportedVersionCode.toString()) }
    var updForce by remember(updatePolicy.forceUpdate) { mutableStateOf(updatePolicy.forceUpdate) }
    var updStrictSig by remember(updatePolicy.strictSignatureCheck) { mutableStateOf(updatePolicy.strictSignatureCheck) }
    var updSmartAuto by remember(updatePolicy.smartAutoCheck) { mutableStateOf(updatePolicy.smartAutoCheck) }
    var updNotes by remember(updatePolicy.releaseNotes) { mutableStateOf(updatePolicy.releaseNotes) }
    var exportInfo by remember { mutableStateOf(SubAppPackageExporter.inspectExportFolder(context)) }

    val stages = remember {
        listOf(
            "المرحلة 1: التحقق من صلاحية المطور وإيقاف العمليات الجارية",
            "المرحلة 2: أخذ لقطة تدقيق قبل الفورمات وإعادة الهيكلة",
            "المرحلة 3: تفريغ السجلات القديمة وتنظيف المفاتيح",
            "المرحلة 4: إعادة هيكلة وتنسيق جداول البيانات من جديد",
            "المرحلة 5: تأكيد كلمة مرور المطور الخاصة وتطبيق التنفيذ النهائي"
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        AaishaScreenHeader(
            title = "صفحة المطور السرية",
            subtitle = "التراخيص والتقويم • جدار الحماية • أداة الفورمات",
            actions = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("developer_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", tint = Color.White)
                }
            }
        )

        if (!devUnlocked) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.DeveloperMode, contentDescription = null, tint = RoyalBlue)
                            Spacer(Modifier.width(8.dp))
                            Text("بوابة المطور المحمية", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        OutlinedTextField(
                            value = devPinInput,
                            onValueChange = { devPinInput = it },
                            label = { Text("أدخل رمز المطور الخاص") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("developer_pin_input")
                        )
                        Button(
                            onClick = {
                                if (devPinInput.trim() == AaishaConstants.DEVELOPER_MENU_PIN) {
                                    devUnlocked = true
                                } else {
                                    onNotify("رمز المطور غير صحيح", true)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("developer_unlock_button")
                        ) {
                            Text("دخول صفحة المطور")
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Licensing & Activation Tools + License Calendar (moved from Settings exclusively to Developer Screen)
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = EmeraldDark)
                                Spacer(Modifier.width(8.dp))
                                Text("أدوات التفعيل والترخيص وتقويم الصلاحية", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                AaishaConstants.LICENSE_PLANS.forEach { plan ->
                                    FilterChip(
                                        selected = licenseState.licenseType == plan,
                                        onClick = { onSetLicensePlan(plan) },
                                        label = { Text(plan) },
                                        modifier = Modifier.weight(1f).testTag("dev_license_plan_$plan")
                                    )
                                }
                            }
                            Text(
                                text = "الخطة الحالية: ${licenseState.licenseType} • الانتهاء: ${licenseState.licenseExpiryDateText} (متبقي ${licenseState.licenseDaysRemaining} يوم)",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (licenseState.isExpiringSoon || licenseState.isLicenseExpired) CrimsonAlert else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!licenseState.renewalAlertMessage.isNullOrBlank()) {
                                Surface(
                                    color = CrimsonAlert.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = licenseState.renewalAlertMessage!!,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = CrimsonAlert,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = serialDraft,
                                    onValueChange = { if (it.length <= 11) serialDraft = it },
                                    label = { Text("أدخل سريل التفعيل أو التجديد") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("dev_license_serial_input")
                                )
                                Button(
                                    onClick = {
                                        onRenewLicenseSerial(serialDraft, licenseState.licenseType)
                                        serialDraft = ""
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                                    modifier = Modifier.height(48.dp).testTag("dev_license_activate_button")
                                ) { Text(if (licenseState.isActivated) "تجديد" else "تفعيل") }
                            }
                            Button(
                                onClick = onRenewTrial,
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("dev_renew_trial_button")
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("تجديد فترة التجربة وفتح الصلاحيات (${licenseState.trialRenewalsCount})")
                            }
                        }
                    }
                }

                item {
                    LicenseCalendarCard(licenseState = licenseState)
                }

                // 2. Exclusive Developer Cyber Firewall Launcher & Panel
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, if (fwEnabled) EmeraldDark.copy(alpha = 0.45f) else CrimsonAlert.copy(alpha = 0.45f))
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { showFirewallPanel = !showFirewallPanel },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (fwEnabled) EmeraldDark else CrimsonAlert
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("developer_firewall_toggle_panel_button")
                            ) {
                                Icon(Icons.Filled.Shield, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (showFirewallPanel) {
                                        "جدار الحماية والأمن السيبراني (اضغط للإغلاق)"
                                    } else {
                                        "جدار الحماية والأمن السيبراني (${if (fwEnabled) "مفعّل ${firewallConfig.lastScanScore}%" else "متوقف"})"
                                    },
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }

                            if (showFirewallPanel) {
                                Surface(
                                    color = (if (fwEnabled) EmeraldDark else CrimsonAlert).copy(alpha = 0.08f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "آخر تقرير فحص (${firewallConfig.lastScanScore}%):",
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                        Text(firewallConfig.lastScanReport, style = MaterialTheme.typography.bodySmall)
                                        if (firewallConfig.lastScanAtMillis > 0L) {
                                            Text(
                                                text = "توقيت الفحص: ${formatDateTime(firewallConfig.lastScanAtMillis)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("تشغيل جدار الحماية العام ضد الاختراق", fontWeight = FontWeight.Bold)
                                    Switch(checked = fwEnabled, onCheckedChange = { fwEnabled = it })
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("فلترة وتعقيم المدخلات (SQL/XSS Guard)")
                                    Switch(checked = fwSqlXss, onCheckedChange = { fwSqlXss = it })
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("صد هجمات التخمين المتكرر (Brute-Force)")
                                    Switch(checked = fwBruteForce, onCheckedChange = { fwBruteForce = it })
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = fwMaxAttemptsText,
                                        onValueChange = { fwMaxAttemptsText = it },
                                        label = { Text("الحد الأقصى للمحاولات") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = fwLockoutSecText,
                                        onValueChange = { fwLockoutSecText = it },
                                        label = { Text("مدة الحظر (ثانية)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("فحص كسر الحماية والتلاعب (Root/Debugger)")
                                    Switch(checked = fwRootCheck, onCheckedChange = { fwRootCheck = it })
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("درع القفل الصارم للجلسات")
                                    Switch(checked = fwIdleShield, onCheckedChange = { fwIdleShield = it })
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = { onRunFirewallScan(context) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("developer_firewall_scan_button")
                                    ) {
                                        Icon(Icons.Filled.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("فحص الآن")
                                    }
                                    Button(
                                        onClick = {
                                            onSaveFirewallConfig(
                                                firewallConfig.copy(
                                                    firewallEnabled = fwEnabled,
                                                    sqlXssSanitizeEnabled = fwSqlXss,
                                                    bruteForceGuardEnabled = fwBruteForce,
                                                    maxFailedAttempts = fwMaxAttemptsText.toIntOrNull() ?: 5,
                                                    lockoutSeconds = fwLockoutSecText.toIntOrNull() ?: 60,
                                                    rootTamperCheckEnabled = fwRootCheck,
                                                    idleLockShieldEnabled = fwIdleShield
                                                )
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("developer_firewall_save_button")
                                    ) {
                                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("حفظ القواعد")
                                    }
                                }
                            }
                        }
                    }
                }

                // 2.5 WebRTC Live Voice Engine Settings & Initially Closed Developer Web Tab
                item {
                    DeveloperWebRtcVoiceCard(
                        webRtcConfig = webRtcConfig,
                        onSaveWebRtcConfig = onSaveWebRtcConfig,
                        onToggleLiveAudioStream = onToggleLiveAudioStream
                    )
                }
                item {
                    DeveloperClosedWebTabCard(
                        licenseState = licenseState,
                        firewallConfig = firewallConfig,
                        webRtcConfig = webRtcConfig
                    )
                }
                item {
                    DeveloperItemSelectionModalCard(onNotify = onNotify)
                }

                // 2.6 Sub-App Export Path (.apk/.abk) Inspector & Temp Cleanup
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.FolderOpen, contentDescription = null, tint = RoyalBlue)
                                Spacer(Modifier.width(8.dp))
                                Text("إدارة وتصدير مسار الفرعي (.apk) وتنظيف الملفات", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                text = "المسار الآمن: ${exportInfo.exportFolderPath}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "عدد الحزم: ${exportInfo.fileCount} • الحجم: ${String.format(Locale.US, "%.1f", exportInfo.totalSizeBytes / 1024.0)} KB\nأحدث ملف: ${exportInfo.latestFileName}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = {
                                        val (cnt, freed) = SubAppPackageExporter.cleanStaleTempFiles(context)
                                        exportInfo = SubAppPackageExporter.inspectExportFolder(context)
                                        onNotify("تم تنظيف $cnt ملف مؤقت (${String.format(Locale.US, "%.1f", freed / 1024.0)} KB)", false)
                                    },
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("dev_clean_sub_exports_button")
                                ) {
                                    Icon(Icons.Filled.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("تنظيف المؤقتة")
                                }
                                Button(
                                    onClick = {
                                        onExportAndShareSubAbk()
                                        exportInfo = SubAppPackageExporter.inspectExportFolder(context)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("dev_export_share_abk_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("تصدير ومشاركة")
                                }
                            }
                            OutlinedButton(
                                onClick = onOpenSubAppSettings,
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("dev_open_sub_app_button")
                            ) {
                                Icon(Icons.Filled.PhonelinkSetup, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("فتح شاشة إعدادات التطبيق الفرعي الكاملة")
                            }
                        }
                    }
                }

                // 2.7 Strict & Smart App Update Policy Configuration
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.SystemUpdate, contentDescription = null, tint = EmeraldDark)
                                Spacer(Modifier.width(8.dp))
                                Text("قواعد وإعدادات تحديث التطبيق (صارم وذكي)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = updLatestVersion,
                                    onValueChange = { updLatestVersion = it },
                                    label = { Text("أحدث إصدار") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = updMinCode,
                                    onValueChange = { updMinCode = it },
                                    label = { Text("أدنى VersionCode") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("إلزام بالتحديث الصارم للإصدارات القديمة")
                                Switch(checked = updForce, onCheckedChange = { updForce = it })
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("التحقق الذكي التلقائي عند الفتح")
                                Switch(checked = updSmartAuto, onCheckedChange = { updSmartAuto = it })
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("التحقق الصارم من سلامة التوقيع")
                                Switch(checked = updStrictSig, onCheckedChange = { updStrictSig = it })
                            }
                            OutlinedTextField(
                                value = updNotes,
                                onValueChange = { updNotes = it },
                                label = { Text("ملاحظات الإصدار والتحديث") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    onSaveUpdatePolicy(
                                        updatePolicy.copy(
                                            latestVersionName = updLatestVersion.trim().ifBlank { "12.6.0" },
                                            minSupportedVersionCode = updMinCode.toIntOrNull() ?: 1,
                                            forceUpdate = updForce,
                                            smartAutoCheck = updSmartAuto,
                                            strictSignatureCheck = updStrictSig,
                                            releaseNotes = updNotes.trim()
                                        )
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("dev_save_update_policy_button")
                            ) {
                                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("حفظ سياسة التحديث الصارمة والذكية")
                            }
                        }
                    }
                }

                // 3. Data Transfer & Selective Deletion Tool (Moved strictly to Developer Screen)
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "أداة نقل وحذف بيانات التطبيق (اختر الأقسام المطلوبة)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = RoyalBlue
                            )
                            DevSectionCheckboxRow("المخازن والأصناف", selProducts) { selProducts = it }
                            DevSectionCheckboxRow("العملاء والسداد", selCustomers) { selCustomers = it }
                            DevSectionCheckboxRow("الموردون", selSuppliers) { selSuppliers = it }
                            DevSectionCheckboxRow("فواتير المبيعات", selSales) { selSales = it }
                            DevSectionCheckboxRow("القيود المالية والمشتريات والمرتجعات", selFinance) { selFinance = it }

                            Spacer(Modifier.height(6.dp))
                            val anySelected = selProducts || selCustomers || selSuppliers || selSales || selFinance
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = {
                                        val stamp = SimpleDateFormat("yyyy-MM-dd_HH-mm", Locale.US).format(Date())
                                        exportSelectiveLauncher.launch("aaisha_selected_$stamp.json")
                                    },
                                    enabled = anySelected,
                                    colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("export_selected_sections_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.DriveFileMove, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("نقل المحدد")
                                }
                                Button(
                                    onClick = { showConfirmDeleteSections = true },
                                    enabled = anySelected,
                                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonAlert),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("delete_selected_sections_button")
                                ) {
                                    Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("حذف المحدد")
                                }
                            }
                        }
                    }
                }

                // 4. 5-Stage Format Tool (also cleans backups on full reset)
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "أداة الفورمات والهيكلة والتنسيق (5 مراحل حماية)",
                                style = MaterialTheme.typography.titleMedium,
                                color = AmberGold,
                                fontWeight = FontWeight.Bold
                            )
                            stages.forEachIndexed { index, title ->
                                val checked = index < completedStages
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { isChecked ->
                                            if (isChecked) {
                                                if (index == completedStages) {
                                                    completedStages = index + 1
                                                } else if (index > completedStages) {
                                                    onNotify("يرجى إتمام المراحل بالترتيب من 1 إلى 5", true)
                                                }
                                            } else {
                                                completedStages = index
                                            }
                                        },
                                        modifier = Modifier.testTag("format_stage_checkbox_$index")
                                    )
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            Spacer(Modifier.height(4.dp))

                            OutlinedTextField(
                                value = formatPinInput,
                                onValueChange = { formatPinInput = it },
                                label = { Text("أدخل باسورد أداة الفورمات الخاص") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("format_pin_input")
                            )

                            Button(
                                onClick = {
                                    when {
                                        completedStages < 5 ->
                                            onNotify("يرجى إتمام المراحل الخمس أولاً قبل التنفيذ النهائي", true)
                                        formatPinInput.trim() != AaishaConstants.FORMAT_FIVE_STAGE_PIN ->
                                            onNotify("باسورد الفورمات الخاص غير صحيح", true)
                                        else -> {
                                            onExecuteFormat {
                                                formatPinInput = ""
                                                completedStages = 0
                                            }
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CrimsonAlert),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("execute_five_stage_format_button")
                            ) {
                                Icon(Icons.Filled.CleaningServices, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("تنفيذ الفورمات وإعادة الهيكلة والتنسيق", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showConfirmDeleteSections) {
        AlertDialog(
            onDismissRequest = { showConfirmDeleteSections = false },
            title = { Text("تأكيد حذف الأقسام المحددة", fontWeight = FontWeight.Bold, color = CrimsonAlert) },
            text = { Text("سيتم حذف سجلات الأقسام المحددة نهائياً من قاعدة البيانات السحابية. هل تريد المتابعة؟") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSelectedSections(selProducts, selCustomers, selSuppliers, selSales, selFinance)
                        showConfirmDeleteSections = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonAlert),
                    modifier = Modifier.testTag("confirm_delete_selected_sections_button")
                ) { Text("تأكيد الحذف") }
            },
            dismissButton = { TextButton(onClick = { showConfirmDeleteSections = false }) { Text("إلغاء") } }
        )
    }
}

@Composable
private fun DevSectionCheckboxRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    }
}
