package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AssignmentReturn
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CompanyProfileSettings
import com.example.data.local.PrinterConfigSettings
import com.example.data.model.AaishaCodeSequence
import com.example.data.model.AaishaConstants
import com.example.data.model.AaishaCustomer
import com.example.data.model.AaishaFinanceEntry
import com.example.data.model.AaishaProduct
import com.example.data.model.AaishaSupplier
import com.example.data.model.PurchaseLineItem
import com.example.data.model.UiState
import com.example.ui.components.AaishaBarcodeScannerDialog
import com.example.ui.components.AaishaDatePickerModal
import com.example.ui.components.AaishaInvoicePreviewDialog
import com.example.ui.components.AaishaScreenHeader
import com.example.ui.components.InvoicePrintData
import com.example.ui.components.ProductEditorDialog
import com.example.ui.components.formatDateOnly
import com.example.ui.components.formatDateTime
import com.example.ui.components.formatMoney
import com.example.ui.components.formatQty
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.RoyalBlue
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PurchasesReturnsScreen(
    productsState: UiState<List<AaishaProduct>>,
    suppliersState: UiState<List<AaishaSupplier>>,
    customersState: UiState<List<AaishaCustomer>>,
    financeState: UiState<List<AaishaFinanceEntry>> = UiState.Success(emptyList()),
    companyProfile: CompanyProfileSettings,
    printerConfig: PrinterConfigSettings,
    onSaveProduct: (AaishaProduct, Boolean) -> Unit = { _, _ -> },
    onSaveSupplierInline: (AaishaSupplier, (AaishaSupplier) -> Unit) -> Unit = { _, _ -> },
    onSaveCustomerInline: (AaishaCustomer, (AaishaCustomer) -> Unit) -> Unit = { _, _ -> },
    onSaveInvoice: (
        isReturn: Boolean,
        partyName: String,
        items: List<PurchaseLineItem>,
        notes: String,
        invoiceDateMillis: Long,
        paidAmount: Double,
        onDone: (AaishaFinanceEntry) -> Unit
    ) -> Unit,
    onUpdateInvoiceDate: (entryId: String, newDateMillis: Long) -> Unit = { _, _ -> },
    onNotify: (String, Boolean) -> Unit,
    onBackClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onLockClick: () -> Unit,
    onExitAppClick: () -> Unit
) {
    var isReturn by remember { mutableStateOf(false) }
    var partyName by remember { mutableStateOf("") }
    var partyDropdownExpanded by remember { mutableStateOf(false) }
    var notesText by remember { mutableStateOf("") }
    var paidText by remember { mutableStateOf("") }
    var paidManuallyEdited by remember { mutableStateOf(false) }
    var invoiceDateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showInvoiceDatePicker by remember { mutableStateOf(false) }
    var editingEntryForDate by remember { mutableStateOf<AaishaFinanceEntry?>(null) }

    var lineName by remember { mutableStateOf("") }
    var linePriceText by remember { mutableStateOf("") }
    var lineQtyText by remember { mutableStateOf("1") }
    val lines = remember { mutableStateListOf<PurchaseLineItem>() }
    var showScanner by remember { mutableStateOf(false) }
    var showAddProductDialog by remember { mutableStateOf(false) }
    var showAddPartyDialog by remember { mutableStateOf(false) }
    var previewInvoiceData by remember { mutableStateOf<InvoicePrintData?>(null) }

    val products = (productsState as? UiState.Success)?.data ?: emptyList()
    val suppliers = (suppliersState as? UiState.Success)?.data ?: emptyList()
    val customers = (customersState as? UiState.Success)?.data ?: emptyList()
    val financeEntries = (financeState as? UiState.Success)?.data ?: emptyList()
    val netTotal = lines.sumOf { it.unitPrice * it.quantity }
    val effectivePaid = if (paidManuallyEdited && paidText.isNotBlank()) {
        (paidText.trim().toDoubleOrNull() ?: 0.0).coerceIn(0.0, netTotal)
    } else {
        netTotal
    }
    val remainingAmount = (netTotal - effectivePaid).coerceAtLeast(0.0)

    val nextAutoSku = remember(products) {
        AaishaCodeSequence.nextSequentialCode(products.map { it.sku }, 1001)
    }
    val targetKind = if (isReturn) "return" else "purchase"
    val nextAutoInvoiceNumber = remember(financeEntries, isReturn) {
        val codes = financeEntries
            .filter { it.kind == targetKind }
            .mapNotNull { entry ->
                entry.invoiceNumber.ifBlank {
                    Regex("(\\d+)").findAll(entry.title).lastOrNull()?.value ?: ""
                }.takeIf { it.isNotBlank() }
            }
        AaishaCodeSequence.nextNumericInvoiceCode(codes, 1001)
    }
    val recentPurchaseInvoices = remember(financeEntries) {
        financeEntries
            .filter { it.kind == "purchase" || it.kind == "return" }
            .sortedByDescending { it.entryDateMillis }
            .take(8)
    }

    if (showScanner) {
        AaishaBarcodeScannerDialog(
            title = if (isReturn) "مسح باركود للمرتجع" else "مسح باركود للمشتريات",
            hint = "امسح أو ابحث باسم الصنف أو الباركود...",
            namedSampleCodes = products.flatMap { p -> p.allCodes().map { c -> c to p.name } },
            onDismiss = { showScanner = false },
            onScanned = { code ->
                showScanner = false
                val match = products.firstOrNull { it.matchesCodeOrName(code) }
                if (match != null) {
                    lineName = match.name
                    linePriceText = (if (isReturn) match.sellPrice else match.costPrice).toString()
                } else {
                    onNotify("لا يوجد صنف مسجل بالباركود: $code — يمكنك إضافته من زر «صنف جديد»", true)
                }
            }
        )
    }

    if (showAddProductDialog) {
        ProductEditorDialog(
            initial = null,
            defaultWarehouse = AaishaConstants.SHOP_WAREHOUSE,
            initialNameHint = lineName.trim(),
            nextAutoSku = nextAutoSku,
            onDismiss = { showAddProductDialog = false },
            onSave = { product, isEdit ->
                onSaveProduct(product, isEdit)
                lineName = product.name
                linePriceText = (if (isReturn) product.sellPrice else product.costPrice).toString()
                showAddProductDialog = false
            }
        )
    }

    if (showAddPartyDialog) {
        InlineAddPartyDialog(
            isReturnCustomer = isReturn,
            nextCode = if (isReturn) {
                AaishaCodeSequence.nextSequentialCode(customers.map { it.code }, 1001)
            } else {
                AaishaCodeSequence.nextSequentialCode(suppliers.map { it.code }, 1001)
            },
            onDismiss = { showAddPartyDialog = false },
            onSaveSupplier = { sup ->
                onSaveSupplierInline(sup) { saved -> partyName = saved.name }
                showAddPartyDialog = false
            },
            onSaveCustomer = { cust ->
                onSaveCustomerInline(cust) { saved -> partyName = saved.name }
                showAddPartyDialog = false
            }
        )
    }

    if (showInvoiceDatePicker) {
        AaishaDatePickerModal(
            initialDateMillis = invoiceDateMillis,
            onDismiss = { showInvoiceDatePicker = false },
            onConfirm = { pickedMillis ->
                invoiceDateMillis = pickedMillis
                showInvoiceDatePicker = false
            }
        )
    }

    editingEntryForDate?.let { targetEntry ->
        AaishaDatePickerModal(
            initialDateMillis = targetEntry.entryDateMillis,
            onDismiss = { editingEntryForDate = null },
            onConfirm = { pickedMillis ->
                onUpdateInvoiceDate(targetEntry.id, pickedMillis)
                editingEntryForDate = null
            }
        )
    }

    previewInvoiceData?.let { data ->
        AaishaInvoicePreviewDialog(
            data = data,
            companyProfile = companyProfile,
            printerConfig = printerConfig,
            onDismiss = { previewInvoiceData = null }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        AaishaScreenHeader(
            title = "المشتريات السريعة",
            subtitle = "تسجيل فواتير الموردين ومرتجعات العملاء مع الباركود",
            onBackClick = onBackClick,
            onLockClick = onLockClick,
            onSettingsClick = onSettingsClick,
            onExitAppClick = onExitAppClick
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilterChip(
                        selected = !isReturn,
                        onClick = {
                            isReturn = false
                            partyName = ""
                        },
                        label = { Text("فاتورة مشتريات") },
                        leadingIcon = { Icon(Icons.Filled.Receipt, contentDescription = null) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = isReturn,
                        onClick = {
                            isReturn = true
                            partyName = ""
                        },
                        label = { Text("مرتجع عميل") },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.AssignmentReturn, contentDescription = null) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Compact Invoice # + Date Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = RoyalBlue.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("purchase_locked_invoice_number_input")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Filled.Lock, contentDescription = "رقم الفاتورة مغلق", tint = RoyalBlue, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = "فاتورة $nextAutoInvoiceNumber",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = RoyalBlue
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = { showInvoiceDatePicker = true },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .heightIn(min = 42.dp)
                                    .testTag("purchase_edit_invoice_date_button")
                            ) {
                                Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = formatDateOnly(invoiceDateMillis),
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.testTag("purchase_selected_invoice_date_text")
                                )
                            }
                        }

                        // Party Selector + Adjacent Inline Add Button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ExposedDropdownMenuBox(
                                expanded = partyDropdownExpanded,
                                onExpandedChange = { partyDropdownExpanded = !partyDropdownExpanded },
                                modifier = Modifier.weight(1f)
                            ) {
                                OutlinedTextField(
                                    value = partyName,
                                    onValueChange = { partyName = it },
                                    label = { Text(if (isReturn) "اسم العميل" else "اسم المورد") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = partyDropdownExpanded) },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(MenuAnchorType.PrimaryEditable)
                                )
                                ExposedDropdownMenu(
                                    expanded = partyDropdownExpanded,
                                    onDismissRequest = { partyDropdownExpanded = false }
                                ) {
                                    if (isReturn) {
                                        customers.forEach { c ->
                                            DropdownMenuItem(
                                                text = { Text("${c.name} (${c.code})") },
                                                onClick = {
                                                    partyName = c.name
                                                    partyDropdownExpanded = false
                                                }
                                            )
                                        }
                                    } else {
                                        suppliers.forEach { s ->
                                            DropdownMenuItem(
                                                text = { Text("${s.name} (${s.code})") },
                                                onClick = {
                                                    partyName = s.name
                                                    partyDropdownExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = { showAddPartyDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                modifier = Modifier
                                    .height(54.dp)
                                    .testTag("purchases_add_party_button")
                            ) {
                                Icon(
                                    Icons.Filled.PersonAdd,
                                    contentDescription = if (isReturn) "إضافة عميل جديد" else "إضافة مورد جديد",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        OutlinedTextField(
                            value = notesText,
                            onValueChange = { notesText = it },
                            label = { Text("ملاحظات الفاتورة (اختياري)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Add line item card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("إضافة بند للفاتورة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            IconButton(onClick = { showScanner = true }) {
                                Icon(Icons.Filled.QrCodeScanner, contentDescription = "مسح باركود", tint = RoyalBlue)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = lineName,
                                onValueChange = { lineName = it },
                                label = { Text("ابحث عن صنف أو اكتب اسمه *") },
                                placeholder = { Text("اكتب أول حروف اسم الصنف أو الباركود...") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("purchase_line_name_input")
                            )
                            Button(
                                onClick = { showAddProductDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier
                                    .height(54.dp)
                                    .testTag("purchases_add_new_product_button")
                            ) {
                                Icon(Icons.Filled.AddBox, contentDescription = "إضافة صنف جديد", modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("صنف جديد", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                        }

                        if (lineName.trim().isNotEmpty()) {
                            val matchingSuggestions = remember(products, lineName) {
                                val q = lineName.trim()
                                products
                                    .filter { it.matchesCodeOrName(q) }
                                    .sortedWith(
                                        compareByDescending<AaishaProduct> { it.name.startsWith(q, ignoreCase = true) }
                                            .thenByDescending { it.name.contains(q, ignoreCase = true) }
                                            .thenBy { it.name }
                                    )
                                    .take(15)
                            }
                            if (matchingSuggestions.isNotEmpty()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.25f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("purchases_live_search_results_card")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 260.dp)
                                            .verticalScroll(rememberScrollState())
                                            .padding(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "الأصناف المطابقة (${matchingSuggestions.size}) — اضغط لاختيار الصنف:",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = RoyalBlue
                                        )
                                        matchingSuggestions.forEach { prod ->
                                            val wholesaleShown = if (prod.wholesalePrice > 0.0) prod.wholesalePrice else prod.sellPrice
                                            Surface(
                                                color = RoyalBlue.copy(alpha = 0.07f),
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        lineName = prod.name
                                                        linePriceText = (if (isReturn) prod.sellPrice else prod.costPrice).toString()
                                                    }
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = prod.name,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        Text(
                                                            text = "متاح: ${formatQty(prod.quantity)}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Text(
                                                            text = "البيع: ${formatMoney(prod.sellPrice)}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = EmeraldDark,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                        Text(
                                                            text = "• الجملة: ${formatMoney(wholesaleShown)}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = RoyalBlue,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                        Text(
                                                            text = "• شراء: ${formatMoney(prod.costPrice)}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = linePriceText,
                                onValueChange = { linePriceText = it },
                                label = { Text(if (isReturn) "السعر" else "سعر التكلفة") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = lineQtyText,
                                onValueChange = { lineQtyText = it },
                                label = { Text("الكمية") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                val price = linePriceText.trim().toDoubleOrNull() ?: 0.0
                                val qty = lineQtyText.trim().toDoubleOrNull() ?: 0.0
                                if (lineName.trim().isNotEmpty() && qty > 0.0) {
                                    lines.add(PurchaseLineItem(lineName.trim(), price, qty))
                                    lineName = ""
                                    linePriceText = ""
                                    lineQtyText = "1"
                                }
                            },
                            enabled = lineName.trim().isNotEmpty() && (lineQtyText.trim().toDoubleOrNull() ?: 0.0) > 0.0,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("add_purchase_line_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("إضافة الصنف للقائمة")
                        }
                    }
                }
            }

            if (lines.isNotEmpty()) {
                itemsIndexed(lines) { index, item ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(item.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                IconButton(onClick = { lines.removeAt(index) }, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.Filled.Delete, contentDescription = "إزالة", tint = CrimsonAlert)
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("السعر: ${formatMoney(item.unitPrice)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("الكمية: ${formatQty(item.quantity)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                Text("الإجمالي: ${formatMoney(item.unitPrice * item.quantity)}", style = MaterialTheme.typography.bodySmall, color = RoyalBlue, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }

            // Paid / Remaining / Total Card + Save & Print
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = EmeraldDark.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(Modifier.padding(8.dp)) {
                                    Text("الإجمالي", style = MaterialTheme.typography.labelSmall)
                                    Text(formatMoney(netTotal), style = MaterialTheme.typography.titleSmall, color = if (isReturn) AmberGold else EmeraldDark, fontWeight = FontWeight.ExtraBold)
                                }
                            }

                            OutlinedTextField(
                                value = if (paidManuallyEdited) paidText else String.format(Locale.US, "%.0f", effectivePaid),
                                onValueChange = {
                                    paidText = it
                                    paidManuallyEdited = true
                                },
                                label = { Text("المدفوع") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier
                                    .weight(1.1f)
                                    .testTag("purchase_paid_amount_input")
                            )

                            Surface(
                                color = if (remainingAmount > 0.001) CrimsonAlert.copy(alpha = 0.09f) else RoyalBlue.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(Modifier.padding(8.dp)) {
                                    Text("الباقي", style = MaterialTheme.typography.labelSmall)
                                    Text(
                                        text = formatMoney(remainingAmount),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (remainingAmount > 0.001) CrimsonAlert else RoyalBlue,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    val summary = lines.joinToString("\n") {
                                        "${it.name} (${formatQty(it.quantity)}) × ${formatMoney(it.unitPrice)} = ${formatMoney(it.unitPrice * it.quantity)}"
                                    }
                                    previewInvoiceData = InvoicePrintData(
                                        invoiceTitle = if (isReturn) "سند مرتجع عميل" else "فاتورة مشتريات مورد",
                                        invoiceNumber = nextAutoInvoiceNumber,
                                        partyLabel = partyName.ifBlank { if (isReturn) "عميل" else "مورد عام" },
                                        paymentLabel = "الخزينة الرئيسية",
                                        itemsSummary = summary,
                                        subtotal = netTotal,
                                        total = netTotal,
                                        paidAmount = effectivePaid,
                                        remainingAmount = remainingAmount,
                                        dateText = formatDateTime(invoiceDateMillis),
                                        extraNotes = notesText
                                    )
                                },
                                enabled = lines.isNotEmpty(),
                                modifier = Modifier.height(50.dp).testTag("print_purchase_invoice_button")
                            ) {
                                Icon(Icons.Filled.Print, contentDescription = "معاينة وطباعة الفاتورة")
                            }
                            Button(
                                onClick = {
                                    onSaveInvoice(
                                        isReturn,
                                        partyName,
                                        lines.toList(),
                                        notesText,
                                        invoiceDateMillis,
                                        effectivePaid
                                    ) { savedEntry ->
                                        lines.clear()
                                        notesText = ""
                                        paidText = ""
                                        paidManuallyEdited = false
                                        invoiceDateMillis = System.currentTimeMillis()
                                        previewInvoiceData = InvoicePrintData(
                                            invoiceTitle = if (isReturn) "سند مرتجع عميل" else "فاتورة مشتريات مورد",
                                            invoiceNumber = savedEntry.invoiceNumber,
                                            partyLabel = savedEntry.partyName,
                                            paymentLabel = savedEntry.vault,
                                            itemsSummary = savedEntry.notes,
                                            subtotal = savedEntry.amount,
                                            total = savedEntry.amount,
                                            paidAmount = savedEntry.paidAmount,
                                            remainingAmount = savedEntry.remainingAmount,
                                            dateText = formatDateTime(savedEntry.entryDateMillis)
                                        )
                                    }
                                },
                                enabled = lines.isNotEmpty(),
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("save_purchase_return_button")
                            ) {
                                Icon(Icons.Filled.Save, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (isReturn) "حفظ مرتجع العميل" else "حفظ المشتريات")
                            }
                        }
                    }
                }
            }

            if (recentPurchaseInvoices.isNotEmpty()) {
                item {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("أحدث فواتير المشتريات والمرتجعات (${recentPurchaseInvoices.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }
                items(recentPurchaseInvoices, key = { it.id }) { entry ->
                    val invNum = entry.invoiceNumber.ifBlank {
                        Regex("(\\d+)").findAll(entry.title).lastOrNull()?.value ?: entry.id.take(5)
                    }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Surface(
                                        color = (if (entry.kind == "return") AmberGold else RoyalBlue).copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = invNum,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (entry.kind == "return") AmberGold else RoyalBlue,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(
                                        text = entry.partyName.ifBlank { entry.title },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (entry.notes.isNotBlank()) {
                                    Text(
                                        text = entry.notes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (entry.remainingAmount > 0.001) {
                                    Text(
                                        text = "مدفوع: ${formatMoney(entry.paidAmount)} • باقي: ${formatMoney(entry.remainingAmount)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CrimsonAlert,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Text(
                                    text = "التاريخ: ${formatDateTime(entry.entryDateMillis)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RoyalBlue,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text(
                                text = formatMoney(entry.amount),
                                style = MaterialTheme.typography.titleMedium,
                                color = if (entry.kind == "return") AmberGold else EmeraldDark,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(
                                onClick = { editingEntryForDate = entry },
                                modifier = Modifier.testTag("purchase_edit_existing_date_${entry.id}")
                            ) {
                                Icon(Icons.Filled.EditCalendar, contentDescription = "تعديل تاريخ الفاتورة", tint = AmberGold)
                            }
                            IconButton(
                                onClick = {
                                    previewInvoiceData = InvoicePrintData(
                                        invoiceTitle = if (entry.kind == "return") "سند مرتجع عميل" else "فاتورة مشتريات مورد",
                                        invoiceNumber = invNum,
                                        partyLabel = entry.partyName.ifBlank { "مورد" },
                                        paymentLabel = entry.vault.ifBlank { "الخزينة الرئيسية" },
                                        itemsSummary = entry.notes.ifBlank { entry.title },
                                        subtotal = entry.amount,
                                        total = entry.amount,
                                        paidAmount = if (entry.paidAmount > 0.0 || entry.remainingAmount > 0.0) entry.paidAmount else entry.amount,
                                        remainingAmount = entry.remainingAmount,
                                        dateText = formatDateTime(entry.entryDateMillis)
                                    )
                                }
                            ) {
                                Icon(Icons.Filled.Print, contentDescription = "معاينة وطباعة الفاتورة", tint = RoyalBlue)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InlineAddPartyDialog(
    isReturnCustomer: Boolean,
    nextCode: String,
    onDismiss: () -> Unit,
    onSaveSupplier: (AaishaSupplier) -> Unit,
    onSaveCustomer: (AaishaCustomer) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var balanceText by remember { mutableStateOf("0") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (isReturnCustomer) "إضافة عميل جديد سريع" else "إضافة مورد جديد سريع",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = nextCode,
                    onValueChange = {},
                    readOnly = true,
                    enabled = false,
                    label = { Text("الكود التلقائي (ثابت)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(if (isReturnCustomer) "اسم العميل *" else "اسم المورد *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("inline_party_name_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("رقم الهاتف") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = balanceText,
                    onValueChange = { balanceText = it },
                    label = { Text("الرصيد الافتتاحي") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = name.trim()
                    val bal = balanceText.trim().toDoubleOrNull() ?: 0.0
                    if (clean.isNotEmpty()) {
                        if (isReturnCustomer) {
                            onSaveCustomer(
                                AaishaCustomer(
                                    code = nextCode,
                                    name = clean,
                                    phone = phone.trim(),
                                    pricingType = "قطاعي",
                                    openingBalance = bal.coerceAtLeast(0.0)
                                )
                            )
                        } else {
                            onSaveSupplier(
                                AaishaSupplier(
                                    code = nextCode,
                                    name = clean,
                                    phone = phone.trim(),
                                    balance = bal
                                )
                            )
                        }
                    }
                },
                enabled = name.trim().isNotEmpty(),
                modifier = Modifier.testTag("inline_party_save_button")
            ) {
                Text("حفظ واختيار")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}
