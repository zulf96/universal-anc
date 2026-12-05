package com.universalanc.app

import android.Manifest
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.os.Bundle
import android.content.Intent
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import kotlin.math.*

class MainActivity : AppCompatActivity() {

    private var isAncActive = false
    private var isAntiNoiseMode = true  // true = generate anti-noise (ANC), false = passthrough
    private var mediaPlayer: android.media.MediaPlayer? = null
    private var musicEffectManager: AudioEffectManager? = null
    private var globalEffectManager: AudioEffectManager? = null
    private var toneTrack: AudioTrack? = null
    private var toneThread: Thread? = null
    private var toneFreq = 880f  // more audible frequency
    private var isToneActive = false
    private var tonePhase = 0f
    private var audioRecord: AudioRecord? = null
    private var audioTrack: AudioTrack? = null
    private var processingThread: Thread? = null
    private var effectManager: AudioEffectManager? = null
    private val presetManager by lazy { PresetManager(this) }
    private val headphoneManager by lazy { HeadphoneProfileManager(this) }
    private val rnnoiseProcessor by lazy { RNNoiseProcessor() }
    private val deepFilterNetProcessor by lazy { DeepFilterNetProcessor() }
    private val parametricEq by lazy { ParametricEqualizer(SAMPLE_RATE) }
    private val sourceSeparator by lazy { SourceSeparator() }

    // DSP parameters
    private var noiseReductionLevel = 0.5f
    private var musicCleanupLevel = 0.3f
    private var bassBoostLevel = 0f
    private var trebleBoostLevel = 0f
    private var voiceClarityLevel = 0.5f
    private var currentPreset = AudioEffectManager.Preset.FLAT

    companion object {
        const val SAMPLE_RATE = 48000
        const val CHANNEL_IN = AudioFormat.CHANNEL_IN_MONO
        const val CHANNEL_OUT = AudioFormat.CHANNEL_OUT_MONO
        const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT
        const val BUFFER_SIZE = 480
        const val REQUEST_RECORD_AUDIO = 100
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        requestAudioPermission()
        // Defer heavy init off main thread to avoid UI freeze
        Thread {
            headphoneManager.loadProfiles()
            // Global system-wide audio effect (session 0) - affects YouTube etc.
            globalEffectManager = AudioEffectManager(0)
            globalEffectManager?.applyPreset(currentPreset)
            runOnUiThread { setupUI() }
        }.start()
        Thread { restoreSettings() }.start()
    }

    private fun requestAudioPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                arrayOf(Manifest.permission.RECORD_AUDIO), REQUEST_RECORD_AUDIO)
        }
    }

    private fun setupUI() {
        val ancSwitch = findViewById<Switch>(R.id.ancSwitch)
        val statusText = findViewById<TextView>(R.id.statusText)

        // Headphone profile spinner (AutoEq)
        val headphoneSpinner = findViewById<Spinner>(R.id.headphoneSpinner)
        val profileNames = listOf("لا يوجد (افتراضي)") + headphoneManager.getProfiles().map { it.name }
        headphoneSpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, profileNames).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        headphoneSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: android.view.View?, pos: Int, id: Long) {
                if (pos == 0) return
                val profile = headphoneManager.getProfiles()[pos - 1]
                // Apply 10-band EQ from profile
                profile.eqBands10.forEachIndexed { i, level ->
                    effectManager?.setBandLevel(i, level)
                    val seekId = resources.getIdentifier("eqBand$i", "id", packageName)
                    if (seekId != 0) findViewById<SeekBar>(seekId)?.progress = level + 15
                }
                presetManager.saveEqBands(profile.eqBands10)

                // Apply Parametric EQ from profile (AutoEq PEQ)
                if (profile.peqBands.isNotEmpty()) {
                    val peqConfigs = profile.peqBands.map { peq ->
                        PeqBandConfig(
                            type = peq.type,
                            fc = peq.fc,
                            q = peq.q,
                            gain = peq.gain
                        )
                    }
                    parametricEq.setBands(peqConfigs)
                }
                statusText.text = "ملف: ${profile.name}"
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        ancSwitch.setOnCheckedChangeListener { _, isChecked ->
            isAncActive = isChecked
            if (isChecked) {
                startAnc()
                AncForegroundService.startAnc(this)
                statusText.text = getString(R.string.status_active)
            } else {
                stopAnc()
                AncForegroundService.stopAnc(this)
                statusText.text = getString(R.string.status_inactive)
            }
        }

        // Audio enhancement toggle (system-wide EQ/effects) — independent of ANC
        val enhanceSwitch = findViewById<Switch>(R.id.enhanceSwitch)
        findViewById<android.widget.Button>(R.id.musicLibraryBtn)?.setOnClickListener {
            startActivity(Intent(this, MusicPlayerActivity::class.java))
        }
        enhanceSwitch.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                globalEffectManager = globalEffectManager ?: AudioEffectManager(0)
                globalEffectManager?.applyPreset(currentPreset)
                AncForegroundService.startEnhance(this)
                statusText.text = "تعزيز الصوت نشط"
            } else {
                globalEffectManager?.release()
                globalEffectManager = null
                AncForegroundService.stopEnhance(this)
                statusText.text = "تعزيز الصوت متوقف"
            }
        }

        // SeekBars
        setupSeekBar(R.id.noiseReductionSeek) { v -> noiseReductionLevel = v / 100f; saveSettings() }
        setupSeekBar(R.id.musicCleanupSeek) { v -> musicCleanupLevel = v / 100f; saveSettings() }
        setupSeekBar(R.id.bassBoostSeek) { v -> bassBoostLevel = v / 100f; effectManager?.setBassBoost((v * 10).coerceAtMost(1000)); musicEffectManager?.setBassBoost((v * 10).coerceAtMost(1000)); globalEffectManager?.setBassBoost((v * 10).coerceAtMost(1000)); saveSettings() }
        setupSeekBar(R.id.trebleBoostSeek) { v ->
            trebleBoostLevel = v / 100f
            // Apply to high-frequency EQ bands (8,9)
            val level = (v * 15 / 100).coerceIn(0, 15)
            effectManager?.setBandLevel(8, level); effectManager?.setBandLevel(9, level)
            musicEffectManager?.setBandLevel(8, level); musicEffectManager?.setBandLevel(9, level)
            globalEffectManager?.setBandLevel(8, level); globalEffectManager?.setBandLevel(9, level)
            saveSettings()
        }
        setupSeekBar(R.id.voiceClaritySeek) { v ->
            voiceClarityLevel = v / 100f
            // Apply to mid-high EQ bands (4,5,6)
            val level = (v * 15 / 100).coerceIn(0, 15)
            for (b in 4..6) {
                effectManager?.setBandLevel(b, level)
                musicEffectManager?.setBandLevel(b, level)
                globalEffectManager?.setBandLevel(b, level)
            }
            saveSettings()
        }
        setupSeekBar(R.id.virtualizerSeek) { v -> effectManager?.setVirtualizer(v * 10); musicEffectManager?.setVirtualizer(v * 10); globalEffectManager?.setVirtualizer(v * 10); saveSettings() }
        setupSeekBar(R.id.loudnessSeek) { v -> effectManager?.setLoudness(v * 10); musicEffectManager?.setLoudness(v * 10); globalEffectManager?.setLoudness(v * 10); saveSettings() }

        // Preset spinner
        val presetSpinner = findViewById<Spinner>(R.id.presetSpinner)
        val presets = AudioEffectManager.Preset.values().map { it.name }
        presetSpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, presets).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        presetSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: android.view.View?, pos: Int, id: Long) {
                val preset = AudioEffectManager.Preset.values()[pos]
                currentPreset = preset
                effectManager?.applyPreset(preset)
                musicEffectManager?.applyPreset(preset)
                globalEffectManager?.applyPreset(preset)
                presetManager.savePresetName(preset.name)
                updateEqSliders()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        // EQ sliders (10 bands)
        for (i in 0 until 10) {
            val seekId = resources.getIdentifier("eqBand$i", "id", packageName)
            if (seekId != 0) {
                setupSeekBar(seekId) { v ->
                    effectManager?.setBandLevel(i, v - 15)
                    saveEqSettings()
                }
            }
        }

        // Reset button
        findViewById<Button>(R.id.resetButton)?.setOnClickListener {
            resetToDefaults()
        }

        // Test tone switch
        findViewById<Switch>(R.id.testToneSwitch)?.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) startTestTone() else stopTestTone()
        }

        // Music player buttons
        findViewById<Button>(R.id.musicButton)?.setOnClickListener {
            val intent = android.content.Intent(android.content.Intent.ACTION_GET_CONTENT).apply {
                type = "audio/*"
            }
            startActivityForResult(intent, 200)
        }
        findViewById<Button>(R.id.stopMusicButton)?.setOnClickListener {
            mediaPlayer?.stop()
            mediaPlayer?.release()
            mediaPlayer = null
            musicEffectManager?.release()
            musicEffectManager = null
            findViewById<TextView>(R.id.statusText)?.text = "تم إيقاف الموسيقى"
        }

        // Log button
        val logText = findViewById<TextView>(R.id.logText)
        findViewById<Button>(R.id.logButton)?.setOnClickListener {
            if (logText.visibility == android.view.View.GONE) {
                logText.visibility = android.view.View.VISIBLE
                appendLog("=== سجل التشغيل ===")
                appendLog("ANC نشط: $isAncActive")
                appendLog("RNNoise: ${rnnoiseProcessor.getVersion()}")
                appendLog("DeepFilterNet: ${deepFilterNetProcessor.getVersion()}")
                appendLog("Headphone: ${headphoneManager.getProfiles().size} profiles")
                appendLog("EQ bands: ${parametricEq.getBands().size}")
            } else {
                logText.visibility = android.view.View.GONE
            }
        }

        // Reverb spinner
        val reverbSpinner = findViewById<Spinner>(R.id.reverbSpinner)
        val reverbPresets = arrayOf("None", "Small Room", "Medium Room", "Large Room", "Plate", "Hall")
        reverbSpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, reverbPresets).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        reverbSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: android.view.View?, pos: Int, id: Long) {
                effectManager?.setReverb(pos.toShort())
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun setupSeekBar(id: Int, onChange: (Int) -> Unit) {
        val seekBar = findViewById<SeekBar>(id)
        seekBar?.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) { onChange(progress) }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })
    }

    private fun startAnc() {
        val minBufferSize = AudioRecord.getMinBufferSize(SAMPLE_RATE, CHANNEL_IN, AUDIO_FORMAT)
        val bufferSize = maxOf(minBufferSize, BUFFER_SIZE * 2)

        audioRecord = AudioRecord(MediaRecorder.AudioSource.MIC, SAMPLE_RATE, CHANNEL_IN, AUDIO_FORMAT, bufferSize)
        audioTrack = AudioTrack(AudioManager.STREAM_MUSIC, SAMPLE_RATE, CHANNEL_OUT, AUDIO_FORMAT, bufferSize, AudioTrack.MODE_STREAM)

        // Setup audio effects on the output session
        audioTrack?.let { track ->
            effectManager = AudioEffectManager(track.audioSessionId)
            effectManager?.applyPreset(currentPreset)
        }

        // Initialize real RNNoise
        rnnoiseProcessor.initNative()

        audioRecord?.startRecording()
        audioTrack?.play()

        processingThread = Thread {
            try {
                val buffer = ShortArray(BUFFER_SIZE)
                val noiseProfile = FloatArray(BUFFER_SIZE / 2 + 1)
                var calibrated = false
                var calibrationSamples = 0

                while (isAncActive) {
                    val read = audioRecord?.read(buffer, 0, BUFFER_SIZE) ?: 0
                    if (read > 0) {
                        if (!calibrated) {
                            for (i in buffer.indices) {
                                noiseProfile[i % noiseProfile.size] += abs(buffer[i].toFloat())
                            }
                            calibrationSamples++
                            if (calibrationSamples > (SAMPLE_RATE / BUFFER_SIZE * 0.5).toInt()) {
                                calibrated = true
                                for (i in noiseProfile.indices) noiseProfile[i] = noiseProfile[i] / calibrationSamples
                            }
                        }
                        // ANC mode: generate anti-noise (inverted phase) to cancel ambient sound
                        if (isAntiNoiseMode) {
                            val antiNoise = ShortArray(buffer.size)
                            for (i in buffer.indices) {
                                antiNoise[i] = (-buffer[i].toInt()).coerceIn(-32768, 32767).toShort()
                            }
                            audioTrack?.write(antiNoise, 0, antiNoise.size)
                        } else {
                            // Passthrough with processing
                            val nrLevel = noiseReductionLevel
                            val denoised = rnnoiseProcessor.process(buffer, nrLevel)
                            val eqApplied = parametricEq.processBuffer(denoised)
                            val enhanced = applyEnhancements(eqApplied)
                            audioTrack?.write(enhanced, 0, enhanced.size)
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                val stack = android.util.Log.getStackTraceString(e)
                runOnUiThread {
                    findViewById<TextView>(R.id.statusText)?.text = "خطأ: ${e.message}"
                    findViewById<Switch>(R.id.ancSwitch)?.isChecked = false
                    androidx.appcompat.app.AlertDialog.Builder(this@MainActivity)
                        .setTitle("خطأ في ANC")
                        .setMessage(stack)
                        .setPositiveButton("موافق", null)
                        .show()
                }
                isAncActive = false
            }
        }
        processingThread?.start()
    }

    private fun applyNoiseReduction(input: ShortArray, noiseProfile: FloatArray): ShortArray {
        val output = ShortArray(input.size)
        val alpha = noiseReductionLevel
        for (i in input.indices) {
            val sample = input[i].toFloat()
            val magnitude = abs(sample)
            val threshold = noiseProfile[i % noiseProfile.size] * (1f + alpha)
            val gain = if (magnitude > threshold) 1f else (1f - alpha * 0.5f)
            output[i] = (sample * gain).toInt().toShort()
        }
        return output
    }

    private fun applyEnhancements(input: ShortArray): ShortArray {
        val output = ShortArray(input.size)
        for (i in input.indices) {
            var sample = input[i].toFloat()
            if (bassBoostLevel > 0 && i > 0) {
                sample += (input[i - 1].toFloat() - sample) * bassBoostLevel * 0.3f
            }
            if (trebleBoostLevel > 0 && i > 1) {
                val diff = sample - input[i - 1].toFloat()
                sample += diff * trebleBoostLevel * 0.5f
            }
            if (voiceClarityLevel > 0) {
                sample *= (1f + voiceClarityLevel * 0.2f)
            }
            if (musicCleanupLevel > 0) {
                sample *= (1f - musicCleanupLevel * 0.1f)
            }
            output[i] = sample.coerceIn(-32768f, 32767f).toInt().toShort()
        }
        return output
    }

    private fun stopAnc() {
        isAncActive = false
        processingThread?.join(1000)
        audioRecord?.stop()
        audioRecord?.release()
        audioTrack?.stop()
        audioTrack?.release()
        effectManager?.release()
        rnnoiseProcessor.releaseNative()
        audioRecord = null
        audioTrack = null
        effectManager = null
    }

    private fun restoreSettings() {
        noiseReductionLevel = presetManager.getFloat("noise_reduction", 0.5f)
        musicCleanupLevel = presetManager.getFloat("music_cleanup", 0.3f)
        bassBoostLevel = presetManager.getFloat("bass_boost", 0f)
        trebleBoostLevel = presetManager.getFloat("treble_boost", 0f)
        voiceClarityLevel = presetManager.getFloat("voice_clarity", 0.5f)

        findViewById<SeekBar>(R.id.noiseReductionSeek)?.progress = (noiseReductionLevel * 100).toInt()
        findViewById<SeekBar>(R.id.musicCleanupSeek)?.progress = (musicCleanupLevel * 100).toInt()
        findViewById<SeekBar>(R.id.bassBoostSeek)?.progress = (bassBoostLevel * 100).toInt()
        findViewById<SeekBar>(R.id.trebleBoostSeek)?.progress = (trebleBoostLevel * 100).toInt()
        findViewById<SeekBar>(R.id.voiceClaritySeek)?.progress = (voiceClarityLevel * 100).toInt()
        findViewById<SeekBar>(R.id.virtualizerSeek)?.progress = presetManager.getInt("virtualizer", 0)
        findViewById<SeekBar>(R.id.loudnessSeek)?.progress = presetManager.getInt("loudness", 50)

        val presetName = presetManager.getPresetName()
        val presetIndex = AudioEffectManager.Preset.values().indexOfFirst { it.name == presetName }
        if (presetIndex >= 0) findViewById<Spinner>(R.id.presetSpinner)?.setSelection(presetIndex)

        // Restore EQ bands
        val bands = presetManager.getEqBands()
        for (i in bands.indices) {
            val seekId = resources.getIdentifier("eqBand$i", "id", packageName)
            if (seekId != 0) findViewById<SeekBar>(seekId)?.progress = bands[i] + 15
        }
    }

    private fun saveSettings() {
        presetManager.saveFloat("noise_reduction", noiseReductionLevel)
        presetManager.saveFloat("music_cleanup", musicCleanupLevel)
        presetManager.saveFloat("bass_boost", bassBoostLevel)
        presetManager.saveFloat("treble_boost", trebleBoostLevel)
        presetManager.saveFloat("voice_clarity", voiceClarityLevel)
        val virtualizer = findViewById<SeekBar>(R.id.virtualizerSeek)?.progress ?: 0
        val loudness = findViewById<SeekBar>(R.id.loudnessSeek)?.progress ?: 50
        presetManager.saveInt("virtualizer", virtualizer)
        presetManager.saveInt("loudness", loudness)
    }

    private fun saveEqSettings() {
        val levels = IntArray(10) { i ->
            val seekId = resources.getIdentifier("eqBand$i", "id", packageName)
            if (seekId != 0) (findViewById<SeekBar>(seekId)?.progress ?: 15) - 15 else 0
        }
        presetManager.saveEqBands(levels)
    }

    private fun updateEqSliders() {
        for (i in 0 until 10) {
            val seekId = resources.getIdentifier("eqBand$i", "id", packageName)
            if (seekId != 0) {
                findViewById<SeekBar>(seekId)?.progress = effectManager?.getBandLevel(i)?.plus(15) ?: 15
            }
        }
    }

    private fun resetToDefaults() {
        noiseReductionLevel = 0.5f
        musicCleanupLevel = 0.3f
        bassBoostLevel = 0f
        trebleBoostLevel = 0f
        voiceClarityLevel = 0.5f
        currentPreset = AudioEffectManager.Preset.FLAT

        findViewById<SeekBar>(R.id.noiseReductionSeek)?.progress = 50
        findViewById<SeekBar>(R.id.musicCleanupSeek)?.progress = 30
        findViewById<SeekBar>(R.id.bassBoostSeek)?.progress = 0
        findViewById<SeekBar>(R.id.trebleBoostSeek)?.progress = 0
        findViewById<SeekBar>(R.id.voiceClaritySeek)?.progress = 50
        findViewById<SeekBar>(R.id.virtualizerSeek)?.progress = 0
        findViewById<SeekBar>(R.id.loudnessSeek)?.progress = 50
        for (i in 0 until 10) {
            val seekId = resources.getIdentifier("eqBand$i", "id", packageName)
            if (seekId != 0) findViewById<SeekBar>(seekId)?.progress = 15
        }
        findViewById<Spinner>(R.id.presetSpinner)?.setSelection(0)
        findViewById<Spinner>(R.id.reverbSpinner)?.setSelection(0)

        presetManager.saveFloat("noise_reduction", noiseReductionLevel)
        presetManager.saveFloat("music_cleanup", musicCleanupLevel)
        presetManager.saveFloat("bass_boost", bassBoostLevel)
        presetManager.saveFloat("treble_boost", trebleBoostLevel)
        presetManager.saveFloat("voice_clarity", voiceClarityLevel)
        presetManager.savePresetName("FLAT")
        presetManager.saveEqBands(IntArray(10) { 0 })

        effectManager?.applyPreset(currentPreset)
        effectManager?.setBassBoost(0)
        effectManager?.setVirtualizer(0)
        effectManager?.setLoudness(500)
        effectManager?.setReverb(0)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: android.content.Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 200 && resultCode == RESULT_OK && data != null) {
            val uri = data.data ?: return
            try {
                mediaPlayer?.release()
                mediaPlayer = android.media.MediaPlayer().apply {
                    setDataSource(this@MainActivity, uri)
                    prepare()
                    // Attach AudioEffect to this media session
                    audioSessionId?.let { sessionId ->
                        musicEffectManager = AudioEffectManager(sessionId)
                        musicEffectManager?.applyPreset(currentPreset)
                        findViewById<SeekBar>(R.id.bassBoostSeek)?.progress?.let { musicEffectManager?.setBassBoost(it * 10) }
                        findViewById<SeekBar>(R.id.virtualizerSeek)?.progress?.let { musicEffectManager?.setVirtualizer(it * 10) }
                        findViewById<SeekBar>(R.id.loudnessSeek)?.progress?.let { musicEffectManager?.setLoudness(it * 10) }
                        for (i in 0 until 10) {
                            val seekId = resources.getIdentifier("eqBand$i", "id", packageName)
                            if (seekId != 0) {
                                findViewById<SeekBar>(seekId)?.progress?.let { musicEffectManager?.setBandLevel(i, it - 15) }
                            }
                        }
                    }
                    start()
                }
                findViewById<TextView>(R.id.statusText)?.text = "تشغيل الموسيقى مع المعادلة"
            } catch (e: Exception) {
                findViewById<TextView>(R.id.statusText)?.text = "خطأ: ${e.message}"
            }
        }
    }

    private fun startTestTone() {
        isToneActive = true
        val channelMask = android.media.AudioFormat.CHANNEL_OUT_STEREO
        val bufferSize = AudioTrack.getMinBufferSize(SAMPLE_RATE, channelMask, AUDIO_FORMAT)
        val attrs = android.media.AudioAttributes.Builder()
            .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
        toneTrack = AudioTrack.Builder()
            .setAudioAttributes(attrs)
            .setAudioFormat(android.media.AudioFormat.Builder()
                .setEncoding(AUDIO_FORMAT)
                .setSampleRate(SAMPLE_RATE)
                .setChannelMask(channelMask)
                .build())
            .setBufferSizeInBytes(maxOf(bufferSize, 480 * 4))
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
        // Attach effects to tone track
        toneTrack?.let { track ->
            musicEffectManager?.release()
            musicEffectManager = AudioEffectManager(track.audioSessionId)
            musicEffectManager?.applyPreset(currentPreset)
        }
        val am = getSystemService(AUDIO_SERVICE) as android.media.AudioManager
        android.util.Log.i("UniversalANC", "BT A2DP on=${am.isBluetoothA2dpOn} SCO on=${am.isBluetoothScoOn} mode=${am.mode}")
        try { am.setBluetoothA2dpOn(true) } catch (e: Exception) { android.util.Log.w("UniversalANC", "setBluetoothA2dpOn failed: $e") }
        android.util.Log.i("UniversalANC", "after set: BT A2DP on=${am.isBluetoothA2dpOn}")
        var a2dpDevice: android.media.AudioDeviceInfo? = null
        for (flag in intArrayOf(android.media.AudioManager.GET_DEVICES_OUTPUTS, android.media.AudioManager.GET_DEVICES_INPUTS, android.media.AudioManager.GET_DEVICES_ALL)) {
            val devices = am.getDevices(flag)
            android.util.Log.i("UniversalANC", "DEVICES flag=$flag count=${devices.size}")
            devices.forEach { d ->
                android.util.Log.i("UniversalANC", "  type=${d.type} name=${d.productName} addr=${d.address}")
                if (d.type == 8 || d.type == 26 || d.type == 27) a2dpDevice = d
            }
        }
        // Force route to Bluetooth A2DP if connected (before play)
        if (a2dpDevice != null) {
            val ok = toneTrack?.setPreferredDevice(a2dpDevice)
            android.util.Log.i("UniversalANC", "ROUTED TO BLUETOOTH A2DP ok=$ok")
        } else {
            android.util.Log.i("UniversalANC", "NO A2DP DEVICE - using default")
        }
        toneTrack?.play()
        android.util.Log.i("UniversalANC", "TONE started: rate=$SAMPLE_RATE session=${toneTrack?.audioSessionId} playState=${toneTrack?.playState}")
        toneThread = Thread {
            val buf = ShortArray(480 * 2) // stereo
            try {
                while (isToneActive) {
                    // Generate 1000Hz sine wave (peak hearing sensitivity)
                    if (tonePhase < 5f) {
                        android.util.Log.i("UniversalANC", "TONE phase=$tonePhase freq=$toneFreq sr=$SAMPLE_RATE")
                    }
                    for (i in buf.indices step 2) {
                        val sample = (18000f * kotlin.math.sin(2f * kotlin.math.PI.toFloat() * toneFreq * tonePhase / SAMPLE_RATE)).toInt().toShort()
                        buf[i] = sample     // left
                        buf[i + 1] = sample // right
                        tonePhase++
                    }
                    if (tonePhase < 5f * 480) {
                        android.util.Log.i("UniversalANC", "TONE samples[0..3]=${buf[0]},${buf[1]},${buf[2]},${buf[3]}")
                    }
                    val written = toneTrack?.write(buf, 0, buf.size) ?: -1
                    if (tonePhase < 5f * 480) {
                        android.util.Log.i("UniversalANC", "TONE write=$written state=${toneTrack?.state} size=${buf.size}")
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        toneThread?.start()
        findViewById<TextView>(R.id.statusText)?.text = "نغمة اختبار نشطة — غيّر التأثيرات"
    }

    private fun stopTestTone() {
        isToneActive = false
        toneThread?.join(500)
        toneTrack?.stop()
        toneTrack?.release()
        toneTrack = null
        musicEffectManager?.release()
        musicEffectManager = null
        findViewById<TextView>(R.id.statusText)?.text = "تم إيقاف نغمة الاختبار"
    }

    private fun appendLog(msg: String) {
        val logText = findViewById<TextView>(R.id.logText) ?: return
        val current = logText.text.toString()
        logText.text = "$current\n$msg"
    }

    override fun onDestroy() {
        super.onDestroy()
        stopAnc()
        stopTestTone()
        mediaPlayer?.release()
        mediaPlayer = null
    }
}