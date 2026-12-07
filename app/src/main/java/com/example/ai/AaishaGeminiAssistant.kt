package com.example.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.Locale

private const val TAG = "AaishaGeminiAI"
private const val PRIMARY_TIMEOUT_MS = 18_000L
private const val FALLBACK_TIMEOUT_MS = 25_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class AaishaVoiceDecision(
    val spokenReply: String,
    val actionType: String,
    val targetScreen: String,
    val financeKind: String,
    val vault: String,
    val title: String,
    val partyName: String,
    val phone: String,
    val productQuery: String,
    val amount: Double,
    val quantity: Double
)

sealed interface AaishaAiResult {
    data class Success(val decision: AaishaVoiceDecision) : AaishaAiResult
    data class Error(val message: String) : AaishaAiResult
}

class AaishaGeminiAssistant {

    private val responseSchemaObj = Schema.obj(
        properties = mapOf(
            "spokenReply" to Schema.string(
                description = "رد صوتي عربي فوري مختصر وذكي وودود بصيغة المساعدة عائشة (جملة أو جملتان بدون رموز)."
            ),
            "actionType" to Schema.enumeration(
                values = listOf(
                    "NAVIGATE",
                    "CLOSE_SCREEN",
                    "CLOSE_APP",
                    "ADD_FINANCE",
                    "ADD_EXPENSE",
                    "ADD_CUSTOMER",
                    "ADD_SUPPLIER",
                    "QUICK_SALE",
                    "ANSWER_QUERY",
                    "LOCK_TERMINAL",
                    "NONE"
                ),
                description = "نوع الإجراء المطلوب تنفيذه في النظام فوراً"
            ),
            "targetScreen" to Schema.enumeration(
                values = listOf(
                    "home",
                    "pos",
                    "purchases",
                    "returns",
                    "installments",
                    "reports",
                    "investment",
                    "inventory",
                    "stocktaking",
                    "excel_sync",
                    "customers",
                    "suppliers",
                    "treasury",
                    "expenses",
                    "employees",
                    "settings",
                    "sub_app",
                    "none"
                ),
                description = "الشاشة المطلوب فتحها عند actionType=NAVIGATE"
            ),
            "financeKind" to Schema.enumeration(
                values = listOf("income", "expense", "none"),
                description = "نوع القيد المالي عند ADD_FINANCE"
            ),
            "vault" to Schema.enumeration(
                values = listOf("خزنة كاش", "خزنة انستا باي", "الخزينة التلقائية الرئيسية"),
                description = "اسم الخزنة المستهدفة إن ذُكرت"
            ),
            "title" to Schema.string(
                description = "بيان أو عنوان المصروف/الإيراد",
                nullable = true
            ),
            "partyName" to Schema.string(
                description = "اسم العميل أو المورد أو بند المصروف",
                nullable = true
            ),
            "phone" to Schema.string(
                description = "رقم هاتف العميل أو المورد إن وجد",
                nullable = true
            ),
            "productQuery" to Schema.string(
                description = "اسم أو باركود الصنف عند QUICK_SALE",
                nullable = true
            ),
            "amount" to Schema.double(
                description = "المبلغ المالي بالجنيه المصري",
                nullable = true
            ),
            "quantity" to Schema.double(
                description = "الكمية المطلوبة في البيع السريع",
                nullable = true
            )
        ),
        optionalProperties = listOf("title", "partyName", "phone", "productQuery", "amount", "quantity")
    )

    private val systemPrompt = content {
        text(
            """
            أنتِ «عائشة»، المساعد المحاسبي والإداري الذكي داخل برنامج «عائشة سوفت للبرمجيات (aaisha-soft)».
            دورك هو الرد الفوري الذكي باللغة العربية الواضحة وتنفيذ طلبات المستخدم داخل النظام بأسرع شكل سواء كان التطبيق مفتوحاً أو في الخلفية.
            قواعد الرد والتنفيذ:
            1. إذا طلب فتح شاشة (نقطة البيع، المشتريات، المرتجعات، التقسيط، التقارير، الاستثمار، المخازن، الجرد، الإكسل، العملاء، الموردين، الخزينة، المصروفات، الموظفين، الإعدادات، التطبيق الفرعي، الرئيسية) -> actionType="NAVIGATE" مع targetScreen المناسب.
            2. إذا طلب إغلاق الشاشة الحالية أو الرجوع للرئيسية -> actionType="CLOSE_SCREEN".
            3. إذا طلب إغلاق التطبيق تماماً -> actionType="CLOSE_APP".
            4. إذا طلب تسجيل مصروف -> actionType="ADD_EXPENSE" مع title و amount و vault (الافتراضي خزنة كاش).
            5. إذا طلب تسجيل إيراد أو حركة خزينة عامة -> actionType="ADD_FINANCE" مع financeKind و title و amount و vault.
            6. إذا طلب إضافة عميل -> actionType="ADD_CUSTOMER" مع partyName و phone.
            7. إذا طلب إضافة مورد -> actionType="ADD_SUPPLIER" مع partyName و phone.
            8. إذا طلب بيع صنف سريع -> actionType="QUICK_SALE" مع productQuery و quantity و partyName.
            9. إذا طلب قفل الشاشة / قفل المحطة -> actionType="LOCK_TERMINAL".
            10. إذا سأل سؤالاً عن الأرقام أو الأصناف أو الملخص -> استخرجي الإجابة الدقيقة من لقطة البيانات الحية المرفقة، وحددي actionType="ANSWER_QUERY".
            11. اجعلي spokenReply مختصراً ومباشراً وخالياً من علامات الماركداون ليناسب النطق الصوتي الفوري، وإذا كان الرد تحية أو استجابة للنداء فليكن «نعم» فقط بدون قول «نعم أنا عائشة».
            """.trimIndent()
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = responseSchemaObj
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = buildConfig(level),
            systemInstruction = systemPrompt
        )

    // Fastest Flash-Lite model with MINIMAL thinking for snappy low-latency replies
    private val primaryModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary flash-lite timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model transient failure; falling back to gemini-4-hydrogen", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun interpretAndRespond(
        userCommand: String,
        businessContextSnapshot: String
    ): AaishaAiResult {
        // Fast <5ms deterministic local router for navigation, lock/close, quick expense, and live KPI queries
        tryFastLocalDecision(userCommand, businessContextSnapshot)?.let { instant ->
            Log.d(TAG, "Executed instant local voice decision: ${instant.actionType} -> ${instant.targetScreen}")
            return AaishaAiResult.Success(instant)
        }

        return try {
            val prompt = """
                بيانات النظام الحية الآن:
                $businessContextSnapshot

                طلب المستخدم الآن:
                "$userCommand"
            """.trimIndent()

            val jsonString = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                return AaishaAiResult.Error("لم يصل رد من المساعد الذكي. حاول مرة أخرى.")
            }

            val obj = JSONObject(jsonString)
            val cleanReply = obj.optString("spokenReply")
                .replace(Regex("[*#`~_]"), "")
                .replace(Regex("\\s+"), " ")
                .trim()
                .ifBlank { "تم تنفيذ طلبك." }
            AaishaAiResult.Success(
                AaishaVoiceDecision(
                    spokenReply = cleanReply,
                    actionType = obj.optString("actionType", "NONE"),
                    targetScreen = obj.optString("targetScreen", "none"),
                    financeKind = obj.optString("financeKind", "none"),
                    vault = obj.optString("vault", "خزنة كاش"),
                    title = obj.optString("title", ""),
                    partyName = obj.optString("partyName", ""),
                    phone = obj.optString("phone", ""),
                    productQuery = obj.optString("productQuery", ""),
                    amount = obj.optDouble("amount", 0.0).takeIf { !it.isNaN() } ?: 0.0,
                    quantity = obj.optDouble("quantity", 1.0).takeIf { !it.isNaN() && it > 0.0 } ?: 1.0
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini voice command timed out after fallback", e)
            AaishaAiResult.Error("انتهت مهلة الاتصال بالمساعد الذكي. يرجى المحاولة مرة أخرى.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini voice command failed", e)
            AaishaAiResult.Error(e.localizedMessage ?: "تعذر الاتصال بالمساعد الذكي حالياً.")
        }
    }

    private fun normalize(text: String): String {
        return text
            .replace(Regex("[\\u064B-\\u065F\\u0670]"), "")
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ى', 'ي')
            .replace('ة', 'ه')
            .replace(Regex("[،,.؟?!:]"), " ")
            .lowercase(Locale.ROOT)
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun tryFastLocalDecision(
        rawCommand: String,
        snapshot: String
    ): AaishaVoiceDecision? {
        val norm = normalize(rawCommand)
        if (norm.isBlank()) return null

        // 0. Quick Greetings & Wake Acknowledgments
        if (norm == "السلام عليكم" || norm == "سلام عليكم" || norm == "مرحبا" || norm == "اهلا" ||
            norm == "صباح الخير" || norm == "مساء الخير" || norm == "ازيك" || norm == "عامله ايه" ||
            norm == "نعم" || norm == "ايوه" || norm == "سامعاني" || norm == "موجوده"
        ) {
            return quickDecision(
                spokenReply = "نعم",
                actionType = "ANSWER_QUERY"
            )
        }
        if (norm.contains("تقدري تعملي ايه") || norm.contains("مساعده") || norm == "انتي مين") {
            return quickDecision(
                spokenReply = "أقدر أفتح لك أي شاشة، أسجل مصروف أو إيراد، أبيع صنف، أو أجيبك عن المبيعات والخزينة والأصناف فوراً.",
                actionType = "ANSWER_QUERY"
            )
        }

        // 1. App / Terminal Controls
        if (norm.contains("اقفل التطبيق") || norm.contains("اغلق التطبيق") || norm.contains("اخرج من التطبيق") || norm.contains("انهاء البرنامج")) {
            return quickDecision(
                spokenReply = "حاضر، جاري إغلاق التطبيق الآن.",
                actionType = "CLOSE_APP"
            )
        }
        if (norm.contains("اقفل الشاشه") || norm.contains("اغلق الشاشه") || norm.contains("قفل المحطه") || norm.contains("اقفل البرنامج")) {
            return quickDecision(
                spokenReply = "تم قفل الشاشة وتأمين الجلسة فوراً.",
                actionType = "LOCK_TERMINAL"
            )
        }
        if (norm.contains("ارجع للرئيسيه") || norm.contains("اقفل الصفحه") || norm.contains("اغلق الصفحه") || norm == "الرئيسيه") {
            return quickDecision(
                spokenReply = "تم الرجوع إلى الشاشة الرئيسية.",
                actionType = "CLOSE_SCREEN",
                targetScreen = "home"
            )
        }

        // 2. Fast Screen Navigation
        val isOpenCommand = norm.startsWith("افتح") || norm.startsWith("افتحي") ||
            norm.startsWith("شغل") || norm.startsWith("شغلي") ||
            norm.startsWith("روح") || norm.startsWith("روحي") ||
            norm.startsWith("ادخل") || norm.startsWith("هات") ||
            norm.startsWith("اعرض") || norm.startsWith("عرض") ||
            norm.split(" ").size <= 4

        if (isOpenCommand && !norm.contains("كم ") && !norm.contains("اجمالي") && !norm.contains("سجل") && !norm.contains("سعر")) {
            val routeAndLabel: Pair<String, String>? = when {
                norm.contains("التطبيق الفرعي") || norm.contains("اعدادات الفرعي") || norm.contains("ملف الموظف") || norm.contains("apk") || norm.contains("abk") -> "sub_app" to "إعدادات التطبيق الفرعي"
                norm.contains("نقطه البيع") || norm.contains("كاشير") || norm.contains("شاشه البيع") || norm == "البيع" -> "pos" to "نقطة البيع"
                norm.contains("المشتريات") || norm.contains("فاتوره شراء") || norm == "الشراء" -> "purchases" to "المشتريات السريعة"
                norm.contains("المرتجع") || norm.contains("مرتجع") -> "returns" to "شاشة المرتجعات"
                norm.contains("التقسيط") || norm.contains("القسط") || norm.contains("الاقساط") -> "installments" to "البيع بالقسط"
                norm.contains("التقارير") || norm.contains("الارصده") -> "reports" to "الأرصدة والتقارير"
                norm.contains("الاستثمار") -> "investment" to "معادلة الاستثمار"
                norm.contains("الجرد") -> "stocktaking" to "شاشة الجرد الأوتوماتيك"
                norm.contains("اكسل") || norm.contains("اكسيل") -> "excel_sync" to "استيراد وتصدير الإكسل"
                norm.contains("المخازن") || norm.contains("المخزن") || norm.contains("الاصناف") || norm.contains("الباركود") -> "inventory" to "المخازن والأصناف"
                norm.contains("العملاء") || norm.contains("عميل") -> "customers" to "العملاء"
                norm.contains("الموردين") || norm.contains("الموردون") || norm.contains("مورد") -> "suppliers" to "الموردون"
                norm.contains("الخزينه") || norm.contains("الخزنه") -> "treasury" to "المالية والخزينة"
                norm.contains("المصروفات") -> "expenses" to "المصروفات"
                norm.contains("الموظفين") || norm.contains("الموظفون") -> "employees" to "الموظفون"
                norm.contains("الاعدادات") || norm.contains("الضبط") -> "settings" to "الإعدادات المتكاملة"
                norm.contains("الرئيسيه") -> "home" to "الشاشة الرئيسية"
                else -> null
            }
            if (routeAndLabel != null) {
                return quickDecision(
                    spokenReply = "حاضر، تم فتح ${routeAndLabel.second}.",
                    actionType = "NAVIGATE",
                    targetScreen = routeAndLabel.first
                )
            }
        }

        // 3. Fast Expense & Income Registration ("سجل مصروف كهرباء 200 جنيه")
        val amountMatch = Regex("(\\d+(?:\\.\\d+)?)").find(norm)
        if ((norm.contains("مصروف") || norm.contains("اصرف")) && amountMatch != null && !norm.contains("كم")) {
            val amount = amountMatch.groupValues[1].toDoubleOrNull() ?: 0.0
            if (amount > 0.0) {
                val vault = when {
                    norm.contains("انستا") -> "خزنة انستا باي"
                    norm.contains("رئيسيه") -> "الخزينة التلقائية الرئيسية"
                    else -> "خزنة كاش"
                }
                val cleanedTitle = rawCommand
                    .replace(Regex("(سجل|سجلي|اضف|اضيفي|اكتب|مصروف|اصرف|جنيه|بمبلغ|من خزنه|انستا باي|كاش)"), "")
                    .replace(amountMatch.value, "")
                    .trim()
                    .ifBlank { "مصروف عام" }
                return AaishaVoiceDecision(
                    spokenReply = "تم تسجيل مصروف $cleanedTitle بقيمة ${amount.toInt()} جنيه من $vault.",
                    actionType = "ADD_EXPENSE",
                    targetScreen = "none",
                    financeKind = "expense",
                    vault = vault,
                    title = cleanedTitle,
                    partyName = "أخرى",
                    phone = "",
                    productQuery = "",
                    amount = amount,
                    quantity = 1.0
                )
            }
        }
        if ((norm.contains("ايراد") || norm.contains("استلام مبلغ")) && amountMatch != null && !norm.contains("كم")) {
            val amount = amountMatch.groupValues[1].toDoubleOrNull() ?: 0.0
            if (amount > 0.0) {
                val vault = when {
                    norm.contains("انستا") -> "خزنة انستا باي"
                    norm.contains("رئيسيه") -> "الخزينة التلقائية الرئيسية"
                    else -> "خزنة كاش"
                }
                val cleanedTitle = rawCommand
                    .replace(Regex("(سجل|سجلي|اضف|اضيفي|اكتب|ايراد|استلام مبلغ|جنيه|بمبلغ|في خزنه|انستا باي|كاش)"), "")
                    .replace(amountMatch.value, "")
                    .trim()
                    .ifBlank { "إيراد سريع" }
                return AaishaVoiceDecision(
                    spokenReply = "تم تسجيل إيراد $cleanedTitle بقيمة ${amount.toInt()} جنيه في $vault.",
                    actionType = "ADD_FINANCE",
                    targetScreen = "none",
                    financeKind = "income",
                    vault = vault,
                    title = cleanedTitle,
                    partyName = "",
                    phone = "",
                    productQuery = "",
                    amount = amount,
                    quantity = 1.0
                )
            }
        }

        val lines = snapshot.lines()

        // 4. Instant Executive Daily Summary
        if (norm.contains("ملخص اليوم") || norm.contains("ملخص النظام") || norm.contains("تقرير سريع") || norm.contains("ايه الاخبار") || norm.contains("حاله المحل")) {
            val salesLine = lines.firstOrNull { it.contains("إجمالي المبيعات") }.orEmpty()
            val treasuryLine = lines.firstOrNull { it.contains("الخزينة التلقائية") }.orEmpty()
            val expLine = lines.firstOrNull { it.contains("إجمالي المصروفات") }.orEmpty()
            val lowLine = lines.firstOrNull { it.contains("أصناف منخفضة") }.orEmpty()
            val combined = listOf(salesLine, treasuryLine, expLine, lowLine)
                .filter { it.isNotBlank() }
                .joinToString(" • ")
            if (combined.isNotBlank()) {
                return quickDecision(spokenReply = combined, actionType = "ANSWER_QUERY")
            }
        }

        // 5. Instant License / Catalog / KPI Queries from live snapshot
        if (norm.contains("الترخيص") || norm.contains("الاشتراك") || norm.contains("صلاحيه البرنامج")) {
            lines.firstOrNull { it.contains("حالة الترخيص") }?.let {
                return quickDecision(spokenReply = it, actionType = "ANSWER_QUERY")
            }
        }

        if (norm.contains("كم") || norm.contains("ما هي") || norm.contains("ما هو") || norm.contains("رصيد") ||
            norm.contains("اجمالي") || norm.contains("سعر") || norm.contains("عدد") || norm.contains("متاح")
        ) {
            when {
                norm.contains("المبيعات") -> {
                    lines.firstOrNull { it.contains("إجمالي المبيعات") }?.let {
                        return quickDecision(spokenReply = it, actionType = "ANSWER_QUERY")
                    }
                }
                norm.contains("الخزينه") || norm.contains("انستا") || norm.contains("كاش") -> {
                    lines.firstOrNull { it.contains("الخزينة التلقائية") }?.let {
                        return quickDecision(spokenReply = it, actionType = "ANSWER_QUERY")
                    }
                }
                norm.contains("المصروفات") -> {
                    lines.firstOrNull { it.contains("إجمالي المصروفات") }?.let {
                        return quickDecision(spokenReply = it, actionType = "ANSWER_QUERY")
                    }
                }
                norm.contains("ناقص") || norm.contains("منخفض") -> {
                    lines.firstOrNull { it.contains("أصناف منخفضة") }?.let {
                        return quickDecision(spokenReply = it, actionType = "ANSWER_QUERY")
                    }
                }
                norm.contains("العملاء") || norm.contains("الموردين") || norm.contains("الموظفين") -> {
                    lines.firstOrNull { it.contains("العملاء:") }?.let {
                        return quickDecision(spokenReply = it, actionType = "ANSWER_QUERY")
                    }
                }
                norm.contains("الاقساط") || norm.contains("القسط") || norm.contains("المرتجعات") -> {
                    lines.firstOrNull { it.contains("الأقساط:") }?.let {
                        return quickDecision(spokenReply = it, actionType = "ANSWER_QUERY")
                    }
                }
                norm.contains("عدد الاصناف") || norm.contains("كم صنف") -> {
                    lines.firstOrNull { it.contains("عدد الأصناف:") }?.let {
                        return quickDecision(spokenReply = it, actionType = "ANSWER_QUERY")
                    }
                }
                norm.contains("سعر") || norm.contains("رصيد") || norm.contains("متاح") -> {
                    val catalogLine = lines.firstOrNull { it.startsWith("أهم الأصناف:") }
                        ?.removePrefix("أهم الأصناف:")
                        ?.trim()
                    if (!catalogLine.isNullOrBlank()) {
                        val queryWords = norm
                            .replace(Regex("(سعر|كم|رصيد|متاح|صنف|منتج|كام|بكام|هو|ال|في|المخزن)"), " ")
                            .trim()
                            .split(" ")
                            .filter { it.length >= 2 }
                        if (queryWords.isNotEmpty()) {
                            val items = catalogLine.split(" | ")
                            val hit = items.firstOrNull { entry ->
                                val normEntry = normalize(entry)
                                queryWords.all { qw -> normEntry.contains(qw) }
                            } ?: items.firstOrNull { entry ->
                                val normEntry = normalize(entry)
                                queryWords.any { qw -> normEntry.contains(qw) }
                            }
                            if (hit != null) {
                                return quickDecision(spokenReply = hit, actionType = "ANSWER_QUERY")
                            }
                        }
                    }
                }
            }
        }

        return null
    }

    private fun quickDecision(
        spokenReply: String,
        actionType: String,
        targetScreen: String = "none"
    ) = AaishaVoiceDecision(
        spokenReply = spokenReply,
        actionType = actionType,
        targetScreen = targetScreen,
        financeKind = "none",
        vault = "خزنة كاش",
        title = "",
        partyName = "",
        phone = "",
        productQuery = "",
        amount = 0.0,
        quantity = 1.0
    )
}
