package com.example.subapp

import android.app.Application
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

class SellerViewModel(private val app: Application) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val prefs = SellerPreferences(app)

    val sessionConfig: StateFlow<SellerSessionConfig> = prefs.sessionConfig
        .stateIn(scope, SharingStarted.Eagerly, SellerSessionConfig())

    val products: StateFlow<List<SellerProduct>> = prefs.products
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    val customers: StateFlow<List<SellerCustomer>> = prefs.customers
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    val outbox: StateFlow<List<SellerPendingAction>> = prefs.outbox
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    val syncLogs: StateFlow<List<SellerSyncLogEntry>> = prefs.syncLogs
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _isConnectedToMaster = MutableStateFlow(false)
    val isConnectedToMaster: StateFlow<Boolean> = _isConnectedToMaster.asStateFlow()

    private val _statusBanner = MutableStateFlow("جاهز للربط بالسريل مع التطبيق الرئيسي")
    val statusBanner: StateFlow<String> = _statusBanner.asStateFlow()

    private val _toastEvents = MutableSharedFlow<Pair<String, Boolean>>(extraBufferCapacity = 16)
    val toastEvents: SharedFlow<Pair<String, Boolean>> = _toastEvents.asSharedFlow()

    private val _speakEvents = MutableSharedFlow<Pair<String, Int>>(extraBufferCapacity = 8)
    val speakEvents: SharedFlow<Pair<String, Int>> = _speakEvents.asSharedFlow()

    init {
        startLiveSyncLoop()
    }

    private fun startLiveSyncLoop() {
        scope.launch {
            while (true) {
                delay(4500L)
                val cfg = sessionConfig.value
                if (cfg.isPaired && cfg.masterHost.isNotBlank() && cfg.activationSerial.isNotBlank()) {
                    pullSnapshotInternal(silent = true)
                    flushPendingOutboxInternal(silent = true)
                }
            }
        }
    }

    fun discoverAndPair(
        serialInput: String,
        hostInput: String,
        portInput: String,
        sellerNameInput: String,
        sellerPhoneInput: String
    ) {
        scope.launch {
            val cleanSerial = serialInput.trim()
            if (cleanSerial.length < 6) {
                _toastEvents.tryEmit("يرجى إدخال سريل الربط الصحيح" to true)
                return@launch
            }
            val cleanSellerName = sellerNameInput.trim().ifBlank { "بائع الفرع" }
            val cleanSellerPhone = sellerPhoneInput.trim()
            val port = portInput.trim().toIntOrNull() ?: SellerConstants.DEFAULT_PORT

            _isBusy.value = true
            try {
                var targetHost = hostInput.trim()
                var targetPort = port
                if (targetHost.isBlank()) {
                    _statusBanner.value = "جاري البحث التلقائي عن التطبيق الرئيسي..."
                    val discovered = SellerBridgeClient.discoverMasterOnLan(cleanSerial)
                    if (discovered != null) {
                        targetHost = discovered.host
                        targetPort = discovered.port
                    }
                }
                if (targetHost.isBlank()) {
                    _toastEvents.tryEmit("لم يتم العثور تلقائياً على الماستر — أدخل IP التطبيق الرئيسي أو تأكد من الشبكة" to true)
                    _statusBanner.value = "بانتظار عنوان IP التطبيق الرئيسي"
                    return@launch
                }

                val existingSellerId = sessionConfig.value.sellerId.ifBlank { "sel-${System.currentTimeMillis()}" }
                SellerBridgeClient.pairWithMaster(
                    host = targetHost,
                    port = targetPort,
                    serial = cleanSerial,
                    sellerId = existingSellerId,
                    sellerName = cleanSellerName,
                    sellerPhone = cleanSellerPhone
                ).onSuccess { snap ->
                    val nextConfig = SellerSessionConfig(
                        isPaired = true,
                        activationSerial = cleanSerial,
                        masterHost = targetHost,
                        masterPort = targetPort,
                        sellerId = snap.sellerId.ifBlank { existingSellerId },
                        sellerName = cleanSellerName,
                        sellerPhone = cleanSellerPhone,
                        companyName = snap.companyName,
                        companyPhone = snap.companyPhone,
                        assignedWarehouse = snap.assignedWarehouse,
                        deviceStatus = snap.deviceStatus,
                        lastAlertSeq = snap.alertSeq,
                        lastAlertMessage = snap.alertMessage,
                        permissions = snap.permissions
                    )
                    prefs.saveSessionConfig(nextConfig)
                    prefs.saveCatalog(snap.products, snap.customers)
                    prefs.appendSyncLog("received", "الربط", "تم الربط الفعلي مع ${snap.companyName} ($targetHost:$targetPort)")
                    _isConnectedToMaster.value = true
                    _statusBanner.value = "متصل بالماستر (${snap.companyName}) • ${snap.assignedWarehouse}"
                    _toastEvents.tryEmit("تم ربط البائع بالتطبيق الرئيسي بالسريل بنجاح" to false)
                }.onFailure { err ->
                    _isConnectedToMaster.value = false
                    _toastEvents.tryEmit((err.localizedMessage ?: "فشل الربط مع التطبيق الرئيسي") to true)
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun importMasterConfigJson(jsonText: String) {
        scope.launch {
            runCatching {
                val root = JSONObject(jsonText)
                val serial = root.optString("activationSerial").trim()
                val assignedWh = root.optString("assignedWarehouse", "مخزن فرعي المحل")
                val companyName = root.optString("companyName", "عائشة سوفت")
                val companyPhone = root.optString("companyPhone", "")
                val brokerHost = root.optString("masterHost", "")
                val brokerPort = root.optInt("masterPort", SellerConstants.DEFAULT_PORT)

                val prodArr = root.optJSONArray("products") ?: JSONArray()
                val parsedProds = (0 until prodArr.length()).map { i ->
                    val o = prodArr.getJSONObject(i)
                    val bc = o.optJSONArray("barcodes") ?: JSONArray()
                    val codes = (0 until bc.length()).mapNotNull { j -> bc.optString(j).takeIf { it.isNotBlank() } }
                    SellerProduct(
                        id = o.optString("id"),
                        name = o.optString("name"),
                        sku = o.optString("sku"),
                        barcodes = codes,
                        warehouse = o.optString("warehouse", assignedWh),
                        costPrice = o.optDouble("costPrice", 0.0),
                        sellPrice = o.optDouble("sellPrice", 0.0),
                        wholesalePrice = o.optDouble("wholesalePrice", 0.0),
                        superWholesalePrice = o.optDouble("superWholesalePrice", 0.0),
                        minSellPrice = o.optDouble("minSellPrice", 0.0),
                        quantity = o.optDouble("quantity", 0.0)
                    )
                }
                prefs.saveCatalog(parsedProds, customers.value)
                val cur = sessionConfig.value
                prefs.saveSessionConfig(
                    cur.copy(
                        isPaired = serial.isNotBlank(),
                        activationSerial = serial.ifBlank { cur.activationSerial },
                        masterHost = brokerHost.ifBlank { cur.masterHost },
                        masterPort = brokerPort,
                        companyName = companyName,
                        companyPhone = companyPhone,
                        assignedWarehouse = assignedWh
                    )
                )
                prefs.appendSyncLog("received", "إعدادات", "استيراد بيانات الربط (${parsedProds.size} صنف)")
            }.onSuccess {
                _toastEvents.tryEmit("تم استيراد إعدادات وأصناف الفرع بنجاح" to false)
            }.onFailure { err ->
                _toastEvents.tryEmit("تعذر قراءة ملف الإعدادات: ${err.localizedMessage}" to true)
            }
        }
    }

    fun pullNow(silent: Boolean = false) {
        scope.launch {
            pullSnapshotInternal(silent = silent)
        }
    }

    private suspend fun pullSnapshotInternal(silent: Boolean) {
        val cfg = sessionConfig.value
        if (cfg.masterHost.isBlank() || cfg.activationSerial.isBlank()) return
        SellerBridgeClient.pullFromMaster(
            host = cfg.masterHost,
            port = cfg.masterPort,
            serial = cfg.activationSerial,
            sellerId = cfg.sellerId
        ).onSuccess { snap ->
            val prevAlertSeq = cfg.lastAlertSeq
            prefs.saveSessionConfig(
                cfg.copy(
                    companyName = snap.companyName,
                    companyPhone = snap.companyPhone,
                    assignedWarehouse = snap.assignedWarehouse,
                    deviceStatus = snap.deviceStatus,
                    permissions = snap.permissions,
                    lastAlertSeq = snap.alertSeq,
                    lastAlertMessage = snap.alertMessage
                )
            )
            prefs.saveCatalog(snap.products, snap.customers)
            _isConnectedToMaster.value = true
            _statusBanner.value = "متصل بالماستر (${snap.companyName}) • آخر تحديث ${nowIsoShort()}"

            if (snap.alertSeq > prevAlertSeq && snap.alertMessage.isNotBlank()) {
                prefs.appendSyncLog("received", "نداء صوتي", snap.alertMessage)
                val repeatCount = if (snap.permissions.voiceRepeat3xEnabled) 3 else 1
                _speakEvents.tryEmit(snap.alertMessage to repeatCount)
                _toastEvents.tryEmit("تنبيه من الماستر: ${snap.alertMessage}" to false)
            } else if (!silent) {
                prefs.appendSyncLog("received", "المخزن والأسعار", "تم استقبال ${snap.products.size} صنف و${snap.customers.size} عميل")
                _toastEvents.tryEmit("تم استقبال التحديثات من التطبيق الرئيسي (${snap.products.size} صنف)" to false)
            }
        }.onFailure { err ->
            _isConnectedToMaster.value = false
            _statusBanner.value = "غير متصل حالياً — يحفظ محلياً للمزامنة لاحقاً"
            if (!silent) {
                _toastEvents.tryEmit((err.localizedMessage ?: "تعذر الاتصال بالتطبيق الرئيسي") to true)
            }
        }
    }

    fun submitSaleToMaster(
        customerName: String,
        invoiceType: String,
        paymentType: String,
        cart: List<SellerCartLine>,
        discount: Double,
        paidAmount: Double,
        deliveryPhone: String,
        deliveryAddress: String,
        onDone: () -> Unit
    ) {
        scope.launch {
            if (cart.isEmpty()) return@launch
            val cfg = sessionConfig.value
            val subtotal = cart.sumOf { it.lineTotal }
            val cleanDiscount = discount.coerceIn(0.0, subtotal)
            val total = (subtotal - cleanDiscount).coerceAtLeast(0.0)
            val cleanPaid = paidAmount.coerceIn(0.0, total)

            val itemsArr = JSONArray().apply {
                cart.forEach { line ->
                    put(JSONObject().apply {
                        put("productId", line.product.id)
                        put("productName", line.product.name)
                        put("quantity", line.quantity)
                        put("unitPrice", line.unitPrice)
                    })
                }
            }
            val payload = JSONObject().apply {
                put("customerName", customerName.ifBlank { "نقدي" })
                put("invoiceType", invoiceType)
                put("paymentType", paymentType)
                put("discount", cleanDiscount)
                put("paidAmount", cleanPaid)
                put("deliveryPhone", deliveryPhone.trim())
                put("deliveryAddress", deliveryAddress.trim())
                put("saleDateMillis", System.currentTimeMillis())
                put("items", itemsArr)
            }

            // Deduct locally immediately for responsive UX
            val updatedProducts = products.value.map { p ->
                val soldQty = cart.firstOrNull { it.product.id == p.id }?.quantity ?: 0.0
                if (soldQty > 0.0) p.copy(quantity = (p.quantity - soldQty).coerceAtLeast(0.0)) else p
            }
            prefs.saveCatalog(updatedProducts, customers.value)

            val summary = "فاتورة $invoiceType (${formatSellerMoney(total)}) • $customerName • ${cart.size} صنف"
            val action = SellerPendingAction(
                id = "act-${System.currentTimeMillis()}",
                actionType = "sale",
                payloadJson = payload.toString(),
                summary = summary,
                createdAtIso = nowIsoShort(),
                synced = false
            )
            enqueueAndSyncAction(action)
            onDone()
        }
    }

    fun submitPurchaseToMaster(
        supplierName: String,
        itemName: String,
        unitPrice: Double,
        quantity: Double,
        paidAmount: Double,
        onDone: () -> Unit
    ) {
        scope.launch {
            val total = (unitPrice * quantity).coerceAtLeast(0.0)
            val payload = JSONObject().apply {
                put("supplierName", supplierName.trim().ifBlank { "مورد فرعي" })
                put("itemName", itemName.trim())
                put("unitPrice", unitPrice)
                put("quantity", quantity)
                put("paidAmount", paidAmount.coerceIn(0.0, total))
                put("total", total)
                put("entryDateMillis", System.currentTimeMillis())
            }
            val action = SellerPendingAction(
                id = "act-${System.currentTimeMillis()}",
                actionType = "purchase",
                payloadJson = payload.toString(),
                summary = "مشتريات فرع: ${itemName.trim()} × ${formatSellerQty(quantity)} (${formatSellerMoney(total)})",
                createdAtIso = nowIsoShort()
            )
            enqueueAndSyncAction(action)
            onDone()
        }
    }

    fun submitSafeEntryToMaster(
        entryKind: String, // income | expense
        title: String,
        amount: Double,
        notes: String,
        onDone: () -> Unit
    ) {
        scope.launch {
            val payload = JSONObject().apply {
                put("entryKind", entryKind)
                put("title", title.trim())
                put("amount", amount.coerceAtLeast(0.0))
                put("notes", notes.trim())
                put("entryDateMillis", System.currentTimeMillis())
            }
            val kindLabel = if (entryKind == "income") "تحصيل خزنة" else "مصروف فرع"
            val action = SellerPendingAction(
                id = "act-${System.currentTimeMillis()}",
                actionType = "safe",
                payloadJson = payload.toString(),
                summary = "$kindLabel: ${title.trim()} (${formatSellerMoney(amount)})",
                createdAtIso = nowIsoShort()
            )
            enqueueAndSyncAction(action)
            onDone()
        }
    }

    fun sendIntercomMessageToMaster(message: String, onDone: () -> Unit) {
        scope.launch {
            val clean = message.trim()
            if (clean.isBlank()) return@launch
            val payload = JSONObject().apply {
                put("message", clean)
                put("sentAtMillis", System.currentTimeMillis())
            }
            val action = SellerPendingAction(
                id = "act-${System.currentTimeMillis()}",
                actionType = "message",
                payloadJson = payload.toString(),
                summary = "رسالة لاسلكي للماستر: $clean",
                createdAtIso = nowIsoShort()
            )
            enqueueAndSyncAction(action)
            onDone()
        }
    }

    private suspend fun enqueueAndSyncAction(action: SellerPendingAction) {
        val current = outbox.value.toMutableList()
        current.add(0, action)
        prefs.saveOutbox(current)
        flushPendingOutboxInternal(silent = false)
    }

    fun flushPendingOutboxNow() {
        scope.launch {
            flushPendingOutboxInternal(silent = false)
        }
    }

    private suspend fun flushPendingOutboxInternal(silent: Boolean) {
        val cfg = sessionConfig.value
        if (cfg.masterHost.isBlank() || cfg.activationSerial.isBlank()) {
            if (!silent) _toastEvents.tryEmit("حُفظت العملية محلياً بانتظار الاتصال بالماستر" to false)
            return
        }
        val current = outbox.value.toMutableList()
        val pending = current.filter { !it.synced }
        if (pending.isEmpty()) {
            if (!silent) _toastEvents.tryEmit("كافة العمليات متزامنة بالفعل مع التطبيق الرئيسي" to false)
            return
        }

        var syncedCount = 0
        val updated = current.toMutableList()
        for (item in pending) {
            val res = SellerBridgeClient.pushActionToMaster(
                host = cfg.masterHost,
                port = cfg.masterPort,
                serial = cfg.activationSerial,
                sellerId = cfg.sellerId,
                sellerName = cfg.sellerName,
                action = item
            )
            if (res.isSuccess) {
                syncedCount++
                val idx = updated.indexOfFirst { it.id == item.id }
                if (idx >= 0) updated[idx] = item.copy(synced = true)
                prefs.appendSyncLog("sent", item.actionType, item.summary)
            } else {
                _isConnectedToMaster.value = false
                break
            }
        }
        prefs.saveOutbox(updated)
        if (syncedCount > 0) {
            _isConnectedToMaster.value = true
            if (!silent) {
                _toastEvents.tryEmit("تم إرسال ومزامنة $syncedCount عملية إلى التطبيق الرئيسي بنجاح" to false)
            }
            pullSnapshotInternal(silent = true)
        } else if (!silent) {
            _toastEvents.tryEmit("حُفظت العملية محلياً وستُرسل تلقائياً فور اتصال الماستر" to false)
        }
    }

    fun disconnectPairing() {
        scope.launch {
            prefs.clearPairing()
            _isConnectedToMaster.value = false
            _toastEvents.tryEmit("تم فصل الربط — يمكنك إعادة الربط بالسريل" to false)
        }
    }
}
