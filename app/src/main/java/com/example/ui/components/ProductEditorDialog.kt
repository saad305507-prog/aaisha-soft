package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AaishaCodeSequence
import com.example.data.model.AaishaConstants
import com.example.data.model.AaishaProduct
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.RoyalBlue

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ProductEditorDialog(
    initial: AaishaProduct?,
    defaultWarehouse: String = AaishaConstants.SHOP_WAREHOUSE,
    initialNameHint: String = "",
    nextAutoSku: String = "",
    hideBarcodesInInventory: Boolean = false,
    onToggleHideBarcodesInInventory: (Boolean) -> Unit = {},
    onDismiss: () -> Unit,
    onSave: (AaishaProduct, Boolean) -> Unit
) {
    val isEdit = initial != null
    var name by remember { mutableStateOf(initial?.name ?: initialNameHint) }
    val fixedSku = remember(initial?.id, nextAutoSku) {
        initial?.sku?.trim()?.takeIf { it.isNotBlank() }
            ?: nextAutoSku.trim().takeIf { it.isNotBlank() }
            ?: AaishaCodeSequence.nextSequentialCode(emptyList(), 1001)
    }

    // Default mainGroup and subGroup are fixed to "عام" / "عام" on creation
    var mainGroup by remember {
        mutableStateOf(
            initial?.mainGroup?.takeIf { it.isNotBlank() }
                ?: initial?.category?.takeIf { it.isNotBlank() }
                ?: AaishaConstants.DEFAULT_GROUP_NAME
        )
    }
    var subGroup by remember {
        mutableStateOf(
            initial?.subGroup?.takeIf { it.isNotBlank() }
                ?: AaishaConstants.DEFAULT_GROUP_NAME
        )
    }
    var mainGroupExpanded by remember { mutableStateOf(false) }
    var subGroupExpanded by remember { mutableStateOf(false) }

    var costText by remember { mutableStateOf(initial?.costPrice?.takeIf { it > 0.0 }?.toString() ?: "") }
    var sellText by remember { mutableStateOf(initial?.sellPrice?.takeIf { it > 0.0 }?.toString() ?: "") }
    var wholesaleText by remember { mutableStateOf(initial?.wholesalePrice?.takeIf { it > 0.0 }?.toString() ?: "") }
    var superWholesaleText by remember { mutableStateOf(initial?.superWholesalePrice?.takeIf { it > 0.0 }?.toString() ?: "") }
    var minSellText by remember { mutableStateOf(initial?.minSellPrice?.takeIf { it > 0.0 }?.toString() ?: "") }

    var qtyText by remember { mutableStateOf(initial?.quantity?.toString() ?: "1") }
    var minQtyText by remember { mutableStateOf(initial?.minQuantity?.toString() ?: "2") }
    var taxRateText by remember { mutableStateOf((initial?.taxRatePercent ?: 14.0).toString()) }
    var taxInclusive by remember { mutableStateOf(initial?.taxInclusive ?: false) }
    var warehouse by remember { mutableStateOf(initial?.warehouse ?: defaultWarehouse) }
    var originCountry by remember { mutableStateOf(initial?.originCountry ?: "") }
    var originCountryExpanded by remember { mutableStateOf(false) }
    var shelfLocation by remember { mutableStateOf(initial?.shelfLocation ?: "") }
    var barcodeDraft by remember { mutableStateOf("") }
    var showInnerScanner by remember { mutableStateOf(false) }
    var showBarcodeVaultModal by remember { mutableStateOf(false) }
    val barcodes = remember {
        mutableStateListOf<String>().apply {
            if (initial != null) addAll(initial.allCodes())
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isEdit) "تعديل الصنف والأسعار والباركود" else "إضافة صنف جديد",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم الصنف *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("product_editor_name_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = fixedSku,
                        onValueChange = {},
                        readOnly = true,
                        enabled = false,
                        label = { Text("كود الصنف التلقائي (ثابت)") },
                        singleLine = true,
                        trailingIcon = {
                            Icon(Icons.Filled.Lock, contentDescription = "كود الصنف مغلق للتعديل")
                        },
                        supportingText = {
                            Text("تلقائي وثابت لا يُعدّل • أضف الباركود التجاري من «باركود إضافي»")
                        },
                        modifier = Modifier
                            .weight(1.35f)
                            .testTag("product_locked_sku_input")
                    )
                    Button(
                        onClick = { showBarcodeVaultModal = true },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 54.dp)
                            .testTag("product_editor_elevated_barcode_button")
                    ) {
                        Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("باركود إضافي (${barcodes.size})", maxLines = 1, fontWeight = FontWeight.Bold)
                    }
                }

                // Main & Sub Groups (default: عام / عام)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExposedDropdownMenuBox(
                        expanded = mainGroupExpanded,
                        onExpandedChange = { mainGroupExpanded = !mainGroupExpanded },
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = mainGroup,
                            onValueChange = { mainGroup = it },
                            label = { Text("مجموعة رئيسية") },
                            singleLine = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = mainGroupExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryEditable)
                                .testTag("product_main_group_input")
                        )
                        ExposedDropdownMenu(
                            expanded = mainGroupExpanded,
                            onDismissRequest = { mainGroupExpanded = false }
                        ) {
                            AaishaConstants.MAIN_GROUPS_PRESET.forEach { grp ->
                                DropdownMenuItem(
                                    text = { Text(grp) },
                                    onClick = {
                                        mainGroup = grp
                                        mainGroupExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    ExposedDropdownMenuBox(
                        expanded = subGroupExpanded,
                        onExpandedChange = { subGroupExpanded = !subGroupExpanded },
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = subGroup,
                            onValueChange = { subGroup = it },
                            label = { Text("مجموعة فرعية") },
                            singleLine = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = subGroupExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryEditable)
                                .testTag("product_sub_group_input")
                        )
                        ExposedDropdownMenu(
                            expanded = subGroupExpanded,
                            onDismissRequest = { subGroupExpanded = false }
                        ) {
                            AaishaConstants.SUB_GROUPS_PRESET.forEach { grp ->
                                DropdownMenuItem(
                                    text = { Text(grp) },
                                    onClick = {
                                        subGroup = grp
                                        subGroupExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "الأسعار والحد الأدنى للبيع:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = RoyalBlue
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = costText,
                        onValueChange = { costText = it },
                        label = { Text("سعر الشراء") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("product_cost_price_input")
                    )
                    OutlinedTextField(
                        value = sellText,
                        onValueChange = { sellText = it },
                        label = { Text("سعر البيع *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("product_sell_price_input")
                    )
                }

                // Elevated extra barcode storage screen button right next to Price section
                OutlinedButton(
                    onClick = { showBarcodeVaultModal = true },
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("product_open_barcode_vault_near_price")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (hideBarcodesInInventory) {
                            "فتح شاشة حفظ أرقام الباركود (${barcodes.size}) • مخفية بالأصناف"
                        } else {
                            "فتح شاشة حفظ وإدارة أرقام الباركود الإضافية (${barcodes.size})"
                        },
                        maxLines = 1,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = wholesaleText,
                        onValueChange = { wholesaleText = it },
                        label = { Text("سعر الجملة") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("product_wholesale_price_input")
                    )
                    OutlinedTextField(
                        value = superWholesaleText,
                        onValueChange = { superWholesaleText = it },
                        label = { Text("جملة الجملة") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("product_super_wholesale_price_input")
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = minSellText,
                        onValueChange = { minSellText = it },
                        label = { Text("الحد الأدنى للبيع") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("product_min_sell_price_input")
                    )
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it },
                        label = { Text("الكمية") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = minQtyText,
                    onValueChange = { minQtyText = it },
                    label = { Text("الحد الأدنى للمخزون (تنبيه النقص)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = taxRateText,
                        onValueChange = { taxRateText = it },
                        label = { Text("ضريبة القيمة (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("product_tax_rate_input")
                    )
                    FilterChip(
                        selected = taxInclusive,
                        onClick = { taxInclusive = !taxInclusive },
                        label = { Text(if (taxInclusive) "شامل الضريبة" else "تُضاف الضريبة") },
                        modifier = Modifier.testTag("product_tax_inclusive_chip")
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AaishaConstants.WAREHOUSES.forEach { wh ->
                        FilterChip(
                            selected = warehouse == wh,
                            onClick = { warehouse = wh },
                            label = { Text(wh) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExposedDropdownMenuBox(
                        expanded = originCountryExpanded,
                        onExpandedChange = { originCountryExpanded = !originCountryExpanded },
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = originCountry,
                            onValueChange = { originCountry = it },
                            label = { Text("بلد المنشأ") },
                            placeholder = { Text("مثال: مصر") },
                            singleLine = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = originCountryExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryEditable)
                                .testTag("product_origin_country_input")
                        )
                        ExposedDropdownMenu(
                            expanded = originCountryExpanded,
                            onDismissRequest = { originCountryExpanded = false }
                        ) {
                            AaishaConstants.ORIGIN_COUNTRIES_PRESET.forEach { country ->
                                DropdownMenuItem(
                                    text = { Text(country) },
                                    onClick = {
                                        originCountry = country
                                        originCountryExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = shelfLocation,
                        onValueChange = { shelfLocation = it },
                        label = { Text("موقع الرف") },
                        placeholder = { Text("ممر 1 - رف 2") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("product_shelf_location_input")
                    )
                }

                Text(
                    text = "أرقام الباركود للصنف (يمكن إضافة أكثر من باركود):",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = barcodeDraft,
                        onValueChange = { barcodeDraft = it },
                        placeholder = { Text("أدخل رقم باركود...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            val clean = barcodeDraft.trim()
                            if (clean.isNotEmpty() && !barcodes.contains(clean)) {
                                barcodes.add(clean)
                                barcodeDraft = ""
                            }
                        }
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "إضافة باركود", tint = RoyalBlue)
                    }
                    IconButton(
                        onClick = {
                            showInnerScanner = true
                        },
                        modifier = Modifier.testTag("product_barcode_camera_button")
                    ) {
                        Icon(Icons.Filled.QrCodeScanner, contentDescription = "مسح باركود بالكاميرا", tint = EmeraldDark)
                    }
                }

                if (barcodes.isNotEmpty()) {
                    val prodTitle = name.trim().ifBlank { "الصنف" }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        barcodes.forEach { code ->
                            InputChip(
                                selected = false,
                                onClick = {},
                                label = { Text("$prodTitle • $code") },
                                trailingIcon = {
                                    IconButton(
                                        onClick = { barcodes.remove(code) },
                                        modifier = Modifier.size(18.dp)
                                    ) {
                                        Icon(Icons.Filled.Close, contentDescription = "حذف الباركود", modifier = Modifier.size(14.dp))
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
                    val merged = (listOf(fixedSku) + barcodes).map { it.trim() }.filter { it.isNotEmpty() }.distinct()
                    val cleanMain = mainGroup.trim().ifBlank { AaishaConstants.DEFAULT_GROUP_NAME }
                    val cleanSub = subGroup.trim().ifBlank { AaishaConstants.DEFAULT_GROUP_NAME }
                    val item = (initial ?: AaishaProduct()).copy(
                        sku = fixedSku,
                        barcodes = merged,
                        name = name.trim(),
                        category = cleanMain,
                        mainGroup = cleanMain,
                        subGroup = cleanSub,
                        costPrice = costText.trim().toDoubleOrNull() ?: 0.0,
                        sellPrice = sellText.trim().toDoubleOrNull() ?: 0.0,
                        wholesalePrice = wholesaleText.trim().toDoubleOrNull() ?: 0.0,
                        superWholesalePrice = superWholesaleText.trim().toDoubleOrNull() ?: 0.0,
                        minSellPrice = minSellText.trim().toDoubleOrNull() ?: 0.0,
                        taxRatePercent = (taxRateText.trim().toDoubleOrNull() ?: 14.0).coerceIn(0.0, 100.0),
                        taxInclusive = taxInclusive,
                        warehouse = warehouse,
                        originCountry = originCountry.trim(),
                        shelfLocation = shelfLocation.trim(),
                        quantity = qtyText.trim().toDoubleOrNull() ?: 0.0,
                        minQuantity = minQtyText.trim().toDoubleOrNull() ?: 2.0
                    )
                    onSave(item, isEdit)
                },
                enabled = name.trim().isNotEmpty(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                modifier = Modifier
                    .heightIn(min = 50.dp)
                    .testTag("save_product_dialog_button")
            ) {
                Text("حفظ الصنف", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("إلغاء") }
        }
    )

    if (showBarcodeVaultModal) {
        val mergedCurrent = (listOf(fixedSku) + barcodes)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
        BarcodeVaultDialog(
            productName = name,
            initialBarcodes = mergedCurrent,
            hideBarcodesInProductList = hideBarcodesInInventory,
            onToggleHideBarcodesInProductList = onToggleHideBarcodesInInventory,
            onDismiss = { showBarcodeVaultModal = false },
            onSaveBarcodes = { updatedList ->
                barcodes.clear()
                barcodes.addAll(updatedList)
                showBarcodeVaultModal = false
            }
        )
    }

    if (showInnerScanner) {
        AaishaBarcodeScannerDialog(
            title = "مسح باركود إضافي للصنف بالكاميرا",
            hint = "وجّه الكاميرا نحو الباركود أو أدخله يدوياً...",
            namedSampleCodes = barcodes.map { it to name.trim().ifBlank { "الصنف الحالي" } },
            onDismiss = { showInnerScanner = false },
            onScanned = { code ->
                showInnerScanner = false
                if (!barcodes.contains(code)) {
                    barcodes.add(code)
                }
            }
        )
    }
}
