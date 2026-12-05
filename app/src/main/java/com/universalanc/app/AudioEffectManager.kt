package com.universalanc.app

import android.media.audiofx.*

class AudioEffectManager(private val audioSessionId: Int) {

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null

    // Device-supported band range: [min, max] in millibels
    private var bandMin = -1500
    private var bandMax = 1500
    private var deviceBands = 10
    private val eqLevels = ShortArray(10) { 0 }

    init {
        try {
            equalizer = Equalizer(0, audioSessionId)
            equalizer?.let { eq ->
                deviceBands = eq.numberOfBands.toInt().coerceAtMost(10)
                val range = eq.bandLevelRange
                if (range != null && range.size >= 2) {
                    bandMin = range[0].toInt()
                    bandMax = range[1].toInt()
                }
                eq.enabled = true
            }
            bassBoost = try { BassBoost(0, audioSessionId).apply { enabled = true } } catch (e: Exception) { null }
            virtualizer = try { Virtualizer(0, audioSessionId).apply { enabled = true } } catch (e: Exception) { null }
            loudnessEnhancer = try { LoudnessEnhancer(audioSessionId).apply { enabled = true } } catch (e: Exception) { null }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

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
                applyBand(i, level)
            }
        }
    }

    fun setBandLevel(band: Int, level: Int) { // level: -15..15
        if (band in eqLevels.indices) {
            eqLevels[band] = level.toShort()
            applyBand(band, level)
        }
    }

    private fun applyBand(band: Int, level: Int) {
        if (band >= deviceBands) return
        val eq = equalizer ?: return
        // Convert our -15..15 scale into the device's actual supported range
        val fraction = level.coerceIn(-15, 15) / 15f
        val target = if (fraction >= 0f) {
            fraction * bandMax  // 0 -> 0, 1 -> bandMax
        } else {
            fraction * -bandMin  // -1 -> bandMin, 0 -> 0
        }
        val clamped = target.toInt().coerceIn(bandMin, bandMax)
        try {
            eq.setBandLevel(band.toShort(), clamped.toShort())
        } catch (e: Exception) {
            // Log once, don't spam
        }
    }

    fun getBandLevel(band: Int): Int = if (band in eqLevels.indices) eqLevels[band].toInt() else 0

    fun setBassBoost(strength: Int) {
        try { bassBoost?.setStrength(strength.coerceIn(0, 1000).toShort()) } catch (e: Exception) {}
    }

    fun setVirtualizer(strength: Int) {
        try { virtualizer?.setStrength(strength.coerceIn(0, 1000).toShort()) } catch (e: Exception) {}
    }

    fun setLoudness(gain: Int) {
        try { loudnessEnhancer?.setTargetGain(gain.coerceIn(0, 5000)) } catch (e: Exception) {}
    }

    fun setReverb(preset: Short) { /* not supported on this API */ }

    fun release() {
        try { equalizer?.release() } catch (e: Exception) {}
        try { bassBoost?.release() } catch (e: Exception) {}
        try { virtualizer?.release() } catch (e: Exception) {}
        try { loudnessEnhancer?.release() } catch (e: Exception) {}
    }
}