package com.example.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import com.example.ui.theme.RoyalBlue
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.ai.AaishaBackgroundVoiceService
import com.example.ai.AaishaVoiceBridge
import com.example.ai.AaishaVoiceManager
import com.example.data.local.AppUiPreferences
import com.example.data.local.LicensePreferences
import com.example.data.local.ScheduledAudioConfig
import com.example.data.local.TerminalLockPreferences
import com.example.data.model.TrialAllowedSystem
import com.example.data.model.UiState
import com.example.data.remote.AaishaFirestoreRepository
import com.example.ui.auth.ActivationGateScreen
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.TerminalLockScreen
import com.example.ui.auth.signOut
import com.example.ui.components.AaishaFirstLaunchTourDialog
import com.example.ui.components.AaishaStockAlertNotifier
import com.example.ui.components.AaishaVoiceAssistantDialog
import com.example.ui.components.ActivationSerialDialog
import com.example.ui.components.ExitReminderDialog
import com.example.ui.components.MessageCenterDialog
import com.example.ui.components.NotificationOperationDialog
import com.example.ui.components.RestrictionAlertDialog
import com.example.ui.components.SentReceivedReportDialog
import com.example.ui.components.TrialStatusBanner
import com.example.ui.components.WelcomePrayerDialog
import com.example.ui.screens.BackupSecurityScreen
import com.example.ui.screens.CustomersScreen
import com.example.ui.screens.DeveloperFormatScreen
import com.example.ui.screens.EmployeesScreen
import com.example.ui.screens.ExcelSyncScreen
import com.example.ui.screens.ExpensesScreen
import com.example.ui.screens.FinanceTreasuryScreen
import com.example.ui.screens.HomeCardsScreen
import com.example.ui.screens.InstallmentsScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.InvestmentEquationScreen
import com.example.ui.screens.PosScreen
import com.example.ui.screens.ProductViewScreen
import com.example.ui.screens.PurchasesReturnsScreen
import com.example.ui.screens.ReportsBalancesScreen
import com.example.ui.screens.ReturnsScreen
import com.example.ui.screens.StocktakingScreen
import com.example.ui.screens.SubAppSettingsScreen
import com.example.ui.screens.SuppliersScreen
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay

private enum class AaishaSection(val trialSystem: TrialAllowedSystem, val labelAr: String) {
    HOME_CARDS(TrialAllowedSystem.SALES, "الشاشة الرئيسية"),
    POS(TrialAllowedSystem.SALES, "نقطة البيع"),
    PURCHASES(TrialAllowedSystem.PURCHASES, "المشتريات السريعة"),
    RETURNS(TrialAllowedSystem.RESTRICTED_OTHER, "مرتجعات"),
    INSTALLMENTS(TrialAllowedSystem.RESTRICTED_OTHER, "البيع بالقسط"),
    REPORTS(TrialAllowedSystem.REPORTS, "الأرصدة والتقارير"),
    INVESTMENT(TrialAllowedSystem.REPORTS, "معادلة الاستثمار"),
    INVENTORY(TrialAllowedSystem.RESTRICTED_OTHER, "المخازن والباركود"),
    PRODUCT_VIEW(TrialAllowedSystem.RESTRICTED_OTHER, "تفاصيل الصنف"),
    STOCKTAKING(TrialAllowedSystem.RESTRICTED_OTHER, "الجرد الأوتوماتيك"),
    EXCEL_SYNC(TrialAllowedSystem.RESTRICTED_OTHER, "استيراد وتصدير إكسل"),
    CUSTOMERS(TrialAllowedSystem.RESTRICTED_OTHER, "العملاء"),
    SUPPLIERS(TrialAllowedSystem.RESTRICTED_OTHER, "الموردون"),
    TREASURY(TrialAllowedSystem.RESTRICTED_OTHER, "المالية والخزينة"),
    EXPENSES(TrialAllowedSystem.RESTRICTED_OTHER, "المصروفات"),
    EMPLOYEES(TrialAllowedSystem.RESTRICTED_OTHER, "الموظفون"),
    SUB_APP(TrialAllowedSystem.SALES, "إعدادات التطبيق الفرعي")
}

@Composable
fun AaishaAppRoot() {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        val context = LocalContext.current
        var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
        var showPreAuthExitReminder by remember { mutableStateOf(false) }

        DisposableEffect(Unit) {
            val listener = FirebaseAuth.AuthStateListener { auth ->
                currentUser = auth.currentUser
            }
            Firebase.auth.addAuthStateListener(listener)
            onDispose { Firebase.auth.removeAuthStateListener(listener) }
        }

        val user = currentUser
        if (user == null) {
            BackHandler { showPreAuthExitReminder = true }
            AuthScreen(
                onAuthSuccess = { currentUser = Firebase.auth.currentUser }
            )
            if (showPreAuthExitReminder) {
                ExitReminderDialog(
                    onDismiss = { showPreAuthExitReminder = false },
                    onConfirmExit = { (context as? Activity)?.finish() }
                )
            }
        } else {
            val uid = user.uid
            key(uid) {
                AuthenticatedWorkspace(
                    currentUserId = uid,
                    userEmail = user.email ?: "",
                    userDisplayName = user.displayName ?: "aaisha-soft"
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedWorkspace(
    currentUserId: String,
    userEmail: String,
    userDisplayName: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: MainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                val repo = AaishaFirestoreRepository(db = db)
                val lockPrefs = TerminalLockPreferences(app.applicationContext)
                val licensePrefs = LicensePreferences(app.applicationContext)
                val uiPrefs = AppUiPreferences(app.applicationContext)
                MainViewModel(
                    appContext = app.applicationContext,
                    repository = repo,
                    lockPreferences = lockPrefs,
                    licensePreferences = licensePrefs,
                    uiPreferences = uiPrefs,
                    currentUserId = currentUserId,
                    userEmail = userEmail,
                    userDisplayName = userDisplayName
                )
            }
        }
    )

    val productViewModel: ProductViewModel = viewModel(
        key = "product_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                ProductViewModel(
                    repository = AaishaFirestoreRepository(db = db),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val lockConfig by viewModel.lockConfig.collectAsStateWithLifecycle()
    val isUnlocked by viewModel.isTerminalUnlocked.collectAsStateWithLifecycle()
    val licenseState by viewModel.licenseState.collectAsStateWithLifecycle()
    val appearance by viewModel.appearance.collectAsStateWithLifecycle()
    val loginBanner by viewModel.loginBanner.collectAsStateWithLifecycle()
    val firewallConfig by viewModel.firewallConfig.collectAsStateWithLifecycle()
    val companyProfile by viewModel.companyProfile.collectAsStateWithLifecycle()
    val installmentPolicy by viewModel.installmentPolicy.collectAsStateWithLifecycle()
    val investmentExtras by viewModel.investmentInputs.collectAsStateWithLifecycle()
    val subAppSettings by viewModel.subAppSettings.collectAsStateWithLifecycle()
    val subAppSellers by viewModel.subAppSellers.collectAsStateWithLifecycle()
    val subAppSyncLogs by viewModel.subAppSyncLogs.collectAsStateWithLifecycle()
    val loudRepeatedAlert by viewModel.loudRepeatedAlert.collectAsStateWithLifecycle()
    val masterBridgeEndpoint by viewModel.masterBridgeEndpoint.collectAsStateWithLifecycle()
    val hideBarcodesInInventory by viewModel.hideBarcodesInInventory.collectAsStateWithLifecycle()
    val hasSeenOnboardingTour by viewModel.hasSeenOnboardingTour.collectAsStateWithLifecycle()
    val printerConfig by viewModel.printerConfig.collectAsStateWithLifecycle()
    val webRtcVoiceConfig by viewModel.webRtcVoiceConfig.collectAsStateWithLifecycle()
    val homeCardTheme by viewModel.homeCardTheme.collectAsStateWithLifecycle()
    val scheduledAudio by viewModel.scheduledAudioConfig.collectAsStateWithLifecycle()
    val developerUpdatePolicy by viewModel.developerUpdatePolicy.collectAsStateWithLifecycle()
    val posDraft by viewModel.posDraft.collectAsStateWithLifecycle()
    val lowStockProducts by viewModel.lowStockProducts.collectAsStateWithLifecycle()
    val lowStockBannerDismissed by viewModel.lowStockBannerDismissed.collectAsStateWithLifecycle()
    val adminUsersState by viewModel.adminUsersState.collectAsStateWithLifecycle()
    val activeOperator by viewModel.activeOperator.collectAsStateWithLifecycle()

    var hasNotificationPermission by remember(context) {
        mutableStateOf(AaishaStockAlertNotifier.hasNotificationPermission(context))
    }

    val adminUsers = (adminUsersState as? UiState.Success)?.data ?: emptyList()

    // Periodic clock tick ensures immediate app halt if license expires while running
    var clockTickMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            clockTickMillis = System.currentTimeMillis()
        }
    }
    val hasValidAccess = remember(licenseState, clockTickMillis) { licenseState.hasAnyAccess }

    var showWelcomePrayerDialog by remember { mutableStateOf(true) }
    var showExitReminderDialog by remember { mutableStateOf(false) }

    var currentSection by remember { mutableStateOf(AaishaSection.HOME_CARDS) }
    var selectedProductIdForView by remember { mutableStateOf("") }
    var showSettingsScreen by remember { mutableStateOf(false) }
    var showDeveloperScreen by remember { mutableStateOf(false) }
    var showActivationDialog by remember { mutableStateOf(false) }
    var showVoiceAssistantDialog by remember { mutableStateOf(false) }
    var showMessageCenterDialog by remember { mutableStateOf(false) }
    var showSentReceivedReportDialog by remember { mutableStateOf(false) }
    var manualTourDialogOpen by remember { mutableStateOf(false) }

    fun handleOpenSettings() {
        if (!viewModel.canAccessSettingsNow()) {
            viewModel.notifyMessage("غير مصرح لحسابك بالدخول إلى الإعدادات", isError = true)
            return
        }
        showDeveloperScreen = false
        showSettingsScreen = true
    }

    fun handleOpenSystemById(id: String) {
        if (id == "settings") {
            handleOpenSettings()
            return
        }
        if (id == "suppliers" && !viewModel.canAccessSuppliersNow()) {
            viewModel.notifyMessage("غير مصرح لحسابك بصلاحية الموردين", isError = true)
            return
        }
        val target = when (id) {
            "pos" -> AaishaSection.POS
            "purchases" -> AaishaSection.PURCHASES
            "returns" -> AaishaSection.RETURNS
            "installments" -> AaishaSection.INSTALLMENTS
            "reports" -> AaishaSection.REPORTS
            "investment" -> AaishaSection.INVESTMENT
            "inventory" -> AaishaSection.INVENTORY
            "stocktaking" -> AaishaSection.STOCKTAKING
            "excel_sync" -> AaishaSection.EXCEL_SYNC
            "customers" -> AaishaSection.CUSTOMERS
            "suppliers" -> AaishaSection.SUPPLIERS
            "treasury" -> AaishaSection.TREASURY
            "expenses" -> AaishaSection.EXPENSES
            "employees" -> AaishaSection.EMPLOYEES
            "sub_app", "sub_page" -> AaishaSection.SUB_APP
            else -> AaishaSection.HOME_CARDS
        }
        if (target == AaishaSection.HOME_CARDS || viewModel.canAccessSystem(target.trialSystem)) {
            showSettingsScreen = false
            showDeveloperScreen = false
            currentSection = target
        }
    }

    // Shared Background + Foreground Always-On Wake Word Manager
    val voiceManager = remember(context) { AaishaVoiceBridge.obtainManager(context.applicationContext) }
    val voiceState by voiceManager.state.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    fun dispatchVoiceOrTextCommand(commandText: String) {
        voiceManager.markThinking(commandText)
        viewModel.handleVoiceOrTextCommand(
            rawCommand = commandText,
            currentScreenName = if (showSettingsScreen) "الإعدادات" else currentSection.labelAr,
            onDecisionExecuted = { decision ->
                when (decision.actionType) {
                    "NAVIGATE" -> if (decision.targetScreen != "none") handleOpenSystemById(decision.targetScreen)
                    "CLOSE_SCREEN" -> {
                        showDeveloperScreen = false
                        showSettingsScreen = false
                        currentSection = AaishaSection.HOME_CARDS
                    }
                    "CLOSE_APP" -> {
                        voiceManager.speakInstantReply(decision.spokenReply, keepCommandWindowOpen = false)
                        AaishaVoiceBridge.requestCloseApp()
                        return@handleVoiceOrTextCommand
                    }
                }
                voiceManager.speakInstantReply(decision.spokenReply, keepCommandWindowOpen = false)
            },
            onFailure = { errMsg ->
                voiceManager.reportError(errMsg)
                viewModel.notifyMessage(errMsg, isError = true)
            }
        )
    }

    DisposableEffect(lifecycleOwner, voiceManager, appearance.autoListenEnabled) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    hasNotificationPermission = AaishaStockAlertNotifier.hasNotificationPermission(context)
                    AaishaVoiceBridge.setUiAttached(true)
                    voiceManager.syncAndStartIfAllowed()
                }
                Lifecycle.Event.ON_PAUSE -> {
                    AaishaVoiceBridge.resumeBackgroundServiceListening(
                        context = context,
                        keepListening = appearance.autoListenEnabled && voiceManager.hasRecordPermission()
                    )
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        AaishaVoiceBridge.setUiAttached(true)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            AaishaVoiceBridge.resumeBackgroundServiceListening(
                context = context,
                keepListening = appearance.autoListenEnabled && voiceManager.hasRecordPermission()
            )
        }
    }

    val pendingNavScreen by AaishaVoiceBridge.pendingNavScreen.collectAsStateWithLifecycle()
    val pendingNotificationAction by AaishaVoiceBridge.pendingNotificationAction.collectAsStateWithLifecycle()
    LaunchedEffect(pendingNavScreen, hasValidAccess, isUnlocked) {
        val target = pendingNavScreen
        if (!target.isNullOrBlank() && hasValidAccess && (!lockConfig.lockEnabled || isUnlocked)) {
            handleOpenSystemById(target)
            AaishaVoiceBridge.consumePendingNavScreen()
        }
    }

    LaunchedEffect(viewModel, voiceManager) {
        AaishaVoiceBridge.foregroundCommandEvents.collect { commandText ->
            dispatchVoiceOrTextCommand(commandText)
        }
    }

    val permissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val micGranted = results[Manifest.permission.RECORD_AUDIO] == true || voiceManager.hasRecordPermission()
        if (micGranted) {
            voiceManager.setAutoListenEnabled(true)
            voiceManager.syncAndStartIfAllowed()
            AaishaBackgroundVoiceService.startFromForeground(context)
        }
        hasNotificationPermission = AaishaStockAlertNotifier.hasNotificationPermission(context)
        if (hasNotificationPermission && lowStockProducts.isNotEmpty()) {
            AaishaStockAlertNotifier.notifyLowStockProducts(context, lowStockProducts, forceNotify = true)
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted || AaishaStockAlertNotifier.hasNotificationPermission(context)
        if (hasNotificationPermission && lowStockProducts.isNotEmpty()) {
            AaishaStockAlertNotifier.notifyLowStockProducts(context, lowStockProducts, forceNotify = true)
        }
    }

    LaunchedEffect(webRtcVoiceConfig) {
        voiceManager.applyWebRtcSettings(
            liveStreamEnabled = webRtcVoiceConfig.liveStreamEnabled,
            bargeInEnabled = webRtcVoiceConfig.bargeInEnabled,
            noiseSuppressionEnabled = webRtcVoiceConfig.noiseSuppressionEnabled,
            streamQuality = webRtcVoiceConfig.streamQuality
        )
    }

    LaunchedEffect(lowStockProducts, hasNotificationPermission) {
        if (lowStockProducts.isNotEmpty() && hasNotificationPermission) {
            AaishaStockAlertNotifier.notifyLowStockProducts(context, lowStockProducts)
        }
    }

    val isAppActiveForVoice = (!lockConfig.lockEnabled || isUnlocked) && hasValidAccess && !showWelcomePrayerDialog
    LaunchedEffect(scheduledAudio, isAppActiveForVoice) {
        if (scheduledAudio.enabled && isAppActiveForVoice) {
            val intervalMs = scheduledAudio.intervalMinutes.coerceAtLeast(1) * 60_000L
            while (true) {
                delay(intervalMs)
                playScheduledAudioOnce(
                    context = context,
                    config = scheduledAudio,
                    voiceManager = voiceManager,
                    onError = { msg -> viewModel.notifyMessage(msg, isError = true) }
                )
            }
        }
    }

    LaunchedEffect(appearance.autoListenEnabled, isAppActiveForVoice) {
        voiceManager.setAutoListenEnabled(appearance.autoListenEnabled)
        voiceManager.setExternalPause(!isAppActiveForVoice)
        if (appearance.autoListenEnabled && voiceManager.hasRecordPermission()) {
            AaishaBackgroundVoiceService.startFromForeground(context)
            if (isAppActiveForVoice) {
                voiceManager.syncAndStartIfAllowed()
            }
        } else if (!appearance.autoListenEnabled) {
            AaishaBackgroundVoiceService.stop(context)
        }
    }

    // Request mic/notification permissions unobtrusively on start if missing
    LaunchedEffect(Unit) {
        val needed = mutableListOf<String>()
        if (!voiceManager.hasRecordPermission()) needed.add(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            needed.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (needed.isNotEmpty() && appearance.autoListenEnabled) {
            permissionsLauncher.launch(needed.toTypedArray())
        }
    }

    // Gate 1: Terminal Lock Screen (configured strictly from Settings)
    if (lockConfig.lockEnabled && !isUnlocked) {
        TerminalLockScreen(
            config = lockConfig,
            banner = loginBanner,
            firewallConfig = firewallConfig,
            adminUsers = adminUsers,
            userEmail = userEmail,
            onUnlockSuccess = { operatorId -> viewModel.unlockTerminal(operatorId) },
            onSaveRememberPassword = viewModel::saveRememberedLogin,
            onFailedAttempt = { viewModel.recordFailedLoginAttempt() },
            onSignOutClick = { signOut(credentialManager, scope) },
            onExitAppClick = { showExitReminderDialog = true }
        )
        if (showWelcomePrayerDialog) {
            WelcomePrayerDialog(
                displayName = userDisplayName,
                onDismiss = { showWelcomePrayerDialog = false }
            )
        }
        if (showExitReminderDialog) {
            ExitReminderDialog(
                onDismiss = { showExitReminderDialog = false },
                onConfirmExit = { (context as? Activity)?.finish() }
            )
        }
        return
    }

    // Gate 2: Mandatory Activation / Trial / Expired License Full Stop Gate
    if (!hasValidAccess) {
        ActivationGateScreen(
            licenseState = licenseState,
            onActivateOrRenewSerial = { serial, plan -> viewModel.renewLicenseWithSerial(serial, plan) },
            onStartTrial = { viewModel.startTrialPeriod() },
            onLockTerminalClick = { viewModel.lockTerminal() },
            onExitAppClick = { showExitReminderDialog = true }
        )
        if (showWelcomePrayerDialog) {
            WelcomePrayerDialog(
                displayName = userDisplayName,
                onDismiss = { showWelcomePrayerDialog = false }
            )
        }
        if (showExitReminderDialog) {
            ExitReminderDialog(
                onDismiss = { showExitReminderDialog = false },
                onConfirmExit = { (context as? Activity)?.finish() }
            )
        }
        return
    }

    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val isProductBusy by productViewModel.isBusy.collectAsStateWithLifecycle()
    val restrictionMessage by viewModel.restrictionAlertMessage.collectAsStateWithLifecycle()
    val userProfileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val productsState by viewModel.productsState.collectAsStateWithLifecycle()
    val productVmState by productViewModel.productsState.collectAsStateWithLifecycle()
    val productFilteredList by productViewModel.filteredProducts.collectAsStateWithLifecycle()
    val productSearchQuery by productViewModel.searchQuery.collectAsStateWithLifecycle()
    val productSelectedWarehouse by productViewModel.selectedWarehouse.collectAsStateWithLifecycle()
    val productStockFilter by productViewModel.stockFilter.collectAsStateWithLifecycle()
    val customersState by viewModel.customersState.collectAsStateWithLifecycle()
    val suppliersState by viewModel.suppliersState.collectAsStateWithLifecycle()
    val financeState by viewModel.financeState.collectAsStateWithLifecycle()
    val salesState by viewModel.salesState.collectAsStateWithLifecycle()
    val cloudBackupsState by viewModel.cloudBackupsState.collectAsStateWithLifecycle()
    val employeesState by viewModel.employeesState.collectAsStateWithLifecycle()
    val installmentsState by viewModel.installmentsState.collectAsStateWithLifecycle()
    val returnsState by viewModel.returnsState.collectAsStateWithLifecycle()
    val expensesState by viewModel.expensesState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.toastEvents.collect { (msg, _) ->
            snackbarHostState.showSnackbar(msg)
        }
    }
    LaunchedEffect(productViewModel) {
        productViewModel.toastEvents.collect { (msg, _) ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(licenseState) {
        if (!licenseState.isActivatedAndValid &&
            currentSection != AaishaSection.HOME_CARDS &&
            !licenseState.isSystemAllowed(currentSection.trialSystem)
        ) {
            currentSection = AaishaSection.HOME_CARDS
        }
    }

    if (showDeveloperScreen) {
        DeveloperFormatScreen(
            firewallConfig = firewallConfig,
            licenseState = licenseState,
            webRtcConfig = webRtcVoiceConfig,
            loginBanner = loginBanner,
            onSaveWebRtcConfig = viewModel::saveWebRtcVoiceConfig,
            onToggleLiveAudioStream = { enabled ->
                viewModel.saveWebRtcVoiceConfig(webRtcVoiceConfig.copy(liveStreamEnabled = enabled))
                viewModel.setAutoListenEnabled(enabled)
            },
            onSaveLoginBanner = viewModel::saveLoginBanner,
            onOpenSubAppSettings = {
                showDeveloperScreen = false
                showSettingsScreen = false
                currentSection = AaishaSection.SUB_APP
            },
            onExportAndShareSubAbk = { viewModel.exportAndShareSubAbkFile(context) },
            onSaveFirewallConfig = viewModel::saveFirewallConfig,
            onRunFirewallScan = viewModel::runSecurityFirewallScan,
            onSetLicensePlan = viewModel::setLicensePlan,
            onRenewTrial = viewModel::renewTrialAndOpenPermissions,
            onRenewLicenseSerial = { s, p -> viewModel.renewLicenseWithSerial(s, p) },
            buildSelectiveJson = viewModel::buildSelectiveBackupJson,
            onDeleteSelectedSections = viewModel::deleteSelectedDataSections,
            onBack = { showDeveloperScreen = false },
            onNotify = viewModel::notifyMessage
        )
        if (showExitReminderDialog) {
            ExitReminderDialog(
                onDismiss = { showExitReminderDialog = false },
                onConfirmExit = { (context as? Activity)?.finish() }
            )
        }
        return
    }

    BackHandler(enabled = showSettingsScreen) {
        showSettingsScreen = false
    }
    BackHandler(enabled = !showSettingsScreen && currentSection == AaishaSection.PRODUCT_VIEW) {
        currentSection = AaishaSection.INVENTORY
    }
    BackHandler(enabled = !showSettingsScreen && currentSection != AaishaSection.HOME_CARDS && currentSection != AaishaSection.PRODUCT_VIEW) {
        currentSection = AaishaSection.HOME_CARDS
    }
    BackHandler(enabled = !showSettingsScreen && currentSection == AaishaSection.HOME_CARDS) {
        showExitReminderDialog = true
    }

    val productsCount = (productsState as? UiState.Success)?.data?.size ?: 0
    val salesCount = (salesState as? UiState.Success)?.data?.size ?: 0
    val customersCount = (customersState as? UiState.Success)?.data?.size ?: 0
    val suppliersCount = (suppliersState as? UiState.Success)?.data?.size ?: 0
    val employeesCount = (employeesState as? UiState.Success)?.data?.size ?: 0
    val installmentsCount = (installmentsState as? UiState.Success)?.data?.size ?: 0
    val returnsCount = (returnsState as? UiState.Success)?.data?.size ?: 0
    val expensesCount = (expensesState as? UiState.Success)?.data?.size ?: 0

    // Show general bottom bar across screens EXCEPT POS (strictly zero settings/licensing access in POS)
    val showGeneralBottomBar = showSettingsScreen || currentSection != AaishaSection.POS

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showVoiceAssistantDialog = true },
                containerColor = RoyalBlue,
                contentColor = Color.White,
                modifier = Modifier.testTag("floating_voice_assistant_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.RecordVoiceOver,
                    contentDescription = "فتح المساعد الصوتي السريع"
                )
            }
        },
        bottomBar = {
            if (showGeneralBottomBar) {
                AaishaGeneralBottomBar(
                    isSettingsSelected = showSettingsScreen,
                    currentSection = currentSection,
                    onSelectSystem = ::handleOpenSystemById
                )
            }
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    if (showSettingsScreen) {
                        BackupSecurityScreen(
                            userEmail = userEmail,
                            userDisplayName = userDisplayName,
                            lockConfig = lockConfig,
                            appearance = appearance,
                            companyProfile = companyProfile,
                            printerConfig = printerConfig,
                            adminUsersState = adminUsersState,
                            activeOperator = activeOperator,
                            profileState = userProfileState,
                            cloudBackupsState = cloudBackupsState,
                            productsState = productsState,
                            homeCardTheme = homeCardTheme,
                            scheduledAudio = scheduledAudio,
                            developerUpdatePolicy = developerUpdatePolicy,
                            onSetLockEnabled = viewModel::setLockEnabled,
                            onUpdateLockCredentials = viewModel::updateLockCredentials,
                            onUpdateVoiceSettings = viewModel::updateVoiceSettings,
                            onEnrollFacePrint = viewModel::enrollFacePrint,
                            onSaveAppearance = viewModel::saveAppearance,
                            onSaveHomeCardTheme = viewModel::saveHomeCardTheme,
                            onSaveScheduledAudio = viewModel::saveScheduledAudioConfig,
                            onTestScheduledAudio = { cfg ->
                                playScheduledAudioOnce(
                                    context = context,
                                    config = cfg,
                                    voiceManager = voiceManager,
                                    onError = { msg -> viewModel.notifyMessage(msg, isError = true) }
                                )
                            },
                            onSaveCompanyProfile = viewModel::saveCompanyProfile,
                            onSavePrinterConfig = viewModel::savePrinterConfig,
                            onResetPrinterConfig = viewModel::resetPrinterConfig,
                            onSaveAdminUser = viewModel::saveAdminUser,
                            onDeleteAdminUser = viewModel::deleteAdminUser,
                            onSwitchOperator = viewModel::setActiveOperator,
                            onLockNow = viewModel::lockTerminal,
                            onSignOut = { signOut(credentialManager, scope) },
                            onOpenSubAppSettings = {
                                showSettingsScreen = false
                                currentSection = AaishaSection.SUB_APP
                            },
                            onOpenDeveloperScreen = { showDeveloperScreen = true },
                            onUploadCloudBackup = viewModel::uploadCloudBackup,
                            onRestoreFromJson = viewModel::restoreFromJson,
                            onSaveSyncSettings = viewModel::updateSyncSettings,
                            onRunMaintenanceCleanup = viewModel::runAppMaintenanceCleanup,
                            onCheckUpdatesNow = viewModel::markUpdateCheckedNow,
                            buildLocalJson = viewModel::buildCurrentBackupJson,
                            onNotify = viewModel::notifyMessage,
                            onExitAppClick = { showExitReminderDialog = true },
                            onBack = { showSettingsScreen = false }
                        )
                    } else {
                        when (currentSection) {
                            AaishaSection.HOME_CARDS -> HomeCardsScreen(
                                licenseState = licenseState,
                                subAppSettings = subAppSettings,
                                homeCardTheme = homeCardTheme,
                                companyProfile = companyProfile,
                                loginBanner = loginBanner,
                                productsCount = productsCount,
                                salesCount = salesCount,
                                customersCount = customersCount,
                                suppliersCount = suppliersCount,
                                employeesCount = employeesCount,
                                installmentsCount = installmentsCount,
                                returnsCount = returnsCount,
                                expensesCount = expensesCount,
                                lowStockProducts = lowStockProducts,
                                lowStockBannerDismissed = lowStockBannerDismissed,
                                hasNotificationPermission = hasNotificationPermission,
                                unreadMessagesCount = subAppSyncLogs.count { !it.checked && it.direction == "received" },
                                latestMessagePreview = loudRepeatedAlert.ifBlank {
                                    subAppSyncLogs.firstOrNull()?.detail ?: ""
                                },
                                subAppSyncLogs = subAppSyncLogs,
                                loudRepeatedAlert = loudRepeatedAlert,
                                onToggleSyncLogChecked = viewModel::toggleSubAppSyncLogChecked,
                                onMarkAllMessageCentralRead = viewModel::markAllMessageCentralRead,
                                onSendVoiceBroadcast3x = { msg ->
                                    viewModel.dispatchLoudAlert3x(msg) { spoken ->
                                        voiceManager.speakInstantReply(spoken, keepCommandWindowOpen = false)
                                    }
                                },
                                onRequestNotificationPermission = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                },
                                onDismissLowStockBanner = viewModel::dismissLowStockBanner,
                                onOpenLowStockInventory = {
                                    productViewModel.updateStockFilter("منخفض")
                                    handleOpenSystemById("inventory")
                                },
                                onOpenSystem = ::handleOpenSystemById,
                                onOpenSettings = ::handleOpenSettings,
                                onSendSubAppAbk = { viewModel.exportAndShareSubAbkFile(context) },
                                onOpenSubAppSettings = { handleOpenSystemById("sub_app") },
                                onOpenMessageCenter = { showMessageCenterDialog = true },
                                onOpenSentReceivedReport = { showSentReceivedReportDialog = true },
                                onOpenGuideTour = { manualTourDialogOpen = true },
                                onLockClick = viewModel::lockTerminal,
                                onExitAppClick = { showExitReminderDialog = true }
                            )
                            AaishaSection.POS -> PosScreen(
                                productsState = productsState,
                                customersState = customersState,
                                salesState = salesState,
                                companyProfile = companyProfile,
                                printerConfig = printerConfig,
                                posDraft = posDraft,
                                onUpdateDraft = viewModel::updatePosDraft,
                                onClearDraft = viewModel::clearPosCart,
                                onSaveProduct = { p, isEdit -> viewModel.saveProductWithCallback(p, isEdit) },
                                onSaveCustomerInline = { c, cb -> viewModel.saveCustomerWithCallback(c, false, cb) },
                                onCompleteSale = viewModel::completePosSale,
                                onUpdateSaleDate = viewModel::updateSaleInvoiceDate,
                                onUpdateSaleInvoice = viewModel::updateSaleInvoice,
                                onDeleteSaleInvoice = viewModel::deleteSaleInvoice,
                                onNotify = viewModel::notifyMessage,
                                onBackClick = { currentSection = AaishaSection.HOME_CARDS },
                                onExitAppClick = { showExitReminderDialog = true }
                            )
                            AaishaSection.PURCHASES -> PurchasesReturnsScreen(
                                productsState = productsState,
                                suppliersState = suppliersState,
                                customersState = customersState,
                                financeState = financeState,
                                companyProfile = companyProfile,
                                printerConfig = printerConfig,
                                onSaveProduct = { p, isEdit -> viewModel.saveProductWithCallback(p, isEdit) },
                                onSaveSupplierInline = { s, cb -> viewModel.saveSupplierWithCallback(s, false, cb) },
                                onSaveCustomerInline = { c, cb -> viewModel.saveCustomerWithCallback(c, false, cb) },
                                onSaveInvoice = viewModel::recordPurchaseOrReturn,
                                onUpdateInvoiceDate = viewModel::updatePurchaseInvoiceDate,
                                onNotify = viewModel::notifyMessage,
                                onBackClick = { currentSection = AaishaSection.HOME_CARDS },
                                onSettingsClick = ::handleOpenSettings,
                                onLockClick = viewModel::lockTerminal,
                                onExitAppClick = { showExitReminderDialog = true }
                            )
                            AaishaSection.RETURNS -> ReturnsScreen(
                                returnsState = returnsState,
                                productsState = productsState,
                                customersState = customersState,
                                suppliersState = suppliersState,
                                salesState = salesState,
                                financeState = financeState,
                                companyProfile = companyProfile,
                                onRecordProtectedReturn = { record, prod, onDone ->
                                    viewModel.recordProtectedReturn(record, prod, onComplete = onDone)
                                },
                                onDeleteReturnRecord = viewModel::deleteReturnRecord,
                                onNotify = viewModel::notifyMessage,
                                onBackClick = { currentSection = AaishaSection.HOME_CARDS },
                                onSettingsClick = ::handleOpenSettings,
                                onLockClick = viewModel::lockTerminal,
                                onExitAppClick = { showExitReminderDialog = true }
                            )
                            AaishaSection.INSTALLMENTS -> InstallmentsScreen(
                                installmentsState = installmentsState,
                                customersState = customersState,
                                productsState = productsState,
                                policy = installmentPolicy,
                                onCreateContract = viewModel::createInstallmentContract,
                                onCollectPayment = viewModel::collectInstallmentPayment,
                                onDeleteContract = viewModel::deleteInstallmentContract,
                                onSavePolicy = viewModel::saveInstallmentPolicy,
                                onBackClick = { currentSection = AaishaSection.HOME_CARDS },
                                onSettingsClick = ::handleOpenSettings,
                                onLockClick = viewModel::lockTerminal,
                                onExitAppClick = { showExitReminderDialog = true }
                            )
                            AaishaSection.REPORTS -> ReportsBalancesScreen(
                                productsState = productsState,
                                salesState = salesState,
                                financeState = financeState,
                                investedCapital = licenseState.investedCapital,
                                onSaveInvestedCapital = viewModel::saveInvestedCapital,
                                onBackClick = { currentSection = AaishaSection.HOME_CARDS },
                                onSettingsClick = ::handleOpenSettings,
                                onLockClick = viewModel::lockTerminal,
                                onExitAppClick = { showExitReminderDialog = true },
                                onOpenFullInvestmentClick = { handleOpenSystemById("investment") }
                            )
                            AaishaSection.INVESTMENT -> InvestmentEquationScreen(
                                productsState = productsState,
                                salesState = salesState,
                                financeState = financeState,
                                customersState = customersState,
                                suppliersState = suppliersState,
                                installmentsState = installmentsState,
                                employeesState = employeesState,
                                baseCapital = licenseState.investedCapital,
                                investmentExtras = investmentExtras,
                                onSaveInvestmentExtras = viewModel::saveInvestmentExtras,
                                onBackClick = { currentSection = AaishaSection.HOME_CARDS },
                                onSettingsClick = ::handleOpenSettings,
                                onLockClick = viewModel::lockTerminal,
                                onExitAppClick = { showExitReminderDialog = true }
                            )
                            AaishaSection.INVENTORY -> InventoryScreen(
                                productsState = productVmState,
                                filteredProducts = productFilteredList,
                                searchQuery = productSearchQuery,
                                selectedWarehouse = productSelectedWarehouse,
                                statusFilter = productStockFilter,
                                hideBarcodesInInventory = hideBarcodesInInventory,
                                onToggleHideBarcodesInInventory = viewModel::setHideBarcodesInInventory,
                                onSearchQueryChange = productViewModel::updateSearchQuery,
                                onSelectWarehouse = productViewModel::updateSelectedWarehouse,
                                onStatusFilterChange = productViewModel::updateStockFilter,
                                onViewProduct = { prod ->
                                    selectedProductIdForView = prod.id
                                    currentSection = AaishaSection.PRODUCT_VIEW
                                },
                                onSaveProduct = { p, isEdit -> productViewModel.saveProduct(p, isEdit) },
                                onSaveBarcodesForProduct = productViewModel::saveBarcodesList,
                                onDeleteProduct = { id -> productViewModel.deleteProduct(id) },
                                onTransferStock = productViewModel::transferStock,
                                onOpenStocktakingClick = { handleOpenSystemById("stocktaking") },
                                onOpenExcelSyncClick = { handleOpenSystemById("excel_sync") },
                                onBackClick = { currentSection = AaishaSection.HOME_CARDS },
                                onSettingsClick = ::handleOpenSettings,
                                onLockClick = viewModel::lockTerminal,
                                onExitAppClick = { showExitReminderDialog = true }
                            )
                            AaishaSection.PRODUCT_VIEW -> {
                                val liveProducts = (productVmState as? UiState.Success)?.data
                                    ?: (productsState as? UiState.Success)?.data
                                    ?: emptyList()
                                val selectedProd = liveProducts.firstOrNull { it.id == selectedProductIdForView }
                                ProductViewScreen(
                                    product = selectedProd,
                                    hideBarcodesInInventory = hideBarcodesInInventory,
                                    onToggleHideBarcodesInInventory = viewModel::setHideBarcodesInInventory,
                                    onSaveProduct = { p, isEdit -> productViewModel.saveProduct(p, isEdit) },
                                    onSaveBarcodesForProduct = productViewModel::saveBarcodesList,
                                    onDeleteProduct = { id ->
                                        productViewModel.deleteProduct(id)
                                        currentSection = AaishaSection.INVENTORY
                                    },
                                    onBackClick = { currentSection = AaishaSection.INVENTORY },
                                    onSettingsClick = ::handleOpenSettings,
                                    onLockClick = viewModel::lockTerminal,
                                    onExitAppClick = { showExitReminderDialog = true }
                                )
                            }
                            AaishaSection.STOCKTAKING -> StocktakingScreen(
                                productsState = productsState,
                                onApplyAudit = viewModel::applyStocktakingAudit,
                                onNotify = viewModel::notifyMessage,
                                onBackClick = { currentSection = AaishaSection.HOME_CARDS },
                                onSettingsClick = ::handleOpenSettings,
                                onLockClick = viewModel::lockTerminal,
                                onExitAppClick = { showExitReminderDialog = true }
                            )
                            AaishaSection.EXCEL_SYNC -> ExcelSyncScreen(
                                productsState = productsState,
                                customersState = customersState,
                                suppliersState = suppliersState,
                                onImportProducts = viewModel::importProductsFromExcel,
                                onImportCustomers = viewModel::importCustomersFromExcel,
                                onImportSuppliers = viewModel::importSuppliersFromExcel,
                                onNotify = viewModel::notifyMessage,
                                onBackClick = { currentSection = AaishaSection.HOME_CARDS },
                                onSettingsClick = ::handleOpenSettings,
                                onLockClick = viewModel::lockTerminal,
                                onExitAppClick = { showExitReminderDialog = true }
                            )
                            AaishaSection.CUSTOMERS -> CustomersScreen(
                                customersState = customersState,
                                onSaveCustomer = viewModel::saveCustomer,
                                onDeleteCustomer = viewModel::deleteCustomer,
                                onRecordPayment = { c, amt, m, n -> viewModel.recordCustomerPayment(c, amt, m, n) },
                                onOpenExcelSyncClick = { handleOpenSystemById("excel_sync") },
                                onBackClick = { currentSection = AaishaSection.HOME_CARDS },
                                onSettingsClick = ::handleOpenSettings,
                                onLockClick = viewModel::lockTerminal,
                                onExitAppClick = { showExitReminderDialog = true }
                            )
                            AaishaSection.SUPPLIERS -> SuppliersScreen(
                                suppliersState = suppliersState,
                                onSaveSupplier = viewModel::saveSupplier,
                                onDeleteSupplier = viewModel::deleteSupplier,
                                onOpenExcelSyncClick = { handleOpenSystemById("excel_sync") },
                                onBackClick = { currentSection = AaishaSection.HOME_CARDS },
                                onSettingsClick = ::handleOpenSettings,
                                onLockClick = viewModel::lockTerminal,
                                onExitAppClick = { showExitReminderDialog = true }
                            )
                            AaishaSection.TREASURY -> FinanceTreasuryScreen(
                                financeState = financeState,
                                onRecordPayment = viewModel::recordCustomerPayment,
                                onAddFinanceEntry = viewModel::addFinanceEntry,
                                onTransferBetweenVaults = viewModel::transferBetweenVaults,
                                onDeleteFinanceEntry = viewModel::deleteFinanceEntry,
                                onBackClick = { currentSection = AaishaSection.HOME_CARDS },
                                onSettingsClick = ::handleOpenSettings,
                                onLockClick = viewModel::lockTerminal,
                                onExitAppClick = { showExitReminderDialog = true }
                            )
                            AaishaSection.EXPENSES -> ExpensesScreen(
                                expensesState = expensesState,
                                onAddExpense = viewModel::addExpense,
                                onDeleteExpense = viewModel::deleteExpense,
                                onBackClick = { currentSection = AaishaSection.HOME_CARDS },
                                onSettingsClick = ::handleOpenSettings,
                                onLockClick = viewModel::lockTerminal,
                                onExitAppClick = { showExitReminderDialog = true }
                            )
                            AaishaSection.EMPLOYEES -> EmployeesScreen(
                                employeesState = employeesState,
                                onSaveEmployee = viewModel::saveEmployee,
                                onPayoutSalary = viewModel::payoutEmployeeSalary,
                                onDeleteEmployee = viewModel::deleteEmployee,
                                onNotify = viewModel::notifyMessage,
                                onBackClick = { currentSection = AaishaSection.HOME_CARDS },
                                onSettingsClick = ::handleOpenSettings,
                                onLockClick = viewModel::lockTerminal,
                                onExitAppClick = { showExitReminderDialog = true }
                            )
                            AaishaSection.SUB_APP -> SubAppSettingsScreen(
                                settings = subAppSettings,
                                sellers = subAppSellers,
                                syncLogs = subAppSyncLogs,
                                loudRepeatedAlert = loudRepeatedAlert,
                                masterBridgeEndpoint = masterBridgeEndpoint,
                                customers = (customersState as? UiState.Success)?.data ?: emptyList(),
                                employees = (employeesState as? UiState.Success)?.data ?: emptyList(),
                                onSaveSettings = viewModel::saveSubAppSettings,
                                onToggleAllServices = viewModel::toggleAllSubAppServices,
                                onPublishUpdate = viewModel::publishSubAppUpdate,
                                onSyncSellersFromEmployees = viewModel::syncAllSellerEmployeesFromHr,
                                onOpenSentReceivedReport = { showSentReceivedReportDialog = true },
                                onLinkAutomatically = viewModel::linkSubAppAutomatically,
                                onRefreshBridgeEndpoint = viewModel::restartMasterSyncBridge,
                                onExportAndShareAbk = { viewModel.exportAndShareSubAbkFile(context) },
                                buildAbkJson = viewModel::buildSubAppAbkJson,
                                onSaveSeller = viewModel::saveSubAppSeller,
                                onControlSellerDevice = viewModel::controlSubAppSellerDevice,
                                onDeleteSeller = viewModel::deleteSubAppSeller,
                                onPushSyncEvent = viewModel::pushSubAppSyncEvent,
                                onToggleLogChecked = viewModel::toggleSubAppSyncLogChecked,
                                onDispatchLoudAlert3x = { msg ->
                                    viewModel.dispatchLoudAlert3x(msg) { spoken ->
                                        voiceManager.speakInstantReply(spoken, keepCommandWindowOpen = false)
                                    }
                                },
                                onNotify = viewModel::notifyMessage,
                                onBackClick = { currentSection = AaishaSection.HOME_CARDS },
                                onSettingsClick = ::handleOpenSettings,
                                onLockClick = viewModel::lockTerminal,
                                onExitAppClick = { showExitReminderDialog = true }
                            )
                        }
                    }
                }

                // Hide TrialStatusBanner on POS screen (zero settings/license affordances on POS)
                if (!showSettingsScreen && currentSection != AaishaSection.POS) {
                    TrialStatusBanner(
                        licenseState = licenseState,
                        onOpenActivationClick = { showActivationDialog = true }
                    )
                }
            }

            if (isBusy || isProductBusy) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                )
            }
        }
    }

    if (showWelcomePrayerDialog) {
        WelcomePrayerDialog(
            displayName = userDisplayName,
            onDismiss = {
                showWelcomePrayerDialog = false
                if (appearance.autoListenEnabled && !voiceManager.hasRecordPermission()) {
                    permissionsLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
                }
            }
        )
    }

    if (showExitReminderDialog) {
        ExitReminderDialog(
            onDismiss = { showExitReminderDialog = false },
            onConfirmExit = { (context as? Activity)?.finish() }
        )
    }

    if (!restrictionMessage.isNullOrBlank()) {
        RestrictionAlertDialog(
            message = restrictionMessage!!,
            onDismiss = viewModel::dismissRestrictionAlert,
            onOpenActivation = { showActivationDialog = true }
        )
    }

    if (showActivationDialog) {
        ActivationSerialDialog(
            isActivated = licenseState.isActivated,
            licenseState = licenseState,
            onDismiss = { showActivationDialog = false },
            onActivateSerial = { s -> viewModel.renewLicenseWithSerial(s, licenseState.licenseType) },
            onStartTrial = { viewModel.startTrialPeriod() }
        )
    }

    if (showVoiceAssistantDialog) {
        AaishaVoiceAssistantDialog(
            voiceState = voiceState,
            onTriggerListenNow = { voiceManager.triggerManualActiveListen() },
            onStopSpeaking = { voiceManager.stopSpeaking() },
            onSubmitTextCommand = ::dispatchVoiceOrTextCommand,
            onToggleAutoListen = { enabled ->
                viewModel.setAutoListenEnabled(enabled)
                voiceManager.setAutoListenEnabled(enabled)
                if (enabled && voiceManager.hasRecordPermission()) {
                    AaishaBackgroundVoiceService.startFromForeground(context)
                } else if (!enabled) {
                    AaishaBackgroundVoiceService.stop(context)
                }
            },
            onChangeVoiceVolume = { vol -> voiceManager.setVoiceVolume(vol) },
            onRequestMicPermission = {
                permissionsLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
            },
            onDismiss = { showVoiceAssistantDialog = false }
        )
    }

    val shouldShowFirstLaunchTour = !showWelcomePrayerDialog &&
        (hasSeenOnboardingTour == false || manualTourDialogOpen)
    if (shouldShowFirstLaunchTour) {
        AaishaFirstLaunchTourDialog(
            onDismissAndFinish = {
                manualTourDialogOpen = false
                if (hasSeenOnboardingTour == false) {
                    viewModel.markOnboardingTourSeen(true)
                }
            }
        )
    }

    val notifPayload = pendingNotificationAction
    if (notifPayload != null) {
        NotificationOperationDialog(
            payload = notifPayload,
            onOpenSystem = ::handleOpenSystemById,
            onOpenMessageCenter = { showMessageCenterDialog = true },
            onOpenSentReceivedReport = { showSentReceivedReportDialog = true },
            onQuickVoiceReply = { replyMsg ->
                viewModel.dispatchLoudAlert3x(replyMsg) { spoken ->
                    voiceManager.speakInstantReply(spoken, keepCommandWindowOpen = false)
                }
            },
            onDismiss = { AaishaVoiceBridge.consumeNotificationAction() }
        )
    }

    if (showMessageCenterDialog) {
        MessageCenterDialog(
            syncLogs = subAppSyncLogs,
            loudAlertBanner = loudRepeatedAlert,
            lowStockCount = lowStockProducts.size,
            onSendVoiceBroadcast3x = { msg ->
                viewModel.dispatchLoudAlert3x(msg) { spoken ->
                    voiceManager.speakInstantReply(spoken, keepCommandWindowOpen = false)
                }
            },
            onToggleChecked = viewModel::toggleSubAppSyncLogChecked,
            onOpenSentReceivedReport = { showSentReceivedReportDialog = true },
            onOpenSubAppSettings = { handleOpenSystemById("sub_app") },
            onDismiss = { showMessageCenterDialog = false }
        )
    }

    if (showSentReceivedReportDialog) {
        SentReceivedReportDialog(
            syncLogs = subAppSyncLogs,
            onToggleChecked = viewModel::toggleSubAppSyncLogChecked,
            onPushSyncNow = { dir, scopeLabel ->
                viewModel.pushSubAppSyncEvent(dir, scopeLabel, subAppSettings.syncBulkMode)
            },
            onDismiss = { showSentReceivedReportDialog = false }
        )
    }
}

@Composable
private fun AaishaGeneralBottomBar(
    isSettingsSelected: Boolean,
    currentSection: AaishaSection,
    onSelectSystem: (String) -> Unit
) {
    NavigationBar {
        NavigationBarItem(
            selected = !isSettingsSelected && currentSection == AaishaSection.HOME_CARDS,
            onClick = { onSelectSystem("home") },
            icon = { Icon(Icons.Filled.Home, contentDescription = "الرئيسية") },
            label = { Text("الرئيسية", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            modifier = Modifier.testTag("bottom_nav_home")
        )
        NavigationBarItem(
            selected = !isSettingsSelected && currentSection == AaishaSection.POS,
            onClick = { onSelectSystem("pos") },
            icon = { Icon(Icons.Filled.PointOfSale, contentDescription = "البيع") },
            label = { Text("البيع", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            modifier = Modifier.testTag("bottom_nav_pos")
        )
        NavigationBarItem(
            selected = !isSettingsSelected && currentSection == AaishaSection.PURCHASES,
            onClick = { onSelectSystem("purchases") },
            icon = { Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = "الشراء") },
            label = { Text("الشراء", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            modifier = Modifier.testTag("bottom_nav_purchases")
        )
        NavigationBarItem(
            selected = !isSettingsSelected && currentSection == AaishaSection.INVESTMENT,
            onClick = { onSelectSystem("investment") },
            icon = { Icon(Icons.Filled.Calculate, contentDescription = "الاستثمار") },
            label = { Text("الاستثمار", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            modifier = Modifier.testTag("bottom_nav_investment")
        )
        NavigationBarItem(
            selected = isSettingsSelected,
            onClick = { onSelectSystem("settings") },
            icon = { Icon(Icons.Filled.Settings, contentDescription = "الإعدادات") },
            label = { Text("الإعدادات", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            modifier = Modifier.testTag("bottom_nav_settings")
        )
    }
}

private fun playScheduledAudioOnce(
    context: Context,
    config: ScheduledAudioConfig,
    voiceManager: AaishaVoiceManager,
    onError: (String) -> Unit
) {
    if (config.useCustomAudioFile && config.audioUri.isNotBlank()) {
        try {
            MediaPlayer().apply {
                setDataSource(context, Uri.parse(config.audioUri))
                setOnCompletionListener { it.release() }
                setOnErrorListener { player, _, _ ->
                    player.release()
                    if (config.messageText.isNotBlank()) {
                        voiceManager.speakInstantReply(config.messageText, keepCommandWindowOpen = false)
                    }
                    true
                }
                prepare()
                start()
            }
            return
        } catch (e: Exception) {
            if (config.messageText.isBlank()) {
                onError("تعذر تشغيل الملف الصوتي المخصص: ${e.localizedMessage ?: "خطأ غير متوقع"}")
                return
            }
        }
    }
    if (config.messageText.isNotBlank()) {
        voiceManager.speakInstantReply(config.messageText, keepCommandWindowOpen = false)
    }
}
