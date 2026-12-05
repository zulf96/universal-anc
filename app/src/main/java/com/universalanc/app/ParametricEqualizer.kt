package com.universalanc.app

import kotlin.math.*

data class PeqBandConfig(
    val type: String = "peaking",  // peaking, low_shelf, high_shelf, high_pass, low_pass
    val fc: Float = 1000f,         // center/cutoff frequency
    val q: Float = 1f,             // Q factor
    val gain: Float = 0f           // gain in dB
)

class BiquadFilter {
    private var b0 = 1f; private var b1 = 0f; private var b2 = 0f
    private var a1 = 0f; private var a2 = 0f
    private var z1 = 0f; private var z2 = 0f

    fun configure(b0: Float, b1: Float, b2: Float, a1: Float, a2: Float) {
        this.b0 = b0; this.b1 = b1; this.b2 = b2
        this.a1 = a1; this.a2 = a2
        z1 = 0f; z2 = 0f
    }

    fun process(sample: Float): Float {
        val out = b0 * sample + z1
        z1 = b1 * sample - a1 * out + z2
        z2 = b2 * sample - a2 * out
        return out
    }

    fun reset() { z1 = 0f; z2 = 0f }
}

class ParametricEqualizer(sampleRate: Int = 44100) {
    private val sampleRate = sampleRate.toFloat()
    private val bands = mutableListOf<PeqBandConfig>()
    private val filters = mutableListOf<BiquadFilter>()

    fun setBands(configs: List<PeqBandConfig>) {
        bands.clear()
        filters.clear()
        configs.forEach { cfg ->
            bands.add(cfg)
            val f = BiquadFilter()
            f.configure(*computeCoefficients(cfg))
            filters.add(f)
        }
    }

    fun addBand(cfg: PeqBandConfig) {
        bands.add(cfg)
        val f = BiquadFilter()
        f.configure(*computeCoefficients(cfg))
        filters.add(f)
    }

    fun updateBand(index: Int, cfg: PeqBandConfig) {
        if (index in bands.indices) {
            bands[index] = cfg
            filters[index].configure(*computeCoefficients(cfg))
        }
    }

    fun process(sample: Float): Float {
        var out = sample
        for (f in filters) out = f.process(out)
        return out
    }

    fun processBuffer(buffer: ShortArray): ShortArray {
        val out = ShortArray(buffer.size)
        for (i in buffer.indices) {
            out[i] = process(buffer[i].toFloat()).coerceIn(-32768f, 32767f).toInt().toShort()
        }
        return out
    }

    fun reset() { filters.forEach { it.reset() } }

    private fun computeCoefficients(cfg: PeqBandConfig): FloatArray {
        val A = 10f.pow(cfg.gain / 40f)
        val w0 = 2f * PI.toFloat() * cfg.fc / sampleRate
        val cosw0 = cos(w0)
        val sinw0 = sin(w0)
        val alpha = sinw0 / (2f * cfg.q)

        return when (cfg.type) {
            "peaking" -> {
                val b0 = 1f + alpha * A
                val b1 = -2f * cosw0
                val b2 = 1f - alpha * A
                val a0 = 1f + alpha / A
                val a1 = -2f * cosw0
                val a2 = 1f - alpha / A
                floatArrayOf(b0/a0, b1/a0, b2/a0, a1/a0, a2/a0)
            }
            "low_shelf" -> {
                val sqrtA = sqrt(A)
                val b0 = A * ((A + 1f) - (A - 1f) * cosw0 + 2f * sqrtA * alpha)
                val b1 = 2f * A * ((A - 1f) - (A + 1f) * cosw0)
                val b2 = A * ((A + 1f) - (A - 1f) * cosw0 - 2f * sqrtA * alpha)
                val a0 = (A + 1f) + (A - 1f) * cosw0 + 2f * sqrtA * alpha
                val a1 = -2f * ((A - 1f) + (A + 1f) * cosw0)
                val a2 = (A + 1f) + (A - 1f) * cosw0 - 2f * sqrtA * alpha
                floatArrayOf(b0/a0, b1/a0, b2/a0, a1/a0, a2/a0)
            }
            "high_shelf" -> {
                val sqrtA = sqrt(A)
                val b0 = A * ((A + 1f) + (A - 1f) * cosw0 + 2f * sqrtA * alpha)
                val b1 = -2f * A * ((A - 1f) + (A + 1f) * cosw0)
                val b2 = A * ((A + 1f) + (A - 1f) * cosw0 - 2f * sqrtA * alpha)
                val a0 = (A + 1f) - (A - 1f) * cosw0 + 2f * sqrtA * alpha
                val a1 = 2f * ((A - 1f) - (A + 1f) * cosw0)
                val a2 = (A + 1f) - (A - 1f) * cosw0 - 2f * sqrtA * alpha
                floatArrayOf(b0/a0, b1/a0, b2/a0, a1/a0, a2/a0)
            }
            "high_pass" -> {
                val b0 = (1f + cosw0) / 2f
                val b1 = -(1f + cosw0)
                val b2 = (1f + cosw0) / 2f
                val a0 = 1f + alpha
                val a1 = -2f * cosw0
                val a2 = 1f - alpha
                floatArrayOf(b0/a0, b1/a0, b2/a0, a1/a0, a2/a0)
            }
            "low_pass" -> {
                val b0 = (1f - cosw0) / 2f
                val b1 = 1f - cosw0
                val b2 = (1f - cosw0) / 2f
                val a0 = 1f + alpha
                val a1 = -2f * cosw0
                val a2 = 1f - alpha
                floatArrayOf(b0/a0, b1/a0, b2/a0, a1/a0, a2/a0)
            }
            else -> floatArrayOf(1f, 0f, 0f, 0f, 0f)
        }
    }

    fun getBands(): List<PeqBandConfig> = bands
}