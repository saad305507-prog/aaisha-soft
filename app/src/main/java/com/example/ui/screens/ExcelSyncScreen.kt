package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.ViewColumn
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ExcelWorkbookCodec
import com.example.data.local.ParsedWorkbook
import com.example.data.model.AaishaConstants
import com.example.data.model.AaishaCustomer
import com.example.data.model.AaishaProduct
import com.example.data.model.AaishaSupplier
import com.example.data.model.UiState
import com.example.ui.components.AaishaScreenHeader
import com.example.ui.theme.AmberGold
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.RoyalBlue
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class ExcelEntityType(val labelAr: String, val sheetTitle: String) {
    PRODUCTS("الأصناف", "الأصناف"),
    CUSTOMERS("العملاء", "العملاء"),
    SUPPLIERS("الموردون", "الموردون")
}

private data class ExcelColumnDef(
    val key: String,
    val labelAr: String,
    val aliases: List<String>,
    val defaultSelected: Boolean = true
)

private val PRODUCT_COLUMNS = listOf(
    ExcelColumnDef("name", "اسم الصنف *", listOf("الاسم", "اسم الصنف", "الصنف", "name", "product")),
    ExcelColumnDef("sku", "الباركود / الكود", listOf("باركود", "الباركود", "الكود", "sku", "barcode", "code")),
    ExcelColumnDef("mainGroup", "المجموعة الرئيسية", listOf("رئيسية", "المجموعة الرئيسية", "التصنيف", "group", "category")),
    ExcelColumnDef("subGroup", "المجموعة الفرعية", listOf("فرعية", "المجموعة الفرعية", "subgroup")),
    ExcelColumnDef("costPrice", "سعر الشراء", listOf("شراء", "سعر الشراء", "التكلفة", "cost")),
    ExcelColumnDef("sellPrice", "سعر البيع", listOf("بيع", "سعر البيع", "قطاعي", "sell", "price")),
    ExcelColumnDef("wholesalePrice", "سعر الجملة", listOf("جملة", "سعر الجملة", "wholesale")),
    ExcelColumnDef("superWholesalePrice", "جملة الجملة", listOf("جملة الجملة", "super")),
    ExcelColumnDef("minSellPrice", "الحد الأدنى للبيع", listOf("الحد الادني", "الحد الأدنى", "minprice", "min_sell")),
    ExcelColumnDef("quantity", "الكمية", listOf("الكمية", "الرصيد", "qty", "quantity")),
    ExcelColumnDef("minQuantity", "حد التنبيه", listOf("تنبيه", "الحد الادني للمخزون", "min_qty"), defaultSelected = false),
    ExcelColumnDef("warehouse", "المخزن", listOf("المخزن", "warehouse"), defaultSelected = false)
)

private val CUSTOMER_COLUMNS = listOf(
    ExcelColumnDef("code", "الكود التلقائي", listOf("كود", "الكود", "code")),
    ExcelColumnDef("name", "اسم العميل *", listOf("الاسم", "اسم العميل", "العميل", "name", "customer")),
    ExcelColumnDef("phone", "الهاتف", listOf("الهاتف", "تليفون", "موبايل", "phone", "mobile")),
    ExcelColumnDef("pricingType", "فئة التسعير", listOf("التسعير", "فئة التسعير", "الفئة", "pricing")),
    ExcelColumnDef("openingBalance", "الرصيد", listOf("الرصيد", "المديونية", "balance"))
)

private val SUPPLIER_COLUMNS = listOf(
    ExcelColumnDef("code", "الكود التلقائي", listOf("كود", "الكود", "code")),
    ExcelColumnDef("name", "اسم المورد *", listOf("الاسم", "اسم المورد", "المورد", "name", "supplier")),
    ExcelColumnDef("phone", "الهاتف", listOf("الهاتف", "تليفون", "موبايل", "phone", "mobile")),
    ExcelColumnDef("address", "العنوان", listOf("العنوان", "address")),
    ExcelColumnDef("balance", "الرصيد", listOf("الرصيد", "balance"))
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExcelSyncScreen(
    productsState: UiState<List<AaishaProduct>>,
    customersState: UiState<List<AaishaCustomer>>,
    suppliersState: UiState<List<AaishaSupplier>>,
    onImportProducts: (List<AaishaProduct>, (Int) -> Unit) -> Unit,
    onImportCustomers: (List<AaishaCustomer>, (Int) -> Unit) -> Unit,
    onImportSuppliers: (List<AaishaSupplier>, (Int) -> Unit) -> Unit,
    onNotify: (String, Boolean) -> Unit,
    onBackClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onLockClick: () -> Unit,
    onExitAppClick: () -> Unit
) {
    BackHandler { onBackClick() }

    val context = LocalContext.current
    var selectedEntity by remember { mutableStateOf(ExcelEntityType.PRODUCTS) }
    var activeModeTab by remember { mutableIntStateOf(0) } // 0 = Import, 1 = Export
    var exportAsXlsx by remember { mutableStateOf(true) }

    val products = (productsState as? UiState.Success)?.data ?: emptyList()
    val customers = (customersState as? UiState.Success)?.data ?: emptyList()
    val suppliers = (suppliersState as? UiState.Success)?.data ?: emptyList()

    var workbook by remember { mutableStateOf<ParsedWorkbook?>(null) }
    var selectedFileName by remember { mutableStateOf("") }
    var selectedSheetIdx by remember { mutableIntStateOf(0) }
    var sheetDropdownExpanded by remember { mutableStateOf(false) }

    // Target key -> source column header (empty = ignored)
    val columnMappings = remember { mutableStateMapOf<String, String>() }
    val exportSelectedCols = remember { mutableStateMapOf<String, Boolean>() }

    val activeColumnDefs = when (selectedEntity) {
        ExcelEntityType.PRODUCTS -> PRODUCT_COLUMNS
        ExcelEntityType.CUSTOMERS -> CUSTOMER_COLUMNS
        ExcelEntityType.SUPPLIERS -> SUPPLIER_COLUMNS
    }

    fun autoMapHeaders(headers: List<String>, defs: List<ExcelColumnDef>) {
        columnMappings.clear()
        defs.forEach { def ->
            val matched = headers.firstOrNull { h ->
                val normH = h.trim().lowercase()
                def.aliases.any { alias -> normH.contains(alias.lowercase()) }
            }
            if (matched != null) {
                columnMappings[def.key] = matched
            }
        }
    }

    val openExcelLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val fileLabel = uri.lastPathSegment?.substringAfterLast('/') ?: "sheet.xlsx"
                val parsed = context.contentResolver.openInputStream(uri)?.use { stream ->
                    ExcelWorkbookCodec.parseFromStream(stream, fileLabel)
                }
                if (parsed != null) {
                    workbook = parsed
                    selectedFileName = fileLabel
                    selectedSheetIdx = 0
                    val firstSheet = parsed.sheets.firstOrNull()
                    if (firstSheet != null) {
                        autoMapHeaders(firstSheet.headers, activeColumnDefs)
                    }
                    onNotify("تمت قراءة الشيت (${parsed.sourceFormat}) بنجاح", false)
                }
            } catch (e: Exception) {
                onNotify("تعذرت قراءة ملف الإكسل: ${e.localizedMessage}", true)
            }
        }
    }

    val exportExcelLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(
            if (exportAsXlsx) "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" else "text/csv"
        )
    ) { uri ->
        if (uri != null) {
            try {
                val chosenDefs = activeColumnDefs.filter {
                    exportSelectedCols[it.key] ?: it.defaultSelected
                }.ifEmpty { activeColumnDefs }

                val headers = chosenDefs.map { it.labelAr.removeSuffix(" *") }
                val rows = when (selectedEntity) {
                    ExcelEntityType.PRODUCTS -> products.map { p ->
                        chosenDefs.map { col ->
                            when (col.key) {
                                "name" -> p.name
                                "sku" -> p.allCodes().joinToString(" | ")
                                "mainGroup" -> p.mainGroup
                                "subGroup" -> p.subGroup
                                "costPrice" -> p.costPrice.toString()
                                "sellPrice" -> p.sellPrice.toString()
                                "wholesalePrice" -> p.wholesalePrice.toString()
                                "superWholesalePrice" -> p.superWholesalePrice.toString()
                                "minSellPrice" -> p.minSellPrice.toString()
                                "quantity" -> p.quantity.toString()
                                "minQuantity" -> p.minQuantity.toString()
                                "warehouse" -> p.warehouse
                                else -> ""
                            }
                        }
                    }
                    ExcelEntityType.CUSTOMERS -> customers.map { c ->
                        chosenDefs.map { col ->
                            when (col.key) {
                                "code" -> c.code
                                "name" -> c.name
                                "phone" -> c.phone
                                "pricingType" -> c.pricingType
                                "openingBalance" -> c.openingBalance.toString()
                                else -> ""
                            }
                        }
                    }
                    ExcelEntityType.SUPPLIERS -> suppliers.map { s ->
                        chosenDefs.map { col ->
                            when (col.key) {
                                "code" -> s.code
                                "name" -> s.name
                                "phone" -> s.phone
                                "address" -> s.address
                                "balance" -> s.balance.toString()
                                else -> ""
                            }
                        }
                    }
                }

                context.contentResolver.openOutputStream(uri)?.use { out ->
                    if (exportAsXlsx) {
                        ExcelWorkbookCodec.writeXlsx(out, selectedEntity.sheetTitle, headers, rows)
                    } else {
                        ExcelWorkbookCodec.writeCsv(out, headers, rows)
                    }
                }
                onNotify("تم تصدير ${rows.size} سجل إلى ملف ${if (exportAsXlsx) "XLSX" else "CSV"} بنجاح", false)
            } catch (e: Exception) {
                onNotify("فشل التصدير: ${e.localizedMessage}", true)
            }
        }
    }

    val currentSheet = workbook?.sheets?.getOrNull(selectedSheetIdx)

    Column(modifier = Modifier.fillMaxSize()) {
        AaishaScreenHeader(
            title = "إكسل استيراد وتصدير",
            subtitle = "معاينة الشيت واختيار الأعمدة المنسق للأصناف والعملاء والموردين",
            onBackClick = onBackClick,
            onLockClick = onLockClick,
            onSettingsClick = onSettingsClick,
            onExitAppClick = onExitAppClick
        )

        // Entity Selector Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ExcelEntityType.entries.forEach { entity ->
                FilterChip(
                    selected = selectedEntity == entity,
                    onClick = {
                        selectedEntity = entity
                        val defs = when (entity) {
                            ExcelEntityType.PRODUCTS -> PRODUCT_COLUMNS
                            ExcelEntityType.CUSTOMERS -> CUSTOMER_COLUMNS
                            ExcelEntityType.SUPPLIERS -> SUPPLIER_COLUMNS
                        }
                        currentSheet?.let { autoMapHeaders(it.headers, defs) }
                    },
                    label = { Text(entity.labelAr, fontWeight = FontWeight.Bold) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("excel_entity_${entity.name}")
                )
            }
        }

        TabRow(selectedTabIndex = activeModeTab) {
            Tab(
                selected = activeModeTab == 0,
                onClick = { activeModeTab = 0 },
                text = { Text("استيراد من إكسل", fontWeight = FontWeight.Bold) },
                modifier = Modifier.testTag("excel_tab_import")
            )
            Tab(
                selected = activeModeTab == 1,
                onClick = { activeModeTab = 1 },
                text = { Text("تصدير إكسل منسق", fontWeight = FontWeight.Bold) },
                modifier = Modifier.testTag("excel_tab_export")
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (activeModeTab == 0) {
                // IMPORT TAB
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("1) اختر ملف الإكسل (.xlsx أو .csv)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Button(
                                onClick = {
                                    openExcelLauncher.launch(
                                        arrayOf(
                                            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                            "application/vnd.ms-excel",
                                            "text/csv",
                                            "text/comma-separated-values",
                                            "*/*"
                                        )
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("excel_pick_file_button")
                            ) {
                                Icon(Icons.Filled.FileUpload, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("اختيار شيت إكسل من الجهاز")
                            }
                            if (selectedFileName.isNotBlank() && workbook != null) {
                                Text(
                                    text = "الملف: $selectedFileName (${workbook!!.sourceFormat} • ${workbook!!.sheets.size} شيت)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EmeraldDark,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                if (workbook != null && currentSheet != null) {
                    // Sheet Selector + Detected Column Names
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.TableChart, contentDescription = null, tint = AmberGold)
                                    Spacer(Modifier.width(8.dp))
                                    Text("2) الشيت وأسماء الأعمدة المكتشفة (${currentSheet.rows.size} صف)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }

                                if (workbook!!.sheets.size > 1) {
                                    ExposedDropdownMenuBox(
                                        expanded = sheetDropdownExpanded,
                                        onExpandedChange = { sheetDropdownExpanded = !sheetDropdownExpanded }
                                    ) {
                                        OutlinedTextField(
                                            value = "${currentSheet.name} (${currentSheet.rows.size} صف)",
                                            onValueChange = {},
                                            readOnly = true,
                                            label = { Text("اختر ورقة العمل (Sheet)") },
                                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = sheetDropdownExpanded) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                        )
                                        ExposedDropdownMenu(
                                            expanded = sheetDropdownExpanded,
                                            onDismissRequest = { sheetDropdownExpanded = false }
                                        ) {
                                            workbook!!.sheets.forEachIndexed { idx, sheet ->
                                                DropdownMenuItem(
                                                    text = { Text("${sheet.name} (${sheet.rows.size} صف)") },
                                                    onClick = {
                                                        selectedSheetIdx = idx
                                                        sheetDropdownExpanded = false
                                                        autoMapHeaders(sheet.headers, activeColumnDefs)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                Text("الأعمدة الموجودة بالشيت:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    currentSheet.headers.forEach { header ->
                                        Surface(
                                            color = RoyalBlue.copy(alpha = 0.1f),
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.25f))
                                        ) {
                                            Text(
                                                text = header,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = RoyalBlue,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }

                                // Formatted Preview of First 5 Rows
                                if (currentSheet.rows.isNotEmpty()) {
                                    Text("معاينة سريعة للبيانات (أول ${minOf(5, currentSheet.rows.size)} صفوف):", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            currentSheet.headers.forEach { h ->
                                                Surface(color = RoyalBlue.copy(alpha = 0.16f), shape = RoundedCornerShape(6.dp)) {
                                                    Text(
                                                        text = h,
                                                        fontWeight = FontWeight.Bold,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier
                                                            .width(108.dp)
                                                            .padding(6.dp)
                                                    )
                                                }
                                            }
                                        }
                                        currentSheet.rows.take(5).forEach { r ->
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                currentSheet.headers.indices.forEach { colIdx ->
                                                    Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f), shape = RoundedCornerShape(6.dp)) {
                                                        Text(
                                                            text = r.getOrNull(colIdx).orEmpty(),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier
                                                                .width(108.dp)
                                                                .padding(6.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Formatted Column Mapping Card
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.ViewColumn, contentDescription = null, tint = EmeraldDark)
                                    Spacer(Modifier.width(8.dp))
                                    Text("3) الاختيار المنسق وربط الأعمدة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }

                                activeColumnDefs.filter {
                                    // Customer & Supplier codes are locked sequential 1001+, so don't override them
                                    !(selectedEntity != ExcelEntityType.PRODUCTS && it.key == "code")
                                }.forEach { def ->
                                    var expanded by remember(def.key) { mutableStateOf(false) }
                                    val chosenHeader = columnMappings[def.key] ?: ""
                                    ExposedDropdownMenuBox(
                                        expanded = expanded,
                                        onExpandedChange = { expanded = !expanded }
                                    ) {
                                        OutlinedTextField(
                                            value = chosenHeader.ifBlank { "— تجاهل / افتراضي —" },
                                            onValueChange = {},
                                            readOnly = true,
                                            label = { Text(def.labelAr) },
                                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                        )
                                        ExposedDropdownMenu(
                                            expanded = expanded,
                                            onDismissRequest = { expanded = false }
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("— تجاهل / افتراضي —") },
                                                onClick = {
                                                    columnMappings.remove(def.key)
                                                    expanded = false
                                                }
                                            )
                                            currentSheet.headers.forEach { header ->
                                                DropdownMenuItem(
                                                    text = { Text(header) },
                                                    onClick = {
                                                        columnMappings[def.key] = header
                                                        expanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                val nameHeader = columnMappings["name"].orEmpty()
                                Button(
                                    onClick = {
                                        val idxMap = currentSheet.headers.withIndex().associate { (i, h) -> h to i }
                                        fun cell(row: List<String>, targetKey: String): String {
                                            val h = columnMappings[targetKey] ?: return ""
                                            val i = idxMap[h] ?: return ""
                                            return row.getOrNull(i)?.trim().orEmpty()
                                        }
                                        when (selectedEntity) {
                                            ExcelEntityType.PRODUCTS -> {
                                                val parsed = currentSheet.rows.mapNotNull { row ->
                                                    val pName = cell(row, "name")
                                                    if (pName.isBlank()) return@mapNotNull null
                                                    val rawCode = cell(row, "sku")
                                                    val codeList = rawCode.split("|", ",", ";").map { it.trim() }.filter { it.isNotEmpty() }
                                                    val sku = codeList.firstOrNull().orEmpty()
                                                    val mainG = cell(row, "mainGroup").ifBlank { AaishaConstants.DEFAULT_GROUP_NAME }
                                                    val subG = cell(row, "subGroup").ifBlank { AaishaConstants.DEFAULT_GROUP_NAME }
                                                    val whRaw = cell(row, "warehouse")
                                                    val wh = if (whRaw in AaishaConstants.WAREHOUSES) whRaw else AaishaConstants.SHOP_WAREHOUSE
                                                    AaishaProduct(
                                                        sku = sku,
                                                        barcodes = codeList,
                                                        name = pName,
                                                        category = mainG,
                                                        mainGroup = mainG,
                                                        subGroup = subG,
                                                        costPrice = cell(row, "costPrice").toDoubleOrNull() ?: 0.0,
                                                        sellPrice = cell(row, "sellPrice").toDoubleOrNull() ?: 0.0,
                                                        wholesalePrice = cell(row, "wholesalePrice").toDoubleOrNull() ?: 0.0,
                                                        superWholesalePrice = cell(row, "superWholesalePrice").toDoubleOrNull() ?: 0.0,
                                                        minSellPrice = cell(row, "minSellPrice").toDoubleOrNull() ?: 0.0,
                                                        warehouse = wh,
                                                        quantity = cell(row, "quantity").toDoubleOrNull() ?: 0.0,
                                                        minQuantity = cell(row, "minQuantity").toDoubleOrNull() ?: 2.0
                                                    )
                                                }
                                                onImportProducts(parsed) { }
                                            }
                                            ExcelEntityType.CUSTOMERS -> {
                                                val parsed = currentSheet.rows.mapNotNull { row ->
                                                    val cName = cell(row, "name")
                                                    if (cName.isBlank()) return@mapNotNull null
                                                    val ptRaw = cell(row, "pricingType")
                                                    val pt = if (ptRaw in AaishaConstants.PRICING_TYPES) ptRaw else "قطاعي"
                                                    AaishaCustomer(
                                                        name = cName,
                                                        phone = cell(row, "phone"),
                                                        pricingType = pt,
                                                        openingBalance = cell(row, "openingBalance").toDoubleOrNull() ?: 0.0
                                                    )
                                                }
                                                onImportCustomers(parsed) { }
                                            }
                                            ExcelEntityType.SUPPLIERS -> {
                                                val parsed = currentSheet.rows.mapNotNull { row ->
                                                    val sName = cell(row, "name")
                                                    if (sName.isBlank()) return@mapNotNull null
                                                    AaishaSupplier(
                                                        name = sName,
                                                        phone = cell(row, "phone"),
                                                        address = cell(row, "address"),
                                                        balance = cell(row, "balance").toDoubleOrNull() ?: 0.0
                                                    )
                                                }
                                                onImportSuppliers(parsed) { }
                                            }
                                        }
                                    },
                                    enabled = nameHeader.isNotBlank() && currentSheet.rows.isNotEmpty(),
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("excel_confirm_import_button")
                                ) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("اعتماد الاستيراد (${currentSheet.rows.size} صف)", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            } else {
                // EXPORT TAB
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("اختر الأعمدة المطلوب تصديرها (${selectedEntity.labelAr})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                activeColumnDefs.forEach { col ->
                                    val checked = exportSelectedCols[col.key] ?: col.defaultSelected
                                    FilterChip(
                                        selected = checked,
                                        onClick = { exportSelectedCols[col.key] = !checked },
                                        label = { Text(col.labelAr.removeSuffix(" *")) }
                                    )
                                }
                            }

                            HorizontalDivider()

                            Text("صيغة الملف:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = exportAsXlsx,
                                    onClick = { exportAsXlsx = true },
                                    label = { Text("ملف إكسل (.xlsx)") },
                                    modifier = Modifier.weight(1f)
                                )
                                FilterChip(
                                    selected = !exportAsXlsx,
                                    onClick = { exportAsXlsx = false },
                                    label = { Text("جدول CSV (.csv)") },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            val totalCount = when (selectedEntity) {
                                ExcelEntityType.PRODUCTS -> products.size
                                ExcelEntityType.CUSTOMERS -> customers.size
                                ExcelEntityType.SUPPLIERS -> suppliers.size
                            }

                            Button(
                                onClick = {
                                    val stamp = SimpleDateFormat("yyyy-MM-dd_HH-mm", Locale.US).format(Date())
                                    val ext = if (exportAsXlsx) "xlsx" else "csv"
                                    exportExcelLauncher.launch("aaisha_${selectedEntity.name.lowercase()}_$stamp.$ext")
                                },
                                enabled = totalCount > 0,
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("excel_export_file_button")
                            ) {
                                Icon(Icons.Filled.FileDownload, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("تصدير ${selectedEntity.labelAr} ($totalCount سجل)", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
