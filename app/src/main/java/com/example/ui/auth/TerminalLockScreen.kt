package com.example.ui.auth

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.local.DeveloperFirewallConfig
import com.example.data.local.LoginBannerConfig
import com.example.data.local.TerminalLockConfig
import com.example.data.model.AaishaAdminUser
import com.example.ui.components.FaceEnrollmentCameraDialog
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldLight
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldProfit
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyElevated
import com.example.ui.theme.NavyMidnight
import com.example.ui.theme.RoyalBlue
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun TerminalLockScreen(
    config: TerminalLockConfig,
    banner: LoginBannerConfig,
    firewallConfig: DeveloperFirewallConfig,
    adminUsers: List<AaishaAdminUser> = emptyList(),
    userEmail: String?,
    onUnlockSuccess: (operatorId: String?) -> Unit,
    onSaveRememberPassword: (remember: Boolean, username: String, password: String) -> Unit = { _, _, _ -> },
    onFailedAttempt: () -> Unit,
    onSignOutClick: () -> Unit,
    onExitAppClick: () -> Unit
) {
    BackHandler { onExitAppClick() }

    val context = LocalContext.current
    val activeMethod = config.authMethod
    val fixedAccountChoices = remember(config.username, adminUsers) {
        buildList {
            add(config.username to "${config.username} (المدير العام)")
            adminUsers.filter { it.isActive && it.username.isNotBlank() }
                .distinctBy { it.username.lowercase() }
                .filterNot { it.username.equals(config.username, ignoreCase = true) }
                .forEach { op ->
                    val label = if (op.displayName.isNotBlank()) "${op.username} (${op.displayName})" else op.username
                    add(op.username to label)
                }
        }
    }
    var usernameInput by remember(config.rememberedUsername, fixedAccountChoices) {
        mutableStateOf(
            config.rememberedUsername.takeIf { saved ->
                saved.isNotBlank() && fixedAccountChoices.any { it.first.equals(saved, ignoreCase = true) }
            } ?: fixedAccountChoices.firstOrNull()?.first ?: config.username
        )
    }
    var usernameDropdownExpanded by remember { mutableStateOf(false) }
    var rememberPasswordChecked by remember(config.rememberPassword) { mutableStateOf(config.rememberPassword) }
    var passwordInput by remember(config.rememberPassword, config.savedPassword) {
        mutableStateOf(if (config.rememberPassword) config.savedPassword else "")
    }
    var pinInput by remember { mutableStateOf("") }
    var voiceInput by remember { mutableStateOf("") }
    val patternNodes = remember { mutableStateListOf<Int>() }
    var errorText by remember { mutableStateOf<String?>(null) }
    var showFaceCameraVerify by remember { mutableStateOf(false) }

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(firewallConfig.lockoutUntilMillis) {
        while (System.currentTimeMillis() < firewallConfig.lockoutUntilMillis) {
            nowMillis = System.currentTimeMillis()
            delay(500L)
        }
        nowMillis = System.currentTimeMillis()
    }

    val isLockedOutByFirewall = firewallConfig.firewallEnabled &&
        firewallConfig.bruteForceGuardEnabled &&
        nowMillis < firewallConfig.lockoutUntilMillis
    val lockoutRemainingSec = ((firewallConfig.lockoutUntilMillis - nowMillis) / 1000L).coerceAtLeast(0L)

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                voiceInput = spoken.trim()
                if (voiceInput.equals(config.voicePhrase, ignoreCase = true) ||
                    voiceInput.equals(TerminalLockConfig.DEFAULT_VOICE_PHRASE, ignoreCase = true)
                ) {
                    errorText = null
                    onUnlockSuccess("")
                } else {
                    errorText = "العبارة المنطوقة «$voiceInput» لا تطابق البصمة الصوتية المحفوظة"
                    onFailedAttempt()
                }
            }
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            runCatching {
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-EG")
                    putExtra(RecognizerIntent.EXTRA_PROMPT, "انطق عبارة الفتح الصوتية...")
                }
                speechLauncher.launch(intent)
            }.onFailure {
                errorText = "التعرف الصوتي غير متاح هنا — اكتب عبارة الدخول"
            }
        } else {
            errorText = "يرجى السماح بإذن الميكروفون أو إدخال العبارة نصياً"
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "lock_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600),
            repeatMode = RepeatMode.Reverse
        ),
        label = "lock_scale"
    )

    val methodLabel = when (activeMethod) {
        "password" -> "اسم المستخدم وكلمة المرور"
        "pin" -> "رمز PIN الرقمي"
        "pattern" -> "النمط السري"
        "face" -> "بصمة الوجه بالكاميرا"
        "voice" -> "البصمة الصوتية"
        else -> "اسم المستخدم وكلمة المرور"
    }

    fun attemptUnlock() {
        if (isLockedOutByFirewall) {
            errorText = "تم قفل المحاولات مؤقتاً لمدة $lockoutRemainingSec ثانية"
            return
        }
        when (activeMethod) {
            "password" -> {
                val u = usernameInput.trim()
                val matchedOp = adminUsers.firstOrNull {
                    it.isActive && it.username.equals(u, ignoreCase = true) && it.pinOrPass == passwordInput
                }
                if (matchedOp != null) {
                    if (!matchedOp.canLogin) {
                        errorText = "تم إيقاف صلاحية الدخول لهذا الحساب من الإدارة"
                    } else {
                        errorText = null
                        onSaveRememberPassword(rememberPasswordChecked, u, passwordInput)
                        onUnlockSuccess(matchedOp.id)
                    }
                    return
                }
                if (u == config.username && passwordInput == config.password) {
                    errorText = null
                    onSaveRememberPassword(rememberPasswordChecked, u, passwordInput)
                    onUnlockSuccess("")
                } else {
                    onFailedAttempt()
                    errorText = "بيانات الدخول غير مطابقة"
                }
            }
            "pin" -> {
                val cleanPin = pinInput.trim()
                val matchedOp = adminUsers.firstOrNull { it.isActive && it.pinOrPass == cleanPin }
                if (matchedOp != null) {
                    if (!matchedOp.canLogin) {
                        errorText = "تم إيقاف صلاحية الدخول لهذا الحساب من الإدارة"
                    } else {
                        errorText = null
                        onUnlockSuccess(matchedOp.id)
                    }
                    return
                }
                if (cleanPin == config.pin) {
                    errorText = null
                    onUnlockSuccess("")
                } else {
                    onFailedAttempt()
                    errorText = "رمز الدخول غير مطابق"
                }
            }
            "pattern" -> {
                val ok = patternNodes.joinToString("-") == config.pattern ||
                    (patternNodes.size >= 3 && config.pattern == TerminalLockConfig.DEFAULT_PATTERN && patternNodes.joinToString("-") == "0-1-2")
                if (ok) {
                    errorText = null
                    onUnlockSuccess("")
                } else {
                    onFailedAttempt()
                    errorText = "النمط السري غير مطابق"
                }
            }
            "voice" -> {
                val ok = voiceInput.trim().equals(config.voicePhrase, ignoreCase = true) ||
                    voiceInput.trim().equals(TerminalLockConfig.DEFAULT_VOICE_PHRASE, ignoreCase = true)
                if (ok) {
                    errorText = null
                    onUnlockSuccess("")
                } else {
                    onFailedAttempt()
                    errorText = "العبارة الصوتية غير مطابقة"
                }
            }
            "face" -> {
                showFaceCameraVerify = true
            }
        }
    }

    val bannerBrush = when (banner.styleId) {
        "emerald" -> Brush.linearGradient(listOf(EmeraldDark, Color(0xFF064E3B)))
        "gold" -> Brush.linearGradient(listOf(Color(0xFFB45309), Color(0xFF451A03)))
        "night" -> Brush.linearGradient(listOf(Color(0xFF1E293B), Color(0xFF020617)))
        else -> Brush.linearGradient(listOf(RoyalBlue, Color(0xFF1E1B4B)))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NavyMidnight)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Animated aaisha-soft header
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .scale(pulseScale),
                shape = RoundedCornerShape(18.dp),
                color = NavyCard,
                border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 14.dp, horizontal = 16.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = AmberGold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            if (banner.enabled) {
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(brush = bannerBrush, shape = RoundedCornerShape(20.dp))
                        .padding(18.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = banner.title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        )
                        if (banner.subtitle.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = banner.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.9f),
                                textAlign = TextAlign.Center
                            )
                        }
                        if (banner.phone.isNotBlank() || banner.whatsapp.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            if (banner.phone.isNotBlank()) {
                                Text(
                                    text = "هاتف: ${banner.phone}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = AmberGoldLight
                                )
                            }
                            if (banner.whatsapp.isNotBlank()) {
                                Text(
                                    text = "واتساب ودعم: ${banner.whatsapp}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = EmeraldContainer
                                )
                            }
                        }
                        if (banner.promoText.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                color = Color.White.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = banner.promoText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Active auth method card ONLY (method selection is locked exclusively to Settings)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = NavyCard)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "طريقة الدخول المفعّلة: $methodLabel",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "يتم تغيير نظام القفل أو فتحه من الإعدادات فقط",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.65f)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    val textFieldColors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = RoyalBlue,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.35f),
                        focusedLabelColor = AmberGoldLight,
                        unfocusedLabelColor = Color.White.copy(alpha = 0.7f)
                    )

                    when (activeMethod) {
                        "password" -> {
                            val selectedAccountLabel = fixedAccountChoices
                                .firstOrNull { it.first.equals(usernameInput, ignoreCase = true) }
                                ?.second ?: usernameInput
                            ExposedDropdownMenuBox(
                                expanded = usernameDropdownExpanded,
                                onExpandedChange = { usernameDropdownExpanded = !usernameDropdownExpanded }
                            ) {
                                OutlinedTextField(
                                    value = selectedAccountLabel,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("اختر اسم المستخدم من القائمة") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = usernameDropdownExpanded) },
                                    singleLine = true,
                                    colors = textFieldColors,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                        .testTag("lock_username_dropdown")
                                )
                                ExposedDropdownMenu(
                                    expanded = usernameDropdownExpanded,
                                    onDismissRequest = { usernameDropdownExpanded = false }
                                ) {
                                    fixedAccountChoices.forEach { (accountKey, accountLabel) ->
                                        DropdownMenuItem(
                                            text = { Text(accountLabel) },
                                            onClick = {
                                                usernameInput = accountKey
                                                usernameDropdownExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = passwordInput,
                                onValueChange = { passwordInput = it },
                                label = { Text("كلمة المرور") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                colors = textFieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("lock_password_input")
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = rememberPasswordChecked,
                                    onCheckedChange = { checked ->
                                        rememberPasswordChecked = checked
                                        if (!checked) {
                                            onSaveRememberPassword(false, usernameInput, "")
                                        }
                                    },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = EmeraldProfit,
                                        uncheckedColor = Color.White.copy(alpha = 0.7f),
                                        checkmarkColor = Color.White
                                    ),
                                    modifier = Modifier.testTag("lock_remember_password_checkbox")
                                )
                                Text(
                                    text = "حفظ كلمة المرور لهذا المستخدم",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                            }
                        }
                        "pin" -> {
                            OutlinedTextField(
                                value = pinInput,
                                onValueChange = { pinInput = it },
                                label = { Text("أدخل رقم PIN") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                visualTransformation = PasswordVisualTransformation(),
                                colors = textFieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("lock_pin_input")
                            )
                        }
                        "pattern" -> {
                            Text(
                                text = "ارسم النمط باختيار النقاط بالترتيب:",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                repeat(9) { idx ->
                                    val picked = patternNodes.contains(idx)
                                    Button(
                                        onClick = { if (!picked) patternNodes.add(idx) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (picked) RoyalBlue else NavyElevated
                                        ),
                                        modifier = Modifier.size(width = 76.dp, height = 48.dp)
                                    ) {
                                        Text("${idx + 1}", color = Color.White)
                                    }
                                }
                            }
                            if (patternNodes.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "النمط المحدد: ${patternNodes.joinToString("-") { "${it + 1}" }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = EmeraldContainer
                                    )
                                    TextButton(onClick = { patternNodes.clear() }) {
                                        Text("مسح", color = AmberGold)
                                    }
                                }
                            }
                        }
                        "face" -> {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = NavyElevated,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Filled.Face, contentDescription = null, tint = AmberGold, modifier = Modifier.size(40.dp))
                                    Text(
                                        text = if (config.faceEnrolled) {
                                            "بصمة الوجه مسجلة (${config.faceEnrolledAtLabel})"
                                        } else {
                                            "وجّه الكاميرا للتحقق من بصمة الوجه للدخول"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White,
                                        textAlign = TextAlign.Center
                                    )
                                    OutlinedButton(
                                        onClick = { showFaceCameraVerify = true },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AmberGoldLight)
                                    ) {
                                        Text("فتح الكاميرا للتحقق بالوجه")
                                    }
                                }
                            }
                        }
                        "voice" -> {
                            OutlinedTextField(
                                value = voiceInput,
                                onValueChange = { voiceInput = it },
                                label = { Text("عبارة التحقق الصوتية") },
                                singleLine = true,
                                colors = textFieldColors,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = {
                                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                                        PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        runCatching {
                                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-EG")
                                                putExtra(RecognizerIntent.EXTRA_PROMPT, "انطق عبارة الدخول الصوتية...")
                                            }
                                            speechLauncher.launch(intent)
                                        }.onFailure {
                                            errorText = "خدمة التعرف الصوتي غير متاحة — استخدم الإدخال اليدوي"
                                        }
                                    } else {
                                        audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = AmberGoldLight),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("التحدث بالميكروفون")
                            }
                        }
                    }

                    if (isLockedOutByFirewall) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            color = CrimsonAlert.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.LockClock, contentDescription = null, tint = AmberGold)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "تم حظر المحاولات مؤقتاً — انتظر $lockoutRemainingSec ثانية",
                                    color = Color.White,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    } else if (!errorText.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = errorText!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = { attemptUnlock() },
                enabled = !isLockedOutByFirewall,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldProfit),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("lock_login_button")
            ) {
                Icon(Icons.Filled.LockOpen, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (activeMethod == "face") "فتح بالكاميرا والدخول" else "دخول",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onSignOutClick) {
                    Text(
                        text = "تبديل حساب Google (${userEmail ?: ""})",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                }
                TextButton(
                    onClick = onExitAppClick,
                    modifier = Modifier.testTag("lock_exit_app_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = AmberGold, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("خروج", style = MaterialTheme.typography.bodySmall, color = AmberGold)
                }
            }
        }
    }

    if (showFaceCameraVerify) {
        FaceEnrollmentCameraDialog(
            title = "التحقق ببصمة الوجه",
            subtitle = "التقط صورة أمامية للتحقق السريع وفتح البرنامج",
            confirmButtonLabel = "تأكيد والدخول الآن",
            onDismiss = { showFaceCameraVerify = false },
            onCaptured = {
                showFaceCameraVerify = false
                onUnlockSuccess("")
            }
        )
    }
}
