package com.example.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AppPreferences
import com.example.data.BlexyonRepository
import com.example.widget.BlexyonWidgetProvider
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class BlexyonFirebaseMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val uid = Firebase.auth.currentUser?.uid ?: return
        serviceScope.launch {
            try {
                BlexyonRepository(applicationContext).updateUserPreferences(fcmToken = token)
            } catch (e: Exception) {
                Log.w(TAG, "Failed to sync refreshed FCM token for $uid: ${e.message}")
            }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val data = message.data
        val messageType = data["type"]

        if (messageType == "daily_digest") {
            val digestTitle = message.notification?.title
                ?: data["digestHeadline"]?.takeIf { it.isNotBlank() }
                ?: getString(R.string.app_name)
            val digestBody = message.notification?.body
                ?: data["digestBody"]?.takeIf { it.isNotBlank() }
                ?: return
            showNotification(digestTitle, digestBody)
            return
        }

        val title = message.notification?.title
            ?: data["radarTitle"]?.takeIf { it.isNotBlank() }
            ?: getString(R.string.app_name)
        val body = message.notification?.body
            ?: data["titleTranslated"]?.takeIf { it.isNotBlank() }
            ?: data["summaryTranslated"]?.takeIf { it.isNotBlank() }
            ?: return

        val prefs = AppPreferences(applicationContext)
        val nextUnread = prefs.getWidgetUnreadCount() + 1
        BlexyonWidgetProvider.updateFromAlerts(
            context = applicationContext,
            unreadCount = nextUnread,
            latestRadar = data["radarTitle"]?.ifBlank { title } ?: title,
            latestTitle = body
        )

        showNotification(title, body)
    }

    private fun showNotification(title: String, body: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = getString(R.string.notification_channel_description)
            }
            manager.createNotificationChannel(channel)
        }

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_blexyon)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        manager.notify((System.currentTimeMillis() and 0xFFFF).toInt(), notification)
    }

    companion object {
        private const val TAG = "BlexyonFCM"
        private const val CHANNEL_ID = "blexyon_signals"
    }
}
