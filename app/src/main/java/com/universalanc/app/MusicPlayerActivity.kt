package com.universalanc.app

import android.content.ContentUris
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import java.util.*

class MusicPlayerActivity : AppCompatActivity() {

    private var mediaPlayer: MediaPlayer? = null
    private var songs: List<Song> = emptyList()
    private var currentIndex = 0
    private var isShuffle = false
    private var isRepeat = false
    private var seekBar: SeekBar? = null
    private var songContainer: LinearLayout? = null
    private var statusText: TextView? = null
    private var titleText: TextView? = null
    private var nowPlayingText: TextView? = null
    private var handler = android.os.Handler(android.os.Looper.getMainLooper())
    private var updateRunnable: Runnable? = null

    data class Song(val title: String, val artist: String, val uri: Uri, val duration: Long, val dataPath: String)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Request storage permission
        if (checkSelfPermission(android.Manifest.permission.READ_EXTERNAL_STORAGE) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(android.Manifest.permission.READ_EXTERNAL_STORAGE), 100)
        }
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 16, 16, 16)
        }

        titleText = TextView(this).apply { text = "مكتبة الموسيقى"; textSize = 20f; gravity = android.view.Gravity.CENTER }
        layout.addView(titleText)

        // Now playing info
        val nowPlaying = TextView(this).apply { text = "لم يتم اختيار أغنية"; textSize = 14f; gravity = android.view.Gravity.CENTER }
        nowPlayingText = nowPlaying
        layout.addView(nowPlaying)

        // Seek bar
        seekBar = SeekBar(this).apply { max = 1000 }
        layout.addView(seekBar)

        // Time labels
        val timeLayout = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val currentTime = TextView(this).apply { text = "0:00" }
        val totalTime = TextView(this).apply { text = "0:00" }
        timeLayout.addView(currentTime, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        timeLayout.addView(totalTime, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        layout.addView(timeLayout)

        // Controls
        val controls = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = android.view.Gravity.CENTER }
        val prevBtn = Button(this).apply { text = "⏮" }
        val playBtn = Button(this).apply { text = "▶" }
        val nextBtn = Button(this).apply { text = "⏭" }
        val shuffleBtn = Button(this).apply { text = "🔀" }
        val repeatBtn = Button(this).apply { text = "🔁" }
        controls.addView(prevBtn)
        controls.addView(playBtn)
        controls.addView(nextBtn)
        controls.addView(shuffleBtn)
        controls.addView(repeatBtn)
        layout.addView(controls)

        statusText = TextView(this).apply { text = "اختر أغنية للتشغيل"; textSize = 12f }
        layout.addView(statusText)

        // Song list (ScrollView + LinearLayout for reliability)
        val scrollView = ScrollView(this)
        val songContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        this.songContainer = songContainer
        scrollView.addView(songContainer)
        layout.addView(scrollView, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        setContentView(layout)

        if (checkSelfPermission(android.Manifest.permission.READ_EXTERNAL_STORAGE) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            songs = loadSongs()
            android.util.Log.i("MusicPlayer", "Loaded ${songs.size} songs")
            android.util.Log.i("MusicPlayer", "songContainer child count before: ${songContainer.childCount}")
            songContainer.removeAllViews()
            songs.forEachIndexed { index, song ->
                val tv = TextView(this).apply {
                    text = "${song.title} — ${song.artist}"
                    textSize = 14f
                    setPadding(16, 16, 16, 16)
                    setOnClickListener {
                        currentIndex = index
                        playSong(song, nowPlayingText!!)
                    }
                }
                songContainer.addView(tv)
            }
        } else {
            statusText?.text = "يتطلب إذن الوصول للملفات"
        }

        playBtn.setOnClickListener {
            mediaPlayer?.let {
                if (it.isPlaying) {
                    it.pause()
                    playBtn.text = "▶"
                } else {
                    it.start()
                    playBtn.text = "⏸"
                    startProgressUpdate(currentTime, totalTime)
                }
            }
        }

        prevBtn.setOnClickListener { playPrevious(nowPlaying) }
        nextBtn.setOnClickListener { playNext(nowPlaying) }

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
                if (fromUser) mediaPlayer?.seekTo(progress * mediaPlayer!!.duration / 1000)
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })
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
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATA
        )
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        contentResolver.query(collection, projection, selection, null, "${MediaStore.Audio.Media.TITLE} ASC")?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val title = cursor.getString(titleCol) ?: "Unknown"
                val artist = cursor.getString(artistCol) ?: "Unknown Artist"
                val duration = cursor.getLong(durCol)
                val dataPath = if (dataCol >= 0) cursor.getString(dataCol) ?: "" else ""
                val uri = ContentUris.withAppendedId(collection, id)
                songs.add(Song(title, artist, uri, duration, dataPath))
            }
        }
        return songs
    }

    private fun playSong(song: Song, nowPlaying: TextView) {
        mediaPlayer?.release()
        mediaPlayer = null
        try {
            val mp = MediaPlayer()
            mp.setAudioAttributes(
                android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            // Try multiple approaches for reliable playback
            var success = false
            // Approach 1: file path
            if (song.dataPath.isNotEmpty() && java.io.File(song.dataPath).exists()) {
                try {
                    mp.setDataSource(song.dataPath)
                    success = true
                    android.util.Log.i("MusicPlayer", "Playing from file path: ${song.dataPath}")
                } catch (e: Exception) {
                    android.util.Log.w("MusicPlayer", "file path approach failed: ${e.message}")
                }
            }
            // Approach 2: file descriptor
            if (!success) {
                try {
                    val fd = contentResolver.openFileDescriptor(song.uri, "r")
                    if (fd != null) {
                        mp.setDataSource(fd.fileDescriptor)
                        fd.close()
                        success = true
                    }
                } catch (e: Exception) {
                    android.util.Log.w("MusicPlayer", "fd approach failed: ${e.message}")
                }
            }
            if (!success) {
                try {
                    mp.setDataSource(this@MusicPlayerActivity, song.uri)
                    success = true
                } catch (e: Exception) {
                    android.util.Log.w("MusicPlayer", "uri approach failed: ${e.message}")
                }
            }
            if (!success) {
                // Last resort: copy to temp file
                val input = contentResolver.openInputStream(song.uri)
                if (input != null) {
                    val tempFile = java.io.File(cacheDir, "temp_audio.mp3")
                    tempFile.outputStream().use { out -> input.copyTo(out) }
                    input.close()
                    mp.setDataSource(tempFile.absolutePath)
                    success = true
                }
            }
            if (!success) throw java.io.IOException("All playback methods failed")
            mp.prepare()
            mp.start()
            mp.setOnCompletionListener {
                if (isRepeat) playSong(song, nowPlayingText!!)
                else playNext(nowPlaying)
            }
            mediaPlayer = mp
            nowPlaying.text = "${song.title} — ${song.artist}"
            statusText?.text = "تشغيل: ${song.title}"
            android.util.Log.i("MusicPlayer", "Playback started, duration=${mp.duration}, isPlaying=${mp.isPlaying}")
            // Find time labels
            val timeViews = mutableListOf<TextView>()
            // Start progress update with first two TextViews that show time
            handler.post(object : Runnable {
                override fun run() {
                    mp.let {
                        if (it.isPlaying) {
                            val pos = it.currentPosition
                            val dur = it.duration
                            if (dur > 0) {
                                seekBar?.progress = pos * 1000 / dur
                            }
                        }
                    }
                    handler.postDelayed(this, 500)
                }
            })
        } catch (e: Exception) {
            statusText?.text = "خطأ في التشغيل: ${e.message}"
            android.util.Log.e("MusicPlayer", "playSong failed", e)
        }
    }

    private fun playNext(nowPlaying: TextView) {
        if (songs.isEmpty()) return
        currentIndex = if (isShuffle) Random().nextInt(songs.size) else (currentIndex + 1) % songs.size
        playSong(songs[currentIndex], nowPlaying)
    }

    private fun playPrevious(nowPlaying: TextView) {
        if (songs.isEmpty()) return
        currentIndex = if (currentIndex > 0) currentIndex - 1 else songs.size - 1
        playSong(songs[currentIndex], nowPlaying)
    }

    private fun startProgressUpdate(currentTime: TextView, totalTime: TextView) {
        updateRunnable?.let { handler.removeCallbacks(it) }
        updateRunnable = object : Runnable {
            override fun run() {
                mediaPlayer?.let {
                    val pos = it.currentPosition
                    val dur = it.duration
                    if (dur > 0) {
                        seekBar?.progress = pos * 1000 / dur
                        currentTime.text = formatTime(pos)
                        totalTime.text = formatTime(dur)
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
            songs = loadSongs()
            songContainer?.removeAllViews()
            songs.forEachIndexed { index, song ->
                val tv = TextView(this).apply {
                    text = "${song.title} — ${song.artist}"
                    textSize = 14f
                    setPadding(16, 16, 16, 16)
                    setOnClickListener {
                        currentIndex = index
                        playSong(song, nowPlayingText!!)
                    }
                }
                songContainer?.addView(tv)
                android.util.Log.i("MusicPlayer", "Added song ${index}: ${song.title}")
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        updateRunnable?.let { handler.removeCallbacks(it) }
        mediaPlayer?.release()
        mediaPlayer = null
    }
}
