package com.example.subapp

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.URL

data class DiscoveredMaster(
    val host: String,
    val port: Int,
    val companyName: String
)

data class MasterSyncSnapshot(
    val sellerId: String,
    val companyName: String,
    val companyPhone: String,
    val assignedWarehouse: String,
    val deviceStatus: String,
    val permissions: SellerPermissions,
    val products: List<SellerProduct>,
    val customers: List<SellerCustomer>,
    val suppliers: List<SellerSupplier>,
    val alertSeq: Long,
    val alertMessage: String,
    val updateVersionCode: Int,
    val updateVersionName: String,
    val updateNotes: String
)

object SellerBridgeClient {

    fun getLocalWifiIp(): String {
        return runCatching {
            val candidates = mutableListOf<Pair<Int, String>>()
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val nif = interfaces.nextElement()
                if (!nif.isUp || nif.isLoopback) continue
                val name = nif.name.lowercase()
                if (name.startsWith("rmnet") || name.startsWith("tun") || name.startsWith("ppp") || name.startsWith("dummy")) {
                    continue
                }
                val prio = when {
                    name.startsWith("wlan") || name.startsWith("ap") || name.startsWith("wifi") -> 0
                    name.startsWith("eth") || name.startsWith("en") -> 1
                    else -> 2
                }
                val addrs = nif.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                        addr.hostAddress?.let { candidates.add(prio to it) }
                    }
                }
            }
            candidates.minByOrNull { it.first }?.second ?: ""
        }.getOrDefault("")
    }

    private fun listBroadcastAndSubnetPrefixes(): Pair<List<String>, List<String>> {
        val broadcasts = linkedSetOf("255.255.255.255", "192.168.43.255", "192.168.49.255", "192.168.1.255", "192.168.0.255")
        val prefixes = linkedSetOf<String>()
        runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val nif = interfaces.nextElement()
                if (!nif.isUp || nif.isLoopback) continue
                val name = nif.name.lowercase()
                if (name.startsWith("rmnet") || name.startsWith("tun") || name.startsWith("ppp") || name.startsWith("dummy")) {
                    continue
                }
                nif.interfaceAddresses.forEach { ifAddr ->
                    val addr = ifAddr.address
                    if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                        ifAddr.broadcast?.hostAddress?.let { broadcasts.add(it) }
                        val ip = addr.hostAddress ?: ""
                        val parts = ip.split(".")
                        if (parts.size == 4) {
                            prefixes.add("${parts[0]}.${parts[1]}.${parts[2]}")
                        }
                    }
                }
            }
        }
        return broadcasts.toList() to prefixes.toList()
    }

    suspend fun discoverMasterOnLan(
        serial: String,
        allowAnySerialPing: Boolean = false
    ): DiscoveredMaster? = withContext(Dispatchers.IO) {
        // 1. Instant probe on loopback and common hotspot/router gateways
        val fastHosts = listOf("127.0.0.1", "192.168.43.1", "192.168.49.1", "192.168.137.1")
        for (host in fastHosts) {
            probeHttpMaster(host, SellerConstants.DEFAULT_PORT, serial, allowAnySerialPing, timeoutMs = 350)?.let {
                return@withContext it
            }
        }

        val (broadcasts, prefixes) = listBroadcastAndSubnetPrefixes()

        // 2. UDP broadcast discovery across all active Wi-Fi interfaces
        runCatching {
            DatagramSocket().use { socket ->
                socket.broadcast = true
                socket.soTimeout = 700
                val payload = JSONObject().apply {
                    put("cmd", SellerConstants.DISCOVERY_QUERY)
                    put("serial", serial.trim())
                    put("discover", allowAnySerialPing || serial.isBlank())
                }.toString().toByteArray(Charsets.UTF_8)

                broadcasts.forEach { bcast ->
                    runCatching {
                        socket.send(
                            DatagramPacket(
                                payload,
                                payload.size,
                                InetAddress.getByName(bcast),
                                SellerConstants.DISCOVERY_UDP_PORT
                            )
                        )
                    }
                }

                val buf = ByteArray(2048)
                val reply = DatagramPacket(buf, buf.size)
                socket.receive(reply)
                val text = String(reply.data, 0, reply.length, Charsets.UTF_8)
                val obj = JSONObject(text)
                if (obj.optBoolean("ok", false)) {
                    val host = obj.optString("host").ifBlank { reply.address.hostAddress ?: "" }
                    val port = obj.optInt("port", SellerConstants.DEFAULT_PORT)
                    val company = obj.optString("companyName", "عائشة سوفت الماستر")
                    if (host.isNotBlank()) {
                        return@withContext DiscoveredMaster(host = host, port = port, companyName = company)
                    }
                }
            }
        }

        // 3. Parallel Wi-Fi /24 subnet scan (fast 350ms socket connect per IP with 40 workers)
        val localIp = getLocalWifiIp()
        val found = java.util.concurrent.atomic.AtomicReference<DiscoveredMaster?>(null)
        val semaphore = kotlinx.coroutines.sync.Semaphore(40)
        kotlinx.coroutines.coroutineScope {
            val jobs = mutableListOf<kotlinx.coroutines.Job>()
            for (prefix in prefixes) {
                for (lastOctet in 1..254) {
                    val candidate = "$prefix.$lastOctet"
                    if (candidate == localIp) continue
                    val job = launch {
                        if (found.get() != null) return@launch
                        semaphore.acquire()
                        try {
                            if (found.get() != null) return@launch
                            val hit = probeHttpMaster(
                                host = candidate,
                                port = SellerConstants.DEFAULT_PORT,
                                serial = serial,
                                allowAnySerialPing = allowAnySerialPing,
                                timeoutMs = 350
                            )
                            if (hit != null) {
                                found.compareAndSet(null, hit)
                            }
                        } finally {
                            semaphore.release()
                        }
                    }
                    jobs.add(job)
                }
            }
            for (j in jobs) {
                if (found.get() != null) {
                    jobs.forEach { it.cancel() }
                    break
                }
                j.join()
            }
        }
        found.get()
    }

    fun probeHttpMaster(
        host: String,
        port: Int,
        serial: String,
        allowAnySerialPing: Boolean = false,
        timeoutMs: Int = 600
    ): DiscoveredMaster? {
        return runCatching {
            val discoverFlag = if (allowAnySerialPing || serial.isBlank()) "&discover=1" else ""
            val url = URL("http://$host:$port/api/ping?serial=${serial.trim()}$discoverFlag")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                requestMethod = "GET"
            }
            val code = conn.responseCode
            if (code == 200) {
                val body = conn.inputStream.bufferedReader(Charsets.UTF_8).readText()
                val json = JSONObject(body)
                if (json.optBoolean("ok", false)) {
                    DiscoveredMaster(
                        host = json.optString("host").ifBlank { host },
                        port = json.optInt("port", port),
                        companyName = json.optString("companyName", "عائشة سوفت الماستر")
                    )
                } else null
            } else null
        }.getOrNull()
    }

    suspend fun pairWithMaster(
        host: String,
        port: Int,
        serial: String,
        sellerId: String,
        sellerName: String,
        sellerPhone: String
    ): Result<MasterSyncSnapshot> = withContext(Dispatchers.IO) {
        runCatching {
            val reqJson = JSONObject().apply {
                put("serial", serial.trim())
                put("wifiLink", true)
                put("sellerId", sellerId.trim())
                put("sellerName", sellerName.trim())
                put("sellerPhone", sellerPhone.trim())
            }
            val resp = postJson("http://${host.trim()}:$port/api/pair", reqJson)
            if (!resp.optBoolean("ok", false)) {
                throw IllegalStateException(resp.optString("error", "تعذر الربط مع التطبيق الرئيسي عبر الشبكة"))
            }
            parseSnapshot(resp)
        }
    }

    suspend fun pullFromMaster(
        host: String,
        port: Int,
        serial: String,
        sellerId: String
    ): Result<MasterSyncSnapshot> = withContext(Dispatchers.IO) {
        runCatching {
            val url = URL("http://${host.trim()}:$port/api/sync/pull?serial=${serial.trim()}&sellerId=${sellerId.trim()}&wifiLink=1")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 3500
                readTimeout = 5000
                requestMethod = "GET"
            }
            val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
            val body = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).readText()
            val resp = JSONObject(body)
            if (!resp.optBoolean("ok", false)) {
                throw IllegalStateException(resp.optString("error", "تعذر سحب البيانات من التطبيق الرئيسي"))
            }
            parseSnapshot(resp)
        }
    }

    suspend fun pushActionToMaster(
        host: String,
        port: Int,
        serial: String,
        sellerId: String,
        sellerName: String,
        action: SellerPendingAction
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val payloadObj = runCatching { JSONObject(action.payloadJson) }.getOrElse { JSONObject() }
            val reqJson = JSONObject().apply {
                put("serial", serial.trim())
                put("wifiLink", true)
                put("sellerId", sellerId.trim())
                put("sellerName", sellerName.trim())
                put("actionId", action.id)
                put("actionType", action.actionType)
                put("summary", action.summary)
                put("payload", payloadObj)
            }
            val resp = postJson("http://${host.trim()}:$port/api/sync/push", reqJson)
            if (!resp.optBoolean("ok", false)) {
                throw IllegalStateException(resp.optString("error", "فشل استقبال العملية في التطبيق الرئيسي"))
            }
            resp.optString("message", "تم الاستلام والتسجيل في التطبيق الرئيسي بنجاح")
        }
    }

    suspend fun downloadUpdateApk(
        host: String,
        port: Int,
        destFile: File
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanHost = host.trim()
            if (cleanHost.isBlank()) throw IllegalStateException("عنوان التطبيق الرئيسي غير متاح للتحميل")
            val url = URL("http://$cleanHost:$port/api/subapp/download.apk")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 20000
                requestMethod = "GET"
            }
            if (conn.responseCode !in 200..299) {
                throw IllegalStateException("تعذر تحميل حزمة التحديث (.apk) من الماستر (كود ${conn.responseCode})")
            }
            destFile.parentFile?.mkdirs()
            conn.inputStream.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            if (!destFile.exists() || destFile.length() < 1024L) {
                throw IllegalStateException("ملف حزمة التحديث المحمّل غير مكتمل")
            }
            destFile
        }
    }

    private fun postJson(urlStr: String, body: JSONObject): JSONObject {
        val url = URL(urlStr)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 4000
            readTimeout = 6000
            requestMethod = "POST"
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
        }
        OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
            writer.write(body.toString())
            writer.flush()
        }
        val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
        val text = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).readText()
        return JSONObject(text)
    }

    private fun parseSnapshot(resp: JSONObject): MasterSyncSnapshot {
        val permsObj = resp.optJSONObject("permissions") ?: JSONObject()
        val permissions = SellerPermissions(
            allowSales = permsObj.optBoolean("allowSales", true),
            allowPurchases = permsObj.optBoolean("allowPurchases", true),
            allowPrices = permsObj.optBoolean("allowPrices", true),
            allowSafe = permsObj.optBoolean("allowSafe", true),
            allowReports = permsObj.optBoolean("allowReports", true),
            allowSubWarehouseOnly = permsObj.optBoolean("allowSubWarehouseOnly", true),
            wirelessIntercomEnabled = permsObj.optBoolean("wirelessIntercomEnabled", true),
            voiceRepeat3xEnabled = permsObj.optBoolean("voiceRepeat3xEnabled", true),
            syncBulkMode = permsObj.optBoolean("syncBulkMode", true),
            allowUpdates = permsObj.optBoolean("allowUpdates", true),
            allowDiscount = permsObj.optBoolean("allowDiscount", true),
            maxDiscountPercent = permsObj.optDouble("maxDiscountPercent", 25.0),
            allowReturns = permsObj.optBoolean("allowReturns", true),
            showCostProfit = permsObj.optBoolean("showCostProfit", false),
            showDebt = permsObj.optBoolean("showDebt", true)
        )

        val prodArr = resp.optJSONArray("products") ?: JSONArray()
        val products = (0 until prodArr.length()).map { i ->
            val o = prodArr.getJSONObject(i)
            val bcArr = o.optJSONArray("barcodes") ?: JSONArray()
            val barcodes = (0 until bcArr.length()).mapNotNull { j ->
                bcArr.optString(j).takeIf { it.isNotBlank() }
            }
            SellerProduct(
                id = o.optString("id"),
                name = o.optString("name"),
                sku = o.optString("sku"),
                barcodes = barcodes,
                warehouse = o.optString("warehouse"),
                costPrice = o.optDouble("costPrice", 0.0),
                sellPrice = o.optDouble("sellPrice", 0.0),
                wholesalePrice = o.optDouble("wholesalePrice", 0.0),
                superWholesalePrice = o.optDouble("superWholesalePrice", 0.0),
                minSellPrice = o.optDouble("minSellPrice", 0.0),
                quantity = o.optDouble("quantity", 0.0)
            )
        }

        val custArr = resp.optJSONArray("customers") ?: JSONArray()
        val customers = (0 until custArr.length()).map { i ->
            val o = custArr.getJSONObject(i)
            SellerCustomer(
                id = o.optString("id"),
                name = o.optString("name"),
                phone = o.optString("phone"),
                pricingType = o.optString("pricingType", "قطاعي"),
                balance = o.optDouble("balance", 0.0)
            )
        }

        val suppArr = resp.optJSONArray("suppliers") ?: JSONArray()
        val suppliers = (0 until suppArr.length()).map { i ->
            val o = suppArr.getJSONObject(i)
            SellerSupplier(
                id = o.optString("id"),
                name = o.optString("name"),
                phone = o.optString("phone"),
                address = o.optString("address"),
                balance = o.optDouble("balance", 0.0)
            )
        }

        return MasterSyncSnapshot(
            sellerId = resp.optString("sellerId", ""),
            companyName = resp.optString("companyName", "عائشة سوفت"),
            companyPhone = resp.optString("companyPhone", ""),
            assignedWarehouse = resp.optString("assignedWarehouse", "مخزن فرعي المحل"),
            deviceStatus = resp.optString("deviceStatus", "active"),
            permissions = permissions,
            products = products,
            customers = customers,
            suppliers = suppliers,
            alertSeq = resp.optLong("alertSeq", 0L),
            alertMessage = resp.optString("alertMessage", ""),
            updateVersionCode = resp.optInt("updateVersionCode", 2),
            updateVersionName = resp.optString("updateVersionName", "2.0-seller"),
            updateNotes = resp.optString("updateNotes", "")
        )
    }
}
