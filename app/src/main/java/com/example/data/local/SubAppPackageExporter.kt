package com.example.data.local

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.model.AaishaProduct
import com.example.data.remote.AaishaMasterSyncBridge
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipFile

data class AbkExportResult(
    val fileName: String,
    val file: File,
    val jsonContent: String,
    val apkSizeBytes: Long = file.length()
)

object SubAppPackageExporter {

    private const val SUBAPP_APK_DIR = "subapp_apk"
    private const val BUNDLED_SELLER_APK_ASSET = "subapp/aaisha_seller_subapp.apk"
    const val SELLER_PACKAGE_NAME = "com.aistudio.aaishasoft.seller"
    private const val APK_MIME_TYPE = "application/vnd.android.package-archive"

    fun buildAbkPayloadJson(
        settings: SubAppSettings,
        sellers: List<SubAppSellerAccount>,
        products: List<AaishaProduct>,
        companyProfile: CompanyProfileSettings
    ): String {
        val createdAt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date())
        val masterHost = AaishaMasterSyncBridge.resolveLocalLanIp()

        val allowedArray = JSONArray().apply {
            settings.allowedSystemsList().forEach { put(it) }
        }

        val sellersArray = JSONArray().apply {
            sellers.forEach { s ->
                put(
                    JSONObject().apply {
                        put("id", s.id)
                        put("sellerName", s.sellerName)
                        put("phone", s.phone)
                        put("warehouseScope", s.warehouseScope)
                        put("trackEmployee", s.trackEmployee)
                        put("miniChatMedia", s.miniChatMedia)
                        put("deviceControl", s.deviceControl)
                        put("voiceAlert3x", s.voiceAlert3x)
                        put("deviceStatus", s.deviceStatus)
                        put("linkedEmployeeId", s.linkedEmployeeId)
                        put("linkedEmployeeCode", s.linkedEmployeeCode)
                        put("jobTitle", s.jobTitle)
                        put("department", s.department)
                        put("netSalary", s.netSalary)
                        put("employeeStatus", s.employeeStatus)
                        put("roleType", s.roleType)
                    }
                )
            }
        }

        val scopedProducts = if (settings.allowSubWarehouseOnly) {
            val whMatches = products.filter { it.warehouse == settings.assignedWarehouse }
            whMatches.ifEmpty { products }
        } else {
            products
        }

        val productsArray = JSONArray().apply {
            scopedProducts.forEach { p ->
                put(
                    JSONObject().apply {
                        put("id", p.id)
                        put("name", p.name)
                        put("sku", p.sku)
                        put("barcodes", JSONArray(p.allCodes()))
                        put("warehouse", p.warehouse)
                        put("costPrice", p.costPrice)
                        put("sellPrice", p.sellPrice)
                        put("wholesalePrice", p.wholesalePrice)
                        put("superWholesalePrice", p.superWholesalePrice)
                        put("minSellPrice", p.minSellPrice)
                        put("taxPercent", p.taxRatePercent)
                        put("taxInclusive", p.taxInclusive)
                        put("quantity", p.quantity)
                    }
                )
            }
        }

        val root = JSONObject().apply {
            put("packageType", "aaisha-soft-seller-sub-apk")
            put("sellerPackageName", SELLER_PACKAGE_NAME)
            put("version", 4)
            put("createdAt", createdAt)
            put("companyName", companyProfile.companyName)
            put("companyPhone", companyProfile.phone1)
            put("activationSerial", settings.activationSerial)
            put("autoLinked", settings.autoLinked)
            put("masterHost", masterHost)
            put("masterPort", AaishaMasterSyncBridge.HTTP_PORT)
            put("serverProtocol", settings.serverProtocol)
            put("brokerUri", settings.brokerUri)
            put("assignedWarehouse", settings.assignedWarehouse)
            put("masterServicesEnabled", settings.masterServicesEnabled)
            put("allowReturns", settings.allowReturns)
            put("allowUpdates", settings.allowUpdates)
            put("updateVersionCode", settings.updateVersionCode)
            put("updateVersionName", settings.updateVersionName)
            put("updateNotes", settings.updateNotes)
            put("syncBulkMode", settings.syncBulkMode)
            put("wirelessIntercomEnabled", settings.wirelessIntercomEnabled)
            put("voiceRepeat3xEnabled", settings.voiceRepeat3xEnabled)
            put("whatsappIntegrationEnabled", settings.whatsappIntegrationEnabled)
            put("subAllowedSystems", allowedArray)
            put("sellers", sellersArray)
            put("products", productsArray)
        }
        return root.toString(2)
    }

    private fun verifyValidSellerApk(context: Context, apkFile: File) {
        require(apkFile.exists() && apkFile.length() > 1024L) {
            "ملف التطبيق الفرعي (.apk) غير مكتمل"
        }
        // Verify ZIP magic header ('P','K',0x03,0x04)
        FileInputStream(apkFile).use { fis ->
            val magic = ByteArray(4)
            val read = fis.read(magic)
            require(
                read == 4 &&
                    magic[0] == 0x50.toByte() &&
                    magic[1] == 0x4B.toByte() &&
                    magic[2] == 0x03.toByte() &&
                    magic[3] == 0x04.toByte()
            ) {
                "صيغة حزمة APK الفرعية غير صالحة"
            }
        }
        // Verify core Android package entries exist inside the archive
        ZipFile(apkFile).use { zip ->
            val hasManifest = zip.getEntry("AndroidManifest.xml") != null
            val hasResources = zip.getEntry("resources.arsc") != null
            val entriesEnum = zip.entries()
            var hasDex = false
            while (entriesEnum.hasMoreElements()) {
                val name = entriesEnum.nextElement().name
                if (name.endsWith(".dex", ignoreCase = true) && !name.contains("/")) {
                    hasDex = true
                    break
                }
            }
            require(hasManifest && hasResources && hasDex) {
                "ملف الحزمة الفرعية يفتقد مكونات التثبيت الأساسية"
            }
        }
        // Strictly confirm the extracted APK is the dedicated Seller Sub-App, NOT the Master app
        @Suppress("DEPRECATION")
        val pkgInfo = context.packageManager.getPackageArchiveInfo(apkFile.absolutePath, 0)
        require(pkgInfo != null && pkgInfo.packageName == SELLER_PACKAGE_NAME) {
            "تحذير: الحزمة المستخرجة (${pkgInfo?.packageName ?: "غير معروف"}) ليست نسخة البائع الفرعي ($SELLER_PACKAGE_NAME)"
        }
    }

    /**
     * Copies the bundled cryptographically signed Seller Sub-App APK (com.aistudio.aaishasoft.seller)
     * from assets/subapp/aaisha_seller_subapp.apk — NEVER copying the Master app itself.
     */
    fun copyRealSignedApkToStream(context: Context, outputStream: OutputStream): Long {
        var totalCopied = 0L
        context.assets.open(BUNDLED_SELLER_APK_ASSET).use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                outputStream.write(buffer, 0, count)
                totalCopied += count
            }
        }
        outputStream.flush()
        require(totalCopied > 1024L) {
            "حزمة التطبيق الفرعي المدمجة داخل assets غير موجودة أو فارغة"
        }
        return totalCopied
    }

    fun writeAbkPackageFile(
        context: Context,
        settings: SubAppSettings,
        sellers: List<SubAppSellerAccount>,
        products: List<AaishaProduct>,
        companyProfile: CompanyProfileSettings
    ): AbkExportResult {
        val json = buildAbkPayloadJson(settings, sellers, products, companyProfile)
        val exportsDir = File(context.filesDir, SUBAPP_APK_DIR).apply { mkdirs() }

        exportsDir.listFiles()?.forEach { oldFile ->
            if (oldFile.isFile && (oldFile.name.endsWith(".apk", true) || oldFile.name.endsWith(".abk", true) || oldFile.name.endsWith(".json", true))) {
                oldFile.delete()
            }
        }

        val stamp = System.currentTimeMillis()
        val fileName = "aaisha_seller_subapp_$stamp.apk"
        val apkFile = File(exportsDir, fileName)
        val tmpFile = File(exportsDir, "$fileName.tmp")

        try {
            FileOutputStream(tmpFile).use { fos ->
                copyRealSignedApkToStream(context, fos)
            }
            verifyValidSellerApk(context, tmpFile)
            if (apkFile.exists()) apkFile.delete()
            check(tmpFile.renameTo(apkFile)) {
                "تعذر حفظ ملف التطبيق الفرعي النهائي (.apk)"
            }
        } catch (e: Exception) {
            tmpFile.delete()
            apkFile.delete()
            throw e
        }

        // Write companion configuration snapshot alongside the Seller APK
        runCatching {
            File(exportsDir, "aaisha_sub_config_$stamp.json").writeText(json, Charsets.UTF_8)
        }

        return AbkExportResult(
            fileName = fileName,
            file = apkFile,
            jsonContent = json,
            apkSizeBytes = apkFile.length()
        )
    }

    fun shareAbkFile(
        context: Context,
        exportResult: AbkExportResult
    ) {
        verifyValidSellerApk(context, exportResult.file)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            exportResult.file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = APK_MIME_TYPE
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "تطبيق البائع الفرعي aaisha-soft Seller (.apk)")
            putExtra(
                Intent.EXTRA_TEXT,
                "ملف تثبيت التطبيق الفرعي (عائشة بائع - $SELLER_PACKAGE_NAME) للربط بالسريل مع التطبيق الرئيسي والتواصل وإرسال واستقبال المبيعات"
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "إرسال التطبيق الفرعي للبائع (.apk)").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    data class SubAppArtifactInfo(
        val exportFolderPath: String,
        val fileCount: Int,
        val latestFileName: String,
        val totalSizeBytes: Long
    )

    fun inspectExportFolder(context: Context): SubAppArtifactInfo {
        val dir = File(context.filesDir, SUBAPP_APK_DIR).apply { mkdirs() }
        val files = dir.listFiles()?.filter { it.isFile }?.sortedByDescending { it.lastModified() } ?: emptyList()
        return SubAppArtifactInfo(
            exportFolderPath = dir.absolutePath,
            fileCount = files.size,
            latestFileName = files.firstOrNull()?.name ?: "لا توجد ملفات مصدرة بعد",
            totalSizeBytes = files.sumOf { it.length() }
        )
    }

    fun cleanStaleTempFiles(context: Context): Pair<Int, Long> {
        var deletedCount = 0
        var freedBytes = 0L
        val dirs = listOfNotNull(
            context.cacheDir,
            File(context.cacheDir, "exports"),
            File(context.filesDir, SUBAPP_APK_DIR),
            File(context.filesDir, "exports")
        )
        dirs.forEach { dir ->
            val files = dir.listFiles() ?: return@forEach
            val sorted = files.filter { it.isFile }.sortedByDescending { it.lastModified() }
            sorted.forEachIndexed { idx, file ->
                val isTemp = file.name.endsWith(".tmp", ignoreCase = true) ||
                    file.name.endsWith(".bak", ignoreCase = true) ||
                    file.name.endsWith(".abk", ignoreCase = true) ||
                    (dir.name == SUBAPP_APK_DIR && idx >= 2) ||
                    (dir.name == "exports" && idx >= 3) ||
                    (file.parentFile == context.cacheDir && file.length() > 0 && idx >= 4)
                if (isTemp) {
                    val len = file.length()
                    if (file.delete()) {
                        deletedCount++
                        freedBytes += len
                    }
                }
            }
        }
        return deletedCount to freedBytes
    }
}
