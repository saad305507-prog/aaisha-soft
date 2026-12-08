package com.example.subapp

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.sellerDataStore: DataStore<Preferences> by preferencesDataStore(name = "aaisha_seller_prefs")

class SellerPreferences(private val context: Context) {

    private object Keys {
        val IS_LOGGED_IN = booleanPreferencesKey("is_logged_in")
        val LOGIN_USERNAME = stringPreferencesKey("login_username")
        val LOGIN_PASSWORD = stringPreferencesKey("login_password")
        val IS_PAIRED = booleanPreferencesKey("is_paired")
        val SERIAL = stringPreferencesKey("activation_serial")
        val MASTER_HOST = stringPreferencesKey("master_host")
        val MASTER_PORT = intPreferencesKey("master_port")
        val SELLER_ID = stringPreferencesKey("seller_id")
        val SELLER_NAME = stringPreferencesKey("seller_name")
        val SELLER_PHONE = stringPreferencesKey("seller_phone")
        val COMPANY_NAME = stringPreferencesKey("company_name")
        val COMPANY_PHONE = stringPreferencesKey("company_phone")
        val ASSIGNED_WAREHOUSE = stringPreferencesKey("assigned_warehouse")
        val DEVICE_STATUS = stringPreferencesKey("device_status")
        val LAST_ALERT_SEQ = longPreferencesKey("last_alert_seq")
        val LAST_ALERT_MESSAGE = stringPreferencesKey("last_alert_message")
        val UPDATE_VERSION_CODE = intPreferencesKey("update_version_code")
        val UPDATE_VERSION_NAME = stringPreferencesKey("update_version_name")
        val UPDATE_NOTES = stringPreferencesKey("update_notes")
        val LAST_NOTIFIED_UPDATE_CODE = intPreferencesKey("last_notified_update_code")
        val DOWNLOADED_UPDATE_APK_PATH = stringPreferencesKey("downloaded_update_apk_path")

        val ALLOW_SALES = booleanPreferencesKey("allow_sales")
        val ALLOW_PURCHASES = booleanPreferencesKey("allow_purchases")
        val ALLOW_PRICES = booleanPreferencesKey("allow_prices")
        val ALLOW_SAFE = booleanPreferencesKey("allow_safe")
        val ALLOW_REPORTS = booleanPreferencesKey("allow_reports")
        val ALLOW_SUB_WH_ONLY = booleanPreferencesKey("allow_sub_wh_only")
        val WIRELESS_INTERCOM = booleanPreferencesKey("wireless_intercom")
        val VOICE_REPEAT_3X = booleanPreferencesKey("voice_repeat_3x")
        val SYNC_BULK_MODE = booleanPreferencesKey("sync_bulk_mode")
        val ALLOW_UPDATES = booleanPreferencesKey("allow_updates")
        val ALLOW_DISCOUNT = booleanPreferencesKey("allow_discount")
        val MAX_DISCOUNT_PCT = doublePreferencesKey("max_discount_pct")
        val ALLOW_RETURNS = booleanPreferencesKey("allow_returns")
        val SHOW_COST_PROFIT = booleanPreferencesKey("show_cost_profit")
        val SHOW_DEBT = booleanPreferencesKey("show_debt")

        val PRODUCTS_JSON = stringPreferencesKey("products_json")
        val CUSTOMERS_JSON = stringPreferencesKey("customers_json")
        val SUPPLIERS_JSON = stringPreferencesKey("suppliers_json")
        val OUTBOX_JSON = stringPreferencesKey("outbox_json")
        val LOGS_JSON = stringPreferencesKey("logs_json")
    }

    val sessionConfig: Flow<SellerSessionConfig> = context.sellerDataStore.data.map { p ->
        SellerSessionConfig(
            isLoggedIn = p[Keys.IS_LOGGED_IN] ?: false,
            loginUsername = p[Keys.LOGIN_USERNAME] ?: "",
            loginPassword = p[Keys.LOGIN_PASSWORD] ?: "",
            isPaired = p[Keys.IS_PAIRED] ?: false,
            activationSerial = p[Keys.SERIAL] ?: "",
            masterHost = p[Keys.MASTER_HOST] ?: "",
            masterPort = p[Keys.MASTER_PORT] ?: SellerConstants.DEFAULT_PORT,
            sellerId = p[Keys.SELLER_ID] ?: "",
            sellerName = p[Keys.SELLER_NAME] ?: "بائع الفرع",
            sellerPhone = p[Keys.SELLER_PHONE] ?: "",
            companyName = p[Keys.COMPANY_NAME] ?: "عائشة سوفت",
            companyPhone = p[Keys.COMPANY_PHONE] ?: "",
            assignedWarehouse = p[Keys.ASSIGNED_WAREHOUSE] ?: "مخزن فرعي المحل",
            deviceStatus = p[Keys.DEVICE_STATUS] ?: "active",
            lastAlertSeq = p[Keys.LAST_ALERT_SEQ] ?: 0L,
            lastAlertMessage = p[Keys.LAST_ALERT_MESSAGE] ?: "",
            updateVersionCode = p[Keys.UPDATE_VERSION_CODE] ?: 2,
            updateVersionName = p[Keys.UPDATE_VERSION_NAME] ?: "2.0-seller",
            updateNotes = p[Keys.UPDATE_NOTES] ?: "",
            lastNotifiedUpdateCode = p[Keys.LAST_NOTIFIED_UPDATE_CODE] ?: 0,
            downloadedUpdateApkPath = p[Keys.DOWNLOADED_UPDATE_APK_PATH] ?: "",
            permissions = SellerPermissions(
                allowSales = p[Keys.ALLOW_SALES] ?: true,
                allowPurchases = p[Keys.ALLOW_PURCHASES] ?: true,
                allowPrices = p[Keys.ALLOW_PRICES] ?: true,
                allowSafe = p[Keys.ALLOW_SAFE] ?: true,
                allowReports = p[Keys.ALLOW_REPORTS] ?: true,
                allowSubWarehouseOnly = p[Keys.ALLOW_SUB_WH_ONLY] ?: true,
                wirelessIntercomEnabled = p[Keys.WIRELESS_INTERCOM] ?: true,
                voiceRepeat3xEnabled = p[Keys.VOICE_REPEAT_3X] ?: true,
                syncBulkMode = p[Keys.SYNC_BULK_MODE] ?: true,
                allowUpdates = p[Keys.ALLOW_UPDATES] ?: true,
                allowDiscount = p[Keys.ALLOW_DISCOUNT] ?: true,
                maxDiscountPercent = p[Keys.MAX_DISCOUNT_PCT] ?: 25.0,
                allowReturns = p[Keys.ALLOW_RETURNS] ?: true,
                showCostProfit = p[Keys.SHOW_COST_PROFIT] ?: false,
                showDebt = p[Keys.SHOW_DEBT] ?: true
            )
        )
    }

    val products: Flow<List<SellerProduct>> = context.sellerDataStore.data.map { p ->
        parseProducts(p[Keys.PRODUCTS_JSON])
    }

    val customers: Flow<List<SellerCustomer>> = context.sellerDataStore.data.map { p ->
        parseCustomers(p[Keys.CUSTOMERS_JSON])
    }

    val suppliers: Flow<List<SellerSupplier>> = context.sellerDataStore.data.map { p ->
        parseSuppliers(p[Keys.SUPPLIERS_JSON])
    }

    val outbox: Flow<List<SellerPendingAction>> = context.sellerDataStore.data.map { p ->
        parseOutbox(p[Keys.OUTBOX_JSON])
    }

    val syncLogs: Flow<List<SellerSyncLogEntry>> = context.sellerDataStore.data.map { p ->
        parseLogs(p[Keys.LOGS_JSON])
    }

    suspend fun saveSessionConfig(config: SellerSessionConfig) {
        context.sellerDataStore.edit { p ->
            p[Keys.IS_LOGGED_IN] = config.isLoggedIn
            p[Keys.LOGIN_USERNAME] = config.loginUsername
            p[Keys.LOGIN_PASSWORD] = config.loginPassword
            p[Keys.IS_PAIRED] = config.isPaired
            p[Keys.SERIAL] = config.activationSerial
            p[Keys.MASTER_HOST] = config.masterHost
            p[Keys.MASTER_PORT] = config.masterPort
            p[Keys.SELLER_ID] = config.sellerId
            p[Keys.SELLER_NAME] = config.sellerName
            p[Keys.SELLER_PHONE] = config.sellerPhone
            p[Keys.COMPANY_NAME] = config.companyName
            p[Keys.COMPANY_PHONE] = config.companyPhone
            p[Keys.ASSIGNED_WAREHOUSE] = config.assignedWarehouse
            p[Keys.DEVICE_STATUS] = config.deviceStatus
            p[Keys.LAST_ALERT_SEQ] = config.lastAlertSeq
            p[Keys.LAST_ALERT_MESSAGE] = config.lastAlertMessage
            p[Keys.UPDATE_VERSION_CODE] = config.updateVersionCode
            p[Keys.UPDATE_VERSION_NAME] = config.updateVersionName
            p[Keys.UPDATE_NOTES] = config.updateNotes
            p[Keys.LAST_NOTIFIED_UPDATE_CODE] = config.lastNotifiedUpdateCode
            p[Keys.DOWNLOADED_UPDATE_APK_PATH] = config.downloadedUpdateApkPath

            p[Keys.ALLOW_SALES] = config.permissions.allowSales
            p[Keys.ALLOW_PURCHASES] = config.permissions.allowPurchases
            p[Keys.ALLOW_PRICES] = config.permissions.allowPrices
            p[Keys.ALLOW_SAFE] = config.permissions.allowSafe
            p[Keys.ALLOW_REPORTS] = config.permissions.allowReports
            p[Keys.ALLOW_SUB_WH_ONLY] = config.permissions.allowSubWarehouseOnly
            p[Keys.WIRELESS_INTERCOM] = config.permissions.wirelessIntercomEnabled
            p[Keys.VOICE_REPEAT_3X] = config.permissions.voiceRepeat3xEnabled
            p[Keys.SYNC_BULK_MODE] = config.permissions.syncBulkMode
            p[Keys.ALLOW_UPDATES] = config.permissions.allowUpdates
            p[Keys.ALLOW_DISCOUNT] = config.permissions.allowDiscount
            p[Keys.MAX_DISCOUNT_PCT] = config.permissions.maxDiscountPercent
            p[Keys.ALLOW_RETURNS] = config.permissions.allowReturns
            p[Keys.SHOW_COST_PROFIT] = config.permissions.showCostProfit
            p[Keys.SHOW_DEBT] = config.permissions.showDebt
        }
    }

    suspend fun saveCatalog(
        products: List<SellerProduct>,
        customers: List<SellerCustomer>,
        suppliers: List<SellerSupplier> = emptyList()
    ) {
        context.sellerDataStore.edit { p ->
            p[Keys.PRODUCTS_JSON] = encodeProducts(products)
            p[Keys.CUSTOMERS_JSON] = encodeCustomers(customers)
            if (suppliers.isNotEmpty() || p[Keys.SUPPLIERS_JSON] != null) {
                p[Keys.SUPPLIERS_JSON] = encodeSuppliers(suppliers)
            }
        }
    }

    suspend fun saveOutbox(items: List<SellerPendingAction>) {
        context.sellerDataStore.edit { p ->
            p[Keys.OUTBOX_JSON] = encodeOutbox(items)
        }
    }

    suspend fun appendSyncLog(direction: String, scope: String, detail: String) {
        context.sellerDataStore.edit { p ->
            val current = parseLogs(p[Keys.LOGS_JSON]).toMutableList()
            current.add(
                0,
                SellerSyncLogEntry(
                    id = "sl-${System.currentTimeMillis()}-${current.size}",
                    direction = direction,
                    scope = scope,
                    detail = detail,
                    atIso = nowIsoShort()
                )
            )
            p[Keys.LOGS_JSON] = encodeLogs(current.take(60))
        }
    }

    suspend fun clearPairing() {
        context.sellerDataStore.edit { p ->
            p[Keys.IS_PAIRED] = false
        }
    }

    suspend fun setLoggedIn(loggedIn: Boolean) {
        context.sellerDataStore.edit { p ->
            p[Keys.IS_LOGGED_IN] = loggedIn
        }
    }

    private fun parseProducts(raw: String?): List<SellerProduct> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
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
        }.getOrDefault(emptyList())
    }

    private fun encodeProducts(list: List<SellerProduct>): String {
        val arr = JSONArray()
        list.forEach { item ->
            arr.put(JSONObject().apply {
                put("id", item.id)
                put("name", item.name)
                put("sku", item.sku)
                put("barcodes", JSONArray(item.barcodes))
                put("warehouse", item.warehouse)
                put("costPrice", item.costPrice)
                put("sellPrice", item.sellPrice)
                put("wholesalePrice", item.wholesalePrice)
                put("superWholesalePrice", item.superWholesalePrice)
                put("minSellPrice", item.minSellPrice)
                put("quantity", item.quantity)
            })
        }
        return arr.toString()
    }

    private fun parseCustomers(raw: String?): List<SellerCustomer> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                SellerCustomer(
                    id = o.optString("id"),
                    name = o.optString("name"),
                    phone = o.optString("phone"),
                    pricingType = o.optString("pricingType", "قطاعي"),
                    balance = o.optDouble("balance", 0.0)
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeCustomers(list: List<SellerCustomer>): String {
        val arr = JSONArray()
        list.forEach { c ->
            arr.put(JSONObject().apply {
                put("id", c.id)
                put("name", c.name)
                put("phone", c.phone)
                put("pricingType", c.pricingType)
                put("balance", c.balance)
            })
        }
        return arr.toString()
    }

    private fun parseSuppliers(raw: String?): List<SellerSupplier> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                SellerSupplier(
                    id = o.optString("id"),
                    name = o.optString("name"),
                    phone = o.optString("phone"),
                    address = o.optString("address"),
                    balance = o.optDouble("balance", 0.0)
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeSuppliers(list: List<SellerSupplier>): String {
        val arr = JSONArray()
        list.forEach { s ->
            arr.put(JSONObject().apply {
                put("id", s.id)
                put("name", s.name)
                put("phone", s.phone)
                put("address", s.address)
                put("balance", s.balance)
            })
        }
        return arr.toString()
    }

    private fun parseOutbox(raw: String?): List<SellerPendingAction> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                SellerPendingAction(
                    id = o.optString("id"),
                    actionType = o.optString("actionType"),
                    payloadJson = o.optString("payloadJson"),
                    summary = o.optString("summary"),
                    createdAtIso = o.optString("createdAtIso"),
                    synced = o.optBoolean("synced", false)
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeOutbox(list: List<SellerPendingAction>): String {
        val arr = JSONArray()
        list.take(120).forEach { a ->
            arr.put(JSONObject().apply {
                put("id", a.id)
                put("actionType", a.actionType)
                put("payloadJson", a.payloadJson)
                put("summary", a.summary)
                put("createdAtIso", a.createdAtIso)
                put("synced", a.synced)
            })
        }
        return arr.toString()
    }

    private fun parseLogs(raw: String?): List<SellerSyncLogEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                SellerSyncLogEntry(
                    id = o.optString("id"),
                    direction = o.optString("direction"),
                    scope = o.optString("scope"),
                    detail = o.optString("detail"),
                    atIso = o.optString("atIso")
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeLogs(list: List<SellerSyncLogEntry>): String {
        val arr = JSONArray()
        list.forEach { l ->
            arr.put(JSONObject().apply {
                put("id", l.id)
                put("direction", l.direction)
                put("scope", l.scope)
                put("detail", l.detail)
                put("atIso", l.atIso)
            })
        }
        return arr.toString()
    }
}
