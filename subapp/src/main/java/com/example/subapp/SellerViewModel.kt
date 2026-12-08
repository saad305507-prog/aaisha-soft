package com.example.subapp

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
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

    val suppliers: StateFlow<List<SellerSupplier>> = prefs.suppliers
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    val outbox: StateFlow<List<SellerPendingAction>> = prefs.outbox
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    val syncLogs: StateFlow<List<SellerSyncLogEntry>> = prefs.syncLogs
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _isConnectedToMaster = MutableStateFlow(false)
    val isConnectedToMaster: StateFlow<Boolean> = _isConnectedToMaster.asStateFlow()

    private val _statusBanner = MutableStateFlow("جاهز للربط بالواي فاي مع التطبيق الرئيسي")
    val statusBanner: StateFlow<String> = _statusBanner.asStateFlow()

    private val _toastEvents = MutableSharedFlow<Pair<String, Boolean>>(extraBufferCapacity = 16)
    val toastEvents: SharedFlow<Pair<String, Boolean>> = _toastEvents.asSharedFlow()

    private val _speakEvents = MutableSharedFlow<Pair<String, Int>>(extraBufferCapacity = 8)
    val speakEvents: SharedFlow<Pair<String, Int>> = _speakEvents.asSharedFlow()

    private val _pendingNotificationPrompt = MutableStateFlow<SellerNotificationPrompt?>(null)
    val pendingNotificationPrompt: StateFlow<SellerNotificationPrompt?> = _pendingNotificationPrompt.asStateFlow()

    private val _closeAppEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val closeAppEvents: SharedFlow<Unit> = _closeAppEvents.asSharedFlow()

    private val _localWifiIp = MutableStateFlow("")
    val localWifiIp: StateFlow<String> = _localWifiIp.asStateFlow()

    private var awaitingPostInstallClose = false

    init {
        refreshLocalWifiIp()
        startLiveSyncLoop()
    }

    fun refreshLocalWifiIp() {
        scope.launch {
            _localWifiIp.value = kotlinx.coroutines.withContext(Dispatchers.IO) {
                SellerBridgeClient.getLocalWifiIp()
            }
        }
    }

    fun loginSeller(usernameInput: String, passwordInput: String) {
        scope.launch {
            val cleanUser = usernameInput.trim()
            val cleanPass = passwordInput.trim()
            if (cleanUser.isEmpty()) {
                _toastEvents.tryEmit("يرجى إدخال اسم البائع أو اسم المستخدم" to true)
                return@launch
            }
            if (cleanPass.length < 3) {
                _toastEvents.tryEmit("يرجى إدخال كلمة المرور أو رمز الدخول (3 أحرف على الأقل)" to true)
                return@launch
            }

            val cur = sessionConfig.value
            val savedPass = cur.loginPassword.trim()
            val isAuthorized = savedPass.isEmpty() || cleanPass == savedPass

            if (!isAuthorized) {
                _toastEvents.tryEmit("كلمة المرور غير صحيحة" to true)
                return@launch
            }

            val updated = cur.copy(
                isLoggedIn = true,
                loginUsername = cleanUser,
                loginPassword = savedPass.ifEmpty { cleanPass },
                sellerName = cleanUser
            )
            prefs.saveSessionConfig(updated)
            _toastEvents.tryEmit("مرحباً بك يا $cleanUser" to false)

            // Silent background Wi-Fi sync if already configured, without ever showing a pairing screen
            if (updated.masterHost.isNotBlank()) {
                pullSnapshotInternal(silent = true)
                flushPendingOutboxInternal(silent = true)
            } else {
                val found = SellerBridgeClient.discoverMasterOnLan(updated.activationSerial, allowAnySerialPing = true)
                if (found != null) {
                    prefs.saveSessionConfig(updated.copy(masterHost = found.host, masterPort = found.port, isPaired = true))
                    pullSnapshotInternal(silent = true)
                }
            }
        }
    }

    fun logoutSeller() {
        scope.launch {
            prefs.setLoggedIn(false)
            _toastEvents.tryEmit("تم تسجيل الخروج بنجاح" to false)
        }
    }

    fun fastDiscoverWifiIp(
        onFound: (host: String, port: Int, companyName: String) -> Unit
    ) {
        scope.launch {
            _isBusy.value = true
            refreshLocalWifiIp()
            try {
                _statusBanner.value = "جاري فحص شبكة الواي فاي للعثور على IP الماستر..."
                val found = SellerBridgeClient.discoverMasterOnLan(
                    serial = sessionConfig.value.activationSerial,
                    allowAnySerialPing = true
                )
                if (found != null) {
                    onFound(found.host, found.port, found.companyName)
                    _statusBanner.value = "تم العثور على الماستر (${found.host}:${found.port})"
                    _toastEvents.tryEmit("تم اكتشاف عنوان IP الماستر عبر الواي فاي: ${found.host}" to false)
                } else {
                    _toastEvents.tryEmit("لم يتم العثور على الماستر على شبكة الواي فاي الحالية" to true)
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    private fun startLiveSyncLoop() {
        scope.launch {
            while (true) {
                delay(4500L)
                val cfg = sessionConfig.value
                if (cfg.isPaired && cfg.masterHost.isNotBlank()) {
                    pullSnapshotInternal(silent = true)
                    flushPendingOutboxInternal(silent = true)
                }
            }
        }
    }

    fun discoverAndPair(
        hostInput: String,
        portInput: String,
        sellerNameInput: String,
        sellerPhoneInput: String
    ) {
        scope.launch {
            val cleanSellerName = sellerNameInput.trim().ifBlank { "بائع الفرع" }
            val cleanSellerPhone = sellerPhoneInput.trim()
            val port = portInput.trim().toIntOrNull() ?: SellerConstants.DEFAULT_PORT

            _isBusy.value = true
            try {
                var targetHost = hostInput.trim()
                var targetPort = port
                if (targetHost.isBlank()) {
                    _statusBanner.value = "جاري البحث السريع عبر الواي فاي عن التطبيق الرئيسي..."
                    val discovered = SellerBridgeClient.discoverMasterOnLan(
                        serial = sessionConfig.value.activationSerial,
                        allowAnySerialPing = true
                    )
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
                    serial = sessionConfig.value.activationSerial,
                    sellerId = existingSellerId,
                    sellerName = cleanSellerName,
                    sellerPhone = cleanSellerPhone
                ).onSuccess { snap ->
                    val nextConfig = sessionConfig.value.copy(
                        isPaired = true,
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
                        updateVersionCode = snap.updateVersionCode,
                        updateVersionName = snap.updateVersionName,
                        updateNotes = snap.updateNotes,
                        permissions = snap.permissions
                    )
                    prefs.saveSessionConfig(nextConfig)
                    prefs.saveCatalog(snap.products, snap.customers, snap.suppliers)
                    prefs.appendSyncLog("received", "الربط", "تم الربط بالواي فاي مع ${snap.companyName} ($targetHost:$targetPort)")
                    _isConnectedToMaster.value = true
                    _statusBanner.value = "متصل بالماستر (${snap.companyName}) • ${snap.assignedWarehouse}"
                    _toastEvents.tryEmit("تم ربط البائع بالتطبيق الرئيسي عبر الواي فاي بنجاح" to false)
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
                        isPaired = brokerHost.isNotBlank() || serial.isNotBlank(),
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
        if (cfg.masterHost.isBlank()) return
        SellerBridgeClient.pullFromMaster(
            host = cfg.masterHost,
            port = cfg.masterPort,
            serial = cfg.activationSerial,
            sellerId = cfg.sellerId
        ).onSuccess { snap ->
            val prevAlertSeq = cfg.lastAlertSeq
            val shouldNotifyUpdate = snap.permissions.allowUpdates &&
                snap.updateVersionCode > BuildConfig.VERSION_CODE &&
                snap.updateVersionCode > cfg.lastNotifiedUpdateCode
            val updatedNotifiedCode = if (shouldNotifyUpdate) snap.updateVersionCode else cfg.lastNotifiedUpdateCode

            prefs.saveSessionConfig(
                cfg.copy(
                    companyName = snap.companyName,
                    companyPhone = snap.companyPhone,
                    assignedWarehouse = snap.assignedWarehouse,
                    deviceStatus = snap.deviceStatus,
                    permissions = snap.permissions,
                    lastAlertSeq = snap.alertSeq,
                    lastAlertMessage = snap.alertMessage,
                    updateVersionCode = snap.updateVersionCode,
                    updateVersionName = snap.updateVersionName,
                    updateNotes = snap.updateNotes,
                    lastNotifiedUpdateCode = updatedNotifiedCode
                )
            )
            prefs.saveCatalog(snap.products, snap.customers, snap.suppliers)
            _isConnectedToMaster.value = true
            _statusBanner.value = "متصل بالماستر (${snap.companyName}) • آخر تحديث ${nowIsoShort()}"

            if (shouldNotifyUpdate) {
                SellerUpdateNotifier.showUpdateAvailableNotification(
                    context = app,
                    versionCode = snap.updateVersionCode,
                    versionName = snap.updateVersionName,
                    notes = snap.updateNotes
                )
                prefs.appendSyncLog(
                    "received",
                    "تحديث التطبيق",
                    "يتوفر تحديث جديد (${snap.updateVersionName}): ${snap.updateNotes}"
                )
            }

            if (snap.alertSeq > prevAlertSeq && snap.alertMessage.isNotBlank()) {
                prefs.appendSyncLog("received", "نداء صوتي", snap.alertMessage)
                SellerUpdateNotifier.showMasterAlertNotification(app, snap.alertMessage)
                val repeatCount = if (snap.permissions.voiceRepeat3xEnabled) 3 else 1
                _speakEvents.tryEmit(snap.alertMessage to repeatCount)
                _toastEvents.tryEmit("تنبيه من الماستر: ${snap.alertMessage}" to false)
            } else if (!silent) {
                prefs.appendSyncLog(
                    "received",
                    "البيانات",
                    "تم استقبال ${snap.products.size} صنف و${snap.customers.size} عميل و${snap.suppliers.size} مورد"
                )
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
        if (cfg.masterHost.isBlank()) {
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

    fun handleNotificationIntent(intent: Intent?) {
        if (intent == null) return
        val shouldOpen = intent.getBooleanExtra(SellerUpdateNotifier.EXTRA_OPEN_NOTIF_OPTIONS, false)
        if (!shouldOpen) return
        val type = intent.getStringExtra(SellerUpdateNotifier.EXTRA_NOTIF_TYPE).orEmpty().ifBlank { "update" }
        val title = intent.getStringExtra(SellerUpdateNotifier.EXTRA_NOTIF_TITLE).orEmpty()
            .ifBlank { "خيارات الإشعار وتحديث التطبيق الفرعي" }
        val detail = intent.getStringExtra(SellerUpdateNotifier.EXTRA_NOTIF_DETAIL).orEmpty()
            .ifBlank { sessionConfig.value.lastAlertMessage.ifBlank { "يمكنك تثبيت حزمة التحديث أو إغلاق التطبيق بعد التثبيت." } }
        val versionName = intent.getStringExtra(SellerUpdateNotifier.EXTRA_VERSION_NAME).orEmpty()
        val suggestClose = intent.getBooleanExtra(SellerUpdateNotifier.EXTRA_SUGGEST_CLOSE_APP, false)

        _pendingNotificationPrompt.value = SellerNotificationPrompt(
            type = type,
            title = title,
            detail = detail,
            versionName = versionName,
            suggestCloseApp = suggestClose
        )
        intent.removeExtra(SellerUpdateNotifier.EXTRA_OPEN_NOTIF_OPTIONS)
    }

    fun openNotificationOptionsDialog(
        type: String = "update",
        suggestCloseApp: Boolean = false
    ) {
        val cfg = sessionConfig.value
        val detail = when {
            suggestCloseApp -> "بعد تثبيت حزمة التحديث (.apk)، يُنصح بإغلاق التطبيق بالكامل لإتمام التحديث الكامل الصحيح."
            cfg.updateNotes.isNotBlank() -> cfg.updateNotes
            cfg.lastAlertMessage.isNotBlank() -> cfg.lastAlertMessage
            else -> "يمكنك تنزيل وتثبيت حزمة التحديث (.apk) من الماستر أو من الملفات، ثم إغلاق التطبيق لإتمام التحديث."
        }
        _pendingNotificationPrompt.value = SellerNotificationPrompt(
            type = type,
            title = if (suggestCloseApp) "إتمام التحديث الكامل الصحيح" else "خيارات الإشعار والتحديث (.apk)",
            detail = detail,
            versionName = cfg.updateVersionName,
            suggestCloseApp = suggestCloseApp
        )
    }

    fun dismissNotificationPrompt() {
        _pendingNotificationPrompt.value = null
    }

    fun onResumeAfterExternalAction() {
        if (awaitingPostInstallClose) {
            awaitingPostInstallClose = false
            openNotificationOptionsDialog(type = "post_install", suggestCloseApp = true)
        }
    }

    fun downloadAndInstallUpdate(context: Context, promptCloseAfter: Boolean = true) {
        scope.launch {
            val cfg = sessionConfig.value
            if (cfg.masterHost.isBlank()) {
                _toastEvents.tryEmit("يرجى الربط مع التطبيق الرئيسي أولاً أو اختيار ملف .apk من الجهاز" to true)
                return@launch
            }
            _isBusy.value = true
            try {
                val destFile = SellerUpdateNotifier.getUpdateCacheFile(
                    context = context,
                    fileName = "aaisha_seller_v${cfg.updateVersionCode}.apk"
                )
                SellerBridgeClient.downloadUpdateApk(
                    host = cfg.masterHost,
                    port = cfg.masterPort,
                    destFile = destFile
                ).onSuccess { apkFile ->
                    prefs.saveSessionConfig(cfg.copy(downloadedUpdateApkPath = apkFile.absolutePath))
                    prefs.appendSyncLog(
                        "received",
                        "تحديث التطبيق",
                        "تم تنزيل حزمة التحديث (${cfg.updateVersionName}) وجاري التثبيت"
                    )
                    launchDownloadedApkInstaller(context, apkFile, cfg.updateVersionName, promptCloseAfter)
                }.onFailure { err ->
                    _toastEvents.tryEmit((err.localizedMessage ?: "تعذر تحميل حزمة التحديث") to true)
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun installPickedApkUri(context: Context, uri: Uri, promptCloseAfter: Boolean = true) {
        scope.launch {
            val cached = SellerUpdateNotifier.copyPickedApkToCache(context, uri)
            if (cached == null) {
                _toastEvents.tryEmit("تعذر قراءة ملف حزمة التحديث (.apk) المختار" to true)
                return@launch
            }
            val cfg = sessionConfig.value
            prefs.saveSessionConfig(cfg.copy(downloadedUpdateApkPath = cached.absolutePath))
            prefs.appendSyncLog("sent", "تحديث التطبيق", "بدء تثبيت حزمة التحديث المختارة يدوياً")
            launchDownloadedApkInstaller(context, cached, cfg.updateVersionName, promptCloseAfter)
        }
    }

    private fun launchDownloadedApkInstaller(
        context: Context,
        apkFile: java.io.File,
        versionName: String,
        promptCloseAfter: Boolean
    ) {
        when (val outcome = SellerUpdateNotifier.launchApkInstaller(context, apkFile)) {
            is ApkInstallOutcome.LaunchedInstaller -> {
                if (promptCloseAfter) {
                    awaitingPostInstallClose = true
                    SellerUpdateNotifier.showPostInstallClosePromptNotification(context, versionName)
                }
                _pendingNotificationPrompt.value = null
                _toastEvents.tryEmit("تم فتح مثبّت حزمة التحديث — بعد التثبيت اضغط الإشعار لإغلاق التطبيق بالكامل" to false)
            }
            is ApkInstallOutcome.NeedInstallUnknownSourcesPermission -> {
                _toastEvents.tryEmit("يرجى السماح بتثبيت التطبيقات من هذا المصدر ثم إعادة الضغط على تثبيت التحديث" to true)
                runCatching { context.startActivity(outcome.settingsIntent) }
            }
            is ApkInstallOutcome.Failed -> {
                _toastEvents.tryEmit(outcome.reason to true)
            }
        }
    }

    fun requestCloseApp() {
        _pendingNotificationPrompt.value = null
        _closeAppEvents.tryEmit(Unit)
    }

    fun disconnectPairing() {
        scope.launch {
            prefs.clearPairing()
            _isConnectedToMaster.value = false
            _toastEvents.tryEmit("تم فصل الربط — يمكنك إعادة الربط عبر الواي فاي من الإعدادات" to false)
        }
    }
}
