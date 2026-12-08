package com.example.subapp

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object SellerConstants {
    const val DEFAULT_PORT = 8765
    const val DISCOVERY_UDP_PORT = 8766
    const val DISCOVERY_QUERY = "AAISHA_POS_DISCOVER_V1"
    const val NSD_SERVICE_TYPE = "_aaisha-pos._tcp."

    val INVOICE_TYPES = listOf("فاتورة بيع", "فاتورة ضريبية", "بيع سريع", "أمر تسليم", "عرض سعر")
    val PAYMENT_TYPES = listOf("كاش", "انستا باي", "آجل", "دليفري")
    val PRICING_TIERS = listOf("قطاعي", "جملة", "جملة الجملة")
}

data class SellerPermissions(
    val allowSales: Boolean = true,
    val allowPurchases: Boolean = true,
    val allowPrices: Boolean = true,
    val allowSafe: Boolean = true,
    val allowReports: Boolean = true,
    val allowSubWarehouseOnly: Boolean = true,
    val wirelessIntercomEnabled: Boolean = true,
    val voiceRepeat3xEnabled: Boolean = true,
    val syncBulkMode: Boolean = true,
    val allowUpdates: Boolean = true,
    val allowDiscount: Boolean = true,
    val maxDiscountPercent: Double = 25.0,
    val allowReturns: Boolean = true,
    val showCostProfit: Boolean = false,
    val showDebt: Boolean = true
)

data class SellerSessionConfig(
    val isLoggedIn: Boolean = false,
    val loginUsername: String = "",
    val loginPassword: String = "",
    val isPaired: Boolean = false,
    val activationSerial: String = "",
    val masterHost: String = "",
    val masterPort: Int = SellerConstants.DEFAULT_PORT,
    val sellerId: String = "",
    val sellerName: String = "بائع الفرع",
    val sellerPhone: String = "",
    val companyName: String = "عائشة سوفت",
    val companyPhone: String = "",
    val assignedWarehouse: String = "مخزن فرعي المحل",
    val deviceStatus: String = "active", // active | frozen | off
    val lastAlertSeq: Long = 0L,
    val lastAlertMessage: String = "",
    val updateVersionCode: Int = 2,
    val updateVersionName: String = "2.0-seller",
    val updateNotes: String = "",
    val lastNotifiedUpdateCode: Int = 0,
    val downloadedUpdateApkPath: String = "",
    val permissions: SellerPermissions = SellerPermissions()
)

data class SellerNotificationPrompt(
    val type: String, // update | post_install | alert
    val title: String,
    val detail: String,
    val versionName: String = "",
    val suggestCloseApp: Boolean = false
)

data class SellerProduct(
    val id: String,
    val name: String,
    val sku: String,
    val barcodes: List<String>,
    val warehouse: String,
    val costPrice: Double,
    val sellPrice: Double,
    val wholesalePrice: Double,
    val superWholesalePrice: Double,
    val minSellPrice: Double,
    val quantity: Double
) {
    fun priceForTier(tier: String): Double {
        val raw = when (tier) {
            "جملة" -> if (wholesalePrice > 0.0) wholesalePrice else sellPrice
            "جملة الجملة" -> when {
                superWholesalePrice > 0.0 -> superWholesalePrice
                wholesalePrice > 0.0 -> wholesalePrice
                else -> sellPrice
            }
            else -> sellPrice
        }
        return if (minSellPrice > 0.0) maxOf(raw, minSellPrice) else raw
    }

    fun matches(query: String): Boolean {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return true
        return name.lowercase().contains(q) ||
            sku.lowercase().contains(q) ||
            barcodes.any { it.lowercase().contains(q) }
    }
}

data class SellerCustomer(
    val id: String,
    val name: String,
    val phone: String,
    val pricingType: String,
    val balance: Double
)

data class SellerSupplier(
    val id: String,
    val name: String,
    val phone: String,
    val address: String,
    val balance: Double
)

data class SellerCartLine(
    val product: SellerProduct,
    val quantity: Double,
    val unitPrice: Double
) {
    val lineTotal: Double get() = unitPrice * quantity
}

data class SellerPendingAction(
    val id: String,
    val actionType: String, // sale | purchase | safe | message
    val payloadJson: String,
    val summary: String,
    val createdAtIso: String,
    val synced: Boolean = false
)

data class SellerSyncLogEntry(
    val id: String,
    val direction: String, // sent | received
    val scope: String,
    val detail: String,
    val atIso: String
)

fun formatSellerMoney(v: Double): String = String.format(Locale.US, "%,.2f ج.م", v)

fun formatSellerQty(v: Double): String =
    if (kotlin.math.abs(v - kotlin.math.round(v)) < 0.001) v.toInt().toString()
    else String.format(Locale.US, "%.1f", v)

fun nowIsoShort(): String =
    SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
