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
import androidx.media3.common.MediaItem
import java.util.*

class MusicPlayerActivity : AppCompatActivity() {

    private var service: MusicPlaybackService? = null
    private var bound = false
    private var songs: List<Song> = emptyList()
    private var currentIndex = 0
    private var isShuffle = false
    private var isRepeat = false
    private var seekBar: SeekBar? = null
    private var statusText: TextView? = null
    private var nowPlayingText: TextView? = null
    private var songContainer: LinearLayout? = null
    private var handler = android.os.Handler(android.os.Looper.getMainLooper())
    private var updateRunnable: Runnable? = null
    private var playBtn: Button? = null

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
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
            setBackgroundColor(0xFF121212.toInt())
        }

        TextView(this).apply {
            text = "مكتبة الموسيقى"
            textSize = 24f
            setTextColor(0xFFE3E3E3.toInt())
            typeface = android.graphics.Typeface.MONOSPACE
            gravity = android.view.Gravity.CENTER
        }.also { layout.addView(it) }

        nowPlayingText = TextView(this).apply {
            text = "لم يتم اختيار أغنية"
            textSize = 14f
            setTextColor(0xFFADADAD.toInt())
            gravity = android.view.Gravity.CENTER
        }
        layout.addView(nowPlayingText)

        seekBar = SeekBar(this).apply {
            max = 1000
            progressTintList = android.content.res.ColorStateList.valueOf(0xFFC8102E.toInt())
            thumbTintList = android.content.res.ColorStateList.valueOf(0xFFC8102E.toInt())
        }
        layout.addView(seekBar)

        val timeLayout = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val currentTime = TextView(this).apply { text = "0:00"; setTextColor(0xFFADADAD.toInt()); textSize = 12f }
        val totalTime = TextView(this).apply { text = "0:00"; setTextColor(0xFFADADAD.toInt()); textSize = 12f; gravity = android.view.Gravity.END }
        timeLayout.addView(currentTime, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        timeLayout.addView(totalTime, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        layout.addView(timeLayout)

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER
        }
        val prevBtn = Button(this).apply { text = "⏮"; setBackgroundColor(0xFF212121.toInt()); setTextColor(0xFFFFFFFF.toInt()) }
        playBtn = Button(this).apply { text = "▶"; setBackgroundColor(0xFFC8102E.toInt()); setTextColor(0xFFFFFFFF.toInt()) }
        val nextBtn = Button(this).apply { text = "⏭"; setBackgroundColor(0xFF212121.toInt()); setTextColor(0xFFFFFFFF.toInt()) }
        val shuffleBtn = Button(this).apply { text = "🔀"; setBackgroundColor(0xFF212121.toInt()); setTextColor(0xFFFFFFFF.toInt()) }
        val repeatBtn = Button(this).apply { text = "🔁"; setBackgroundColor(0xFF212121.toInt()); setTextColor(0xFFFFFFFF.toInt()) }
        controls.addView(prevBtn)
        controls.addView(playBtn)
        controls.addView(nextBtn)
        controls.addView(shuffleBtn)
        controls.addView(repeatBtn)
        layout.addView(controls)

        statusText = TextView(this).apply { text = "اختر أغنية للتشغيل"; textSize = 12f; setTextColor(0xFFADADAD.toInt()) }
        layout.addView(statusText)

        val scrollView = ScrollView(this)
        songContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scrollView.addView(songContainer)
        layout.addView(scrollView, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        setContentView(layout)

        // Start and bind service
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

        seekBar?.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    val duration = service?.player?.duration ?: 0
                    if (duration > 0) {
                        service?.player?.seekTo(progress * duration / 1000)
                    }
                }
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })

        startProgressUpdate(currentTime, totalTime)
    }

    private fun loadSongsIntoUI() {
        songs = loadSongs()
        songContainer?.removeAllViews()
        songs.forEachIndexed { index, song ->
            val tv = TextView(this).apply {
                text = "${song.title} — ${song.artist}"
                textSize = 14f
                setTextColor(0xFFE3E3E3.toInt())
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

    private fun startProgressUpdate(currentTime: TextView, totalTime: TextView) {
        updateRunnable?.let { handler.removeCallbacks(it) }
        updateRunnable = object : Runnable {
            override fun run() {
                service?.player?.let {
                    val pos = it.currentPosition
                    val dur = it.duration
                    if (dur > 0) {
                        seekBar?.progress = (pos * 1000 / dur).toInt()
                        currentTime.text = formatTime(pos.toInt())
                        totalTime.text = formatTime(dur.toInt())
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
