package com.example.ui

import android.content.Context
import android.os.Build
import android.os.Debug
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AaishaAiResult
import com.example.ai.AaishaGeminiAssistant
import com.example.ai.AaishaVoiceDecision
import com.example.data.local.AppUiAppearance
import com.example.data.local.AppUiPreferences
import com.example.data.local.CompanyProfileSettings
import com.example.data.local.DeveloperFirewallConfig
import com.example.data.local.DeveloperUpdatePolicy
import com.example.data.local.HomeCardThemeConfig
import com.example.data.local.InstallmentPolicySettings
import com.example.data.local.InvestmentInputsState
import com.example.data.local.LicensePreferences
import com.example.data.local.LicenseTrialState
import com.example.data.local.LoginBannerConfig
import com.example.data.local.PrinterConfigSettings
import com.example.data.local.ScheduledAudioConfig
import com.example.data.local.SubAppPackageExporter
import com.example.data.local.SubAppSellerAccount
import com.example.data.local.SubAppSettings
import com.example.data.local.SubAppSyncLog
import com.example.data.local.TerminalLockConfig
import com.example.data.local.TerminalLockPreferences
import com.example.data.local.WebRtcVoiceSettings
import com.example.data.model.AaishaAdminUser
import com.example.data.model.AaishaCategory
import com.example.data.model.AaishaCloudBackup
import com.example.data.model.AaishaConstants
import com.example.data.model.AaishaCustomer
import com.example.data.model.AaishaEmployee
import com.example.data.model.AaishaExpense
import com.example.data.model.AaishaFinanceEntry
import com.example.data.model.AaishaInstallmentContract
import com.example.data.model.AaishaProduct
import com.example.data.model.AaishaReturnRecord
import com.example.data.model.AaishaSaleTransaction
import com.example.data.model.AaishaSupplier
import com.example.data.model.PosCartItem
import com.example.data.model.PurchaseLineItem
import com.example.data.model.TrialAllowedSystem
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.remote.AaishaFirestoreRepository
import com.example.data.remote.AaishaMasterSyncBridge
import com.example.data.remote.MasterBridgeSnapshot
import com.example.ui.components.AaishaStockAlertNotifier
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

data class PosDraftState(
    val cartQuantities: Map<String, Double> = emptyMap(),
    val cartUnitPrices: Map<String, Double> = emptyMap(),
    val cartItemDiscounts: Map<String, Double> = emptyMap(),
    val cartPriceTierLabels: Map<String, String> = emptyMap(),
    val selectedCustomerName: String = "نقدي",
    val selectedPricingTier: String = AaishaConstants.PRICING_TYPES.first(),
    val selectedPaymentType: String = AaishaConstants.SALE_PAYMENT_TYPES.first(),
    val selectedInvoiceType: String = AaishaConstants.INVOICE_TYPES.first(),
    val deliveryCollectionVault: String = AaishaConstants.VAULT_CASH,
    val deliveryPhone: String = "",
    val deliveryAddress: String = "",
    val deliveryFeeText: String = "0",
    val discountText: String = "0",
    val paidText: String = "",
    val paidManuallyEdited: Boolean = false,
    val invoiceDateMillis: Long = System.currentTimeMillis()
)

class MainViewModel(
    private val appContext: Context,
    private val repository: AaishaFirestoreRepository,
    private val lockPreferences: TerminalLockPreferences,
    private val licensePreferences: LicensePreferences,
    private val uiPreferences: AppUiPreferences,
    val currentUserId: String,
    val userEmail: String,
    val userDisplayName: String
) : ViewModel() {

    private val geminiAssistant by lazy { AaishaGeminiAssistant() }

    private val _isTerminalUnlocked = MutableStateFlow(false)
    val isTerminalUnlocked: StateFlow<Boolean> = _isTerminalUnlocked.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _restrictionAlertMessage = MutableStateFlow<String?>(null)
    val restrictionAlertMessage: StateFlow<String?> = _restrictionAlertMessage.asStateFlow()

    private val _toastEvents = MutableSharedFlow<Pair<String, Boolean>>(extraBufferCapacity = 8)
    val toastEvents: SharedFlow<Pair<String, Boolean>> = _toastEvents.asSharedFlow()

    val lockConfig: StateFlow<TerminalLockConfig> = lockPreferences.lockConfig
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = TerminalLockConfig()
        )

    val licenseState: StateFlow<LicenseTrialState> = licensePreferences.licenseState
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = LicenseTrialState()
        )

    val appearance: StateFlow<AppUiAppearance> = uiPreferences.appearance
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = AppUiAppearance()
        )

    val loginBanner: StateFlow<LoginBannerConfig> = uiPreferences.loginBanner
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = LoginBannerConfig()
        )

    val installmentPolicy: StateFlow<InstallmentPolicySettings> = uiPreferences.installmentPolicy
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = InstallmentPolicySettings()
        )

    val investmentInputs: StateFlow<InvestmentInputsState> = uiPreferences.investmentInputs
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = InvestmentInputsState()
        )

    val firewallConfig: StateFlow<DeveloperFirewallConfig> = uiPreferences.firewallConfig
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = DeveloperFirewallConfig()
        )

    val companyProfile: StateFlow<CompanyProfileSettings> = uiPreferences.companyProfile
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = CompanyProfileSettings()
        )

    val subAppSettings: StateFlow<SubAppSettings> = uiPreferences.subAppSettings
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = SubAppSettings()
        )

    val subAppSellers: StateFlow<List<SubAppSellerAccount>> = uiPreferences.subAppSellers
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val subAppSyncLogs: StateFlow<List<SubAppSyncLog>> = uiPreferences.subAppSyncLogs
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val hideBarcodesInInventory: StateFlow<Boolean> = uiPreferences.hideBarcodesInInventory
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = false
        )

    val hasSeenOnboardingTour: StateFlow<Boolean?> = uiPreferences.hasSeenOnboardingTour
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = null
        )

    val printerConfig: StateFlow<PrinterConfigSettings> = uiPreferences.printerConfig
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = PrinterConfigSettings()
        )

    val webRtcVoiceConfig: StateFlow<WebRtcVoiceSettings> = uiPreferences.webRtcVoiceConfig
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = WebRtcVoiceSettings()
        )

    val homeCardTheme: StateFlow<HomeCardThemeConfig> = uiPreferences.homeCardTheme
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = HomeCardThemeConfig()
        )

    val scheduledAudioConfig: StateFlow<ScheduledAudioConfig> = uiPreferences.scheduledAudioConfig
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = ScheduledAudioConfig()
        )

    val customOriginCountries: StateFlow<List<String>> = uiPreferences.customOriginCountries
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val developerUpdatePolicy: StateFlow<DeveloperUpdatePolicy> = uiPreferences.developerUpdatePolicy
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = DeveloperUpdatePolicy()
        )

    private val _posDraft = MutableStateFlow(PosDraftState())
    val posDraft: StateFlow<PosDraftState> = _posDraft.asStateFlow()

    private val _lowStockBannerDismissed = MutableStateFlow(false)
    val lowStockBannerDismissed: StateFlow<Boolean> = _lowStockBannerDismissed.asStateFlow()

    private val _loudRepeatedAlert = MutableStateFlow("")
    val loudRepeatedAlert: StateFlow<String> = _loudRepeatedAlert.asStateFlow()

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).toUiStateFlow("userProfile")

    val productsState: StateFlow<UiState<List<AaishaProduct>>> =
        repository.observeProducts(currentUserId).toUiStateFlow("products")

    val lowStockProducts: StateFlow<List<AaishaProduct>> = productsState
        .map { ui ->
            val list = (ui as? UiState.Success)?.data ?: emptyList()
            list.filter { it.quantity <= it.minQuantity }
                .sortedBy { it.quantity }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val categoriesState: StateFlow<UiState<List<AaishaCategory>>> =
        repository.observeCategories(currentUserId).toUiStateFlow("categories")

    val customersState: StateFlow<UiState<List<AaishaCustomer>>> =
        repository.observeCustomers(currentUserId).toUiStateFlow("customers")

    val suppliersState: StateFlow<UiState<List<AaishaSupplier>>> =
        repository.observeSuppliers(currentUserId).toUiStateFlow("suppliers")

    val financeState: StateFlow<UiState<List<AaishaFinanceEntry>>> =
        repository.observeFinanceEntries(currentUserId).toUiStateFlow("finance")

    val salesState: StateFlow<UiState<List<AaishaSaleTransaction>>> =
        repository.observeSales(currentUserId).toUiStateFlow("sales")

    val cloudBackupsState: StateFlow<UiState<List<AaishaCloudBackup>>> =
        repository.observeCloudBackups(currentUserId).toUiStateFlow("cloudBackups")

    val employeesState: StateFlow<UiState<List<AaishaEmployee>>> =
        repository.observeEmployees(currentUserId).toUiStateFlow("employees")

    val installmentsState: StateFlow<UiState<List<AaishaInstallmentContract>>> =
        repository.observeInstallments(currentUserId).toUiStateFlow("installments")

    val returnsState: StateFlow<UiState<List<AaishaReturnRecord>>> =
        repository.observeReturns(currentUserId).toUiStateFlow("returns")

    val expensesState: StateFlow<UiState<List<AaishaExpense>>> =
        repository.observeExpenses(currentUserId).toUiStateFlow("expenses")

    val adminUsersState: StateFlow<UiState<List<AaishaAdminUser>>> =
        repository.observeAdminUsers(currentUserId).toUiStateFlow("adminUsers")

    val activeOperatorId: StateFlow<String> = uiPreferences.activeOperatorId
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = ""
        )

    val activeOperator: StateFlow<AaishaAdminUser?> =
        combine(adminUsersState, activeOperatorId) { adminsUi, opId ->
            val list = (adminsUi as? UiState.Success)?.data ?: emptyList()
            if (opId.isBlank()) null else list.firstOrNull { it.id == opId && it.isActive }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = null
        )

    private val _masterBridgeEndpoint = MutableStateFlow("جاري تجهيز سيرفر الربط...")
    val masterBridgeEndpoint: StateFlow<String> = _masterBridgeEndpoint.asStateFlow()

    private val bridgeAlertSeq = AtomicLong(0L)

    private val masterSyncBridge = AaishaMasterSyncBridge(
        apkInputStreamProvider = {
            runCatching { appContext.assets.open("subapp/aaisha_seller_subapp.apk") }.getOrNull()
        },
        onSellerPaired = { sellerId, sellerName, phone ->
            handleSellerPairedFromBridge(sellerId, sellerName, phone)
        },
        onIncomingAction = { sellerId, sellerName, actionType, payload ->
            handleIncomingSellerAction(sellerId, sellerName, actionType, payload)
        }
    )

    init {
        viewModelScope.launch {
            repository.ensureUserWorkspaceSeeded(
                displayName = userDisplayName,
                email = userEmail
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            _masterBridgeEndpoint.value = masterSyncBridge.start()
        }
        viewModelScope.launch {
            combine(
                combine(subAppSettings, subAppSellers, companyProfile) { s, sel, prof -> Triple(s, sel, prof) },
                productsState,
                customersState,
                suppliersState
            ) { triple, prodsUi, custsUi, suppsUi ->
                MasterBridgeSnapshot(
                    settings = triple.first,
                    sellers = triple.second,
                    products = (prodsUi as? UiState.Success)?.data ?: emptyList(),
                    customers = (custsUi as? UiState.Success)?.data ?: emptyList(),
                    suppliers = (suppsUi as? UiState.Success)?.data ?: emptyList(),
                    companyProfile = triple.third,
                    alertSeq = bridgeAlertSeq.get(),
                    alertMessage = triple.first.lastAlertMessage
                )
            }.collect { snapshot ->
                masterSyncBridge.updateSnapshot(snapshot)
            }
        }
    }

    override fun onCleared() {
        masterSyncBridge.stop()
        super.onCleared()
    }

    fun restartMasterSyncBridge() {
        viewModelScope.launch(Dispatchers.IO) {
            masterSyncBridge.stop()
            _masterBridgeEndpoint.value = masterSyncBridge.start()
        }
    }

    private fun pushSnapshotNow(alertMsgOverride: String? = null) {
        val currentSettings = subAppSettings.value
        masterSyncBridge.updateSnapshot(
            MasterBridgeSnapshot(
                settings = currentSettings,
                sellers = subAppSellers.value,
                products = (productsState.value as? UiState.Success)?.data ?: emptyList(),
                customers = (customersState.value as? UiState.Success)?.data ?: emptyList(),
                suppliers = (suppliersState.value as? UiState.Success)?.data ?: emptyList(),
                companyProfile = companyProfile.value,
                alertSeq = bridgeAlertSeq.get(),
                alertMessage = alertMsgOverride ?: currentSettings.lastAlertMessage
            )
        )
    }

    private suspend fun handleSellerPairedFromBridge(sellerId: String, sellerName: String, phone: String) {
        val cleanName = sanitizeInput(sellerName).trim().ifBlank { "بائع الفرع" }
        val cleanPhone = sanitizeInput(phone).trim()
        val currentList = subAppSellers.value.toMutableList()
        val idx = currentList.indexOfFirst { it.id == sellerId || it.sellerName == cleanName }
        if (idx >= 0) {
            currentList[idx] = currentList[idx].copy(
                sellerName = cleanName,
                phone = cleanPhone.ifBlank { currentList[idx].phone },
                deviceStatus = currentList[idx].deviceStatus.ifBlank { "active" }
            )
        } else {
            currentList.add(
                0,
                SubAppSellerAccount(
                    id = sellerId,
                    sellerName = cleanName,
                    phone = cleanPhone
                )
            )
        }
        uiPreferences.saveSubAppSellers(currentList)
        val curSettings = subAppSettings.value
        if (!curSettings.autoLinked) {
            uiPreferences.saveSubAppSettings(curSettings.copy(autoLinked = true))
        }
        pushSnapshotNow()
        uiPreferences.appendSubAppSyncLog(
            direction = "received",
            dataScope = "الربط",
            detail = "تم ربط جهاز البائع ($cleanName) بالسريل بنجاح"
        )
        AaishaStockAlertNotifier.notifySubAppOperation(
            context = appContext,
            actionType = "pair",
            title = "ربط بائع فرعي جديد",
            detail = "تم ربط جهاز البائع ($cleanName) بالتطبيق الرئيسي بنجاح.",
            refId = sellerId,
            targetScreen = "sub_app"
        )
        _toastEvents.tryEmit("تم ربط البائع ($cleanName) بالتطبيق الرئيسي" to false)
    }

    private suspend fun handleIncomingSellerAction(
        sellerId: String,
        sellerName: String,
        actionType: String,
        payload: JSONObject
    ): String {
        val cleanSeller = sanitizeInput(sellerName).trim().ifBlank { "بائع الفرع" }
        return when (actionType) {
            "sale" -> {
                val catalog = (productsState.value as? UiState.Success)?.data ?: emptyList()
                val customers = (customersState.value as? UiState.Success)?.data ?: emptyList()
                val itemsArr = payload.optJSONArray("items") ?: org.json.JSONArray()
                val cartItems = mutableListOf<PosCartItem>()
                for (i in 0 until itemsArr.length()) {
                    val o = itemsArr.optJSONObject(i) ?: continue
                    val pid = o.optString("productId")
                    val pname = o.optString("productName")
                    val qty = o.optDouble("quantity", 1.0).coerceAtLeast(0.01)
                    val unitPrice = o.optDouble("unitPrice", 0.0).coerceAtLeast(0.0)
                    val matched = catalog.firstOrNull { it.id == pid }
                        ?: catalog.firstOrNull { it.name.equals(pname, ignoreCase = true) }
                    if (matched != null) {
                        cartItems.add(
                            PosCartItem(
                                product = matched,
                                quantity = qty,
                                unitPrice = if (unitPrice > 0.0) unitPrice else matched.sellPrice
                            )
                        )
                    }
                }
                if (cartItems.isEmpty()) {
                    throw IllegalStateException("لم يتم العثور على الأصناف المطلوبة في مخزن الماستر")
                }
                val savedSale = repository.completePosSale(
                    customerName = sanitizeInput(payload.optString("customerName", "نقدي")),
                    paymentType = payload.optString("paymentType", "كاش"),
                    cartItems = cartItems,
                    discount = payload.optDouble("discount", 0.0),
                    deliveryPhone = sanitizeInput(payload.optString("deliveryPhone", "")),
                    deliveryAddress = sanitizeInput(payload.optString("deliveryAddress", "")),
                    customers = customers,
                    saleDateMillis = payload.optLong("saleDateMillis", System.currentTimeMillis()),
                    paidAmount = payload.optDouble("paidAmount", -1.0),
                    invoiceType = payload.optString("invoiceType", AaishaConstants.INVOICE_TYPES.first())
                ).getOrThrow()
                val detail = "فاتورة بيع من ($cleanSeller) رقم #${savedSale.invoiceNumber} بإجمالي ${savedSale.total}"
                uiPreferences.appendSubAppSyncLog("received", "مبيعات", detail)
                AaishaStockAlertNotifier.notifySubAppOperation(
                    context = appContext,
                    actionType = "sale",
                    title = "فاتورة بيع واردة من ($cleanSeller)",
                    detail = detail,
                    refId = savedSale.invoiceNumber,
                    targetScreen = "pos"
                )
                _toastEvents.tryEmit(detail to false)
                detail
            }

            "purchase", "return" -> {
                val isRet = actionType == "return"
                val catalog = (productsState.value as? UiState.Success)?.data ?: emptyList()
                val suppliers = (suppliersState.value as? UiState.Success)?.data ?: emptyList()
                val itemName = sanitizeInput(payload.optString("itemName")).trim().ifBlank { "صنف فرعي" }
                val supplierName = sanitizeInput(payload.optString("supplierName", if (isRet) "عميل فرعي" else "مورد فرعي"))
                val unitPrice = payload.optDouble("unitPrice", 0.0).coerceAtLeast(0.0)
                val qty = payload.optDouble("quantity", 1.0).coerceAtLeast(0.1)
                val paidAmount = payload.optDouble("paidAmount", -1.0)
                val savedEntry = repository.recordPurchaseOrReturn(
                    isReturn = isRet,
                    partyName = supplierName,
                    items = listOf(PurchaseLineItem(name = itemName, unitPrice = unitPrice, quantity = qty)),
                    notes = if (isRet) "مرتجع وارد من البائع ($cleanSeller)" else "مشتريات واردة من البائع ($cleanSeller)",
                    existingProducts = catalog,
                    invoiceDateMillis = payload.optLong("entryDateMillis", System.currentTimeMillis()),
                    paidAmount = paidAmount,
                    suppliers = suppliers
                ).getOrThrow()
                val scopeLabel = if (isRet) "مرتجع" else "مشتريات"
                val detail = "$scopeLabel من ($cleanSeller): $itemName × $qty (${savedEntry.invoiceNumber})"
                uiPreferences.appendSubAppSyncLog("received", scopeLabel, detail)
                AaishaStockAlertNotifier.notifySubAppOperation(
                    context = appContext,
                    actionType = if (isRet) "return" else "purchase",
                    title = "$scopeLabel وارد من ($cleanSeller)",
                    detail = detail,
                    refId = savedEntry.invoiceNumber,
                    targetScreen = if (isRet) "returns" else "purchases"
                )
                _toastEvents.tryEmit(detail to false)
                detail
            }

            "safe" -> {
                val entryKind = payload.optString("entryKind", "income")
                val title = sanitizeInput(payload.optString("title")).trim().ifBlank { "حركة فرعية" }
                val amount = payload.optDouble("amount", 0.0).coerceAtLeast(0.0)
                val notes = sanitizeInput(payload.optString("notes")).trim()
                if (entryKind == "expense") {
                    repository.addExpense(
                        AaishaExpense(
                            category = "فرعي",
                            title = "مصروف ($cleanSeller): $title",
                            amount = amount,
                            vault = AaishaConstants.VAULT_CASH,
                            notes = notes
                        )
                    ).getOrThrow()
                } else {
                    repository.addFinanceEntry(
                        kind = "income",
                        title = "تحصيل ($cleanSeller): $title",
                        amount = amount,
                        partyName = cleanSeller,
                        notes = notes,
                        vault = AaishaConstants.VAULT_CASH
                    ).getOrThrow()
                }
                val detail = "حركة خزنة من ($cleanSeller): $title ($amount ج.م)"
                uiPreferences.appendSubAppSyncLog("received", "خزنة", detail)
                AaishaStockAlertNotifier.notifySubAppOperation(
                    context = appContext,
                    actionType = "safe",
                    title = "حركة خزنة من ($cleanSeller)",
                    detail = detail,
                    targetScreen = "treasury"
                )
                _toastEvents.tryEmit(detail to false)
                detail
            }

            "message" -> {
                val msg = sanitizeInput(payload.optString("message")).trim().ifBlank { "رسالة من الفرعي" }
                val formatted = "رسالة من البائع ($cleanSeller): $msg"
                _loudRepeatedAlert.value = formatted
                uiPreferences.appendSubAppSyncLog("received", "تقارير", formatted)
                AaishaStockAlertNotifier.notifySubAppOperation(
                    context = appContext,
                    actionType = "message",
                    title = "رسالة لاسلكي من ($cleanSeller)",
                    detail = msg,
                    targetScreen = "sub_app"
                )
                _toastEvents.tryEmit(formatted to false)
                "تم استلام الرسالة في الماستر"
            }

            else -> {
                val detail = "عملية ($actionType) من $cleanSeller"
                uiPreferences.appendSubAppSyncLog("received", "المخزن الفرعي", detail)
                AaishaStockAlertNotifier.notifySubAppOperation(
                    context = appContext,
                    actionType = actionType,
                    title = "عملية فرعية جديدة",
                    detail = detail,
                    targetScreen = "sub_app"
                )
                "تم الاستلام"
            }
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "حدث خطأ في قراءة $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    private fun sanitizeInput(raw: String): String {
        val fw = firewallConfig.value
        if (!fw.firewallEnabled || !fw.sqlXssSanitizeEnabled) return raw
        return raw
            .replace(Regex("<script[^>]*>.*?</script>", RegexOption.IGNORE_CASE), "")
            .replace(Regex("[<>]"), "")
            .replace(Regex("(--|;\\s*DROP\\s+TABLE|;\\s*DELETE\\s+FROM)", RegexOption.IGNORE_CASE), "")
    }

    // ------------------------------------------------------------------------
    // Terminal Lock, Face, Voice, Firewall Brute-Force Guard
    // ------------------------------------------------------------------------

    fun canAccessSettingsNow(): Boolean {
        val op = activeOperator.value ?: return true
        return op.fullControl || op.canAccessSettings
    }

    fun canAccessSuppliersNow(): Boolean {
        val op = activeOperator.value ?: return true
        return op.fullControl || op.canAccessSuppliers
    }

    fun unlockTerminal(operatorId: String? = null) {
        _isTerminalUnlocked.value = true
        viewModelScope.launch {
            if (operatorId != null) {
                uiPreferences.setActiveOperatorId(operatorId)
            }
            uiPreferences.resetFailedLoginAttempts()
        }
    }

    fun lockTerminal() {
        _isTerminalUnlocked.value = false
    }

    fun saveRememberedLogin(remember: Boolean, username: String, password: String) {
        viewModelScope.launch {
            lockPreferences.saveRememberedLogin(remember, sanitizeInput(username), password)
        }
    }

    fun setActiveOperator(operator: AaishaAdminUser?) {
        viewModelScope.launch {
            uiPreferences.setActiveOperatorId(operator?.id ?: "")
            val label = operator?.displayName ?: "المدير العام"
            _toastEvents.tryEmit("تم تفعيل جلسة: $label" to false)
        }
    }

    fun recordFailedLoginAttempt() {
        viewModelScope.launch {
            uiPreferences.recordFailedLoginAttempt(firewallConfig.value)
        }
    }

    fun setLockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            lockPreferences.setLockEnabled(enabled)
            if (!enabled) _isTerminalUnlocked.value = true
            _toastEvents.tryEmit("تم تحديث حالة قفل الشاشة" to false)
        }
    }

    fun updateLockCredentials(
        method: String,
        username: String?,
        password: String?,
        pin: String?,
        pattern: String?,
        voicePhrase: String?
    ) {
        viewModelScope.launch {
            lockPreferences.updateCredentials(
                method = method,
                username = username?.let(::sanitizeInput),
                password = password,
                pin = pin,
                pattern = pattern,
                voicePhrase = voicePhrase?.let(::sanitizeInput)
            )
            _toastEvents.tryEmit("تم حفظ نظام القفل بنجاح" to false)
        }
    }

    fun updateVoiceSettings(voiceMode: String, voicePhrase: String) {
        viewModelScope.launch {
            lockPreferences.updateVoiceSettings(voiceMode, sanitizeInput(voicePhrase))
            _toastEvents.tryEmit("تم تحديث إعدادات البصمة الصوتية" to false)
        }
    }

    fun enrollFacePrint() {
        viewModelScope.launch {
            val stamp = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.forLanguageTag("ar")).format(Date())
            lockPreferences.enrollFacePrint(stamp)
            _toastEvents.tryEmit("تم تسجيل وحفظ بصمة الوجه بنجاح" to false)
        }
    }

    // ------------------------------------------------------------------------
    // Theme Builder, Login Banner & Developer Firewall
    // ------------------------------------------------------------------------

    fun saveAppearance(config: AppUiAppearance) {
        viewModelScope.launch {
            uiPreferences.saveAppearance(config)
            _toastEvents.tryEmit("تم تطبيق وحفظ الثيم على كامل التطبيق" to false)
        }
    }

    fun setAutoListenEnabled(enabled: Boolean) {
        viewModelScope.launch {
            uiPreferences.setAutoListenEnabled(enabled)
        }
    }

    fun saveLoginBanner(config: LoginBannerConfig) {
        viewModelScope.launch {
            uiPreferences.saveLoginBanner(
                config.copy(
                    title = sanitizeInput(config.title),
                    subtitle = sanitizeInput(config.subtitle),
                    address = sanitizeInput(config.address),
                    facebookUrl = sanitizeInput(config.facebookUrl),
                    telegramChannelUrl = sanitizeInput(config.telegramChannelUrl),
                    promoText = sanitizeInput(config.promoText)
                )
            )
            _toastEvents.tryEmit("تم تحديث بيانات الإعلان والتواصل" to false)
        }
    }

    fun saveHomeCardTheme(config: HomeCardThemeConfig) {
        viewModelScope.launch {
            uiPreferences.saveHomeCardTheme(config)
            _toastEvents.tryEmit("تم تحديث ثيم وشكل بطاقات الشاشة الرئيسية" to false)
        }
    }

    fun saveScheduledAudioConfig(config: ScheduledAudioConfig) {
        viewModelScope.launch {
            uiPreferences.saveScheduledAudioConfig(
                config.copy(messageText = sanitizeInput(config.messageText))
            )
            _toastEvents.tryEmit(
                (if (config.enabled) "تم تفعيل الرسالة الصوتية الدورية كل ${config.intervalMinutes} دقيقة"
                else "تم حفظ إعدادات الرسالة الصوتية الدورية") to false
            )
        }
    }

    fun addCustomOriginCountry(country: String) {
        viewModelScope.launch {
            val clean = sanitizeInput(country).trim()
            if (clean.isNotEmpty()) {
                uiPreferences.addCustomOriginCountry(clean)
            }
        }
    }

    fun saveDeveloperUpdatePolicy(policy: DeveloperUpdatePolicy) {
        viewModelScope.launch {
            uiPreferences.saveDeveloperUpdatePolicy(policy)
            _toastEvents.tryEmit("تم حفظ قواعد التحديث والتحقق للمطور" to false)
        }
    }

    fun markUpdateCheckedNow() {
        viewModelScope.launch {
            uiPreferences.saveDeveloperUpdatePolicy(
                developerUpdatePolicy.value.copy(lastCheckedAtMillis = System.currentTimeMillis())
            )
        }
    }

    fun runAppMaintenanceCleanup(context: Context, onResult: (String) -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val (deletedCount, freedBytes) = SubAppPackageExporter.cleanStaleTempFiles(context)
                val freedKb = String.format(Locale.US, "%.1f", freedBytes / 1024.0)
                val report = "تم فحص النظام وتنظيف $deletedCount ملف مؤقت/تالف وتحرير $freedKb كيلوبايت بنجاح ✓"
                _toastEvents.tryEmit(report to false)
                onResult(report)
            } catch (e: Exception) {
                val msg = "تعذر إكمال التنظيف: ${e.localizedMessage ?: "خطأ غير متوقع"}"
                _toastEvents.tryEmit(msg to true)
                onResult(msg)
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun bulkUpdateProducts(
        products: List<AaishaProduct>,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            if (products.isEmpty()) {
                _toastEvents.tryEmit("اختر صنفاً واحداً على الأقل للتحديث" to true)
                return@launch
            }
            _isBusy.value = true
            try {
                repository.bulkUpdateProducts(products)
                    .onSuccess { count ->
                        onComplete()
                        _toastEvents.tryEmit("تم تحديث بيانات $count صنف بنجاح" to false)
                    }
                    .onFailure { err ->
                        _toastEvents.tryEmit((err.localizedMessage ?: "تعذر تحديث بيانات الأصناف") to true)
                    }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun saveCompanyProfile(profile: CompanyProfileSettings) {
        viewModelScope.launch {
            uiPreferences.saveCompanyProfile(
                profile.copy(
                    companyName = sanitizeInput(profile.companyName),
                    address = sanitizeInput(profile.address),
                    phone1 = sanitizeInput(profile.phone1),
                    phone2 = sanitizeInput(profile.phone2),
                    email = sanitizeInput(profile.email),
                    invoiceFooterNotes = sanitizeInput(profile.invoiceFooterNotes),
                    activity = sanitizeInput(profile.activity),
                    commercialRegister = sanitizeInput(profile.commercialRegister),
                    taxCard = sanitizeInput(profile.taxCard)
                )
            )
            _toastEvents.tryEmit("تم حفظ بيانات الشركة وخيارات الطباعة بنجاح" to false)
        }
    }

    fun savePrinterConfig(config: PrinterConfigSettings) {
        viewModelScope.launch {
            uiPreferences.savePrinterConfig(
                config.copy(
                    printerDeviceName = sanitizeInput(config.printerDeviceName),
                    aiStyleName = sanitizeInput(config.aiStyleName)
                )
            )
            _toastEvents.tryEmit("تم حفظ إعدادات الطباعة ونموذج الفاتورة" to false)
        }
    }

    fun resetPrinterConfig() {
        viewModelScope.launch {
            uiPreferences.resetPrinterConfig()
            _toastEvents.tryEmit("تم استعادة إعدادات الطباعة الافتراضية" to false)
        }
    }

    fun saveWebRtcVoiceConfig(config: WebRtcVoiceSettings) {
        viewModelScope.launch {
            uiPreferences.saveWebRtcVoiceConfig(config)
            _toastEvents.tryEmit("تم تحديث إعدادات محرك الصوت الفوري WebRTC" to false)
        }
    }

    fun dismissLowStockBanner() {
        _lowStockBannerDismissed.value = true
    }

    fun updatePosDraft(transform: (PosDraftState) -> PosDraftState) {
        _posDraft.value = transform(_posDraft.value)
    }

    fun clearPosCart() {
        _posDraft.value = PosDraftState()
    }

    fun saveInstallmentPolicy(policy: InstallmentPolicySettings) {
        viewModelScope.launch {
            uiPreferences.saveInstallmentPolicy(policy)
            _toastEvents.tryEmit("تم حفظ إعدادات وضمانات نظام التقسيط" to false)
        }
    }

    fun saveInvestmentExtras(
        baseCapital: Double,
        additionalCapital: Double,
        fixedAssets: Double,
        operatingMonthlyCost: Double,
        withdrawals: Double
    ) {
        viewModelScope.launch {
            licensePreferences.saveInvestedCapital(baseCapital.coerceAtLeast(0.0))
            uiPreferences.saveInvestmentExtras(
                additional = additionalCapital,
                fixedAssets = fixedAssets,
                operatingMonthly = operatingMonthlyCost,
                withdrawals = withdrawals
            )
            _toastEvents.tryEmit("تم حفظ بيانات معادلة الاستثمار الكاملة" to false)
        }
    }

    fun saveFirewallConfig(config: DeveloperFirewallConfig) {
        viewModelScope.launch {
            uiPreferences.saveFirewallConfig(config)
            _toastEvents.tryEmit(
                (if (config.firewallEnabled) "تم تفعيل وحفظ قواعد جدار الحماية السيبراني"
                else "تم إيقاف جدار الحماية مؤقتاً") to false
            )
        }
    }

    fun runSecurityFirewallScan(context: Context) {
        viewModelScope.launch {
            val fw = firewallConfig.value
            val lock = lockConfig.value
            val issues = mutableListOf<String>()
            var score = 100

            if (!fw.firewallEnabled) {
                score -= 40
                issues.add("جدار الحماية العام متوقف")
            }
            if (!fw.sqlXssSanitizeEnabled) {
                score -= 15
                issues.add("مرشح تعقيم المدخلات والحقن معطل")
            }
            if (!fw.bruteForceGuardEnabled) {
                score -= 15
                issues.add("حماية التخمين وإغلاق المحاولات معطلة")
            }
            if (!lock.lockEnabled) {
                score -= 15
                issues.add("قفل المحطة غير مفعل")
            }
            if (fw.rootTamperCheckEnabled) {
                val suPaths = listOf("/system/bin/su", "/system/xbin/su", "/sbin/su")
                val rooted = suPaths.any { File(it).exists() } ||
                    (Build.TAGS?.contains("test-keys") == true)
                if (rooted) {
                    score -= 10
                    issues.add("بيئة جهاز مفتوحة الصلاحيات (Test-Keys/SU)")
                }
                if (Debug.isDebuggerConnected()) {
                    score -= 10
                    issues.add("اتصال مصحح أخطاء (Debugger) نشط")
                }
            }
            if (currentUserId.isBlank()) {
                score -= 20
                issues.add("جلسة Google Auth غير مكتملة")
            }
            val finalScore = score.coerceIn(0, 100)
            val report = if (issues.isEmpty()) {
                "فحص أمني ناجح ($finalScore%): كافة الدروع نشطة، التوثيق السحابي مؤمّن، لا توجد ثغرات أو محاولات اختراق."
            } else {
                "تقييم الحماية ($finalScore%): " + issues.joinToString(" • ")
            }
            uiPreferences.recordSecurityScan(finalScore, report)
            _toastEvents.tryEmit("اكتمل الفحص الأمني — النتيجة $finalScore%" to (finalScore < 70))
        }
    }

    // ------------------------------------------------------------------------
    // Activation, Licensing & 15-Day / 20-Sale Trial Gate
    // ------------------------------------------------------------------------

    fun showRestrictionAlert(message: String) {
        _restrictionAlertMessage.value = message
    }

    fun dismissRestrictionAlert() {
        _restrictionAlertMessage.value = null
    }

    fun canAccessSystem(system: TrialAllowedSystem): Boolean {
        val current = licenseState.value
        val restriction = current.restrictionMessageFor(system)
        if (restriction != null) {
            showRestrictionAlert(restriction)
            return false
        }
        return true
    }

    fun activateWithSerial(serialInput: String, onSuccess: (() -> Unit)? = null) {
        viewModelScope.launch {
            val ok = licensePreferences.activateWithSerial(serialInput)
            if (ok) {
                _restrictionAlertMessage.value = null
                _toastEvents.tryEmit("تم تفعيل البرنامج بنجاح وفتح كافة الصلاحيات" to false)
                onSuccess?.invoke()
            } else {
                val msg = "سريل التفعيل غير صحيح! يرجى التحقق من السريل المكوّن من 11 رقماً."
                _toastEvents.tryEmit(msg to true)
            }
        }
    }

    fun renewLicenseWithSerial(serialInput: String, plan: String, onSuccess: (() -> Unit)? = null) {
        viewModelScope.launch {
            val ok = licensePreferences.renewLicenseWithSerial(serialInput, plan)
            if (ok) {
                _restrictionAlertMessage.value = null
                _toastEvents.tryEmit("تم تجديد الترخيص ($plan) وإعادة تشغيل التطبيق بنجاح" to false)
                onSuccess?.invoke()
            } else {
                val msg = "سريل التجديد غير صحيح! يرجى إدخال السريل الصحيح."
                _toastEvents.tryEmit(msg to true)
            }
        }
    }

    fun startTrialPeriod(onStarted: (() -> Unit)? = null) {
        viewModelScope.launch {
            licensePreferences.startOrResetTrialPeriod()
            _restrictionAlertMessage.value = null
            _toastEvents.tryEmit("تم تفعيل فترة التجربة (15 يوم / 20 فاتورة بيع) — متاح البيع والشراء والتقارير" to false)
            onStarted?.invoke()
        }
    }

    fun setLicensePlan(plan: String) {
        viewModelScope.launch {
            licensePreferences.setLicensePlan(plan)
            _toastEvents.tryEmit("تم تعيين خطة الترخيص: $plan" to false)
        }
    }

    fun renewTrialAndOpenPermissions() {
        viewModelScope.launch {
            val current = licenseState.value
            licensePreferences.renewTrialAndOpenPermissions(current.licenseType, current.trialRenewalsCount)
            _restrictionAlertMessage.value = null
            _toastEvents.tryEmit("تم تجديد فترة التجربة وفتح الصلاحيات بنجاح" to false)
        }
    }

    fun saveInvestedCapital(capital: Double) {
        viewModelScope.launch {
            licensePreferences.saveInvestedCapital(capital)
            _toastEvents.tryEmit("تم حفظ رأس المال المستثمر" to false)
        }
    }

    private fun launchMutation(
        successMessage: String,
        onSuccess: (() -> Unit)? = null,
        block: suspend () -> Result<Unit>
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = block()
                res.onSuccess {
                    onSuccess?.invoke()
                    if (successMessage.isNotBlank()) {
                        _toastEvents.tryEmit(successMessage to false)
                    }
                }.onFailure { err ->
                    _toastEvents.tryEmit((err.localizedMessage ?: "حدث خطأ غير متوقع") to true)
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    // ------------------------------------------------------------------------
    // Products, Customers, Suppliers, Finance
    // ------------------------------------------------------------------------

    fun saveProduct(product: AaishaProduct, isEdit: Boolean) = launchMutation(
        successMessage = if (isEdit) "تم تحديث الصنف وباركوداته" else "تمت إضافة الصنف للمخزن"
    ) {
        repository.saveProduct(product.copy(name = sanitizeInput(product.name)), isEdit)
    }

    fun saveProductWithCallback(
        product: AaishaProduct,
        isEdit: Boolean,
        onSaved: () -> Unit = {}
    ) = launchMutation(
        successMessage = if (isEdit) "تم تحديث الصنف وباركوداته" else "تمت إضافة الصنف للمخزن",
        onSuccess = onSaved
    ) {
        repository.saveProduct(product.copy(name = sanitizeInput(product.name)), isEdit)
    }

    fun addBarcodeToProduct(product: AaishaProduct, barcode: String) = launchMutation(
        successMessage = "تمت إضافة الباركود للصنف"
    ) {
        repository.addBarcodeToProduct(product, sanitizeInput(barcode))
    }

    fun saveCategory(category: AaishaCategory, isEdit: Boolean) = launchMutation(
        successMessage = if (isEdit) "تم تحديث الفئة" else "تمت إضافة الفئة"
    ) {
        repository.saveCategory(category.copy(name = sanitizeInput(category.name)), isEdit)
    }

    fun deleteCategory(categoryId: String) = launchMutation("تم حذف الفئة") {
        repository.deleteCategory(categoryId)
    }

    fun deleteProduct(productId: String) = launchMutation("تم حذف الصنف") {
        repository.deleteProduct(productId)
    }

    fun transferStock(
        productId: String,
        fromWarehouse: String,
        toWarehouse: String,
        qty: Double
    ) = launchMutation("تم تحويل الكمية إلى $toWarehouse") {
        val currentProducts = (productsState.value as? UiState.Success)?.data ?: emptyList()
        repository.transferStock(currentProducts, productId, fromWarehouse, toWarehouse, qty)
    }

    fun saveCustomer(customer: AaishaCustomer, isEdit: Boolean) = launchMutation(
        successMessage = if (isEdit) "تم تحديث بيانات العميل" else "تمت إضافة العميل"
    ) {
        repository.saveCustomer(customer.copy(name = sanitizeInput(customer.name)), isEdit)
    }

    fun deleteCustomer(customerId: String) = launchMutation("تم حذف العميل") {
        repository.deleteCustomer(customerId)
    }

    fun recordCustomerPayment(
        customer: AaishaCustomer?,
        amount: Double,
        methodLabel: String,
        notes: String,
        vault: String = AaishaConstants.VAULT_CASH
    ) = launchMutation("تم تسجيل السداد في الخزينة") {
        repository.recordCustomerPayment(customer, amount, methodLabel, sanitizeInput(notes), vault)
    }

    fun saveSupplier(supplier: AaishaSupplier, isEdit: Boolean) = launchMutation(
        successMessage = if (isEdit) "تم تحديث بيانات المورد" else "تمت إضافة المورد"
    ) {
        repository.saveSupplier(supplier.copy(name = sanitizeInput(supplier.name)), isEdit)
    }

    fun deleteSupplier(supplierId: String) = launchMutation("تم حذف المورد") {
        repository.deleteSupplier(supplierId)
    }

    fun addFinanceEntry(
        kind: String,
        title: String,
        amount: Double,
        partyName: String,
        notes: String,
        vault: String = AaishaConstants.VAULT_MAIN_AUTO
    ) = launchMutation("تم تسجيل الحركة المالية") {
        repository.addFinanceEntry(kind, sanitizeInput(title), amount, sanitizeInput(partyName), sanitizeInput(notes), vault)
    }

    fun transferBetweenVaults(
        fromVault: String,
        toVault: String,
        amount: Double,
        notes: String
    ) = launchMutation("تم التحويل بين الخزن بنجاح") {
        repository.transferBetweenVaults(fromVault, toVault, amount, sanitizeInput(notes))
    }

    fun deleteFinanceEntry(entryId: String) = launchMutation("تم حذف الحركة المالية") {
        repository.deleteFinanceEntry(entryId)
    }

    fun addExpense(expense: AaishaExpense, onComplete: () -> Unit = {}) = launchMutation(
        successMessage = "تم تسجيل المصروف وخصمه من ${expense.vault}",
        onSuccess = onComplete
    ) {
        repository.addExpense(
            expense.copy(
                title = sanitizeInput(expense.title),
                notes = sanitizeInput(expense.notes)
            )
        )
    }

    fun deleteExpense(expenseId: String) = launchMutation("تم حذف سجل المصروف") {
        repository.deleteExpense(expenseId)
    }

    fun saveAdminUser(admin: AaishaAdminUser, isEdit: Boolean, onComplete: () -> Unit = {}) = launchMutation(
        successMessage = if (isEdit) "تم تحديث صلاحيات المسؤول" else "تمت إضافة المسؤول بصلاحياته",
        onSuccess = onComplete
    ) {
        repository.saveAdminUser(
            admin.copy(
                username = sanitizeInput(admin.username),
                displayName = sanitizeInput(admin.displayName)
            ),
            isEdit
        )
    }

    fun deleteAdminUser(adminId: String) = launchMutation("تم حذف حساب المسؤول") {
        if (activeOperatorId.value == adminId) {
            uiPreferences.setActiveOperatorId("")
        }
        repository.deleteAdminUser(adminId)
    }

    // ------------------------------------------------------------------------
    // POS, Purchases, Protected Returns, Protected Installments & Employees
    // ------------------------------------------------------------------------

    fun saveCustomerWithCallback(
        customer: AaishaCustomer,
        isEdit: Boolean,
        onSaved: (AaishaCustomer) -> Unit = {}
    ) = launchMutation(
        successMessage = if (isEdit) "تم تحديث بيانات العميل" else "تمت إضافة العميل بنجاح",
        onSuccess = { onSaved(customer) }
    ) {
        repository.saveCustomer(customer.copy(name = sanitizeInput(customer.name)), isEdit)
    }

    fun saveSupplierWithCallback(
        supplier: AaishaSupplier,
        isEdit: Boolean,
        onSaved: (AaishaSupplier) -> Unit = {}
    ) = launchMutation(
        successMessage = if (isEdit) "تم تحديث بيانات المورد" else "تمت إضافة المورد بنجاح",
        onSuccess = { onSaved(supplier) }
    ) {
        repository.saveSupplier(supplier.copy(name = sanitizeInput(supplier.name)), isEdit)
    }

    fun completePosSale(
        customerName: String,
        paymentType: String,
        cartItems: List<PosCartItem>,
        discount: Double,
        vault: String = AaishaConstants.VAULT_CASH,
        deliveryPhone: String = "",
        deliveryAddress: String = "",
        deliveryFee: Double = 0.0,
        saleDateMillis: Long = System.currentTimeMillis(),
        paidAmount: Double = -1.0,
        invoiceType: String = AaishaConstants.INVOICE_TYPES.first(),
        onComplete: (AaishaSaleTransaction) -> Unit
    ) {
        viewModelScope.launch {
            val currentLicense = licenseState.value
            val (allowed, lockAlert) = licensePreferences.consumeTrialSaleInvoice(currentLicense)
            if (!allowed) {
                showRestrictionAlert(lockAlert ?: currentLicense.trialLockReason)
                return@launch
            }
            val currentCustomers = (customersState.value as? UiState.Success)?.data ?: emptyList()
            _isBusy.value = true
            try {
                repository.completePosSale(
                    customerName = sanitizeInput(customerName),
                    paymentType = paymentType,
                    cartItems = cartItems,
                    discount = discount,
                    vault = vault,
                    deliveryPhone = sanitizeInput(deliveryPhone),
                    deliveryAddress = sanitizeInput(deliveryAddress),
                    deliveryFee = deliveryFee,
                    customers = currentCustomers,
                    saleDateMillis = saleDateMillis,
                    paidAmount = paidAmount,
                    invoiceType = invoiceType
                )
                    .onSuccess { savedSale ->
                        _posDraft.value = PosDraftState()
                        _lowStockBannerDismissed.value = false
                        uiPreferences.appendSubAppSyncLog(
                            direction = "sent",
                            dataScope = "مبيعات",
                            detail = "فاتورة بيع رئيسي #${savedSale.invoiceNumber} (${savedSale.total} ج.م - ${savedSale.customerName})"
                        )
                        onComplete(savedSale)
                        _toastEvents.tryEmit("تم إتمام الفاتورة ${savedSale.invoiceNumber} وتحديث المخزن والخزينة" to false)
                        if (lockAlert != null) {
                            showRestrictionAlert(lockAlert)
                        }
                    }
                    .onFailure { err ->
                        _toastEvents.tryEmit((err.localizedMessage ?: "تعذر إتمام الفاتورة") to true)
                    }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun updateSaleInvoiceDate(saleId: String, newDateMillis: Long) = launchMutation(
        successMessage = "تم تعديل تاريخ فاتورة البيع بنجاح"
    ) {
        repository.updateSaleInvoiceDate(saleId, newDateMillis)
    }

    fun updateSaleInvoice(
        sale: AaishaSaleTransaction,
        newCustomerName: String,
        newPaymentType: String,
        newDiscount: Double,
        newPaidAmount: Double,
        newDateMillis: Long,
        newInvoiceType: String = sale.invoiceType,
        onComplete: () -> Unit = {}
    ) = launchMutation(
        successMessage = "تم تحديث الفاتورة #${sale.invoiceNumber} بنجاح",
        onSuccess = onComplete
    ) {
        val currentCustomers = (customersState.value as? UiState.Success)?.data ?: emptyList()
        repository.updateSaleInvoice(
            sale = sale,
            newCustomerName = sanitizeInput(newCustomerName),
            newPaymentType = newPaymentType,
            newDiscount = newDiscount,
            newPaidAmount = newPaidAmount,
            newDateMillis = newDateMillis,
            customers = currentCustomers,
            newInvoiceType = newInvoiceType
        )
    }

    fun deleteSaleInvoice(sale: AaishaSaleTransaction, onComplete: () -> Unit = {}) = launchMutation(
        successMessage = "تم حذف الفاتورة #${sale.invoiceNumber}",
        onSuccess = onComplete
    ) {
        val currentCustomers = (customersState.value as? UiState.Success)?.data ?: emptyList()
        repository.deleteSaleInvoice(sale, currentCustomers)
    }

    fun recordPurchaseOrReturn(
        isReturn: Boolean,
        partyName: String,
        items: List<PurchaseLineItem>,
        notes: String,
        invoiceDateMillis: Long = System.currentTimeMillis(),
        paidAmount: Double = -1.0,
        onComplete: (AaishaFinanceEntry) -> Unit
    ) {
        viewModelScope.launch {
            val currentProducts = (productsState.value as? UiState.Success)?.data ?: emptyList()
            val currentSuppliers = (suppliersState.value as? UiState.Success)?.data ?: emptyList()
            _isBusy.value = true
            try {
                repository.recordPurchaseOrReturn(
                    isReturn = isReturn,
                    partyName = sanitizeInput(partyName),
                    items = items,
                    notes = sanitizeInput(notes),
                    existingProducts = currentProducts,
                    invoiceDateMillis = invoiceDateMillis,
                    paidAmount = paidAmount,
                    suppliers = currentSuppliers
                ).onSuccess { savedEntry ->
                    uiPreferences.appendSubAppSyncLog(
                        direction = "sent",
                        dataScope = if (isReturn) "المرتجع" else "مشتريات",
                        detail = "${if (isReturn) "مرتجع عميل" else "فاتورة مشتريات"} #${savedEntry.invoiceNumber} ($partyName)"
                    )
                    onComplete(savedEntry)
                    _toastEvents.tryEmit(
                        (if (isReturn) "تم حفظ مرتجع العميل ${savedEntry.invoiceNumber}"
                        else "تم حفظ فاتورة المشتريات ${savedEntry.invoiceNumber} وتحديث المخزن") to false
                    )
                }.onFailure { err ->
                    _toastEvents.tryEmit((err.localizedMessage ?: "تعذر حفظ الفاتورة") to true)
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun updatePurchaseInvoiceDate(entryId: String, newDateMillis: Long) = launchMutation(
        successMessage = "تم تعديل تاريخ الفاتورة بنجاح"
    ) {
        repository.updateFinanceEntryDate(entryId, newDateMillis)
    }

    fun recordProtectedReturn(
        record: AaishaReturnRecord,
        matchedProduct: AaishaProduct?,
        restockLines: List<Pair<AaishaProduct, Double>> = emptyList(),
        onComplete: () -> Unit
    ) = launchMutation(
        successMessage = "تم اعتماد وحفظ المرتجع بنجاح",
        onSuccess = onComplete
    ) {
        repository.recordProtectedReturn(
            record.copy(
                partyName = sanitizeInput(record.partyName),
                reason = sanitizeInput(record.reason),
                itemsSummary = sanitizeInput(record.itemsSummary)
            ),
            matchedProduct = matchedProduct,
            restockLines = restockLines
        )
    }

    fun deleteReturnRecord(returnId: String) = launchMutation("تم حذف سجل المرتجع") {
        repository.deleteReturnRecord(returnId)
    }

    fun createInstallmentContract(
        contract: AaishaInstallmentContract,
        onComplete: () -> Unit
    ) = launchMutation(
        successMessage = "تم توثيق عقد التقسيط بالضمانات بنجاح",
        onSuccess = onComplete
    ) {
        val cleanContract = contract.copy(
            customerName = sanitizeInput(contract.customerName),
            guarantorName = sanitizeInput(contract.guarantorName),
            productName = sanitizeInput(contract.productName)
        )
        repository.createInstallmentContract(cleanContract).also { res ->
            if (res.isSuccess) {
                uiPreferences.appendSubAppSyncLog(
                    direction = "sent",
                    dataScope = "الأقساط",
                    detail = "توثيق عقد تقسيط: ${cleanContract.customerName} (${cleanContract.productName})"
                )
            }
        }
    }

    fun collectInstallmentPayment(contract: AaishaInstallmentContract, amountPaid: Double) = launchMutation(
        successMessage = "تم تحصيل القسط وتحديث المتبقي والخزينة"
    ) {
        repository.collectInstallmentPayment(contract, amountPaid).also { res ->
            if (res.isSuccess) {
                uiPreferences.appendSubAppSyncLog(
                    direction = "sent",
                    dataScope = "خزنة",
                    detail = "تحصيل قسط بقيمة $amountPaid ج.م من ${contract.customerName}"
                )
            }
        }
    }

    fun deleteInstallmentContract(contractId: String) = launchMutation("تم حذف عقد التقسيط") {
        repository.deleteInstallmentContract(contractId)
    }

    fun saveEmployee(employee: AaishaEmployee, isEdit: Boolean, onComplete: () -> Unit = {}) = launchMutation(
        successMessage = if (isEdit) "تم تحديث ملف الموظف ومستنداته" else "تم حفظ ملف الموظف الجديد",
        onSuccess = onComplete
    ) {
        val cleanEmployee = employee.copy(
            name = sanitizeInput(employee.name),
            jobTitle = sanitizeInput(employee.jobTitle),
            notes = sanitizeInput(employee.notes),
            leaveNotes = sanitizeInput(employee.leaveNotes)
        )
        val res = repository.saveEmployee(cleanEmployee, isEdit)
        if (res.isSuccess && cleanEmployee.roleType == "بائع") {
            syncSingleEmployeeToSellerAccount(cleanEmployee)
        }
        res
    }

    private suspend fun syncSingleEmployeeToSellerAccount(emp: AaishaEmployee) {
        val cleanName = emp.name.trim()
        if (cleanName.isBlank()) return
        val current = subAppSellers.value.toMutableList()
        val matchIdx = current.indexOfFirst {
            (emp.id.isNotBlank() && it.linkedEmployeeId == emp.id) ||
                (emp.code.isNotBlank() && it.linkedEmployeeCode == emp.code) ||
                it.sellerName.equals(cleanName, ignoreCase = true)
        }
        if (matchIdx >= 0) {
            val prev = current[matchIdx]
            current[matchIdx] = prev.copy(
                sellerName = cleanName,
                phone = emp.phone.ifBlank { prev.phone },
                linkedEmployeeId = emp.id.ifBlank { prev.linkedEmployeeId },
                linkedEmployeeCode = emp.code.ifBlank { prev.linkedEmployeeCode },
                jobTitle = emp.jobTitle,
                department = emp.department,
                nationalId = emp.nationalId,
                netSalary = emp.netSalary,
                employeeStatus = emp.status,
                roleType = emp.roleType
            )
        } else {
            val nextSlot = (1..3).firstOrNull { slotNum ->
                val existing = current.firstOrNull { it.slot == slotNum }
                existing == null || (existing.linkedEmployeeId.isBlank() && existing.sellerName.startsWith("بائع "))
            } ?: (current.size + 1)
            val replaceIdx = current.indexOfFirst { it.slot == nextSlot && it.linkedEmployeeId.isBlank() && it.sellerName.startsWith("بائع ") }
            val newAccount = SubAppSellerAccount(
                id = if (replaceIdx >= 0) current[replaceIdx].id else "emp-seller-${System.currentTimeMillis()}",
                slot = nextSlot,
                sellerName = cleanName,
                phone = emp.phone,
                linkedEmployeeId = emp.id,
                linkedEmployeeCode = emp.code,
                jobTitle = emp.jobTitle,
                department = emp.department,
                nationalId = emp.nationalId,
                netSalary = emp.netSalary,
                employeeStatus = emp.status,
                roleType = emp.roleType,
                deviceStatus = if (emp.status == "متوقف") "off" else "active",
                enabled = emp.status != "متوقف"
            )
            if (replaceIdx >= 0) current[replaceIdx] = newAccount else current.add(0, newAccount)
        }
        uiPreferences.saveSubAppSellers(current)
        uiPreferences.appendSubAppSyncLog(
            direction = "sent",
            dataScope = "الموظفين والبائعين",
            detail = "ربط البائع ($cleanName - كود ${emp.code}) تلقائياً من شاشة الموظفين"
        )
        pushSnapshotNow()
    }

    fun syncAllSellerEmployeesFromHr() {
        viewModelScope.launch {
            val sellerEmployees = ((employeesState.value as? UiState.Success)?.data ?: emptyList())
                .filter { it.roleType == "بائع" }
            if (sellerEmployees.isEmpty()) {
                _toastEvents.tryEmit("لا يوجد موظفون مسجلون بصفة (بائع) حالياً — اختر الصفة «بائع» في شاشة الموظفين" to true)
                return@launch
            }
            sellerEmployees.forEach { emp ->
                syncSingleEmployeeToSellerAccount(emp)
            }
            _toastEvents.tryEmit("تمت مزامنة ${sellerEmployees.size} بائع من شاشة الموظفين بكامل التفاصيل" to false)
        }
    }

    fun payoutEmployeeSalary(employee: AaishaEmployee, vault: String = AaishaConstants.VAULT_CASH) = launchMutation(
        successMessage = "تم صرف راتب ${employee.name} وتسجيله بالمصروفات"
    ) {
        val updated = employee.copy(payoutStatus = "تم القبض")
        val saveRes = repository.saveEmployee(updated, isEdit = true)
        if (saveRes.isFailure) return@launchMutation saveRes
        if (employee.netSalary > 0.0) {
            repository.addExpense(
                AaishaExpense(
                    category = "رواتب",
                    title = "صرف صافي راتب - ${employee.name}",
                    amount = employee.netSalary,
                    vault = vault,
                    notes = "أيام العمل: ${employee.workingDays}/${employee.monthDays}"
                )
            )
        } else {
            Result.success(Unit)
        }
    }

    fun deleteEmployee(employeeId: String) = launchMutation("تم حذف ملف الموظف") {
        repository.deleteEmployee(employeeId)
    }

    // ------------------------------------------------------------------------
    // Backups & Format
    // ------------------------------------------------------------------------

    fun buildCurrentBackupJson(): String = buildSelectiveBackupJson(
        incProducts = true,
        incCustomers = true,
        incSuppliers = true,
        incSales = true,
        incFinance = true
    )

    fun buildSelectiveBackupJson(
        incProducts: Boolean,
        incCustomers: Boolean,
        incSuppliers: Boolean,
        incSales: Boolean,
        incFinance: Boolean
    ): String {
        val prods = (productsState.value as? UiState.Success)?.data ?: emptyList()
        val custs = (customersState.value as? UiState.Success)?.data ?: emptyList()
        val supps = (suppliersState.value as? UiState.Success)?.data ?: emptyList()
        val fins = (financeState.value as? UiState.Success)?.data ?: emptyList()
        val sales = (salesState.value as? UiState.Success)?.data ?: emptyList()
        return repository.buildSelectiveBackupJson(
            products = prods,
            customers = custs,
            suppliers = supps,
            financeEntries = fins,
            sales = sales,
            incProducts = incProducts,
            incCustomers = incCustomers,
            incSuppliers = incSuppliers,
            incSales = incSales,
            incFinance = incFinance
        )
    }

    fun deleteSelectedDataSections(
        delProducts: Boolean,
        delCustomers: Boolean,
        delSuppliers: Boolean,
        delSales: Boolean,
        delFinance: Boolean
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                repository.deleteSelectedDataSections(
                    delProducts = delProducts,
                    delCustomers = delCustomers,
                    delSuppliers = delSuppliers,
                    delSales = delSales,
                    delFinance = delFinance
                ).onSuccess { count ->
                    _toastEvents.tryEmit("تم حذف $count سجل من الأقسام المحددة" to false)
                }.onFailure { err ->
                    _toastEvents.tryEmit((err.localizedMessage ?: "فشل الحذف المحدد") to true)
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun formatAndRestructureDatabase(onDone: (() -> Unit)? = null) = launchMutation(
        successMessage = "تمت إعادة هيكلة وتنسيق قاعدة البيانات والنسخ الاحتياطية بنجاح",
        onSuccess = onDone
    ) {
        repository.formatAndRestructureDatabase()
    }

    fun uploadCloudBackup() {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val prods = (productsState.value as? UiState.Success)?.data ?: emptyList()
                val custs = (customersState.value as? UiState.Success)?.data ?: emptyList()
                val supps = (suppliersState.value as? UiState.Success)?.data ?: emptyList()
                val fins = (financeState.value as? UiState.Success)?.data ?: emptyList()
                val sales = (salesState.value as? UiState.Success)?.data ?: emptyList()
                val backups = (cloudBackupsState.value as? UiState.Success)?.data ?: emptyList()
                val profile = (userProfileState.value as? UiState.Success)?.data
                repository.uploadCloudBackup(
                    accountEmail = userEmail,
                    products = prods,
                    customers = custs,
                    suppliers = supps,
                    financeEntries = fins,
                    sales = sales,
                    existingBackups = backups,
                    profile = profile
                ).onSuccess { name ->
                    uiPreferences.appendSubAppSyncLog(
                        direction = "sent",
                        dataScope = "النسخ الاحتياطي",
                        detail = "رفع نسخة احتياطية سحابية: $name"
                    )
                    _toastEvents.tryEmit("تم رفع النسخة السحابية: $name" to false)
                }.onFailure { err ->
                    _toastEvents.tryEmit((err.localizedMessage ?: "فشل رفع النسخة") to true)
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun restoreFromJson(json: String, sourceLabel: String) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                repository.restoreFromBackupJson(json)
                    .onSuccess { count ->
                        _toastEvents.tryEmit("تم استرجاع $count سجل من $sourceLabel" to false)
                    }
                    .onFailure { err ->
                        _toastEvents.tryEmit((err.localizedMessage ?: "فشل استرجاع النسخة") to true)
                    }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun updateSyncSettings(autoUpload: Boolean, autoDownload: Boolean) =
        launchMutation("تم حفظ إعدادات المزامنة التلقائية بنجاح") {
            val current = (userProfileState.value as? UiState.Success)?.data
            repository.updateBackupSettings(
                autoUpload = autoUpload,
                autoDownload = autoDownload,
                retentionMode = current?.retentionMode ?: "older_than_days",
                retentionDays = (current?.retentionDays ?: 90L).toInt(),
                retentionKeepLast = (current?.retentionKeepLast ?: 10L).toInt()
            )
        }

    fun notifyMessage(message: String, isError: Boolean = false) {
        _toastEvents.tryEmit(message to isError)
    }

    private fun buildLiveErpSnapshot(currentScreenName: String): String {
        val products = (productsState.value as? UiState.Success)?.data ?: emptyList()
        val customers = (customersState.value as? UiState.Success)?.data ?: emptyList()
        val suppliers = (suppliersState.value as? UiState.Success)?.data ?: emptyList()
        val sales = (salesState.value as? UiState.Success)?.data ?: emptyList()
        val finance = (financeState.value as? UiState.Success)?.data ?: emptyList()
        val expenses = (expensesState.value as? UiState.Success)?.data ?: emptyList()
        val employees = (employeesState.value as? UiState.Success)?.data ?: emptyList()
        val installments = (installmentsState.value as? UiState.Success)?.data ?: emptyList()
        val returns = (returnsState.value as? UiState.Success)?.data ?: emptyList()
        val lic = licenseState.value

        val totalSales = sales.sumOf { it.total }
        val totalIncome = finance.filter { it.kind == "income" }.sumOf { it.amount }
        val totalExpense = finance.filter { it.kind == "expense" || it.kind == "purchase" }.sumOf { it.amount }
        val treasuryNet = totalIncome - totalExpense
        val cashVault = finance.filter { it.vault == AaishaConstants.VAULT_CASH }
            .sumOf { if (it.kind == "income") it.amount else -it.amount }
        val instaVault = finance.filter { it.vault == AaishaConstants.VAULT_INSTAPAY }
            .sumOf { if (it.kind == "income") it.amount else -it.amount }
        val lowStock = products.filter { it.quantity <= it.minQuantity }.take(8).joinToString("، ") { "${it.name} (${it.quantity})" }
        val catalogSummary = products.take(80).joinToString(" | ") {
            "${it.name}: سعر ${it.sellPrice} ج.م، رصيد ${it.quantity} (${it.warehouse})"
        }
        val activeInstRemaining = installments.sumOf { it.remainingAmount }

        return """
            المستخدم: $userDisplayName | الشاشة الحالية: $currentScreenName
            حالة الترخيص: ${if (lic.isActivatedAndValid) "مفعل (${lic.licenseType}) ينتهي ${lic.licenseExpiryDateText}" else "تجربة متبقي ${lic.trialSalesRemaining} فاتورة"}
            عدد الأصناف: ${products.size} | أصناف منخفضة: ${lowStock.ifBlank { "لا يوجد" }}
            أهم الأصناف: ${catalogSummary.ifBlank { "لا توجد أصناف بعد" }}
            إجمالي المبيعات: $totalSales ج.م (${sales.size} فاتورة)
            الخزينة التلقائية الرئيسية: $treasuryNet ج.م | خزنة كاش: $cashVault ج.م | خزنة انستا باي: $instaVault ج.م
            إجمالي المصروفات المسجلة: ${expenses.sumOf { it.amount }} ج.م (${expenses.size} مصروف)
            العملاء: ${customers.size} | الموردون: ${suppliers.size} | الموظفون: ${employees.size}
            الأقساط: ${installments.size} عقد (المتبقي $activeInstRemaining ج.م) | المرتجعات: ${returns.size}
        """.trimIndent()
    }

    fun handleVoiceOrTextCommand(
        rawCommand: String,
        currentScreenName: String,
        onDecisionExecuted: (AaishaVoiceDecision) -> Unit,
        onFailure: (String) -> Unit
    ) {
        val currentLicense = licenseState.value
        if (!currentLicense.hasAnyAccess) {
            onFailure(currentLicense.trialLockReason)
            return
        }

        viewModelScope.launch {
            val cleanCmd = sanitizeInput(rawCommand.trim())
            val snapshot = buildLiveErpSnapshot(currentScreenName)
            when (val result = geminiAssistant.interpretAndRespond(cleanCmd, snapshot)) {
                is AaishaAiResult.Error -> {
                    onFailure(result.message)
                }
                is AaishaAiResult.Success -> {
                    val decision = result.decision
                    when (decision.actionType) {
                        "ADD_EXPENSE" -> {
                            val title = decision.title.ifBlank { "مصروف صوتي" }
                            val category = decision.partyName.takeIf { it in AaishaConstants.EXPENSE_CATEGORIES } ?: "أخرى"
                            val vault = decision.vault.takeIf { it in AaishaConstants.VAULT_TYPES } ?: AaishaConstants.VAULT_CASH
                            if (decision.amount > 0.0) {
                                addExpense(
                                    AaishaExpense(
                                        category = category,
                                        title = title,
                                        amount = decision.amount,
                                        vault = vault,
                                        notes = "مسجل بالنداء الصوتي"
                                    )
                                )
                            }
                        }
                        "ADD_FINANCE" -> {
                            val kind = if (decision.financeKind == "income") "income" else "expense"
                            val title = decision.title.ifBlank { if (kind == "income") "إيراد صوتي" else "مصروف صوتي" }
                            val vault = decision.vault.takeIf { it in AaishaConstants.VAULT_TYPES } ?: AaishaConstants.VAULT_MAIN_AUTO
                            if (decision.amount > 0.0) {
                                addFinanceEntry(kind, title, decision.amount, decision.partyName, "تم التسجيل بأمر صوتي لعائشة", vault)
                            }
                        }
                        "ADD_CUSTOMER" -> {
                            val name = decision.partyName.ifBlank { decision.title }
                            if (name.isNotBlank()) {
                                saveCustomer(
                                    AaishaCustomer(
                                        code = "",
                                        name = name,
                                        phone = decision.phone,
                                        pricingType = "قطاعي"
                                    ),
                                    isEdit = false
                                )
                            }
                        }
                        "ADD_SUPPLIER" -> {
                            val name = decision.partyName.ifBlank { decision.title }
                            if (name.isNotBlank()) {
                                saveSupplier(
                                    AaishaSupplier(
                                        code = "",
                                        name = name,
                                        phone = decision.phone
                                    ),
                                    isEdit = false
                                )
                            }
                        }
                        "QUICK_SALE" -> {
                            val prods = (productsState.value as? UiState.Success)?.data ?: emptyList()
                            val query = decision.productQuery.trim()
                            val matched = prods.firstOrNull { it.matchesCodeOrName(query) }
                            if (matched != null) {
                                val qty = decision.quantity.coerceAtLeast(1.0)
                                val custName = decision.partyName.ifBlank { "عميل نقدي" }
                                completePosSale(
                                    customerName = custName,
                                    paymentType = "كاش",
                                    cartItems = listOf(PosCartItem(matched, qty)),
                                    discount = 0.0,
                                    vault = AaishaConstants.VAULT_CASH,
                                    onComplete = {}
                                )
                            } else {
                                onDecisionExecuted(
                                    decision.copy(spokenReply = "لم أجد صنفاً باسم $query في المخزن، فتحت لك نقطة البيع لاختياره.", actionType = "NAVIGATE", targetScreen = "pos")
                                )
                                return@launch
                            }
                        }
                        "LOCK_TERMINAL" -> {
                            lockTerminal()
                        }
                    }
                    onDecisionExecuted(decision)
                }
            }
        }
    }

    // ------------------------------------------------------------------------
    // Stocktaking Audit & Excel Batch Imports
    // ------------------------------------------------------------------------

    fun applyStocktakingAudit(
        adjustments: List<Pair<AaishaProduct, Double>>,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            if (adjustments.isEmpty()) {
                _toastEvents.tryEmit("لا توجد فروقات كميات لاعتمادها" to false)
                return@launch
            }
            _isBusy.value = true
            try {
                repository.applyStocktakingAudit(adjustments)
                    .onSuccess { count ->
                        onComplete()
                        _toastEvents.tryEmit("تم اعتماد الجرد وتحديث أرصدة $count صنف تلقائياً" to false)
                    }
                    .onFailure { err ->
                        _toastEvents.tryEmit((err.localizedMessage ?: "فشل اعتماد الجرد") to true)
                    }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun importProductsFromExcel(items: List<AaishaProduct>, onComplete: (Int) -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val cleanItems = items.map { p ->
                    p.copy(
                        name = sanitizeInput(p.name),
                        mainGroup = sanitizeInput(p.mainGroup).ifBlank { AaishaConstants.DEFAULT_GROUP_NAME },
                        subGroup = sanitizeInput(p.subGroup).ifBlank { AaishaConstants.DEFAULT_GROUP_NAME }
                    )
                }
                repository.importProductsBatch(cleanItems)
                    .onSuccess { count ->
                        onComplete(count)
                        _toastEvents.tryEmit("تم استيراد $count صنف من شيت الإكسل بنجاح" to false)
                    }
                    .onFailure { err ->
                        _toastEvents.tryEmit((err.localizedMessage ?: "فشل استيراد الأصناف") to true)
                    }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun importCustomersFromExcel(items: List<AaishaCustomer>, onComplete: (Int) -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val cleanItems = items.map { it.copy(name = sanitizeInput(it.name)) }
                repository.importCustomersBatch(cleanItems)
                    .onSuccess { count ->
                        onComplete(count)
                        _toastEvents.tryEmit("تم استيراد $count عميل بأكواد متسلسلة تبدأ من 1001" to false)
                    }
                    .onFailure { err ->
                        _toastEvents.tryEmit((err.localizedMessage ?: "فشل استيراد العملاء") to true)
                    }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun importSuppliersFromExcel(items: List<AaishaSupplier>, onComplete: (Int) -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val cleanItems = items.map {
                    it.copy(name = sanitizeInput(it.name), address = sanitizeInput(it.address))
                }
                repository.importSuppliersBatch(cleanItems)
                    .onSuccess { count ->
                        onComplete(count)
                        _toastEvents.tryEmit("تم استيراد $count مورد بأكواد متسلسلة تبدأ من 1001" to false)
                    }
                    .onFailure { err ->
                        _toastEvents.tryEmit((err.localizedMessage ?: "فشل استيراد الموردين") to true)
                    }
            } finally {
                _isBusy.value = false
            }
        }
    }

    // ------------------------------------------------------------------------
    // Sub-App Settings, Seller Controls & .abk Package Export
    // ------------------------------------------------------------------------

    fun saveSubAppSettings(settings: SubAppSettings) {
        viewModelScope.launch {
            uiPreferences.saveSubAppSettings(settings)
            pushSnapshotNow()
            _toastEvents.tryEmit("تم حفظ إعدادات التطبيق الفرعي بنجاح" to false)
        }
    }

    fun toggleAllSubAppServices(enabled: Boolean) {
        viewModelScope.launch {
            val current = subAppSettings.value
            val updated = current.copy(masterServicesEnabled = enabled)
            uiPreferences.saveSubAppSettings(updated)
            pushSnapshotNow()
            val label = if (enabled) "تشغيل جميع خدمات الرئيسي على الفرعي" else "إيقاف جميع خدمات الرئيسي على الفرعي"
            uiPreferences.appendSubAppSyncLog("sent", "التحكم الشامل", label)
            _toastEvents.tryEmit("تم $label فوراً" to false)
        }
    }

    fun publishSubAppUpdate(versionName: String, notes: String) {
        viewModelScope.launch {
            val current = subAppSettings.value
            val nextCode = current.updateVersionCode + 1
            val cleanVerName = sanitizeInput(versionName).trim().ifBlank { "${nextCode}.0-seller" }
            val cleanNotes = sanitizeInput(notes).trim().ifBlank { "تحديث جديد من الإدارة للفرعي" }
            val updated = current.copy(
                allowUpdates = true,
                updateVersionCode = nextCode,
                updateVersionName = cleanVerName,
                updateNotes = cleanNotes
            )
            uiPreferences.saveSubAppSettings(updated)
            bridgeAlertSeq.incrementAndGet()
            val alertText = "يتوفر تحديث جديد للتطبيق الفرعي ($cleanVerName): $cleanNotes"
            pushSnapshotNow(alertMsgOverride = alertText)
            uiPreferences.appendSubAppSyncLog(
                direction = "sent",
                dataScope = "التحديثات",
                detail = "نشر وإرسال التحديث v$nextCode ($cleanVerName) للفرعي"
            )
            _toastEvents.tryEmit("تم نشر التحديث ($cleanVerName) وإرساله للتطبيق الفرعي" to false)
        }
    }

    fun setHideBarcodesInInventory(hide: Boolean) {
        viewModelScope.launch {
            uiPreferences.setHideBarcodesInInventory(hide)
        }
    }

    fun markOnboardingTourSeen(seen: Boolean = true) {
        viewModelScope.launch {
            uiPreferences.setHasSeenOnboardingTour(seen)
        }
    }

    fun linkSubAppAutomatically(enteredSerial: String) {
        viewModelScope.launch {
            val clean = enteredSerial.trim()
            if (clean.length != 11 || clean != AaishaConstants.REQUIRED_ACTIVATION_SERIAL) {
                _toastEvents.tryEmit(
                    "سريل التفعيل غير صحيح! يرجى إدخال السريل الصحيح المكوّن من 11 رقماً." to true
                )
                return@launch
            }
            val current = subAppSettings.value
            val updated = current.copy(activationSerial = clean, autoLinked = true)
            uiPreferences.saveSubAppSettings(updated)
            uiPreferences.appendSubAppSyncLog(
                direction = "received",
                dataScope = "المخزن الفرعي",
                detail = "ربط تلقائي ناجح بالسريل عبر ${updated.brokerUri}"
            )
            _toastEvents.tryEmit("تم ربط التطبيق الفرعي تلقائياً بالسريل بنجاح" to false)
        }
    }

    fun saveSubAppSeller(seller: SubAppSellerAccount) {
        viewModelScope.launch {
            val cleanName = sanitizeInput(seller.sellerName).trim()
            if (cleanName.isBlank()) {
                _toastEvents.tryEmit("يرجى كتابة اسم البائع أولاً" to true)
                return@launch
            }
            val nextItem = seller.copy(
                id = seller.id.ifBlank { "s-${System.currentTimeMillis()}" },
                sellerName = cleanName,
                phone = sanitizeInput(seller.phone).trim()
            )
            val current = subAppSellers.value.toMutableList()
            val idx = current.indexOfFirst { it.id == nextItem.id }
            if (idx >= 0) {
                current[idx] = nextItem
            } else {
                current.add(0, nextItem)
            }
            uiPreferences.saveSubAppSellers(current)
            uiPreferences.appendSubAppSyncLog(
                direction = "sent",
                dataScope = "خزنة",
                detail = "حفظ/تحديث صلاحيات البائع: ${nextItem.sellerName}"
            )
            _toastEvents.tryEmit("تم حفظ حساب البائع ${nextItem.sellerName}" to false)
        }
    }

    fun controlSubAppSellerDevice(sellerId: String, status: String) {
        viewModelScope.launch {
            val current = subAppSellers.value
            val target = current.firstOrNull { it.id == sellerId } ?: return@launch
            val updated = current.map {
                if (it.id == sellerId) it.copy(deviceStatus = status) else it
            }
            uiPreferences.saveSubAppSellers(updated)
            val statusLabel = when (status) {
                "active" -> "تشغيل نشط"
                "frozen" -> "تجميد مؤقت"
                else -> "إطفاء"
            }
            uiPreferences.appendSubAppSyncLog(
                direction = "sent",
                dataScope = "تقارير",
                detail = "تحكم بالجهاز ($statusLabel) للبائع ${target.sellerName}"
            )
            _toastEvents.tryEmit("تم تغيير حالة جهاز ${target.sellerName} إلى: $statusLabel" to false)
        }
    }

    fun deleteSubAppSeller(sellerId: String) {
        viewModelScope.launch {
            val updated = subAppSellers.value.filterNot { it.id == sellerId }
            uiPreferences.saveSubAppSellers(updated)
            _toastEvents.tryEmit("تم حذف حساب البائع الفرعي" to false)
        }
    }

    fun pushSubAppSyncEvent(direction: String, dataScope: String, bulkMode: Boolean) {
        viewModelScope.launch {
            val dirLabel = if (direction == "sent") "إرسال" else "استقبال"
            val modeLabel = if (bulkMode) "جماعي" else "فردي"
            uiPreferences.appendSubAppSyncLog(
                direction = direction,
                dataScope = dataScope,
                detail = "$dirLabel $modeLabel - $dataScope"
            )
            _toastEvents.tryEmit("تم تنفيذ $dirLabel ($modeLabel) لنطاق $dataScope" to false)
        }
    }

    fun toggleSubAppSyncLogChecked(logId: String, checked: Boolean) {
        viewModelScope.launch {
            uiPreferences.toggleSubAppSyncLogChecked(logId, checked)
        }
    }

    fun markAllMessageCentralRead() {
        viewModelScope.launch {
            uiPreferences.markAllSubAppSyncLogsChecked()
            _loudRepeatedAlert.value = ""
            _toastEvents.tryEmit("تم تأكيد قراءة جميع إشعارات MessageCentral" to false)
        }
    }

    fun dismissLoudAlert() {
        _loudRepeatedAlert.value = ""
    }

    fun dispatchLoudAlert3x(message: String, onSpeak: (String) -> Unit = {}) {
        viewModelScope.launch {
            val clean = sanitizeInput(message).trim().ifBlank { "تنبيه فوري من الإدارة للفرعي" }
            val current = subAppSettings.value
            val updated = current.copy(lastAlertMessage = clean)
            uiPreferences.saveSubAppSettings(updated)
            bridgeAlertSeq.incrementAndGet()
            masterSyncBridge.updateSnapshot(
                MasterBridgeSnapshot(
                    settings = updated,
                    sellers = subAppSellers.value,
                    products = (productsState.value as? UiState.Success)?.data ?: emptyList(),
                    customers = (customersState.value as? UiState.Success)?.data ?: emptyList(),
                    suppliers = (suppliersState.value as? UiState.Success)?.data ?: emptyList(),
                    companyProfile = companyProfile.value,
                    alertSeq = bridgeAlertSeq.get(),
                    alertMessage = clean
                )
            )
            for (count in 1..3) {
                _loudRepeatedAlert.value = "نداء صوتي فوري ($count / 3): $clean"
                onSpeak(clean)
                kotlinx.coroutines.delay(450L)
            }
            uiPreferences.appendSubAppSyncLog(
                direction = "sent",
                dataScope = "تقارير",
                detail = "رسالة صوتية فورية (مكررة 3 مرات): \"$clean\""
            )
            _toastEvents.tryEmit("تم إرسال النداء الصوتي الفوري (×3) للفرعي" to false)
        }
    }

    fun buildSubAppAbkJson(): String {
        val products = (productsState.value as? UiState.Success)?.data ?: emptyList()
        return SubAppPackageExporter.buildAbkPayloadJson(
            settings = subAppSettings.value,
            sellers = subAppSellers.value,
            products = products,
            companyProfile = companyProfile.value
        )
    }

    fun exportAndShareSubAbkFile(context: Context) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val settings = subAppSettings.value
                val sellers = subAppSellers.value
                val products = (productsState.value as? UiState.Success)?.data ?: emptyList()
                val profile = companyProfile.value
                val result = withContext(Dispatchers.IO) {
                    SubAppPackageExporter.writeAbkPackageFile(
                        context = context,
                        settings = settings,
                        sellers = sellers,
                        products = products,
                        companyProfile = profile
                    )
                }
                val sizeMb = String.format(Locale.US, "%.1f", result.apkSizeBytes / (1024.0 * 1024.0))
                uiPreferences.appendSubAppSyncLog(
                    direction = "sent",
                    dataScope = "المخزن الفرعي",
                    detail = "تصدير وإرسال ملف التثبيت الحقيقي ${result.fileName} ($sizeMb MB)"
                )
                SubAppPackageExporter.shareAbkFile(
                    context = context,
                    exportResult = result
                )
                _toastEvents.tryEmit("تم إنشاء حزمة التثبيت الحقيقية ${result.fileName} ($sizeMb MB)" to false)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to export .apk package", e)
                _toastEvents.tryEmit("تعذر تصدير ملف .apk: ${e.localizedMessage ?: "خطأ غير معروف"}" to true)
            } finally {
                _isBusy.value = false
            }
        }
    }

    private companion object {
        const val TAG = "AaishaMainVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
