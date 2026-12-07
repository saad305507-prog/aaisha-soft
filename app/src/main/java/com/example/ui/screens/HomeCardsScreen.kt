package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AssignmentReturn
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditScore
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoneyOff
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PhonelinkSetup
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CompanyProfileSettings
import com.example.data.local.HomeCardThemeConfig
import com.example.data.local.LicenseTrialState
import com.example.data.local.LoginBannerConfig
import com.example.data.local.SubAppSettings
import com.example.data.model.AaishaProduct
import com.example.data.model.TrialAllowedSystem
import com.example.ui.components.AaishaScreenHeader
import com.example.ui.components.CompanyContactBarcodeDialog
import com.example.ui.components.ConnectionBadge
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueDark

data class HomeHubCardItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accentColor: Color,
    val trialSystem: TrialAllowedSystem,
    val isSettingsCard: Boolean = false
)

@Composable
fun HomeCardsScreen(
    licenseState: LicenseTrialState,
    subAppSettings: SubAppSettings,
    homeCardTheme: HomeCardThemeConfig = HomeCardThemeConfig(),
    companyProfile: CompanyProfileSettings = CompanyProfileSettings(),
    loginBanner: LoginBannerConfig = LoginBannerConfig(),
    productsCount: Int,
    salesCount: Int,
    customersCount: Int,
    suppliersCount: Int,
    employeesCount: Int,
    installmentsCount: Int,
    returnsCount: Int,
    expensesCount: Int,
    lowStockProducts: List<AaishaProduct> = emptyList(),
    lowStockBannerDismissed: Boolean = false,
    hasNotificationPermission: Boolean = true,
    unreadMessagesCount: Int = 0,
    latestMessagePreview: String = "",
    onRequestNotificationPermission: () -> Unit = {},
    onDismissLowStockBanner: () -> Unit = {},
    onOpenLowStockInventory: () -> Unit = {},
    onOpenSystem: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onSendSubAppAbk: () -> Unit,
    onOpenSubAppSettings: () -> Unit = {},
    onOpenMessageCenter: () -> Unit = {},
    onOpenSentReceivedReport: () -> Unit = {},
    onOpenGuideTour: () -> Unit = {},
    onLockClick: () -> Unit,
    onExitAppClick: () -> Unit
) {
    var showCompanyBarcodeDialog by remember { mutableStateOf(false) }

    if (showCompanyBarcodeDialog) {
        CompanyContactBarcodeDialog(
            companyProfile = companyProfile,
            loginBanner = loginBanner,
            onDismiss = { showCompanyBarcodeDialog = false }
        )
    }

    val paletteColors = remember(homeCardTheme.colorPalette) {
        when (homeCardTheme.colorPalette) {
            "أزرق وزمردي" -> listOf(
                Color(0xFF1D4ED8), Color(0xFF047857), Color(0xFF0284C7),
                Color(0xFF059669), Color(0xFF2563EB), Color(0xFF0D9488)
            )
            "تركواز وأرجواني" -> listOf(
                Color(0xFF0891B2), Color(0xFF7C3AED), Color(0xFF0D9488),
                Color(0xFF9333EA), Color(0xFF06B6D4), Color(0xFF6366F1)
            )
            "ذهبي وداكن" -> listOf(
                Color(0xFFD97706), Color(0xFFB45309), Color(0xFF0F766E),
                Color(0xFF1E40AF), Color(0xFFE11D48), Color(0xFF059669)
            )
            else -> listOf(
                Color(0xFF059669), // POS - Bright Emerald
                Color(0xFF2563EB), // Purchases - Vibrant Royal Blue
                Color(0xFFE11D48), // Returns - Bright Rose
                Color(0xFFD97706), // Installments - Vivid Amber
                Color(0xFF4F46E5), // Reports - Indigo
                Color(0xFF0891B2), // Investment - Cyan
                Color(0xFF0284C7), // Inventory - Sky Blue
                Color(0xFF10B981), // Stocktaking - Mint Green
                Color(0xFF7C3AED), // Excel - Violet
                Color(0xFF16A34A), // Customers - Green
                Color(0xFFEA580C), // Suppliers - Bright Orange
                Color(0xFF0D9488), // Treasury - Teal
                Color(0xFFDC2626), // Expenses - Red
                Color(0xFF6366F1)  // Employees - Periwinkle
            )
        }
    }

    val cards = listOf(
        HomeHubCardItem(
            id = "pos",
            title = "نقطة البيع",
            subtitle = "$salesCount فاتورة",
            icon = Icons.Filled.PointOfSale,
            accentColor = paletteColors[0 % paletteColors.size],
            trialSystem = TrialAllowedSystem.SALES
        ),
        HomeHubCardItem(
            id = "purchases",
            title = "المشتريات",
            subtitle = "فواتير الموردين",
            icon = Icons.AutoMirrored.Filled.ReceiptLong,
            accentColor = paletteColors[1 % paletteColors.size],
            trialSystem = TrialAllowedSystem.PURCHASES
        ),
        HomeHubCardItem(
            id = "returns",
            title = "مرتجعات",
            subtitle = "$returnsCount سند",
            icon = Icons.AutoMirrored.Filled.AssignmentReturn,
            accentColor = paletteColors[2 % paletteColors.size],
            trialSystem = TrialAllowedSystem.RESTRICTED_OTHER
        ),
        HomeHubCardItem(
            id = "installments",
            title = "البيع بالقسط",
            subtitle = "$installmentsCount عقد",
            icon = Icons.Filled.CreditScore,
            accentColor = paletteColors[3 % paletteColors.size],
            trialSystem = TrialAllowedSystem.RESTRICTED_OTHER
        ),
        HomeHubCardItem(
            id = "reports",
            title = "الأرصدة والتقارير",
            subtitle = "الأرباح والمبيعات",
            icon = Icons.Filled.Assessment,
            accentColor = paletteColors[4 % paletteColors.size],
            trialSystem = TrialAllowedSystem.REPORTS
        ),
        HomeHubCardItem(
            id = "investment",
            title = "معادلة الاستثمار",
            subtitle = "العائد ورأس المال",
            icon = Icons.Filled.Calculate,
            accentColor = paletteColors[5 % paletteColors.size],
            trialSystem = TrialAllowedSystem.REPORTS
        ),
        HomeHubCardItem(
            id = "inventory",
            title = "المخازن",
            subtitle = "$productsCount صنف",
            icon = Icons.Filled.Inventory2,
            accentColor = paletteColors[6 % paletteColors.size],
            trialSystem = TrialAllowedSystem.RESTRICTED_OTHER
        ),
        HomeHubCardItem(
            id = "stocktaking",
            title = "الجرد الأوتوماتيك",
            subtitle = "مطابقة المخزون",
            icon = Icons.Filled.FactCheck,
            accentColor = paletteColors[7 % paletteColors.size],
            trialSystem = TrialAllowedSystem.RESTRICTED_OTHER
        ),
        HomeHubCardItem(
            id = "excel_sync",
            title = "إكسل استيراد وتصدير",
            subtitle = "شيتات البيانات",
            icon = Icons.Filled.TableView,
            accentColor = paletteColors[8 % paletteColors.size],
            trialSystem = TrialAllowedSystem.RESTRICTED_OTHER
        ),
        HomeHubCardItem(
            id = "customers",
            title = "العملاء",
            subtitle = "$customersCount عميل",
            icon = Icons.Filled.People,
            accentColor = paletteColors[9 % paletteColors.size],
            trialSystem = TrialAllowedSystem.RESTRICTED_OTHER
        ),
        HomeHubCardItem(
            id = "suppliers",
            title = "الموردون",
            subtitle = "$suppliersCount مورد",
            icon = Icons.Filled.LocalShipping,
            accentColor = paletteColors[10 % paletteColors.size],
            trialSystem = TrialAllowedSystem.RESTRICTED_OTHER
        ),
        HomeHubCardItem(
            id = "treasury",
            title = "المالية والخزينة",
            subtitle = "الكاش وانستا باي",
            icon = Icons.Filled.AccountBalanceWallet,
            accentColor = paletteColors[11 % paletteColors.size],
            trialSystem = TrialAllowedSystem.RESTRICTED_OTHER
        ),
        HomeHubCardItem(
            id = "expenses",
            title = "المصروفات",
            subtitle = "$expensesCount سند",
            icon = Icons.Filled.MoneyOff,
            accentColor = paletteColors[12 % paletteColors.size],
            trialSystem = TrialAllowedSystem.RESTRICTED_OTHER
        ),
        HomeHubCardItem(
            id = "employees",
            title = "الموظفون",
            subtitle = "$employeesCount موظف",
            icon = Icons.Filled.Badge,
            accentColor = paletteColors[13 % paletteColors.size],
            trialSystem = TrialAllowedSystem.RESTRICTED_OTHER
        )
    )

    Column(modifier = Modifier.fillMaxSize()) {
        AaishaScreenHeader(
            title = "الأنظمة الرئيسية",
            subtitle = "لوحة التحكم الرقمية السريعة",
            onLockClick = onLockClick,
            onSettingsClick = onOpenSettings,
            onExitAppClick = onExitAppClick
        )

        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val columns = when (homeCardTheme.displayMode) {
                "قائمة مضغوطة" -> 1
                "شبكة مصغرة" -> if (maxWidth >= 600.dp) 4 else 3
                else -> if (maxWidth >= 600.dp) 3 else 2
            }
            val rows = cards.chunked(columns)

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Compact Digital Status Strip
                item {
                    val isUrgent = licenseState.isExpiringSoon || licenseState.isLicenseExpired
                    val cardTint = when {
                        isUrgent -> AmberGold
                        licenseState.isActivatedAndValid -> EmeraldDark
                        else -> RoyalBlue
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = cardTint.copy(alpha = 0.11f),
                        border = BorderStroke(1.dp, cardTint.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VerifiedUser,
                                contentDescription = null,
                                tint = cardTint,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = if (licenseState.isActivatedAndValid) {
                                        "مفعّل (${licenseState.licenseType}) • متبقي ${licenseState.licenseDaysRemaining} يوم (${licenseState.licenseExpiryDateText})"
                                    } else {
                                        "وضع التجربة (${licenseState.trialSalesRemaining}/20 فاتورة • ${licenseState.trialDaysRemaining} يوم)"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!licenseState.renewalAlertMessage.isNullOrBlank()) {
                                    Text(
                                        text = licenseState.renewalAlertMessage!!,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = CrimsonAlert
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            ConnectionBadge(
                                autoLinkedOverride = subAppSettings.autoLinked,
                                onClick = onOpenSubAppSettings
                            )
                        }
                    }
                }

                // Compact Action Strip: Small Sub-App (.abk) Send Button + Company Digital Barcode Card Button
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = onSendSubAppAbk,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RoyalBlue,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("home_send_abk_button")
                        ) {
                            Icon(Icons.Filled.PhonelinkSetup, contentDescription = null, tint = AmberGold, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "إرسال الفرعي (.apk)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Button(
                            onClick = { showCompanyBarcodeDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldDark,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("home_company_barcode_button")
                        ) {
                            Icon(Icons.Filled.QrCode2, contentDescription = "باركود الشركة", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "باركود الشركة",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Compact Message Center & Sub-App Sent/Received Report Strip
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = onOpenMessageCenter,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (unreadMessagesCount > 0) AmberGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("home_message_center_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.NotificationsActive,
                                    contentDescription = "مركز الرسائل",
                                    tint = if (unreadMessagesCount > 0) AmberGold else RoyalBlue,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (unreadMessagesCount > 0) "مركز الرسائل ($unreadMessagesCount)" else "مركز الرسائل",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            OutlinedButton(
                                onClick = onOpenSentReceivedReport,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("home_sent_received_report_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Assessment,
                                    contentDescription = "تقرير الصادر والمستلم",
                                    tint = RoyalBlue,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "الصادر والمستلم",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (latestMessagePreview.isNotBlank()) {
                            Surface(
                                onClick = onOpenMessageCenter,
                                color = RoyalBlue.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "آخر تنبيه فرعي: $latestMessagePreview",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RoyalBlue,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                if (lowStockProducts.isNotEmpty() && !lowStockBannerDismissed) {
                    item {
                        val outOfStockCount = lowStockProducts.count { it.quantity <= 0.0 }
                        val previewSummary = lowStockProducts.take(3).joinToString(" • ") { prod ->
                            "${prod.name} (${prod.quantity.toInt()}/${prod.minQuantity.toInt()})"
                        } + if (lowStockProducts.size > 3) " ..." else ""

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_low_stock_alert_card"),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (outOfStockCount > 0) CrimsonAlert.copy(alpha = 0.12f) else AmberGold.copy(alpha = 0.14f)
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (outOfStockCount > 0) CrimsonAlert.copy(alpha = 0.45f) else AmberGold.copy(alpha = 0.5f)
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Icon(
                                            imageVector = Icons.Filled.Warning,
                                            contentDescription = "تنبيه نواقص المخزون",
                                            tint = if (outOfStockCount > 0) CrimsonAlert else AmberGold,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "نواقص المخزون (${lowStockProducts.size} صنف)",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (outOfStockCount > 0) CrimsonAlert else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    IconButton(
                                        onClick = onDismissLowStockBanner,
                                        modifier = Modifier.size(34.dp).testTag("dismiss_low_stock_banner_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "إخفاء التنبيه",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = previewSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = onOpenLowStockInventory,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (outOfStockCount > 0) CrimsonAlert else AmberGold,
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = 44.dp).testTag("home_view_low_stock_button")
                                    ) {
                                        Icon(Icons.Filled.Inventory2, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("عرض النواقص", fontWeight = FontWeight.Bold)
                                    }
                                    if (!hasNotificationPermission) {
                                        OutlinedButton(
                                            onClick = onRequestNotificationPermission,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f).heightIn(min = 44.dp).testTag("home_enable_notifications_button")
                                        ) {
                                            Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("تفعيل الإشعارات", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Compact, Vividly Colored Home Cards
                rows.forEach { rowItems ->
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { card ->
                                val isLocked = !licenseState.isActivated &&
                                    !card.isSettingsCard &&
                                    !licenseState.isSystemAllowed(card.trialSystem)

                                HubModuleCard(
                                    item = card,
                                    themeConfig = homeCardTheme,
                                    isLocked = isLocked,
                                    onClick = {
                                        if (card.isSettingsCard) {
                                            onOpenSettings()
                                        } else {
                                            onOpenSystem(card.id)
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(columns - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HubModuleCard(
    item: HomeHubCardItem,
    themeConfig: HomeCardThemeConfig,
    isLocked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isListMode = themeConfig.displayMode == "قائمة مضغوطة"
    val isMiniGrid = themeConfig.displayMode == "شبكة مصغرة"
    val cardHeight = when {
        isListMode -> 74.dp
        isMiniGrid -> 106.dp
        else -> 118.dp
    }

    val isNeon = themeConfig.cardStyle == "ديجيتال نيون"
    val isGlass = themeConfig.cardStyle == "زجاجي حديث"

    val containerBg = when {
        isNeon -> Color(0xFF0F172A)
        isGlass -> MaterialTheme.colorScheme.surface
        else -> item.accentColor.copy(alpha = 0.12f)
    }
    val borderStroke = when {
        isNeon -> BorderStroke(1.5.dp, item.accentColor.copy(alpha = 0.85f))
        isGlass -> BorderStroke(1.dp, item.accentColor.copy(alpha = 0.35f))
        else -> BorderStroke(1.5.dp, item.accentColor.copy(alpha = 0.45f))
    }
    val titleColor = if (isNeon) Color.White else MaterialTheme.colorScheme.onSurface
    val subColor = if (isNeon) Color(0xFFCBD5E1) else item.accentColor.copy(alpha = 0.92f)

    Card(
        onClick = onClick,
        modifier = modifier
            .height(cardHeight)
            .testTag("home_card_${item.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerBg),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isNeon) 4.dp else 2.dp),
        border = borderStroke
    ) {
        if (isListMode) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .background(
                            brush = Brush.linearGradient(
                                listOf(item.accentColor, item.accentColor.copy(alpha = 0.78f))
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.title,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = titleColor
                    )
                    Text(
                        text = item.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = subColor,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isLocked) {
                    LockedBadge()
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (isMiniGrid) 10.dp else 11.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isMiniGrid) 34.dp else 38.dp)
                            .background(
                                brush = Brush.linearGradient(
                                    listOf(item.accentColor, item.accentColor.copy(alpha = 0.8f))
                                ),
                                shape = RoundedCornerShape(11.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.title,
                            tint = Color.White,
                            modifier = Modifier.size(if (isMiniGrid) 19.dp else 21.dp)
                        )
                    }

                    if (isLocked) {
                        LockedBadge()
                    }
                }

                Column {
                    Text(
                        text = item.title,
                        style = if (isMiniGrid) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = titleColor
                    )
                    Text(
                        text = item.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = subColor,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun LockedBadge() {
    Surface(
        color = CrimsonAlert.copy(alpha = 0.16f),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = "يتطلب التفعيل",
                tint = CrimsonAlert,
                modifier = Modifier.size(11.dp)
            )
            Spacer(modifier = Modifier.width(2.dp))
            Text(
                text = "سريل",
                style = MaterialTheme.typography.labelSmall,
                color = CrimsonAlert,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
