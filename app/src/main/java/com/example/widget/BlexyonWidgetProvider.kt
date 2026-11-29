package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.AppPreferences
import com.example.localization.BlexyonStrings
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class BlexyonWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateSingleWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH_WIDGET) {
            val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
            if (uid.isNullOrBlank()) {
                updateAllWidgets(context)
                return
            }
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val db = FirebaseFirestore.getInstance(
                        context.applicationContext.getString(R.string.firestore_database_id)
                    )
                    val snap = db.collection("users")
                        .document(uid)
                        .collection("alerts")
                        .orderBy("createdAt", Query.Direction.DESCENDING)
                        .limit(50)
                        .get()
                        .await()
                    val unread = snap.documents.count { doc ->
                        doc.getBoolean("read") != true
                    }
                    val latestDoc = snap.documents.firstOrNull()
                    val latestRadar = latestDoc?.getString("radarTitle").orEmpty()
                    val latestTitle = latestDoc?.getString("titleTranslated").orEmpty()
                    updateFromAlerts(
                        context = context.applicationContext,
                        unreadCount = unread,
                        latestRadar = latestRadar,
                        latestTitle = latestTitle
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Widget Firestore refresh failed: ${e.message}")
                    updateAllWidgets(context.applicationContext)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    companion object {
        private const val TAG = "BlexyonWidget"
        const val ACTION_REFRESH_WIDGET = "com.eiqazapp.blexyon.ACTION_REFRESH_WIDGET"

        fun updateFromAlerts(
            context: Context,
            unreadCount: Int,
            latestRadar: String,
            latestTitle: String
        ) {
            AppPreferences(context).saveWidgetSummary(unreadCount, latestRadar, latestTitle)
            updateAllWidgets(context)
        }

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, BlexyonWidgetProvider::class.java)
            )
            for (id in ids) {
                updateSingleWidget(context, manager, id)
            }
        }

        private fun updateSingleWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val prefs = AppPreferences(context)
            val strings = BlexyonStrings.forLanguage(prefs.language.value)
            val unread = prefs.getWidgetUnreadCount()
            val latestRadar = prefs.getWidgetLatestRadar()
                .ifBlank { strings.widgetEmptyTitle }
            val latestTitle = prefs.getWidgetLatestTitle()
                .ifBlank { strings.widgetEmptySubtitle }

            val views = RemoteViews(context.packageName, R.layout.widget_blexyon).apply {
                setTextViewText(
                    R.id.widget_unread_badge,
                    "$unread ${strings.widgetUnreadSuffix}"
                )
                setTextViewText(R.id.widget_latest_radar, latestRadar)
                setTextViewText(R.id.widget_latest_title, latestTitle)

                val openAppIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val openPending = PendingIntent.getActivity(
                    context,
                    0,
                    openAppIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                setOnClickPendingIntent(R.id.widget_root, openPending)

                val refreshIntent = Intent(context, BlexyonWidgetProvider::class.java).apply {
                    action = ACTION_REFRESH_WIDGET
                }
                val refreshPending = PendingIntent.getBroadcast(
                    context,
                    1,
                    refreshIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                setOnClickPendingIntent(R.id.widget_refresh_btn, refreshPending)
            }
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
