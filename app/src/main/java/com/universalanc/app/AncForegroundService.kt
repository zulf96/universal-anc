package com.universalanc.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat

class AncForegroundService : Service() {

    companion object {
        const val CHANNEL_ID = "universal_anc_channel"
        const val NOTIF_ID_ANC = 1
        const val NOTIF_ID_ENHANCE = 2
        const val ACTION_START_ANC = "ACTION_START_ANC"
        const val ACTION_STOP_ANC = "ACTION_STOP_ANC"
        const val ACTION_START_ENHANCE = "ACTION_START_ENHANCE"
        const val ACTION_STOP_ENHANCE = "ACTION_STOP_ENHANCE"

        fun startAnc(context: Context) {
            val intent = Intent(context, AncForegroundService::class.java).apply {
                action = ACTION_START_ANC
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stopAnc(context: Context) {
            val intent = Intent(context, AncForegroundService::class.java).apply {
                action = ACTION_STOP_ANC
            }
            context.startService(intent)
        }

        fun startEnhance(context: Context) {
            val intent = Intent(context, AncForegroundService::class.java).apply {
                action = ACTION_START_ENHANCE
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stopEnhance(context: Context) {
            val intent = Intent(context, AncForegroundService::class.java).apply {
                action = ACTION_STOP_ENHANCE
            }
            context.startService(intent)
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_ANC -> {
                val notification = buildNotification("ANC نشط — إلغاء الضوضاء فعال")
                startForeground(NOTIF_ID_ANC, notification)
            }
            ACTION_STOP_ANC -> {
                stopForeground(NOTIF_ID_ANC)
            }
            ACTION_START_ENHANCE -> {
                val notification = buildNotification("تعزيز الصوت نشط — EQ/باس/صوت ثلاثي الأبعاد")
                startForeground(NOTIF_ID_ENHANCE, notification)
            }
            ACTION_STOP_ENHANCE -> {
                stopForeground(NOTIF_ID_ENHANCE)
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID, "Universal ANC", NotificationManager.IMPORTANCE_LOW
            ).apply { description = "إلغاء الضوضاء وتعزيز الصوت نشط" }
            (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
                .createNotificationChannel(channel)
        }
    }

    private fun buildNotification(text: String): Notification {
        val pendingIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Universal ANC")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_lock_silent_mode)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }
}
