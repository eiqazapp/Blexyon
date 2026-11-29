package com.example.localization

import androidx.compose.runtime.compositionLocalOf
import com.example.model.RadarCategory

enum class AppLanguage(
    val code: String,
    val nativeName: String,
    val shortCode: String,
    val isRtl: Boolean
) {
    AR("ar", "العربية", "AR", true),
    EN("en", "English", "EN", false),
    FR("fr", "Français", "FR", false),
    ES("es", "Español", "ES", false),
    PT("pt", "Português", "PT", false),
    DE("de", "Deutsch", "DE", false),
    IT("it", "Italiano", "IT", false);

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: AR
    }
}

data class BlexyonStrings(
    val appName: String,
    val tagline: String,
    // Onboarding
    val skip: String,
    val next: String,
    val getStarted: String,
    val onboarding1Title: String,
    val onboarding1Body: String,
    val onboarding2Title: String,
    val onboarding2Body: String,
    val onboarding3Title: String,
    val onboarding3Body: String,
    // Auth
    val authWelcomeTitle: String,
    val authWelcomeSubtitle: String,
    val signInWithGoogle: String,
    val signingIn: String,
    val authSignInCancelled: String,
    val authAppCheckNote: String,
    val authSecurityBadge: String,
    val orDivider: String,
    val emailSignInTab: String,
    val emailSignUpTab: String,
    val displayNameLabel: String,
    val emailLabel: String,
    val passwordLabel: String,
    val forgotPassword: String,
    val resetEmailSent: String,
    val invalidEmailMsg: String,
    val invalidPasswordMsg: String,
    val emailSignInAction: String,
    val emailCreateAction: String,
    val authErrorInvalidCredentials: String,
    val authErrorEmailInUse: String,
    val authErrorWeakPassword: String,
    val authErrorTooManyRequests: String,
    val authErrorNetwork: String,
    val authSwitchToSignUp: String,
    val authSwitchToSignIn: String,
    val newUserPrompt: String,
    // Bottom Nav & FAB
    val tabSignals: String,
    val tabRadars: String,
    val tabTemplates: String,
    val tabSettings: String,
    val newRadarFab: String,
    // Signals Feed
    val filterAll: String,
    val filterEarly: String,
    val filterUnread: String,
    val filterSaved: String,
    val dailyDigestTitle: String,
    val dailyDigestSubtitle: String,
    val dailyDigestEmpty: String,
    val openBriefing: String,
    val earlySignalBadge: String,
    val matchScoreLabel: String,
    val whyItMatchedLabel: String,
    val sourcesMergedFormat: String,
    val saveLabel: String,
    val savedLabel: String,
    val markReadLabel: String,
    val markUnreadLabel: String,
    val deleteLabel: String,
    val openSourceLabel: String,
    val detailsLabel: String,
    val emptySignalsTitle: String,
    val emptySignalsBody: String,
    val exploreTemplatesCta: String,
    val createFirstRadarCta: String,
    // Radars
    val quotaLabelFormat: String,
    val upgradeBtn: String,
    val activeLabel: String,
    val pausedLabel: String,
    val cadence24h: String,
    val cadence3h: String,
    val cadence1h: String,
    val modeInstant: String,
    val modeDigest: String,
    val matchesCountFormat: String,
    val editLabel: String,
    val emptyRadarsTitle: String,
    val emptyRadarsBody: String,
    // Radar Editor Sheet
    val createRadarTitle: String,
    val editRadarTitle: String,
    val promptFieldLabel: String,
    val promptFieldHint: String,
    val titleFieldLabel: String,
    val titleFieldHint: String,
    val includeFieldLabel: String,
    val includeFieldHint: String,
    val excludeFieldLabel: String,
    val excludeFieldHint: String,
    val categoryLabel: String,
    val targetLanguageLabel: String,
    val scanCadenceLabel: String,
    val deliveryModeLabel: String,
    val sourceUrlLabel: String,
    val sourceUrlHint: String,
    val saveRadarCta: String,
    val compilingRadar: String,
    val proRequiredBadge: String,
    val maxRequiredBadge: String,
    val radarLimitReachedMsg: String,
    val radarSavedServerMsg: String,
    val radarSavedFallbackMsg: String,
    // Templates
    val templatesHeader: String,
    val templatesSubtitle: String,
    val useTemplateCta: String,
    val catAll: String,
    val catDeals: String,
    val catJobs: String,
    val catTech: String,
    val catFinance: String,
    val catSports: String,
    val catCompetitors: String,
    val catCustom: String,
    // Settings & Paywall
    val currentPlanLabel: String,
    val manageUpgradeCta: String,
    val languageSettingLabel: String,
    val themeSettingLabel: String,
    val themeDark: String,
    val themeLight: String,
    val themeSystem: String,
    val instantPushTitle: String,
    val instantPushSubtitle: String,
    val notificationPermissionDenied: String,
    val digestHourLabel: String,
    val serverSecurityTitle: String,
    val serverSecurityBody: String,
    val exportSignalsCta: String,
    val exportNoSignals: String,
    val signOutCta: String,
    // Paywall
    val paywallTitle: String,
    val paywallSubtitle: String,
    val billingMonthly: String,
    val billingYearly: String,
    val save37Badge: String,
    val trial7DaysBadge: String,
    val tierFreeName: String,
    val tierProName: String,
    val tierMaxName: String,
    val tierFreePrice: String,
    val tierProMonthlyPrice: String,
    val tierProYearlyPrice: String,
    val tierMaxMonthlyPrice: String,
    val tierMaxYearlyPrice: String,
    val freeFeatures: List<String>,
    val proFeatures: List<String>,
    val maxFeatures: List<String>,
    val subscribeViaPlayNote: String,
    val currentTierBadge: String,
    val subscribePlanCta: String,
    val restorePurchasesCta: String,
    val billingUnavailableMsg: String,
    val purchaseVerifiedMsg: String,
    val widgetEmptyTitle: String,
    val widgetEmptySubtitle: String,
    val widgetUnreadSuffix: String,
    val actionFailedMsg: String,
    val closeLabel: String,
    val retryLabel: String
) {
    fun categoryLabel(category: RadarCategory): String = when (category) {
        RadarCategory.DEALS -> catDeals
        RadarCategory.JOBS -> catJobs
        RadarCategory.TECH -> catTech
        RadarCategory.FINANCE -> catFinance
        RadarCategory.SPORTS -> catSports
        RadarCategory.COMPETITORS -> catCompetitors
        RadarCategory.CUSTOM -> catCustom
    }

    companion object {
        fun forLanguage(lang: AppLanguage): BlexyonStrings = when (lang) {
            AppLanguage.AR -> StringsAr
            AppLanguage.EN -> StringsEn
            AppLanguage.FR -> StringsFr
            AppLanguage.ES -> StringsEs
            AppLanguage.PT -> StringsPt
            AppLanguage.DE -> StringsDe
            AppLanguage.IT -> StringsIt
        }
    }
}

val LocalBlexyonStrings = compositionLocalOf { StringsEn }
