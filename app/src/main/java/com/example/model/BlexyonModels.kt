package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ThemeMode(val wireValue: String) {
    DARK("dark"),
    LIGHT("light"),
    SYSTEM("system");

    companion object {
        fun fromWire(raw: String?): ThemeMode =
            entries.firstOrNull { it.wireValue == raw } ?: DARK
    }
}

enum class SubscriptionTier(val wireValue: String, val defaultLimit: Int) {
    FREE("free", 2),
    PRO("pro", 15),
    MAX("max", 50);

    companion object {
        fun fromWire(raw: String?): SubscriptionTier =
            entries.firstOrNull { it.wireValue == raw } ?: FREE
    }
}

enum class RadarCategory(val wireValue: String) {
    DEALS("deals"),
    JOBS("jobs"),
    TECH("tech"),
    FINANCE("finance"),
    SPORTS("sports"),
    COMPETITORS("competitors"),
    CUSTOM("custom");

    companion object {
        fun fromWire(raw: String?): RadarCategory =
            entries.firstOrNull { it.wireValue == raw } ?: CUSTOM
    }
}

enum class AlertFilter {
    ALL,
    EARLY,
    UNREAD,
    SAVED
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val preferredLanguage: String = "ar",
    val themeMode: String = "dark",
    val digestHourUtc: Long = 8L,
    val instantPushEnabled: Boolean = true,
    val fcmToken: String? = null,
    val subscriptionTier: String = "free",
    val radarLimit: Long = 2L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Radar(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val rawPrompt: String = "",
    val compiledQuery: String = "",
    val includeCriteria: String = "",
    val excludeCriteria: String = "",
    val category: String = "custom",
    val targetLanguage: String = "ar",
    val cadenceHours: Long = 24L,
    val priorityMode: String = "digest",
    val active: Boolean = true,
    val sourceUrl: String? = null,
    val exaMonitorId: String? = null,
    val matchCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AlertItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val radarId: String = "",
    val radarTitle: String = "",
    val eventClusterId: String = "",
    val titleTranslated: String = "",
    val summaryTranslated: String = "",
    val whyItMatched: String = "",
    val extractedKeyValue: String = "",
    val matchScore: Long = 0L,
    val earlySignal: Boolean = false,
    val sourcesCount: Long = 1L,
    val primaryUrl: String = "",
    val read: Boolean = false,
    val saved: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyDigest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val headline: String = "",
    val summaryBody: String = "",
    val highlightsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class RadarDraft(
    val radarId: String? = null,
    val title: String = "",
    val rawPrompt: String = "",
    val includeCriteria: String = "",
    val excludeCriteria: String = "",
    val category: RadarCategory = RadarCategory.CUSTOM,
    val targetLanguage: String = "ar",
    val cadenceHours: Int = 24,
    val priorityMode: String = "digest",
    val active: Boolean = true,
    val sourceUrl: String = ""
)

data class RadarTemplateItem(
    val id: String,
    val category: RadarCategory,
    val title: String,
    val description: String,
    val prompt: String,
    val includeCriteria: String,
    val excludeCriteria: String
)
