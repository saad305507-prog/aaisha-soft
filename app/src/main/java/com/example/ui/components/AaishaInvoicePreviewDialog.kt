package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.CompanyProfileSettings
import com.example.data.local.PrinterConfigSettings
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.RoyalBlue

@Composable
fun AaishaInvoicePreviewDialog(
    data: InvoicePrintData,
    companyProfile: CompanyProfileSettings,
    printerConfig: PrinterConfigSettings,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val accent = when (printerConfig.templateNumber) {
        2 -> Color(0xFF1E293B)
        3 -> EmeraldDark
        else -> RoyalBlue
    }
    val itemRows = data.itemsSummary
        .split("\n", " | ")
        .map { it.trim() }
        .filter { it.isNotBlank() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldDark)
                Column {
                    Text("معاينة فورية للفاتورة #${data.invoiceNumber}", fontWeight = FontWeight.Bold)
                    Text(
                        "${printerConfig.printType} • نموذج #${printerConfig.templateNumber} (${printerConfig.aiStyleName})",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(listOf(accent, accent.copy(alpha = 0.78f)))
                                )
                                .padding(12.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                if (companyProfile.showCompanyNameInPrint && companyProfile.companyName.isNotBlank()) {
                                    Text(
                                        companyProfile.companyName,
                                        color = Color.White,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    "${data.invoiceTitle} • رقم ${data.invoiceNumber}",
                                    color = Color.White.copy(alpha = 0.92f),
                                    style = MaterialTheme.typography.bodySmall
                                )
                                if (companyProfile.showPhone1InPrint && companyProfile.phone1.isNotBlank()) {
                                    Text(
                                        "هاتف: ${companyProfile.phone1}",
                                        color = Color.White.copy(alpha = 0.82f),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                "الطرف: ${data.partyLabel}  |  الدفع: ${data.paymentLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "التاريخ: ${data.dateText}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            itemRows.forEach { row ->
                                Text("• $row", style = MaterialTheme.typography.bodySmall)
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("المجموع", style = MaterialTheme.typography.bodySmall)
                                Text(formatMoney(data.subtotal), style = MaterialTheme.typography.bodySmall)
                            }
                            if (data.discount > 0.0) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("الخصم", style = MaterialTheme.typography.bodySmall, color = CrimsonAlert)
                                    Text("-${formatMoney(data.discount)}", style = MaterialTheme.typography.bodySmall, color = CrimsonAlert)
                                }
                            }
                            if (data.deliveryFee > 0.0) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("التوصيل", style = MaterialTheme.typography.bodySmall)
                                    Text("+${formatMoney(data.deliveryFee)}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            Surface(
                                color = accent.copy(alpha = 0.09f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("الإجمالي النهائي", fontWeight = FontWeight.Bold)
                                        Text(formatMoney(data.total), fontWeight = FontWeight.Bold, color = EmeraldDark)
                                    }
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("المدفوع: ${formatMoney(data.paidAmount)}", style = MaterialTheme.typography.labelMedium, color = RoyalBlue, fontWeight = FontWeight.Bold)
                                        Text(
                                            "الباقي: ${formatMoney(data.remainingAmount)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (data.remainingAmount > 0.001) CrimsonAlert else EmeraldDark,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 3 Instant Export & Print Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            CompanyPrintHelper.printCompanyInvoiceHtml(
                                context = context,
                                profile = companyProfile,
                                printerConfig = printerConfig,
                                data = data
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("preview_print_button")
                    ) {
                        Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("طباعة", maxLines = 1, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = {
                            CompanyPrintHelper.shareInvoiceWhatsApp(
                                context = context,
                                profile = companyProfile,
                                printerConfig = printerConfig,
                                data = data
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("preview_whatsapp_button")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("واتساب", maxLines = 1, fontWeight = FontWeight.Bold)
                    }
                }

                OutlinedButton(
                    onClick = {
                        val file = CompanyPrintHelper.generateInvoicePdfFile(
                            context = context,
                            profile = companyProfile,
                            printerConfig = printerConfig,
                            data = data
                        )
                        CompanyPrintHelper.shareInvoicePdf(context, file, data.invoiceNumber)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("preview_pdf_button")
                ) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = CrimsonAlert)
                    Spacer(Modifier.width(8.dp))
                    Text("حفظ / مشاركة الفاتورة بصيغة PDF", fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("preview_close_button")
            ) {
                Text("إغلاق")
            }
        }
    )
}
