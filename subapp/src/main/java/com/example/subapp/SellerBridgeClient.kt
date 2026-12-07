package com.example.subapp

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.InetSocketAddress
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
    val alertSeq: Long,
    val alertMessage: String
)

object SellerBridgeClient {

    suspend fun discoverMasterOnLan(serial: String): DiscoveredMaster? = withContext(Dispatchers.IO) {
        // First probe loopback (in case Master and Seller run on the same Android device/emulator)
        probeHttpMaster("127.0.0.1", SellerConstants.DEFAULT_PORT, serial)?.let { return@withContext it }

        // Next try UDP broadcast discovery on LAN
        runCatching {
            DatagramSocket().use { socket ->
                socket.broadcast = true
                socket.soTimeout = 1600
                val payload = JSONObject().apply {
                    put("cmd", SellerConstants.DISCOVERY_QUERY)
                    put("serial", serial.trim())
                }.toString().toByteArray(Charsets.UTF_8)

                val targets = listOf(
                    InetAddress.getByName("255.255.255.255"),
                    InetAddress.getByName("192.168.43.1"),
                    InetAddress.getByName("192.168.1.255")
                )
                targets.forEach { addr ->
                    runCatching {
                        socket.send(DatagramPacket(payload, payload.size, addr, SellerConstants.DISCOVERY_UDP_PORT))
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
        null
    }

    private fun probeHttpMaster(host: String, port: Int, serial: String): DiscoveredMaster? {
        return runCatching {
            val url = URL("http://$host:$port/api/ping?serial=${serial.trim()}")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 700
                readTimeout = 700
                requestMethod = "GET"
            }
            val code = conn.responseCode
            if (code == 200) {
                val body = conn.inputStream.bufferedReader(Charsets.UTF_8).readText()
                val json = JSONObject(body)
                if (json.optBoolean("ok", false)) {
                    DiscoveredMaster(
                        host = host,
                        port = port,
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
                put("sellerId", sellerId.trim())
                put("sellerName", sellerName.trim())
                put("sellerPhone", sellerPhone.trim())
            }
            val resp = postJson("http://${host.trim()}:$port/api/pair", reqJson)
            if (!resp.optBoolean("ok", false)) {
                throw IllegalStateException(resp.optString("error", "رفض السيرفر الرئيسي عملية الربط بالسريل"))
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
            val url = URL("http://${host.trim()}:$port/api/sync/pull?serial=${serial.trim()}&sellerId=${sellerId.trim()}")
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

        return MasterSyncSnapshot(
            sellerId = resp.optString("sellerId", ""),
            companyName = resp.optString("companyName", "عائشة سوفت"),
            companyPhone = resp.optString("companyPhone", ""),
            assignedWarehouse = resp.optString("assignedWarehouse", "مخزن فرعي المحل"),
            deviceStatus = resp.optString("deviceStatus", "active"),
            permissions = permissions,
            products = products,
            customers = customers,
            alertSeq = resp.optLong("alertSeq", 0L),
            alertMessage = resp.optString("alertMessage", "")
        )
    }
}
