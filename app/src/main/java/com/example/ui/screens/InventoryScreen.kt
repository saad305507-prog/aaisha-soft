package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material.icons.filled.Warehouse
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AaishaCodeSequence
import com.example.data.model.AaishaConstants
import com.example.data.model.AaishaProduct
import com.example.data.model.UiState
import com.example.ui.components.AaishaBarcodeScannerDialog
import com.example.ui.components.AaishaEmptyState
import com.example.ui.components.AaishaErrorCard
import com.example.ui.components.AaishaScreenHeader
import com.example.ui.components.KpiMiniCard
import com.example.ui.components.ProductEditorDialog
import com.example.ui.components.formatMoney
import com.example.ui.components.formatQty
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.RoyalBlue

import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import com.example.ui.components.BarcodeVaultDialog

@Composable
fun InventoryScreen(
    productsState: UiState<List<AaishaProduct>>,
    filteredProducts: List<AaishaProduct>,
    searchQuery: String,
    selectedWarehouse: String,
    statusFilter: String,
    hideBarcodesInInventory: Boolean,
    onToggleHideBarcodesInInventory: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectWarehouse: (String) -> Unit,
    onStatusFilterChange: (String) -> Unit,
    onViewProduct: (AaishaProduct) -> Unit,
    onSaveProduct: (AaishaProduct, Boolean) -> Unit,
    onSaveBarcodesForProduct: (AaishaProduct, List<String>) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onTransferStock: (productId: String, fromWh: String, toWh: String, qty: Double) -> Unit,
    onOpenStocktakingClick: () -> Unit = {},
    onOpenExcelSyncClick: () -> Unit = {},
    onBackClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onLockClick: () -> Unit,
    onExitAppClick: () -> Unit
) {
    var showTransferDialog by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<AaishaProduct?>(null) }
    var showAddProductDialog by remember { mutableStateOf(false) }
    var showSearchScanner by remember { mutableStateOf(false) }
    var quickBarcodeVaultTarget by remember { mutableStateOf<AaishaProduct?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        AaishaScreenHeader(
            title = "المخازن والباركود",
            subtitle = "الأصناف، التسعير الخماسي، الجرد، واستيراد إكسل",
            onBackClick = onBackClick,
            onLockClick = onLockClick,
            onSettingsClick = onSettingsClick,
            onExitAppClick = onExitAppClick,
            actions = {
                IconButton(
                    onClick = { showAddProductDialog = true },
                    modifier = Modifier.testTag("add_product_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "إضافة صنف", tint = Color.White)
                }
            }
        )

        when (productsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                Box(modifier = Modifier.padding(16.dp)) {
                    AaishaErrorCard(productsState.message)
                }
            }
            is UiState.Success -> {
                val allProducts = productsState.data
                val warehouseItems = remember(allProducts, selectedWarehouse) {
                    if (selectedWarehouse == "الكل" || selectedWarehouse.isBlank()) {
                        allProducts
                    } else {
                        allProducts.filter { it.warehouse == selectedWarehouse }
                    }
                }
                val filteredItems = filteredProducts

                val totalSell = warehouseItems.sumOf { it.totalSell }
                val totalCost = warehouseItems.sumOf { it.totalCost }
                val expectedProfit = totalSell - totalCost
                val marginPct = if (totalSell <= 0.0) 0.0 else (expectedProfit / totalSell) * 100.0

                if (showSearchScanner) {
                    AaishaBarcodeScannerDialog(
                        title = "بحث عن صنف بالباركود",
                        hint = "امسح أو اكتب اسم الصنف أو الباركود...",
                        namedSampleCodes = allProducts.flatMap { p -> p.allCodes().map { c -> c to p.name } },
                        onDismiss = { showSearchScanner = false },
                        onScanned = { code ->
                            showSearchScanner = false
                            onSearchQueryChange(code)
                        }
                    )
                }

                if (quickBarcodeVaultTarget != null) {
                    val target = quickBarcodeVaultTarget!!
                    BarcodeVaultDialog(
                        productName = target.name,
                        initialBarcodes = target.allCodes(),
                        hideBarcodesInProductList = hideBarcodesInInventory,
                        onToggleHideBarcodesInProductList = onToggleHideBarcodesInInventory,
                        onDismiss = { quickBarcodeVaultTarget = null },
                        onSaveBarcodes = { updatedCodes ->
                            onSaveBarcodesForProduct(target, updatedCodes)
                            quickBarcodeVaultTarget = null
                        }
                    )
                }

                // Pinned Real-Time Search Bar at the Top of Product Screen
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    shadowElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            placeholder = { Text("ابحث باسم الصنف أو الباركود لحظياً...") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = "بحث الأصناف",
                                    tint = RoyalBlue
                                )
                            },
                            trailingIcon = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(
                                            onClick = { onSearchQueryChange("") },
                                            modifier = Modifier.testTag("inventory_search_clear_button")
                                        ) {
                                            Icon(Icons.Filled.Close, contentDescription = "مسح البحث")
                                        }
                                    }
                                    IconButton(
                                        onClick = { showSearchScanner = true },
                                        modifier = Modifier.testTag("inventory_search_scan_button")
                                    ) {
                                        Icon(Icons.Filled.QrCodeScanner, contentDescription = "مسح باركود", tint = RoyalBlue)
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("inventory_search_input")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (searchQuery.isBlank()) {
                                    "إجمالي المعروض: ${filteredItems.size} صنف"
                                } else {
                                    "نتائج البحث المباشر لـ «${searchQuery.trim()}»: ${filteredItems.size} صنف"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (searchQuery.isNotBlank()) RoyalBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Warehouse Selector
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            (listOf("الكل") + AaishaConstants.WAREHOUSES).forEach { wh ->
                                FilterChip(
                                    selected = selectedWarehouse == wh,
                                    onClick = { onSelectWarehouse(wh) },
                                    label = { Text(if (wh == "الكل") "كل المخازن" else wh) },
                                    leadingIcon = {
                                        Icon(Icons.Filled.Warehouse, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                    modifier = Modifier.testTag("wh_chip_$wh")
                                )
                            }
                        }
                    }

                    // KPI Grid (2x2)
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                KpiMiniCard(
                                    label = "قيمة البيع",
                                    value = formatMoney(totalSell),
                                    accentColor = RoyalBlue,
                                    icon = Icons.Filled.Payments,
                                    modifier = Modifier.weight(1f)
                                )
                                KpiMiniCard(
                                    label = "إجمالي التكلفة",
                                    value = formatMoney(totalCost),
                                    accentColor = AmberGold,
                                    icon = Icons.Filled.Inventory2,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                KpiMiniCard(
                                    label = "الربح المتوقع",
                                    value = formatMoney(expectedProfit),
                                    accentColor = EmeraldDark,
                                    icon = Icons.AutoMirrored.Filled.TrendingUp,
                                    modifier = Modifier.weight(1f)
                                )
                                KpiMiniCard(
                                    label = "هامش الربح",
                                    value = String.format(java.util.Locale.US, "%.1f%%", marginPct),
                                    accentColor = RoyalBlue,
                                    icon = Icons.Filled.Percent,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Action rows: wide well-padded buttons so Arabic words fit comfortably
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { showTransferDialog = true },
                                    enabled = allProducts.isNotEmpty(),
                                    colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 52.dp)
                                        .testTag("open_transfer_modal_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.CompareArrows, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("تحويل بين المخازن", maxLines = 1, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { showAddProductDialog = true },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 52.dp)
                                        .testTag("open_add_product_button")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("إضافة صنف جديد", maxLines = 1, fontWeight = FontWeight.Bold)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onOpenStocktakingClick,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 52.dp)
                                        .testTag("inventory_open_stocktaking_button")
                                ) {
                                    Icon(Icons.Filled.FactCheck, contentDescription = null, modifier = Modifier.size(18.dp), tint = EmeraldDark)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("الجرد الأوتوماتيك", maxLines = 1, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = onOpenExcelSyncClick,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 52.dp)
                                        .testTag("inventory_open_excel_button")
                                ) {
                                    Icon(Icons.Filled.TableView, contentDescription = null, modifier = Modifier.size(18.dp), tint = RoyalBlue)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("استيراد وتصدير إكسل", maxLines = 1, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Stock Status Filter + Hide Barcodes Option
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AaishaConstants.STOCK_FILTERS.forEach { st ->
                                FilterChip(
                                    selected = statusFilter == st,
                                    onClick = { onStatusFilterChange(st) },
                                    label = { Text(st) },
                                    modifier = Modifier.testTag("stock_filter_$st")
                                )
                            }
                            FilterChip(
                                selected = hideBarcodesInInventory,
                                onClick = { onToggleHideBarcodesInInventory(!hideBarcodesInInventory) },
                                label = { Text(if (hideBarcodesInInventory) "الباركود مخفي" else "إخفاء الباركودات") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (hideBarcodesInInventory) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier.testTag("inventory_toggle_hide_barcodes")
                            )
                        }
                    }

                    if (filteredItems.isEmpty()) {
                        item {
                            AaishaEmptyState(
                                title = "لا توجد أصناف مطابقة",
                                hint = "أضف صنفاً جديداً أو غيّر المخزن أو فلتر البحث."
                            )
                        }
                    } else {
                        items(filteredItems, key = { it.id }) { prod ->
                            ProductCard(
                                product = prod,
                                hideBarcodesInList = hideBarcodesInInventory,
                                onView = { onViewProduct(prod) },
                                onOpenBarcodeVault = { quickBarcodeVaultTarget = prod },
                                onEdit = { editingProduct = prod },
                                onDelete = { onDeleteProduct(prod.id) }
                            )
                        }
                    }
                }

                if (showTransferDialog && allProducts.isNotEmpty()) {
                    TransferStockDialog(
                        products = allProducts,
                        defaultFromWarehouse = if (selectedWarehouse in AaishaConstants.WAREHOUSES) {
                            selectedWarehouse
                        } else {
                            AaishaConstants.SHOP_WAREHOUSE
                        },
                        onDismiss = { showTransferDialog = false },
                        onConfirm = { productId, fromWh, toWh, qty ->
                            onTransferStock(productId, fromWh, toWh, qty)
                            showTransferDialog = false
                        }
                    )
                }
            }
        }
    }

    val allProductsForCode = (productsState as? UiState.Success)?.data ?: emptyList()
    val nextAutoSku = remember(allProductsForCode) {
        AaishaCodeSequence.nextSequentialCode(allProductsForCode.map { it.sku }, 1001)
    }

    if (showAddProductDialog || editingProduct != null) {
        ProductEditorDialog(
            initial = editingProduct,
            defaultWarehouse = if (selectedWarehouse in AaishaConstants.WAREHOUSES) {
                selectedWarehouse
            } else {
                AaishaConstants.SHOP_WAREHOUSE
            },
            nextAutoSku = nextAutoSku,
            hideBarcodesInInventory = hideBarcodesInInventory,
            onToggleHideBarcodesInInventory = onToggleHideBarcodesInInventory,
            onDismiss = {
                showAddProductDialog = false
                editingProduct = null
            },
            onSave = { product, isEdit ->
                onSaveProduct(product, isEdit)
                showAddProductDialog = false
                editingProduct = null
            }
        )
    }
}

@Composable
private fun ProductCard(
    product: AaishaProduct,
    hideBarcodesInList: Boolean,
    onView: () -> Unit,
    onOpenBarcodeVault: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val badgeColor = when (product.stockStatus) {
        "نفذ" -> CrimsonAlert
        "منخفض" -> AmberGold
        else -> EmeraldDark
    }

    Card(
        onClick = onView,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("product_card_${product.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (hideBarcodesInList) {
                            "أرقام الباركود محفوظة (${product.allCodes().size}) • مخفية بالاختيار"
                        } else {
                            "الباركودات (${product.allCodes().size}): ${product.allCodes().joinToString(" | ")}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = RoyalBlue
                    )
                    Text(
                        text = "المجموعة: ${product.mainGroup} / ${product.subGroup}" +
                            if (product.supplierName.isNotBlank()) " • المورد: ${product.supplierName}" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    color = badgeColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "${product.stockStatus} (${formatQty(product.quantity)})",
                        color = badgeColor,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "شراء: ${formatMoney(product.costPrice)} • بيع: ${formatMoney(product.sellPrice)}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = RoyalBlue
                )
                Text(
                    text = "جملة: ${formatMoney(product.wholesalePrice)} • ج.ج: ${formatMoney(product.superWholesalePrice)} • أدنى: ${formatMoney(product.minSellPrice)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = onView,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                    ) {
                        Text("التفاصيل", maxLines = 1, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onOpenBarcodeVault,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                    ) {
                        Icon(Icons.Filled.QrCode2, contentDescription = "حفظ باركود", tint = EmeraldDark, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("باركود", maxLines = 1, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Filled.Edit, contentDescription = "تعديل", tint = RoyalBlue)
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Filled.Delete, contentDescription = "حذف", tint = CrimsonAlert)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransferStockDialog(
    products: List<AaishaProduct>,
    defaultFromWarehouse: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, Double) -> Unit
) {
    var fromWh by remember { mutableStateOf(defaultFromWarehouse) }
    var toWh by remember {
        mutableStateOf(
            if (defaultFromWarehouse == AaishaConstants.SHOP_WAREHOUSE) AaishaConstants.MAIN_WAREHOUSE
            else AaishaConstants.SHOP_WAREHOUSE
        )
    }
    val sourceProducts = remember(products, fromWh) { products.filter { it.warehouse == fromWh } }
    var selectedProduct by remember(sourceProducts) { mutableStateOf(sourceProducts.firstOrNull()) }
    var qtyText by remember { mutableStateOf("1") }
    var prodMenuExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تحويل بين المخازن", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("من مخزن:", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AaishaConstants.WAREHOUSES.forEach { wh ->
                        FilterChip(
                            selected = fromWh == wh,
                            onClick = {
                                fromWh = wh
                                toWh = if (wh == AaishaConstants.SHOP_WAREHOUSE) {
                                    AaishaConstants.MAIN_WAREHOUSE
                                } else {
                                    AaishaConstants.SHOP_WAREHOUSE
                                }
                            },
                            label = { Text(wh) }
                        )
                    }
                }

                Text("إلى مخزن: $toWh", style = MaterialTheme.typography.bodyMedium, color = RoyalBlue, fontWeight = FontWeight.Bold)

                ExposedDropdownMenuBox(
                    expanded = prodMenuExpanded,
                    onExpandedChange = { prodMenuExpanded = !prodMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedProduct?.let { "${it.name} (متاح: ${formatQty(it.quantity)})" } ?: "لا توجد أصناف",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("الصنف") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = prodMenuExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = prodMenuExpanded,
                        onDismissRequest = { prodMenuExpanded = false }
                    ) {
                        sourceProducts.forEach { prod ->
                            DropdownMenuItem(
                                text = { Text("${prod.name} (${formatQty(prod.quantity)})") },
                                onClick = {
                                    selectedProduct = prod
                                    prodMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it },
                    label = { Text("الكمية المحولة") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val prod = selectedProduct ?: return@Button
                    val q = qtyText.trim().toDoubleOrNull() ?: 0.0
                    if (q > 0.0) {
                        onConfirm(prod.id, fromWh, toWh, q)
                    }
                },
                enabled = selectedProduct != null && (qtyText.trim().toDoubleOrNull() ?: 0.0) > 0.0
            ) {
                Text("تأكيد التحويل")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}
