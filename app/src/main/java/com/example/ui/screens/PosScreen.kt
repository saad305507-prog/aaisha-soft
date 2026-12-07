package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.CompanyProfileSettings
import com.example.data.local.PrinterConfigSettings
import com.example.data.model.AaishaCodeSequence
import com.example.data.model.AaishaConstants
import com.example.data.model.AaishaCustomer
import com.example.data.model.AaishaProduct
import com.example.data.model.AaishaSaleTransaction
import com.example.data.model.PosCartItem
import com.example.data.model.UiState
import com.example.ui.PosDraftState
import com.example.ui.components.AaishaBarcodeScannerDialog
import com.example.ui.components.AaishaDatePickerModal
import com.example.ui.components.AaishaErrorCard
import com.example.ui.components.AaishaInvoicePreviewDialog
import com.example.ui.components.AaishaScreenHeader
import com.example.ui.components.AishaItemSelectionModalDialog
import com.example.ui.components.InvoicePrintData
import com.example.ui.components.ProductEditorDialog
import com.example.ui.components.formatDateOnly
import com.example.ui.components.formatDateTime
import com.example.ui.components.formatMoney
import com.example.ui.components.formatQty
import com.example.ui.components.toItemSelectionSpec
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.RoyalBlue
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PosScreen(
    productsState: UiState<List<AaishaProduct>>,
    customersState: UiState<List<AaishaCustomer>>,
    salesState: UiState<List<AaishaSaleTransaction>>,
    companyProfile: CompanyProfileSettings,
    printerConfig: PrinterConfigSettings,
    posDraft: PosDraftState,
    onUpdateDraft: ((PosDraftState) -> PosDraftState) -> Unit,
    onClearDraft: () -> Unit,
    onSaveProduct: (AaishaProduct, Boolean) -> Unit = { _, _ -> },
    onSaveCustomerInline: (AaishaCustomer, (AaishaCustomer) -> Unit) -> Unit = { _, _ -> },
    onCompleteSale: (
        customerName: String,
        paymentType: String,
        cart: List<PosCartItem>,
        discount: Double,
        vault: String,
        deliveryPhone: String,
        deliveryAddress: String,
        deliveryFee: Double,
        saleDateMillis: Long,
        paidAmount: Double,
        invoiceType: String,
        onDone: (AaishaSaleTransaction) -> Unit
    ) -> Unit,
    onUpdateSaleDate: (saleId: String, newDateMillis: Long) -> Unit = { _, _ -> },
    onUpdateSaleInvoice: (
        sale: AaishaSaleTransaction,
        customerName: String,
        paymentType: String,
        discount: Double,
        paidAmount: Double,
        dateMillis: Long,
        invoiceType: String,
        onDone: () -> Unit
    ) -> Unit = { _, _, _, _, _, _, _, onDone -> onDone() },
    onDeleteSaleInvoice: (AaishaSaleTransaction, () -> Unit) -> Unit = { _, onDone -> onDone() },
    onNotify: (String, Boolean) -> Unit,
    onBackClick: () -> Unit,
    onExitAppClick: () -> Unit
) {
    var customerExpanded by remember { mutableStateOf(false) }
    var paymentExpanded by remember { mutableStateOf(false) }
    var invoiceTypeExpanded by remember { mutableStateOf(false) }
    var quickSearch by remember { mutableStateOf("") }
    var showBarcodeScanner by remember { mutableStateOf(false) }
    var showQuickLookupDialog by remember { mutableStateOf(false) }
    var showAddProductDialog by remember { mutableStateOf(false) }
    var showAddCustomerDialog by remember { mutableStateOf(false) }
    var showPreviousSalesDialog by remember { mutableStateOf(false) }
    var showInvoiceDatePicker by remember { mutableStateOf(false) }
    var editingSaleForDate by remember { mutableStateOf<AaishaSaleTransaction?>(null) }
    var previewInvoiceData by remember { mutableStateOf<InvoicePrintData?>(null) }
    var itemModalTargetProduct by remember { mutableStateOf<AaishaProduct?>(null) }

    val customers = (customersState as? UiState.Success)?.data ?: emptyList()
    val salesList = (salesState as? UiState.Success)?.data ?: emptyList()
    val nextAutoInvoiceNumber = remember(salesList) {
        AaishaCodeSequence.nextNumericInvoiceCode(salesList.map { it.invoiceNumber }, 1001)
    }
    val matchedCustomer = remember(customers, posDraft.selectedCustomerName) {
        customers.firstOrNull { it.name.equals(posDraft.selectedCustomerName, ignoreCase = true) }
    }

    val targetVault = when (posDraft.selectedPaymentType) {
        "كاش" -> AaishaConstants.VAULT_CASH
        "انستا باي" -> AaishaConstants.VAULT_INSTAPAY
        "دليفري" -> posDraft.deliveryCollectionVault
        else -> ""
    }

    Column(modifier = Modifier.fillMaxSize()) {
        AaishaScreenHeader(
            title = "نقطة البيع (POS)",
            subtitle = "البيع السريع • ${AaishaConstants.SHOP_WAREHOUSE}",
            onBackClick = onBackClick,
            onLockClick = null,
            onSettingsClick = null,
            onExitAppClick = onExitAppClick
        )

        when (productsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                Box(modifier = Modifier.padding(16.dp)) { AaishaErrorCard(productsState.message) }
            }
            is UiState.Success -> {
                val allProducts = productsState.data
                val nextAutoSku = remember(allProducts) {
                    AaishaCodeSequence.nextSequentialCode(allProducts.map { it.sku }, 1001)
                }
                val shopProducts = remember(allProducts) {
                    allProducts.filter { it.warehouse == AaishaConstants.SHOP_WAREHOUSE }
                }
                val visibleProducts = remember(shopProducts, quickSearch) {
                    val q = quickSearch.trim()
                    if (q.isEmpty()) {
                        shopProducts
                    } else {
                        shopProducts
                            .filter { it.matchesCodeOrName(q) }
                            .sortedWith(
                                compareByDescending<AaishaProduct> { it.name.startsWith(q, ignoreCase = true) }
                                    .thenByDescending { it.name.contains(q, ignoreCase = true) }
                                    .thenBy { it.name }
                            )
                    }
                }
                val cartItems = remember(
                    shopProducts,
                    posDraft.cartQuantities,
                    posDraft.cartUnitPrices,
                    posDraft.cartItemDiscounts,
                    posDraft.cartPriceTierLabels,
                    posDraft.selectedPricingTier
                ) {
                    shopProducts.mapNotNull { p ->
                        val q = posDraft.cartQuantities[p.id] ?: 0.0
                        if (q > 0.0) {
                            PosCartItem(
                                product = p,
                                quantity = q,
                                unitPrice = posDraft.cartUnitPrices[p.id] ?: p.priceForTier(posDraft.selectedPricingTier),
                                discountAmount = posDraft.cartItemDiscounts[p.id] ?: 0.0,
                                priceTierLabel = posDraft.cartPriceTierLabels[p.id] ?: ""
                            )
                        } else null
                    }
                }
                val subtotal = cartItems.sumOf { it.lineNetTotal }
                val discount = (posDraft.discountText.trim().toDoubleOrNull() ?: 0.0).coerceIn(0.0, subtotal)
                val deliveryFee = if (posDraft.selectedPaymentType == "دليفري") {
                    (posDraft.deliveryFeeText.trim().toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                } else 0.0
                val netTotal = (subtotal - discount + deliveryFee).coerceAtLeast(0.0)

                val effectivePaid = if (posDraft.paidManuallyEdited && posDraft.paidText.isNotBlank()) {
                    (posDraft.paidText.trim().toDoubleOrNull() ?: 0.0).coerceIn(0.0, netTotal)
                } else if (posDraft.selectedPaymentType == "آجل") {
                    0.0
                } else {
                    netTotal
                }
                val remainingAmount = (netTotal - effectivePaid).coerceAtLeast(0.0)
                val previousCustomerBalance = matchedCustomer?.openingBalance ?: 0.0
                val projectedCustomerBalance = previousCustomerBalance + remainingAmount

                fun addProductToCart(match: AaishaProduct) {
                    val current = posDraft.cartQuantities[match.id] ?: 0.0
                    if (current >= match.quantity) {
                        onNotify("الكمية المتاحة من ${match.name} نفذت", true)
                        return
                    }
                    onUpdateDraft { draft ->
                        val mutable = draft.cartQuantities.toMutableMap()
                        mutable[match.id] = current + 1.0
                        draft.copy(cartQuantities = mutable)
                    }
                    quickSearch = ""
                }

                fun addProductByQuery(query: String) {
                    val q = query.trim()
                    if (q.isEmpty()) return
                    val match = shopProducts.firstOrNull { it.allCodes().any { c -> c.equals(q, ignoreCase = true) } }
                        ?: shopProducts.firstOrNull { it.matchesCodeOrName(q) }
                    if (match == null) {
                        onNotify("لم يتم العثور على صنف مطابق في المحل لـ: $q", true)
                        return
                    }
                    addProductToCart(match)
                }

                if (showBarcodeScanner) {
                    AaishaBarcodeScannerDialog(
                        title = "مسح باركود لنقطة البيع",
                        hint = "امسح أو ابحث بالاسم أو الباركود...",
                        namedSampleCodes = shopProducts.flatMap { p -> p.allCodes().map { c -> c to p.name } },
                        onDismiss = { showBarcodeScanner = false },
                        onScanned = { scanned ->
                            showBarcodeScanner = false
                            addProductByQuery(scanned)
                        }
                    )
                }

                if (showQuickLookupDialog) {
                    QuickProductLookupDialog(
                        allProducts = allProducts,
                        onDismiss = { showQuickLookupDialog = false },
                        onAddFromShop = { product ->
                            showQuickLookupDialog = false
                            itemModalTargetProduct = product
                        }
                    )
                }

                itemModalTargetProduct?.let { modalProduct ->
                    val existingQty = posDraft.cartQuantities[modalProduct.id] ?: 0.0
                    val existingPrice = posDraft.cartUnitPrices[modalProduct.id]
                    val existingDiscount = posDraft.cartItemDiscounts[modalProduct.id] ?: 0.0
                    val existingTierLabel = posDraft.cartPriceTierLabels[modalProduct.id] ?: posDraft.selectedPricingTier
                    AishaItemSelectionModalDialog(
                        spec = modalProduct.toItemSelectionSpec(
                            pricingTierName = when (existingTierLabel) {
                                "القطاعي" -> "قطاعي"
                                "الجملة" -> "جملة"
                                "ج. الجملة" -> "جملة الجملة"
                                "التكلفة" -> "التكلفة"
                                else -> existingTierLabel
                            },
                            initialQty = if (existingQty > 0.0) existingQty else 1.0,
                            initialCustomPrice = existingPrice,
                            initialDiscountAmount = existingDiscount,
                            customer = matchedCustomer,
                            recentSales = salesList
                        ),
                        onDismiss = { itemModalTargetProduct = null },
                        onAddedToInvoice = { res ->
                            if (modalProduct.quantity <= 0.0) {
                                onNotify("الكمية المتاحة من ${modalProduct.name} نفذت", true)
                                return@AishaItemSelectionModalDialog
                            }
                            if (res.quantity > modalProduct.quantity) {
                                onNotify("الكمية المطلوبة (${formatQty(res.quantity)}) تتجاوز المتوفر (${formatQty(modalProduct.quantity)})", true)
                                return@AishaItemSelectionModalDialog
                            }
                            onUpdateDraft { draft ->
                                val nextQtys = draft.cartQuantities.toMutableMap()
                                val nextPrices = draft.cartUnitPrices.toMutableMap()
                                val nextDiscounts = draft.cartItemDiscounts.toMutableMap()
                                val nextTiers = draft.cartPriceTierLabels.toMutableMap()
                                nextQtys[modalProduct.id] = res.quantity
                                nextPrices[modalProduct.id] = res.unitPrice
                                if (res.discountAmount > 0.001) {
                                    nextDiscounts[modalProduct.id] = res.discountAmount
                                } else {
                                    nextDiscounts.remove(modalProduct.id)
                                }
                                nextTiers[modalProduct.id] = res.priceTierLabel
                                draft.copy(
                                    cartQuantities = nextQtys,
                                    cartUnitPrices = nextPrices,
                                    cartItemDiscounts = nextDiscounts,
                                    cartPriceTierLabels = nextTiers
                                )
                            }
                            quickSearch = ""
                            itemModalTargetProduct = null
                            onNotify("تمت إضافة (${res.itemName}) بإجمالي ${formatMoney(res.netTotal)}", false)
                        }
                    )
                }

                if (showAddProductDialog) {
                    ProductEditorDialog(
                        initial = null,
                        defaultWarehouse = AaishaConstants.SHOP_WAREHOUSE,
                        initialNameHint = quickSearch.trim(),
                        nextAutoSku = nextAutoSku,
                        onDismiss = { showAddProductDialog = false },
                        onSave = { product, isEdit ->
                            onSaveProduct(product, isEdit)
                            showAddProductDialog = false
                        }
                    )
                }

                if (showAddCustomerDialog) {
                    InlineAddCustomerDialog(
                        nextAutoCode = AaishaCodeSequence.nextSequentialCode(customers.map { it.code }, 1001),
                        onDismiss = { showAddCustomerDialog = false },
                        onSave = { newCust ->
                            onSaveCustomerInline(newCust) { saved ->
                                onUpdateDraft { draft ->
                                    draft.copy(
                                        selectedCustomerName = saved.name,
                                        selectedPricingTier = saved.pricingType,
                                        deliveryPhone = draft.deliveryPhone.ifBlank { saved.phone }
                                    )
                                }
                            }
                            showAddCustomerDialog = false
                        }
                    )
                }

                if (showPreviousSalesDialog) {
                    PosPreviousSalesDialog(
                        sales = salesList,
                        customers = customers,
                        onDismiss = { showPreviousSalesDialog = false },
                        onPreviewPrint = { sale ->
                            previewInvoiceData = InvoicePrintData(
                                invoiceTitle = sale.invoiceType.ifBlank { "فاتورة مبيعات" },
                                invoiceNumber = sale.invoiceNumber.ifBlank { "1001" },
                                partyLabel = sale.customerName,
                                paymentLabel = if (sale.vault.isNotBlank()) "${sale.paymentType} (${sale.vault})" else sale.paymentType,
                                itemsSummary = sale.itemsSummary,
                                subtotal = sale.subtotal,
                                discount = sale.discount,
                                deliveryFee = sale.deliveryFee,
                                total = sale.total,
                                paidAmount = if (sale.paidAmount > 0.0 || sale.remainingAmount > 0.0) sale.paidAmount else if (sale.paymentType == "آجل") 0.0 else sale.total,
                                remainingAmount = if (sale.paidAmount > 0.0 || sale.remainingAmount > 0.0) sale.remainingAmount else if (sale.paymentType == "آجل") sale.total else 0.0,
                                dateText = formatDateTime(sale.saleDateMillis),
                                extraNotes = if (sale.deliveryAddress.isNotBlank()) "توصيل: ${sale.deliveryAddress} (${sale.deliveryPhone})" else "",
                                partyPhone = sale.deliveryPhone
                            )
                        },
                        onEditSale = { sale, cust, pay, disc, paid, dateMs, invType, done ->
                            onUpdateSaleInvoice(sale, cust, pay, disc, paid, dateMs, invType, done)
                        },
                        onDeleteSale = { sale, done ->
                            onDeleteSaleInvoice(sale, done)
                        }
                    )
                }

                if (showInvoiceDatePicker) {
                    AaishaDatePickerModal(
                        initialDateMillis = posDraft.invoiceDateMillis,
                        onDismiss = { showInvoiceDatePicker = false },
                        onConfirm = { pickedMillis ->
                            onUpdateDraft { it.copy(invoiceDateMillis = pickedMillis) }
                            showInvoiceDatePicker = false
                        }
                    )
                }

                editingSaleForDate?.let { targetSale ->
                    AaishaDatePickerModal(
                        initialDateMillis = targetSale.saleDateMillis,
                        onDismiss = { editingSaleForDate = null },
                        onConfirm = { pickedMillis ->
                            onUpdateSaleDate(targetSale.id, pickedMillis)
                            editingSaleForDate = null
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

                // RAISED & COMPACT TOP ACTION BAR: Invoice # + Date + Previous + Print + Save + Item Tools
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 3.dp,
                    shadowElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        // Top Row 1: Invoice #, Date, Previous, Print Preview, Save Sale
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = RoyalBlue.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.3f)),
                                modifier = Modifier.testTag("pos_locked_invoice_number_input")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(Icons.Filled.Lock, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(12.dp))
                                    Text(
                                        text = nextAutoInvoiceNumber,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = RoyalBlue,
                                        maxLines = 1
                                    )
                                }
                            }

                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .clickable { showInvoiceDatePicker = true }
                                    .testTag("pos_edit_invoice_date_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(Icons.Filled.CalendarMonth, contentDescription = "تعديل التاريخ", tint = RoyalBlue, modifier = Modifier.size(13.dp))
                                    Text(
                                        text = formatDateOnly(posDraft.invoiceDateMillis),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        modifier = Modifier.testTag("pos_selected_invoice_date_text")
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = { showPreviousSalesDialog = true },
                                contentPadding = PaddingValues(horizontal = 7.dp, vertical = 0.dp),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .height(34.dp)
                                    .testTag("pos_previous_sales_button")
                            ) {
                                Icon(Icons.Filled.History, contentDescription = "المبيعات السابقة", modifier = Modifier.size(14.dp), tint = RoyalBlue)
                                Spacer(Modifier.width(3.dp))
                                Text("${salesList.size}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                            }

                            Spacer(Modifier.weight(1f))

                            OutlinedButton(
                                onClick = {
                                    val summaryLines = cartItems.joinToString("\n") {
                                        val discNote = if (it.discountAmount > 0.001) " (-${formatMoney(it.discountAmount)})" else ""
                                        "${it.product.name} (${formatQty(it.quantity)}) × ${formatMoney(it.unitPrice)}$discNote = ${formatMoney(it.lineNetTotal)}"
                                    }
                                    previewInvoiceData = InvoicePrintData(
                                        invoiceTitle = "معاينة ${posDraft.selectedInvoiceType}",
                                        invoiceNumber = nextAutoInvoiceNumber,
                                        partyLabel = posDraft.selectedCustomerName,
                                        paymentLabel = if (targetVault.isNotBlank()) "${posDraft.selectedPaymentType} ($targetVault)" else posDraft.selectedPaymentType,
                                        itemsSummary = summaryLines,
                                        subtotal = subtotal,
                                        discount = discount,
                                        deliveryFee = deliveryFee,
                                        total = netTotal,
                                        paidAmount = effectivePaid,
                                        remainingAmount = remainingAmount,
                                        dateText = formatDateTime(posDraft.invoiceDateMillis),
                                        extraNotes = if (posDraft.selectedPaymentType == "دليفري") "توصيل: ${posDraft.deliveryAddress} (${posDraft.deliveryPhone})" else "",
                                        partyPhone = matchedCustomer?.phone ?: posDraft.deliveryPhone
                                    )
                                },
                                enabled = cartItems.isNotEmpty(),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .height(36.dp)
                                    .testTag("pos_print_preview_button")
                            ) {
                                Icon(Icons.Filled.Print, contentDescription = "معاينة وطباعة الفاتورة", modifier = Modifier.size(16.dp), tint = if (cartItems.isNotEmpty()) RoyalBlue else Color.Gray)
                            }

                            Button(
                                onClick = {
                                    if (remainingAmount > 0.001 && matchedCustomer == null) {
                                        onNotify("يرجى اختيار عميل مسجل عند وجود مبلغ متبقي على الفاتورة", true)
                                        return@Button
                                    }
                                    onCompleteSale(
                                        posDraft.selectedCustomerName,
                                        posDraft.selectedPaymentType,
                                        cartItems,
                                        discount,
                                        targetVault,
                                        posDraft.deliveryPhone,
                                        posDraft.deliveryAddress,
                                        deliveryFee,
                                        posDraft.invoiceDateMillis,
                                        effectivePaid,
                                        posDraft.selectedInvoiceType
                                    ) { savedSale ->
                                        quickSearch = ""
                                        previewInvoiceData = InvoicePrintData(
                                            invoiceTitle = savedSale.invoiceType.ifBlank { "فاتورة مبيعات" },
                                            invoiceNumber = savedSale.invoiceNumber,
                                            partyLabel = savedSale.customerName,
                                            paymentLabel = if (savedSale.vault.isNotBlank()) "${savedSale.paymentType} (${savedSale.vault})" else savedSale.paymentType,
                                            itemsSummary = savedSale.itemsSummary,
                                            subtotal = savedSale.subtotal,
                                            discount = savedSale.discount,
                                            deliveryFee = savedSale.deliveryFee,
                                            total = savedSale.total,
                                            paidAmount = savedSale.paidAmount,
                                            remainingAmount = savedSale.remainingAmount,
                                            dateText = formatDateTime(savedSale.saleDateMillis),
                                            extraNotes = if (savedSale.deliveryAddress.isNotBlank()) "توصيل: ${savedSale.deliveryAddress} (${savedSale.deliveryPhone})" else "",
                                            partyPhone = matchedCustomer?.phone ?: savedSale.deliveryPhone
                                        )
                                    }
                                },
                                enabled = cartItems.isNotEmpty(),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .height(36.dp)
                                    .testTag("complete_pos_sale_button")
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("حفظ (${cartItems.size})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                            }
                        }

                        // Top Row 2: Lookup, Barcode, New Product, Clear Cart
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { showQuickLookupDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = Color(0xFF0A0F1E)),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .weight(1.1f)
                                    .height(38.dp)
                                    .testTag("pos_quick_lookup_button")
                            ) {
                                Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("الأصناف", fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }

                            Button(
                                onClick = { showBarcodeScanner = true },
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .testTag("pos_barcode_scanner_button")
                            ) {
                                Icon(Icons.Filled.QrCodeScanner, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("الباركود", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }

                            Button(
                                onClick = { showAddProductDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .testTag("pos_add_new_product_button")
                            ) {
                                Icon(Icons.Filled.AddBox, contentDescription = "إضافة صنف جديد", modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("صنف جديد", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }

                            IconButton(
                                onClick = { onClearDraft() },
                                enabled = cartItems.isNotEmpty(),
                                modifier = Modifier
                                    .size(38.dp)
                                    .testTag("pos_clear_cart_button")
                            ) {
                                Icon(
                                    Icons.Filled.DeleteSweep,
                                    contentDescription = "تفريغ السلة",
                                    tint = if (cartItems.isNotEmpty()) CrimsonAlert else Color.Gray
                                )
                            }
                        }
                    }
                }

                // CENTER COMPACT WORKSPACE
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Smart Instant Search Box (Full Width)
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = quickSearch,
                                onValueChange = { next ->
                                    quickSearch = next
                                    val clean = next.trim()
                                    if (clean.length >= 4) {
                                        val exactBarcodeMatch = shopProducts.firstOrNull { p ->
                                            p.allCodes().any { c -> c.equals(clean, ignoreCase = true) }
                                        }
                                        if (exactBarcodeMatch != null) {
                                            addProductToCart(exactBarcodeMatch)
                                        }
                                    }
                                },
                                placeholder = { Text("بحث سريع بالاسم أو الكود أو الباركود...", style = MaterialTheme.typography.bodySmall) },
                                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(18.dp)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = { addProductByQuery(quickSearch) },
                                    onDone = { addProductByQuery(quickSearch) }
                                ),
                                trailingIcon = {
                                    if (quickSearch.isNotEmpty()) {
                                        IconButton(onClick = { quickSearch = "" }) {
                                            Icon(Icons.Filled.Close, contentDescription = "مسح")
                                        }
                                    } else {
                                        IconButton(onClick = { addProductByQuery(quickSearch) }) {
                                            Icon(Icons.Filled.AddCircle, contentDescription = "إضافة للسلة", tint = RoyalBlue)
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pos_search_barcode_input")
                            )

                            if (quickSearch.isNotBlank()) {
                                val mainWarehouseMatches = remember(allProducts, quickSearch) {
                                    allProducts.filter {
                                        it.warehouse != AaishaConstants.SHOP_WAREHOUSE && it.matchesCodeOrName(quickSearch)
                                    }
                                }
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("pos_live_search_results_card"),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.35f)),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = "الأصناف المطابقة (${visibleProducts.size}) — اضغط للإضافة الفورية:",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = RoyalBlue
                                        )
                                        if (visibleProducts.isEmpty()) {
                                            Text(
                                                text = if (mainWarehouseMatches.isNotEmpty()) {
                                                    "لا يوجد في مخزن المحل — متاح (${mainWarehouseMatches.size}) في المخزن الرئيسي"
                                                } else {
                                                    "لا توجد أصناف مطابقة — اضغط «صنف جديد» لإضافته"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        } else {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(max = 260.dp)
                                                    .verticalScroll(rememberScrollState()),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                visibleProducts.take(15).forEach { prod ->
                                                    val wholesaleShown = if (prod.wholesalePrice > 0.0) prod.wholesalePrice else prod.sellPrice
                                                    Surface(
                                                        color = RoyalBlue.copy(alpha = 0.06f),
                                                        shape = RoundedCornerShape(10.dp),
                                                        border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.16f)),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clickable { itemModalTargetProduct = prod }
                                                            .testTag("pos_search_hit_${prod.id}")
                                                    ) {
                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                                Text(
                                                                    text = prod.name,
                                                                    fontWeight = FontWeight.ExtraBold,
                                                                    style = MaterialTheme.typography.bodyMedium,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                                Row(
                                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                                    verticalAlignment = Alignment.CenterVertically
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
                                                                }
                                                                Text(
                                                                    text = "متاح: ${formatQty(prod.quantity)} • كود: ${prod.sku.ifBlank { prod.allCodes().firstOrNull() ?: "—" }}",
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                                )
                                                            }
                                                            IconButton(onClick = { addProductToCart(prod) }) {
                                                                Icon(Icons.Filled.AddCircle, contentDescription = "إضافة سريعة", tint = EmeraldDark)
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

                    // CUSTOMER + DROPDOWNS (INVOICE TYPE & PAYMENT METHOD) + DETAILS + PRICING + DISCOUNT
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ExposedDropdownMenuBox(
                                        expanded = customerExpanded,
                                        onExpandedChange = { customerExpanded = !customerExpanded },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        OutlinedTextField(
                                            value = posDraft.selectedCustomerName,
                                            onValueChange = {},
                                            readOnly = true,
                                            singleLine = true,
                                            label = { Text("العميل") },
                                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = customerExpanded) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                        )
                                        ExposedDropdownMenu(
                                            expanded = customerExpanded,
                                            onDismissRequest = { customerExpanded = false }
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("عميل نقدي") },
                                                onClick = {
                                                    onUpdateDraft { it.copy(selectedCustomerName = "نقدي") }
                                                    customerExpanded = false
                                                }
                                            )
                                            customers.forEach { c ->
                                                DropdownMenuItem(
                                                    text = { Text("${c.name} (${c.pricingType} • رصيد: ${formatMoney(c.openingBalance)})") },
                                                    onClick = {
                                                        onUpdateDraft { d ->
                                                            d.copy(
                                                                selectedCustomerName = c.name,
                                                                selectedPricingTier = if (c.pricingType in AaishaConstants.PRICING_TYPES) c.pricingType else d.selectedPricingTier,
                                                                deliveryPhone = d.deliveryPhone.ifBlank { c.phone }
                                                            )
                                                        }
                                                        customerExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    // Add New Customer Inline Button
                                    Button(
                                        onClick = { showAddCustomerDialog = true },
                                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("pos_add_customer_button")
                                    ) {
                                        Icon(Icons.Filled.PersonAdd, contentDescription = "إضافة عميل جديد", modifier = Modifier.size(18.dp))
                                    }
                                }

                                // 2-Column Dropdowns: Invoice Type + Payment Method
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Invoice Type Dropdown (قائمة اختيار نوع الفاتورة)
                                    ExposedDropdownMenuBox(
                                        expanded = invoiceTypeExpanded,
                                        onExpandedChange = { invoiceTypeExpanded = !invoiceTypeExpanded },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("pos_invoice_type_dropdown")
                                    ) {
                                        OutlinedTextField(
                                            value = posDraft.selectedInvoiceType,
                                            onValueChange = {},
                                            readOnly = true,
                                            singleLine = true,
                                            label = { Text("نوع الفاتورة", style = MaterialTheme.typography.labelSmall) },
                                            textStyle = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = invoiceTypeExpanded) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                        )
                                        ExposedDropdownMenu(
                                            expanded = invoiceTypeExpanded,
                                            onDismissRequest = { invoiceTypeExpanded = false }
                                        ) {
                                            AaishaConstants.INVOICE_TYPES.forEach { invType ->
                                                DropdownMenuItem(
                                                    text = { Text(invType, fontWeight = if (posDraft.selectedInvoiceType == invType) FontWeight.ExtraBold else FontWeight.Normal) },
                                                    onClick = {
                                                        onUpdateDraft { it.copy(selectedInvoiceType = invType) }
                                                        invoiceTypeExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    // Payment Method Dropdown (قائمة منسدلة لاختيار الدفع)
                                    ExposedDropdownMenuBox(
                                        expanded = paymentExpanded,
                                        onExpandedChange = { paymentExpanded = !paymentExpanded },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("pos_payment_dropdown")
                                    ) {
                                        OutlinedTextField(
                                            value = posDraft.selectedPaymentType,
                                            onValueChange = {},
                                            readOnly = true,
                                            singleLine = true,
                                            label = { Text("طريقة الدفع", style = MaterialTheme.typography.labelSmall) },
                                            textStyle = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = paymentExpanded) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                        )
                                        ExposedDropdownMenu(
                                            expanded = paymentExpanded,
                                            onDismissRequest = { paymentExpanded = false }
                                        ) {
                                            AaishaConstants.SALE_PAYMENT_TYPES.forEach { pt ->
                                                DropdownMenuItem(
                                                    text = { Text(pt, fontWeight = if (posDraft.selectedPaymentType == pt) FontWeight.ExtraBold else FontWeight.Normal) },
                                                    onClick = {
                                                        onUpdateDraft { d ->
                                                            d.copy(
                                                                selectedPaymentType = pt,
                                                                paidManuallyEdited = false,
                                                                paidText = ""
                                                            )
                                                        }
                                                        paymentExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                // Live Customer Details Panel (الاسم • التسعير • الرصيد السابق • الرصيد الحالي)
                                Surface(
                                    color = RoyalBlue.copy(alpha = 0.06f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.2f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("pos_customer_details_card")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "العميل: ${matchedCustomer?.name ?: posDraft.selectedCustomerName}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            Surface(
                                                color = EmeraldDark.copy(alpha = 0.14f),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = "${matchedCustomer?.pricingType ?: posDraft.selectedPricingTier}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = EmeraldDark,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "السابق: ${formatMoney(previousCustomerBalance)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "الحالي: ${formatMoney(projectedCustomerBalance)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (projectedCustomerBalance > 0.001) CrimsonAlert else EmeraldDark,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }

                                // Compact Pricing Tier Chips + Discount Input
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AaishaConstants.PRICING_TYPES.forEach { tier ->
                                        FilterChip(
                                            selected = posDraft.selectedPricingTier == tier,
                                            onClick = {
                                                onUpdateDraft {
                                                    it.copy(
                                                        selectedPricingTier = tier,
                                                        cartUnitPrices = emptyMap(),
                                                        cartPriceTierLabels = emptyMap()
                                                    )
                                                }
                                            },
                                            label = { Text(tier, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }

                                if (posDraft.selectedPaymentType == "دليفري") {
                                    Surface(
                                        color = AmberGold.copy(alpha = 0.12f),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.4f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Filled.LocalShipping, contentDescription = null, tint = AmberGold, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("بيانات توصيل الدليفري", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                OutlinedTextField(
                                                    value = posDraft.deliveryPhone,
                                                    onValueChange = { v -> onUpdateDraft { it.copy(deliveryPhone = v) } },
                                                    label = { Text("هاتف التوصيل") },
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                                    singleLine = true,
                                                    modifier = Modifier.weight(1.2f)
                                                )
                                                OutlinedTextField(
                                                    value = posDraft.deliveryFeeText,
                                                    onValueChange = { v -> onUpdateDraft { it.copy(deliveryFeeText = v) } },
                                                    label = { Text("رسوم التوصيل") },
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                    singleLine = true,
                                                    modifier = Modifier.weight(0.9f)
                                                )
                                            }
                                            OutlinedTextField(
                                                value = posDraft.deliveryAddress,
                                                onValueChange = { v -> onUpdateDraft { it.copy(deliveryAddress = v) } },
                                                label = { Text("عنوان التوصيل بالتفصيل") },
                                                singleLine = true,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                AaishaConstants.VAULT_TYPES.forEach { v ->
                                                    FilterChip(
                                                        selected = posDraft.deliveryCollectionVault == v,
                                                        onClick = { onUpdateDraft { it.copy(deliveryCollectionVault = v) } },
                                                        label = { Text(v.replace("التلقائية الرئيسية", "الرئيسية"), style = MaterialTheme.typography.labelSmall) },
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = posDraft.discountText,
                                    onValueChange = { v -> onUpdateDraft { it.copy(discountText = v) } },
                                    label = { Text("الخصم على الفاتورة (ج.م)", style = MaterialTheme.typography.labelSmall) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    // BASKET CARD (Compact size for tighter screen layout)
                    item {
                        if (cartItems.isEmpty()) {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 108.dp)
                                    .testTag("pos_empty_cart_card"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.2.dp, RoyalBlue.copy(alpha = 0.28f)),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 108.dp)
                                        .padding(14.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Surface(
                                            color = RoyalBlue.copy(alpha = 0.10f),
                                            shape = RoundedCornerShape(50),
                                            modifier = Modifier.size(44.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Filled.ShoppingCart,
                                                    contentDescription = "السلة فارغة",
                                                    tint = RoyalBlue,
                                                    modifier = Modifier.size(24.dp)
                                                )
                                            }
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = "السلة فارغة من شاشة البيع",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.testTag("pos_empty_cart_label")
                                            )
                                            Text(
                                                text = "ابحث بالاسم أو امسح الباركود لإضافة الأصناف",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            PosProBasketCard(
                                cartItems = cartItems,
                                subtotal = subtotal,
                                discount = discount,
                                deliveryFee = deliveryFee,
                                netTotal = netTotal,
                                paymentLabel = if (targetVault.isNotBlank()) "${posDraft.selectedPaymentType} • $targetVault" else "${posDraft.selectedPaymentType} (حساب العميل)",
                                onIncrement = { prod -> addProductToCart(prod) },
                                onDecrement = { prod ->
                                    onUpdateDraft { draft ->
                                        val mutable = draft.cartQuantities.toMutableMap()
                                        val cur = mutable[prod.id] ?: 0.0
                                        val next = (cur - 1.0).coerceAtLeast(0.0)
                                        if (next <= 0.0) {
                                            mutable.remove(prod.id)
                                            val nextPrices = draft.cartUnitPrices.toMutableMap().apply { remove(prod.id) }
                                            val nextDiscs = draft.cartItemDiscounts.toMutableMap().apply { remove(prod.id) }
                                            val nextTiers = draft.cartPriceTierLabels.toMutableMap().apply { remove(prod.id) }
                                            draft.copy(
                                                cartQuantities = mutable,
                                                cartUnitPrices = nextPrices,
                                                cartItemDiscounts = nextDiscs,
                                                cartPriceTierLabels = nextTiers
                                            )
                                        } else {
                                            mutable[prod.id] = next
                                            draft.copy(cartQuantities = mutable)
                                        }
                                    }
                                },
                                onEditLine = { prod -> itemModalTargetProduct = prod },
                                onRemoveLine = { prod ->
                                    onUpdateDraft { draft ->
                                        val mutable = draft.cartQuantities.toMutableMap().apply { remove(prod.id) }
                                        val nextPrices = draft.cartUnitPrices.toMutableMap().apply { remove(prod.id) }
                                        val nextDiscs = draft.cartItemDiscounts.toMutableMap().apply { remove(prod.id) }
                                        val nextTiers = draft.cartPriceTierLabels.toMutableMap().apply { remove(prod.id) }
                                        draft.copy(
                                            cartQuantities = mutable,
                                            cartUnitPrices = nextPrices,
                                            cartItemDiscounts = nextDiscs,
                                            cartPriceTierLabels = nextTiers
                                        )
                                    }
                                }
                            )
                        }
                    }
                }

                // SLIM BOTTOM SUMMARY STRIP: الإجمالي / المدفوع / الباقي (action buttons moved to top)
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 6.dp,
                    shadowElevation = 8.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = EmeraldDark.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                                Text("الإجمالي", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(formatMoney(netTotal), style = MaterialTheme.typography.titleSmall, color = EmeraldDark, fontWeight = FontWeight.ExtraBold)
                            }
                        }

                        OutlinedTextField(
                            value = if (posDraft.paidManuallyEdited) posDraft.paidText else String.format(Locale.US, "%.0f", effectivePaid),
                            onValueChange = { v ->
                                onUpdateDraft { it.copy(paidText = v, paidManuallyEdited = true) }
                            },
                            label = { Text("المدفوع", style = MaterialTheme.typography.labelSmall) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .weight(1.1f)
                                .testTag("pos_paid_amount_input")
                        )

                        Surface(
                            color = if (remainingAmount > 0.001) CrimsonAlert.copy(alpha = 0.09f) else RoyalBlue.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                                Text("الباقي", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = formatMoney(remainingAmount),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (remainingAmount > 0.001) CrimsonAlert else RoyalBlue,
                                    fontWeight = FontWeight.ExtraBold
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
private fun PosProBasketCard(
    cartItems: List<PosCartItem>,
    subtotal: Double,
    discount: Double,
    deliveryFee: Double,
    netTotal: Double,
    paymentLabel: String,
    onIncrement: (AaishaProduct) -> Unit,
    onDecrement: (AaishaProduct) -> Unit,
    onEditLine: (AaishaProduct) -> Unit,
    onRemoveLine: (AaishaProduct) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().testTag("pos_pro_basket_card"),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, EmeraldDark.copy(alpha = 0.35f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.ShoppingCart, contentDescription = null, tint = EmeraldDark)
                    Spacer(Modifier.width(6.dp))
                    Text("سلة البيع (${cartItems.size} صنف)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                }
                Surface(color = RoyalBlue.copy(alpha = 0.12f), shape = RoundedCornerShape(8.dp)) {
                    Text(paymentLabel, style = MaterialTheme.typography.labelSmall, color = RoyalBlue, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                }
            }

            HorizontalDivider()

            cartItems.forEach { line ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onEditLine(line.product) }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Product Name + Tier/Edit/Delete on top
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = line.product.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (line.priceTierLabel.isNotBlank() || line.discountAmount > 0.001) {
                                    val infoParts = buildList {
                                        if (line.priceTierLabel.isNotBlank()) add(line.priceTierLabel)
                                        if (line.discountAmount > 0.001) add("خصم: ${formatMoney(line.discountAmount)}")
                                    }.joinToString(" • ")
                                    Text(
                                        text = infoParts,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = RoyalBlue,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onEditLine(line.product) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = "تفاصيل وسعر الصنف", tint = RoyalBlue, modifier = Modifier.size(17.dp))
                            }
                            IconButton(
                                onClick = { onRemoveLine(line.product) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = "حذف البند", tint = CrimsonAlert, modifier = Modifier.size(18.dp))
                            }
                        }

                        // Below Name: السعر / الكمية (stepper) / الإجمالي
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("السعر", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(formatMoney(line.unitPrice), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = RoyalBlue)
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { onDecrement(line.product) }, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.Filled.Remove, contentDescription = "إنقاص")
                                }
                                Text(
                                    text = formatQty(line.quantity),
                                    fontWeight = FontWeight.ExtraBold,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                )
                                IconButton(onClick = { onIncrement(line.product) }, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.Filled.Add, contentDescription = "زيادة", tint = RoyalBlue)
                                }
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text("الإجمالي", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = formatMoney(line.lineNetTotal),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EmeraldDark,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider()

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("الإجمالي الفرعي:", style = MaterialTheme.typography.bodySmall)
                Text(formatMoney(subtotal), fontWeight = FontWeight.Bold)
            }
            if (discount > 0.0) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("الخصم:", style = MaterialTheme.typography.bodySmall, color = CrimsonAlert)
                    Text("-${formatMoney(discount)}", fontWeight = FontWeight.Bold, color = CrimsonAlert)
                }
            }
            if (deliveryFee > 0.0) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("رسوم الدليفري:", style = MaterialTheme.typography.bodySmall, color = AmberGold)
                    Text("+${formatMoney(deliveryFee)}", fontWeight = FontWeight.Bold, color = AmberGold)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("الصافي المستحق:", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                Text(formatMoney(netTotal), style = MaterialTheme.typography.titleMedium, color = EmeraldDark, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InlineAddCustomerDialog(
    nextAutoCode: String,
    onDismiss: () -> Unit,
    onSave: (AaishaCustomer) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var pricingType by remember { mutableStateOf("قطاعي") }
    var openingBalanceText by remember { mutableStateOf("0") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة عميل جديد سريع", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = nextAutoCode,
                    onValueChange = {},
                    readOnly = true,
                    enabled = false,
                    label = { Text("كود العميل التلقائي (ثابت)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم العميل *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("inline_customer_name_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("رقم الهاتف") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AaishaConstants.PRICING_TYPES.forEach { pt ->
                        FilterChip(
                            selected = pricingType == pt,
                            onClick = { pricingType = pt },
                            label = { Text(pt, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                OutlinedTextField(
                    value = openingBalanceText,
                    onValueChange = { openingBalanceText = it },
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
                    if (clean.isNotEmpty()) {
                        onSave(
                            AaishaCustomer(
                                code = nextAutoCode,
                                name = clean,
                                phone = phone.trim(),
                                pricingType = pricingType,
                                openingBalance = (openingBalanceText.trim().toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                            )
                        )
                    }
                },
                enabled = name.trim().isNotEmpty(),
                modifier = Modifier.testTag("inline_customer_save_button")
            ) {
                Text("حفظ واختيار")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
private fun PosPreviousSalesDialog(
    sales: List<AaishaSaleTransaction>,
    customers: List<AaishaCustomer>,
    onDismiss: () -> Unit,
    onPreviewPrint: (AaishaSaleTransaction) -> Unit,
    onEditSale: (AaishaSaleTransaction, String, String, Double, Double, Long, String, () -> Unit) -> Unit,
    onDeleteSale: (AaishaSaleTransaction, () -> Unit) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var editingSale by remember { mutableStateOf<AaishaSaleTransaction?>(null) }
    var deletingSale by remember { mutableStateOf<AaishaSaleTransaction?>(null) }

    val filtered = remember(sales, search) {
        val sorted = sales.sortedByDescending { it.saleDateMillis }
        val q = search.trim()
        if (q.isEmpty()) sorted
        else sorted.filter {
            it.invoiceNumber.contains(q, ignoreCase = true) ||
                it.invoiceType.contains(q, ignoreCase = true) ||
                it.customerName.contains(q, ignoreCase = true) ||
                it.itemsSummary.contains(q, ignoreCase = true)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
                .widthIn(max = 600.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, tint = RoyalBlue)
                        Spacer(Modifier.width(8.dp))
                        Text("المبيعات السابقة (${filtered.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "إغلاق")
                    }
                }

                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("ابحث برقم الفاتورة أو اسم العميل...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("previous_sales_search_input")
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(400.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.id }) { sale ->
                        val invNum = sale.invoiceNumber.ifBlank { "1001" }
                        val invTypeLabel = sale.invoiceType.ifBlank { AaishaConstants.INVOICE_TYPES.first() }
                        val paidVal = if (sale.paidAmount > 0.0 || sale.remainingAmount > 0.0) sale.paidAmount else if (sale.paymentType == "آجل") 0.0 else sale.total
                        val remVal = if (sale.paidAmount > 0.0 || sale.remainingAmount > 0.0) sale.remainingAmount else if (sale.paymentType == "آجل") sale.total else 0.0

                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Surface(color = RoyalBlue.copy(alpha = 0.14f), shape = RoundedCornerShape(6.dp)) {
                                            Text(invNum, color = RoyalBlue, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                                        }
                                        Surface(color = AmberGold.copy(alpha = 0.16f), shape = RoundedCornerShape(6.dp)) {
                                            Text(invTypeLabel, color = Color(0xFF7A5300), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                        }
                                        Text("${sale.customerName} (${sale.paymentType})", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Text(formatMoney(sale.total), color = EmeraldDark, fontWeight = FontWeight.ExtraBold)
                                }
                                if (sale.itemsSummary.isNotBlank()) {
                                    Text(sale.itemsSummary, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("مدفوع: ${formatMoney(paidVal)} • باقي: ${formatMoney(remVal)}", style = MaterialTheme.typography.labelSmall, color = RoyalBlue)
                                    Text(formatDateTime(sale.saleDateMillis), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { onPreviewPrint(sale) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = 40.dp)
                                    ) {
                                        Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(16.dp), tint = RoyalBlue)
                                        Spacer(Modifier.width(4.dp))
                                        Text("طباعة/واتس", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                                    }
                                    OutlinedButton(
                                        onClick = { editingSale = sale },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = 40.dp)
                                    ) {
                                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp), tint = AmberGold)
                                        Spacer(Modifier.width(4.dp))
                                        Text("تعديل", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                                    }
                                    IconButton(
                                        onClick = { deletingSale = sale },
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(Icons.Filled.Delete, contentDescription = "حذف الفاتورة", tint = CrimsonAlert)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingSale?.let { target ->
        var custName by remember(target) { mutableStateOf(target.customerName) }
        var payType by remember(target) { mutableStateOf(target.paymentType) }
        var invType by remember(target) { mutableStateOf(target.invoiceType.ifBlank { AaishaConstants.INVOICE_TYPES.first() }) }
        var discText by remember(target) { mutableStateOf(target.discount.toString()) }
        val initPaid = if (target.paidAmount > 0.0 || target.remainingAmount > 0.0) target.paidAmount else if (target.paymentType == "آجل") 0.0 else target.total
        var paidText by remember(target) { mutableStateOf(initPaid.toString()) }
        var dateMillis by remember(target) { mutableLongStateOf(target.saleDateMillis) }
        var pickDate by remember { mutableStateOf(false) }

        if (pickDate) {
            AaishaDatePickerModal(
                initialDateMillis = dateMillis,
                onDismiss = { pickDate = false },
                onConfirm = { picked ->
                    dateMillis = picked
                    pickDate = false
                }
            )
        }

        AlertDialog(
            onDismissRequest = { editingSale = null },
            title = { Text("تعديل فاتورة #${target.invoiceNumber}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = custName,
                        onValueChange = { custName = it },
                        label = { Text("العميل") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        AaishaConstants.INVOICE_TYPES.forEach { itype ->
                            FilterChip(
                                selected = invType == itype,
                                onClick = { invType = itype },
                                label = { Text(itype, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        AaishaConstants.SALE_PAYMENT_TYPES.forEach { pt ->
                            FilterChip(
                                selected = payType == pt,
                                onClick = { payType = pt },
                                label = { Text(pt, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = discText,
                            onValueChange = { discText = it },
                            label = { Text("الخصم") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = paidText,
                            onValueChange = { paidText = it },
                            label = { Text("المدفوع") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedButton(onClick = { pickDate = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.EditCalendar, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("التاريخ: ${formatDateOnly(dateMillis)}")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onEditSale(
                            target,
                            custName,
                            payType,
                            discText.trim().toDoubleOrNull() ?: target.discount,
                            paidText.trim().toDoubleOrNull() ?: initPaid,
                            dateMillis,
                            invType
                        ) { editingSale = null }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark)
                ) { Text("حفظ التعديل") }
            },
            dismissButton = {
                TextButton(onClick = { editingSale = null }) { Text("إلغاء") }
            }
        )
    }

    deletingSale?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingSale = null },
            title = { Text("حذف الفاتورة #${target.invoiceNumber}", fontWeight = FontWeight.Bold, color = CrimsonAlert) },
            text = { Text("هل أنت متأكد من حذف فاتورة العميل «${target.customerName}» بقيمة ${formatMoney(target.total)}؟") },
            confirmButton = {
                Button(
                    onClick = { onDeleteSale(target) { deletingSale = null } },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonAlert)
                ) { Text("تأكيد الحذف") }
            },
            dismissButton = {
                TextButton(onClick = { deletingSale = null }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun QuickProductLookupDialog(
    allProducts: List<AaishaProduct>,
    onDismiss: () -> Unit,
    onAddFromShop: (AaishaProduct) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var showCostProfit by remember { mutableStateOf(false) }
    var showCameraScan by remember { mutableStateOf(false) }

    val filtered = remember(allProducts, query) {
        if (query.isBlank()) allProducts else allProducts.filter { it.matchesCodeOrName(query) }
    }

    if (showCameraScan) {
        AaishaBarcodeScannerDialog(
            title = "بحث سريع بكاميرا الباركود",
            hint = "امسح الباركود أو اكتب اسم الصنف...",
            namedSampleCodes = allProducts.flatMap { p -> p.allCodes().map { c -> c to p.name } },
            onDismiss = { showCameraScan = false },
            onScanned = { scanned ->
                showCameraScan = false
                query = scanned
            }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
                .widthIn(max = 580.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Inventory, contentDescription = null, tint = AmberGold)
                        Spacer(Modifier.width(8.dp))
                        Text("معرفة الأصناف السريعة للكاشير", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "إغلاق")
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("ابحث بالاسم أو الكود أو الباركود...") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_lookup_search_input")
                    )
                    Button(
                        onClick = { showCameraScan = true },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                        modifier = Modifier.height(52.dp)
                    ) {
                        Icon(Icons.Filled.QrCodeScanner, contentDescription = "كاميرا الباركود")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("إظهار سعر التكلفة وهامش الربح", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = showCostProfit, onCheckedChange = { showCostProfit = it })
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.id }) { prod ->
                        val inShop = prod.warehouse == AaishaConstants.SHOP_WAREHOUSE && prod.quantity > 0.0
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(prod.name, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = "${prod.warehouse} • متاح: ${formatQty(prod.quantity)} (${prod.stockStatus})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (prod.quantity > 0) RoyalBlue else CrimsonAlert
                                    )
                                    Text(
                                        text = "سعر البيع: ${formatMoney(prod.sellPrice)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = EmeraldDark,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (showCostProfit) {
                                        Text(
                                            text = "التكلفة: ${formatMoney(prod.costPrice)} • الهامش: ${String.format(Locale.US, "%.1f%%", prod.marginPercent)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "الباركود: ${prod.allCodes().joinToString(" | ")}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (inShop) {
                                    Button(
                                        onClick = { onAddFromShop(prod) },
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                                        modifier = Modifier.height(42.dp)
                                    ) {
                                        Text("أضف", style = MaterialTheme.typography.labelMedium)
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
