package com.universalanc.app

import android.content.ContentUris
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import java.util.*

class MusicPlayerActivity : AppCompatActivity() {

    private var player: ExoPlayer? = null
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

    data class Song(val title: String, val artist: String, val uri: Uri, val duration: Long)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
            setBackgroundColor(0xFF121212.toInt())
        }

        // Title
        TextView(this).apply {
            text = "مكتبة الموسيقى"
            textSize = 24f
            setTextColor(0xFFE3E3E3.toInt())
            typeface = android.graphics.Typeface.MONOSPACE
            gravity = android.view.Gravity.CENTER
        }.also { layout.addView(it) }

        // Now playing
        nowPlayingText = TextView(this).apply {
            text = "لم يتم اختيار أغنية"
            textSize = 14f
            setTextColor(0xFFADADAD.toInt())
            gravity = android.view.Gravity.CENTER
        }
        layout.addView(nowPlayingText)

        // Seek bar
        seekBar = SeekBar(this).apply {
            max = 1000
            progressTintList = android.content.res.ColorStateList.valueOf(0xFFC8102E.toInt())
            thumbTintList = android.content.res.ColorStateList.valueOf(0xFFC8102E.toInt())
        }
        layout.addView(seekBar)

        // Time labels
        val timeLayout = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val currentTime = TextView(this).apply { text = "0:00"; setTextColor(0xFFADADAD.toInt()); textSize = 12f }
        val totalTime = TextView(this).apply { text = "0:00"; setTextColor(0xFFADADAD.toInt()); textSize = 12f; gravity = android.view.Gravity.END }
        timeLayout.addView(currentTime, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        timeLayout.addView(totalTime, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        layout.addView(timeLayout)

        // Controls
        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER
        }
        val prevBtn = Button(this).apply { text = "⏮"; setBackgroundColor(0xFF212121.toInt()); setTextColor(0xFFFFFFFF.toInt()) }
        val playBtn = Button(this).apply { text = "▶"; setBackgroundColor(0xFFC8102E.toInt()); setTextColor(0xFFFFFFFF.toInt()) }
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

        // Song list
        val scrollView = ScrollView(this)
        songContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scrollView.addView(songContainer)
        layout.addView(scrollView, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        setContentView(layout)

        // Request permission
        if (checkSelfPermission(android.Manifest.permission.READ_EXTERNAL_STORAGE) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(android.Manifest.permission.READ_EXTERNAL_STORAGE), 100)
        }

        // Load songs if permission granted
        if (checkSelfPermission(android.Manifest.permission.READ_EXTERNAL_STORAGE) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            loadSongsIntoUI()
        }

        // Player setup
        player = ExoPlayer.Builder(this).build()

        player?.addListener(object : androidx.media3.common.Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    androidx.media3.common.Player.STATE_READY -> {
                        statusText?.text = "جاهز للتشغيل"
                    }
                    androidx.media3.common.Player.STATE_ENDED -> {
                        if (isRepeat) playSong(songs[currentIndex])
                        else playNext()
                    }
                }
            }
        })

        // Play button
        playBtn.setOnClickListener {
            player?.let {
                if (it.isPlaying) {
                    it.pause()
                    playBtn.text = "▶"
                } else {
                    it.play()
                    playBtn.text = "⏸"
                }
            }
        }

        prevBtn.setOnClickListener { playPrevious() }
        nextBtn.setOnClickListener { playNext() }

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
                    val duration = player?.duration ?: 0
                    if (duration > 0) {
                        player?.seekTo(progress * duration / 1000)
                    }
                }
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })

        // Start progress update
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
                val uri = ContentUris.withAppendedId(collection, id)
                songs.add(Song(title, artist, uri, duration))
            }
        }
        return songs
    }

    private fun playSong(song: Song) {
        val mediaItem = MediaItem.fromUri(song.uri)
        player?.setMediaItem(mediaItem)
        player?.prepare()
        player?.play()
        nowPlayingText?.text = "${song.title} — ${song.artist}"
        statusText?.text = "تشغيل: ${song.title}"
    }

    private fun playNext() {
        if (songs.isEmpty()) return
        currentIndex = if (isShuffle) Random().nextInt(songs.size) else (currentIndex + 1) % songs.size
        playSong(songs[currentIndex])
    }

    private fun playPrevious() {
        if (songs.isEmpty()) return
        currentIndex = if (currentIndex > 0) currentIndex - 1 else songs.size - 1
        playSong(songs[currentIndex])
    }

    private fun startProgressUpdate(currentTime: TextView, totalTime: TextView) {
        updateRunnable?.let { handler.removeCallbacks(it) }
        updateRunnable = object : Runnable {
            override fun run() {
                player?.let {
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
        player?.release()
        player = null
    }
}