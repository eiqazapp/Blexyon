package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.example.model.AlertItem
import com.example.model.DailyDigest
import com.example.model.Radar
import com.example.model.RadarCategory
import com.example.model.RadarDraft
import com.example.model.SubscriptionTier
import com.example.model.ThemeMode
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class RadarLimitException : Exception("RADAR_LIMIT_REACHED")

data class SaveRadarOutcome(val usedServerCompiler: Boolean)

class BlexyonRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val httpClient: OkHttpClient = defaultHttpClient()
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in before accessing Firestore.")
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid"
        val docRef = db.collection("users").document(uid)
        emitAll(
            docRef.snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeRadars(userId: String): Flow<List<Radar>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid/radars"
        emitAll(
            db.collection("users").document(uid).collection("radars")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Radar::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeAlerts(userId: String): Flow<List<AlertItem>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid/alerts"
        emitAll(
            db.collection("users").document(uid).collection("alerts")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AlertItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeDigests(userId: String): Flow<List<DailyDigest>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid/digests"
        emitAll(
            db.collection("users").document(uid).collection("digests")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(14)
                .snapshots()
                .map { snap ->
                    snap.toObjects(DailyDigest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(
        displayName: String,
        preferredLanguage: String,
        themeMode: ThemeMode,
        fcmToken: String? = null
    ): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val safeName = displayName.trim().ifBlank { "Blexyon User" }.take(100)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "preferredLanguage" to preferredLanguage,
                    "themeMode" to themeMode.wireValue,
                    "digestHourUtc" to 8L,
                    "instantPushEnabled" to true,
                    "fcmToken" to fcmToken?.take(512),
                    "subscriptionTier" to SubscriptionTier.FREE.wireValue,
                    "radarLimit" to 2L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else if (!fcmToken.isNullOrBlank()) {
                docRef.update(
                    mapOf(
                        "fcmToken" to fcmToken.take(512),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateUserPreferences(
        preferredLanguage: String? = null,
        themeMode: ThemeMode? = null,
        digestHourUtc: Int? = null,
        instantPushEnabled: Boolean? = null,
        fcmToken: String? = null
    ): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (preferredLanguage != null) updates["preferredLanguage"] = preferredLanguage
            if (themeMode != null) updates["themeMode"] = themeMode.wireValue
            if (digestHourUtc != null) updates["digestHourUtc"] = digestHourUtc.coerceIn(0, 23).toLong()
            if (instantPushEnabled != null) updates["instantPushEnabled"] = instantPushEnabled
            if (!fcmToken.isNullOrBlank()) updates["fcmToken"] = fcmToken.take(512)

            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveRadar(
        draft: RadarDraft,
        currentTier: SubscriptionTier,
        currentActiveCount: Int,
        radarLimit: Int
    ): Result<SaveRadarOutcome> {
        var docPath = "users/unknown/radars"
        return try {
            val uid = requireUserId()
            val isEdit = !draft.radarId.isNullOrBlank()
            if (!isEdit && currentActiveCount >= radarLimit) {
                return Result.failure(RadarLimitException())
            }

            val cleanPrompt = draft.rawPrompt.trim().take(2000)
            require(cleanPrompt.isNotBlank()) { "Prompt must not be blank." }

            val enforcedCadence = when (currentTier) {
                SubscriptionTier.FREE -> 24
                SubscriptionTier.PRO -> if (draft.cadenceHours == 1) 3 else draft.cadenceHours
                SubscriptionTier.MAX -> draft.cadenceHours
            }
            val enforcedPriority = if (currentTier == SubscriptionTier.FREE) "digest" else draft.priorityMode

            // 1. Try server-side Cloud Function (parseRadarIntent) using Firebase Auth ID Token
            val idToken = auth.currentUser?.getIdToken(false)?.await()?.token
            if (!idToken.isNullOrBlank()) {
                val serverResult = callParseRadarIntent(
                    idToken = idToken,
                    draft = draft.copy(
                        rawPrompt = cleanPrompt,
                        cadenceHours = enforcedCadence,
                        priorityMode = enforcedPriority
                    )
                )
                if (serverResult.isSuccess) {
                    return Result.success(SaveRadarOutcome(usedServerCompiler = true))
                }
                val err = serverResult.exceptionOrNull()
                if (err is RadarLimitException) {
                    return Result.failure(err)
                }
                Log.w(TAG, "Cloud Function parseRadarIntent unavailable, falling back to direct Firestore save: ${err?.message}")
            }

            // 2. Fallback to direct Firestore write (rules enforce ownership, schema & bounds)
            val radarsCol = db.collection("users").document(uid).collection("radars")
            val editRadarId = draft.radarId?.takeIf { it.isNotBlank() }
            val docRef = if (editRadarId != null) radarsCol.document(editRadarId) else radarsCol.document()
            docPath = docRef.path

            val derivedTitle = draft.title.trim()
                .ifBlank { cleanPrompt.take(48).trim() }
                .take(120)
            val cleanInclude = draft.includeCriteria.trim().take(1000)
            val cleanExclude = draft.excludeCriteria.trim().take(1000)
            val cleanUrl = draft.sourceUrl.trim().take(1000).takeIf { it.isNotEmpty() }

            if (isEdit) {
                val updates = mapOf(
                    "title" to derivedTitle,
                    "rawPrompt" to cleanPrompt,
                    "compiledQuery" to cleanPrompt,
                    "includeCriteria" to cleanInclude,
                    "excludeCriteria" to cleanExclude,
                    "category" to draft.category.wireValue,
                    "targetLanguage" to draft.targetLanguage,
                    "cadenceHours" to enforcedCadence.toLong(),
                    "priorityMode" to enforcedPriority,
                    "active" to draft.active,
                    "sourceUrl" to cleanUrl,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.update(updates).await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "title" to derivedTitle,
                    "rawPrompt" to cleanPrompt,
                    "compiledQuery" to cleanPrompt,
                    "includeCriteria" to cleanInclude,
                    "excludeCriteria" to cleanExclude,
                    "category" to draft.category.wireValue,
                    "targetLanguage" to draft.targetLanguage,
                    "cadenceHours" to enforcedCadence.toLong(),
                    "priorityMode" to enforcedPriority,
                    "active" to draft.active,
                    "sourceUrl" to cleanUrl,
                    "matchCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(SaveRadarOutcome(usedServerCompiler = false))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun callParseRadarIntent(
        idToken: String,
        draft: RadarDraft
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val jsonBody = JSONObject().apply {
                if (!draft.radarId.isNullOrBlank()) put("radarId", draft.radarId)
                put("rawPrompt", draft.rawPrompt)
                if (draft.title.isNotBlank()) put("title", draft.title.trim())
                if (draft.includeCriteria.isNotBlank()) put("includeCriteria", draft.includeCriteria.trim())
                if (draft.excludeCriteria.isNotBlank()) put("excludeCriteria", draft.excludeCriteria.trim())
                put("category", draft.category.wireValue)
                put("targetLanguage", draft.targetLanguage)
                put("cadenceHours", draft.cadenceHours)
                put("priorityMode", draft.priorityMode)
                put("active", draft.active)
                if (draft.sourceUrl.isNotBlank()) put("sourceUrl", draft.sourceUrl.trim())
            }
            val appCheckToken = try {
                FirebaseAppCheck.getInstance().getAppCheckToken(false).await().token
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.w(TAG, "Unable to fetch App Check token: ${e.message}")
                null
            }
            val requestBuilder = Request.Builder()
                .url(PARSE_RADAR_INTENT_URL)
                .addHeader("Authorization", "Bearer $idToken")
                .addHeader("Content-Type", "application/json")
            if (!appCheckToken.isNullOrBlank()) {
                requestBuilder.addHeader("X-Firebase-AppCheck", appCheckToken)
            }
            val request = requestBuilder
                .post(jsonBody.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()

            httpClient.newCall(request).execute().use { response ->
                when {
                    response.isSuccessful -> Result.success(Unit)
                    response.code == 403 -> Result.failure(RadarLimitException())
                    else -> Result.failure(IOException("HTTP ${response.code}"))
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleRadarActive(radarId: String, active: Boolean): Result<Unit> {
        var docPath = "users/unknown/radars/$radarId"
        return try {
            val uid = requireUserId()
            require(radarId.isNotBlank())
            docPath = "users/$uid/radars/$radarId"
            db.collection("users").document(uid).collection("radars").document(radarId)
                .update(
                    mapOf(
                        "active" to active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteRadar(radarId: String): Result<Unit> {
        var docPath = "users/unknown/radars/$radarId"
        return try {
            val uid = requireUserId()
            require(radarId.isNotBlank())
            docPath = "users/$uid/radars/$radarId"
            db.collection("users").document(uid).collection("radars").document(radarId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateAlertFlags(alertId: String, read: Boolean, saved: Boolean): Result<Unit> {
        var docPath = "users/unknown/alerts/$alertId"
        return try {
            val uid = requireUserId()
            require(alertId.isNotBlank())
            docPath = "users/$uid/alerts/$alertId"
            db.collection("users").document(uid).collection("alerts").document(alertId)
                .update(
                    mapOf(
                        "read" to read,
                        "saved" to saved,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteAlert(alertId: String): Result<Unit> {
        var docPath = "users/unknown/alerts/$alertId"
        return try {
            val uid = requireUserId()
            require(alertId.isNotBlank())
            docPath = "users/$uid/alerts/$alertId"
            db.collection("users").document(uid).collection("alerts").document(alertId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun verifyPlayPurchase(
        purchaseToken: String,
        productId: String,
        packageName: String
    ): Result<SubscriptionTier> = withContext(Dispatchers.IO) {
        try {
            requireUserId()
            val idToken = auth.currentUser?.getIdToken(false)?.await()?.token
                ?: return@withContext Result.failure(IllegalStateException("Missing auth token"))
            val appCheckToken = try {
                FirebaseAppCheck.getInstance().getAppCheckToken(false).await().token
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.w(TAG, "Unable to fetch App Check token for Play verification: ${e.message}")
                null
            }

            val jsonBody = JSONObject().apply {
                put("purchaseToken", purchaseToken)
                put("productId", productId)
                put("packageName", packageName)
            }
            val requestBuilder = Request.Builder()
                .url(VERIFY_PLAY_PURCHASE_URL)
                .addHeader("Authorization", "Bearer $idToken")
                .addHeader("Content-Type", "application/json")
            if (!appCheckToken.isNullOrBlank()) {
                requestBuilder.addHeader("X-Firebase-AppCheck", appCheckToken)
            }
            val request = requestBuilder
                .post(jsonBody.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()

            httpClient.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext Result.failure(IOException("HTTP ${response.code}"))
                }
                val parsedTier = runCatching {
                    JSONObject(rawBody).optString("subscriptionTier", "free")
                }.getOrDefault("free")
                Result.success(SubscriptionTier.fromWire(parsedTier))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun handleFlowError(error: Throwable, op: OperationType, path: String, uid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    companion object {
        private const val TAG = "BlexyonRepo"
        private const val PARSE_RADAR_INTENT_URL =
            "https://us-central1-blexyon.cloudfunctions.net/parseRadarIntent"
        private const val VERIFY_PLAY_PURCHASE_URL =
            "https://us-central1-blexyon.cloudfunctions.net/verifyPlayPurchase"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        private fun defaultHttpClient(): OkHttpClient =
            OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .build()
    }
}
