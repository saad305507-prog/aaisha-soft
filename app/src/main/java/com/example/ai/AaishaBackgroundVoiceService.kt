package com.example.ai

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.TerminalLockPreferences
import com.example.data.model.AaishaConstants
import com.example.data.model.AaishaCustomer
import com.example.data.model.AaishaExpense
import com.example.data.model.AaishaSupplier
import com.example.data.model.PosCartItem
import com.example.data.remote.AaishaFirestoreRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class AaishaBackgroundVoiceService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val geminiAssistant by lazy { AaishaGeminiAssistant() }
    private val repository by lazy { AaishaFirestoreRepository(applicationContext) }
    private val lockPreferences by lazy { TerminalLockPreferences(applicationContext) }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForegroundSafely()

        val manager = AaishaVoiceBridge.obtainManager(applicationContext)
        manager.setExternalPause(false)
        manager.setAutoListenEnabled(true)
        manager.syncAndStartIfAllowed()

        serviceScope.launch {
            AaishaVoiceBridge.backgroundFallbackCommands.collect { command ->
                handleBackgroundCommand(command, manager)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_VOICE -> {
                AaishaVoiceBridge.obtainManager(applicationContext).setAutoListenEnabled(false)
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            else -> {
                val manager = AaishaVoiceBridge.obtainManager(applicationContext)
                manager.setExternalPause(false)
                manager.setAutoListenEnabled(true)
                manager.syncAndStartIfAllowed()
            }
        }
        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val manager = AaishaVoiceBridge.obtainManager(applicationContext)
        if (manager.state.value.autoListenEnabled && manager.hasRecordPermission()) {
            AaishaVoiceBridge.setUiAttached(false)
            manager.setExternalPause(false)
            manager.syncAndStartIfAllowed()
            startFromForeground(applicationContext)
        }
        super.onTaskRemoved(rootIntent)
    }

    private fun startForegroundSafely() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            101,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = Intent(this, AaishaBackgroundVoiceService::class.java).apply {
            action = ACTION_STOP_VOICE
        }
        val stopPending = PendingIntent.getService(
            this,
            102,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("المساعد الصوتي عائشة")
            .setContentText("ينفذ الأوامر الصوتية بسرعة حتى مع إغلاق التطبيق")
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(openPending)
            .addAction(0, "إيقاف الاستماع", stopPending)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "خدمة الاستماع الصوتي لعائشة",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "تتيح نداء عائشة لتنفيذ الأوامر وفتح الشاشات بسرعة حتى مع إغلاق التطبيق"
                setShowBadge(false)
                setSound(null, null)
            }
            nm.createNotificationChannel(channel)
        }
    }

    private suspend fun buildBackgroundLiveSnapshot(uid: String?): String {
        if (uid == null) {
            return "التطبيق مغلق حالياً | الحساب السحابي غير مسجل بعد"
        }
        return withTimeoutOrNull(2_500L) {
            val products = repository.fetchProducts(uid).getOrNull() ?: emptyList()
            val sales = repository.observeSales(uid).firstOrNull() ?: emptyList()
            val finance = repository.observeFinanceEntries(uid).firstOrNull() ?: emptyList()
            val expenses = repository.observeExpenses(uid).firstOrNull() ?: emptyList()
            val customers = repository.observeCustomers(uid).firstOrNull() ?: emptyList()
            val suppliers = repository.observeSuppliers(uid).firstOrNull() ?: emptyList()

            val totalSales = sales.sumOf { it.total }
            val totalIncome = finance.filter { it.kind == "income" }.sumOf { it.amount }
            val totalExpense = finance.filter { it.kind == "expense" || it.kind == "purchase" }.sumOf { it.amount }
            val treasuryNet = totalIncome - totalExpense
            val cashVault = finance.filter { it.vault == AaishaConstants.VAULT_CASH }
                .sumOf { if (it.kind == "income") it.amount else -it.amount }
            val instaVault = finance.filter { it.vault == AaishaConstants.VAULT_INSTAPAY }
                .sumOf { if (it.kind == "income") it.amount else -it.amount }
            val lowStock = products.filter { it.quantity <= it.minQuantity }
                .take(8)
                .joinToString("، ") { "${it.name} (${it.quantity})" }
            val catalogSummary = products.take(80).joinToString(" | ") {
                "${it.name}: سعر ${it.sellPrice} ج.م، رصيد ${it.quantity} (${it.warehouse})"
            }
            """
                حالة التشغيل: التطبيق مغلق وينفذ الأوامر من الخلفية
                عدد الأصناف: ${products.size} | أصناف منخفضة: ${lowStock.ifBlank { "لا يوجد" }}
                أهم الأصناف: ${catalogSummary.ifBlank { "لا توجد أصناف بعد" }}
                إجمالي المبيعات: $totalSales ج.م (${sales.size} فاتورة)
                الخزينة التلقائية الرئيسية: $treasuryNet ج.م | خزنة كاش: $cashVault ج.م | خزنة انستا باي: $instaVault ج.م
                إجمالي المصروفات المسجلة: ${expenses.sumOf { it.amount }} ج.م (${expenses.size} مصروف)
                العملاء: ${customers.size} | الموردون: ${suppliers.size}
            """.trimIndent()
        } ?: "التطبيق مغلق حالياً | المعرف السحابي متصل وجاهز لتنفيذ الأوامر السريعة"
    }

    private suspend fun handleBackgroundCommand(command: String, manager: AaishaVoiceManager) {
        val uid = Firebase.auth.currentUser?.uid
        val snapshot = buildBackgroundLiveSnapshot(uid)
        when (val res = geminiAssistant.interpretAndRespond(command, snapshot)) {
            is AaishaAiResult.Error -> {
                manager.speakInstantReply("تعذر فهم الأمر الآن، حاول مرة أخرى.")
            }
            is AaishaAiResult.Success -> {
                val d = res.decision
                when (d.actionType) {
                    "NAVIGATE" -> {
                        launchScreenInForeground(d.targetScreen)
                    }
                    "CLOSE_SCREEN" -> {
                        launchScreenInForeground("home")
                    }
                    "CLOSE_APP" -> {
                        AaishaVoiceBridge.requestCloseApp()
                    }
                    "LOCK_TERMINAL" -> {
                        lockPreferences.setLockEnabled(true)
                    }
                    "ADD_EXPENSE" -> {
                        if (uid != null && d.amount > 0.0) {
                            repository.addExpense(
                                AaishaExpense(
                                    category = "أخرى",
                                    title = d.title.ifBlank { "مصروف صوتي سريع" },
                                    amount = d.amount,
                                    vault = d.vault.takeIf { it in AaishaConstants.VAULT_TYPES }
                                        ?: AaishaConstants.VAULT_CASH,
                                    notes = "مسجل بالنداء الصوتي من الخلفية"
                                )
                            )
                        }
                    }
                    "ADD_FINANCE" -> {
                        if (uid != null && d.amount > 0.0) {
                            val kind = if (d.financeKind == "income") "income" else "expense"
                            repository.addFinanceEntry(
                                kind = kind,
                                title = d.title.ifBlank { "قيد صوتي" },
                                amount = d.amount,
                                partyName = d.partyName,
                                notes = "مسجل بالنداء الصوتي من الخلفية",
                                vault = d.vault.takeIf { it in AaishaConstants.VAULT_TYPES }
                                    ?: AaishaConstants.VAULT_MAIN_AUTO
                            )
                        }
                    }
                    "ADD_CUSTOMER" -> {
                        val name = d.partyName.ifBlank { d.title }
                        if (uid != null && name.isNotBlank()) {
                            repository.saveCustomer(
                                AaishaCustomer(
                                    code = "",
                                    name = name,
                                    phone = d.phone,
                                    pricingType = "قطاعي"
                                ),
                                isEdit = false
                            )
                        }
                    }
                    "ADD_SUPPLIER" -> {
                        val name = d.partyName.ifBlank { d.title }
                        if (uid != null && name.isNotBlank()) {
                            repository.saveSupplier(
                                AaishaSupplier(
                                    code = "",
                                    name = name,
                                    phone = d.phone
                                ),
                                isEdit = false
                            )
                        }
                    }
                    "QUICK_SALE" -> {
                        if (uid != null && d.productQuery.isNotBlank()) {
                            val prods = repository.fetchProducts(uid).getOrNull() ?: emptyList()
                            val matched = prods.firstOrNull { it.matchesCodeOrName(d.productQuery.trim()) }
                            if (matched != null) {
                                val qty = d.quantity.coerceAtLeast(1.0)
                                val custName = d.partyName.ifBlank { "عميل نقدي" }
                                repository.completePosSale(
                                    customerName = custName,
                                    paymentType = "كاش",
                                    cartItems = listOf(PosCartItem(matched, qty)),
                                    discount = 0.0,
                                    vault = AaishaConstants.VAULT_CASH
                                )
                            } else {
                                launchScreenInForeground("pos")
                            }
                        }
                    }
                }
                manager.speakInstantReply(d.spokenReply, keepCommandWindowOpen = false)
            }
        }
    }

    private fun launchScreenInForeground(targetScreen: String) {
        AaishaVoiceBridge.postPendingNavScreen(targetScreen)
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_TARGET_SCREEN, targetScreen)
        }
        runCatching { startActivity(intent) }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val EXTRA_TARGET_SCREEN = "extra_target_screen"
        private const val ACTION_STOP_VOICE = "com.example.ai.ACTION_STOP_VOICE"
        private const val CHANNEL_ID = "aaisha_voice_channel"
        private const val NOTIFICATION_ID = 4102

        fun startFromForeground(context: Context) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
            val intent = Intent(context, AaishaBackgroundVoiceService::class.java)
            runCatching {
                ContextCompat.startForegroundService(context, intent)
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, AaishaBackgroundVoiceService::class.java))
            }
        }
    }
}
