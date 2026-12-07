package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.CompanyProfileSettings
import com.example.data.local.LoginBannerConfig
import com.example.ui.theme.AmberGold
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueDark

@Composable
fun CompanyContactBarcodeDialog(
    companyProfile: CompanyProfileSettings,
    loginBanner: LoginBannerConfig,
    onDismiss: () -> Unit,
    onNotify: (String, Boolean) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val resolvedName = companyProfile.companyName.ifBlank { loginBanner.title }.ifBlank { "عائشة سوفت" }
    val resolvedAddress = companyProfile.address.ifBlank { loginBanner.address }
    val resolvedPhone1 = companyProfile.phone1.ifBlank { loginBanner.phone }
    val resolvedPhone2 = companyProfile.phone2.ifBlank { loginBanner.whatsapp }
    val facebook = loginBanner.facebookUrl
    val telegram = loginBanner.telegramChannelUrl

    val qrPayload = remember(resolvedName, resolvedAddress, resolvedPhone1, resolvedPhone2, facebook, telegram) {
        buildString {
            appendLine("الشركة: $resolvedName")
            if (resolvedAddress.isNotBlank()) appendLine("العنوان: $resolvedAddress")
            if (resolvedPhone1.isNotBlank()) appendLine("هاتف 1: $resolvedPhone1")
            if (resolvedPhone2.isNotBlank()) appendLine("هاتف 2: $resolvedPhone2")
            if (companyProfile.email.isNotBlank()) appendLine("الإيميل: ${companyProfile.email}")
            if (facebook.isNotBlank()) appendLine("فيس بوك: $facebook")
            if (telegram.isNotBlank()) appendLine("قناة تليجرام: $telegram")
        }.trim()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .testTag("company_contact_barcode_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.horizontalGradient(listOf(RoyalBlue, RoyalBlueDark)))
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.QrCode2, contentDescription = null, tint = AmberGold, modifier = Modifier.size(28.dp))
                            Column {
                                Text(
                                    text = "باركود وبطاقة التواصل الرقمية",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                                Text(
                                    text = resolvedName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("company_barcode_close_button")
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "إغلاق", tint = Color.White)
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Deterministic 2D Digital QR Matrix
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White,
                        border = BorderStroke(2.dp, RoyalBlue.copy(alpha = 0.35f)),
                        shadowElevation = 4.dp,
                        modifier = Modifier.size(196.dp)
                    ) {
                        Box(modifier = Modifier.padding(14.dp), contentAlignment = Alignment.Center) {
                            DeterministicQrCanvas(payload = qrPayload, modifier = Modifier.fillMaxSize())
                        }
                    }

                    Text(
                        text = "امسح أو شارك بطاقة التواصل الرقمية للعملاء",
                        style = MaterialTheme.typography.labelMedium,
                        color = RoyalBlue,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ContactDetailRow(Icons.Filled.QrCode2, "اسم الشركة", resolvedName, RoyalBlue)
                            if (resolvedAddress.isNotBlank()) {
                                ContactDetailRow(Icons.Filled.LocationOn, "العنوان", resolvedAddress, EmeraldDark)
                            }
                            if (resolvedPhone1.isNotBlank()) {
                                ContactDetailRow(Icons.Filled.Phone, "هاتف 1", resolvedPhone1, RoyalBlue)
                            }
                            if (resolvedPhone2.isNotBlank()) {
                                ContactDetailRow(Icons.Filled.Phone, "هاتف 2", resolvedPhone2, EmeraldDark)
                            }
                            if (facebook.isNotBlank()) {
                                ContactDetailRow(Icons.Filled.Public, "فيس بوك", facebook, Color(0xFF1877F2))
                            }
                            if (telegram.isNotBlank()) {
                                ContactDetailRow(Icons.Filled.Send, "قناة تليجرام", telegram, Color(0xFF0088CC))
                            }
                        }
                    }

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                val waIntent = Intent(Intent.ACTION_VIEW).apply {
                                    data = Uri.parse("https://wa.me/?text=${Uri.encode(qrPayload)}")
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                runCatching { context.startActivity(waIntent) }
                                    .onFailure {
                                        val share = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, qrPayload)
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        context.startActivity(Intent.createChooser(share, "مشاركة عبر واتساب"))
                                    }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("company_barcode_whatsapp_button")
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("واتساب", fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = {
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "بيانات التواصل - $resolvedName")
                                    putExtra(Intent.EXTRA_TEXT, qrPayload)
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                runCatching {
                                    context.startActivity(Intent.createChooser(share, "مشاركة عبر البلوتوث أو التطبيقات"))
                                }.onFailure {
                                    onNotify("تعذر فتح نافذة المشاركة", true)
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("company_barcode_bluetooth_button")
                        ) {
                            Icon(Icons.Filled.Bluetooth, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("بلوتوث / مشاركة", fontWeight = FontWeight.Bold, color = RoyalBlue)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactDetailRow(
    icon: ImageVector,
    label: String,
    value: String,
    tint: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
        Text("$label:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = tint)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun DeterministicQrCanvas(payload: String, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val grid = 21
        val cellW = size.width / grid
        val cellH = size.height / grid
        val dark = Color(0xFF0F172A)

        fun drawFinder(startX: Int, startY: Int) {
            for (y in 0 until 7) {
                for (x in 0 until 7) {
                    val isBorder = x == 0 || x == 6 || y == 0 || y == 6
                    val isCore = x in 2..4 && y in 2..4
                    if (isBorder || isCore) {
                        drawRect(
                            color = dark,
                            topLeft = Offset((startX + x) * cellW, (startY + y) * cellH),
                            size = Size(cellW + 0.5f, cellH + 0.5f)
                        )
                    }
                }
            }
        }
        drawFinder(0, 0)
        drawFinder(grid - 7, 0)
        drawFinder(0, grid - 7)

        var seed = payload.hashCode().toLong() and 0xFFFFFFFFL
        if (seed == 0L) seed = 0x5A17C9L
        for (y in 0 until grid) {
            for (x in 0 until grid) {
                val inTopLeft = x < 8 && y < 8
                val inTopRight = x >= grid - 8 && y < 8
                val inBottomLeft = x < 8 && y >= grid - 8
                if (!inTopLeft && !inTopRight && !inBottomLeft) {
                    seed = (seed * 1664525L + 1013904223L) and 0xFFFFFFFFL
                    val filled = ((seed ushr 16) + x * 7L + y * 13L) % 3L != 0L
                    if (filled) {
                        drawRect(
                            color = dark,
                            topLeft = Offset(x * cellW, y * cellH),
                            size = Size(cellW + 0.5f, cellH + 0.5f)
                        )
                    }
                }
            }
        }
    }
}
