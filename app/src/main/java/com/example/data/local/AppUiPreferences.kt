package com.example.data.local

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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Context.uiAndSecurityDataStore: DataStore<Preferences> by preferencesDataStore(name = "aaisha_ui_security_prefs")

data class ThemePresetOption(
    val id: String,
    val name: String,
    val primaryHex: Long,
    val accentHex: Long,
    val darkByDefault: Boolean
)

object AaishaThemePresets {
    val ALL = listOf(
        ThemePresetOption("royal_blue", "الأزرق الملكي", 0xFF1D4ED8, 0xFFF59E0B, false),
        ThemePresetOption("emerald_pro", "الزمردي التجاري", 0xFF047857, 0xFFF59E0B, false),
        ThemePresetOption("luxury_dark", "الليلي الفاخر", 0xFF3B82F6, 0xFFFBBF24, true),
        ThemePresetOption("gold_executive", "الذهبي المحاسبي", 0xFFB45309, 0xFF059669, false),
        ThemePresetOption("indigo_modern", "البنفسجي العصري", 0xFF4F46E5, 0xFF10B981, false),
        ThemePresetOption("slate_calm", "الرمادي الهادئ", 0xFF334155, 0xFF0EA5E9, false)
    )
}

data class AppUiAppearance(
    val presetId: String = "royal_blue",
    val darkTheme: Boolean = false,
    val primaryHex: Long = 0xFF1D4ED8,
    val accentHex: Long = 0xFFF59E0B,
    val cornerRadiusDp: Int = 16, // 8 | 16 | 24
    val fontScale: Float = 1.0f, // 0.92f | 1.0f | 1.12f
    val autoListenEnabled: Boolean = true
)

data class LoginBannerConfig(
    val enabled: Boolean = true,
    val title: String = "عائشة سوفت للبرمجيات",
    val subtitle: String = "ثقة - امان - سرعة - محاسب ذكي ومطور",
    val phone: String = "01030550754",
    val whatsapp: String = "01030550754",
    val address: String = "",
    val facebookUrl: String = "",
    val telegramChannelUrl: String = "",
    val promoText: String = "حلول متكاملة لإدارة المحلات والمخازن والحسابات",
    val styleId: String = "royal" // royal | emerald | gold | night
)

object HomeCardThemeOptions {
    val DISPLAY_MODES = listOf("شبكة مصغرة", "شبكة متوازنة", "قائمة مضغوطة")
    val CARD_STYLES = listOf("ملون زاهي", "ديجيتال نيون", "زجاجي حديث")
    val COLOR_PALETTES = listOf(
        "ألوان متعددة زاهية",
        "أزرق وزمردي",
        "تركواز وأرجواني",
        "ذهبي وداكن"
    )
    val AUDIO_INTERVALS_MINUTES = listOf(5, 10, 15, 30, 60)
}

data class HomeCardThemeConfig(
    val displayMode: String = "شبكة متوازنة",
    val cardStyle: String = "ملون زاهي",
    val colorPalette: String = "ألوان متعددة زاهية"
)

data class ScheduledAudioConfig(
    val enabled: Boolean = false,
    val messageText: String = "تنبيه دوري: مراجعة الكاشير وأرصدة الأصناف منخفضة المخزون",
    val intervalMinutes: Int = 15,
    val audioUri: String = "",
    val useCustomAudioFile: Boolean = false
)

data class DeveloperUpdatePolicy(
    val latestVersionName: String = "12.6.0",
    val minSupportedVersionCode: Int = 1,
    val forceUpdate: Boolean = false,
    val releaseNotes: String = "تحديث عائشة سوفت v12.6: سلات ثابتة، باركود ورقي تلقائي، ومعادلة استثمار موحدة.",
    val strictSignatureCheck: Boolean = true,
    val smartAutoCheck: Boolean = true,
    val lastCheckedAtMillis: Long = 0L
)

data class InstallmentPolicySettings(
    val defaultInterestRate: Double = 15.0,
    val minDownPaymentPercent: Double = 20.0,
    val defaultLateFeePercent: Double = 5.0,
    val defaultGraceDays: Int = 3
)

data class InvestmentInputsState(
    val baseCapital: Double = 10000.0,
    val additionalCapital: Double = 0.0,
    val fixedAssets: Double = 0.0,
    val operatingMonthlyCost: Double = 1500.0,
    val withdrawals: Double = 0.0
)

data class DeveloperFirewallConfig(
    val firewallEnabled: Boolean = true,
    val sqlXssSanitizeEnabled: Boolean = true,
    val bruteForceGuardEnabled: Boolean = true,
    val maxFailedAttempts: Int = 5,
    val lockoutSeconds: Int = 60,
    val rootTamperCheckEnabled: Boolean = true,
    val idleLockShieldEnabled: Boolean = true,
    val failedLoginAttempts: Int = 0,
    val lockoutUntilMillis: Long = 0L,
    val lastScanScore: Int = 100,
    val lastScanReport: String = "جدار الحماية نشط — لم يتم رصد أي اختراقات",
    val lastScanAtMillis: Long = 0L
)

object CompanyEmblemStyles {
    const val CIRCLE_SMALL = "دائري صغير (48px)"
    const val CIRCLE_LARGE = "دائري كبير (84px)"
    const val SQUARE_SHARP = "مربع حاد (64px)"
    const val SQUARE_ROUNDED = "مربع بزوايا ناعمة (72px)"
    const val WIDE_RECT = "مستطيل عريض (140×56px)"

    val ALL = listOf(
        CIRCLE_SMALL,
        CIRCLE_LARGE,
        SQUARE_SHARP,
        SQUARE_ROUNDED,
        WIDE_RECT
    )
}

data class CompanyProfileSettings(
    val companyName: String = "عائشة سوفت للبرمجيات",
    val address: String = "",
    val phone1: String = "01030550754",
    val phone2: String = "",
    val email: String = "",
    val invoiceFooterNotes: String = "شكراً لتعاملكم معنا • تطبق الشروط والأحكام",
    val activity: String = "",
    val commercialRegister: String = "",
    val taxCard: String = "",
    val logoPath: String = "",
    val emblemPath: String = "",
    val emblemShapeStyle: String = CompanyEmblemStyles.CIRCLE_SMALL,
    val showCompanyNameInPrint: Boolean = true,
    val showAddressInPrint: Boolean = true,
    val showPhone1InPrint: Boolean = true,
    val showPhone2InPrint: Boolean = true,
    val showEmailInPrint: Boolean = true,
    val showFooterNotesInPrint: Boolean = true,
    val showActivityInPrint: Boolean = true,
    val showCommercialRegisterInPrint: Boolean = true,
    val showTaxCardInPrint: Boolean = true,
    val showLogoInPrint: Boolean = true,
    val showEmblemInPrint: Boolean = true
)

data class SubAppSellerAccount(
    val id: String = "",
    val slot: Int = 1,
    val sellerName: String = "",
    val phone: String = "",
    val warehouseScope: String = "المخزن الفرعي",
    val trackEmployee: Boolean = true,
    val miniChatMedia: Boolean = true,
    val deviceControl: Boolean = true,
    val voiceAlert3x: Boolean = true,
    val enabled: Boolean = true,
    val screenLocked: Boolean = false,
    val allowDiscount: Boolean = true,
    val maxDiscountPercent: Double = 25.0,
    val allowReturns: Boolean = true,
    val showCostProfit: Boolean = false,
    val showDebt: Boolean = true,
    val deviceStatus: String = "active", // active | frozen | off
    val linkedEmployeeId: String = "",
    val linkedEmployeeCode: String = "",
    val jobTitle: String = "",
    val department: String = "",
    val nationalId: String = "",
    val netSalary: Double = 0.0,
    val employeeStatus: String = "",
    val roleType: String = "بائع"
)

data class SubAppSyncLog(
    val id: String = "",
    val direction: String = "sent", // sent | received
    val dataScope: String = "المخزن الفرعي",
    val detail: String = "",
    val atIso: String = "",
    val checked: Boolean = false
)

data class SubAppSettings(
    val activationSerial: String = "",
    val serverProtocol: String = "MQTT Broker + Client (EMQX / Mosquitto) + REST API / WebSockets (Node.js / FastAPI)",
    val brokerUri: String = "mqtts://emqx.aaisha-soft.local:8883",
    val autoLinked: Boolean = false,
    val assignedWarehouse: String = "مخزن فرعي المحل",
    val masterServicesEnabled: Boolean = true,
    val allowSales: Boolean = true,
    val allowPurchases: Boolean = true,
    val allowReturns: Boolean = true,
    val allowPrices: Boolean = true,
    val allowSafe: Boolean = true,
    val allowReports: Boolean = true,
    val allowSubWarehouseOnly: Boolean = true,
    val allowUpdates: Boolean = true,
    val updateVersionCode: Int = 2,
    val updateVersionName: String = "2.0-seller",
    val updateNotes: String = "",
    val syncBulkMode: Boolean = true,
    val selectedScope: String = "المخزن الفرعي",
    val wirelessIntercomEnabled: Boolean = true,
    val voiceRepeat3xEnabled: Boolean = true,
    val whatsappIntegrationEnabled: Boolean = true,
    val lastAlertMessage: String = "تنبيه فوري من الإدارة للفرعي"
) {
    fun allowedSystemsList(): List<String> = buildList {
        if (!masterServicesEnabled) return emptyList()
        if (allowSales) add("مبيعات")
        if (allowPurchases) add("مشتريات")
        if (allowReturns) add("مرتجعات")
        if (allowPrices) add("أسعار")
        if (allowSafe) add("خزنة")
        if (allowReports) add("تقارير")
        if (allowSubWarehouseOnly) add("المخزن الفرعي فقط")
    }
}

data class PrinterConfigSettings(
    val printType: String = "حراري 80mm",
    val connectionMode: String = "نظام الطباعة",
    val printerDeviceName: String = "",
    val qualityScale: Float = 2.0f,
    val printWidthPx: Int = 500,
    val fontSizePt: Int = 14,
    val copiesCount: Int = 1,
    val templateNumber: Int = 1,
    val aiStyleName: String = "العصري الذكي"
)

data class WebRtcVoiceSettings(
    val liveStreamEnabled: Boolean = true,
    val bargeInEnabled: Boolean = true,
    val noiseSuppressionEnabled: Boolean = true,
    val streamQuality: String = "LOW_LATENCY"
)

class AppUiPreferences(private val context: Context) {

    private object Keys {
        val THEME_PRESET = stringPreferencesKey("ui_theme_preset")
        val DARK_THEME = booleanPreferencesKey("ui_dark_theme")
        val PRIMARY_HEX = longPreferencesKey("ui_primary_hex")
        val ACCENT_HEX = longPreferencesKey("ui_accent_hex")
        val CORNER_DP = intPreferencesKey("ui_corner_dp")
        val FONT_SCALE = doublePreferencesKey("ui_font_scale")
        val VOICE_AUTO_LISTEN = booleanPreferencesKey("voice_auto_listen_v1")

        val BANNER_ENABLED = booleanPreferencesKey("banner_enabled")
        val BANNER_TITLE = stringPreferencesKey("banner_title")
        val BANNER_SUBTITLE = stringPreferencesKey("banner_subtitle")
        val BANNER_PHONE = stringPreferencesKey("banner_phone")
        val BANNER_WHATSAPP = stringPreferencesKey("banner_whatsapp")
        val BANNER_ADDRESS = stringPreferencesKey("banner_address")
        val BANNER_FACEBOOK = stringPreferencesKey("banner_facebook")
        val BANNER_TELEGRAM = stringPreferencesKey("banner_telegram")
        val BANNER_PROMO = stringPreferencesKey("banner_promo")
        val BANNER_STYLE = stringPreferencesKey("banner_style")

        val HOME_CARD_DISPLAY_MODE = stringPreferencesKey("home_card_display_mode")
        val HOME_CARD_STYLE = stringPreferencesKey("home_card_style")
        val HOME_CARD_PALETTE = stringPreferencesKey("home_card_palette")

        val AUDIO_SCHED_ENABLED = booleanPreferencesKey("audio_sched_enabled")
        val AUDIO_SCHED_TEXT = stringPreferencesKey("audio_sched_text")
        val AUDIO_SCHED_INTERVAL_MIN = intPreferencesKey("audio_sched_interval_min")
        val AUDIO_SCHED_URI = stringPreferencesKey("audio_sched_uri")
        val AUDIO_SCHED_USE_FILE = booleanPreferencesKey("audio_sched_use_file")

        val CUSTOM_ORIGINS_JSON = stringPreferencesKey("custom_origin_countries_json")

        val UPD_LATEST_VERSION = stringPreferencesKey("upd_latest_version")
        val UPD_MIN_CODE = intPreferencesKey("upd_min_code")
        val UPD_FORCE = booleanPreferencesKey("upd_force")
        val UPD_NOTES = stringPreferencesKey("upd_notes")
        val UPD_STRICT = booleanPreferencesKey("upd_strict")
        val UPD_SMART = booleanPreferencesKey("upd_smart")
        val UPD_LAST_CHECK = longPreferencesKey("upd_last_check")

        val INST_INTEREST = doublePreferencesKey("inst_interest")
        val INST_MIN_DOWN = doublePreferencesKey("inst_min_down")
        val INST_LATE_FEE = doublePreferencesKey("inst_late_fee")
        val INST_GRACE_DAYS = intPreferencesKey("inst_grace_days")

        val INV_ADDITIONAL = doublePreferencesKey("inv_additional")
        val INV_FIXED_ASSETS = doublePreferencesKey("inv_fixed_assets")
        val INV_OPERATING = doublePreferencesKey("inv_operating")
        val INV_WITHDRAWALS = doublePreferencesKey("inv_withdrawals")

        val FW_ENABLED = booleanPreferencesKey("fw_enabled")
        val FW_SQL_XSS = booleanPreferencesKey("fw_sql_xss")
        val FW_BRUTE_FORCE = booleanPreferencesKey("fw_brute_force")
        val FW_MAX_ATTEMPTS = intPreferencesKey("fw_max_attempts")
        val FW_LOCKOUT_SEC = intPreferencesKey("fw_lockout_sec")
        val FW_ROOT_CHECK = booleanPreferencesKey("fw_root_check")
        val FW_IDLE_SHIELD = booleanPreferencesKey("fw_idle_shield")
        val FW_FAILED_COUNT = intPreferencesKey("fw_failed_count")
        val FW_LOCKOUT_UNTIL = longPreferencesKey("fw_lockout_until")
        val FW_LAST_SCORE = intPreferencesKey("fw_last_score")
        val FW_LAST_REPORT = stringPreferencesKey("fw_last_report")
        val FW_LAST_SCAN_AT = longPreferencesKey("fw_last_scan_at")
        val ACTIVE_OPERATOR_ID = stringPreferencesKey("active_operator_id")

        val COMP_NAME = stringPreferencesKey("comp_name")
        val COMP_ADDRESS = stringPreferencesKey("comp_address")
        val COMP_PHONE1 = stringPreferencesKey("comp_phone1")
        val COMP_PHONE2 = stringPreferencesKey("comp_phone2")
        val COMP_EMAIL = stringPreferencesKey("comp_email")
        val COMP_FOOTER_NOTES = stringPreferencesKey("comp_footer_notes")
        val COMP_ACTIVITY = stringPreferencesKey("comp_activity")
        val COMP_COMM_REG = stringPreferencesKey("comp_comm_reg")
        val COMP_TAX_CARD = stringPreferencesKey("comp_tax_card")
        val COMP_LOGO_PATH = stringPreferencesKey("comp_logo_path")
        val COMP_EMBLEM_PATH = stringPreferencesKey("comp_emblem_path")
        val COMP_EMBLEM_STYLE = stringPreferencesKey("comp_emblem_style")

        val PRINT_SHOW_NAME = booleanPreferencesKey("print_show_name")
        val PRINT_SHOW_ADDRESS = booleanPreferencesKey("print_show_address")
        val PRINT_SHOW_PHONE1 = booleanPreferencesKey("print_show_phone1")
        val PRINT_SHOW_PHONE2 = booleanPreferencesKey("print_show_phone2")
        val PRINT_SHOW_EMAIL = booleanPreferencesKey("print_show_email")
        val PRINT_SHOW_FOOTER = booleanPreferencesKey("print_show_footer")
        val PRINT_SHOW_ACTIVITY = booleanPreferencesKey("print_show_activity")
        val PRINT_SHOW_COMM_REG = booleanPreferencesKey("print_show_comm_reg")
        val PRINT_SHOW_TAX_CARD = booleanPreferencesKey("print_show_tax_card")
        val PRINT_SHOW_LOGO = booleanPreferencesKey("print_show_logo")
        val PRINT_SHOW_EMBLEM = booleanPreferencesKey("print_show_emblem")

        val SUB_SERIAL = stringPreferencesKey("sub_activation_serial")
        val SUB_PROTOCOL = stringPreferencesKey("sub_server_protocol")
        val SUB_BROKER_URI = stringPreferencesKey("sub_broker_uri")
        val SUB_AUTO_LINKED = booleanPreferencesKey("sub_auto_linked")
        val SUB_ASSIGNED_WH = stringPreferencesKey("sub_assigned_warehouse")
        val SUB_MASTER_SERVICES_ENABLED = booleanPreferencesKey("sub_master_services_enabled")
        val SUB_ALLOW_SALES = booleanPreferencesKey("sub_allow_sales")
        val SUB_ALLOW_PURCHASES = booleanPreferencesKey("sub_allow_purchases")
        val SUB_ALLOW_RETURNS = booleanPreferencesKey("sub_allow_returns")
        val SUB_ALLOW_PRICES = booleanPreferencesKey("sub_allow_prices")
        val SUB_ALLOW_SAFE = booleanPreferencesKey("sub_allow_safe")
        val SUB_ALLOW_REPORTS = booleanPreferencesKey("sub_allow_reports")
        val SUB_ALLOW_SUB_WH_ONLY = booleanPreferencesKey("sub_allow_sub_wh_only")
        val SUB_ALLOW_UPDATES = booleanPreferencesKey("sub_allow_updates")
        val SUB_UPDATE_VERSION_CODE = intPreferencesKey("sub_update_version_code")
        val SUB_UPDATE_VERSION_NAME = stringPreferencesKey("sub_update_version_name")
        val SUB_UPDATE_NOTES = stringPreferencesKey("sub_update_notes")
        val SUB_SYNC_BULK = booleanPreferencesKey("sub_sync_bulk_mode")
        val SUB_SELECTED_SCOPE = stringPreferencesKey("sub_selected_scope")
        val SUB_WIRELESS_INTERCOM = booleanPreferencesKey("sub_wireless_intercom")
        val SUB_VOICE_3X = booleanPreferencesKey("sub_voice_3x")
        val SUB_WHATSAPP_ENABLED = booleanPreferencesKey("sub_whatsapp_enabled")
        val SUB_LAST_ALERT = stringPreferencesKey("sub_last_alert_message")
        val SUB_SELLERS_JSON = stringPreferencesKey("sub_sellers_json")
        val SUB_LOGS_JSON = stringPreferencesKey("sub_logs_json")
        val HIDE_BARCODES_IN_INVENTORY = booleanPreferencesKey("hide_barcodes_in_inventory")
        val HAS_SEEN_ONBOARDING_TOUR = booleanPreferencesKey("has_seen_onboarding_tour")

        val PRT_TYPE = stringPreferencesKey("prt_print_type")
        val PRT_CONNECTION = stringPreferencesKey("prt_connection_mode")
        val PRT_DEVICE_NAME = stringPreferencesKey("prt_device_name")
        val PRT_QUALITY_SCALE = doublePreferencesKey("prt_quality_scale")
        val PRT_WIDTH_PX = intPreferencesKey("prt_width_px")
        val PRT_FONT_SIZE_PT = intPreferencesKey("prt_font_size_pt")
        val PRT_COPIES_COUNT = intPreferencesKey("prt_copies_count")
        val PRT_TEMPLATE_NUMBER = intPreferencesKey("prt_template_number")
        val PRT_AI_STYLE = stringPreferencesKey("prt_ai_style_name")

        val WEBRTC_LIVE_ENABLED = booleanPreferencesKey("webrtc_live_enabled")
        val WEBRTC_BARGE_IN = booleanPreferencesKey("webrtc_barge_in")
        val WEBRTC_NOISE_SUPPRESSION = booleanPreferencesKey("webrtc_noise_suppression")
        val WEBRTC_STREAM_QUALITY = stringPreferencesKey("webrtc_stream_quality")
    }

    val activeOperatorId: Flow<String> = context.uiAndSecurityDataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_OPERATOR_ID] ?: ""
    }

    val appearance: Flow<AppUiAppearance> = context.uiAndSecurityDataStore.data.map { prefs ->
        AppUiAppearance(
            presetId = prefs[Keys.THEME_PRESET] ?: "royal_blue",
            darkTheme = prefs[Keys.DARK_THEME] ?: false,
            primaryHex = prefs[Keys.PRIMARY_HEX] ?: 0xFF1D4ED8,
            accentHex = prefs[Keys.ACCENT_HEX] ?: 0xFFF59E0B,
            cornerRadiusDp = prefs[Keys.CORNER_DP] ?: 16,
            fontScale = (prefs[Keys.FONT_SCALE] ?: 1.0).toFloat(),
            autoListenEnabled = prefs[Keys.VOICE_AUTO_LISTEN] ?: true
        )
    }

    val loginBanner: Flow<LoginBannerConfig> = context.uiAndSecurityDataStore.data.map { prefs ->
        LoginBannerConfig(
            enabled = prefs[Keys.BANNER_ENABLED] ?: true,
            title = prefs[Keys.BANNER_TITLE] ?: "عائشة سوفت للبرمجيات",
            subtitle = prefs[Keys.BANNER_SUBTITLE] ?: "ثقة - امان - سرعة - محاسب ذكي ومطور",
            phone = prefs[Keys.BANNER_PHONE] ?: "01030550754",
            whatsapp = prefs[Keys.BANNER_WHATSAPP] ?: "01030550754",
            address = prefs[Keys.BANNER_ADDRESS] ?: "",
            facebookUrl = prefs[Keys.BANNER_FACEBOOK] ?: "",
            telegramChannelUrl = prefs[Keys.BANNER_TELEGRAM] ?: "",
            promoText = prefs[Keys.BANNER_PROMO] ?: "حلول متكاملة لإدارة المحلات والمخازن والحسابات",
            styleId = prefs[Keys.BANNER_STYLE] ?: "royal"
        )
    }

    val homeCardTheme: Flow<HomeCardThemeConfig> = context.uiAndSecurityDataStore.data.map { prefs ->
        HomeCardThemeConfig(
            displayMode = prefs[Keys.HOME_CARD_DISPLAY_MODE] ?: "شبكة متوازنة",
            cardStyle = prefs[Keys.HOME_CARD_STYLE] ?: "ملون زاهي",
            colorPalette = prefs[Keys.HOME_CARD_PALETTE] ?: "ألوان متعددة زاهية"
        )
    }

    val scheduledAudioConfig: Flow<ScheduledAudioConfig> = context.uiAndSecurityDataStore.data.map { prefs ->
        ScheduledAudioConfig(
            enabled = prefs[Keys.AUDIO_SCHED_ENABLED] ?: false,
            messageText = prefs[Keys.AUDIO_SCHED_TEXT] ?: "تنبيه دوري: مراجعة الكاشير وأرصدة الأصناف منخفضة المخزون",
            intervalMinutes = (prefs[Keys.AUDIO_SCHED_INTERVAL_MIN] ?: 15).coerceIn(5, 60),
            audioUri = prefs[Keys.AUDIO_SCHED_URI] ?: "",
            useCustomAudioFile = prefs[Keys.AUDIO_SCHED_USE_FILE] ?: false
        )
    }

    val customOriginCountries: Flow<List<String>> = context.uiAndSecurityDataStore.data.map { prefs ->
        val raw = prefs[Keys.CUSTOM_ORIGINS_JSON]
        if (raw.isNullOrBlank()) emptyList()
        else try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i).trim()
                    if (v.isNotEmpty()) add(v)
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    val developerUpdatePolicy: Flow<DeveloperUpdatePolicy> = context.uiAndSecurityDataStore.data.map { prefs ->
        DeveloperUpdatePolicy(
            latestVersionName = prefs[Keys.UPD_LATEST_VERSION] ?: "12.6.0",
            minSupportedVersionCode = prefs[Keys.UPD_MIN_CODE] ?: 1,
            forceUpdate = prefs[Keys.UPD_FORCE] ?: false,
            releaseNotes = prefs[Keys.UPD_NOTES]
                ?: "تحديث عائشة سوفت v12.6: سلات ثابتة، باركود ورقي تلقائي، ومعادلة استثمار موحدة.",
            strictSignatureCheck = prefs[Keys.UPD_STRICT] ?: true,
            smartAutoCheck = prefs[Keys.UPD_SMART] ?: true,
            lastCheckedAtMillis = prefs[Keys.UPD_LAST_CHECK] ?: 0L
        )
    }

    val installmentPolicy: Flow<InstallmentPolicySettings> = context.uiAndSecurityDataStore.data.map { prefs ->
        InstallmentPolicySettings(
            defaultInterestRate = prefs[Keys.INST_INTEREST] ?: 15.0,
            minDownPaymentPercent = prefs[Keys.INST_MIN_DOWN] ?: 20.0,
            defaultLateFeePercent = prefs[Keys.INST_LATE_FEE] ?: 5.0,
            defaultGraceDays = prefs[Keys.INST_GRACE_DAYS] ?: 3
        )
    }

    val investmentInputs: Flow<InvestmentInputsState> = context.uiAndSecurityDataStore.data.map { prefs ->
        InvestmentInputsState(
            additionalCapital = prefs[Keys.INV_ADDITIONAL] ?: 0.0,
            fixedAssets = prefs[Keys.INV_FIXED_ASSETS] ?: 0.0,
            operatingMonthlyCost = prefs[Keys.INV_OPERATING] ?: 1500.0,
            withdrawals = prefs[Keys.INV_WITHDRAWALS] ?: 0.0
        )
    }

    val firewallConfig: Flow<DeveloperFirewallConfig> = context.uiAndSecurityDataStore.data.map { prefs ->
        DeveloperFirewallConfig(
            firewallEnabled = prefs[Keys.FW_ENABLED] ?: true,
            sqlXssSanitizeEnabled = prefs[Keys.FW_SQL_XSS] ?: true,
            bruteForceGuardEnabled = prefs[Keys.FW_BRUTE_FORCE] ?: true,
            maxFailedAttempts = prefs[Keys.FW_MAX_ATTEMPTS] ?: 5,
            lockoutSeconds = prefs[Keys.FW_LOCKOUT_SEC] ?: 60,
            rootTamperCheckEnabled = prefs[Keys.FW_ROOT_CHECK] ?: true,
            idleLockShieldEnabled = prefs[Keys.FW_IDLE_SHIELD] ?: true,
            failedLoginAttempts = prefs[Keys.FW_FAILED_COUNT] ?: 0,
            lockoutUntilMillis = prefs[Keys.FW_LOCKOUT_UNTIL] ?: 0L,
            lastScanScore = prefs[Keys.FW_LAST_SCORE] ?: 100,
            lastScanReport = prefs[Keys.FW_LAST_REPORT] ?: "جدار الحماية نشط — لم يتم رصد أي اختراقات",
            lastScanAtMillis = prefs[Keys.FW_LAST_SCAN_AT] ?: 0L
        )
    }

    val companyProfile: Flow<CompanyProfileSettings> = context.uiAndSecurityDataStore.data.map { prefs ->
        CompanyProfileSettings(
            companyName = prefs[Keys.COMP_NAME] ?: "عائشة سوفت للبرمجيات",
            address = prefs[Keys.COMP_ADDRESS] ?: "",
            phone1 = prefs[Keys.COMP_PHONE1] ?: "01030550754",
            phone2 = prefs[Keys.COMP_PHONE2] ?: "",
            email = prefs[Keys.COMP_EMAIL] ?: "",
            invoiceFooterNotes = prefs[Keys.COMP_FOOTER_NOTES] ?: "شكراً لتعاملكم معنا • تطبق الشروط والأحكام",
            activity = prefs[Keys.COMP_ACTIVITY] ?: "",
            commercialRegister = prefs[Keys.COMP_COMM_REG] ?: "",
            taxCard = prefs[Keys.COMP_TAX_CARD] ?: "",
            logoPath = prefs[Keys.COMP_LOGO_PATH] ?: "",
            emblemPath = prefs[Keys.COMP_EMBLEM_PATH] ?: "",
            emblemShapeStyle = prefs[Keys.COMP_EMBLEM_STYLE] ?: CompanyEmblemStyles.CIRCLE_SMALL,
            showCompanyNameInPrint = prefs[Keys.PRINT_SHOW_NAME] ?: true,
            showAddressInPrint = prefs[Keys.PRINT_SHOW_ADDRESS] ?: true,
            showPhone1InPrint = prefs[Keys.PRINT_SHOW_PHONE1] ?: true,
            showPhone2InPrint = prefs[Keys.PRINT_SHOW_PHONE2] ?: true,
            showEmailInPrint = prefs[Keys.PRINT_SHOW_EMAIL] ?: true,
            showFooterNotesInPrint = prefs[Keys.PRINT_SHOW_FOOTER] ?: true,
            showActivityInPrint = prefs[Keys.PRINT_SHOW_ACTIVITY] ?: true,
            showCommercialRegisterInPrint = prefs[Keys.PRINT_SHOW_COMM_REG] ?: true,
            showTaxCardInPrint = prefs[Keys.PRINT_SHOW_TAX_CARD] ?: true,
            showLogoInPrint = prefs[Keys.PRINT_SHOW_LOGO] ?: true,
            showEmblemInPrint = prefs[Keys.PRINT_SHOW_EMBLEM] ?: true
        )
    }

    suspend fun saveAppearance(config: AppUiAppearance) {
        context.uiAndSecurityDataStore.edit { prefs ->
            prefs[Keys.THEME_PRESET] = config.presetId
            prefs[Keys.DARK_THEME] = config.darkTheme
            prefs[Keys.PRIMARY_HEX] = config.primaryHex
            prefs[Keys.ACCENT_HEX] = config.accentHex
            prefs[Keys.CORNER_DP] = config.cornerRadiusDp
            prefs[Keys.FONT_SCALE] = config.fontScale.toDouble()
            prefs[Keys.VOICE_AUTO_LISTEN] = config.autoListenEnabled
        }
    }

    suspend fun setAutoListenEnabled(enabled: Boolean) {
        context.uiAndSecurityDataStore.edit { prefs ->
            prefs[Keys.VOICE_AUTO_LISTEN] = enabled
        }
    }

    suspend fun saveLoginBanner(config: LoginBannerConfig) {
        context.uiAndSecurityDataStore.edit { prefs ->
            prefs[Keys.BANNER_ENABLED] = config.enabled
            prefs[Keys.BANNER_TITLE] = config.title.take(100)
            prefs[Keys.BANNER_SUBTITLE] = config.subtitle.take(150)
            prefs[Keys.BANNER_PHONE] = config.phone.take(30)
            prefs[Keys.BANNER_WHATSAPP] = config.whatsapp.take(30)
            prefs[Keys.BANNER_ADDRESS] = config.address.take(180)
            prefs[Keys.BANNER_FACEBOOK] = config.facebookUrl.take(200)
            prefs[Keys.BANNER_TELEGRAM] = config.telegramChannelUrl.take(200)
            prefs[Keys.BANNER_PROMO] = config.promoText.take(200)
            prefs[Keys.BANNER_STYLE] = config.styleId
        }
    }

    suspend fun saveHomeCardTheme(config: HomeCardThemeConfig) {
        context.uiAndSecurityDataStore.edit { prefs ->
            prefs[Keys.HOME_CARD_DISPLAY_MODE] = config.displayMode
            prefs[Keys.HOME_CARD_STYLE] = config.cardStyle
            prefs[Keys.HOME_CARD_PALETTE] = config.colorPalette
        }
    }

    suspend fun saveScheduledAudioConfig(config: ScheduledAudioConfig) {
        context.uiAndSecurityDataStore.edit { prefs ->
            prefs[Keys.AUDIO_SCHED_ENABLED] = config.enabled
            prefs[Keys.AUDIO_SCHED_TEXT] = config.messageText.take(260)
            prefs[Keys.AUDIO_SCHED_INTERVAL_MIN] = config.intervalMinutes.coerceIn(5, 60)
            prefs[Keys.AUDIO_SCHED_URI] = config.audioUri.take(400)
            prefs[Keys.AUDIO_SCHED_USE_FILE] = config.useCustomAudioFile
        }
    }

    suspend fun addCustomOriginCountry(country: String) {
        val clean = country.trim().take(60)
        if (clean.isEmpty()) return
        context.uiAndSecurityDataStore.edit { prefs ->
            val current = try {
                val raw = prefs[Keys.CUSTOM_ORIGINS_JSON]
                if (raw.isNullOrBlank()) mutableListOf()
                else {
                    val arr = JSONArray(raw)
                    MutableList(arr.length()) { i -> arr.optString(i).trim() }.filter { it.isNotEmpty() }.toMutableList()
                }
            } catch (_: Exception) {
                mutableListOf()
            }
            if (current.none { it.equals(clean, ignoreCase = true) }) {
                current.add(0, clean)
                prefs[Keys.CUSTOM_ORIGINS_JSON] = JSONArray(current.take(40)).toString()
            }
        }
    }

    suspend fun saveDeveloperUpdatePolicy(policy: DeveloperUpdatePolicy) {
        context.uiAndSecurityDataStore.edit { prefs ->
            prefs[Keys.UPD_LATEST_VERSION] = policy.latestVersionName.trim().ifBlank { "12.6.0" }.take(24)
            prefs[Keys.UPD_MIN_CODE] = policy.minSupportedVersionCode.coerceAtLeast(1)
            prefs[Keys.UPD_FORCE] = policy.forceUpdate
            prefs[Keys.UPD_NOTES] = policy.releaseNotes.take(400)
            prefs[Keys.UPD_STRICT] = policy.strictSignatureCheck
            prefs[Keys.UPD_SMART] = policy.smartAutoCheck
            prefs[Keys.UPD_LAST_CHECK] = policy.lastCheckedAtMillis
        }
    }

    suspend fun saveInstallmentPolicy(policy: InstallmentPolicySettings) {
        context.uiAndSecurityDataStore.edit { prefs ->
            prefs[Keys.INST_INTEREST] = policy.defaultInterestRate.coerceIn(0.0, 200.0)
            prefs[Keys.INST_MIN_DOWN] = policy.minDownPaymentPercent.coerceIn(0.0, 90.0)
            prefs[Keys.INST_LATE_FEE] = policy.defaultLateFeePercent.coerceIn(0.0, 50.0)
            prefs[Keys.INST_GRACE_DAYS] = policy.defaultGraceDays.coerceIn(0, 30)
        }
    }

    suspend fun saveInvestmentExtras(additional: Double, fixedAssets: Double, operatingMonthly: Double, withdrawals: Double) {
        context.uiAndSecurityDataStore.edit { prefs ->
            prefs[Keys.INV_ADDITIONAL] = additional.coerceAtLeast(0.0)
            prefs[Keys.INV_FIXED_ASSETS] = fixedAssets.coerceAtLeast(0.0)
            prefs[Keys.INV_OPERATING] = operatingMonthly.coerceAtLeast(0.0)
            prefs[Keys.INV_WITHDRAWALS] = withdrawals.coerceAtLeast(0.0)
        }
    }

    suspend fun saveFirewallConfig(config: DeveloperFirewallConfig) {
        context.uiAndSecurityDataStore.edit { prefs ->
            prefs[Keys.FW_ENABLED] = config.firewallEnabled
            prefs[Keys.FW_SQL_XSS] = config.sqlXssSanitizeEnabled
            prefs[Keys.FW_BRUTE_FORCE] = config.bruteForceGuardEnabled
            prefs[Keys.FW_MAX_ATTEMPTS] = config.maxFailedAttempts.coerceIn(2, 20)
            prefs[Keys.FW_LOCKOUT_SEC] = config.lockoutSeconds.coerceIn(15, 600)
            prefs[Keys.FW_ROOT_CHECK] = config.rootTamperCheckEnabled
            prefs[Keys.FW_IDLE_SHIELD] = config.idleLockShieldEnabled
        }
    }

    suspend fun recordFailedLoginAttempt(current: DeveloperFirewallConfig) {
        if (!current.firewallEnabled || !current.bruteForceGuardEnabled) return
        val nextCount = current.failedLoginAttempts + 1
        val lockUntil = if (nextCount >= current.maxFailedAttempts) {
            System.currentTimeMillis() + (current.lockoutSeconds * 1000L)
        } else {
            current.lockoutUntilMillis
        }
        context.uiAndSecurityDataStore.edit { prefs ->
            prefs[Keys.FW_FAILED_COUNT] = if (nextCount >= current.maxFailedAttempts) 0 else nextCount
            prefs[Keys.FW_LOCKOUT_UNTIL] = lockUntil
        }
    }

    suspend fun resetFailedLoginAttempts() {
        context.uiAndSecurityDataStore.edit { prefs ->
            prefs[Keys.FW_FAILED_COUNT] = 0
            prefs[Keys.FW_LOCKOUT_UNTIL] = 0L
        }
    }

    suspend fun recordSecurityScan(score: Int, report: String) {
        context.uiAndSecurityDataStore.edit { prefs ->
            prefs[Keys.FW_LAST_SCORE] = score.coerceIn(0, 100)
            prefs[Keys.FW_LAST_REPORT] = report
            prefs[Keys.FW_LAST_SCAN_AT] = System.currentTimeMillis()
        }
    }

    suspend fun setActiveOperatorId(operatorId: String) {
        context.uiAndSecurityDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_OPERATOR_ID] = operatorId
        }
    }

    suspend fun saveCompanyProfile(profile: CompanyProfileSettings) {
        context.uiAndSecurityDataStore.edit { prefs ->
            prefs[Keys.COMP_NAME] = profile.companyName.take(120)
            prefs[Keys.COMP_ADDRESS] = profile.address.take(220)
            prefs[Keys.COMP_PHONE1] = profile.phone1.take(30)
            prefs[Keys.COMP_PHONE2] = profile.phone2.take(30)
            prefs[Keys.COMP_EMAIL] = profile.email.take(100)
            prefs[Keys.COMP_FOOTER_NOTES] = profile.invoiceFooterNotes.take(400)
            prefs[Keys.COMP_ACTIVITY] = profile.activity.take(120)
            prefs[Keys.COMP_COMM_REG] = profile.commercialRegister.take(60)
            prefs[Keys.COMP_TAX_CARD] = profile.taxCard.take(60)
            prefs[Keys.COMP_LOGO_PATH] = profile.logoPath
            prefs[Keys.COMP_EMBLEM_PATH] = profile.emblemPath
            prefs[Keys.COMP_EMBLEM_STYLE] = profile.emblemShapeStyle

            prefs[Keys.PRINT_SHOW_NAME] = profile.showCompanyNameInPrint
            prefs[Keys.PRINT_SHOW_ADDRESS] = profile.showAddressInPrint
            prefs[Keys.PRINT_SHOW_PHONE1] = profile.showPhone1InPrint
            prefs[Keys.PRINT_SHOW_PHONE2] = profile.showPhone2InPrint
            prefs[Keys.PRINT_SHOW_EMAIL] = profile.showEmailInPrint
            prefs[Keys.PRINT_SHOW_FOOTER] = profile.showFooterNotesInPrint
            prefs[Keys.PRINT_SHOW_ACTIVITY] = profile.showActivityInPrint
            prefs[Keys.PRINT_SHOW_COMM_REG] = profile.showCommercialRegisterInPrint
            prefs[Keys.PRINT_SHOW_TAX_CARD] = profile.showTaxCardInPrint
            prefs[Keys.PRINT_SHOW_LOGO] = profile.showLogoInPrint
            prefs[Keys.PRINT_SHOW_EMBLEM] = profile.showEmblemInPrint
        }
    }

    val hideBarcodesInInventory: Flow<Boolean> = context.uiAndSecurityDataStore.data.map { prefs ->
        prefs[Keys.HIDE_BARCODES_IN_INVENTORY] ?: false
    }

    val hasSeenOnboardingTour: Flow<Boolean> = context.uiAndSecurityDataStore.data.map { prefs ->
        prefs[Keys.HAS_SEEN_ONBOARDING_TOUR] ?: false
    }

    suspend fun setHasSeenOnboardingTour(seen: Boolean) {
        context.uiAndSecurityDataStore.edit { prefs ->
            prefs[Keys.HAS_SEEN_ONBOARDING_TOUR] = seen
        }
    }

    suspend fun setHideBarcodesInInventory(hide: Boolean) {
        context.uiAndSecurityDataStore.edit { prefs ->
            prefs[Keys.HIDE_BARCODES_IN_INVENTORY] = hide
        }
    }

    val printerConfig: Flow<PrinterConfigSettings> = context.uiAndSecurityDataStore.data.map { prefs ->
        PrinterConfigSettings(
            printType = prefs[Keys.PRT_TYPE] ?: "حراري 80mm",
            connectionMode = prefs[Keys.PRT_CONNECTION] ?: "نظام الطباعة",
            printerDeviceName = prefs[Keys.PRT_DEVICE_NAME] ?: "",
            qualityScale = (prefs[Keys.PRT_QUALITY_SCALE] ?: 2.0).toFloat(),
            printWidthPx = prefs[Keys.PRT_WIDTH_PX] ?: 500,
            fontSizePt = prefs[Keys.PRT_FONT_SIZE_PT] ?: 14,
            copiesCount = prefs[Keys.PRT_COPIES_COUNT] ?: 1,
            templateNumber = prefs[Keys.PRT_TEMPLATE_NUMBER] ?: 1,
            aiStyleName = prefs[Keys.PRT_AI_STYLE] ?: "العصري الذكي"
        )
    }

    suspend fun savePrinterConfig(config: PrinterConfigSettings) {
        context.uiAndSecurityDataStore.edit { prefs ->
            prefs[Keys.PRT_TYPE] = config.printType
            prefs[Keys.PRT_CONNECTION] = config.connectionMode
            prefs[Keys.PRT_DEVICE_NAME] = config.printerDeviceName.take(80)
            prefs[Keys.PRT_QUALITY_SCALE] = config.qualityScale.toDouble().coerceIn(0.8, 3.0)
            prefs[Keys.PRT_WIDTH_PX] = config.printWidthPx.coerceIn(320, 800)
            prefs[Keys.PRT_FONT_SIZE_PT] = config.fontSizePt.coerceIn(9, 20)
            prefs[Keys.PRT_COPIES_COUNT] = config.copiesCount.coerceIn(1, 5)
            prefs[Keys.PRT_TEMPLATE_NUMBER] = config.templateNumber.coerceIn(1, 3)
            prefs[Keys.PRT_AI_STYLE] = config.aiStyleName.take(60)
        }
    }

    suspend fun resetPrinterConfig() {
        savePrinterConfig(PrinterConfigSettings())
    }

    val webRtcVoiceConfig: Flow<WebRtcVoiceSettings> = context.uiAndSecurityDataStore.data.map { prefs ->
        WebRtcVoiceSettings(
            liveStreamEnabled = prefs[Keys.WEBRTC_LIVE_ENABLED] ?: true,
            bargeInEnabled = prefs[Keys.WEBRTC_BARGE_IN] ?: true,
            noiseSuppressionEnabled = prefs[Keys.WEBRTC_NOISE_SUPPRESSION] ?: true,
            streamQuality = prefs[Keys.WEBRTC_STREAM_QUALITY] ?: "LOW_LATENCY"
        )
    }

    suspend fun saveWebRtcVoiceConfig(config: WebRtcVoiceSettings) {
        context.uiAndSecurityDataStore.edit { prefs ->
            prefs[Keys.WEBRTC_LIVE_ENABLED] = config.liveStreamEnabled
            prefs[Keys.WEBRTC_BARGE_IN] = config.bargeInEnabled
            prefs[Keys.WEBRTC_NOISE_SUPPRESSION] = config.noiseSuppressionEnabled
            prefs[Keys.WEBRTC_STREAM_QUALITY] = config.streamQuality
        }
    }

    val subAppSettings: Flow<SubAppSettings> = context.uiAndSecurityDataStore.data.map { prefs ->
        SubAppSettings(
            activationSerial = prefs[Keys.SUB_SERIAL] ?: "",
            serverProtocol = prefs[Keys.SUB_PROTOCOL]
                ?: "MQTT Broker + Client (EMQX / Mosquitto) + REST API / WebSockets (Node.js / FastAPI)",
            brokerUri = prefs[Keys.SUB_BROKER_URI] ?: "mqtts://emqx.aaisha-soft.local:8883",
            autoLinked = prefs[Keys.SUB_AUTO_LINKED] ?: false,
            assignedWarehouse = prefs[Keys.SUB_ASSIGNED_WH] ?: "مخزن فرعي المحل",
            masterServicesEnabled = prefs[Keys.SUB_MASTER_SERVICES_ENABLED] ?: true,
            allowSales = prefs[Keys.SUB_ALLOW_SALES] ?: true,
            allowPurchases = prefs[Keys.SUB_ALLOW_PURCHASES] ?: true,
            allowReturns = prefs[Keys.SUB_ALLOW_RETURNS] ?: true,
            allowPrices = prefs[Keys.SUB_ALLOW_PRICES] ?: true,
            allowSafe = prefs[Keys.SUB_ALLOW_SAFE] ?: true,
            allowReports = prefs[Keys.SUB_ALLOW_REPORTS] ?: true,
            allowSubWarehouseOnly = prefs[Keys.SUB_ALLOW_SUB_WH_ONLY] ?: true,
            allowUpdates = prefs[Keys.SUB_ALLOW_UPDATES] ?: true,
            updateVersionCode = prefs[Keys.SUB_UPDATE_VERSION_CODE] ?: 2,
            updateVersionName = prefs[Keys.SUB_UPDATE_VERSION_NAME] ?: "2.0-seller",
            updateNotes = prefs[Keys.SUB_UPDATE_NOTES] ?: "",
            syncBulkMode = prefs[Keys.SUB_SYNC_BULK] ?: true,
            selectedScope = prefs[Keys.SUB_SELECTED_SCOPE] ?: "المخزن الفرعي",
            wirelessIntercomEnabled = prefs[Keys.SUB_WIRELESS_INTERCOM] ?: true,
            voiceRepeat3xEnabled = prefs[Keys.SUB_VOICE_3X] ?: true,
            whatsappIntegrationEnabled = prefs[Keys.SUB_WHATSAPP_ENABLED] ?: true,
            lastAlertMessage = prefs[Keys.SUB_LAST_ALERT] ?: "تنبيه فوري من الإدارة للفرعي"
        )
    }

    val subAppSellers: Flow<List<SubAppSellerAccount>> = context.uiAndSecurityDataStore.data.map { prefs ->
        parseSellersJson(prefs[Keys.SUB_SELLERS_JSON])
    }

    val subAppSyncLogs: Flow<List<SubAppSyncLog>> = context.uiAndSecurityDataStore.data.map { prefs ->
        parseLogsJson(prefs[Keys.SUB_LOGS_JSON])
    }

    suspend fun saveSubAppSettings(settings: SubAppSettings) {
        context.uiAndSecurityDataStore.edit { prefs ->
            prefs[Keys.SUB_SERIAL] = settings.activationSerial.trim().take(24)
            prefs[Keys.SUB_PROTOCOL] = settings.serverProtocol.trim().ifBlank {
                "MQTT Broker + Client (EMQX / Mosquitto) + REST API / WebSockets (Node.js / FastAPI)"
            }.take(180)
            prefs[Keys.SUB_BROKER_URI] = settings.brokerUri.trim().ifBlank {
                "mqtts://emqx.aaisha-soft.local:8883"
            }.take(180)
            prefs[Keys.SUB_AUTO_LINKED] = settings.autoLinked
            prefs[Keys.SUB_ASSIGNED_WH] = settings.assignedWarehouse
            prefs[Keys.SUB_MASTER_SERVICES_ENABLED] = settings.masterServicesEnabled
            prefs[Keys.SUB_ALLOW_SALES] = settings.allowSales
            prefs[Keys.SUB_ALLOW_PURCHASES] = settings.allowPurchases
            prefs[Keys.SUB_ALLOW_RETURNS] = settings.allowReturns
            prefs[Keys.SUB_ALLOW_PRICES] = settings.allowPrices
            prefs[Keys.SUB_ALLOW_SAFE] = settings.allowSafe
            prefs[Keys.SUB_ALLOW_REPORTS] = settings.allowReports
            prefs[Keys.SUB_ALLOW_SUB_WH_ONLY] = settings.allowSubWarehouseOnly
            prefs[Keys.SUB_ALLOW_UPDATES] = settings.allowUpdates
            prefs[Keys.SUB_UPDATE_VERSION_CODE] = settings.updateVersionCode.coerceAtLeast(2)
            prefs[Keys.SUB_UPDATE_VERSION_NAME] = settings.updateVersionName.trim().ifBlank { "2.0-seller" }.take(30)
            prefs[Keys.SUB_UPDATE_NOTES] = settings.updateNotes.trim().take(400)
            prefs[Keys.SUB_SYNC_BULK] = settings.syncBulkMode
            prefs[Keys.SUB_SELECTED_SCOPE] = settings.selectedScope
            prefs[Keys.SUB_WIRELESS_INTERCOM] = settings.wirelessIntercomEnabled
            prefs[Keys.SUB_VOICE_3X] = settings.voiceRepeat3xEnabled
            prefs[Keys.SUB_WHATSAPP_ENABLED] = settings.whatsappIntegrationEnabled
            prefs[Keys.SUB_LAST_ALERT] = settings.lastAlertMessage.take(240)
        }
        context.getSharedPreferences("aisha_soft_v12_6_complete_sub_app_engine", Context.MODE_PRIVATE)
            .edit()
            .putBoolean("complete_sub_app_linked_to_main", settings.autoLinked)
            .apply()
    }

    suspend fun saveSubAppSellers(sellers: List<SubAppSellerAccount>) {
        val arr = JSONArray()
        sellers.forEachIndexed { idx, s ->
            arr.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("slot", if (s.slot > 0) s.slot else (idx + 1))
                    put("sellerName", s.sellerName)
                    put("phone", s.phone)
                    put("warehouseScope", s.warehouseScope)
                    put("trackEmployee", s.trackEmployee)
                    put("miniChatMedia", s.miniChatMedia)
                    put("deviceControl", s.deviceControl)
                    put("voiceAlert3x", s.voiceAlert3x)
                    put("enabled", s.enabled)
                    put("screenLocked", s.screenLocked)
                    put("allowDiscount", s.allowDiscount)
                    put("maxDiscountPercent", s.maxDiscountPercent)
                    put("allowReturns", s.allowReturns)
                    put("showCostProfit", s.showCostProfit)
                    put("showDebt", s.showDebt)
                    put("deviceStatus", s.deviceStatus)
                    put("linkedEmployeeId", s.linkedEmployeeId)
                    put("linkedEmployeeCode", s.linkedEmployeeCode)
                    put("jobTitle", s.jobTitle)
                    put("department", s.department)
                    put("nationalId", s.nationalId)
                    put("netSalary", s.netSalary)
                    put("employeeStatus", s.employeeStatus)
                    put("roleType", s.roleType)
                }
            )
        }
        context.uiAndSecurityDataStore.edit { prefs ->
            prefs[Keys.SUB_SELLERS_JSON] = arr.toString()
        }
    }

    suspend fun appendSubAppSyncLog(direction: String, dataScope: String, detail: String) {
        context.uiAndSecurityDataStore.edit { prefs ->
            val current = parseLogsJson(prefs[Keys.SUB_LOGS_JSON]).toMutableList()
            val isoNow = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date())
            current.add(
                0,
                SubAppSyncLog(
                    id = "lg-${System.currentTimeMillis()}",
                    direction = direction,
                    dataScope = dataScope,
                    detail = detail,
                    atIso = isoNow,
                    checked = false
                )
            )
            val trimmed = current.take(40)
            prefs[Keys.SUB_LOGS_JSON] = encodeLogsJson(trimmed)
        }
    }

    suspend fun toggleSubAppSyncLogChecked(logId: String, checked: Boolean) {
        context.uiAndSecurityDataStore.edit { prefs ->
            val updated = parseLogsJson(prefs[Keys.SUB_LOGS_JSON]).map {
                if (it.id == logId) it.copy(checked = checked) else it
            }
            prefs[Keys.SUB_LOGS_JSON] = encodeLogsJson(updated)
        }
    }

    suspend fun markAllSubAppSyncLogsChecked() {
        context.uiAndSecurityDataStore.edit { prefs ->
            val updated = parseLogsJson(prefs[Keys.SUB_LOGS_JSON]).map {
                it.copy(checked = true)
            }
            prefs[Keys.SUB_LOGS_JSON] = encodeLogsJson(updated)
        }
    }

    private fun parseSellersJson(raw: String?): List<SubAppSellerAccount> {
        if (raw.isNullOrBlank()) {
            return listOf(
                SubAppSellerAccount(
                    id = "s-1",
                    slot = 1,
                    sellerName = "بائع 1",
                    phone = ""
                ),
                SubAppSellerAccount(
                    id = "s-2",
                    slot = 2,
                    sellerName = "بائع 2",
                    phone = "01030550754"
                ),
                SubAppSellerAccount(
                    id = "s-3",
                    slot = 3,
                    sellerName = "بائع 3",
                    phone = ""
                )
            )
        }
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        SubAppSellerAccount(
                            id = obj.optString("id", "s-$i"),
                            slot = obj.optInt("slot", i + 1),
                            sellerName = obj.optString("sellerName", "بائع"),
                            phone = obj.optString("phone", ""),
                            warehouseScope = obj.optString("warehouseScope", "المخزن الفرعي"),
                            trackEmployee = obj.optBoolean("trackEmployee", true),
                            miniChatMedia = obj.optBoolean("miniChatMedia", true),
                            deviceControl = obj.optBoolean("deviceControl", true),
                            voiceAlert3x = obj.optBoolean("voiceAlert3x", true),
                            enabled = obj.optBoolean("enabled", true),
                            screenLocked = obj.optBoolean("screenLocked", false),
                            allowDiscount = obj.optBoolean("allowDiscount", true),
                            maxDiscountPercent = obj.optDouble("maxDiscountPercent", 25.0),
                            allowReturns = obj.optBoolean("allowReturns", true),
                            showCostProfit = obj.optBoolean("showCostProfit", false),
                            showDebt = obj.optBoolean("showDebt", true),
                            deviceStatus = obj.optString("deviceStatus", "active"),
                            linkedEmployeeId = obj.optString("linkedEmployeeId", ""),
                            linkedEmployeeCode = obj.optString("linkedEmployeeCode", ""),
                            jobTitle = obj.optString("jobTitle", ""),
                            department = obj.optString("department", ""),
                            nationalId = obj.optString("nationalId", ""),
                            netSalary = obj.optDouble("netSalary", 0.0),
                            employeeStatus = obj.optString("employeeStatus", ""),
                            roleType = obj.optString("roleType", "بائع")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun parseLogsJson(raw: String?): List<SubAppSyncLog> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        SubAppSyncLog(
                            id = obj.optString("id", "lg-$i"),
                            direction = obj.optString("direction", "sent"),
                            dataScope = obj.optString("dataScope", "المخزن الفرعي"),
                            detail = obj.optString("detail", ""),
                            atIso = obj.optString("at", ""),
                            checked = obj.optBoolean("checked", false)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun encodeLogsJson(logs: List<SubAppSyncLog>): String {
        val arr = JSONArray()
        logs.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("direction", item.direction)
                    put("dataScope", item.dataScope)
                    put("detail", item.detail)
                    put("at", item.atIso)
                    put("checked", item.checked)
                }
            )
        }
        return arr.toString()
    }
}
