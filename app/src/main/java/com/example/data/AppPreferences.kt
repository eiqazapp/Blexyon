package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.localization.AppLanguage
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AppPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _language = MutableStateFlow(
        AppLanguage.fromCode(prefs.getString(KEY_LANGUAGE, AppLanguage.AR.code))
    )
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _themeMode = MutableStateFlow(
        ThemeMode.fromWire(prefs.getString(KEY_THEME, ThemeMode.DARK.wireValue))
    )
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _onboardingCompleted = MutableStateFlow(
        prefs.getBoolean(KEY_ONBOARDING_COMPLETED, false)
    )
    val onboardingCompleted: StateFlow<Boolean> = _onboardingCompleted.asStateFlow()

    fun setLanguage(lang: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, lang.code).apply()
        _language.value = lang
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.wireValue).apply()
        _themeMode.value = mode
    }

    fun markOnboardingCompleted() {
        prefs.edit().putBoolean(KEY_ONBOARDING_COMPLETED, true).apply()
        _onboardingCompleted.value = true
    }

    fun saveWidgetSummary(unreadCount: Int, latestRadar: String, latestTitle: String) {
        prefs.edit()
            .putInt(KEY_WIDGET_UNREAD, unreadCount)
            .putString(KEY_WIDGET_RADAR, latestRadar)
            .putString(KEY_WIDGET_TITLE, latestTitle)
            .apply()
    }

    fun getWidgetUnreadCount(): Int = prefs.getInt(KEY_WIDGET_UNREAD, 0)
    fun getWidgetLatestRadar(): String = prefs.getString(KEY_WIDGET_RADAR, "") ?: ""
    fun getWidgetLatestTitle(): String = prefs.getString(KEY_WIDGET_TITLE, "") ?: ""

    companion object {
        private const val PREFS_NAME = "blexyon_prefs"
        private const val KEY_LANGUAGE = "preferred_language"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
        private const val KEY_WIDGET_UNREAD = "widget_unread_count"
        private const val KEY_WIDGET_RADAR = "widget_latest_radar"
        private const val KEY_WIDGET_TITLE = "widget_latest_title"
    }
}
