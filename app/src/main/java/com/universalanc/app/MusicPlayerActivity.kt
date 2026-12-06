package com.universalanc.app

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.provider.MediaStore
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import java.util.*

class MusicPlayerActivity : AppCompatActivity() {

    private var service: MusicPlaybackService? = null
    private var bound = false
    private var songs: List<Song> = emptyList()
    private var currentIndex = 0
    private var isShuffle = false
    private var isRepeat = false
    private var seekBar: com.google.android.material.slider.Slider? = null
    private var statusText: TextView? = null
    private var nowPlayingText: TextView? = null
    private var songContainer: LinearLayout? = null
    private var handler = android.os.Handler(android.os.Looper.getMainLooper())
    private var updateRunnable: Runnable? = null
    private var playBtn: com.google.android.material.button.MaterialButton? = null
    private var currentTime: TextView? = null
    private var totalTime: TextView? = null

    data class Song(val title: String, val artist: String, val uri: Uri, val duration: Long)

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            val localBinder = binder as MusicPlaybackService.LocalBinder
            service = localBinder.getService()
            bound = true
            service?.player?.let { p ->
                p.addListener(object : androidx.media3.common.Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        when (playbackState) {
                            androidx.media3.common.Player.STATE_READY -> statusText?.text = "جاهز للتشغيل"
                            androidx.media3.common.Player.STATE_ENDED -> {
                                if (isRepeat) service?.playCurrent() else service?.playNext()
                            }
                        }
                    }
                })
            }
        }
        override fun onServiceDisconnected(name: ComponentName?) {
            service = null
            bound = false
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_music_player)

        val toolbar = findViewById<com.google.android.material.appbar.MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)

        nowPlayingText = findViewById(R.id.nowPlayingText)
        seekBar = findViewById(R.id.seekBar)
        currentTime = findViewById(R.id.currentTime)
        totalTime = findViewById(R.id.totalTime)
        val prevBtn = findViewById<com.google.android.material.button.MaterialButton>(R.id.prevBtn)
        playBtn = findViewById(R.id.playBtn)
        val nextBtn = findViewById<com.google.android.material.button.MaterialButton>(R.id.nextBtn)
        val shuffleBtn = findViewById<com.google.android.material.button.MaterialButton>(R.id.shuffleBtn)
        val repeatBtn = findViewById<com.google.android.material.button.MaterialButton>(R.id.repeatBtn)
        statusText = findViewById(R.id.statusText)
        songContainer = findViewById(R.id.songContainer)

        MusicPlaybackService.start(this)
        bindService(Intent(this, MusicPlaybackService::class.java), connection, Context.BIND_AUTO_CREATE)

        if (checkSelfPermission(android.Manifest.permission.READ_EXTERNAL_STORAGE) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(android.Manifest.permission.READ_EXTERNAL_STORAGE), 100)
        }
        if (checkSelfPermission(android.Manifest.permission.READ_EXTERNAL_STORAGE) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            loadSongsIntoUI()
        }

        playBtn?.setOnClickListener {
            service?.let { s ->
                val p = s.player
                if (p?.isPlaying == true) {
                    s.pause()
                    playBtn?.text = "▶"
                } else {
                    s.play()
                    playBtn?.text = "⏸"
                }
            }
        }
        prevBtn.setOnClickListener { service?.playPrevious(); currentIndex = service?.getCurrentIndex() ?: currentIndex; syncNowPlaying() }
        nextBtn.setOnClickListener { service?.playNext(); currentIndex = service?.getCurrentIndex() ?: currentIndex; syncNowPlaying() }

        shuffleBtn.setOnClickListener {
            isShuffle = !isShuffle
            shuffleBtn.text = if (isShuffle) "🔀✓" else "🔀"
        }
        repeatBtn.setOnClickListener {
            isRepeat = !isRepeat
            repeatBtn.text = if (isRepeat) "🔁✓" else "🔁"
        }

        seekBar?.addOnChangeListener { _, value, fromUser ->
            if (fromUser) {
                val duration = service?.player?.duration ?: 0
                if (duration > 0) {
                    service?.player?.seekTo((value / 1000f * duration).toLong())
                }
            }
        }

        startProgressUpdate()
    }

    private fun loadSongsIntoUI() {
        songs = loadSongs()
        songContainer?.removeAllViews()
        songs.forEachIndexed { index, song ->
            val tv = TextView(this).apply {
                text = "${song.title} — ${song.artist}"
                textSize = 14f
                setPadding(16, 16, 16, 16)
                setOnClickListener {
                    currentIndex = index
                    playSong(song)
                }
            }
            songContainer?.addView(tv)
        }
        statusText?.text = "تم تحميل ${songs.size} أغنية"
    }

    private fun loadSongs(): List<Song> {
        val songs = mutableListOf<Song>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.DURATION
        )
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        contentResolver.query(collection, projection, selection, null, "${MediaStore.Audio.Media.TITLE} ASC")?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val title = cursor.getString(titleCol) ?: "Unknown"
                val artist = cursor.getString(artistCol) ?: "Unknown Artist"
                val duration = cursor.getLong(durCol)
                val uri = android.content.ContentUris.withAppendedId(collection, id)
                songs.add(Song(title, artist, uri, duration))
            }
        }
        return songs
    }

    private fun playSong(song: Song) {
        val uris = songs.map { it.uri }
        service?.setPlaylist(uris, currentIndex)
        nowPlayingText?.text = "${song.title} — ${song.artist}"
        statusText?.text = "تشغيل: ${song.title}"
        playBtn?.text = "⏸"
    }

    private fun syncNowPlaying() {
        val idx = service?.getCurrentIndex() ?: return
        if (idx in songs.indices) {
            nowPlayingText?.text = "${songs[idx].title} — ${songs[idx].artist}"
        }
    }

    private fun startProgressUpdate() {
        updateRunnable?.let { handler.removeCallbacks(it) }
        updateRunnable = object : Runnable {
            override fun run() {
                service?.player?.let {
                    val pos = it.currentPosition
                    val dur = it.duration
                    if (dur > 0) {
                        seekBar?.value = (pos.toFloat() / dur * 1000f)
                        currentTime?.text = formatTime(pos.toInt())
                        totalTime?.text = formatTime(dur.toInt())
                    }
                }
                handler.postDelayed(this, 500)
            }
        }
        handler.post(updateRunnable!!)
    }

    private fun formatTime(ms: Int): String {
        val sec = ms / 1000
        val min = sec / 60
        val rem = sec % 60
        return "%d:%02d".format(min, rem)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 100 && grantResults.isNotEmpty() && grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            loadSongsIntoUI()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        updateRunnable?.let { handler.removeCallbacks(it) }
        if (bound) {
            unbindService(connection)
            bound = false
        }
    }
}
