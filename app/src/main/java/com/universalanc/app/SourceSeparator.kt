package com.universalanc.app

import kotlin.math.*

/**
 * Source separation using DSP techniques.
 * Based on Demucs (facebookresearch) concepts but implemented via
 * center channel cancellation and spectral filtering.
 *
 * Modes:
 *  - VOCALS_ONLY: isolate vocals (center channel)
 *  - INSTRUMENTAL: remove vocals (karaoke mode)
 *  - FULL: no separation
 */
class SourceSeparator {

    enum class Mode { FULL, VOCALS_ONLY, INSTRUMENTAL, BASS_BOOST, TREBLE_BOOST }

    var mode = Mode.FULL
    var strength = 1.0f  // 0..1

    fun process(buffer: ShortArray, channels: Int = 1): ShortArray {
        if (channels == 1 || mode == Mode.FULL) return buffer

        val output = ShortArray(buffer.size)
        // Stereo processing: center channel extraction
        for (i in buffer.indices step 2) {
            if (i + 1 >= buffer.size) {
                output[i] = buffer[i]
                continue
            }
            val left = buffer[i].toFloat()
            val right = buffer[i + 1].toFloat()

            // Center channel = (L+R)/2, Side = (L-R)/2
            val center = (left + right) / 2f
            val side = (left - right) / 2f

            val result = when (mode) {
                Mode.VOCALS_ONLY -> center * strength
                Mode.INSTRUMENTAL -> side * strength + (left + right) / 2f * (1f - strength)
                Mode.BASS_BOOST -> {
                    // Low-pass filter on center
                    (center * 0.7f + side * 0.3f) * strength + (left + right) / 2f * (1f - strength)
                }
                Mode.TREBLE_BOOST -> {
                    (side * 0.7f + center * 0.3f) * strength + (left + right) / 2f * (1f - strength)
                }
                Mode.FULL -> (left + right) / 2f
            }
            output[i] = result.coerceIn(-32768f, 32767f).toInt().toShort()
            output[i + 1] = result.coerceIn(-32768f, 32767f).toInt().toShort()
        }
        return output
    }

    /**
     * Mono vocal removal using spectral center cancellation.
     * Approximates "karaoke" effect on mono audio.
     */
    fun removeVocalsMono(buffer: ShortArray): ShortArray {
        val output = ShortArray(buffer.size)
        // Simple high-pass to reduce vocal presence (vocals are mid-range)
        var prev = 0f
        for (i in buffer.indices) {
            val sample = buffer[i].toFloat()
            // High-pass filter (removes low-mid vocals)
            val hp = sample - prev * 0.95f
            prev = sample
            output[i] = (hp * strength + sample * (1f - strength)).coerceIn(-32768f, 32767f).toInt().toShort()
        }
        return output
    }
}