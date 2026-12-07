package com.example.ui.components

import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AaishaCustomer
import com.example.data.model.AaishaProduct
import com.example.data.model.AaishaSaleTransaction
import java.util.Locale
import kotlin.math.abs
import kotlin.math.round

data class ItemSelectionSpec(
    val itemId: String,
    val itemName: String,
    val retailPrice: Double,
    val wholesalePrice: Double,
    val halfWholesalePrice: Double,
    val costPrice: Double,
    val avgCostPrice: Double,
    val availableQty: Double,
    val lastSalePrice: Double = 0.0,
    val lastSaleDate: String = "",
    val lastInvoiceCode: String = "",
    val debtAmount: Double = 0.0,
    val debtLimit: Double = 0.0,
    val initialQty: Double = 1.0,
    val initialPriceTierCode: String = "RETAIL",
    val initialCustomPrice: Double? = null,
    val initialDiscountAmount: Double = 0.0
)

data class SelectedInvoiceItemResult(
    val itemId: String,
    val itemName: String,
    val priceTierLabel: String,
    val unitPrice: Double,
    val quantity: Double,
    val discountAmount: Double,
    val discountPercent: Double,
    val subtotalBeforeDiscount: Double,
    val netTotal: Double,
    val unitProfit: Double,
    val totalProfit: Double,
    val remainingStock: Double
)

private enum class ItemModalPriceTier(val code: String, val labelAr: String) {
    RETAIL("RETAIL", "القطاعي"),
    WHOLESALE("WHOLESALE", "الجملة"),
    HALF_WHOLESALE("HALF_WHOLESALE", "ج. الجملة"),
    COST("COST", "التكلفة")
}

private const val MODAL_PREFS_NAME = "aisha_soft_v12_6_item_selection_modal"
private const val KEY_HIDE_PRICES = "item_modal_hide_prices_flag"
private const val KEY_EXPAND_DETAILS = "item_modal_expand_more_details_flag"

private val ModalNavyDark = Color(0xFF243B64)
private val ModalNavyButton = Color(0xFF3B527A)
private val ModalBackdropLight = Color(0xFFEEF2F6)
private val ModalSoftBlue = Color(0xFFF0F7FF)
private val ModalBlueBorder = Color(0xFFDBEAFE)
private val ModalSoftGray = Color(0xFFF1F5F9)
private val ModalBorderLight = Color(0xFFE2E8F0)
private val ModalGreenMain = Color(0xFF22C55E)
private val ModalAmberCost = Color(0xFFF59E0B)
private val ModalRedCancel = Color(0xFFEF4444)
private val ModalTextDark = Color(0xFF0F172A)
private val ModalTextMuted = Color(0xFF64748B)

private fun fmtModalNum(v: Double): String = String.format(Locale.US, "%.1f", v)

private fun fmtModalIntOrOneDec(v: Double): String {
    val rounded = round(v)
    return if (abs(v - rounded) < 0.001) rounded.toInt().toString() else fmtModalNum(v)
}

fun AaishaProduct.toItemSelectionSpec(
    pricingTierName: String = "قطاعي",
    initialQty: Double = 1.0,
    initialCustomPrice: Double? = null,
    initialDiscountAmount: Double = 0.0,
    customer: AaishaCustomer? = null,
    recentSales: List<AaishaSaleTransaction> = emptyList()
): ItemSelectionSpec {
    val resolvedWholesale = if (wholesalePrice > 0.0) wholesalePrice else sellPrice
    val resolvedHalfWholesale = when {
        superWholesalePrice > 0.0 -> superWholesalePrice
        resolvedWholesale > 0.0 -> resolvedWholesale
        else -> sellPrice
    }
    val initialTierCode = when (pricingTierName) {
        "جملة" -> ItemModalPriceTier.WHOLESALE.code
        "جملة الجملة" -> ItemModalPriceTier.HALF_WHOLESALE.code
        "التكلفة" -> ItemModalPriceTier.COST.code
        else -> ItemModalPriceTier.RETAIL.code
    }
    val latestSale = recentSales
        .filter { it.itemsSummary.contains(name, ignoreCase = true) }
        .maxByOrNull { it.saleDateMillis }

    val extractedSalePrice = latestSale?.let { sale ->
        if (sale.itemsSummary.isBlank()) {
            0.0
        } else {
            val qtyMatch = Regex("${Regex.escape(name)}\\s*×\\s*(\\d+(?:\\.\\d+)?)")
                .find(sale.itemsSummary)
                ?.groupValues?.getOrNull(1)?.toDoubleOrNull()
            if (qtyMatch != null && qtyMatch > 0.0 && !sale.itemsSummary.contains("|")) {
                sale.subtotal / qtyMatch
            } else {
                sellPrice
            }
        }
    } ?: 0.0

    return ItemSelectionSpec(
        itemId = id.ifBlank { sku },
        itemName = name,
        retailPrice = sellPrice,
        wholesalePrice = resolvedWholesale,
        halfWholesalePrice = resolvedHalfWholesale,
        costPrice = costPrice,
        avgCostPrice = costPrice,
        availableQty = quantity,
        lastSalePrice = extractedSalePrice,
        lastSaleDate = if (latestSale != null && latestSale.saleDateMillis > 0L) formatDateOnly(latestSale.saleDateMillis) else "—",
        lastInvoiceCode = latestSale?.invoiceNumber?.ifBlank { "—" } ?: "—",
        debtAmount = customer?.openingBalance ?: 0.0,
        debtLimit = 0.0,
        initialQty = initialQty.coerceAtLeast(1.0),
        initialPriceTierCode = initialTierCode,
        initialCustomPrice = initialCustomPrice,
        initialDiscountAmount = initialDiscountAmount.coerceAtLeast(0.0)
    )
}

@Composable
fun AishaItemSelectionModalDialog(
    spec: ItemSelectionSpec,
    onDismiss: () -> Unit,
    onAddedToInvoice: (SelectedInvoiceItemResult) -> Unit
) {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.applicationContext.getSharedPreferences(MODAL_PREFS_NAME, Context.MODE_PRIVATE)
    }

    val tierPricesMap = remember(spec) {
        mapOf(
            ItemModalPriceTier.RETAIL to spec.retailPrice,
            ItemModalPriceTier.WHOLESALE to spec.wholesalePrice,
            ItemModalPriceTier.HALF_WHOLESALE to spec.halfWholesalePrice,
            ItemModalPriceTier.COST to spec.costPrice
        )
    }

    val initialTier = remember(spec) {
        ItemModalPriceTier.entries.firstOrNull { it.code == spec.initialPriceTierCode }
            ?: ItemModalPriceTier.RETAIL
    }
    val initialPriceValue = remember(spec) {
        spec.initialCustomPrice
            ?: (tierPricesMap[initialTier]?.takeIf { it > 0.0 }
                ?: if (spec.retailPrice > 0.0) spec.retailPrice else spec.costPrice)
    }
    val initialQtyValue = remember(spec) {
        if (spec.initialQty > 0.0) spec.initialQty else 1.0
    }
    val initialSubtotal = (initialPriceValue * initialQtyValue).coerceAtLeast(0.0)
    val initialDiscAmt = spec.initialDiscountAmount.coerceIn(0.0, initialSubtotal)
    val initialDiscPct = if (initialSubtotal > 0.0) (initialDiscAmt / initialSubtotal) * 100.0 else 0.0

    var activeTier by remember(spec) { mutableStateOf(initialTier) }
    var qtyText by remember(spec) { mutableStateOf(fmtModalIntOrOneDec(initialQtyValue)) }
    var priceText by remember(spec) { mutableStateOf(fmtModalNum(initialPriceValue)) }
    var discAmtText by remember(spec) { mutableStateOf(if (initialDiscAmt > 0.0) fmtModalNum(initialDiscAmt) else "0") }
    var discPctText by remember(spec) { mutableStateOf(if (initialDiscPct > 0.0) fmtModalNum(initialDiscPct) else "0") }

    var pricesHidden by remember { mutableStateOf(prefs.getBoolean(KEY_HIDE_PRICES, false)) }
    var detailsExpanded by remember { mutableStateOf(prefs.getBoolean(KEY_EXPAND_DETAILS, true)) }

    val currentQty = qtyText.trim().toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val currentPrice = priceText.trim().toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val discountAmt = discAmtText.trim().toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val discountPct = discPctText.trim().toDoubleOrNull()?.coerceIn(0.0, 100.0) ?: 0.0

    val subtotal = (currentPrice * currentQty).coerceAtLeast(0.0)
    val clampedDiscountAmt = discountAmt.coerceAtMost(subtotal)
    val netTotal = (subtotal - clampedDiscountAmt).coerceAtLeast(0.0)
    val remStock = (spec.availableQty - currentQty).coerceAtLeast(0.0)
    val unitProfit = currentPrice - spec.costPrice

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 16.dp)
                    .widthIn(max = 560.dp)
                    .testTag("item_selection_modal_root"),
                shape = RoundedCornerShape(22.dp),
                color = ModalBackdropLight,
                tonalElevation = 6.dp,
                shadowElevation = 12.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // 1. الهيدر العلوي الداكن (اسم الصنف + إخفاء الأسعار + i + X)
                    Surface(
                        color = ModalNavyDark,
                        shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                IconButton(
                                    onClick = {
                                        Toast.makeText(
                                            context,
                                            "الصنف: ${spec.itemName} | المتوفر: ${fmtModalIntOrOneDec(spec.availableQty)}",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    },
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(ModalNavyButton)
                                        .testTag("item_modal_info_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Info,
                                        contentDescription = "معلومات الصنف",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                Text(
                                    text = spec.itemName,
                                    color = Color.White,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 8.dp)
                                        .testTag("item_modal_title")
                                )

                                IconButton(
                                    onClick = onDismiss,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(ModalNavyButton)
                                        .testTag("item_modal_close_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "إغلاق",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Spacer(Modifier.height(6.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        pricesHidden = !pricesHidden
                                        prefs.edit().putBoolean(KEY_HIDE_PRICES, pricesHidden).apply()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                                    .testTag("item_modal_toggle_prices_button")
                            ) {
                                Icon(
                                    imageVector = if (pricesHidden) Icons.Filled.ExpandMore else Icons.Filled.ExpandLess,
                                    contentDescription = null,
                                    tint = Color(0xFFCBD5E1),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (pricesHidden) "إظهار الأسعار" else "إخفاء الأسعار",
                                    fontSize = 12.5.sp,
                                    color = Color(0xFFCBD5E1),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // منطقة التمرير للمحتوى
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .heightIn(max = 520.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // 2. كارت «اختر السعر» (القطاعي / الجملة / ج. الجملة / التكلفة)
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "اختر السعر",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ModalTextDark
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    ItemModalPriceTier.entries.forEach { tier ->
                                        val isSelected = tier == activeTier
                                        val isCostTier = tier == ItemModalPriceTier.COST
                                        val tierPrice = tierPricesMap[tier] ?: 0.0
                                        val bgColor = when {
                                            isSelected -> ModalGreenMain
                                            isCostTier -> ModalAmberCost
                                            else -> Color(0xFFF8FAFC)
                                        }
                                        val borderColor = when {
                                            isSelected -> ModalGreenMain
                                            isCostTier -> ModalAmberCost
                                            else -> ModalBorderLight
                                        }
                                        val fgColor = if (isSelected || isCostTier) Color.White else ModalTextDark

                                        Surface(
                                            color = bgColor,
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.2.dp, borderColor),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 58.dp)
                                                .clickable {
                                                    activeTier = tier
                                                    val nextPrice = tierPricesMap[tier] ?: 0.0
                                                    priceText = fmtModalNum(nextPrice)
                                                    val nextSub = nextPrice * currentQty
                                                    if (nextSub > 0.0 && discountPct > 0.0) {
                                                        discAmtText = fmtModalNum(nextSub * (discountPct / 100.0))
                                                    }
                                                }
                                                .testTag("item_modal_tier_${tier.code}")
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Text(
                                                    text = tier.labelAr,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = fgColor,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(Modifier.height(4.dp))
                                                Text(
                                                    text = if (pricesHidden) "***" else fmtModalNum(tierPrice),
                                                    fontSize = 14.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = fgColor,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 3. كارت «الكمية» و«السعر»
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = ModalSoftBlue),
                            border = BorderStroke(1.dp, ModalBlueBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Filled.ShoppingCart,
                                            contentDescription = null,
                                            tint = ModalNavyDark,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "الكمية",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = ModalTextDark
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    OutlinedTextField(
                                        value = qtyText,
                                        onValueChange = { next ->
                                            qtyText = next
                                            val q = next.trim().toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                                            val nextSub = currentPrice * q
                                            if (nextSub > 0.0 && discountPct > 0.0) {
                                                discAmtText = fmtModalNum(nextSub * (discountPct / 100.0))
                                            }
                                        },
                                        singleLine = true,
                                        textStyle = LocalTextStyle.current.copy(
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            textAlign = TextAlign.Center,
                                            color = ModalTextDark
                                        ),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = Color.White,
                                            unfocusedContainerColor = Color.White,
                                            focusedBorderColor = ModalNavyDark,
                                            unfocusedBorderColor = Color(0xFFCBD5E1)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("item_modal_qty_input")
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Filled.AttachMoney,
                                            contentDescription = null,
                                            tint = ModalGreenMain,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(2.dp))
                                        Text(
                                            text = "السعر",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = ModalTextDark
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    OutlinedTextField(
                                        value = priceText,
                                        onValueChange = { next ->
                                            priceText = next
                                            val p = next.trim().toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                                            val nextSub = p * currentQty
                                            if (nextSub > 0.0 && discountPct > 0.0) {
                                                discAmtText = fmtModalNum(nextSub * (discountPct / 100.0))
                                            }
                                        },
                                        singleLine = true,
                                        textStyle = LocalTextStyle.current.copy(
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            textAlign = TextAlign.Center,
                                            color = ModalTextDark
                                        ),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = Color.White,
                                            unfocusedContainerColor = Color.White,
                                            focusedBorderColor = ModalNavyDark,
                                            unfocusedBorderColor = Color(0xFFCBD5E1)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("item_modal_price_input")
                                    )
                                }
                            }
                        }

                        // 4. شريط المخزون الداكن: المتوفر | المتبقي
                        Surface(
                            color = ModalNavyDark,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Filled.Inventory2,
                                            contentDescription = null,
                                            tint = Color(0xFFCBD5E1),
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("المتوفر", fontSize = 12.sp, color = Color(0xFFCBD5E1))
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = fmtModalNum(spec.availableQty),
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(28.dp)
                                        .background(Color(0xFF475569))
                                )

                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Filled.TrendingUp,
                                            contentDescription = null,
                                            tint = Color(0xFFCBD5E1),
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("المتبقي", fontSize = 12.sp, color = Color(0xFFCBD5E1))
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = fmtModalNum(remStock),
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (currentQty > spec.availableQty) Color(0xFFFCA5A5) else Color.White,
                                        modifier = Modifier.testTag("item_modal_remaining_stock")
                                    )
                                }
                            }
                        }

                        // 5. كارت المجموع والإجمالي ومبلغ الخصم ونسبة الخصم
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        color = ModalSoftBlue,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, Color(0xFFBAE6FD)),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text("المجموع", fontSize = 12.sp, color = ModalTextMuted)
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = if (pricesHidden) "***" else fmtModalNum(subtotal),
                                                fontSize = 17.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color(0xFF0284C7),
                                                modifier = Modifier.testTag("item_modal_subtotal_text")
                                            )
                                        }
                                    }

                                    Surface(
                                        color = ModalSoftGray,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, ModalBorderLight),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text("الإجمالي", fontSize = 12.sp, color = ModalTextMuted)
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = if (pricesHidden) "***" else fmtModalNum(netTotal),
                                                fontSize = 17.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = ModalTextDark,
                                                modifier = Modifier.testTag("item_modal_net_total_text")
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Filled.LocalOffer,
                                                contentDescription = null,
                                                tint = ModalNavyDark,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text("مبلغ الخصم", fontSize = 12.5.sp, color = ModalTextDark, fontWeight = FontWeight.SemiBold)
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        OutlinedTextField(
                                            value = discAmtText,
                                            onValueChange = { next ->
                                                discAmtText = next
                                                val amt = next.trim().toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                                                val pct = if (subtotal > 0.0) (amt / subtotal) * 100.0 else 0.0
                                                discPctText = fmtModalNum(pct.coerceIn(0.0, 100.0))
                                            },
                                            singleLine = true,
                                            textStyle = LocalTextStyle.current.copy(
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center,
                                                color = ModalTextDark
                                            ),
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedContainerColor = Color.White,
                                                unfocusedContainerColor = Color.White,
                                                focusedBorderColor = ModalNavyDark,
                                                unfocusedBorderColor = ModalBorderLight
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("item_modal_discount_amount_input")
                                        )
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Filled.Percent,
                                                contentDescription = null,
                                                tint = ModalNavyDark,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text("نسبة الخصم %", fontSize = 12.5.sp, color = ModalTextDark, fontWeight = FontWeight.SemiBold)
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        OutlinedTextField(
                                            value = discPctText,
                                            onValueChange = { next ->
                                                discPctText = next
                                                val pct = next.trim().toDoubleOrNull()?.coerceIn(0.0, 100.0) ?: 0.0
                                                val amt = subtotal * (pct / 100.0)
                                                discAmtText = fmtModalNum(amt)
                                            },
                                            singleLine = true,
                                            textStyle = LocalTextStyle.current.copy(
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center,
                                                color = ModalTextDark
                                            ),
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedContainerColor = Color.White,
                                                unfocusedContainerColor = Color.White,
                                                focusedBorderColor = ModalNavyDark,
                                                unfocusedBorderColor = ModalBorderLight
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("item_modal_discount_percent_input")
                                        )
                                    }
                                }
                            }
                        }

                        // 6. كارت التكلفة الفعلية / متوسط التكلفة / ربح الصنف + زر «تفاصيل أكثر»
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    ModalMetricTile(
                                        title = "تكلفة فعلية",
                                        valueText = if (pricesHidden) "***" else fmtModalNum(spec.costPrice),
                                        valueColor = Color(0xFF0284C7),
                                        bgColor = Color(0xFFF0F9FF),
                                        modifier = Modifier.weight(1f)
                                    )
                                    ModalMetricTile(
                                        title = "متوسط تكلفة",
                                        valueText = if (pricesHidden) "***" else fmtModalNum(spec.avgCostPrice),
                                        valueColor = Color(0xFFA855F7),
                                        bgColor = Color(0xFFFAF5FF),
                                        modifier = Modifier.weight(1f)
                                    )
                                    ModalMetricTile(
                                        title = "ربح الصنف",
                                        valueText = if (pricesHidden) "***" else fmtModalNum(unitProfit),
                                        valueColor = if (unitProfit >= 0.0) Color(0xFF16A34A) else ModalRedCancel,
                                        bgColor = Color(0xFFF0FDF4),
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Surface(
                                    color = Color(0xFFFFF1F2),
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable {
                                            detailsExpanded = !detailsExpanded
                                            prefs.edit().putBoolean(KEY_EXPAND_DETAILS, detailsExpanded).apply()
                                        }
                                        .testTag("item_modal_more_details_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (detailsExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                            contentDescription = null,
                                            tint = Color(0xFFE11D48),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "تفاصيل أكثر",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFE11D48)
                                        )
                                    }
                                }
                            }
                        }

                        // 7. قسم التفاصيل الإضافية
                        AnimatedVisibility(visible = detailsExpanded) {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("item_modal_extra_details_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ModalInfoStrip(
                                        label = "آخر سعر بيع",
                                        valueText = if (pricesHidden) "***" else "${fmtModalNum(spec.lastSalePrice)} ج.م",
                                        bgColor = Color(0xFFFFF7ED),
                                        accentColor = Color(0xFFEA580C)
                                    )
                                    ModalInfoStrip(
                                        label = "آخر تاريخ بيع",
                                        valueText = spec.lastSaleDate.ifBlank { "—" },
                                        bgColor = Color(0xFFEFF6FF),
                                        accentColor = Color(0xFF2563EB)
                                    )
                                    ModalInfoStrip(
                                        label = "آخر فاتورة",
                                        valueText = spec.lastInvoiceCode.ifBlank { "—" },
                                        bgColor = Color(0xFFF0FDF4),
                                        accentColor = Color(0xFF16A34A)
                                    )

                                    Spacer(Modifier.height(2.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        ModalMetricTile(
                                            title = "حد المديونية",
                                            valueText = fmtModalNum(spec.debtLimit),
                                            valueColor = Color(0xFFE11D48),
                                            bgColor = Color(0xFFFFF1F2),
                                            modifier = Modifier.weight(1f)
                                        )
                                        ModalMetricTile(
                                            title = "المديونية",
                                            valueText = fmtModalNum(spec.debtAmount),
                                            valueColor = Color(0xFF2563EB),
                                            bgColor = Color(0xFFEFF6FF),
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = ModalBorderLight)

                    // 8. شريط الأزرار السفلي: «إضافة للفاتورة» + «إلغاء»
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = {
                                    if (currentQty <= 0.0) {
                                        Toast.makeText(context, "يرجى إدخال كمية أكبر من صفر", Toast.LENGTH_SHORT).show()
                                        return@Button
                                    }
                                    val result = SelectedInvoiceItemResult(
                                        itemId = spec.itemId,
                                        itemName = spec.itemName,
                                        priceTierLabel = activeTier.labelAr,
                                        unitPrice = currentPrice,
                                        quantity = currentQty,
                                        discountAmount = clampedDiscountAmt,
                                        discountPercent = discountPct,
                                        subtotalBeforeDiscount = subtotal,
                                        netTotal = netTotal,
                                        unitProfit = unitProfit,
                                        totalProfit = (unitProfit * currentQty) - clampedDiscountAmt,
                                        remainingStock = remStock
                                    )
                                    onAddedToInvoice(result)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ModalGreenMain,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                modifier = Modifier
                                    .weight(1.35f)
                                    .height(52.dp)
                                    .testTag("item_modal_add_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ShoppingCart,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "إضافة للفاتورة",
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }

                            OutlinedButton(
                                onClick = onDismiss,
                                border = BorderStroke(1.5.dp, Color(0xFFFCA5A5)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = Color.White,
                                    contentColor = ModalRedCancel
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(0.75f)
                                    .height(52.dp)
                                    .testTag("item_modal_cancel_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "إلغاء",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModalMetricTile(
    title: String,
    valueText: String,
    valueColor: Color,
    bgColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = bgColor,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title, fontSize = 11.5.sp, color = ModalTextMuted, maxLines = 1)
            Spacer(Modifier.height(2.dp))
            Text(
                text = valueText,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = valueColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ModalInfoStrip(
    label: String,
    valueText: String,
    bgColor: Color,
    accentColor: Color
) {
    Surface(
        color = bgColor,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.LocalOffer,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = label,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = ModalTextDark
                )
            }
            Text(
                text = valueText,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accentColor
            )
        }
    }
}
