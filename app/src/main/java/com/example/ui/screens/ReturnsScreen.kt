package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AssignmentReturn
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.CompanyProfileSettings
import com.example.data.model.AaishaConstants
import com.example.data.model.AaishaCustomer
import com.example.data.model.AaishaFinanceEntry
import com.example.data.model.AaishaProduct
import com.example.data.model.AaishaReturnRecord
import com.example.data.model.AaishaSaleTransaction
import com.example.data.model.AaishaSupplier
import com.example.data.model.UiState
import com.example.ui.components.AaishaBarcodeScannerDialog
import com.example.ui.components.AaishaEmptyState
import com.example.ui.components.AaishaErrorCard
import com.example.ui.components.AaishaScreenHeader
import com.example.ui.components.CompanyPrintHelper
import com.example.ui.components.KpiMiniCard
import com.example.ui.components.formatDateTime
import com.example.ui.components.formatMoney
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.RoyalBlue

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReturnsScreen(
    returnsState: UiState<List<AaishaReturnRecord>>,
    productsState: UiState<List<AaishaProduct>>,
    customersState: UiState<List<AaishaCustomer>>,
    suppliersState: UiState<List<AaishaSupplier>>,
    salesState: UiState<List<AaishaSaleTransaction>>,
    financeState: UiState<List<AaishaFinanceEntry>>,
    companyProfile: CompanyProfileSettings,
    onRecordProtectedReturn: (AaishaReturnRecord, AaishaProduct?, () -> Unit) -> Unit,
    onDeleteReturnRecord: (String) -> Unit,
    onNotify: (String, Boolean) -> Unit,
    onBackClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onLockClick: () -> Unit,
    onExitAppClick: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var returnType by remember { mutableStateOf(AaishaConstants.RETURN_TYPES.first()) }
    var invoiceRef by remember { mutableStateOf("") }
    var invoiceDropdownExpanded by remember { mutableStateOf(false) }
    var partyName by remember { mutableStateOf("") }
    var partyExpanded by remember { mutableStateOf(false) }
    var itemsSummary by remember { mutableStateOf("") }
    var matchedProduct by remember { mutableStateOf<AaishaProduct?>(null) }
    var amountText by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    var restockToWarehouse by remember { mutableStateOf(true) }
    var supervisorConfirmed by remember { mutableStateOf(false) }
    var showScanner by remember { mutableStateOf(false) }

    val products = (productsState as? UiState.Success)?.data ?: emptyList()
    val customers = (customersState as? UiState.Success)?.data ?: emptyList()
    val suppliers = (suppliersState as? UiState.Success)?.data ?: emptyList()
    val sales = (salesState as? UiState.Success)?.data ?: emptyList()
    val financeEntries = (financeState as? UiState.Success)?.data ?: emptyList()

    // Invoice numbers filtered by selected Customer or Supplier
    val customerInvoiceOptions = remember(sales, partyName) {
        val sorted = sales.sortedByDescending { it.saleDateMillis }
        if (partyName.isBlank()) sorted
        else sorted.filter { it.customerName.contains(partyName.trim(), ignoreCase = true) }
    }
    val supplierInvoiceOptions = remember(financeEntries, partyName) {
        val purchases = financeEntries
            .filter { it.kind == "purchase" }
            .sortedByDescending { it.entryDateMillis }
        if (partyName.isBlank()) purchases
        else purchases.filter { it.partyName.contains(partyName.trim(), ignoreCase = true) }
    }

    val quickReasons = AaishaConstants.RETURN_REASONS_PRESET

    if (showScanner) {
        AaishaBarcodeScannerDialog(
            title = "مسح باركود الصنف المرتجع",
            hint = "امسح باركود الصنف لربطه بالمخزن...",
            sampleCodes = products.flatMap { it.allCodes() },
            onDismiss = { showScanner = false },
            onScanned = { code ->
                showScanner = false
                val match = products.firstOrNull { it.matchesCodeOrName(code) }
                if (match != null) {
                    matchedProduct = match
                    itemsSummary = if (itemsSummary.isBlank()) "${match.name} × 1" else "$itemsSummary | ${match.name} × 1"
                    val unitVal = if (returnType == "مرتجع عميل") match.sellPrice else match.costPrice
                    val currentAmt = amountText.trim().toDoubleOrNull() ?: 0.0
                    amountText = (currentAmt + unitVal).toString()
                } else {
                    onNotify("لم يتم العثور على صنف بالباركود: $code", true)
                }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        AaishaScreenHeader(
            title = "مرتجعات",
            subtitle = "مرتجعات العملاء والموردين حسب الفواتير وبنود التدقيق",
            onBackClick = onBackClick,
            onLockClick = onLockClick,
            onSettingsClick = onSettingsClick,
            onExitAppClick = onExitAppClick
        )

        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("تسجيل مرتجع") },
                modifier = Modifier.testTag("returns_tab_new")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("سجل المرتجعات") },
                modifier = Modifier.testTag("returns_tab_history")
            )
        }

        if (selectedTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        AaishaConstants.RETURN_TYPES.forEach { rt ->
                            FilterChip(
                                selected = returnType == rt,
                                onClick = {
                                    returnType = rt
                                    partyName = ""
                                    invoiceRef = ""
                                },
                                label = { Text(rt) },
                                modifier = Modifier.weight(1f)
                            )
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
                            // Customer or Supplier Dropdown
                            ExposedDropdownMenuBox(
                                expanded = partyExpanded,
                                onExpandedChange = { partyExpanded = !partyExpanded }
                            ) {
                                OutlinedTextField(
                                    value = partyName,
                                    onValueChange = { partyName = it },
                                    label = { Text(if (returnType == "مرتجع عميل") "اسم العميل *" else "اسم المورد *") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = partyExpanded) },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(MenuAnchorType.PrimaryEditable)
                                        .testTag("return_party_input")
                                )
                                ExposedDropdownMenu(
                                    expanded = partyExpanded,
                                    onDismissRequest = { partyExpanded = false }
                                ) {
                                    if (returnType == "مرتجع عميل") {
                                        customers.forEach { c ->
                                            DropdownMenuItem(
                                                text = { Text("${c.name} (${c.code})") },
                                                onClick = {
                                                    partyName = c.name
                                                    partyExpanded = false
                                                }
                                            )
                                        }
                                    } else {
                                        suppliers.forEach { s ->
                                            DropdownMenuItem(
                                                text = { Text("${s.name} (${s.code})") },
                                                onClick = {
                                                    partyName = s.name
                                                    partyExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            // Invoice Number Dropdown filtered by Customer / Supplier
                            ExposedDropdownMenuBox(
                                expanded = invoiceDropdownExpanded,
                                onExpandedChange = { invoiceDropdownExpanded = !invoiceDropdownExpanded }
                            ) {
                                OutlinedTextField(
                                    value = invoiceRef,
                                    onValueChange = { invoiceRef = it },
                                    label = {
                                        Text(
                                            if (returnType == "مرتجع عميل") "اختر رقم فاتورة البيع أو اكتبه *"
                                            else "اختر رقم فاتورة الشراء أو اكتبه *"
                                        )
                                    },
                                    placeholder = { Text("قائمة فواتير الطرف المحدد...") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = invoiceDropdownExpanded) },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(MenuAnchorType.PrimaryEditable)
                                        .testTag("return_invoice_ref_input")
                                )
                                ExposedDropdownMenu(
                                    expanded = invoiceDropdownExpanded,
                                    onDismissRequest = { invoiceDropdownExpanded = false }
                                ) {
                                    if (returnType == "مرتجع عميل") {
                                        if (customerInvoiceOptions.isEmpty()) {
                                            DropdownMenuItem(
                                                text = { Text("لا توجد فواتير بيع مسجلة لهذا العميل") },
                                                onClick = { invoiceDropdownExpanded = false }
                                            )
                                        } else {
                                            customerInvoiceOptions.forEach { sale ->
                                                val invCode = sale.invoiceNumber.ifBlank { "INV-${sale.id.take(5)}" }
                                                DropdownMenuItem(
                                                    text = { Text("$invCode • ${sale.customerName} (${formatMoney(sale.total)})") },
                                                    onClick = {
                                                        invoiceRef = invCode
                                                        partyName = sale.customerName
                                                        if (sale.itemsSummary.isNotBlank()) itemsSummary = sale.itemsSummary
                                                        amountText = sale.total.toString()
                                                        invoiceDropdownExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    } else {
                                        if (supplierInvoiceOptions.isEmpty()) {
                                            DropdownMenuItem(
                                                text = { Text("لا توجد فواتير شراء مسجلة لهذا المورد") },
                                                onClick = { invoiceDropdownExpanded = false }
                                            )
                                        } else {
                                            supplierInvoiceOptions.forEach { fin ->
                                                val invCode = fin.invoiceNumber.ifBlank { fin.title.ifBlank { "PUR-${fin.id.take(5)}" } }
                                                DropdownMenuItem(
                                                    text = { Text("$invCode • ${fin.partyName} (${formatMoney(fin.amount)})") },
                                                    onClick = {
                                                        invoiceRef = invCode
                                                        if (fin.partyName.isNotBlank()) partyName = fin.partyName
                                                        if (fin.notes.isNotBlank()) itemsSummary = fin.notes
                                                        amountText = fin.amount.toString()
                                                        invoiceDropdownExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = itemsSummary,
                                    onValueChange = { itemsSummary = it },
                                    label = { Text("الأصناف والكميات المرتجعة *") },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("return_items_input")
                                )
                                IconButton(onClick = { showScanner = true }) {
                                    Icon(Icons.Filled.QrCodeScanner, contentDescription = "مسح صنف", tint = RoyalBlue)
                                }
                            }

                            OutlinedTextField(
                                value = amountText,
                                onValueChange = { amountText = it },
                                label = { Text("قيمة المرتجع الإجمالية (ج.م) *") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("return_amount_input")
                            )

                            Text("سبب الارتجاع السريع:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                quickReasons.forEach { qReason ->
                                    AssistChip(
                                        onClick = { reason = qReason },
                                        label = { Text(qReason) }
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = reason,
                                onValueChange = { reason = it },
                                label = { Text("سبب الإرجاع التفصيلي (بند تدقيق إلزامي) *") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("return_reason_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("تعديل كمية المخزن تلقائياً", fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = if (matchedProduct != null) "مرتبط بالصنف: ${matchedProduct?.name}" else "امسح الباركود لربط الصنف المخزني مباشرة",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(checked = restockToWarehouse, onCheckedChange = { restockToWarehouse = it })
                            }
                        }
                    }
                }

                // Protection & Audit Clause Card
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = AmberGold.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Security, contentDescription = null, tint = AmberGold)
                                Spacer(Modifier.width(8.dp))
                                Text("بنود حماية وضبط المرتجعات", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                            }
                            Text("1. التحقق من رقم الفاتورة الأصلية ومطابقة تاريخ الصلاحية وسلامة التغليف.", style = MaterialTheme.typography.bodySmall)
                            Text("2. توثيق سبب الإرجاع وتأكيد المسؤول يمنع المرتجعات الوهمية والتلاعب بالخزينة.", style = MaterialTheme.typography.bodySmall)
                            Text("3. يتم قيد الحركة مباشرة في الخزينة وتحديث رصيد الصنف المرتبط.", style = MaterialTheme.typography.bodySmall)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = supervisorConfirmed,
                                    onCheckedChange = { supervisorConfirmed = it },
                                    modifier = Modifier.testTag("return_supervisor_checkbox")
                                )
                                Text(
                                    text = "تأكيد المشرف: تم فحص البضاعة ومطابقة الفاتورة وبند الحماية",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                item {
                    val amount = amountText.trim().toDoubleOrNull() ?: 0.0
                    val canSave = invoiceRef.isNotBlank() &&
                        partyName.isNotBlank() &&
                        itemsSummary.isNotBlank() &&
                        reason.isNotBlank() &&
                        amount > 0.0 &&
                        supervisorConfirmed

                    Button(
                        onClick = {
                            val record = AaishaReturnRecord(
                                returnType = returnType,
                                invoiceRef = invoiceRef.trim(),
                                partyName = partyName.trim(),
                                itemsSummary = itemsSummary.trim(),
                                totalAmount = amount,
                                reason = reason.trim(),
                                restockToWarehouse = restockToWarehouse,
                                supervisorConfirmed = true
                            )
                            onRecordProtectedReturn(record, matchedProduct) {
                                invoiceRef = ""
                                partyName = ""
                                itemsSummary = ""
                                matchedProduct = null
                                amountText = ""
                                reason = ""
                                supervisorConfirmed = false
                            }
                        },
                        enabled = canSave,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("save_protected_return_button")
                    ) {
                        Icon(Icons.Filled.VerifiedUser, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("اعتماد وحفظ المرتجع", fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            when (returnsState) {
                is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                is UiState.Error -> Box(Modifier.padding(16.dp)) { AaishaErrorCard(returnsState.message) }
                is UiState.Success -> {
                    val list = remember(returnsState.data) {
                        returnsState.data.sortedByDescending { it.returnDateMillis }
                    }
                    val totalAmount = list.sumOf { it.totalAmount }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                KpiMiniCard(
                                    label = "إجمالي المرتجعات",
                                    value = "${list.size} سند",
                                    accentColor = RoyalBlue,
                                    icon = Icons.AutoMirrored.Filled.AssignmentReturn,
                                    modifier = Modifier.weight(1f)
                                )
                                KpiMiniCard(
                                    label = "قيمة المرتجعات",
                                    value = formatMoney(totalAmount),
                                    accentColor = CrimsonAlert,
                                    icon = Icons.Filled.Security,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        if (list.isEmpty()) {
                            item {
                                AaishaEmptyState(
                                    title = "لا توجد مرتجعات مسجلة",
                                    hint = "استخدم تبويب تسجيل مرتجع لتوثيق مرتجعات العملاء والموردين."
                                )
                            }
                        } else {
                            items(list, key = { it.id }) { item ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Surface(
                                                    color = (if (item.returnType == "مرتجع عميل") AmberGold else EmeraldDark).copy(alpha = 0.16f),
                                                    shape = RoundedCornerShape(8.dp)
                                                ) {
                                                    Text(
                                                        text = item.returnType,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (item.returnType == "مرتجع عميل") AmberGold else EmeraldDark,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                    )
                                                }
                                                Text("مرجع: ${item.invoiceRef}", style = MaterialTheme.typography.labelSmall, color = RoyalBlue)
                                            }
                                            Text(item.partyName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Text(item.itemsSummary, style = MaterialTheme.typography.bodySmall)
                                            Text("السبب: ${item.reason}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(formatDateTime(item.returnDateMillis), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = formatMoney(item.totalAmount),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = CrimsonAlert,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            Row {
                                                IconButton(
                                                    onClick = {
                                                        CompanyPrintHelper.printCompanyInvoiceHtml(
                                                            context = context,
                                                            profile = companyProfile,
                                                            invoiceTitle = "سند ${item.returnType}",
                                                            invoiceNumber = item.invoiceRef,
                                                            partyLabel = item.partyName,
                                                            paymentLabel = "الخزينة الرئيسية",
                                                            itemsSummary = item.itemsSummary,
                                                            subtotal = item.totalAmount,
                                                            discount = 0.0,
                                                            deliveryFee = 0.0,
                                                            total = item.totalAmount,
                                                            extraNotes = "سبب الارتجاع: ${item.reason}"
                                                        )
                                                    }
                                                ) {
                                                    Icon(Icons.Filled.Print, contentDescription = "طباعة سند المرتجع", tint = RoyalBlue)
                                                }
                                                IconButton(onClick = { onDeleteReturnRecord(item.id) }) {
                                                    Icon(Icons.Filled.Delete, contentDescription = "حذف", tint = CrimsonAlert)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
