package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AaishaConstants
import com.example.data.model.TrialAllowedSystem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Context.licenseDataStore: DataStore<Preferences> by preferencesDataStore(name = "aaisha_license_prefs")

data class LicenseTrialState(
    val isActivated: Boolean = false,
    val activeSerial: String = "",
    val licenseType: String = "شهري",
    val licenseStartMillis: Long = System.currentTimeMillis(),
    val licenseExpiryMillis: Long = 0L,
    val trialActive: Boolean = false,
    val trialStartMillis: Long = System.currentTimeMillis(),
    val trialSalesUsed: Int = 0,
    val trialRenewalsCount: Int = 0,
    val permissionsUnlocked: Boolean = false,
    val investedCapital: Double = 10000.0
) {
    val isLicenseExpired: Boolean
        get() = isActivated && licenseExpiryMillis > 0L && System.currentTimeMillis() >= licenseExpiryMillis

    val isActivatedAndValid: Boolean
        get() = isActivated && !isLicenseExpired

    val licenseDaysRemaining: Int
        get() {
            if (!isActivated || licenseExpiryMillis <= 0L) return 0
            val diff = licenseExpiryMillis - System.currentTimeMillis()
            if (diff <= 0L) return 0
            return ((diff + 86_399_999L) / 86_400_000L).toInt().coerceAtLeast(1)
        }

    val isExpiringSoon: Boolean
        get() = isActivatedAndValid && licenseDaysRemaining <= 7

    val licenseStartDateText: String
        get() {
            if (licenseStartMillis <= 0L) return "غير محدد"
            return SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date(licenseStartMillis))
        }

    val licenseExpiryDateText: String
        get() {
            if (licenseExpiryMillis <= 0L) return "غير محدد"
            return SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date(licenseExpiryMillis))
        }

    val renewalAlertMessage: String?
        get() = when {
            isLicenseExpired ->
                "توقف التطبيق تماماً لانتهاء الترخيص ($licenseType) بتاريخ $licenseExpiryDateText — يرجى سرعة التجديد الآن بسريل التفعيل الخاص بك لإعادة التشغيل."
            isExpiringSoon ->
                "تنبيه هام: متبقي $licenseDaysRemaining يوم على انتهاء الترخيص ($licenseType) بتاريخ $licenseExpiryDateText — يرجى سرعة التجديد قبل توقف التطبيق تماماً!"
            else -> null
        }

    val trialDaysElapsed: Int
        get() {
            val diff = System.currentTimeMillis() - trialStartMillis
            return if (diff <= 0L) 0 else (diff / 86_400_000L).toInt().coerceIn(0, 9999)
        }

    val trialDaysRemaining: Int
        get() = (AaishaConstants.TRIAL_MAX_DAYS - trialDaysElapsed).coerceIn(0, AaishaConstants.TRIAL_MAX_DAYS)

    val trialSalesRemaining: Int
        get() = (AaishaConstants.TRIAL_MAX_SALES_INVOICES - trialSalesUsed).coerceIn(0, AaishaConstants.TRIAL_MAX_SALES_INVOICES)

    val isTrialCurrentlyValid: Boolean
        get() = !isActivated &&
            trialActive &&
            trialDaysElapsed < AaishaConstants.TRIAL_MAX_DAYS &&
            trialSalesUsed < AaishaConstants.TRIAL_MAX_SALES_INVOICES

    val hasAnyAccess: Boolean
        get() = isActivatedAndValid || isTrialCurrentlyValid

    val trialLockReason: String
        get() = when {
            isLicenseExpired ->
                "توقف التطبيق تماماً لانتهاء الترخيص ($licenseType) بتاريخ $licenseExpiryDateText! يرجى سرعة تجديد الترخيص بسريل التفعيل لإعادة فتح البرنامج."
            isActivatedAndValid -> ""
            !trialActive && trialSalesUsed == 0 && trialRenewalsCount == 0 ->
                "البرنامج غير مفعل. أدخل سريل التفعيل الخاص بك أو ابدأ فترة التجربة (15 يوم أو 20 فاتورة بيع)."
            trialDaysElapsed >= AaishaConstants.TRIAL_MAX_DAYS ->
                "انتهت فترة التجربة (15 يوماً). يرجى سرعة التفعيل بسريل التفعيل للمتابعة."
            trialSalesUsed >= AaishaConstants.TRIAL_MAX_SALES_INVOICES ->
                "تم الوصول للحد الأقصى للفترة التجريبية (20 فاتورة بيع). يرجى سرعة التفعيل بسريل التفعيل للمتابعة."
            else ->
                "البرنامج غير مفعل. أدخل سريل التفعيل أو ابدأ فترة التجربة (15 يوم أو 20 فاتورة بيع)."
        }

    fun isSystemAllowed(system: TrialAllowedSystem): Boolean {
        if (isActivatedAndValid) return true
        if (!isTrialCurrentlyValid) return false
        return system == TrialAllowedSystem.SALES ||
            system == TrialAllowedSystem.PURCHASES ||
            system == TrialAllowedSystem.REPORTS
    }

    fun restrictionMessageFor(system: TrialAllowedSystem): String? {
        if (isLicenseExpired) return trialLockReason
        if (isActivatedAndValid) return null
        if (!isTrialCurrentlyValid) return trialLockReason
        val allowed = system == TrialAllowedSystem.SALES ||
            system == TrialAllowedSystem.PURCHASES ||
            system == TrialAllowedSystem.REPORTS
        return if (allowed) {
            null
        } else {
            "غير مسموح في فترة التجربة! متاح فقط (البيع، الشراء، والتقارير). باقي الأنظمة تتطلب تفعيل الترخيص."
        }
    }
}

class LicensePreferences(private val context: Context) {

    private object Keys {
        val IS_ACTIVATED = booleanPreferencesKey("aaisha_is_activated_v3")
        val ACTIVE_SERIAL = stringPreferencesKey("aaisha_serial_v3")
        val LICENSE_TYPE = stringPreferencesKey("aaisha_license_type_v3")
        val LICENSE_START = longPreferencesKey("aaisha_license_start_v3")
        val LICENSE_EXPIRY = longPreferencesKey("aaisha_license_expiry_v3")
        val TRIAL_ACTIVE = booleanPreferencesKey("aaisha_trial_active_v3")
        val TRIAL_START = longPreferencesKey("aaisha_trial_start_v3")
        val TRIAL_SALES_USED = intPreferencesKey("aaisha_trial_sales_used_v3")
        val TRIAL_RENEWALS = intPreferencesKey("aaisha_trial_renewals_v3")
        val PERMISSIONS_OPEN = booleanPreferencesKey("aaisha_permissions_open_v3")
        val INVESTED_CAPITAL = stringPreferencesKey("aaisha_invested_capital_v3")
    }

    private fun durationDaysForPlan(plan: String): Long = when (plan) {
        "سنوي" -> 365L
        "نص سنوي" -> 182L
        else -> 30L
    }

    val licenseState: Flow<LicenseTrialState> = context.licenseDataStore.data.map { prefs ->
        val plan = prefs[Keys.LICENSE_TYPE] ?: "شهري"
        val now = System.currentTimeMillis()
        val expiry = prefs[Keys.LICENSE_EXPIRY] ?: (now + (durationDaysForPlan(plan) * 86_400_000L))
        val defaultStart = (expiry - (durationDaysForPlan(plan) * 86_400_000L)).coerceAtLeast(0L)
        LicenseTrialState(
            isActivated = prefs[Keys.IS_ACTIVATED] ?: false,
            activeSerial = prefs[Keys.ACTIVE_SERIAL] ?: "",
            licenseType = plan,
            licenseStartMillis = prefs[Keys.LICENSE_START] ?: defaultStart,
            licenseExpiryMillis = expiry,
            trialActive = prefs[Keys.TRIAL_ACTIVE] ?: false,
            trialStartMillis = prefs[Keys.TRIAL_START] ?: now,
            trialSalesUsed = prefs[Keys.TRIAL_SALES_USED] ?: 0,
            trialRenewalsCount = prefs[Keys.TRIAL_RENEWALS] ?: 0,
            permissionsUnlocked = prefs[Keys.PERMISSIONS_OPEN] ?: false,
            investedCapital = prefs[Keys.INVESTED_CAPITAL]?.toDoubleOrNull() ?: 10000.0
        )
    }

    suspend fun activateWithSerial(serialInput: String, planOverride: String? = null): Boolean {
        val clean = serialInput.trim()
        if (clean.length != 11 || clean != AaishaConstants.REQUIRED_ACTIVATION_SERIAL) {
            return false
        }
        val now = System.currentTimeMillis()
        context.licenseDataStore.edit { prefs ->
            val currentPlan = planOverride?.takeIf { it in AaishaConstants.LICENSE_PLANS }
                ?: (prefs[Keys.LICENSE_TYPE] ?: "شهري")
            val currentExpiry = prefs[Keys.LICENSE_EXPIRY] ?: 0L
            val renewNeeded = planOverride != null || currentExpiry <= now
            val newExpiry = if (renewNeeded) {
                now + (durationDaysForPlan(currentPlan) * 86_400_000L)
            } else {
                currentExpiry
            }
            prefs[Keys.IS_ACTIVATED] = true
            prefs[Keys.ACTIVE_SERIAL] = clean
            prefs[Keys.LICENSE_TYPE] = currentPlan
            if (renewNeeded || prefs[Keys.LICENSE_START] == null) {
                prefs[Keys.LICENSE_START] = now
            }
            prefs[Keys.LICENSE_EXPIRY] = newExpiry
            prefs[Keys.PERMISSIONS_OPEN] = true
        }
        return true
    }

    suspend fun renewLicenseWithSerial(serialInput: String, plan: String): Boolean {
        val clean = serialInput.trim()
        if (clean.length != 11 || clean != AaishaConstants.REQUIRED_ACTIVATION_SERIAL) {
            return false
        }
        val cleanPlan = if (plan in AaishaConstants.LICENSE_PLANS) plan else "شهري"
        val now = System.currentTimeMillis()
        val expiry = now + (durationDaysForPlan(cleanPlan) * 86_400_000L)
        context.licenseDataStore.edit { prefs ->
            prefs[Keys.IS_ACTIVATED] = true
            prefs[Keys.ACTIVE_SERIAL] = clean
            prefs[Keys.LICENSE_TYPE] = cleanPlan
            prefs[Keys.LICENSE_START] = now
            prefs[Keys.LICENSE_EXPIRY] = expiry
            prefs[Keys.PERMISSIONS_OPEN] = true
        }
        return true
    }

    suspend fun startOrResetTrialPeriod() {
        val now = System.currentTimeMillis()
        context.licenseDataStore.edit { prefs ->
            prefs[Keys.TRIAL_ACTIVE] = true
            prefs[Keys.TRIAL_START] = now
            prefs[Keys.TRIAL_SALES_USED] = 0
            prefs[Keys.PERMISSIONS_OPEN] = true
        }
    }

    suspend fun setLicensePlan(plan: String) {
        val cleanPlan = if (plan in AaishaConstants.LICENSE_PLANS) plan else "شهري"
        val now = System.currentTimeMillis()
        val expiry = now + (durationDaysForPlan(cleanPlan) * 86_400_000L)
        context.licenseDataStore.edit { prefs ->
            prefs[Keys.LICENSE_TYPE] = cleanPlan
            prefs[Keys.LICENSE_START] = now
            prefs[Keys.LICENSE_EXPIRY] = expiry
        }
    }

    suspend fun renewTrialAndOpenPermissions(currentLicenseType: String, currentRenewals: Int) {
        val now = System.currentTimeMillis()
        context.licenseDataStore.edit { prefs ->
            prefs[Keys.TRIAL_ACTIVE] = true
            prefs[Keys.TRIAL_START] = now
            prefs[Keys.TRIAL_SALES_USED] = 0
            prefs[Keys.TRIAL_RENEWALS] = currentRenewals + 1
            prefs[Keys.PERMISSIONS_OPEN] = true
            prefs[Keys.LICENSE_START] = now
            prefs[Keys.LICENSE_EXPIRY] = now + (durationDaysForPlan(currentLicenseType) * 86_400_000L)
        }
    }

    suspend fun consumeTrialSaleInvoice(current: LicenseTrialState): Pair<Boolean, String?> {
        if (current.isLicenseExpired) return false to current.trialLockReason
        if (current.isActivatedAndValid) return true to null
        if (!current.isTrialCurrentlyValid) {
            return false to current.trialLockReason
        }
        val nextCount = current.trialSalesUsed + 1
        val expiredByCount = nextCount >= AaishaConstants.TRIAL_MAX_SALES_INVOICES
        val expiredByDays = current.trialDaysElapsed >= AaishaConstants.TRIAL_MAX_DAYS
        context.licenseDataStore.edit { prefs ->
            prefs[Keys.TRIAL_SALES_USED] = nextCount
            if (expiredByCount || expiredByDays) {
                prefs[Keys.TRIAL_ACTIVE] = false
            }
        }
        val alert = if (expiredByCount || expiredByDays) {
            "تم إغلاق الفترة التجريبية تلقائياً بعد إتمام $nextCount فاتورة بيع. يرجى سرعة التفعيل بسريل البرنامج."
        } else null
        return true to alert
    }

    suspend fun saveInvestedCapital(capital: Double) {
        context.licenseDataStore.edit { prefs ->
            prefs[Keys.INVESTED_CAPITAL] = capital.coerceAtLeast(0.0).toString()
        }
    }
}
