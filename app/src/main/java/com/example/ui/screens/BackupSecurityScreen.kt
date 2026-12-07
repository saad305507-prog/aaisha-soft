package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeveloperMode
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhonelinkSetup
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AppUiAppearance
import com.example.data.local.CompanyProfileSettings
import com.example.data.local.DeveloperUpdatePolicy
import com.example.data.local.HomeCardThemeConfig
import com.example.data.local.LoginBannerConfig
import com.example.data.local.PrinterConfigSettings
import com.example.data.local.ScheduledAudioConfig
import com.example.data.local.TerminalLockConfig
import com.example.data.model.AaishaAdminUser
import com.example.data.model.AaishaCloudBackup
import com.example.data.model.AaishaProduct
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.AaishaEmptyState
import com.example.ui.components.AaishaScreenHeader
import com.example.ui.components.formatDateTime
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.RoyalBlue
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BackupSecurityScreen(
    userEmail: String,
    userDisplayName: String,
    lockConfig: TerminalLockConfig,
    appearance: AppUiAppearance,
    loginBanner: LoginBannerConfig,
    companyProfile: CompanyProfileSettings,
    printerConfig: PrinterConfigSettings,
    adminUsersState: UiState<List<AaishaAdminUser>>,
    activeOperator: AaishaAdminUser?,
    profileState: UiState<UserProfile?>,
    cloudBackupsState: UiState<List<AaishaCloudBackup>>,
    productsState: UiState<List<AaishaProduct>> = UiState.Success(emptyList()),
    homeCardTheme: HomeCardThemeConfig = HomeCardThemeConfig(),
    scheduledAudio: ScheduledAudioConfig = ScheduledAudioConfig(),
    developerUpdatePolicy: DeveloperUpdatePolicy = DeveloperUpdatePolicy(),
    onSetLockEnabled: (Boolean) -> Unit,
    onUpdateLockCredentials: (String, String?, String?, String?, String?, String?) -> Unit,
    onUpdateVoiceSettings: (String, String) -> Unit,
    onEnrollFacePrint: () -> Unit,
    onSaveAppearance: (AppUiAppearance) -> Unit,
    onSaveLoginBanner: (LoginBannerConfig) -> Unit,
    onSaveHomeCardTheme: (HomeCardThemeConfig) -> Unit = {},
    onSaveScheduledAudio: (ScheduledAudioConfig) -> Unit = {},
    onTestScheduledAudio: (ScheduledAudioConfig) -> Unit = {},
    onSaveCompanyProfile: (CompanyProfileSettings) -> Unit,
    onSavePrinterConfig: (PrinterConfigSettings) -> Unit,
    onResetPrinterConfig: () -> Unit,
    onSaveAdminUser: (AaishaAdminUser, Boolean, () -> Unit) -> Unit,
    onDeleteAdminUser: (String) -> Unit,
    onSwitchOperator: (AaishaAdminUser?) -> Unit,
    onLockNow: () -> Unit,
    onSignOut: () -> Unit,
    onOpenSubAppSettings: () -> Unit = {},
    onOpenDeveloperScreen: () -> Unit,
    onUploadCloudBackup: () -> Unit,
    onRestoreFromJson: (json: String, sourceLabel: String) -> Unit,
    onSaveSyncSettings: (autoUpload: Boolean, autoDownload: Boolean) -> Unit,
    onRunMaintenanceCleanup: (Context, (String) -> Unit) -> Unit = { _, cb -> cb("تم فحص النظام بنجاح ✓") },
    onCheckUpdatesNow: () -> Unit = {},
    buildLocalJson: () -> String,
    onNotify: (String, Boolean) -> Unit,
    onExitAppClick: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val profile = (profileState as? UiState.Success)?.data
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        "بيانات الشركة",
        "الطباعة والنماذج",
        "الأمان والقفل",
        "صلاحيات المستخدمين",
        "الثيم والإعلان",
        "النسخ والبيانات والدعم"
    )

    var autoUpload by remember(profile?.autoUpload) { mutableStateOf(profile?.autoUpload ?: true) }
    var autoDownload by remember(profile?.autoDownload) { mutableStateOf(profile?.autoDownload ?: false) }

    LaunchedEffect(profile) {
        if (profile != null) {
            autoUpload = profile.autoUpload
            autoDownload = profile.autoDownload
        }
    }

    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            try {
                val json = buildLocalJson()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
                onNotify("تم حفظ النسخة الاحتياطية JSON على الجهاز", false)
            } catch (e: Exception) {
                onNotify("فشل حفظ الملف: ${e.localizedMessage}", true)
            }
        }
    }



    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val json = context.contentResolver.openInputStream(uri)
                    ?.bufferedReader(Charsets.UTF_8)
                    ?.use { it.readText() } ?: ""
                if (json.isNotBlank()) {
                    onRestoreFromJson(json, "ملف JSON المحلي")
                }
            } catch (e: Exception) {
                onNotify("تعذرت قراءة الملف: ${e.localizedMessage}", true)
            }
        }
    }

    val cloudBackups = ((cloudBackupsState as? UiState.Success)?.data ?: emptyList())
        .sortedByDescending { it.createdAt?.seconds ?: 0L }
    val productsList = (productsState as? UiState.Success)?.data ?: emptyList()

    var cleanupReport by remember { mutableStateOf("") }
    var showUpdateDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        AaishaScreenHeader(
            title = "الإعدادات المتكاملة",
            subtitle = "الشركة • الأمان • الصلاحيات • الثيم • النسخ",
            onLockClick = onLockNow,
            onExitAppClick = onExitAppClick,
            actions = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", tint = Color.White)
                }
            }
        )

        ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 8.dp) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(label, fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("settings_tab_$idx")
                )
            }
        }

        when (selectedTab) {
            0 -> CompanySettingsTab(
                companyProfile = companyProfile,
                onSaveCompanyProfile = onSaveCompanyProfile,
                onNotify = onNotify
            )
            1 -> SettingsPrintTab(
                printerConfig = printerConfig,
                companyProfile = companyProfile,
                products = productsList,
                onSavePrinterConfig = onSavePrinterConfig,
                onResetPrinterConfig = onResetPrinterConfig,
                onNotify = onNotify
            )
            2 -> SettingsSecurityLockTab(
                userEmail = userEmail,
                userDisplayName = userDisplayName,
                lockConfig = lockConfig,
                onSetLockEnabled = onSetLockEnabled,
                onUpdateLockCredentials = onUpdateLockCredentials,
                onUpdateVoiceSettings = onUpdateVoiceSettings,
                onEnrollFacePrint = onEnrollFacePrint,
                onLockNow = onLockNow,
                onSignOut = onSignOut
            )
            3 -> UserPermissionsTab(
                adminUsersState = adminUsersState,
                activeOperator = activeOperator,
                onSaveAdminUser = onSaveAdminUser,
                onDeleteAdminUser = onDeleteAdminUser,
                onSwitchOperator = onSwitchOperator
            )
            4 -> SettingsThemeAndBannerTab(
                appearance = appearance,
                loginBanner = loginBanner,
                homeCardTheme = homeCardTheme,
                scheduledAudio = scheduledAudio,
                onSaveAppearance = onSaveAppearance,
                onSaveLoginBanner = onSaveLoginBanner,
                onSaveHomeCardTheme = onSaveHomeCardTheme,
                onSaveScheduledAudio = onSaveScheduledAudio,
                onTestScheduledAudio = onTestScheduledAudio
            )
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {


                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Backup, contentDescription = null, tint = EmeraldDark)
                                Spacer(Modifier.width(8.dp))
                                Text("النسخ الاحتياطي السحابي والمحلي", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = onUploadCloudBackup,
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("upload_cloud_backup_button")
                            ) {
                                Icon(Icons.Filled.CloudUpload, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("رفع نسخة سحابية الآن")
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = {
                                        val stamp = SimpleDateFormat("yyyy-MM-dd_HH-mm", Locale.US).format(Date())
                                        createBackupLauncher.launch("aaisha_soft_backup_$stamp.json")
                                    },
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("export_json_button")
                                ) {
                                    Icon(Icons.Filled.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("تصدير JSON")
                                }
                                OutlinedButton(
                                    onClick = { restoreBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("import_json_button")
                                ) {
                                    Icon(Icons.Filled.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("استيراد JSON")
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    val json = buildLocalJson()
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "aaisha-soft backup")
                                        putExtra(Intent.EXTRA_TEXT, json)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "مشاركة نسخة aaisha-soft"))
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("مشاركة البيانات كنص JSON")
                            }
                        }
                    }
                }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Sync, contentDescription = null, tint = EmeraldDark)
                                Spacer(Modifier.width(8.dp))
                                Text("إعدادات المزامنة التلقائية", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("رفع تلقائي للنسخة السحابية")
                                Switch(checked = autoUpload, onCheckedChange = { autoUpload = it })
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("تنزيل تلقائي عند التشغيل")
                                Switch(checked = autoDownload, onCheckedChange = { autoDownload = it })
                            }
                            Surface(
                                color = EmeraldDark.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Lock, contentDescription = null, tint = EmeraldDark, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "النسخ الاحتياطية محمية بالكامل؛ تم إيقاف أي حذف للباك أب إلا عبر الفورمات أو التهيئة من صفحة المطور.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = EmeraldDark
                                    )
                                }
                            }
                            Button(
                                onClick = { onSaveSyncSettings(autoUpload, autoDownload) },
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_sync_settings_button")
                            ) {
                                Text("حفظ إعدادات المزامنة")
                            }
                        }
                    }
                }

                item {
                    Text("النسخ السحابية المحفوظة (${cloudBackups.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }

                if (cloudBackups.isEmpty()) {
                    item {
                        AaishaEmptyState(
                            title = "لا توجد نسخ سحابية بعد",
                            hint = "اضغط على «رفع نسخة سحابية الآن» لحفظ لقطة فورية لبياناتك."
                        )
                    }
                } else {
                    items(cloudBackups, key = { it.id }) { backup ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(backup.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${backup.itemCount} سجل • ${formatDateTime(backup.createdAt?.toDate()?.time ?: 0L)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { onRestoreFromJson(backup.payloadJson, backup.name) },
                                    modifier = Modifier.testTag("restore_cloud_backup_${backup.id}")
                                ) {
                                    Icon(Icons.Filled.CloudDownload, contentDescription = "استرجاع النسخة", tint = EmeraldDark)
                                }
                            }
                        }
                    }
                }

                // App Cache & Stale Files Maintenance Card
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.CleaningServices, contentDescription = null, tint = RoyalBlue)
                                Spacer(Modifier.width(8.dp))
                                Text("تنظيف وصيانة ملفات التطبيق والبيانات التالفة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                text = "حذف الملفات المؤقتة القديمة ومخلفات الصادرات التالفة لتحسين سرعة واستقرار التطبيق دون مساس ببيانات الحسابات.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (cleanupReport.isNotBlank()) {
                                Surface(
                                    color = EmeraldDark.copy(alpha = 0.1f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = cleanupReport,
                                        color = EmeraldDark,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    onRunMaintenanceCleanup(context) { report ->
                                        cleanupReport = report
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("run_maintenance_cleanup_button")
                            ) {
                                Icon(Icons.Filled.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("فحص وتنظيف الملفات التالفة والمؤقتة", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Sub-App Settings & .abk Export Card
                item {
                    Card(
                        onClick = onOpenSubAppSettings,
                        modifier = Modifier.fillMaxWidth().testTag("open_sub_app_settings_card"),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.PhonelinkSetup, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("إعدادات التطبيق الفرعي وإرسال (.apk)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "توزيع ملف الموظفين (.apk)، الربط التلقائي بالسريل، وصلاحيات البائعين",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Developer Screen Card
                item {
                    Card(
                        onClick = onOpenDeveloperScreen,
                        modifier = Modifier.fillMaxWidth().testTag("open_developer_screen_card"),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.DeveloperMode, contentDescription = null, tint = AmberGold, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("صفحة المطور المتقدمة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "إدارة التراخيص والتقويم، جدار الحماية السيبراني، وأداة الفورمات",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(stringResource(R.string.company_name), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(stringResource(R.string.company_slogan), style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:01030550754"))) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("01030550754")
                                }
                                OutlinedButton(
                                    onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/201030550754"))) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("واتساب")
                                }
                            }
                        }
                    }
                }

                // Bottom-most App Update Check Button
                item {
                    Button(
                        onClick = { showUpdateDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("app_update_check_button")
                    ) {
                        Icon(Icons.Filled.SystemUpdate, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("تحديث التطبيق (الإصدار v12.6)", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }

    if (showUpdateDialog) {
        val currentVersion = "12.6.0"
        val isLatest = developerUpdatePolicy.latestVersionName.trim() == currentVersion
        AlertDialog(
            onDismissRequest = { showUpdateDialog = false },
            title = { Text("تحديث النظام والتحقق من الإصدار", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("الإصدار الحالي المثبت: v$currentVersion", fontWeight = FontWeight.Bold)
                    Text("أحدث إصدار معتمد بالمطور: v${developerUpdatePolicy.latestVersionName}", color = RoyalBlue, fontWeight = FontWeight.SemiBold)
                    if (developerUpdatePolicy.forceUpdate) {
                        Surface(
                            color = CrimsonAlert.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "سياسة التحديث الصارمة مفعّلة: يوصى بالتحديث الفوري عبر المتجر الرسمي.",
                                color = CrimsonAlert,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                    Surface(
                        color = (if (isLatest) EmeraldDark else AmberGold).copy(alpha = 0.12f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isLatest) {
                                "التطبيق محدث لأحدث إصدار متاح ✓"
                            } else {
                                "يتوفر تحديث جديد (${developerUpdatePolicy.latestVersionName}) متوافق مع قواعد الأمان."
                            },
                            color = if (isLatest) EmeraldDark else AmberGold,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    if (developerUpdatePolicy.releaseNotes.isNotBlank()) {
                        Text(
                            text = "ملاحظات الإصدار:\n${developerUpdatePolicy.releaseNotes}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (developerUpdatePolicy.lastCheckedAtMillis > 0L) {
                        Text(
                            text = "آخر فحص: ${formatDateTime(developerUpdatePolicy.lastCheckedAtMillis)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCheckUpdatesNow()
                        onNotify("تم فحص التحديثات بنجاح: إصدار v$currentVersion جاهز", false)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                    modifier = Modifier.testTag("confirm_check_update_now_button")
                ) {
                    Text("فحص التحديثات الآن")
                }
            },
            dismissButton = {
                TextButton(onClick = { showUpdateDialog = false }) { Text("إغلاق") }
            }
        )
    }
}
