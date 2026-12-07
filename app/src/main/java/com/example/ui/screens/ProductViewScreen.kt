package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Warehouse
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AaishaProduct
import com.example.ui.components.AaishaEmptyState
import com.example.ui.components.AaishaScreenHeader
import com.example.ui.components.BarcodeVaultDialog
import com.example.ui.components.KpiMiniCard
import com.example.ui.components.ProductEditorDialog
import com.example.ui.components.formatMoney
import com.example.ui.components.formatQty
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueDark
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductViewScreen(
    product: AaishaProduct?,
    hideBarcodesInInventory: Boolean,
    onToggleHideBarcodesInInventory: (Boolean) -> Unit,
    onSaveProduct: (AaishaProduct, Boolean) -> Unit,
    onSaveBarcodesForProduct: (AaishaProduct, List<String>) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onBackClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onLockClick: () -> Unit,
    onExitAppClick: () -> Unit
) {
    BackHandler { onBackClick() }

    var showEditDialog by remember { mutableStateOf(false) }
    var showBarcodeVaultDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        AaishaScreenHeader(
            title = "تفاصيل الصنف الكاملة",
            subtitle = product?.name ?: "عرض بيانات الصنف والمخزون والمورد",
            onBackClick = onBackClick,
            onLockClick = onLockClick,
            onSettingsClick = onSettingsClick,
            onExitAppClick = onExitAppClick
        )

        if (product == null) {
            Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                AaishaEmptyState(
                    title = "الصنف غير موجود أو تم حذفه",
                    hint = "يمكنك الرجوع لقائمة الأصناف لاختيار صنف آخر."
                )
            }
            return
        }

        val statusColor = when (product.stockStatus) {
            "نفذ" -> CrimsonAlert
            "منخفض" -> AmberGold
            else -> EmeraldDark
        }
        val expectedProfit = product.totalSell - product.totalCost
        val marginPct = if (product.totalSell <= 0.0) 0.0 else (expectedProfit / product.totalSell) * 100.0
        val stockProgress = remember(product.quantity, product.minQuantity) {
            val targetMax = maxOf(product.minQuantity * 4.0, product.quantity, 10.0)
            (product.quantity / targetMax).toFloat().coerceIn(0f, 1f)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Header Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.horizontalGradient(listOf(RoyalBlue, RoyalBlueDark)))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = product.name,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "الكود الرئيسي (SKU): ${product.sku.ifBlank { "غير مسجل" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                            Surface(
                                color = statusColor,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = "${product.stockStatus} • ${formatQty(product.quantity)}",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { showEditDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = Color.White),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 52.dp)
                                    .testTag("product_view_edit_button")
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("تعديل الصنف", maxLines = 1, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = { showBarcodeVaultDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark, contentColor = Color.White),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 52.dp)
                                    .testTag("product_view_barcode_vault_button")
                            ) {
                                Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("الباركود (${product.allCodes().size})", maxLines = 1, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Category, Groups & Supplier Details
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionTitleRow(Icons.Filled.Category, "التصنيف والمورد والمخزن", RoyalBlue)
                        InfoLineRow("الفئة (Category)", product.category.ifBlank { "عام" })
                        InfoLineRow("المجموعة الرئيسية", product.mainGroup.ifBlank { "عام" })
                        InfoLineRow("المجموعة الفرعية", product.subGroup.ifBlank { "عام" })
                        HorizontalDivider()
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.LocalShipping, contentDescription = null, tint = EmeraldDark, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "المورد: ${product.supplierName.ifBlank { "غير مرتبط بمورد محدد" }}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (product.supplierId.isNotBlank()) {
                            InfoLineRow("معرف المورد", product.supplierId)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Warehouse, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "المخزن: ${product.warehouse}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Stock Level Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionTitleRow(Icons.Filled.Inventory2, "مستوى المخزون الحالي", statusColor)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("الكمية المتاحة: ${formatQty(product.quantity)}", fontWeight = FontWeight.ExtraBold, color = statusColor)
                            Text("حد التنبيه الأدنى: ${formatQty(product.minQuantity)}", style = MaterialTheme.typography.bodySmall)
                        }
                        LinearProgressIndicator(
                            progress = { stockProgress },
                            color = statusColor,
                            trackColor = statusColor.copy(alpha = 0.16f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            KpiMiniCard(
                                label = "إجمالي قيمة البيع",
                                value = formatMoney(product.totalSell),
                                accentColor = RoyalBlue,
                                icon = Icons.Filled.Payments,
                                modifier = Modifier.weight(1f)
                            )
                            KpiMiniCard(
                                label = "إجمالي التكلفة",
                                value = formatMoney(product.totalCost),
                                accentColor = AmberGold,
                                icon = Icons.Filled.Inventory2,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            KpiMiniCard(
                                label = "الربح المتوقع",
                                value = formatMoney(expectedProfit),
                                accentColor = EmeraldDark,
                                icon = Icons.AutoMirrored.Filled.TrendingUp,
                                modifier = Modifier.weight(1f)
                            )
                            KpiMiniCard(
                                label = "هامش الربح",
                                value = String.format(Locale.US, "%.1f%%", marginPct),
                                accentColor = RoyalBlue,
                                icon = Icons.Filled.Percent,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Pricing & Tax Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionTitleRow(Icons.Filled.Payments, "التسعير الخماسي والضريبة", EmeraldDark)
                        InfoLineRow("سعر الشراء", formatMoney(product.costPrice))
                        InfoLineRow("سعر البيع القطاعي", formatMoney(product.sellPrice))
                        InfoLineRow("سعر الجملة", formatMoney(product.wholesalePrice))
                        InfoLineRow("سعر جملة الجملة", formatMoney(product.superWholesalePrice))
                        InfoLineRow("الحد الأدنى للبيع", formatMoney(product.minSellPrice))
                        HorizontalDivider()
                        InfoLineRow(
                            "نسبة الضريبة (${if (product.taxInclusive) "شامل الضريبة" else "تُضاف الضريبة"})",
                            "${product.taxRatePercent}%"
                        )
                        InfoLineRow("قيمة الضريبة للوحدة", formatMoney(product.taxAmountPerUnit))
                        InfoLineRow("صافي سعر البيع بالضريبة", formatMoney(product.finalSellPriceWithTax))
                    }
                }
            }

            // Stored Barcodes Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionTitleRow(Icons.Filled.QrCode2, "أرقام الباركود المحفوظة (${product.allCodes().size})", RoyalBlue)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            product.allCodes().forEach { code ->
                                Surface(
                                    color = RoyalBlue.copy(alpha = 0.1f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = code,
                                        color = RoyalBlue,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = { showBarcodeVaultDialog = true },
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                        ) {
                            Icon(Icons.Filled.QrCode2, contentDescription = null, tint = EmeraldDark)
                            Spacer(Modifier.width(8.dp))
                            Text("فتح شاشة حفظ وإدارة الباركودات", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Delete Button
            item {
                OutlinedButton(
                    onClick = {
                        onDeleteProduct(product.id)
                        onBackClick()
                    },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonAlert),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("product_view_delete_button")
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("حذف هذا الصنف نهائياً", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    product?.let { activeProduct ->
        if (showEditDialog) {
            ProductEditorDialog(
                initial = activeProduct,
                defaultWarehouse = activeProduct.warehouse,
                hideBarcodesInInventory = hideBarcodesInInventory,
                onToggleHideBarcodesInInventory = onToggleHideBarcodesInInventory,
                onDismiss = { showEditDialog = false },
                onSave = { updated, isEdit ->
                    onSaveProduct(updated, isEdit)
                    showEditDialog = false
                }
            )
        }

        if (showBarcodeVaultDialog) {
            BarcodeVaultDialog(
                productName = activeProduct.name,
                initialBarcodes = activeProduct.allCodes(),
                hideBarcodesInProductList = hideBarcodesInInventory,
                onToggleHideBarcodesInProductList = onToggleHideBarcodesInInventory,
                onDismiss = { showBarcodeVaultDialog = false },
                onSaveBarcodes = { updatedCodes ->
                    onSaveBarcodesForProduct(activeProduct, updatedCodes)
                    showBarcodeVaultDialog = false
                }
            )
        }
    }
}

@Composable
private fun SectionTitleRow(icon: ImageVector, title: String, tint: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun InfoLineRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
    }
}
