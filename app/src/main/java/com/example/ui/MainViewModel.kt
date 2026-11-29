package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BlexyonRepository
import com.example.data.RadarLimitException
import com.example.data.SaveRadarOutcome
import com.example.localization.AppLanguage
import com.example.model.AlertFilter
import com.example.model.AlertItem
import com.example.model.DailyDigest
import com.example.model.Radar
import com.example.model.RadarDraft
import com.example.model.SubscriptionTier
import com.example.model.ThemeMode
import com.example.model.UiState
import com.example.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

sealed interface UiEvent {
    data class Message(val text: String) : UiEvent
    data object ActionFailed : UiEvent
    data object LimitReached : UiEvent
    data class RadarSaved(val usedServer: Boolean) : UiEvent
    data class PurchaseVerified(val tier: SubscriptionTier) : UiEvent
    data class ExportCsv(val csvContent: String) : UiEvent
}

class MainViewModel(
    private val repository: BlexyonRepository,
    private val currentUserId: String,
    initialDisplayName: String,
    initialLanguage: AppLanguage,
    initialThemeMode: ThemeMode
) : ViewModel() {

    val userProfile: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = unwrapFirestoreError(error)
            if (fsErr == null && error is CancellationException) throw error
            val root = fsErr ?: error
            Log.w(TAG, "Error observing user profile", root)
            emit(UiState.Error(root.message ?: "Failed to load profile"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val radarsState: StateFlow<UiState<List<Radar>>> = repository.observeRadars(currentUserId)
        .map<List<Radar>, UiState<List<Radar>>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = unwrapFirestoreError(error)
            if (fsErr == null && error is CancellationException) throw error
            val root = fsErr ?: error
            Log.w(TAG, "Error observing radars", root)
            emit(UiState.Error(root.message ?: "Failed to load radars"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val alertsState: StateFlow<UiState<List<AlertItem>>> = repository.observeAlerts(currentUserId)
        .map<List<AlertItem>, UiState<List<AlertItem>>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = unwrapFirestoreError(error)
            if (fsErr == null && error is CancellationException) throw error
            val root = fsErr ?: error
            Log.w(TAG, "Error observing alerts", root)
            emit(UiState.Error(root.message ?: "Failed to load alerts"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val digestsState: StateFlow<UiState<List<DailyDigest>>> = repository.observeDigests(currentUserId)
        .map<List<DailyDigest>, UiState<List<DailyDigest>>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = unwrapFirestoreError(error)
            if (fsErr == null && error is CancellationException) throw error
            val root = fsErr ?: error
            Log.w(TAG, "Error observing digests", root)
            emit(UiState.Error(root.message ?: "Failed to load digests"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    private val _selectedFilter = MutableStateFlow(AlertFilter.ALL)
    val selectedFilter: StateFlow<AlertFilter> = _selectedFilter.asStateFlow()

    val filteredAlerts: StateFlow<UiState<List<AlertItem>>> =
        combine(alertsState, _selectedFilter) { state, filter ->
            when (state) {
                is UiState.Success -> {
                    val items = when (filter) {
                        AlertFilter.ALL -> state.data
                        AlertFilter.EARLY -> state.data.filter { it.earlySignal }
                        AlertFilter.UNREAD -> state.data.filter { !it.read }
                        AlertFilter.SAVED -> state.data.filter { it.saved }
                    }
                    UiState.Success(items)
                }
                else -> state
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    private val _isSavingRadar = MutableStateFlow(false)
    val isSavingRadar: StateFlow<Boolean> = _isSavingRadar.asStateFlow()

    private val _isVerifyingPurchase = MutableStateFlow(false)
    val isVerifyingPurchase: StateFlow<Boolean> = _isVerifyingPurchase.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>()
    val events = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            val fcmToken = try {
                FirebaseMessaging.getInstance().token.await()
            } catch (_: Exception) {
                null
            }
            repository.ensureUserProfile(
                displayName = initialDisplayName,
                preferredLanguage = initialLanguage.code,
                themeMode = initialThemeMode,
                fcmToken = fcmToken
            )
        }
    }

    fun setAlertFilter(filter: AlertFilter) {
        _selectedFilter.value = filter
    }

    fun syncLanguagePreference(lang: AppLanguage) {
        viewModelScope.launch {
            repository.updateUserPreferences(preferredLanguage = lang.code)
        }
    }

    fun syncThemePreference(mode: ThemeMode) {
        viewModelScope.launch {
            repository.updateUserPreferences(themeMode = mode)
        }
    }

    fun updateDigestHour(hourUtc: Int) {
        viewModelScope.launch {
            val res = repository.updateUserPreferences(digestHourUtc = hourUtc)
            res.onFailure { emitFailure(it) }
        }
    }

    fun updateInstantPush(enabled: Boolean) {
        viewModelScope.launch {
            val fcmToken = if (enabled) {
                try {
                    FirebaseMessaging.getInstance().token.await()
                } catch (_: Exception) {
                    null
                }
            } else null
            val res = repository.updateUserPreferences(
                instantPushEnabled = enabled,
                fcmToken = fcmToken
            )
            res.onFailure { emitFailure(it) }
        }
    }

    fun saveRadar(draft: RadarDraft, onDone: () -> Unit) {
        val profile = (userProfile.value as? UiState.Success)?.data
        val tier = SubscriptionTier.fromWire(profile?.subscriptionTier)
        val limit = (profile?.radarLimit ?: tier.defaultLimit.toLong()).toInt()
        val activeCount = ((radarsState.value as? UiState.Success)?.data ?: emptyList())
            .count { it.active }

        viewModelScope.launch {
            _isSavingRadar.value = true
            val result: Result<SaveRadarOutcome> = repository.saveRadar(
                draft = draft,
                currentTier = tier,
                currentActiveCount = activeCount,
                radarLimit = limit
            )
            _isSavingRadar.value = false
            result.onSuccess { outcome ->
                onDone()
                _events.emit(UiEvent.RadarSaved(outcome.usedServerCompiler))
            }.onFailure { err ->
                if (err is RadarLimitException) {
                    _events.emit(UiEvent.LimitReached)
                } else {
                    emitFailure(err)
                }
            }
        }
    }

    fun verifyPlayPurchase(purchaseToken: String, productId: String, packageName: String) {
        viewModelScope.launch {
            _isVerifyingPurchase.value = true
            val res = repository.verifyPlayPurchase(purchaseToken, productId, packageName)
            _isVerifyingPurchase.value = false
            res.onSuccess { verifiedTier ->
                _events.emit(UiEvent.PurchaseVerified(verifiedTier))
            }.onFailure { err ->
                emitFailure(err)
            }
        }
    }

    fun toggleRadarActive(radar: Radar) {
        viewModelScope.launch {
            val res = repository.toggleRadarActive(radar.id, !radar.active)
            res.onFailure { emitFailure(it) }
        }
    }

    fun deleteRadar(radarId: String) {
        viewModelScope.launch {
            val res = repository.deleteRadar(radarId)
            res.onFailure { emitFailure(it) }
        }
    }

    fun toggleAlertRead(alert: AlertItem) {
        viewModelScope.launch {
            val res = repository.updateAlertFlags(alert.id, read = !alert.read, saved = alert.saved)
            res.onFailure { emitFailure(it) }
        }
    }

    fun toggleAlertSaved(alert: AlertItem) {
        viewModelScope.launch {
            val res = repository.updateAlertFlags(alert.id, read = alert.read, saved = !alert.saved)
            res.onFailure { emitFailure(it) }
        }
    }

    fun markAlertRead(alert: AlertItem) {
        if (alert.read) return
        viewModelScope.launch {
            repository.updateAlertFlags(alert.id, read = true, saved = alert.saved)
        }
    }

    fun deleteAlert(alertId: String) {
        viewModelScope.launch {
            val res = repository.deleteAlert(alertId)
            res.onFailure { emitFailure(it) }
        }
    }

    private suspend fun emitFailure(error: Throwable) {
        val msg = error.localizedMessage?.takeIf { it.isNotBlank() }
        if (msg != null) _events.emit(UiEvent.Message(msg))
        else _events.emit(UiEvent.ActionFailed)
    }

    fun requestExportCsv() {
        val alerts = (alertsState.value as? UiState.Success)?.data ?: emptyList()
        viewModelScope.launch {
            if (alerts.isEmpty()) {
                _events.emit(UiEvent.ExportCsv(""))
                return@launch
            }
            val header = "Radar,Title,KeyValue,Score,EarlySignal,Sources,Url\n"
            val rows = alerts.joinToString("\n") { a ->
                listOf(
                    csvEscape(a.radarTitle),
                    csvEscape(a.titleTranslated),
                    csvEscape(a.extractedKeyValue),
                    a.matchScore.toString(),
                    a.earlySignal.toString(),
                    a.sourcesCount.toString(),
                    csvEscape(a.primaryUrl)
                ).joinToString(",")
            }
            _events.emit(UiEvent.ExportCsv(header + rows))
        }
    }

    private fun csvEscape(value: String): String =
        "\"" + value.replace("\"", "\"\"") + "\""

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private companion object {
        const val TAG = "MainVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
