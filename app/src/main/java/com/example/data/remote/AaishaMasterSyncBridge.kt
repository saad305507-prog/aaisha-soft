package com.example.data.remote

import android.util.Log
import com.example.data.local.CompanyProfileSettings
import com.example.data.local.SubAppSellerAccount
import com.example.data.local.SubAppSettings
import com.example.data.model.AaishaConstants
import com.example.data.model.AaishaCustomer
import com.example.data.model.AaishaProduct
import com.example.data.model.AaishaSupplier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.atomic.AtomicReference

data class MasterBridgeSnapshot(
    val settings: SubAppSettings = SubAppSettings(),
    val sellers: List<SubAppSellerAccount> = emptyList(),
    val products: List<AaishaProduct> = emptyList(),
    val customers: List<AaishaCustomer> = emptyList(),
    val suppliers: List<AaishaSupplier> = emptyList(),
    val companyProfile: CompanyProfileSettings = CompanyProfileSettings(),
    val alertSeq: Long = 0L,
    val alertMessage: String = ""
)

class AaishaMasterSyncBridge(
    private val apkInputStreamProvider: (() -> InputStream?)? = null,
    private val onSellerPaired: suspend (sellerId: String, sellerName: String, phone: String) -> Unit,
    private val onIncomingAction: suspend (sellerId: String, sellerName: String, actionType: String, payload: JSONObject) -> String
) {
    companion object {
        private const val TAG = "AaishaMasterBridge"
        const val HTTP_PORT = 8765
        const val DISCOVERY_UDP_PORT = 8766
        private const val DISCOVERY_QUERY = "AAISHA_POS_DISCOVER_V1"

        fun resolveLocalLanIp(): String {
            return runCatching {
                val candidates = mutableListOf<Pair<Int, String>>()
                val interfaces = NetworkInterface.getNetworkInterfaces()
                while (interfaces.hasMoreElements()) {
                    val nif = interfaces.nextElement()
                    if (!nif.isUp || nif.isLoopback) continue
                    val ifName = nif.name.lowercase()
                    if (ifName.startsWith("rmnet") || ifName.startsWith("tun") || ifName.startsWith("ppp") || ifName.startsWith("dummy")) {
                        continue
                    }
                    val priority = when {
                        ifName.startsWith("wlan") || ifName.startsWith("ap") || ifName.startsWith("wifi") -> 0
                        ifName.startsWith("eth") || ifName.startsWith("en") -> 1
                        else -> 2
                    }
                    val addrs = nif.inetAddresses
                    while (addrs.hasMoreElements()) {
                        val addr = addrs.nextElement()
                        if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                            addr.hostAddress?.let { candidates.add(priority to it) }
                        }
                    }
                }
                candidates.minByOrNull { it.first }?.second ?: "127.0.0.1"
            }.getOrDefault("127.0.0.1")
        }
    }

    private val snapshotRef = AtomicReference(MasterBridgeSnapshot())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var httpJob: Job? = null
    private var udpJob: Job? = null
    private var serverSocket: ServerSocket? = null
    private var udpSocket: DatagramSocket? = null

    fun updateSnapshot(snapshot: MasterBridgeSnapshot) {
        snapshotRef.set(snapshot)
    }

    fun start(): String {
        val lanIp = resolveLocalLanIp()
        if (httpJob?.isActive == true) {
            return "http://$lanIp:$HTTP_PORT"
        }

        httpJob = scope.launch {
            runCatching {
                val ss = ServerSocket(HTTP_PORT)
                serverSocket = ss
                Log.i(TAG, "Master HTTP Bridge listening on $lanIp:$HTTP_PORT")
                while (isActive && !ss.isClosed) {
                    val client = ss.accept()
                    launch { handleHttpClient(client) }
                }
            }.onFailure { err ->
                Log.w(TAG, "Master HTTP Bridge stopped: ${err.localizedMessage}")
            }
        }

        udpJob = scope.launch {
            runCatching {
                val ds = DatagramSocket(DISCOVERY_UDP_PORT)
                ds.broadcast = true
                udpSocket = ds
                val buf = ByteArray(2048)
                while (isActive && !ds.isClosed) {
                    val packet = DatagramPacket(buf, buf.size)
                    ds.receive(packet)
                    val text = String(packet.data, 0, packet.length, Charsets.UTF_8)
                    val req = runCatching { JSONObject(text) }.getOrNull() ?: continue
                    if (req.optString("cmd") == DISCOVERY_QUERY) {
                        val incomingSerial = req.optString("serial").trim()
                        val allowOpenDiscover = req.optBoolean("discover", false)
                        val snap = snapshotRef.get()
                        val expectedSerial = expectedSerialFor(snap.settings)
                        if (allowOpenDiscover || incomingSerial == expectedSerial) {
                            val host = resolveLocalLanIp()
                            val replyBytes = JSONObject().apply {
                                put("ok", true)
                                put("host", host)
                                put("port", HTTP_PORT)
                                put("companyName", snap.companyProfile.companyName)
                                put("serialMatched", incomingSerial == expectedSerial)
                            }.toString().toByteArray(Charsets.UTF_8)
                            ds.send(DatagramPacket(replyBytes, replyBytes.size, packet.address, packet.port))
                        }
                    }
                }
            }.onFailure { err ->
                Log.w(TAG, "UDP Discovery listener stopped: ${err.localizedMessage}")
            }
        }

        return "http://$lanIp:$HTTP_PORT"
    }

    fun stop() {
        runCatching { serverSocket?.close() }
        runCatching { udpSocket?.close() }
        httpJob?.cancel()
        udpJob?.cancel()
        serverSocket = null
        udpSocket = null
    }

    private fun expectedSerialFor(settings: SubAppSettings): String =
        settings.activationSerial.trim().ifBlank { AaishaConstants.REQUIRED_ACTIVATION_SERIAL }

    private suspend fun handleHttpClient(socket: Socket) {
        socket.use { s ->
            s.soTimeout = 5000
            val input = BufferedInputStream(s.getInputStream())
            val headerBytes = ByteArrayOutputStream()
            var prev = 0
            var cur: Int
            var matchCount = 0
            while (headerBytes.size() < 32 * 1024) {
                cur = input.read()
                if (cur == -1) break
                headerBytes.write(cur)
                if ((matchCount == 0 && cur == '\r'.code) ||
                    (matchCount == 1 && cur == '\n'.code) ||
                    (matchCount == 2 && cur == '\r'.code) ||
                    (matchCount == 3 && cur == '\n'.code)
                ) {
                    matchCount++
                    if (matchCount == 4) break
                } else {
                    matchCount = if (cur == '\r'.code) 1 else 0
                }
                prev = cur
            }

            val rawHeaders = headerBytes.toString(Charsets.UTF_8.name())
            val lines = rawHeaders.split("\r\n")
            val requestLine = lines.firstOrNull().orEmpty()
            val parts = requestLine.split(" ")
            val method = parts.getOrElse(0) { "GET" }.uppercase()
            val fullPath = parts.getOrElse(1) { "/" }
            val pathOnly = fullPath.substringBefore("?")
            val queryParams = parseQuery(fullPath.substringAfter("?", ""))

            var contentLength = 0
            for (line in lines.drop(1)) {
                val idx = line.indexOf(":")
                if (idx > 0 && line.substring(0, idx).trim().equals("Content-Length", ignoreCase = true)) {
                    contentLength = line.substring(idx + 1).trim().toIntOrNull() ?: 0
                }
            }

            val bodyText = if (contentLength > 0 && contentLength <= 2 * 1024 * 1024) {
                val bodyBuf = ByteArray(contentLength)
                var totalRead = 0
                while (totalRead < contentLength) {
                    val r = input.read(bodyBuf, totalRead, contentLength - totalRead)
                    if (r == -1) break
                    totalRead += r
                }
                String(bodyBuf, 0, totalRead, Charsets.UTF_8)
            } else ""

            if (method == "GET" && pathOnly == "/api/subapp/download.apk") {
                writeApkBinaryResponse(s.getOutputStream())
                return@use
            }

            val (statusCode, respJson) = routeRequest(method, pathOnly, queryParams, bodyText)
            writeHttpJsonResponse(s.getOutputStream(), statusCode, respJson)
        }
    }

    private suspend fun routeRequest(
        method: String,
        path: String,
        query: Map<String, String>,
        bodyText: String
    ): Pair<Int, JSONObject> {
        val snap = snapshotRef.get()
        val expectedSerial = expectedSerialFor(snap.settings)

        if (method == "GET" && path == "/api/ping") {
            val serial = query["serial"].orEmpty().trim()
            val allowOpenDiscover = query["discover"] == "1"
            if (!allowOpenDiscover && serial != expectedSerial) {
                return 403 to errorJson("السريل غير مطابق للسيرفر الرئيسي")
            }
            return 200 to JSONObject().apply {
                put("ok", true)
                put("host", resolveLocalLanIp())
                put("companyName", snap.companyProfile.companyName)
                put("port", HTTP_PORT)
                put("serialMatched", serial == expectedSerial)
            }
        }

        if (method == "POST" && path == "/api/pair") {
            val req = runCatching { JSONObject(bodyText) }.getOrNull()
                ?: return 400 to errorJson("صيغة الطلب غير صالحة")
            val serial = req.optString("serial").trim()
            val wifiLink = req.optBoolean("wifiLink", false)
            if (!wifiLink && serial.isNotBlank() && serial != expectedSerial) {
                return 403 to errorJson("تعذر مطابقة رمز الربط مع التطبيق الرئيسي")
            }
            val sellerId = req.optString("sellerId").trim().ifBlank { "sel-${System.currentTimeMillis()}" }
            val sellerName = req.optString("sellerName").trim().ifBlank { "بائع الفرع" }
            val sellerPhone = req.optString("sellerPhone").trim()
            onSellerPaired(sellerId, sellerName, sellerPhone)
            val updatedSnap = snapshotRef.get()
            return 200 to buildSnapshotResponse(updatedSnap, sellerId)
        }

        if (method == "GET" && path == "/api/sync/pull") {
            val serial = query["serial"].orEmpty().trim()
            val sellerId = query["sellerId"].orEmpty().trim()
            val wifiLink = query["wifiLink"] == "1" || serial.isBlank()
            val isKnownSeller = sellerId.isNotBlank() && snap.sellers.any { it.id == sellerId }
            if (!wifiLink && !isKnownSeller && serial != expectedSerial) {
                return 403 to errorJson("تعذر التحقق من اتصال البائع")
            }
            return 200 to buildSnapshotResponse(snap, sellerId)
        }

        if (method == "POST" && path == "/api/sync/push") {
            val req = runCatching { JSONObject(bodyText) }.getOrNull()
                ?: return 400 to errorJson("بيانات المزامنة غير صالحة")
            val serial = req.optString("serial").trim()
            val wifiLink = req.optBoolean("wifiLink", false) || serial.isBlank()
            val sellerId = req.optString("sellerId").trim()
            val sellerName = req.optString("sellerName").trim().ifBlank { "بائع الفرع" }
            val matchedSeller = snap.sellers.firstOrNull { it.id == sellerId || it.sellerName == sellerName }
            if (!wifiLink && matchedSeller == null && serial != expectedSerial) {
                return 403 to errorJson("تعذر التحقق من اتصال البائع — تم رفض العملية")
            }
            if (!snap.settings.masterServicesEnabled) {
                return 403 to errorJson("تم إيقاف كافة خدمات التطبيق الرئيسي على الفرعي مؤقتاً من الإدارة")
            }
            if (matchedSeller != null && (!matchedSeller.enabled || matchedSeller.screenLocked || matchedSeller.deviceStatus != "active")) {
                return 403 to errorJson("تم تجميد أو قفل حساب البائع من الإدارة")
            }
            val actionType = req.optString("actionType").trim()
            val payload = req.optJSONObject("payload") ?: JSONObject()

            return try {
                val msg = onIncomingAction(sellerId, sellerName, actionType, payload)
                200 to JSONObject().apply {
                    put("ok", true)
                    put("message", msg)
                }
            } catch (e: Exception) {
                400 to errorJson(e.localizedMessage ?: "تعذر معالجة العملية في الماستر")
            }
        }

        return 404 to errorJson("مسار غير معروف")
    }

    private fun buildSnapshotResponse(snap: MasterBridgeSnapshot, sellerId: String): JSONObject {
        val seller = snap.sellers.firstOrNull { it.id == sellerId }
        val settings = snap.settings
        val scopedProducts = if (settings.allowSubWarehouseOnly) {
            val filtered = snap.products.filter { it.warehouse == settings.assignedWarehouse }
            filtered.ifEmpty { snap.products }
        } else {
            snap.products
        }

        val productsArr = JSONArray().apply {
            scopedProducts.forEach { p ->
                put(JSONObject().apply {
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
                    put("quantity", p.quantity)
                })
            }
        }

        val customersArr = JSONArray().apply {
            snap.customers.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("phone", c.phone)
                    put("pricingType", c.pricingType)
                    put("balance", c.openingBalance)
                })
            }
        }

        val suppliersArr = JSONArray().apply {
            snap.suppliers.forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id)
                    put("name", s.name)
                    put("phone", s.phone)
                    put("address", s.address)
                    put("balance", s.balance)
                })
            }
        }

        val perms = JSONObject().apply {
            put("masterServicesEnabled", settings.masterServicesEnabled)
            put("allowSales", settings.masterServicesEnabled && settings.allowSales)
            put("allowPurchases", settings.masterServicesEnabled && settings.allowPurchases)
            put("allowPrices", settings.masterServicesEnabled && settings.allowPrices)
            put("allowSafe", settings.masterServicesEnabled && settings.allowSafe)
            put("allowReports", settings.masterServicesEnabled && settings.allowReports)
            put("allowSubWarehouseOnly", settings.allowSubWarehouseOnly)
            put("wirelessIntercomEnabled", settings.masterServicesEnabled && settings.wirelessIntercomEnabled)
            put("voiceRepeat3xEnabled", settings.voiceRepeat3xEnabled)
            put("syncBulkMode", settings.syncBulkMode)
            put("allowUpdates", settings.masterServicesEnabled && settings.allowUpdates)
            put("allowDiscount", seller?.allowDiscount ?: true)
            put("maxDiscountPercent", seller?.maxDiscountPercent ?: 25.0)
            put("allowReturns", settings.masterServicesEnabled && settings.allowReturns && (seller?.allowReturns ?: true))
            put("showCostProfit", seller?.showCostProfit ?: false)
            put("showDebt", seller?.showDebt ?: true)
        }

        val resolvedStatus = when {
            !settings.masterServicesEnabled -> "frozen"
            seller == null -> "active"
            !seller.enabled || seller.screenLocked -> "frozen"
            else -> seller.deviceStatus
        }

        return JSONObject().apply {
            put("ok", true)
            put("sellerId", sellerId)
            put("companyName", snap.companyProfile.companyName)
            put("companyPhone", snap.companyProfile.phone1)
            put("masterHost", resolveLocalLanIp())
            put("masterPort", HTTP_PORT)
            put("assignedWarehouse", settings.assignedWarehouse)
            put("deviceStatus", resolvedStatus)
            put("linkedEmployeeCode", seller?.linkedEmployeeCode ?: "")
            put("jobTitle", seller?.jobTitle ?: "")
            put("updateVersionCode", settings.updateVersionCode)
            put("updateVersionName", settings.updateVersionName)
            put("updateNotes", settings.updateNotes)
            put("permissions", perms)
            put("products", productsArr)
            put("customers", customersArr)
            put("suppliers", suppliersArr)
            put("alertSeq", snap.alertSeq)
            put("alertMessage", snap.alertMessage)
        }
    }

    private fun parseQuery(raw: String): Map<String, String> {
        if (raw.isBlank()) return emptyMap()
        return raw.split("&").mapNotNull { pair ->
            val idx = pair.indexOf("=")
            if (idx <= 0) null
            else java.net.URLDecoder.decode(pair.substring(0, idx), "UTF-8") to
                java.net.URLDecoder.decode(pair.substring(idx + 1), "UTF-8")
        }.toMap()
    }

    private fun errorJson(msg: String): JSONObject = JSONObject().apply {
        put("ok", false)
        put("error", msg)
    }

    private fun writeHttpJsonResponse(out: OutputStream, status: Int, json: JSONObject) {
        val statusText = when (status) {
            200 -> "OK"
            400 -> "Bad Request"
            403 -> "Forbidden"
            else -> "Not Found"
        }
        val bodyBytes = json.toString().toByteArray(Charsets.UTF_8)
        val headers = "HTTP/1.1 $status $statusText\r\n" +
            "Content-Type: application/json; charset=UTF-8\r\n" +
            "Content-Length: ${bodyBytes.size}\r\n" +
            "Connection: close\r\n\r\n"
        out.write(headers.toByteArray(Charsets.US_ASCII))
        out.write(bodyBytes)
        out.flush()
    }

    private fun writeApkBinaryResponse(out: OutputStream) {
        val bytes = runCatching {
            apkInputStreamProvider?.invoke()?.use { it.readBytes() }
        }.getOrNull()
        if (bytes == null || bytes.isEmpty()) {
            writeHttpJsonResponse(out, 404, errorJson("ملف تحديث التطبيق الفرعي غير متوفر حالياً"))
            return
        }
        val headers = "HTTP/1.1 200 OK\r\n" +
            "Content-Type: application/vnd.android.package-archive\r\n" +
            "Content-Disposition: attachment; filename=\"aaisha_seller_subapp.apk\"\r\n" +
            "Content-Length: ${bytes.size}\r\n" +
            "Connection: close\r\n\r\n"
        out.write(headers.toByteArray(Charsets.US_ASCII))
        out.write(bytes)
        out.flush()
    }
}
