package com.example.ui.auth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.LicenseTrialState
import com.example.data.model.AaishaConstants
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldLight
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyMidnight
import com.example.ui.theme.RoyalBlue

@Composable
fun ActivationGateScreen(
    licenseState: LicenseTrialState,
    onActivateOrRenewSerial: (serial: String, plan: String) -> Unit,
    onStartTrial: () -> Unit,
    onLockTerminalClick: () -> Unit,
    onExitAppClick: () -> Unit
) {
    BackHandler { onExitAppClick() }
    var serialInput by remember { mutableStateOf("") }
    var selectedPlan by remember(licenseState.licenseType) { mutableStateOf(licenseState.licenseType) }
    var localError by remember { mutableStateOf<String?>(null) }

    val isExpiredStop = licenseState.isLicenseExpired

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NavyMidnight)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 540.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (isExpiredStop) CrimsonAlert.copy(alpha = 0.16f) else NavyCard,
                border = BorderStroke(
                    width = 1.5.dp,
                    color = if (isExpiredStop) CrimsonAlert else AmberGold.copy(alpha = 0.55f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = if (isExpiredStop) Icons.Filled.WarningAmber else Icons.Filled.VerifiedUser,
                        contentDescription = null,
                        tint = if (isExpiredStop) CrimsonAlert else AmberGold,
                        modifier = Modifier.size(46.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (isExpiredStop) "توقف التطبيق تماماً — انتهى الترخيص" else stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineSmall,
                        color = if (isExpiredStop) Color(0xFFFCA5A5) else Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.company_name),
                        style = MaterialTheme.typography.titleMedium,
                        color = AmberGoldLight
                    )
                    if (licenseState.isActivated) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            color = CrimsonAlert.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "تاريخ نهاية الترخيص (${licenseState.licenseType}): ${licenseState.licenseExpiryDateText}",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = licenseState.trialLockReason,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.90f),
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = NavyCard)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (isExpiredStop) "يرجى سرعة تجديد الترخيص لإعادة تشغيل التطبيق" else "التفعيل الإجباري للنظام (11 رقم)",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = "اختر مدة الاشتراك المطلوبة:",
                        style = MaterialTheme.typography.labelMedium,
                        color = AmberGoldLight
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        AaishaConstants.LICENSE_PLANS.forEach { plan ->
                            FilterChip(
                                selected = selectedPlan == plan,
                                onClick = { selectedPlan = plan },
                                label = { Text(plan, fontWeight = FontWeight.Bold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldDark,
                                    selectedLabelColor = Color.White,
                                    labelColor = Color.White.copy(alpha = 0.85f)
                                ),
                                modifier = Modifier.weight(1f).testTag("gate_plan_$plan")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = serialInput,
                        onValueChange = {
                            if (it.length <= 11) {
                                serialInput = it
                                localError = null
                            }
                        },
                        label = { Text("أدخل سريل التفعيل / التجديد (يُكتب للأمان)") },
                        leadingIcon = { Icon(Icons.Filled.Key, contentDescription = null, tint = AmberGold) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = RoyalBlue,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.35f),
                            focusedLabelColor = AmberGoldLight,
                            unfocusedLabelColor = Color.White.copy(alpha = 0.7f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("activation_serial_input")
                    )

                    if (!localError.isNullOrBlank()) {
                        Text(
                            text = localError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = CrimsonAlert
                        )
                    }

                    Button(
                        onClick = {
                            val clean = serialInput.trim()
                            if (clean.length != 11 || clean != AaishaConstants.REQUIRED_ACTIVATION_SERIAL) {
                                localError = "سريل التفعيل غير صحيح! يرجى التأكد من السريل المكون من 11 رقماً."
                            } else {
                                localError = null
                                onActivateOrRenewSerial(clean, selectedPlan)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("activation_serial_submit_button")
                    ) {
                        Icon(Icons.Filled.VerifiedUser, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isExpiredStop) "تجديد الاشتراك ($selectedPlan) وإعادة التشغيل" else "تفعيل ($selectedPlan) ودخول البرنامج",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (!isExpiredStop) {
                        OutlinedButton(
                            onClick = onStartTrial,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AmberGoldLight),
                            border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("start_trial_button")
                        ) {
                            Icon(Icons.Filled.Timer, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("بدء فترة التجربة (15 يوم / 20 فاتورة بيع)")
                        }

                        Text(
                            text = "فترة التجربة تتيح أنظمة: البيع، الشراء، والتقارير فقط. باقي الأنظمة تتطلب تفعيل الترخيص.",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.68f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = onLockTerminalClick) {
                    Text(
                        text = "العودة لشاشة قفل المحطة",
                        color = Color.White.copy(alpha = 0.7f)
                    )
                }
                TextButton(onClick = onExitAppClick) {
                    Text(
                        text = "خروج من البرنامج",
                        color = AmberGold
                    )
                }
            }
        }
    }
}
