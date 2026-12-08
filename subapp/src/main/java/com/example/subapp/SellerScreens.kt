package com.example.subapp

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.Locale

private val RoyalBlue = Color(0xFF1D4ED8)
private val RoyalBlueDark = Color(0xFF0F172A)
private val EmeraldDark = Color(0xFF047857)
private val AmberGold = Color(0xFFD97706)
private val CrimsonAlert = Color(0xFFDC2626)

enum class SellerTab(val title: String, val icon: ImageVector) {
    HOME("الوجهة", Icons.Filled.Home),
    POS("البيع", Icons.Filled.PointOfSale),
    CATALOG("الأصناف", Icons.Filled.Inventory2),
    PURCHASES("المشتريات", Icons.Filled.ShoppingBag),
    SAFE("الخزنة", Icons.Filled.AccountBalanceWallet),
    SYNC_INTERCOM("التواصل", Icons.Filled.Sync),
    SETTINGS("الإعدادات", Icons.Filled.Settings)
}

@Composable
fun SellerSubAppRoot(viewModel: SellerViewModel) {
    val context = LocalContext.current
    val session by viewModel.sessionConfig.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val customers by viewModel.customers.collectAsStateWithLifecycle()
    val suppliers by viewModel.suppliers.collectAsStateWithLifecycle()
    val outbox by viewModel.outbox.collectAsStateWithLifecycle()
    val syncLogs by viewModel.syncLogs.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val isConnected by viewModel.isConnectedToMaster.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val localWifiIp by viewModel.localWifiIp.collectAsStateWithLifecycle()
    val pendingNotificationPrompt by viewModel.pendingNotificationPrompt.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    val localApkPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.installPickedApkUri(context, uri, promptCloseAfter = true)
        }
    }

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
            if (!session.isLoggedIn) {
                SellerLoginScreen(
                    initialSession = session,
                    localWifiIp = localWifiIp,
                    onLogin = viewModel::loginSeller,
                    onFastDiscoverWifi = viewModel::fastDiscoverWifiIp,
                    onPairMaster = viewModel::discoverAndPair,
                    onImportConfigJson = viewModel::importMasterConfigJson,
                    onExitApp = viewModel::requestCloseApp
                )
            } else if (session.isPaired && session.deviceStatus != "active") {
                SellerDeviceLockedScreen(
                    session = session,
                    onRefreshStatus = { viewModel.pullNow(silent = false) },
                    onResetPairing = { viewModel.disconnectPairing() },
                    onLogout = { viewModel.logoutSeller() }
                )
            } else {
                SellerWorkspaceScreen(
                    session = session,
                    localWifiIp = localWifiIp,
                    products = products,
                    customers = customers,
                    suppliers = suppliers,
                    outbox = outbox,
                    syncLogs = syncLogs,
                    isConnected = isConnected,
                    statusBanner = statusBanner,
                    viewModel = viewModel,
                    onPickLocalApk = {
                        localApkPickerLauncher.launch(arrayOf("application/vnd.android.package-archive", "*/*"))
                    }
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

    pendingNotificationPrompt?.let { prompt ->
        SellerUpdateAndNotificationOptionsDialog(
            prompt = prompt,
            session = session,
            onInstallFromMaster = { closeAfter ->
                viewModel.downloadAndInstallUpdate(context, promptCloseAfter = closeAfter)
            },
            onPickLocalApkAndInstall = {
                localApkPickerLauncher.launch(arrayOf("application/vnd.android.package-archive", "*/*"))
            },
            onCloseAppAfterUpdate = {
                viewModel.requestCloseApp()
            },
            onDismiss = viewModel::dismissNotificationPrompt
        )
    }
}

@Composable
private fun SellerDeviceLockedScreen(
    session: SellerSessionConfig,
    onRefreshStatus: () -> Unit,
    onResetPairing: () -> Unit,
    onLogout: () -> Unit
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
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onResetPairing) {
                Text("إعادة ضبط اتصال الواي فاي")
            }
            TextButton(onClick = onLogout) {
                Text("تسجيل الخروج", color = CrimsonAlert)
            }
        }
    }
}

@Composable
private fun SellerWorkspaceScreen(
    session: SellerSessionConfig,
    localWifiIp: String,
    products: List<SellerProduct>,
    customers: List<SellerCustomer>,
    suppliers: List<SellerSupplier>,
    outbox: List<SellerPendingAction>,
    syncLogs: List<SellerSyncLogEntry>,
    isConnected: Boolean,
    statusBanner: String,
    viewModel: SellerViewModel,
    onPickLocalApk: () -> Unit
) {
    val allowedTabs = remember(session.permissions) {
        buildList {
            add(SellerTab.HOME)
            if (session.permissions.allowSales) add(SellerTab.POS)
            if (session.permissions.allowPrices || !session.permissions.allowSales) add(SellerTab.CATALOG)
            if (session.permissions.allowPurchases) add(SellerTab.PURCHASES)
            if (session.permissions.allowSafe) add(SellerTab.SAFE)
            add(SellerTab.SYNC_INTERCOM)
            add(SellerTab.SETTINGS)
        }
    }
    val bottomBarTabs = remember(allowedTabs) {
        val middle = allowedTabs
            .filter { it != SellerTab.HOME && it != SellerTab.SETTINGS }
            .take(3)
        listOf(SellerTab.HOME) + middle + listOf(SellerTab.SETTINGS)
    }
    var selectedTab by remember(session.isLoggedIn) { mutableStateOf(SellerTab.HOME) }
    var showExitDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = selectedTab != SellerTab.HOME) {
        selectedTab = SellerTab.HOME
    }

    val pendingCount = outbox.count { !it.synced }
    val hasUpdateAvailable = session.permissions.allowUpdates &&
        session.updateVersionCode > BuildConfig.VERSION_CODE

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text("خروج من الجلسة", fontWeight = FontWeight.ExtraBold) },
            text = { Text("اختر تسجيل الخروج للعودة إلى شاشة الدخول أو إغلاق التطبيق بالكامل.") },
            confirmButton = {
                Button(
                    onClick = {
                        showExitDialog = false
                        viewModel.logoutSeller()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonAlert, contentColor = Color.White),
                    modifier = Modifier.testTag("seller_dialog_logout_confirm")
                ) {
                    Text("تسجيل الخروج", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(
                        onClick = {
                            showExitDialog = false
                            viewModel.requestCloseApp()
                        },
                        modifier = Modifier.testTag("seller_dialog_exit_app_button")
                    ) {
                        Icon(Icons.Filled.PowerSettingsNew, contentDescription = null, tint = CrimsonAlert, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("إغلاق التطبيق", color = CrimsonAlert)
                    }
                    TextButton(onClick = { showExitDialog = false }) {
                        Text("إلغاء")
                    }
                }
            }
        )
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                bottomBarTabs.forEach { tab ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        icon = { Icon(tab.icon, contentDescription = tab.title) },
                        label = {
                            val lbl = if (tab == SellerTab.SETTINGS && hasUpdateAvailable) {
                                "${tab.title} •"
                            } else if (tab == SellerTab.SYNC_INTERCOM && pendingCount > 0) {
                                "${tab.title} ($pendingCount)"
                            } else {
                                tab.title
                            }
                            Text(lbl, maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelSmall)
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
            // Clean Top Master Status & Settings / Logout Bar (No refresh or update buttons shown on Destination!)
            Surface(
                color = if (isConnected) EmeraldDark else RoyalBlueDark,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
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
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (selectedTab != SellerTab.HOME) {
                            IconButton(
                                onClick = { selectedTab = SellerTab.HOME },
                                modifier = Modifier.testTag("seller_top_home_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Home,
                                    contentDescription = "العودة إلى الوجهة",
                                    tint = Color.White
                                )
                            }
                        }
                        IconButton(
                            onClick = { selectedTab = SellerTab.SETTINGS },
                            modifier = Modifier.testTag("seller_top_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = "الإعدادات والتحديثات",
                                tint = if (hasUpdateAvailable) AmberGold else Color.White
                            )
                        }
                        TextButton(
                            onClick = { showExitDialog = true },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("seller_top_logout_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                contentDescription = "خروج",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("خروج", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            if (session.lastAlertMessage.isNotBlank()) {
                Surface(
                    color = AmberGold.copy(alpha = 0.16f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.openNotificationOptionsDialog(type = "alert") }
                        .testTag("seller_alert_notification_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = AmberGold, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "تنبيه الإدارة: ${session.lastAlertMessage} (اضغط للخيارات)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = AmberGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (selectedTab) {
                    SellerTab.HOME -> SellerHomeDestinationTab(
                        session = session,
                        isConnected = isConnected,
                        localWifiIp = localWifiIp,
                        productsCount = products.size,
                        pendingOutboxCount = pendingCount,
                        allowedTabs = allowedTabs,
                        onNavigateToTab = { selectedTab = it },
                        onLogout = { showExitDialog = true }
                    )
                    SellerTab.POS -> SellerPosTab(
                        products = products,
                        customers = customers,
                        permissions = session.permissions,
                        viewModel = viewModel
                    )
                    SellerTab.CATALOG -> SellerCatalogTab(
                        products = products,
                        showCostProfit = session.permissions.showCostProfit
                    )
                    SellerTab.PURCHASES -> SellerPurchasesTab(
                        products = products,
                        suppliers = suppliers,
                        viewModel = viewModel
                    )
                    SellerTab.SAFE -> SellerSafeTab(viewModel = viewModel)
                    SellerTab.SYNC_INTERCOM -> SellerSyncAndIntercomTab(
                        session = session,
                        outbox = outbox,
                        syncLogs = syncLogs,
                        viewModel = viewModel
                    )
                    SellerTab.SETTINGS -> SellerSettingsTab(
                        session = session,
                        localWifiIp = localWifiIp,
                        isConnected = isConnected,
                        viewModel = viewModel,
                        onPickLocalApk = onPickLocalApk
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
    var productDropdownExpanded by remember { mutableStateOf(false) }
    var selectedDropdownProductName by remember { mutableStateOf("") }
    var showBarcodeScanner by remember { mutableStateOf(false) }
    var showDigitalPicker by remember { mutableStateOf(false) }
    var showDiscountDialog by remember { mutableStateOf(false) }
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
        selectedDropdownProductName = p.name
        search = ""
    }

    if (showBarcodeScanner) {
        SellerBarcodeScannerDialog(
            title = "قارئ الباركود السريع (البيع)",
            products = products,
            onDismiss = { showBarcodeScanner = false },
            onScanned = { code ->
                showBarcodeScanner = false
                val matched = products.firstOrNull { p ->
                    p.barcodes.any { it.equals(code, ignoreCase = true) } ||
                        p.sku.equals(code, ignoreCase = true) ||
                        p.matches(code)
                }
                if (matched != null) {
                    addProduct(matched)
                } else {
                    search = code
                }
            }
        )
    }

    if (showDigitalPicker) {
        SellerDigitalProductPickerDialog(
            products = products,
            pricingTier = selectedPricingTier,
            onOpenBarcodeScanner = { showBarcodeScanner = true },
            onSelectProduct = { prod -> addProduct(prod) },
            onDismiss = { showDigitalPicker = false }
        )
    }

    if (showDiscountDialog) {
        AlertDialog(
            onDismissRequest = { showDiscountDialog = false },
            title = { Text("تعديل الخصم", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = discountText,
                    onValueChange = { discountText = it },
                    label = { Text("قيمة الخصم (بحد أقصى ${permissions.maxDiscountPercent.toInt()}%)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = { showDiscountDialog = false }) { Text("حفظ") }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Dedicated Sales Top Bar: Invoice Type, Customer, Account Type (Expanded Sales Screen below!)
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1. Invoice Type Button
                Box(modifier = Modifier.weight(1f)) {
                    OutlinedButton(
                        onClick = { invTypeExpanded = true },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("seller_pos_top_invoice_type_button")
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("نوع الفاتورة", style = MaterialTheme.typography.labelSmall, color = RoyalBlue, maxLines = 1)
                            Text(selectedInvoiceType, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Icon(Icons.Filled.ArrowDropDown, contentDescription = "اختيار نوع الفاتورة", modifier = Modifier.size(18.dp))
                    }
                    DropdownMenu(expanded = invTypeExpanded, onDismissRequest = { invTypeExpanded = false }) {
                        SellerConstants.INVOICE_TYPES.forEach { itype ->
                            DropdownMenuItem(
                                text = { Text(itype) },
                                onClick = { selectedInvoiceType = itype; invTypeExpanded = false }
                            )
                        }
                    }
                }

                // 2. Customer Button
                Box(modifier = Modifier.weight(1f)) {
                    OutlinedButton(
                        onClick = { custExpanded = true },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("seller_pos_top_customer_button")
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("العميل", style = MaterialTheme.typography.labelSmall, color = RoyalBlue, maxLines = 1)
                            Text(selectedCustomer, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Icon(Icons.Filled.ArrowDropDown, contentDescription = "اختيار العميل", modifier = Modifier.size(18.dp))
                    }
                    DropdownMenu(expanded = custExpanded, onDismissRequest = { custExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text("نقدي") },
                            onClick = { selectedCustomer = "نقدي"; custExpanded = false }
                        )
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

                // 3. Account / Payment Type Button
                Box(modifier = Modifier.weight(1f)) {
                    OutlinedButton(
                        onClick = { payExpanded = true },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("seller_pos_top_account_type_button")
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("نوع الحساب", style = MaterialTheme.typography.labelSmall, color = RoyalBlue, maxLines = 1)
                            Text(selectedPaymentType, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Icon(Icons.Filled.ArrowDropDown, contentDescription = "اختيار نوع الحساب", modifier = Modifier.size(18.dp))
                    }
                    DropdownMenu(expanded = payExpanded, onDismissRequest = { payExpanded = false }) {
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
        }

        // Expanded Sales Canvas (Products Search / Picker + Full-Height Cart)
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (selectedPaymentType == "دليفري") {
                item {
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
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            placeholder = { Text("ابحث بالاسم أو الكود أو الباركود...") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = RoyalBlue) },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("seller_pos_search")
                        )
                        Button(
                            onClick = { showBarcodeScanner = true },
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue, contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .heightIn(min = 52.dp)
                                .testTag("seller_pos_barcode_scanner_button")
                        ) {
                            Icon(Icons.Filled.QrCodeScanner, contentDescription = "قارئ الباركود السريع", modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("باركود", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { showDigitalPicker = true },
                            colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("seller_pos_digital_picker_button")
                        ) {
                            Icon(Icons.Filled.Apps, contentDescription = "اختيار الصنف ديجيتال", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("اختيار الصنف ديجيتال", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                        }

                        ExposedDropdownMenuBox(
                            expanded = productDropdownExpanded,
                            onExpandedChange = { productDropdownExpanded = !productDropdownExpanded },
                            modifier = Modifier.weight(1.1f)
                        ) {
                            OutlinedTextField(
                                value = selectedDropdownProductName.ifBlank { "قائمة الأصناف (${products.size})" },
                                onValueChange = {},
                                readOnly = true,
                                singleLine = true,
                                label = { Text("الصنف", style = MaterialTheme.typography.labelSmall) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(productDropdownExpanded) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .testTag("seller_pos_product_dropdown")
                            )
                            ExposedDropdownMenu(
                                expanded = productDropdownExpanded,
                                onDismissRequest = { productDropdownExpanded = false }
                            ) {
                                if (products.isEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text("لا توجد أصناف متزامنة بعد") },
                                        onClick = { productDropdownExpanded = false }
                                    )
                                } else {
                                    products.take(60).forEach { prod ->
                                        DropdownMenuItem(
                                            text = {
                                                Text("${prod.name} • ${formatSellerMoney(prod.priceForTier(selectedPricingTier))} (متاح ${formatSellerQty(prod.quantity)})")
                                            },
                                            onClick = {
                                                addProduct(prod)
                                                productDropdownExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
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

            if (cart.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.25f))
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("سلة البيع فارغة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "اختر الأصناف من القائمة أو الباركود أو الديجيتال (${products.size} صنف متزامن)",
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
                                IconButton(onClick = { cart.remove(line) }, modifier = Modifier.size(32.dp)) {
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

        // Bottom Checkout Bar: Save + Clear + Totals + Optional Discount
        Surface(tonalElevation = 6.dp, shadowElevation = 6.dp, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                        modifier = Modifier.weight(1f)
                    )
                    Surface(color = RoyalBlue.copy(alpha = 0.08f), shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(0.95f)) {
                        Column(Modifier.padding(6.dp)) {
                            Text("الباقي", style = MaterialTheme.typography.labelSmall)
                            Text(formatSellerMoney(remaining), color = if (remaining > 0.001) CrimsonAlert else RoyalBlue, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    if (permissions.allowDiscount) {
                        OutlinedButton(
                            onClick = { showDiscountDialog = true },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Filled.Percent, contentDescription = "الخصم", modifier = Modifier.size(16.dp))
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("seller_complete_sale_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("حفظ وإرسال للماستر (${cart.size})", fontWeight = FontWeight.ExtraBold, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = { cart.clear() },
                        enabled = cart.isNotEmpty(),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = "تفريغ", tint = CrimsonAlert, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SellerCatalogTab(
    products: List<SellerProduct>,
    showCostProfit: Boolean
) {
    var q by remember { mutableStateOf("") }
    var showBarcodeScanner by remember { mutableStateOf(false) }
    val filtered = remember(products, q) {
        if (q.isBlank()) products else products.filter { it.matches(q) }
    }

    if (showBarcodeScanner) {
        SellerBarcodeScannerDialog(
            title = "بحث بالباركود السريع",
            products = products,
            onDismiss = { showBarcodeScanner = false },
            onScanned = { code ->
                showBarcodeScanner = false
                q = code
            }
        )
    }

    Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = q,
                onValueChange = { q = it },
                placeholder = { Text("بحث في أصناف المخزن المخصص...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(
                onClick = { showBarcodeScanner = true },
                modifier = Modifier.heightIn(min = 52.dp).testTag("seller_catalog_barcode_button")
            ) {
                Icon(Icons.Filled.QrCodeScanner, contentDescription = "قارئ الباركود")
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SellerPurchasesTab(
    products: List<SellerProduct>,
    suppliers: List<SellerSupplier>,
    viewModel: SellerViewModel
) {
    var supplier by remember { mutableStateOf("") }
    var supplierExpanded by remember { mutableStateOf(false) }
    var itemName by remember { mutableStateOf("") }
    var productExpanded by remember { mutableStateOf(false) }
    var showBarcodeScanner by remember { mutableStateOf(false) }
    var showDigitalPicker by remember { mutableStateOf(false) }
    var price by remember { mutableStateOf("") }
    var qty by remember { mutableStateOf("1") }
    var paid by remember { mutableStateOf("") }

    fun applySelectedProduct(prod: SellerProduct) {
        itemName = prod.name
        val suggestedPrice = if (prod.costPrice > 0.0) prod.costPrice else prod.sellPrice
        if (suggestedPrice > 0.0) {
            price = String.format(Locale.US, "%.2f", suggestedPrice)
        }
    }

    if (showBarcodeScanner) {
        SellerBarcodeScannerDialog(
            title = "قارئ الباركود للمشتريات",
            products = products,
            onDismiss = { showBarcodeScanner = false },
            onScanned = { code ->
                showBarcodeScanner = false
                val matched = products.firstOrNull { p ->
                    p.barcodes.any { it.equals(code, ignoreCase = true) } ||
                        p.sku.equals(code, ignoreCase = true) ||
                        p.matches(code)
                }
                if (matched != null) {
                    applySelectedProduct(matched)
                } else {
                    itemName = code
                }
            }
        )
    }

    if (showDigitalPicker) {
        SellerDigitalProductPickerDialog(
            products = products,
            pricingTier = "قطاعي",
            onOpenBarcodeScanner = { showBarcodeScanner = true },
            onSelectProduct = ::applySelectedProduct,
            onDismiss = { showDigitalPicker = false }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("تسجيل مشتريات فرع وإرسالها للماستر", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
        }
        item {
            ExposedDropdownMenuBox(
                expanded = supplierExpanded,
                onExpandedChange = { supplierExpanded = !supplierExpanded }
            ) {
                OutlinedTextField(
                    value = supplier,
                    onValueChange = { supplier = it },
                    label = { Text("اسم المورد (قائمة منسدلة أو إدخال يدوي)") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(supplierExpanded) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryEditable)
                        .testTag("seller_purchases_supplier_dropdown")
                )
                ExposedDropdownMenu(
                    expanded = supplierExpanded,
                    onDismissRequest = { supplierExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("مورد فرعي نقدي") },
                        onClick = { supplier = "مورد فرعي نقدي"; supplierExpanded = false }
                    )
                    suppliers.forEach { s ->
                        DropdownMenuItem(
                            text = { Text("${s.name}${if (s.phone.isNotBlank()) " • ${s.phone}" else ""}") },
                            onClick = {
                                supplier = s.name
                                supplierExpanded = false
                            }
                        )
                    }
                }
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { showDigitalPicker = true },
                    colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("seller_purchases_digital_picker_button")
                ) {
                    Icon(Icons.Filled.Apps, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("اختيار الصنف ديجيتال", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                }
                Button(
                    onClick = { showBarcodeScanner = true },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("seller_purchases_barcode_scanner_button")
                ) {
                    Icon(Icons.Filled.QrCodeScanner, contentDescription = "قارئ الباركود", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("باركود", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            }
        }
        item {
            ExposedDropdownMenuBox(
                expanded = productExpanded,
                onExpandedChange = { productExpanded = !productExpanded }
            ) {
                OutlinedTextField(
                    value = itemName,
                    onValueChange = { itemName = it },
                    label = { Text("اسم الصنف * (قائمة منسدلة من الماستر)") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(productExpanded) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryEditable)
                        .testTag("seller_purchases_product_dropdown")
                )
                ExposedDropdownMenu(
                    expanded = productExpanded,
                    onDismissRequest = { productExpanded = false }
                ) {
                    products.take(60).forEach { prod ->
                        DropdownMenuItem(
                            text = { Text("${prod.name} (متاح: ${formatSellerQty(prod.quantity)})") },
                            onClick = {
                                applySelectedProduct(prod)
                                productExpanded = false
                            }
                        )
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text("سعر الوحدة") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = qty, onValueChange = { qty = it }, label = { Text("الكمية") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
            }
        }
        item {
            OutlinedTextField(value = paid, onValueChange = { paid = it }, label = { Text("المدفوع") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
        }
        item {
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
                            Text("استقبال البيانات")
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
