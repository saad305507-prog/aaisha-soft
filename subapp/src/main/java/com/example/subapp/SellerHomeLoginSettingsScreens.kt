package com.example.subapp

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

private val BluePrimary = Color(0xFF1D4ED8)
private val NavyDark = Color(0xFF0F172A)
private val GreenEmerald = Color(0xFF047857)
private val GoldAmber = Color(0xFFD97706)
private val RedCrimson = Color(0xFFDC2626)

@Composable
fun SellerLoginScreen(
    initialSession: SellerSessionConfig,
    localWifiIp: String,
    onLogin: (username: String, password: String) -> Unit,
    onFastDiscoverWifi: (onFound: (String, Int, String) -> Unit) -> Unit,
    onPairMaster: (host: String, port: String, name: String, phone: String) -> Unit,
    onImportConfigJson: (String) -> Unit,
    onExitApp: () -> Unit
) {
    val context = LocalContext.current
    var username by remember(initialSession.loginUsername, initialSession.sellerName) {
        mutableStateOf(initialSession.loginUsername.ifBlank { initialSession.sellerName })
    }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    // Optional pre-login Wi-Fi link configuration (never shown forcibly after login)
    var showPreLoginWifiConfig by remember { mutableStateOf(false) }
    var masterHost by remember(initialSession.masterHost) { mutableStateOf(initialSession.masterHost) }
    var masterPort by remember(initialSession.masterPort) { mutableStateOf(initialSession.masterPort.toString()) }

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
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                elevation = CardDefaults.cardElevation(4.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.horizontalGradient(listOf(BluePrimary, NavyDark)))
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${initialSession.companyName} — التطبيق الفرعي",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Text(
                        text = "شاشة تسجيل دخول البائع للانتقال مباشرة إلى الوجهة الرئيسية",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = BluePrimary)
                        Spacer(Modifier.width(8.dp))
                        Text("تسجيل الدخول", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    }

                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("اسم المستخدم / البائع *") },
                        leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null, tint = BluePrimary) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("seller_login_username_input")
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("كلمة المرور / رمز الدخول *") },
                        placeholder = {
                            Text(
                                if (initialSession.loginPassword.isBlank()) {
                                    "أدخل رمزاً جديداً للدخول"
                                } else {
                                    "أدخل كلمة المرور المحفوظة"
                                }
                            )
                        },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (showPassword) "إخفاء كلمة المرور" else "إظهار كلمة المرور"
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("seller_login_password_input")
                    )

                    Button(
                        onClick = { onLogin(username, password) },
                        colors = ButtonDefaults.buttonColors(containerColor = GreenEmerald, contentColor = Color.White),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("seller_login_submit_button")
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("تسجيل الدخول إلى الوجهة", fontWeight = FontWeight.ExtraBold)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { showPreLoginWifiConfig = !showPreLoginWifiConfig },
                            modifier = Modifier.testTag("seller_login_toggle_wifi_setup_button")
                        ) {
                            Icon(Icons.Filled.Wifi, contentDescription = null, modifier = Modifier.size(16.dp), tint = BluePrimary)
                            Spacer(Modifier.width(4.dp))
                            Text("إعداد IP الواي فاي (اختياري)")
                        }

                        TextButton(
                            onClick = onExitApp,
                            modifier = Modifier.testTag("seller_login_exit_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, modifier = Modifier.size(16.dp), tint = RedCrimson)
                            Spacer(Modifier.width(4.dp))
                            Text("خروج", color = RedCrimson, fontWeight = FontWeight.Bold)
                        }
                    }

                    AnimatedVisibility(visible = showPreLoginWifiConfig) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (localWifiIp.isNotBlank()) {
                                Text(
                                    text = "IP جهازك على الواي فاي: $localWifiIp",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BluePrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = masterHost,
                                    onValueChange = { masterHost = it },
                                    label = { Text("IP الماستر") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1.5f)
                                )
                                OutlinedTextField(
                                    value = masterPort,
                                    onValueChange = { masterPort = it },
                                    label = { Text("المنفذ") },
                                    singleLine = true,
                                    modifier = Modifier.weight(0.7f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        onFastDiscoverWifi { foundHost, foundPort, _ ->
                                            masterHost = foundHost
                                            masterPort = foundPort.toString()
                                            onPairMaster(foundHost, foundPort.toString(), username, "")
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = BluePrimary),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Filled.Wifi, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("بحث IP بالواي فاي", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("استيراد JSON", maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class HomeDestCard(
    val tab: SellerTab,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val tag: String
)

@Composable
fun SellerHomeDestinationTab(
    session: SellerSessionConfig,
    isConnected: Boolean,
    localWifiIp: String,
    productsCount: Int,
    pendingOutboxCount: Int,
    allowedTabs: List<SellerTab>,
    onNavigateToTab: (SellerTab) -> Unit,
    onLogout: () -> Unit
) {
    val cards = remember(allowedTabs, productsCount, pendingOutboxCount) {
        listOfNotNull(
            if (SellerTab.POS in allowedTabs) HomeDestCard(
                tab = SellerTab.POS,
                title = "المبيعات (POS)",
                subtitle = "فواتير البيع والباركود السريع",
                icon = Icons.Filled.PointOfSale,
                accent = GreenEmerald,
                tag = "seller_home_card_pos"
            ) else null,
            if (SellerTab.CATALOG in allowedTabs) HomeDestCard(
                tab = SellerTab.CATALOG,
                title = "الأصناف والمخزن",
                subtitle = "$productsCount صنف متاح",
                icon = Icons.Filled.Inventory2,
                accent = BluePrimary,
                tag = "seller_home_card_catalog"
            ) else null,
            if (SellerTab.PURCHASES in allowedTabs) HomeDestCard(
                tab = SellerTab.PURCHASES,
                title = "المشتريات",
                subtitle = "فواتير الموردين والإضافة",
                icon = Icons.Filled.ShoppingBag,
                accent = GoldAmber,
                tag = "seller_home_card_purchases"
            ) else null,
            if (SellerTab.SAFE in allowedTabs) HomeDestCard(
                tab = SellerTab.SAFE,
                title = "الخزنة والمالية",
                subtitle = "التحصيل ومصروفات الفرع",
                icon = Icons.Filled.AccountBalanceWallet,
                accent = Color(0xFF0F766E),
                tag = "seller_home_card_safe"
            ) else null,
            if (SellerTab.SYNC_INTERCOM in allowedTabs) HomeDestCard(
                tab = SellerTab.SYNC_INTERCOM,
                title = "التواصل والرسائل",
                subtitle = if (pendingOutboxCount > 0) "$pendingOutboxCount عملية معلقة" else "اللاسلكي والإرسال",
                icon = Icons.Filled.Sync,
                accent = Color(0xFF4F46E5),
                tag = "seller_home_card_sync"
            ) else null,
            HomeDestCard(
                tab = SellerTab.SETTINGS,
                title = "قائمة الإعدادات",
                subtitle = "الربط بالواي فاي والتحديثات",
                icon = Icons.Filled.Settings,
                accent = NavyDark,
                tag = "seller_home_card_settings"
            )
        )
    }

    val rows = remember(cards) { cards.chunked(2) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Welcome & Wi-Fi Connection Strip (Zero update buttons shown on Destination!)
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = (if (isConnected) GreenEmerald else BluePrimary).copy(alpha = 0.1f),
                border = BorderStroke(1.dp, (if (isConnected) GreenEmerald else BluePrimary).copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "مرحباً، ${session.sellerName}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "${session.assignedWarehouse} • ${if (isConnected) "متصل بالماستر (${session.masterHost})" else "الوضع المحلي (واي فاي: ${localWifiIp.ifBlank { "غير متاح" }})"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        color = if (isConnected) GreenEmerald else GoldAmber,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = if (isConnected) "متصل" else "محلي",
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // Destination Module Cards (2-column grid)
        rows.forEach { rowCards ->
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowCards.forEach { card ->
                        Card(
                            onClick = { onNavigateToTab(card.tab) },
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = card.accent.copy(alpha = 0.1f)),
                            border = BorderStroke(1.5.dp, card.accent.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(116.dp)
                                .testTag(card.tag)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .background(card.accent, RoundedCornerShape(11.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = card.icon,
                                        contentDescription = card.title,
                                        tint = Color.White,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = card.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = card.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = card.accent,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                    if (rowCards.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        // Dedicated Logout Button on Destination Screen
        item {
            OutlinedButton(
                onClick = onLogout,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, RedCrimson.copy(alpha = 0.45f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = RedCrimson),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("seller_home_logout_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("خروج (تسجيل خروج البائع)", fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
fun SellerSettingsTab(
    session: SellerSessionConfig,
    localWifiIp: String,
    isConnected: Boolean,
    viewModel: SellerViewModel,
    onPickLocalApk: () -> Unit
) {
    val context = LocalContext.current
    var masterHost by remember(session.masterHost) { mutableStateOf(session.masterHost) }
    var masterPort by remember(session.masterPort) { mutableStateOf(session.masterPort.toString()) }
    var sellerName by remember(session.sellerName) { mutableStateOf(session.sellerName) }
    var sellerPhone by remember(session.sellerPhone) { mutableStateOf(session.sellerPhone) }
    val hasUpdateAvailable = session.permissions.allowUpdates &&
        session.updateVersionCode > BuildConfig.VERSION_CODE

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            }.getOrNull()?.let { text ->
                viewModel.importMasterConfigJson(text)
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Fast Wi-Fi IP Linking Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, BluePrimary.copy(alpha = 0.3f))
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Wifi, contentDescription = null, tint = BluePrimary)
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text("ربط الـ IP بسرعة عن طريق الواي فاي", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                            Text(
                                text = "IP جهازك الحالي: ${localWifiIp.ifBlank { "تحقق من اتصال الواي فاي" }} • الحالة: ${if (isConnected) "متصل بالماستر" else "غير متصل"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Button(
                        onClick = {
                            viewModel.fastDiscoverWifiIp { foundHost, foundPort, _ ->
                                masterHost = foundHost
                                masterPort = foundPort.toString()
                                viewModel.discoverAndPair(foundHost, foundPort.toString(), sellerName, sellerPhone)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BluePrimary, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("seller_settings_fast_wifi_button")
                    ) {
                        Icon(Icons.Filled.Wifi, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("بحث وربط IP سريع بالواي فاي الآن", fontWeight = FontWeight.ExtraBold)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = masterHost.isBlank(),
                            onClick = { masterHost = "" },
                            label = { Text("بحث تلقائي") }
                        )
                        FilterChip(
                            selected = masterHost == "127.0.0.1",
                            onClick = { masterHost = "127.0.0.1" },
                            label = { Text("نفس الجهاز (127.0.0.1)") }
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = masterHost,
                            onValueChange = { masterHost = it },
                            label = { Text("IP التطبيق الرئيسي") },
                            placeholder = { Text("مثال: 192.168.1.10") },
                            singleLine = true,
                            modifier = Modifier.weight(1.5f).testTag("seller_settings_host_input")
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
                        OutlinedTextField(
                            value = sellerName,
                            onValueChange = { sellerName = it },
                            label = { Text("اسم البائع") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = sellerPhone,
                            onValueChange = { sellerPhone = it },
                            label = { Text("هاتف البائع") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Button(
                        onClick = {
                            viewModel.discoverAndPair(masterHost, masterPort, sellerName, sellerPhone)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GreenEmerald, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("seller_settings_pair_save_button")
                    ) {
                        Icon(Icons.Filled.Link, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("حفظ والربط مع التطبيق الرئيسي", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.UploadFile, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("استيراد ملف إعدادات الفرعي (.json)")
                    }
                }
            }
        }

        // 2. Updates & App Version Section (Hidden from Home/Destination and moved exclusively here!)
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, if (hasUpdateAvailable) GoldAmber else BluePrimary.copy(alpha = 0.25f))
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.SystemUpdate, contentDescription = null, tint = BluePrimary)
                            Spacer(Modifier.width(8.dp))
                            Text("تحديثات التطبيق والبيانات", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                        }
                        if (hasUpdateAvailable) {
                            Surface(color = GoldAmber, shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    text = "تحديث متاح",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = "الإصدار الحالي: ${BuildConfig.VERSION_NAME} • إصدار الماستر: ${session.updateVersionName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (session.updateNotes.isNotBlank()) {
                        Text(
                            text = session.updateNotes,
                            style = MaterialTheme.typography.bodySmall,
                            color = BluePrimary
                        )
                    }

                    Button(
                        onClick = {
                            viewModel.pullNow(silent = false)
                            viewModel.flushPendingOutboxNow()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GreenEmerald, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("seller_settings_check_sync_button")
                    ) {
                        Icon(Icons.Filled.Sync, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("مزامنة وفحص التحديثات الآن", fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = { viewModel.downloadAndInstallUpdate(context, promptCloseAfter = true) },
                        enabled = session.permissions.allowUpdates,
                        colors = ButtonDefaults.buttonColors(containerColor = BluePrimary, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("seller_settings_install_update_button")
                    ) {
                        Icon(Icons.Filled.SystemUpdate, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("تثبيت حزمة التحديث (.apk) الآن", fontWeight = FontWeight.ExtraBold)
                    }

                    OutlinedButton(
                        onClick = onPickLocalApk,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("seller_settings_pick_apk_button")
                    ) {
                        Icon(Icons.Filled.UploadFile, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("اختيار ملف التحديث (.apk) من الجهاز")
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { viewModel.openNotificationOptionsDialog(type = "update", suggestCloseApp = true) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("seller_settings_notif_options_button")
                        ) {
                            Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("خيارات الإشعار", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { viewModel.requestCloseApp() },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("seller_settings_close_app_button")
                        ) {
                            Icon(Icons.Filled.PowerSettingsNew, contentDescription = null, tint = RedCrimson, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("إغلاق بعد التحديث", style = MaterialTheme.typography.labelSmall, color = RedCrimson, maxLines = 1)
                        }
                    }
                }
            }
        }

        // 3. Account & Logout / Exit Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, RedCrimson.copy(alpha = 0.25f))
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("إدارة الجلسة والخروج", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Button(
                        onClick = { viewModel.logoutSeller() },
                        colors = ButtonDefaults.buttonColors(containerColor = RedCrimson, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("seller_settings_logout_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("تسجيل الخروج (العودة لشاشة الدخول)", fontWeight = FontWeight.ExtraBold)
                    }
                    OutlinedButton(
                        onClick = { viewModel.requestCloseApp() },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("seller_settings_exit_button")
                    ) {
                        Icon(Icons.Filled.PowerSettingsNew, contentDescription = null, tint = RedCrimson)
                        Spacer(Modifier.width(8.dp))
                        Text("إغلاق التطبيق نهائياً", color = RedCrimson, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
