package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlin.math.max

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class TrialAllowedSystem {
    SALES,
    PURCHASES,
    REPORTS,
    RESTRICTED_OTHER
}

object AaishaConstants {
    const val SHOP_WAREHOUSE = "مخزن فرعي المحل"
    const val MAIN_WAREHOUSE = "مخزن رئيسي"
    const val REQUIRED_ACTIVATION_SERIAL = "01044335944"
    const val DEVELOPER_MENU_PIN = "112233"
    const val FORMAT_FIVE_STAGE_PIN = "1122"
    const val TRIAL_MAX_DAYS = 15
    const val TRIAL_MAX_SALES_INVOICES = 20

    const val VAULT_MAIN_AUTO = "الخزينة التلقائية الرئيسية"
    const val VAULT_CASH = "خزنة كاش"
    const val VAULT_INSTAPAY = "خزنة انستا باي"

    val WAREHOUSES = listOf(SHOP_WAREHOUSE, MAIN_WAREHOUSE)
    val PRICING_TYPES = listOf("قطاعي", "جملة", "جملة الجملة")
    val DEFAULT_GROUP_NAME = "عام"
    val MAIN_GROUPS_PRESET = listOf("عام", "عناية", "منظفات", "إلكترونيات", "ملابس", "أغذية", "أخرى")
    val SUB_GROUPS_PRESET = listOf("عام", "شخصي", "منزلي", "إكسسوارات", "جملة", "قطاعي", "أخرى")
    val VAULT_TYPES = listOf(VAULT_CASH, VAULT_INSTAPAY, VAULT_MAIN_AUTO)
    val TREASURY_WALLET_VAULTS = listOf(VAULT_CASH, VAULT_INSTAPAY)
    val PAYMENT_METHODS = listOf("كاش", "انستا باي", "فودافون كاش", "تحويل بنكي")
    val SALE_PAYMENT_TYPES = listOf("كاش", "انستا باي", "آجل", "دليفري")
    val INVOICE_TYPES = listOf("فاتورة بيع", "فاتورة ضريبية", "بيع سريع", "أمر تسليم", "عرض سعر")
    val LICENSE_PLANS = listOf("سنوي", "نص سنوي", "شهري")
    val STOCK_FILTERS = listOf("الكل", "متوفر", "منخفض", "نفذ")
    val FINANCE_KINDS = listOf("income", "expense", "purchase", "return")
    val EXPENSE_CATEGORIES = listOf("إيجار", "كهرباء ومياه", "رواتب", "شحن ونقل", "صيانة", "مشتريات نثرية", "أخرى")
    val LEAVE_UNITS = listOf("أيام", "شهور")
    val PAYOUT_STATUSES = listOf("تم القبض", "معلق")

    val EMPLOYEE_STATUSES = listOf("نشط", "إجازة", "متوقف")
    val EMPLOYEE_ROLE_TYPES = listOf("موظف", "بائع")
    val GUARANTEE_TYPES = listOf("إيصالات أمانة", "شيك بنكي", "بطاقة رقم قومي", "ضامن حكومي")
    val INSTALLMENT_STATUSES = listOf("نشط", "مكتمل", "متأخر")
    val RETURN_TYPES = listOf("مرتجع عميل", "مرتجع مورد")
    val VOICE_MODES = listOf(
        "phrase_mic" to "التعرف الصوتي المباشر (ميكروفون)",
        "voice_pass" to "العبارة الصوتية المكتوبة",
        "voice_command" to "بصمة النداء السريع (عائشة سوفت)"
    )

    val ORIGIN_COUNTRIES_PRESET = listOf("مصر", "الصين", "تركيا", "الإمارات", "السعودية", "ألمانيا", "إيطاليا", "مستورد")
    val RETURN_REASONS_PRESET = listOf("عيب تصنيع", "غير مطابق للمواصفات", "تبديل بصنف آخر", "خطأ في الفاتورة", "تلف أثناء النقل", "انتهاء صلاحية قريب")
    val PRINT_TYPES = listOf("حراري 80mm", "حراري 58mm", "A4 قياسي")
    val PRINT_CONNECTIONS = listOf("نظام الطباعة", "بلوتوث حراري", "واي فاي / شبكة", "مشاركة PDF")
    val PRINT_QUALITY_OPTIONS = listOf(1.0f, 1.2f, 1.4f, 2.0f)
    val PRINT_WIDTH_OPTIONS = listOf(470, 480, 490, 500, 575)
    val PRINT_FONT_OPTIONS = listOf(10, 11, 12, 13, 14)
    val PRINT_COPIES_OPTIONS = listOf(1, 2, 3, 4)
    val PRINT_BARCODE_FORMATS = listOf(
        "نموذج حديث بالسعر",
        "ملصق استاند",
        "ملصق مقسوم",
        "نموذج حديث مصغر"
    )
    val STOCKTAKING_MODES = listOf(
        "جرد كافة المخازن",
        "جرد المخزن الرئيسي",
        "جرد الفرعي محل",
        "حسب الكود",
        "جرد حسب العميل",
        "جرد حسب المجموعة الفرعية",
        "جرد المجموعة الرئيسية"
    )
    val WEBRTC_QUALITIES = listOf(
        "LOW_LATENCY" to "بث فوري منخفض التأخير (Live)",
        "HD_STREAM" to "بث صوتي عالي الوضوح (HD)",
        "VOICE_ONLY" to "توفير البيانات (صوت فقط)"
    )
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val seeded: Boolean = false,
    val autoUpload: Boolean = true,
    val autoDownload: Boolean = false,
    val retentionMode: String = "older_than_days",
    val retentionDays: Long = 90L,
    val retentionKeepLast: Long = 10L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AaishaCategory(
    @DocumentId val id: String = "",
    val name: String = "",
    val parentCategoryId: String = "",
    val parentGroupName: String = AaishaConstants.DEFAULT_GROUP_NAME,
    val description: String = "",
    val defaultTaxRatePercent: Double = 14.0,
    val sortOrder: Int = 0,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val subCategory: Boolean
        get() = parentCategoryId.isNotBlank() ||
            (parentGroupName.isNotBlank() && parentGroupName != name)

    fun toCreateMap(): Map<String, Any> = buildMap(includeCreatedAt = true)

    fun toUpdateMap(): Map<String, Any> = buildMap(includeCreatedAt = false)

    private fun buildMap(includeCreatedAt: Boolean): Map<String, Any> {
        val cleanName = name.trim().take(60).ifBlank { AaishaConstants.DEFAULT_GROUP_NAME }
        val cleanParentGroup = parentGroupName.trim().take(60).ifBlank { AaishaConstants.DEFAULT_GROUP_NAME }
        val payload = linkedMapOf<String, Any>(
            "name" to cleanName,
            "parentCategoryId" to parentCategoryId.trim().take(128),
            "parentGroupName" to cleanParentGroup,
            "description" to description.trim().take(300),
            "defaultTaxRatePercent" to defaultTaxRatePercent.coerceIn(0.0, 100.0),
            "sortOrder" to sortOrder.coerceIn(0, 10_000),
            "active" to active,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (includeCreatedAt) {
            payload["createdAt"] = FieldValue.serverTimestamp()
        }
        return payload
    }
}

@Keep
@IgnoreExtraProperties
data class AaishaProduct(
    @DocumentId val id: String = "",
    val sku: String = "",
    val barcodes: List<String> = emptyList(),
    val name: String = "",
    val category: String = AaishaConstants.DEFAULT_GROUP_NAME,
    val categoryId: String = "",
    val mainGroup: String = AaishaConstants.DEFAULT_GROUP_NAME,
    val subGroup: String = AaishaConstants.DEFAULT_GROUP_NAME,
    val supplierId: String = "",
    val supplierName: String = "",
    val costPrice: Double = 0.0,
    val sellPrice: Double = 0.0,
    val wholesalePrice: Double = 0.0,
    val superWholesalePrice: Double = 0.0,
    val minSellPrice: Double = 0.0,
    val taxRatePercent: Double = 14.0,
    val taxInclusive: Boolean = false,
    val warehouse: String = AaishaConstants.SHOP_WAREHOUSE,
    val originCountry: String = "",
    val shelfLocation: String = "",
    val quantity: Double = 0.0,
    val minQuantity: Double = 2.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun allCodes(): List<String> {
        val set = linkedSetOf<String>()
        if (sku.trim().isNotEmpty()) set.add(sku.trim())
        barcodes.forEach { b ->
            val clean = b.trim()
            if (clean.isNotEmpty()) set.add(clean)
        }
        return set.toList()
    }

    fun matchesCodeOrName(query: String): Boolean {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return true
        if (name.lowercase().contains(q) ||
            category.lowercase().contains(q) ||
            mainGroup.lowercase().contains(q) ||
            subGroup.lowercase().contains(q) ||
            supplierName.lowercase().contains(q)
        ) return true
        return allCodes().any { it.lowercase().contains(q) }
    }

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

    fun toCreateMap(fallbackSku: String = ""): Map<String, Any> =
        buildMap(includeCreatedAt = true, fallbackSku = fallbackSku)

    fun toUpdateMap(fallbackSku: String = ""): Map<String, Any> =
        buildMap(includeCreatedAt = false, fallbackSku = fallbackSku)

    private fun buildMap(includeCreatedAt: Boolean, fallbackSku: String): Map<String, Any> {
        val cleanedBarcodes = barcodes
            .map { it.trim().take(64) }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(30)
        val cleanSku = sku.trim().take(64)
            .ifBlank {
                cleanedBarcodes.firstOrNull() ?: fallbackSku.trim().take(64)
            }
            .ifBlank { "SKU-${System.currentTimeMillis().toString().takeLast(6)}" }
        val allBarcodes = (listOf(cleanSku) + cleanedBarcodes).distinct().take(30)
        val cleanMainGroup = mainGroup.trim().take(60).ifBlank { AaishaConstants.DEFAULT_GROUP_NAME }
        val cleanSubGroup = subGroup.trim().take(60).ifBlank { AaishaConstants.DEFAULT_GROUP_NAME }
        val cleanCat = category.trim().take(60).ifBlank { cleanMainGroup }
        val validWarehouse = if (warehouse in AaishaConstants.WAREHOUSES) warehouse else AaishaConstants.SHOP_WAREHOUSE
        val payload = linkedMapOf<String, Any>(
            "barcodes" to allBarcodes,
            "name" to name.trim().take(120),
            "category" to cleanCat,
            "categoryId" to categoryId.trim().take(128),
            "mainGroup" to cleanMainGroup,
            "subGroup" to cleanSubGroup,
            "supplierId" to supplierId.trim().take(128),
            "supplierName" to supplierName.trim().take(120),
            "costPrice" to max(0.0, costPrice),
            "sellPrice" to max(0.0, sellPrice),
            "wholesalePrice" to max(0.0, wholesalePrice),
            "superWholesalePrice" to max(0.0, superWholesalePrice),
            "minSellPrice" to max(0.0, minSellPrice),
            "taxRatePercent" to taxRatePercent.coerceIn(0.0, 100.0),
            "taxInclusive" to taxInclusive,
            "warehouse" to validWarehouse,
            "originCountry" to originCountry.trim().take(60),
            "shelfLocation" to shelfLocation.trim().take(60),
            "quantity" to max(0.0, quantity),
            "minQuantity" to max(0.0, minQuantity),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (includeCreatedAt) {
            payload["sku"] = cleanSku
            payload["createdAt"] = FieldValue.serverTimestamp()
        }
        return payload
    }

    @get:Exclude
    val taxAmountPerUnit: Double
        get() {
            if (taxRatePercent <= 0.0 || sellPrice <= 0.0) return 0.0
            return if (taxInclusive) {
                sellPrice - (sellPrice / (1.0 + (taxRatePercent / 100.0)))
            } else {
                sellPrice * (taxRatePercent / 100.0)
            }
        }

    @get:Exclude
    val finalSellPriceWithTax: Double
        get() = if (taxInclusive) sellPrice else sellPrice + taxAmountPerUnit

    @get:Exclude
    val totalCost: Double get() = costPrice * quantity

    @get:Exclude
    val totalSell: Double get() = sellPrice * quantity

    @get:Exclude
    val expectedProfit: Double get() = totalSell - totalCost

    @get:Exclude
    val marginPercent: Double get() = if (totalSell <= 0.0) 0.0 else (expectedProfit / totalSell) * 100.0

    @get:Exclude
    val stockStatus: String
        get() = when {
            quantity <= 0.0 -> "نفذ"
            quantity <= minQuantity -> "منخفض"
            else -> "متوفر"
        }
}

@Keep
@IgnoreExtraProperties
data class AaishaCustomer(
    @DocumentId val id: String = "",
    val code: String = "",
    val name: String = "",
    val phone: String = "",
    val pricingType: String = "قطاعي",
    val openingBalance: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AaishaSupplier(
    @DocumentId val id: String = "",
    val code: String = "",
    val name: String = "",
    val phone: String = "",
    val address: String = "",
    val email: String = "",
    val taxNumber: String = "",
    val notes: String = "",
    val balance: Double = 0.0,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val balanceDueToSupplier: Double
        get() = if (balance > 0.0) balance else 0.0

    @get:Exclude
    val creditFromSupplier: Double
        get() = if (balance < 0.0) -balance else 0.0

    fun toCreateMap(assignedCode: String = code): Map<String, Any> = linkedMapOf(
        "code" to assignedCode.trim().take(40).ifBlank { "1001" },
        "name" to name.trim().take(120),
        "phone" to phone.trim().take(30),
        "address" to address.trim().take(200),
        "email" to email.trim().take(150),
        "taxNumber" to taxNumber.trim().take(40),
        "notes" to notes.trim().take(500),
        "balance" to balance,
        "active" to active,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = linkedMapOf(
        // Code stays locked after creation
        "name" to name.trim().take(120),
        "phone" to phone.trim().take(30),
        "address" to address.trim().take(200),
        "email" to email.trim().take(150),
        "taxNumber" to taxNumber.trim().take(40),
        "notes" to notes.trim().take(500),
        "balance" to balance,
        "active" to active,
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class AaishaFinanceEntry(
    @DocumentId val id: String = "",
    val kind: String = "expense", // income | expense | purchase | return
    val invoiceNumber: String = "",
    val title: String = "",
    val amount: Double = 0.0,
    val paidAmount: Double = 0.0,
    val remainingAmount: Double = 0.0,
    val partyName: String = "",
    val notes: String = "",
    val vault: String = AaishaConstants.VAULT_MAIN_AUTO,
    val entryDateMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AaishaSaleTransaction(
    @DocumentId val id: String = "",
    val invoiceNumber: String = "",
    val invoiceType: String = "فاتورة بيع",
    val customerName: String = "عميل نقدي",
    val paymentType: String = "كاش", // كاش | انستا باي | آجل | دليفري
    val vault: String = AaishaConstants.VAULT_CASH,
    val subtotal: Double = 0.0,
    val discount: Double = 0.0,
    val deliveryFee: Double = 0.0,
    val total: Double = 0.0,
    val paidAmount: Double = 0.0,
    val remainingAmount: Double = 0.0,
    val deliveryPhone: String = "",
    val deliveryAddress: String = "",
    val itemsSummary: String = "",
    val saleDateMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AaishaCloudBackup(
    @DocumentId val id: String = "",
    val name: String = "",
    val accountEmail: String = "",
    val itemCount: Long = 0L,
    val payloadJson: String = "{}",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AaishaEmployee(
    @DocumentId val id: String = "",
    val code: String = "",
    val name: String = "",
    val jobTitle: String = "",
    val department: String = "",
    val roleType: String = "موظف",
    val phone: String = "",
    val nationalId: String = "",
    val baseSalary: Double = 0.0,
    val bonus: Double = 0.0,
    val deductions: Double = 0.0,
    val penalties: Double = 0.0,
    val advances: Double = 0.0,
    val profitSharePercent: Double = 0.0,
    val profitShareAmount: Double = 0.0,
    val employeeExpense: Double = 0.0,
    val workingDays: Int = 30,
    val monthDays: Int = 30,
    val leaveUnit: String = "أيام",
    val leaveDuration: Int = 0,
    val leaveNotes: String = "",
    val leaveRequestDocPath: String = "",
    val payoutStatus: String = "معلق",
    val hireDate: String = "",
    val attendanceScore: Int = 100,
    val performanceRating: Int = 5,
    val status: String = "نشط",
    val notes: String = "",
    val docIdFrontPath: String = "",
    val docIdBackPath: String = "",
    val docCriminalPath: String = "",
    val docBirthPath: String = "",
    val docEducationPath: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val earnedBaseSalary: Double
        get() {
            val safeMonthDays = monthDays.coerceAtLeast(1)
            val safeWorkDays = workingDays.coerceIn(0, safeMonthDays)
            return (baseSalary / safeMonthDays.toDouble()) * safeWorkDays.toDouble()
        }

    val netSalary: Double
        get() = (earnedBaseSalary + bonus + profitShareAmount - penalties - deductions - advances - employeeExpense)
            .coerceAtLeast(0.0)

    val uploadedDocsCount: Int
        get() = listOf(
            docIdFrontPath,
            docIdBackPath,
            docCriminalPath,
            docBirthPath,
            docEducationPath
        ).count { it.isNotBlank() }

    val smartDistinctionBadge: String
        get() = when {
            payoutStatus == "تم القبض" && performanceRating >= 5 -> "موظف مثالي 🌟 (صُرف الراتب)"
            performanceRating >= 5 && attendanceScore >= 95 && uploadedDocsCount == 5 -> "موظف مثالي 🌟 (ملف مكتمل)"
            performanceRating >= 4 && attendanceScore >= 90 -> "نجم الأداء والانضباط ⭐"
            uploadedDocsCount < 5 -> "تنبيه ذكي: مستندات ناقصة ($uploadedDocsCount/5)"
            attendanceScore < 80 -> "توصية ذكية: متابعة الحضور"
            else -> "منتظم ومستقر ✓"
        }
}

@Keep
@IgnoreExtraProperties
data class AaishaInstallmentContract(
    @DocumentId val id: String = "",
    val contractNumber: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val customerNationalId: String = "",
    val productName: String = "",
    val totalPrice: Double = 0.0,
    val downPayment: Double = 0.0,
    val interestRate: Double = 15.0,
    val monthsCount: Int = 12,
    val monthlyAmount: Double = 0.0,
    val paidAmount: Double = 0.0,
    val remainingAmount: Double = 0.0,
    val paidInstallments: Int = 0,
    val guarantorName: String = "",
    val guarantorNationalId: String = "",
    val guarantorPhone: String = "",
    val guarantorAddress: String = "",
    val guaranteeType: String = "إيصالات أمانة",
    val lateFeePercent: Double = 5.0,
    val graceDays: Int = 3,
    val clausesAccepted: Boolean = true,
    val status: String = "نشط",
    val contractDateMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AaishaReturnRecord(
    @DocumentId val id: String = "",
    val returnType: String = "مرتجع عميل",
    val invoiceRef: String = "",
    val partyName: String = "",
    val itemsSummary: String = "",
    val totalAmount: Double = 0.0,
    val reason: String = "",
    val restockToWarehouse: Boolean = true,
    val supervisorConfirmed: Boolean = true,
    val returnDateMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AaishaExpense(
    @DocumentId val id: String = "",
    val category: String = "أخرى",
    val title: String = "",
    val amount: Double = 0.0,
    val vault: String = AaishaConstants.VAULT_CASH,
    val notes: String = "",
    val expenseDateMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AaishaAdminUser(
    @DocumentId val id: String = "",
    val username: String = "",
    val displayName: String = "",
    val pinOrPass: String = "",
    val canLogin: Boolean = true,
    val canAccessSettings: Boolean = false,
    val canAccessSuppliers: Boolean = true,
    val fullControl: Boolean = false,
    val isActive: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class PurchaseLineItem(
    val name: String,
    val unitPrice: Double,
    val quantity: Double
)

data class PosCartItem(
    val product: AaishaProduct,
    val quantity: Double,
    val unitPrice: Double = product.sellPrice,
    val discountAmount: Double = 0.0,
    val priceTierLabel: String = ""
) {
    @get:Exclude
    val lineNetTotal: Double
        get() = ((unitPrice * quantity) - discountAmount).coerceAtLeast(0.0)
}

object AaishaCodeSequence {
    fun nextSequentialCode(existingCodes: List<String>, startFrom: Int = 1001): String {
        val numericCodes = existingCodes
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it >= startFrom && it !in setOf(10001, 10002) }
        val maxExisting = numericCodes.maxOrNull() ?: (startFrom - 1)
        return (maxExisting + 1).toString()
    }

    fun nextNumericInvoiceCode(existingCodes: List<String>, startFrom: Int = 1001): String {
        val digitRegex = Regex("\\d+")
        val numericCodes = existingCodes.mapNotNull { raw ->
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return@mapNotNull null
            trimmed.toIntOrNull()
                ?: digitRegex.findAll(trimmed).lastOrNull()?.value?.toIntOrNull()
        }.filter { it >= startFrom }
        val maxExisting = numericCodes.maxOrNull() ?: (startFrom - 1)
        return (maxExisting + 1).toString()
    }

    fun nextPrefixedCode(existingCodes: List<String>, prefix: String, startFrom: Int = 1001): String {
        val numericCodes = existingCodes.mapNotNull { raw ->
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return@mapNotNull null
            val stripped = trimmed
                .removePrefix(prefix)
                .removePrefix("#")
                .trim()
            stripped.toIntOrNull()
        }.filter { it >= startFrom }
        val maxExisting = numericCodes.maxOrNull() ?: (startFrom - 1)
        return "$prefix${maxExisting + 1}"
    }
}

