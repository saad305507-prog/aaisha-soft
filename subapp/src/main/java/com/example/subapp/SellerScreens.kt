package com.example.subapp

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VolumeUp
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.Locale

private val RoyalBlue = Color(0xFF1D4ED8)
private val RoyalBlueDark = Color(0xFF0F172A)
private val EmeraldDark = Color(0xFF047857)
private val AmberGold = Color(0xFFD97706)
private val CrimsonAlert = Color(0xFFDC2626)

private enum class SellerTab(val title: String, val icon: ImageVector) {
    POS("البيع", Icons.Filled.PointOfSale),
    CATALOG("الأصناف", Icons.Filled.Inventory2),
    PURCHASES("المشتريات", Icons.Filled.ShoppingBag),
    SAFE("الخزنة", Icons.Filled.AccountBalanceWallet),
    SYNC_INTERCOM("التواصل", Icons.Filled.Sync)
}

@Composable
fun SellerSubAppRoot(viewModel: SellerViewModel) {
    val session by viewModel.sessionConfig.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val customers by viewModel.customers.collectAsStateWithLifecycle()
    val outbox by viewModel.outbox.collectAsStateWithLifecycle()
    val syncLogs by viewModel.syncLogs.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val isConnected by viewModel.isConnectedToMaster.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { (msg, _) ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (!session.isPaired) {
                SellerPairingScreen(
                    initialSession = session,
                    onPair = { serial, host, port, name, phone ->
                        viewModel.discoverAndPair(serial, host, port, name, phone)
                    },
                    onImportConfigJson = { json -> viewModel.importMasterConfigJson(json) }
                )
            } else if (session.deviceStatus != "active") {
                SellerDeviceLockedScreen(
                    session = session,
                    onRefreshStatus = { viewModel.pullNow(silent = false) },
                    onUnpair = { viewModel.disconnectPairing() }
                )
            } else {
                SellerWorkspaceScreen(
                    session = session,
                    products = products,
                    customers = customers,
                    outbox = outbox,
                    syncLogs = syncLogs,
                    isConnected = isConnected,
                    statusBanner = statusBanner,
                    viewModel = viewModel
                )
            }

            if (isBusy) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                )
            }
        }
    }
}

@Composable
private fun SellerPairingScreen(
    initialSession: SellerSessionConfig,
    onPair: (String, String, String, String, String) -> Unit,
    onImportConfigJson: (String) -> Unit
) {
    val context = LocalContext.current
    var serial by remember { mutableStateOf(initialSession.activationSerial) }
    var masterHost by remember { mutableStateOf(initialSession.masterHost) }
    var masterPort by remember { mutableStateOf(initialSession.masterPort.toString()) }
    var sellerName by remember { mutableStateOf(initialSession.sellerName) }
    var sellerPhone by remember { mutableStateOf(initialSession.sellerPhone) }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            }.getOrNull()?.let { text ->
                onImportConfigJson(text)
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(4.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.horizontalGradient(listOf(EmeraldDark, RoyalBlueDark)))
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "تطبيق عائشة سوفت — نظام البائع الفرعي",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Text(
                        text = "نسخة بائع مخصصة تعمل بالربط التلقائي بالسريل مع التطبيق الرئيسي (إرسال واستقبال فوري بدون صلاحيات ماستر)",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Link, contentDescription = null, tint = RoyalBlue)
                        Spacer(Modifier.width(8.dp))
                        Text("بيانات الربط بالسريل", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }

                    OutlinedTextField(
                        value = serial,
                        onValueChange = { if (it.length <= 15) serial = it },
                        label = { Text("سريل الربط مع التطبيق الرئيسي *") },
                        placeholder = { Text("مثال: 01044335944") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("seller_pair_serial_input")
                    )

                    OutlinedTextField(
                        value = sellerName,
                        onValueChange = { sellerName = it },
                        label = { Text("اسم البائع / جهاز الفرع *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("seller_pair_name_input")
                    )

                    OutlinedTextField(
                        value = sellerPhone,
                        onValueChange = { sellerPhone = it },
                        label = { Text("هاتف البائع") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = masterHost,
                            onValueChange = { masterHost = it },
                            label = { Text("IP الماستر (اختياري للبحث التلقائي)") },
                            placeholder = { Text("تلقائي أو 192.168.x.x") },
                            singleLine = true,
                            modifier = Modifier.weight(1.5f).testTag("seller_pair_host_input")
                        )
                        OutlinedTextField(
                            value = masterPort,
                            onValueChange = { masterPort = it },
                            label = { Text("المنفذ") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(0.7f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = masterHost.isBlank(),
                            onClick = { masterHost = "" },
                            label = { Text("بحث تلقائي في الشبكة") }
                        )
                        FilterChip(
                            selected = masterHost == "127.0.0.1",
                            onClick = { masterHost = "127.0.0.1" },
                            label = { Text("نفس الجهاز (127.0.0.1)") }
                        )
                    }

                    Button(
                        onClick = { onPair(serial, masterHost, masterPort, sellerName, sellerPhone) },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("seller_pair_connect_button")
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("ربط وتفعيل البائع بالسريل الآن", fontWeight = FontWeight.ExtraBold)
                    }

                    OutlinedButton(
                        onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.UploadFile, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("استيراد ملف إعدادات الفرعي (.json)")
                    }
                }
            }
        }
    }
}

@Composable
private fun SellerDeviceLockedScreen(
    session: SellerSessionConfig,
    onRefreshStatus: () -> Unit,
    onUnpair: () -> Unit
) {
    val isOff = session.deviceStatus == "off"
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Filled.Lock,
            contentDescription = "الجهاز مقيد من الإدارة",
            tint = CrimsonAlert,
            modifier = Modifier.size(64.dp)
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = if (isOff) "تم إيقاف جهاز البائع من التطبيق الرئيسي" else "تم تجميد جهاز البائع مؤقتاً من الإدارة",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            color = CrimsonAlert
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "يرجى التواصل مع إدارة ${session.companyName} لإعادة تفعيل جهاز «${session.sellerName}».",
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(Modifier.height(20.dp))
        Button(onClick = onRefreshStatus, colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue)) {
            Icon(Icons.Filled.Sync, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("التحقق من حالة التفعيل الآن")
        }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onUnpair) {
            Text("تغيير السريل / إعادة الربط")
        }
    }
}

@Composable
private fun SellerWorkspaceScreen(
    session: SellerSessionConfig,
    products: List<SellerProduct>,
    customers: List<SellerCustomer>,
    outbox: List<SellerPendingAction>,
    syncLogs: List<SellerSyncLogEntry>,
    isConnected: Boolean,
    statusBanner: String,
    viewModel: SellerViewModel
) {
    val allowedTabs = remember(session.permissions) {
        buildList {
            if (session.permissions.allowSales) add(SellerTab.POS)
            if (session.permissions.allowPrices || !session.permissions.allowSales) add(SellerTab.CATALOG)
            if (session.permissions.allowPurchases) add(SellerTab.PURCHASES)
            if (session.permissions.allowSafe) add(SellerTab.SAFE)
            add(SellerTab.SYNC_INTERCOM)
        }
    }
    var selectedTab by remember(allowedTabs) { mutableStateOf(allowedTabs.first()) }
    val pendingCount = outbox.count { !it.synced }

    Scaffold(
        bottomBar = {
            NavigationBar {
                allowedTabs.forEach { tab ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        icon = { Icon(tab.icon, contentDescription = tab.title) },
                        label = {
                            val lbl = if (tab == SellerTab.SYNC_INTERCOM && pendingCount > 0) "${tab.title} ($pendingCount)" else tab.title
                            Text(lbl, maxLines = 1, style = MaterialTheme.typography.labelSmall)
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Top Live Master Link Bar
            Surface(
                color = if (isConnected) EmeraldDark else RoyalBlueDark,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${session.companyName} • بائع: ${session.sellerName}",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = statusBanner,
                            color = Color.White.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(onClick = {
                            viewModel.pullNow(silent = false)
                            viewModel.flushPendingOutboxNow()
                        }) {
                            Icon(Icons.Filled.Sync, contentDescription = "مزامنة الآن", tint = AmberGold)
                        }
                        IconButton(onClick = { viewModel.disconnectPairing() }) {
                            Icon(Icons.Filled.Link, contentDescription = "تغيير الربط", tint = Color.White)
                        }
                    }
                }
            }

            if (session.lastAlertMessage.isNotBlank()) {
                Surface(
                    color = AmberGold.copy(alpha = 0.16f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.VolumeUp, contentDescription = null, tint = AmberGold, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "تنبيه الإدارة: ${session.lastAlertMessage}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = AmberGold,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (selectedTab) {
                    SellerTab.POS -> SellerPosTab(
                        products = products,
                        customers = customers,
                        permissions = session.permissions,
                        viewModel = viewModel
                    )
                    SellerTab.CATALOG -> SellerCatalogTab(
                        products = products,
                        showCostProfit = session.permissions.showCostProfit,
                        onRefresh = { viewModel.pullNow(false) }
                    )
                    SellerTab.PURCHASES -> SellerPurchasesTab(viewModel = viewModel)
                    SellerTab.SAFE -> SellerSafeTab(viewModel = viewModel)
                    SellerTab.SYNC_INTERCOM -> SellerSyncAndIntercomTab(
                        session = session,
                        outbox = outbox,
                        syncLogs = syncLogs,
                        viewModel = viewModel
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SellerPosTab(
    products: List<SellerProduct>,
    customers: List<SellerCustomer>,
    permissions: SellerPermissions,
    viewModel: SellerViewModel
) {
    var search by remember { mutableStateOf("") }
    var selectedCustomer by remember { mutableStateOf("نقدي") }
    var selectedInvoiceType by remember { mutableStateOf(SellerConstants.INVOICE_TYPES.first()) }
    var selectedPaymentType by remember { mutableStateOf(SellerConstants.PAYMENT_TYPES.first()) }
    var selectedPricingTier by remember { mutableStateOf(SellerConstants.PRICING_TIERS.first()) }
    var discountText by remember { mutableStateOf("0") }
    var paidText by remember { mutableStateOf("") }
    var paidManual by remember { mutableStateOf(false) }
    var deliveryPhone by remember { mutableStateOf("") }
    var deliveryAddress by remember { mutableStateOf("") }

    var custExpanded by remember { mutableStateOf(false) }
    var invTypeExpanded by remember { mutableStateOf(false) }
    var payExpanded by remember { mutableStateOf(false) }

    val cart = remember { mutableStateListOf<SellerCartLine>() }

    val visibleProducts = remember(products, search) {
        val q = search.trim()
        if (q.isEmpty()) products.take(20)
        else products.filter { it.matches(q) }.take(25)
    }

    val subtotal = cart.sumOf { it.lineTotal }
    val maxAllowedDiscount = if (permissions.allowDiscount) {
        (subtotal * (permissions.maxDiscountPercent / 100.0)).coerceIn(0.0, subtotal)
    } else 0.0
    val discount = (discountText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, maxAllowedDiscount)
    val total = (subtotal - discount).coerceAtLeast(0.0)
    val effectivePaid = if (paidManual && paidText.isNotBlank()) {
        (paidText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, total)
    } else if (selectedPaymentType == "آجل") 0.0 else total
    val remaining = (total - effectivePaid).coerceAtLeast(0.0)

    fun addProduct(p: SellerProduct) {
        val idx = cart.indexOfFirst { it.product.id == p.id }
        val unitPrice = p.priceForTier(selectedPricingTier)
        if (idx >= 0) {
            val cur = cart[idx]
            if (cur.quantity < p.quantity || p.quantity <= 0.0) {
                cart[idx] = cur.copy(quantity = cur.quantity + 1.0)
            }
        } else {
            cart.add(SellerCartLine(product = p, quantity = 1.0, unitPrice = unitPrice))
        }
        search = ""
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Raised Top Bar with Save + Clear
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
                        viewModel.submitSaleToMaster(
                            customerName = selectedCustomer,
                            invoiceType = selectedInvoiceType,
                            paymentType = selectedPaymentType,
                            cart = cart.toList(),
                            discount = discount,
                            paidAmount = effectivePaid,
                            deliveryPhone = deliveryPhone,
                            deliveryAddress = deliveryAddress
                        ) {
                            cart.clear()
                            discountText = "0"
                            paidText = ""
                            paidManual = false
                        }
                    },
                    enabled = cart.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).height(40.dp).testTag("seller_complete_sale_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("حفظ وإرسال للماستر (${cart.size})", fontWeight = FontWeight.ExtraBold, maxLines = 1)
                }

                OutlinedButton(
                    onClick = { cart.clear() },
                    enabled = cart.isNotEmpty(),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(40.dp)
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = "تفريغ", tint = CrimsonAlert, modifier = Modifier.size(16.dp))
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("ابحث بالاسم أو الكود أو الباركود...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = RoyalBlue) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("seller_pos_search")
                )
            }

            if (search.isNotBlank()) {
                items(visibleProducts, key = { it.id }) { prod ->
                    Surface(
                        color = RoyalBlue.copy(alpha = 0.06f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.2f)),
                        modifier = Modifier.fillMaxWidth().clickable { addProduct(prod) }
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(prod.name, fontWeight = FontWeight.Bold)
                                Text(
                                    "السعر: ${formatSellerMoney(prod.priceForTier(selectedPricingTier))} • متاح: ${formatSellerQty(prod.quantity)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldDark
                                )
                            }
                            Icon(Icons.Filled.Add, contentDescription = "إضافة", tint = RoyalBlue)
                        }
                    }
                }
            }

            item {
                Card(shape = RoundedCornerShape(14.dp)) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ExposedDropdownMenuBox(expanded = custExpanded, onExpandedChange = { custExpanded = !custExpanded }) {
                            OutlinedTextField(
                                value = selectedCustomer,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("العميل") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(custExpanded) },
                                modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            )
                            ExposedDropdownMenu(expanded = custExpanded, onDismissRequest = { custExpanded = false }) {
                                DropdownMenuItem(text = { Text("نقدي") }, onClick = { selectedCustomer = "نقدي"; custExpanded = false })
                                customers.forEach { c ->
                                    val custLabel = if (permissions.showDebt) {
                                        "${c.name} (رصيد: ${formatSellerMoney(c.balance)})"
                                    } else {
                                        c.name
                                    }
                                    DropdownMenuItem(
                                        text = { Text(custLabel) },
                                        onClick = {
                                            selectedCustomer = c.name
                                            if (c.pricingType in SellerConstants.PRICING_TIERS) selectedPricingTier = c.pricingType
                                            custExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ExposedDropdownMenuBox(
                                expanded = invTypeExpanded,
                                onExpandedChange = { invTypeExpanded = !invTypeExpanded },
                                modifier = Modifier.weight(1f)
                            ) {
                                OutlinedTextField(
                                    value = selectedInvoiceType,
                                    onValueChange = {},
                                    readOnly = true,
                                    singleLine = true,
                                    label = { Text("نوع الفاتورة", style = MaterialTheme.typography.labelSmall) },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(invTypeExpanded) },
                                    modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                )
                                ExposedDropdownMenu(expanded = invTypeExpanded, onDismissRequest = { invTypeExpanded = false }) {
                                    SellerConstants.INVOICE_TYPES.forEach { itype ->
                                        DropdownMenuItem(text = { Text(itype) }, onClick = { selectedInvoiceType = itype; invTypeExpanded = false })
                                    }
                                }
                            }

                            ExposedDropdownMenuBox(
                                expanded = payExpanded,
                                onExpandedChange = { payExpanded = !payExpanded },
                                modifier = Modifier.weight(1f)
                            ) {
                                OutlinedTextField(
                                    value = selectedPaymentType,
                                    onValueChange = {},
                                    readOnly = true,
                                    singleLine = true,
                                    label = { Text("الدفع", style = MaterialTheme.typography.labelSmall) },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(payExpanded) },
                                    modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                )
                                ExposedDropdownMenu(expanded = payExpanded, onDismissRequest = { payExpanded = false }) {
                                    SellerConstants.PAYMENT_TYPES.forEach { pt ->
                                        DropdownMenuItem(
                                            text = { Text(pt) },
                                            onClick = {
                                                selectedPaymentType = pt
                                                paidManual = false
                                                paidText = ""
                                                payExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        if (selectedPaymentType == "دليفري") {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedTextField(
                                    value = deliveryPhone,
                                    onValueChange = { deliveryPhone = it },
                                    label = { Text("هاتف التوصيل") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = deliveryAddress,
                                    onValueChange = { deliveryAddress = it },
                                    label = { Text("العنوان") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1.3f)
                                )
                            }
                        }

                        if (permissions.allowDiscount) {
                            OutlinedTextField(
                                value = discountText,
                                onValueChange = { discountText = it },
                                label = { Text("الخصم (بحد أقصى ${permissions.maxDiscountPercent.toInt()}%)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            if (cart.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.25f))
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("سلة البائع فارغة", fontWeight = FontWeight.Bold)
                            Text(
                                "ابحث بالأعلى لإضافة أصناف (${products.size} صنف متزامن من الماستر)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(cart, key = { it.product.id }) { line ->
                    Card(shape = RoundedCornerShape(12.dp)) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(line.product.name, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                                IconButton(onClick = { cart.remove(line) }, modifier = Modifier.size(30.dp)) {
                                    Icon(Icons.Filled.Delete, contentDescription = "حذف", tint = CrimsonAlert, modifier = Modifier.size(18.dp))
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("السعر: ${formatSellerMoney(line.unitPrice)}", style = MaterialTheme.typography.labelMedium, color = RoyalBlue)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = {
                                        val idx = cart.indexOf(line)
                                        if (idx >= 0) {
                                            if (line.quantity <= 1.0) cart.removeAt(idx)
                                            else cart[idx] = line.copy(quantity = line.quantity - 1.0)
                                        }
                                    }) { Icon(Icons.Filled.Remove, contentDescription = "إنقاص") }
                                    Text(formatSellerQty(line.quantity), fontWeight = FontWeight.Bold)
                                    IconButton(onClick = {
                                        val idx = cart.indexOf(line)
                                        if (idx >= 0) cart[idx] = line.copy(quantity = line.quantity + 1.0)
                                    }) { Icon(Icons.Filled.Add, contentDescription = "زيادة", tint = RoyalBlue) }
                                }
                                Text(formatSellerMoney(line.lineTotal), fontWeight = FontWeight.ExtraBold, color = EmeraldDark)
                            }
                        }
                    }
                }
            }
        }

        // Bottom Paid / Remaining / Total Bar
        Surface(tonalElevation = 6.dp, shadowElevation = 6.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(color = EmeraldDark.copy(alpha = 0.1f), shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f)) {
                    Column(Modifier.padding(6.dp)) {
                        Text("الإجمالي", style = MaterialTheme.typography.labelSmall)
                        Text(formatSellerMoney(total), color = EmeraldDark, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.labelLarge)
                    }
                }
                OutlinedTextField(
                    value = if (paidManual) paidText else String.format(Locale.US, "%.0f", effectivePaid),
                    onValueChange = { paidText = it; paidManual = true },
                    label = { Text("المدفوع", style = MaterialTheme.typography.labelSmall) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1.1f)
                )
                Surface(color = RoyalBlue.copy(alpha = 0.08f), shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f)) {
                    Column(Modifier.padding(6.dp)) {
                        Text("الباقي", style = MaterialTheme.typography.labelSmall)
                        Text(formatSellerMoney(remaining), color = if (remaining > 0.001) CrimsonAlert else RoyalBlue, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun SellerCatalogTab(
    products: List<SellerProduct>,
    showCostProfit: Boolean,
    onRefresh: () -> Unit
) {
    var q by remember { mutableStateOf("") }
    val filtered = remember(products, q) {
        if (q.isBlank()) products else products.filter { it.matches(q) }
    }
    Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = q,
                onValueChange = { q = it },
                placeholder = { Text("بحث في أصناف المخزن المخصص...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(onClick = onRefresh) {
                Icon(Icons.Filled.CloudDownload, contentDescription = "تحديث")
            }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(filtered, key = { it.id }) { p ->
                Card(shape = RoundedCornerShape(12.dp)) {
                    Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(p.name, fontWeight = FontWeight.Bold)
                            Text("متاح: ${formatSellerQty(p.quantity)}", color = if (p.quantity > 0) EmeraldDark else CrimsonAlert, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            "قطاعي: ${formatSellerMoney(p.sellPrice)} • جملة: ${formatSellerMoney(if (p.wholesalePrice > 0) p.wholesalePrice else p.sellPrice)} • كود: ${p.sku}",
                            style = MaterialTheme.typography.labelSmall,
                            color = RoyalBlue
                        )
                        if (showCostProfit && p.costPrice > 0.0) {
                            val profit = p.sellPrice - p.costPrice
                            Text(
                                "التكلفة: ${formatSellerMoney(p.costPrice)} • صافي الربح: ${formatSellerMoney(profit)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldDark
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SellerPurchasesTab(viewModel: SellerViewModel) {
    var supplier by remember { mutableStateOf("") }
    var itemName by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var qty by remember { mutableStateOf("1") }
    var paid by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("تسجيل مشتريات فرع وإرسالها للماستر", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
        OutlinedTextField(value = supplier, onValueChange = { supplier = it }, label = { Text("اسم المورد") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = itemName, onValueChange = { itemName = it }, label = { Text("اسم الصنف *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text("سعر الوحدة") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(value = qty, onValueChange = { qty = it }, label = { Text("الكمية") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
        }
        OutlinedTextField(value = paid, onValueChange = { paid = it }, label = { Text("المدفوع") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())

        Button(
            onClick = {
                val pVal = price.toDoubleOrNull() ?: 0.0
                val qVal = (qty.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.1)
                val paidVal = paid.toDoubleOrNull() ?: (pVal * qVal)
                if (itemName.isNotBlank() && pVal > 0.0) {
                    viewModel.submitPurchaseToMaster(supplier, itemName, pVal, qVal, paidVal) {
                        itemName = ""; price = ""; qty = "1"; paid = ""
                    }
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Icon(Icons.Filled.CloudUpload, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("حفظ وإرسال المشتريات للماستر", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SellerSafeTab(viewModel: SellerViewModel) {
    var entryKind by remember { mutableStateOf("income") }
    var title by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("حركات الخزنة والمصروفات للفرع", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = entryKind == "income", onClick = { entryKind = "income" }, label = { Text("توريد / تحصيل") })
            FilterChip(selected = entryKind == "expense", onClick = { entryKind = "expense" }, label = { Text("مصروف فرع") })
        }
        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("البيان *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("المبلغ *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("ملاحظات") }, modifier = Modifier.fillMaxWidth())

        Button(
            onClick = {
                val amt = amount.toDoubleOrNull() ?: 0.0
                if (title.isNotBlank() && amt > 0.0) {
                    viewModel.submitSafeEntryToMaster(entryKind, title, amt, notes) {
                        title = ""; amount = ""; notes = ""
                    }
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("إرسال الحركة لخزنة الماستر", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SellerSyncAndIntercomTab(
    session: SellerSessionConfig,
    outbox: List<SellerPendingAction>,
    syncLogs: List<SellerSyncLogEntry>,
    viewModel: SellerViewModel
) {
    var messageInput by remember { mutableStateOf("") }
    val pending = outbox.count { !it.synced }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Mic, contentDescription = null, tint = AmberGold)
                        Spacer(Modifier.width(6.dp))
                        Text("التواصل واللاسلكي مع الماستر", fontWeight = FontWeight.ExtraBold)
                    }
                    Text(
                        "وضع المزامنة: ${if (session.permissions.syncBulkMode) "جماعي" else "فردي"} • المعلّق للإرسال: $pending",
                        style = MaterialTheme.typography.labelMedium,
                        color = RoyalBlue
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { viewModel.flushPendingOutboxNow() },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("إرسال للماستر")
                        }
                        OutlinedButton(
                            onClick = { viewModel.pullNow(silent = false) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("استقبال التحديث")
                        }
                    }

                    HorizontalDivider()

                    OutlinedTextField(
                        value = messageInput,
                        onValueChange = { messageInput = it },
                        label = { Text("رسالة فورية للإدارة (التطبيق الرئيسي)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            viewModel.sendIntercomMessageToMaster(messageInput) { messageInput = "" }
                        },
                        enabled = messageInput.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = AmberGold),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("إرسال رسالة فورية للماستر", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Text("سجل الإرسال والاستقبال (${syncLogs.size})", fontWeight = FontWeight.Bold)
        }

        items(syncLogs, key = { it.id }) { log ->
            val isSent = log.direction == "sent"
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isSent) EmeraldDark.copy(alpha = 0.08f) else RoyalBlue.copy(alpha = 0.08f)
                )
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(log.detail, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        Text("${if (isSent) "إرسال للماستر" else "استقبال من الماستر"} • ${log.scope}", style = MaterialTheme.typography.labelSmall)
                    }
                    Text(log.atIso, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
