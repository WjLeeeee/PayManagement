package com.woojin.paymanagement.utils

import android.content.Context
import android.content.SharedPreferences

actual class PreferencesManager(private val context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("pay_management_prefs", Context.MODE_PRIVATE)
    
    actual fun getPayday(): Int {
        return prefs.getInt("payday", 25) // 기본값 25일
    }
    
    actual fun setPayday(day: Int) {
        prefs.edit().putInt("payday", day).apply()
    }
    
    actual fun isPaydaySet(): Boolean {
        return prefs.contains("payday")
    }
    
    actual fun getPaydayAdjustment(): PaydayAdjustment {
        val adjustment = prefs.getString("payday_adjustment", PaydayAdjustment.BEFORE_WEEKEND.name)
        return PaydayAdjustment.valueOf(adjustment ?: PaydayAdjustment.BEFORE_WEEKEND.name)
    }
    
    actual fun setPaydayAdjustment(adjustment: PaydayAdjustment) {
        prefs.edit().putString("payday_adjustment", adjustment.name).apply()
    }
    
    actual fun isCalendarTutorialCompleted(): Boolean {
        return prefs.getBoolean("calendar_tutorial_completed", false)
    }

    actual fun setCalendarTutorialCompleted() {
        prefs.edit().putBoolean("calendar_tutorial_completed", true).apply()
    }

    actual fun isMoneyVisible(): Boolean {
        return prefs.getBoolean("money_visible", true) // 기본값 true (보임)
    }

    actual fun setMoneyVisible(visible: Boolean) {
        prefs.edit().putBoolean("money_visible", visible).apply()
    }

    actual fun getThemeMode(): ThemeMode {
        val mode = prefs.getString("theme_mode", ThemeMode.SYSTEM.name)
        return ThemeMode.valueOf(mode ?: ThemeMode.SYSTEM.name)
    }

    actual fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString("theme_mode", mode.name).apply()
    }

    actual fun getMonthlySalary(): Double {
        return prefs.getFloat("monthly_salary", 0f).toDouble()
    }

    actual fun setMonthlySalary(salary: Double) {
        prefs.edit().putFloat("monthly_salary", salary.toFloat()).apply()
    }

    // 광고 제거 관련
    actual fun getAdRemovalExpiryTime(): Long {
        return prefs.getLong("ad_removal_expiry_time", 0L)
    }

    actual fun setAdRemovalExpiryTime(expiryTime: Long) {
        prefs.edit().putLong("ad_removal_expiry_time", expiryTime).apply()
    }

    actual fun isAdRemovalActive(): Boolean {
        val expiryTime = getAdRemovalExpiryTime()
        return expiryTime > System.currentTimeMillis()
    }

    // 쿠폰 관련
    actual fun isCouponUsed(couponCode: String): Boolean {
        return prefs.getBoolean("coupon_used_$couponCode", false)
    }

    actual fun markCouponAsUsed(couponCode: String) {
        prefs.edit().putBoolean("coupon_used_$couponCode", true).apply()
    }

    // 마지막으로 체크한 급여 기간 시작일
    actual fun getLastCheckedPayPeriodStartDate(): String? {
        return prefs.getString("last_checked_pay_period_start_date", null)
    }

    actual fun setLastCheckedPayPeriodStartDate(date: String) {
        prefs.edit().putString("last_checked_pay_period_start_date", date).apply()
    }

    // 권한 안내 다이얼로그 표시 여부
    actual fun isPermissionGuideShown(): Boolean {
        return prefs.getBoolean("permission_guide_shown", false)
    }

    actual fun setPermissionGuideShown() {
        prefs.edit().putBoolean("permission_guide_shown", true).apply()
    }

    actual fun isMoveTransactionHintSeen(): Boolean {
        return prefs.getBoolean("move_transaction_hint_seen", false)
    }

    actual fun setMoveTransactionHintSeen() {
        prefs.edit().putBoolean("move_transaction_hint_seen", true).apply()
    }

    actual fun getHolidaysRefreshedAt(): Long {
        return prefs.getLong("holidays_refreshed_at", 0L)
    }

    actual fun setHolidaysRefreshedAt(time: Long) {
        prefs.edit().putLong("holidays_refreshed_at", time).apply()
    }

    // 언어 설정
    actual fun getSystemLanguageCode(): String {
        val locale = java.util.Locale.getDefault().language
        return if (locale == "ko" || locale == "en") locale else "ko"
    }

    actual fun getLanguageCode(): String {
        if (!prefs.contains("language_code")) {
            return getSystemLanguageCode()
        }
        return prefs.getString("language_code", "ko") ?: "ko"
    }

    actual fun setLanguageCode(code: String) {
        prefs.edit().putString("language_code", code).apply()
    }

    // 반복 거래 자동 실행
    actual fun isRecurringAutoExecuteEnabled(): Boolean {
        return prefs.getBoolean("recurring_auto_execute", false)
    }

    actual fun setRecurringAutoExecuteEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("recurring_auto_execute", enabled).apply()
    }

    actual fun getRecurringLastCheckDate(): String? {
        return prefs.getString("recurring_last_check_date", null)
    }

    actual fun setRecurringLastCheckDate(date: String) {
        prefs.edit().putString("recurring_last_check_date", date).apply()
    }

    actual fun getBudgetNotificationShownKeys(): String {
        return prefs.getString("budget_notification_shown_keys", "") ?: ""
    }

    actual fun setBudgetNotificationShownKeys(keys: String) {
        prefs.edit().putString("budget_notification_shown_keys", keys).apply()
    }

    actual fun isReviewRequested(): Boolean = prefs.getBoolean("review_requested", false)

    actual fun setReviewRequested() {
        prefs.edit().putBoolean("review_requested", true).apply()
    }

    actual fun getSharedRoomId(): String? = prefs.getString("shared_room_id", null)

    actual fun setSharedRoomId(roomId: String?) {
        prefs.edit().putString("shared_room_id", roomId).apply()
    }

    actual fun isSharedMode(): Boolean = prefs.getBoolean("is_shared_mode", false)

    actual fun setIsSharedMode(enabled: Boolean) {
        prefs.edit().putBoolean("is_shared_mode", enabled).apply()
    }
}