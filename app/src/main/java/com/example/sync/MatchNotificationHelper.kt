package com.example.sync

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object MatchNotificationHelper {
    const val CHANNEL_SYNC_STATUS = "yalla_kora_sync_status"
    const val CHANNEL_MATCH_EVENTS = "yalla_kora_match_events"
    const val FOREGROUND_STATUS_NOTIFICATION_ID = 1001

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return

            val statusChannel = NotificationChannel(
                CHANNEL_SYNC_STATUS,
                "مراقبة المباريات المباشرة",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "إشعار مستمر أثناء متابعة أحداث المباريات تلقائياً"
                setShowBadge(false)
            }

            val eventsChannel = NotificationChannel(
                CHANNEL_MATCH_EVENTS,
                "أحداث المباريات (أهداف وإنذارات)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "إشعارات فورية للأهداف والبطاقات الصفراء والحمراء وبداية ونهاية المباريات"
                enableVibration(true)
            }

            manager.createNotificationChannel(statusChannel)
            manager.createNotificationChannel(eventsChannel)
        }
    }

    fun buildSyncStatusNotification(context: Context, liveMatchCount: Int): Notification {
        ensureChannels(context)
        val pendingIntent = createOpenAppPendingIntent(context)
        val contentText = if (liveMatchCount > 0) {
            "تحديث تلقائي كل 30 ثانية • $liveMatchCount مباراة جارية الآن"
        } else {
            "تحديث تلقائي نشط لمتابعة الأهداف والإنذارات"
        }
        return NotificationCompat.Builder(context, CHANNEL_SYNC_STATUS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("يلا كورة • البث المباشر")
            .setContentText(contentText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(pendingIntent)
            .build()
    }

    fun postMatchEventNotification(context: Context, alert: MatchAlertNotification) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)
        val pendingIntent = createOpenAppPendingIntent(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_MATCH_EVENTS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(alert.title)
            .setContentText(alert.message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(alert.message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(alert.id, notification)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun createOpenAppPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
