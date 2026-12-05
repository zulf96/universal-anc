package com.universalanc.app

import android.media.audiofx.*
import android.media.AudioManager

class AudioEffectManager(private val audioSessionId: Int) {

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var environmentalReverb: EnvironmentalReverb? = null

    // 10-band EQ frequencies (Hz)
    val eqBands = intArrayOf(31, 62, 125, 250, 500, 1000, 2000, 4000, 8000, 16000)
    private val eqLevels = ShortArray(10) { 0 }

    init {
        try {
            equalizer = Equalizer(0, audioSessionId).apply { enabled = true }
            bassBoost = BassBoost(0, audioSessionId).apply { enabled = true }
            virtualizer = Virtualizer(0, audioSessionId).apply { enabled = true }
            loudnessEnhancer = LoudnessEnhancer(audioSessionId).apply { enabled = true }
            environmentalReverb = EnvironmentalReverb(0, audioSessionId).apply { enabled = true }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // Presets
    enum class Preset(val levels: IntArray) {
        FLAT(intArrayOf(0,0,0,0,0,0,0,0,0,0)),
        ROCK(intArrayOf(4,3,2,0,-1,-1,1,3,4,4)),
        POP(intArrayOf(-1,1,3,4,3,0,-1,-1,-1,-1)),
        JAZZ(intArrayOf(3,2,0,2,4,-1,1,2,3,4)),
        CLASSICAL(intArrayOf(4,3,2,0,-2,-2,0,2,3,4)),
        BASS_BOOST(intArrayOf(6,5,4,2,0,-1,-1,-1,-1,-1)),
        VOCAL(intArrayOf(-2,-1,0,2,4,4,3,1,-1,-2)),
        ELECTRONIC(intArrayOf(4,3,1,0,-2,2,1,3,4,4)),
        ACOUSTIC(intArrayOf(3,2,1,0,1,1,0,2,2,3)),
        PODCAST(intArrayOf(-3,-2,-1,0,3,4,3,1,-1,-2))
    }

    fun applyPreset(preset: Preset) {
        preset.levels.forEachIndexed { i, level ->
            if (i < eqLevels.size) {
                eqLevels[i] = level.toShort()
                try {
                    val band = i.toShort()
                    val clamped = (level * 100).coerceIn(-1500, 1500).toShort()
                    equalizer?.setBandLevel(band, clamped)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    fun setBandLevel(band: Int, level: Int) { // level: -15..15
        if (band in eqLevels.indices) {
            eqLevels[band] = level.toShort()
            try {
                equalizer?.setBandLevel(band.toShort(), (level * 100).coerceIn(-1500, 1500).toShort())
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun getBandLevel(band: Int): Int = if (band in eqLevels.indices) eqLevels[band].toInt() else 0

    fun setBassBoost(strength: Int) { // 0..1000
        bassBoost?.setStrength(strength.toShort())
    }

    fun setVirtualizer(strength: Int) {
        virtualizer?.setStrength(strength.toShort())
    }

    fun setLoudness(gain: Int) { // millibels
        loudnessEnhancer?.setTargetGain(gain)
    }

    fun setReverb(preset: Short) {
        // EnvironmentalReverb.preset is read-only in this API; skip
    }

    fun release() {
        equalizer?.release()
        bassBoost?.release()
        virtualizer?.release()
        loudnessEnhancer?.release()
        environmentalReverb?.release()
    }
}