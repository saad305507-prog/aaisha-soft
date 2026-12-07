package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.LicenseTrialState
import com.example.data.model.AaishaConstants
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.RoyalBlue
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

fun formatMoney(amount: Double): String {
    val nf = NumberFormat.getNumberInstance(Locale.US).apply {
        minimumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
        maximumFractionDigits = 2
    }
    return "${nf.format(amount)} ج.م"
}

fun formatQty(qty: Double): String {
    return if (qty % 1.0 == 0.0) qty.toInt().toString() else String.format(Locale.US, "%.2f", qty)
}

fun formatDateTime(millis: Long): String {
    if (millis <= 0L) return ""
    return SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.forLanguageTag("ar")).format(Date(millis))
}

fun formatDateOnly(millis: Long): String {
    if (millis <= 0L) return ""
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))
}

@Composable
fun AaishaScreenHeader(
    title: String,
    subtitle: String,
    onBackClick: (() -> Unit)? = null,
    onLockClick: (() -> Unit)? = null,
    onSettingsClick: (() -> Unit)? = null,
    onExitAppClick: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val primaryColor = MaterialTheme.colorScheme.primary
    val accentColor = MaterialTheme.colorScheme.secondary
    val headerDark = Color(0xFF0F172A)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                brush = Brush.linearGradient(listOf(primaryColor, headerDark)),
                shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 14.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (onBackClick != null) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier.testTag("header_back_to_cards_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "العودة للبطاقات",
                        tint = Color.White
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = accentColor,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "aaisha-soft",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF0A0F1E),
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                actions()

                val hasMenuItems = onSettingsClick != null || onLockClick != null || onExitAppClick != null
                if (hasMenuItems) {
                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.testTag("header_overflow_menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = "القائمة المنسدلة",
                                tint = Color.White
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            if (onSettingsClick != null) {
                                DropdownMenuItem(
                                    text = { Text("الإعدادات والتراخيص", fontWeight = FontWeight.SemiBold) },
                                    leadingIcon = {
                                        Icon(Icons.Filled.Settings, contentDescription = null, tint = AmberGold)
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onSettingsClick()
                                    },
                                    modifier = Modifier.testTag("menu_item_settings")
                                )
                            }
                            if (onLockClick != null) {
                                DropdownMenuItem(
                                    text = { Text("قفل الشاشة") },
                                    leadingIcon = {
                                        Icon(Icons.Filled.Lock, contentDescription = null, tint = RoyalBlue)
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onLockClick()
                                    },
                                    modifier = Modifier.testTag("menu_item_lock")
                                )
                            }
                            if (onExitAppClick != null) {
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("خروج من البرنامج", color = CrimsonAlert, fontWeight = FontWeight.Bold) },
                                    leadingIcon = {
                                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = CrimsonAlert)
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onExitAppClick()
                                    },
                                    modifier = Modifier.testTag("menu_item_exit")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WelcomePrayerDialog(
    displayName: String,
    onDismiss: () -> Unit
) {
    val cleanName = displayName.trim().ifBlank { "عميلنا الكريم" }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = AmberGold,
                modifier = Modifier.size(38.dp)
            )
        },
        title = {
            Text(
                text = "أهلاً وسهلاً بك يا $cleanName",
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = EmeraldDark.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "لا تنسَ الصلاة على النبي ﷺ\nاللهم صلِّ وسلم وبارك على نبينا محمد",
                        style = MaterialTheme.typography.titleMedium,
                        color = EmeraldDark,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(14.dp)
                    )
                }
                Text(
                    text = "نتمنى لك يوماً موفقاً ومبيعات مباركة مع عائشة سوفت للبرمجيات.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("welcome_prayer_confirm_button")
            ) {
                Text("اللهم صلِّ وسلم على نبينا محمد — ابدأ العمل")
            }
        }
    )
}

@Composable
fun ExitReminderDialog(
    onDismiss: () -> Unit,
    onConfirmExit: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                contentDescription = null,
                tint = RoyalBlue,
                modifier = Modifier.size(34.dp)
            )
        },
        title = {
            Text(
                text = "تذكير قبل الخروج",
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = RoyalBlue.copy(alpha = 0.10f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "شكراً لاستخدامك عائشة سوفت",
                        style = MaterialTheme.typography.titleMedium,
                        color = RoyalBlue,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(14.dp)
                    )
                }
                Text(
                    text = "تأكد من حفظ فواتيرك ومزامنة بياناتك. هل تريد الخروج من التطبيق الآن؟",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmExit,
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonAlert),
                modifier = Modifier.testTag("confirm_exit_app_button")
            ) {
                Text("خروج من البرنامج")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_exit_app_button")
            ) {
                Text("البقاء في التطبيق")
            }
        }
    )
}

@Composable
fun TrialStatusBanner(
    licenseState: LicenseTrialState,
    onOpenActivationClick: () -> Unit
) {
    if (licenseState.isActivatedAndValid && !licenseState.isExpiringSoon) return

    val bannerBg = when {
        licenseState.isLicenseExpired -> CrimsonAlert.copy(alpha = 0.16f)
        licenseState.isExpiringSoon -> AmberGold.copy(alpha = 0.22f)
        else -> AmberGold.copy(alpha = 0.16f)
    }
    val iconTint = if (licenseState.isLicenseExpired) CrimsonAlert else AmberGold

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        shape = RoundedCornerShape(12.dp),
        color = bannerBg
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.WarningAmber,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when {
                        licenseState.isLicenseExpired ->
                            "انتهى الترخيص بتاريخ ${licenseState.licenseExpiryDateText} — يرجى سرعة التجديد فوراً!"
                        licenseState.isExpiringSoon ->
                            "ينتهي الترخيص (${licenseState.licenseType}) بتاريخ ${licenseState.licenseExpiryDateText} (متبقي ${licenseState.licenseDaysRemaining} يوم) — يرجى سرعة التجديد لتفادي توقف التطبيق!"
                        licenseState.isTrialCurrentlyValid ->
                            "تجربة: متبقي ${licenseState.trialDaysRemaining} يوم • ${licenseState.trialSalesRemaining}/20 فاتورة (البيع والشراء والتقارير فقط)"
                        else ->
                            "انتهت الفترة التجريبية — يرجى تفعيل سريل البرنامج"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onOpenActivationClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (licenseState.isExpiringSoon || licenseState.isLicenseExpired) CrimsonAlert else RoyalBlue
                ),
                modifier = Modifier.testTag("trial_banner_activate_button")
            ) {
                Text(
                    text = if (licenseState.isActivated) "تجديد" else "تفعيل",
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

@Composable
fun RestrictionAlertDialog(
    message: String,
    onDismiss: () -> Unit,
    onOpenActivation: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = CrimsonAlert, modifier = Modifier.size(32.dp)) },
        title = { Text("تنبيه الصلاحيات والتفعيل", fontWeight = FontWeight.Bold, color = CrimsonAlert) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = {
                    onDismiss()
                    onOpenActivation()
                },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue)
            ) {
                Text("إدخال سريل التفعيل")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إغلاق") }
        }
    )
}

@Composable
fun ActivationSerialDialog(
    isActivated: Boolean,
    licenseState: LicenseTrialState? = null,
    onDismiss: () -> Unit,
    onActivateSerial: (String) -> Unit,
    onStartTrial: () -> Unit
) {
    var serialInput by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = EmeraldDark, modifier = Modifier.size(32.dp)) },
        title = { Text(if (isActivated) "تجديد ترخيص aaisha-soft" else "تفعيل برنامج aaisha-soft", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = when {
                        licenseState?.isLicenseExpired == true ->
                            "انتهى الترخيص بتاريخ ${licenseState.licenseExpiryDateText}. يرجى سرعة التجديد بسريل البرنامج لإعادة التشغيل."
                        isActivated && licenseState != null ->
                            "الترخيص الحالي (${licenseState.licenseType}) ينتهي بتاريخ ${licenseState.licenseExpiryDateText} (متبقي ${licenseState.licenseDaysRemaining} يوم). أدخل السريل للتجديد الفوري."
                        isActivated ->
                            "البرنامج مفعل بالكامل بجميع الصلاحيات."
                        else ->
                            "أدخل سريل التفعيل الإجباري من 11 رقماً لفتح كافة الأنظمة، أو أعد تشغيل فترة التجربة (15 يوم / 20 فاتورة بيع)."
                    },
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = serialInput,
                    onValueChange = { if (it.length <= 11) serialInput = it },
                    label = { Text("سريل التفعيل / التجديد (يُكتب للأمان)") },
                    placeholder = { Text("أدخل السريل المكون من 11 رقم") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_activation_serial_input")
                )
                if (!isActivated) {
                    OutlinedButton(
                        onClick = {
                            onStartTrial()
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("بدء / تجديد التجربة (15 يوم / 20 فاتورة)")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onActivateSerial(serialInput)
                    if (serialInput.trim() == AaishaConstants.REQUIRED_ACTIVATION_SERIAL) {
                        onDismiss()
                    }
                },
                enabled = serialInput.trim().length == 11,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                modifier = Modifier.testTag("dialog_activation_submit_button")
            ) {
                Text(if (isActivated) "تجديد بالسريل" else "تفعيل بالسريل")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
fun KpiMiniCard(
    label: String,
    value: String,
    accentColor: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AaishaEmptyState(
    title: String,
    hint: String,
    icon: ImageVector = Icons.Filled.Inbox,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                modifier = Modifier.size(44.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = hint,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun AaishaErrorCard(message: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AaishaDatePickerModal(
    initialDateMillis: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val safeInitial = if (initialDateMillis > 0L) initialDateMillis else System.currentTimeMillis()
    val localCal = remember(safeInitial) {
        Calendar.getInstance().apply { timeInMillis = safeInitial }
    }
    val initialUtcMillis = remember(safeInitial) {
        Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(
                localCal.get(Calendar.YEAR),
                localCal.get(Calendar.MONTH),
                localCal.get(Calendar.DAY_OF_MONTH)
            )
        }.timeInMillis
    }
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(
                onClick = {
                    val pickedUtc = datePickerState.selectedDateMillis
                    if (pickedUtc != null) {
                        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                            timeInMillis = pickedUtc
                        }
                        val mergedCal = Calendar.getInstance().apply {
                            timeInMillis = safeInitial
                            set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
                            set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
                            set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
                        }
                        onConfirm(mergedCal.timeInMillis)
                    } else {
                        onDismiss()
                    }
                }
            ) {
                Text("تأكيد التاريخ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    ) {
        DatePicker(state = datePickerState)
    }
}
