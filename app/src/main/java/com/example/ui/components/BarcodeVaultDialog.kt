package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.RoyalBlue

/**
 * Dedicated screen/modal for saving and managing extra barcodes for a product,
 * with an option to save barcode numbers without displaying them inside the product list cards.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BarcodeVaultDialog(
    productName: String,
    initialBarcodes: List<String>,
    hideBarcodesInProductList: Boolean,
    onToggleHideBarcodesInProductList: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onSaveBarcodes: (List<String>) -> Unit
) {
    var draftCode by remember { mutableStateOf("") }
    var showCameraScanner by remember { mutableStateOf(false) }
    var hideInListState by remember(hideBarcodesInProductList) { mutableStateOf(hideBarcodesInProductList) }
    val workingBarcodes = remember(initialBarcodes) {
        mutableStateListOf<String>().apply {
            addAll(initialBarcodes.map { it.trim() }.filter { it.isNotEmpty() }.distinct())
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.QrCode2,
                contentDescription = null,
                tint = RoyalBlue,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                text = "خزنة وحفظ أرقام الباركود الإضافية",
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "الصنف: ${productName.ifBlank { "صنف جديد" }} • المحفوظ حالياً (${workingBarcodes.size})",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = RoyalBlue
                )

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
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
                                imageVector = Icons.Filled.VisibilityOff,
                                contentDescription = null,
                                tint = EmeraldDark,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "إخفاء أرقام الباركود من قائمة الأصناف",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "تُحفظ الأرقام للبحث ونقطة البيع دون عرضها في بطاقات الأصناف",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = hideInListState,
                            onCheckedChange = { checked ->
                                hideInListState = checked
                                onToggleHideBarcodesInProductList(checked)
                            },
                            modifier = Modifier.testTag("barcode_vault_hide_list_switch")
                        )
                    }
                }

                OutlinedTextField(
                    value = draftCode,
                    onValueChange = { draftCode = it },
                    label = { Text("رقم الباركود الإضافي") },
                    placeholder = { Text("اكتب أو امسح الباركود...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("barcode_vault_code_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val clean = draftCode.trim()
                            if (clean.isNotEmpty() && !workingBarcodes.contains(clean)) {
                                workingBarcodes.add(clean)
                                draftCode = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag("barcode_vault_add_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("إضافة للقائمة", maxLines = 1, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = { showCameraScanner = true },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag("barcode_vault_scan_button")
                    ) {
                        Icon(Icons.Filled.QrCodeScanner, contentDescription = null, tint = EmeraldDark, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("مسح بالكاميرا", maxLines = 1, fontWeight = FontWeight.Bold)
                    }
                }

                if (workingBarcodes.isEmpty()) {
                    Text(
                        text = "لا توجد أرقام باركود مضافة بعد.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        workingBarcodes.forEach { code ->
                            InputChip(
                                selected = false,
                                onClick = {},
                                label = { Text(code, fontWeight = FontWeight.SemiBold) },
                                trailingIcon = {
                                    IconButton(
                                        onClick = { workingBarcodes.remove(code) },
                                        modifier = Modifier.size(20.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "حذف الباركود",
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val pending = draftCode.trim()
                    if (pending.isNotEmpty() && !workingBarcodes.contains(pending)) {
                        workingBarcodes.add(pending)
                    }
                    onToggleHideBarcodesInProductList(hideInListState)
                    onSaveBarcodes(workingBarcodes.toList())
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                modifier = Modifier
                    .heightIn(min = 50.dp)
                    .testTag("barcode_vault_save_button")
            ) {
                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("حفظ أرقام الباركود", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("إغلاق")
            }
        }
    )

    if (showCameraScanner) {
        AaishaBarcodeScannerDialog(
            title = "مسح باركود لحفظه بالصنف",
            hint = "وجّه الكاميرا نحو الباركود لإضافته فوراً...",
            namedSampleCodes = workingBarcodes.map { it to productName.ifBlank { "الصنف" } },
            onDismiss = { showCameraScanner = false },
            onScanned = { code ->
                showCameraScanner = false
                if (!workingBarcodes.contains(code)) {
                    workingBarcodes.add(code)
                }
            }
        )
    }
}
