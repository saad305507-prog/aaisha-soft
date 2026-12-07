package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warehouse
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AaishaConstants
import com.example.data.model.AaishaProduct
import com.example.data.model.UiState
import com.example.ui.components.AaishaBarcodeScannerDialog
import com.example.ui.components.AaishaEmptyState
import com.example.ui.components.AaishaErrorCard
import com.example.ui.components.AaishaScreenHeader
import com.example.ui.components.KpiMiniCard
import com.example.ui.components.formatMoney
import com.example.ui.components.formatQty
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.RoyalBlue
import kotlin.math.abs

@Composable
fun StocktakingScreen(
    productsState: UiState<List<AaishaProduct>>,
    onApplyAudit: (List<Pair<AaishaProduct, Double>>, () -> Unit) -> Unit,
    onNotify: (String, Boolean) -> Unit,
    onBackClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onLockClick: () -> Unit,
    onExitAppClick: () -> Unit
) {
    BackHandler { onBackClick() }

    var selectedWarehouse by remember { mutableStateOf(AaishaConstants.SHOP_WAREHOUSE) }
    var autoBarcodeAudit by remember { mutableStateOf(true) }
    var searchOrScanText by remember { mutableStateOf("") }
    var showScanner by remember { mutableStateOf(false) }
    var lastScannedBanner by remember { mutableStateOf<String?>(null) }

    // productId -> counted physical quantity
    val countedQtyMap = remember { mutableStateMapOf<String, Double>() }

    Column(modifier = Modifier.fillMaxSize()) {
        AaishaScreenHeader(
            title = "الجرد الأوتوماتيك",
            subtitle = "مطابقة الأرصدة الفعلية بالباركود أو التعديل الفوري",
            onBackClick = onBackClick,
            onLockClick = onLockClick,
            onSettingsClick = onSettingsClick,
            onExitAppClick = onExitAppClick
        )

        when (productsState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            is UiState.Error -> Box(Modifier.padding(16.dp)) { AaishaErrorCard(productsState.message) }
            is UiState.Success -> {
                val allProducts = productsState.data
                val warehouseProducts = remember(allProducts, selectedWarehouse) {
                    if (selectedWarehouse == "الكل") allProducts else allProducts.filter { it.warehouse == selectedWarehouse }
                }
                val visibleProducts = remember(warehouseProducts, searchOrScanText) {
                    val q = searchOrScanText.trim()
                    if (q.isEmpty()) warehouseProducts else warehouseProducts.filter { it.matchesCodeOrName(q) }
                }

                fun performAutoIncrementByCode(rawCode: String) {
                    val clean = rawCode.trim()
                    if (clean.isEmpty()) return
                    val match = warehouseProducts.firstOrNull {
                        it.allCodes().any { c -> c.equals(clean, ignoreCase = true) }
                    } ?: warehouseProducts.firstOrNull { it.matchesCodeOrName(clean) }

                    if (match == null) {
                        onNotify("لم يتم العثور على صنف بالباركود: $clean", true)
                        return
                    }
                    val currentCount = countedQtyMap[match.id] ?: if (autoBarcodeAudit) 0.0 else match.quantity
                    val updatedCount = currentCount + 1.0
                    countedQtyMap[match.id] = updatedCount
                    lastScannedBanner = "تم جرد: ${match.name} (${match.allCodes().firstOrNull() ?: clean}) • الفعلي الآن: ${formatQty(updatedCount)} | الدفتري: ${formatQty(match.quantity)}"
                    searchOrScanText = ""
                }

                if (showScanner) {
                    AaishaBarcodeScannerDialog(
                        title = if (autoBarcodeAudit) "جرد أوتوماتيك بالكاميرا (+1)" else "بحث بالباركود في الجرد",
                        hint = "وجّه الكاميرا نحو الباركود...",
                        namedSampleCodes = warehouseProducts.flatMap { p -> p.allCodes().map { c -> c to p.name } },
                        onDismiss = { showScanner = false },
                        onScanned = { scanned ->
                            showScanner = false
                            if (autoBarcodeAudit) {
                                performAutoIncrementByCode(scanned)
                            } else {
                                searchOrScanText = scanned
                            }
                        }
                    )
                }

                val adjustments = remember(warehouseProducts, countedQtyMap.toMap()) {
                    warehouseProducts.mapNotNull { prod ->
                        val counted = countedQtyMap[prod.id] ?: return@mapNotNull null
                        if (abs(counted - prod.quantity) > 0.0001) {
                            prod to counted
                        } else null
                    }
                }
                val auditedItemsCount = countedQtyMap.keys.count { id -> warehouseProducts.any { it.id == id } }
                val totalVarianceValue = adjustments.sumOf { (prod, counted) ->
                    (counted - prod.quantity) * prod.costPrice
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                (AaishaConstants.WAREHOUSES + "الكل").forEach { wh ->
                                    FilterChip(
                                        selected = selectedWarehouse == wh,
                                        onClick = { selectedWarehouse = wh },
                                        label = { Text(wh) },
                                        leadingIcon = {
                                            Icon(Icons.Filled.Warehouse, contentDescription = null, modifier = Modifier.size(16.dp))
                                        }
                                    )
                                }
                            }
                        }

                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                KpiMiniCard(
                                    label = "أصناف مجرودة",
                                    value = "$auditedItemsCount / ${warehouseProducts.size}",
                                    accentColor = RoyalBlue,
                                    icon = Icons.Filled.FactCheck,
                                    modifier = Modifier.weight(1f)
                                )
                                KpiMiniCard(
                                    label = "قيمة الفروقات",
                                    value = formatMoney(totalVarianceValue),
                                    accentColor = if (totalVarianceValue >= 0) EmeraldDark else CrimsonAlert,
                                    icon = Icons.Filled.Inventory2,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text("وضع الجرد الأوتوماتيك بالباركود", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                text = "كل مسحة باركود تزيد الكمية الفعلية (+1) تلقائياً",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Switch(
                                            checked = autoBarcodeAudit,
                                            onCheckedChange = { autoBarcodeAudit = it },
                                            modifier = Modifier.testTag("stocktaking_auto_mode_switch")
                                        )
                                    }

                                    OutlinedTextField(
                                        value = searchOrScanText,
                                        onValueChange = { next ->
                                            searchOrScanText = next
                                            if (autoBarcodeAudit && next.trim().length >= 4) {
                                                val exactMatch = warehouseProducts.firstOrNull { p ->
                                                    p.allCodes().any { c -> c.equals(next.trim(), ignoreCase = true) }
                                                }
                                                if (exactMatch != null) {
                                                    performAutoIncrementByCode(next.trim())
                                                }
                                            }
                                        },
                                        placeholder = { Text("ابحث بالاسم أو امسح الباركود للجرد التلقائي...") },
                                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                                        trailingIcon = {
                                            IconButton(onClick = { showScanner = true }) {
                                                Icon(Icons.Filled.QrCodeScanner, contentDescription = "مسح باركود", tint = RoyalBlue)
                                            }
                                        },
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                        keyboardActions = KeyboardActions(
                                            onSearch = {
                                                if (autoBarcodeAudit) performAutoIncrementByCode(searchOrScanText)
                                            },
                                            onDone = {
                                                if (autoBarcodeAudit) performAutoIncrementByCode(searchOrScanText)
                                            }
                                        ),
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("stocktaking_search_input")
                                    )

                                    if (!lastScannedBanner.isNullOrBlank()) {
                                        Surface(
                                            color = EmeraldDark.copy(alpha = 0.12f),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = lastScannedBanner!!,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = EmeraldDark,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(10.dp)
                                            )
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        OutlinedButton(
                                            onClick = {
                                                warehouseProducts.forEach { countedQtyMap[it.id] = it.quantity }
                                                lastScannedBanner = "تمت مطابقة كافة الأرصدة الفعلية مع الرصيد الدفتري"
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("تعبئة بالدفتري")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                countedQtyMap.clear()
                                                lastScannedBanner = null
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("تصفير الجرد")
                                        }
                                    }
                                }
                            }
                        }

                        if (visibleProducts.isEmpty()) {
                            item {
                                AaishaEmptyState("لا توجد أصناف مطابقة للجرد", "أضف أصنافاً أو عدّل نص البحث.")
                            }
                        } else {
                            items(visibleProducts, key = { it.id }) { prod ->
                                val counted = countedQtyMap[prod.id]
                                val diff = if (counted != null) counted - prod.quantity else 0.0
                                val diffColor = when {
                                    counted == null -> MaterialTheme.colorScheme.onSurfaceVariant
                                    abs(diff) < 0.0001 -> EmeraldDark
                                    diff > 0 -> RoyalBlue
                                    else -> CrimsonAlert
                                }

                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    border = if (counted != null) BorderStroke(1.dp, diffColor.copy(alpha = 0.45f)) else null,
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(Modifier.weight(1f)) {
                                                Text(prod.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                                Text(
                                                    text = "الباركودات: ${prod.allCodes().joinToString(" | ")}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = RoyalBlue
                                                )
                                                Text(
                                                    text = "الدفتري: ${formatQty(prod.quantity)} • ${prod.mainGroup}/${prod.subGroup}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Surface(
                                                color = diffColor.copy(alpha = 0.14f),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = when {
                                                        counted == null -> "لم يُجرد"
                                                        abs(diff) < 0.0001 -> "مطابق"
                                                        diff > 0 -> "فائض +${formatQty(diff)}"
                                                        else -> "عجز ${formatQty(diff)}"
                                                    },
                                                    color = diffColor,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                IconButton(
                                                    onClick = {
                                                        val base = counted ?: prod.quantity
                                                        countedQtyMap[prod.id] = (base - 1.0).coerceAtLeast(0.0)
                                                    }
                                                ) {
                                                    Icon(Icons.Filled.Remove, contentDescription = "إنقاص")
                                                }
                                                OutlinedTextField(
                                                    value = counted?.let { formatQty(it) } ?: "",
                                                    onValueChange = { txt ->
                                                        val cleaned = txt.trim()
                                                        if (cleaned.isEmpty()) {
                                                            countedQtyMap.remove(prod.id)
                                                        } else {
                                                            cleaned.toDoubleOrNull()?.let { v ->
                                                                countedQtyMap[prod.id] = v.coerceAtLeast(0.0)
                                                            }
                                                        }
                                                    },
                                                    placeholder = { Text(formatQty(prod.quantity)) },
                                                    label = { Text("الفعلي") },
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                    singleLine = true,
                                                    modifier = Modifier.width(105.dp)
                                                )
                                                IconButton(
                                                    onClick = {
                                                        val base = counted ?: 0.0
                                                        countedQtyMap[prod.id] = base + 1.0
                                                    }
                                                ) {
                                                    Icon(Icons.Filled.Add, contentDescription = "زيادة", tint = RoyalBlue)
                                                }
                                            }
                                            Text(
                                                text = "التكلفة: ${formatMoney(prod.costPrice)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = AmberGold,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 6.dp,
                        shadowElevation = 8.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = {
                                onApplyAudit(adjustments) {
                                    countedQtyMap.clear()
                                    lastScannedBanner = null
                                }
                            },
                            enabled = adjustments.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                                .height(50.dp)
                                .testTag("stocktaking_apply_button")
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "اعتماد الجرد وتحديث الأرصدة أوتوماتيك (${adjustments.size} صنف متغير)",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
