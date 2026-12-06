package com.universalanc.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Binder
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.media.app.NotificationCompat as MediaNotificationCompat
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer

class MusicPlaybackService : Service() {

    companion object {
        const val CHANNEL_ID = "music_playback_channel"
        const val NOTIF_ID = 10
        const val ACTION_PLAY = "com.universalanc.app.ACTION_PLAY"
        const val ACTION_PAUSE = "com.universalanc.app.ACTION_PAUSE"
        const val ACTION_NEXT = "com.universalanc.app.ACTION_NEXT"
        const val ACTION_PREV = "com.universalanc.app.ACTION_PREV"
        const val ACTION_STOP = "com.universalanc.app.ACTION_STOP"

        fun start(context: Context) {
            val intent = Intent(context, MusicPlaybackService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }

    private val binder = LocalBinder()
    var player: ExoPlayer? = null
        private set
    private val songs = mutableListOf<Uri>()
    private var currentIndex = 0
    private var isPlaying = false

    inner class LocalBinder : Binder() {
        fun getService(): MusicPlaybackService = this@MusicPlaybackService
    }

    override fun onCreate() {
        super.onCreate()
        player = ExoPlayer.Builder(this).build()
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY -> { player?.play(); isPlaying = true; updateNotification() }
            ACTION_PAUSE -> { player?.pause(); isPlaying = false; updateNotification() }
            ACTION_NEXT -> playNext()
            ACTION_PREV -> playPrevious()
            ACTION_STOP -> { stopSelf() }
        }
        if (intent?.action == null) {
            startForeground(NOTIF_ID, buildNotification())
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder = binder

    fun setPlaylist(uris: List<Uri>, startIndex: Int = 0) {
        songs.clear()
        songs.addAll(uris)
        currentIndex = startIndex.coerceIn(0, (uris.size - 1).coerceAtLeast(0))
        playCurrent()
    }

    fun playCurrent() {
        if (songs.isEmpty()) return
        val mediaItem = MediaItem.fromUri(songs[currentIndex])
        player?.setMediaItem(mediaItem)
        player?.prepare()
        player?.play()
        isPlaying = true
        updateNotification()
    }

    fun play() { player?.play(); isPlaying = true; updateNotification() }
    fun pause() { player?.pause(); isPlaying = false; updateNotification() }
    fun playNext() {
        if (songs.isEmpty()) return
        currentIndex = (currentIndex + 1) % songs.size
        playCurrent()
    }
    fun playPrevious() {
        if (songs.isEmpty()) return
        currentIndex = if (currentIndex > 0) currentIndex - 1 else songs.size - 1
        playCurrent()
    }
    fun getCurrentIndex(): Int = currentIndex
    fun getSongCount(): Int = songs.size
    fun getCurrentUri(): Uri? = songs.getOrNull(currentIndex)

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "تشغيل الموسيقى", NotificationManager.IMPORTANCE_LOW).apply {
                description = "التحكم بتشغيل الموسيقى في الخلفية"
            }
            (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val playPauseAction = if (isPlaying) {
            NotificationCompat.Action(android.R.drawable.ic_media_pause, "إيقاف مؤقت", servicePendingIntent(ACTION_PAUSE))
        } else {
            NotificationCompat.Action(android.R.drawable.ic_media_play, "تشغيل", servicePendingIntent(ACTION_PLAY))
        }
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("مشغل الموسيقى")
            .setContentText("تشغيل في الخلفية")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setOngoing(true)
            .addAction(NotificationCompat.Action(android.R.drawable.ic_media_previous, "السابق", servicePendingIntent(ACTION_PREV)))
            .addAction(playPauseAction)
            .addAction(NotificationCompat.Action(android.R.drawable.ic_media_next, "التالي", servicePendingIntent(ACTION_NEXT)))
            .addAction(NotificationCompat.Action(android.R.drawable.ic_delete, "إيقاف", servicePendingIntent(ACTION_STOP)))
            .setStyle(MediaNotificationCompat.MediaStyle().setShowActionsInCompactView(0, 1, 2))
            .build()
    }

    private fun updateNotification() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIF_ID, buildNotification())
    }

    private fun servicePendingIntent(action: String): PendingIntent {
        val intent = Intent(this, MusicPlaybackService::class.java).apply { this.action = action }
        return PendingIntent.getService(this, action.hashCode(), intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    override fun onDestroy() {
        player?.release()
        player = null
        super.onDestroy()
    }
}
