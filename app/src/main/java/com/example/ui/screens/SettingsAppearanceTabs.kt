package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.Pattern
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.AaishaThemePresets
import com.example.data.local.AppUiAppearance
import com.example.data.local.HomeCardThemeConfig
import com.example.data.local.HomeCardThemeOptions
import com.example.data.local.LoginBannerConfig
import com.example.data.local.ScheduledAudioConfig
import com.example.data.local.TerminalLockConfig
import com.example.ui.components.FaceEnrollmentCameraDialog
import com.example.ui.components.VoiceMethodSelectorDialog
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.RoyalBlue

@Composable
fun SettingsSecurityLockTab(
    userEmail: String,
    userDisplayName: String,
    lockConfig: TerminalLockConfig,
    onSetLockEnabled: (Boolean) -> Unit,
    onUpdateLockCredentials: (
        method: String,
        username: String?,
        password: String?,
        pin: String?,
        pattern: String?,
        voicePhrase: String?
    ) -> Unit,
    onUpdateVoiceSettings: (mode: String, phrase: String) -> Unit,
    onEnrollFacePrint: () -> Unit,
    onLockNow: () -> Unit,
    onSignOut: () -> Unit
) {
    var selectedMethod by remember(lockConfig.authMethod) { mutableStateOf(lockConfig.authMethod) }
    var usernameInput by remember(lockConfig.username) { mutableStateOf(lockConfig.username) }
    var passwordInput by remember(lockConfig.password) { mutableStateOf(lockConfig.password) }
    var pinInput by remember(lockConfig.pin) { mutableStateOf(lockConfig.pin) }
    var patternInput by remember(lockConfig.pattern) { mutableStateOf(lockConfig.pattern) }

    var showVoiceDialog by remember { mutableStateOf(false) }
    var showFaceCameraDialog by remember { mutableStateOf(false) }

    val methods = listOf(
        "password" to "اسم وباسورد",
        "pin" to "رقم PIN",
        "pattern" to "النمط",
        "face" to "بصمة الوجه",
        "voice" to "الصوت"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Lock Master Switch + Method Selector (Settings ONLY!)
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
                        Column(Modifier.weight(1f)) {
                            Text("نظام القفل والدخول (من الإعدادات فقط)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = "اختر طريقة الفتح وحدد بياناتها هنا — لن تظهر خيارات التبديل في واجهة الدخول",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = lockConfig.lockEnabled, onCheckedChange = onSetLockEnabled)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        methods.forEach { (id, label) ->
                            FilterChip(
                                selected = selectedMethod == id,
                                onClick = { selectedMethod = id },
                                label = { Text(label) },
                                leadingIcon = {
                                    val icon = when (id) {
                                        "pattern" -> Icons.Filled.Pattern
                                        "pin" -> Icons.Filled.Pin
                                        "password" -> Icons.Filled.Password
                                        "face" -> Icons.Filled.Face
                                        else -> Icons.Filled.Mic
                                    }
                                    Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                modifier = Modifier.testTag("settings_lock_method_$id")
                            )
                        }
                    }

                    when (selectedMethod) {
                        "password" -> {
                            OutlinedTextField(
                                value = usernameInput,
                                onValueChange = { usernameInput = it },
                                label = { Text("اسم المستخدم") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = passwordInput,
                                onValueChange = { passwordInput = it },
                                label = { Text("كلمة المرور") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        "pin" -> {
                            OutlinedTextField(
                                value = pinInput,
                                onValueChange = { pinInput = it },
                                label = { Text("رمز PIN (مثال: 1234)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        "pattern" -> {
                            OutlinedTextField(
                                value = patternInput,
                                onValueChange = { patternInput = it },
                                label = { Text("تسلسل النمط (0-1-2 يمثل 1-2-3)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        "face" -> {
                            Text(
                                text = if (lockConfig.faceEnrolled) {
                                    "بصمة الوجه مسجلة بتاريخ: ${lockConfig.faceEnrolledAtLabel}"
                                } else {
                                    "استخدم زر كاميرا بصمة الوجه أدناه لتسجيل وجهك أولاً."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (lockConfig.faceEnrolled) EmeraldDark else AmberGold
                            )
                        }
                        "voice" -> {
                            Text(
                                text = "العبارة الصوتية الحالية: «${lockConfig.voicePhrase}» — يمكنك ضبطها من زر الصوت أدناه.",
                                style = MaterialTheme.typography.bodySmall,
                                color = RoyalBlue
                            )
                        }
                    }

                    Button(
                        onClick = {
                            onUpdateLockCredentials(
                                selectedMethod,
                                usernameInput,
                                passwordInput,
                                pinInput,
                                patternInput,
                                lockConfig.voicePhrase
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_save_lock_method_button")
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("تفعيل وحفظ نظام القفل المختار")
                    }
                }
            }
        }

        // 2. Voice Button & Face Print Camera Button in Settings
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("أدوات البصمة الصوتية وبصمة الوجه", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                    // زر الصوت لاختيار طريقة الصوت من الإعدادات
                    Button(
                        onClick = { showVoiceDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("settings_voice_method_button")
                    ) {
                        Icon(Icons.Filled.Mic, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("زر الصوت — اختيار طريقة الصوت والميكروفون", fontWeight = FontWeight.Bold)
                    }

                    // زر كاميرا في الإعدادات لتسجيل بصمة الوجه
                    Button(
                        onClick = { showFaceCameraDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = Color(0xFF0A0F1E)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("settings_face_camera_button")
                    ) {
                        Icon(Icons.Filled.CameraAlt, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("زر كاميرا تسجيل بصمة الوجه", fontWeight = FontWeight.ExtraBold)
                    }

                    OutlinedButton(
                        onClick = onLockNow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("lock_terminal_now_button")
                    ) {
                        Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("قفل الشاشة الآن")
                    }
                }
            }
        }

        // 3. Google Account Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.AccountCircle, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(34.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(userDisplayName.ifBlank { "حساب Google متصل" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(userEmail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonAlert),
                        modifier = Modifier.testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("خروج")
                    }
                }
            }
        }
    }

    if (showVoiceDialog) {
        VoiceMethodSelectorDialog(
            initialMode = lockConfig.voiceMode,
            initialPhrase = lockConfig.voicePhrase,
            onDismiss = { showVoiceDialog = false },
            onSave = { mode, phrase ->
                onUpdateVoiceSettings(mode, phrase)
                selectedMethod = "voice"
                showVoiceDialog = false
            }
        )
    }

    if (showFaceCameraDialog) {
        FaceEnrollmentCameraDialog(
            title = "تسجيل بصمة الوجه (الكاميرا الأمامية)",
            subtitle = "ضع وجهك داخل الدائرة واضغط حفظ لاعتماد بصمة الوجه",
            confirmButtonLabel = "حفظ بصمة الوجه",
            onDismiss = { showFaceCameraDialog = false },
            onCaptured = {
                showFaceCameraDialog = false
                onEnrollFacePrint()
                selectedMethod = "face"
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SettingsThemeAndBannerTab(
    appearance: AppUiAppearance,
    loginBanner: LoginBannerConfig,
    homeCardTheme: HomeCardThemeConfig = HomeCardThemeConfig(),
    scheduledAudio: ScheduledAudioConfig = ScheduledAudioConfig(),
    onSaveAppearance: (AppUiAppearance) -> Unit,
    onSaveLoginBanner: (LoginBannerConfig) -> Unit,
    onSaveHomeCardTheme: (HomeCardThemeConfig) -> Unit = {},
    onSaveScheduledAudio: (ScheduledAudioConfig) -> Unit = {},
    onTestScheduledAudio: (ScheduledAudioConfig) -> Unit = {}
) {
    val context = LocalContext.current

    var presetId by remember(appearance.presetId) { mutableStateOf(appearance.presetId) }
    var darkTheme by remember(appearance.darkTheme) { mutableStateOf(appearance.darkTheme) }
    var primaryHex by remember(appearance.primaryHex) { mutableLongStateOf(appearance.primaryHex) }
    var accentHex by remember(appearance.accentHex) { mutableLongStateOf(appearance.accentHex) }
    var cornerRadiusDp by remember(appearance.cornerRadiusDp) { mutableIntStateOf(appearance.cornerRadiusDp) }
    var fontScale by remember(appearance.fontScale) { mutableFloatStateOf(appearance.fontScale) }

    // Home Cards Theme dropdown state
    var cardDisplayMode by remember(homeCardTheme.displayMode) { mutableStateOf(homeCardTheme.displayMode) }
    var cardStyle by remember(homeCardTheme.cardStyle) { mutableStateOf(homeCardTheme.cardStyle) }
    var cardPalette by remember(homeCardTheme.colorPalette) { mutableStateOf(homeCardTheme.colorPalette) }
    var displayModeExpanded by remember { mutableStateOf(false) }
    var cardStyleExpanded by remember { mutableStateOf(false) }
    var cardPaletteExpanded by remember { mutableStateOf(false) }

    // Login Banner & Company Contact fields
    var bannerEnabled by remember(loginBanner.enabled) { mutableStateOf(loginBanner.enabled) }
    var bannerTitle by remember(loginBanner.title) { mutableStateOf(loginBanner.title) }
    var bannerSubtitle by remember(loginBanner.subtitle) { mutableStateOf(loginBanner.subtitle) }
    var bannerPhone by remember(loginBanner.phone) { mutableStateOf(loginBanner.phone) }
    var bannerWhatsapp by remember(loginBanner.whatsapp) { mutableStateOf(loginBanner.whatsapp) }
    var bannerAddress by remember(loginBanner.address) { mutableStateOf(loginBanner.address) }
    var bannerFacebook by remember(loginBanner.facebookUrl) { mutableStateOf(loginBanner.facebookUrl) }
    var bannerTelegram by remember(loginBanner.telegramChannelUrl) { mutableStateOf(loginBanner.telegramChannelUrl) }
    var bannerPromo by remember(loginBanner.promoText) { mutableStateOf(loginBanner.promoText) }
    var bannerStyle by remember(loginBanner.styleId) { mutableStateOf(loginBanner.styleId) }

    // Scheduled Audio state
    var audioEnabled by remember(scheduledAudio.enabled) { mutableStateOf(scheduledAudio.enabled) }
    var audioText by remember(scheduledAudio.messageText) { mutableStateOf(scheduledAudio.messageText) }
    var audioIntervalMin by remember(scheduledAudio.intervalMinutes) { mutableIntStateOf(scheduledAudio.intervalMinutes) }
    var audioUriStr by remember(scheduledAudio.audioUri) { mutableStateOf(scheduledAudio.audioUri) }
    var useCustomAudioFile by remember(scheduledAudio.useCustomAudioFile) { mutableStateOf(scheduledAudio.useCustomAudioFile) }
    var intervalExpanded by remember { mutableStateOf(false) }

    val audioFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            audioUriStr = uri.toString()
            useCustomAudioFile = true
        }
    }

    val colorSwatches = listOf(0xFF1D4ED8, 0xFF047857, 0xFFB45309, 0xFF4F46E5, 0xFF0F766E, 0xFF334155, 0xFF9F1239)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Home Card Theme Builder (Dropdowns)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.DashboardCustomize, contentDescription = null, tint = EmeraldDark)
                        Spacer(Modifier.width(8.dp))
                        Text("إعداد ثيم بطاقات الشاشة الرئيسية (قوائم منسدلة)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    }

                    // Display Mode Dropdown
                    ExposedDropdownMenuBox(
                        expanded = displayModeExpanded,
                        onExpandedChange = { displayModeExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = cardDisplayMode,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("عرض البطاقات") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = displayModeExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth().testTag("home_card_display_dropdown")
                        )
                        ExposedDropdownMenu(
                            expanded = displayModeExpanded,
                            onDismissRequest = { displayModeExpanded = false }
                        ) {
                            HomeCardThemeOptions.DISPLAY_MODES.forEach { mode ->
                                DropdownMenuItem(
                                    text = { Text(mode) },
                                    onClick = {
                                        cardDisplayMode = mode
                                        displayModeExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Card Style Dropdown
                    ExposedDropdownMenuBox(
                        expanded = cardStyleExpanded,
                        onExpandedChange = { cardStyleExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = cardStyle,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("استايل البطاقات") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = cardStyleExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth().testTag("home_card_style_dropdown")
                        )
                        ExposedDropdownMenu(
                            expanded = cardStyleExpanded,
                            onDismissRequest = { cardStyleExpanded = false }
                        ) {
                            HomeCardThemeOptions.CARD_STYLES.forEach { st ->
                                DropdownMenuItem(
                                    text = { Text(st) },
                                    onClick = {
                                        cardStyle = st
                                        cardStyleExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Color Palette Dropdown
                    ExposedDropdownMenuBox(
                        expanded = cardPaletteExpanded,
                        onExpandedChange = { cardPaletteExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = cardPalette,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("ألوان البطاقات") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = cardPaletteExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth().testTag("home_card_palette_dropdown")
                        )
                        ExposedDropdownMenu(
                            expanded = cardPaletteExpanded,
                            onDismissRequest = { cardPaletteExpanded = false }
                        ) {
                            HomeCardThemeOptions.COLOR_PALETTES.forEach { pal ->
                                DropdownMenuItem(
                                    text = { Text(pal) },
                                    onClick = {
                                        cardPalette = pal
                                        cardPaletteExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            onSaveHomeCardTheme(
                                HomeCardThemeConfig(
                                    displayMode = cardDisplayMode,
                                    cardStyle = cardStyle,
                                    colorPalette = cardPalette
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_home_card_theme_button")
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("حفظ وتطبيق ثيم البطاقات الرئيسية", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 2. App-wide Theme Builder & Presets Tool
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.ColorLens, contentDescription = null, tint = RoyalBlue)
                        Spacer(Modifier.width(8.dp))
                        Text("أداة صنع وتطبيق ثيمات التطبيق", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    }

                    Text("اختر ثيم جاهز للتطبيق الفوري:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AaishaThemePresets.ALL.forEach { preset ->
                            FilterChip(
                                selected = presetId == preset.id,
                                onClick = {
                                    presetId = preset.id
                                    primaryHex = preset.primaryHex
                                    accentHex = preset.accentHex
                                    darkTheme = preset.darkByDefault
                                },
                                label = { Text(preset.name) },
                                modifier = Modifier.testTag("theme_preset_${preset.id}")
                            )
                        }
                    }

                    Text("تخصيص اللون الرئيسي:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        colorSwatches.forEach { hex ->
                            val selected = primaryHex == hex
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .clickable {
                                        presetId = "custom"
                                        primaryHex = hex
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(Icons.Filled.Check, contentDescription = "محدد", tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("الوضع الليلي الداكن (Dark Mode)")
                        Switch(checked = darkTheme, onCheckedChange = { darkTheme = it })
                    }

                    Text("انحناء البطاقات والحواف:", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(8 to "حاد", 16 to "متوازن", 24 to "دائري ناعم").forEach { (rad, label) ->
                            FilterChip(
                                selected = cornerRadiusDp == rad,
                                onClick = { cornerRadiusDp = rad },
                                label = { Text(label) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Text("مقياس الخط العام:", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0.92f to "صغير", 1.0f to "عادي", 1.12f to "كبير").forEach { (sc, label) ->
                            FilterChip(
                                selected = fontScale == sc,
                                onClick = { fontScale = sc },
                                label = { Text(label) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            onSaveAppearance(
                                AppUiAppearance(
                                    presetId = presetId,
                                    darkTheme = darkTheme,
                                    primaryHex = primaryHex,
                                    accentHex = accentHex,
                                    cornerRadiusDp = cornerRadiusDp,
                                    fontScale = fontScale,
                                    autoListenEnabled = appearance.autoListenEnabled
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(primaryHex)),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("apply_theme_button")
                    ) {
                        Icon(Icons.Filled.ColorLens, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("تطبيق وحفظ الثيم على كامل التطبيق", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 3. Scheduled Periodic Audio Message Card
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
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.VolumeUp, contentDescription = null, tint = AmberGold)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text("إعدادات الرسالة الصوتية الدورية أثناء العمل", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                                Text("تذكير صوتي آلي أو ملف صوتي مخصص كل فترة محددة", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(checked = audioEnabled, onCheckedChange = { audioEnabled = it })
                    }

                    ExposedDropdownMenuBox(
                        expanded = intervalExpanded,
                        onExpandedChange = { intervalExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = "كل $audioIntervalMin دقيقة",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("تكرار التنبيه الصوتي كل") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = intervalExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth().testTag("scheduled_audio_interval_dropdown")
                        )
                        ExposedDropdownMenu(
                            expanded = intervalExpanded,
                            onDismissRequest = { intervalExpanded = false }
                        ) {
                            HomeCardThemeOptions.AUDIO_INTERVALS_MINUTES.forEach { mins ->
                                DropdownMenuItem(
                                    text = { Text("كل $mins دقيقة") },
                                    onClick = {
                                        audioIntervalMin = mins
                                        intervalExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = audioText,
                        onValueChange = { audioText = it },
                        label = { Text("نص الرسالة الصوتية الدورية") },
                        modifier = Modifier.fillMaxWidth().testTag("scheduled_audio_text_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("تشغيل ملف صوتي مخصص بدل النطق الآلي", modifier = Modifier.weight(1f))
                        Switch(checked = useCustomAudioFile, onCheckedChange = { useCustomAudioFile = it })
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { audioFilePicker.launch(arrayOf("audio/*")) },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("pick_custom_audio_file_button")
                        ) {
                            Icon(Icons.Filled.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (audioUriStr.isBlank()) "اختيار ملف صوت" else "تغيير الملف الصوتي")
                        }
                        OutlinedButton(
                            onClick = {
                                onTestScheduledAudio(
                                    ScheduledAudioConfig(
                                        enabled = audioEnabled,
                                        messageText = audioText.trim(),
                                        intervalMinutes = audioIntervalMin,
                                        audioUri = audioUriStr,
                                        useCustomAudioFile = useCustomAudioFile
                                    )
                                )
                            },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("test_scheduled_audio_button")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = EmeraldDark, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("اختبار الصوت الآن")
                        }
                    }

                    if (audioUriStr.isNotBlank()) {
                        Text(
                            text = "تم ربط ملف صوتي مخصص ✓",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldDark,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Button(
                        onClick = {
                            onSaveScheduledAudio(
                                ScheduledAudioConfig(
                                    enabled = audioEnabled,
                                    messageText = audioText.trim(),
                                    intervalMinutes = audioIntervalMin,
                                    audioUri = audioUriStr,
                                    useCustomAudioFile = useCustomAudioFile
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_scheduled_audio_button")
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("حفظ إعدادات الرسالة الصوتية الدورية", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 4. Login Banner & Digital Company Card Info Customizer Tool
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Campaign, contentDescription = null, tint = AmberGold)
                        Spacer(Modifier.width(8.dp))
                        Text("تنسيق إعلان الدخول وبيانات التواصل (باركود الشركة)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("إظهار لوحة الإعلان في واجهة الدخول")
                        Switch(checked = bannerEnabled, onCheckedChange = { bannerEnabled = it })
                    }

                    OutlinedTextField(value = bannerTitle, onValueChange = { bannerTitle = it }, label = { Text("عنوان الإعلان الرئيسي") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = bannerSubtitle, onValueChange = { bannerSubtitle = it }, label = { Text("الوصف المختصر") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = bannerPhone, onValueChange = { bannerPhone = it }, label = { Text("هاتف") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = bannerWhatsapp, onValueChange = { bannerWhatsapp = it }, label = { Text("واتساب") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = bannerAddress, onValueChange = { bannerAddress = it }, label = { Text("عنوان الشركة / المحل (للكارت والباركود)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = bannerFacebook, onValueChange = { bannerFacebook = it }, label = { Text("رابط فيس بوك") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = bannerTelegram, onValueChange = { bannerTelegram = it }, label = { Text("قناة تليجرام") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = bannerPromo, onValueChange = { bannerPromo = it }, label = { Text("العرض الترويجي / الرسالة") }, modifier = Modifier.fillMaxWidth())

                    Text("خلفية الإعلان:", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("royal" to "ملكي", "emerald" to "زمردي", "gold" to "ذهبي", "night" to "ليلي").forEach { (id, label) ->
                            FilterChip(
                                selected = bannerStyle == id,
                                onClick = { bannerStyle = id },
                                label = { Text(label) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (bannerEnabled) {
                        val previewBrush = when (bannerStyle) {
                            "emerald" -> Brush.linearGradient(listOf(EmeraldDark, Color(0xFF064E3B)))
                            "gold" -> Brush.linearGradient(listOf(Color(0xFFB45309), Color(0xFF451A03)))
                            "night" -> Brush.linearGradient(listOf(Color(0xFF1E293B), Color(0xFF020617)))
                            else -> Brush.linearGradient(listOf(RoyalBlue, Color(0xFF1E1B4B)))
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(previewBrush, RoundedCornerShape(14.dp))
                                .padding(12.dp)
                        ) {
                            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(bannerTitle, color = Color.White, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                                Text(bannerPromo, color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
                            }
                        }
                    }

                    Button(
                        onClick = {
                            onSaveLoginBanner(
                                LoginBannerConfig(
                                    enabled = bannerEnabled,
                                    title = bannerTitle,
                                    subtitle = bannerSubtitle,
                                    phone = bannerPhone,
                                    whatsapp = bannerWhatsapp,
                                    address = bannerAddress.trim(),
                                    facebookUrl = bannerFacebook.trim(),
                                    telegramChannelUrl = bannerTelegram.trim(),
                                    promoText = bannerPromo,
                                    styleId = bannerStyle
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_login_banner_button")
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("حفظ تنسيق الإعلان وبيانات التواصل")
                    }
                }
            }
        }
    }
}
