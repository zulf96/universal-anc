package com.universalanc.app

class DeepFilterNetProcessor {

    companion object {
        private var loaded = false
        init {
            try {
                System.loadLibrary("deepfilternet_anc")
                loaded = true
            } catch (e: UnsatisfiedLinkError) {
                e.printStackTrace()
                loaded = false
            }
        }
    }

    external fun nativeVersion(): String
    external fun processAudio(input: ShortArray, output: ShortArray, length: Int, noiseReduction: Float)

    fun getVersion(): String {
        return if (loaded) {
            try { nativeVersion() } catch (e: Exception) { "Error: ${e.message}" }
        } else {
            "DeepFilterNet native library not available (fallback to RNNoise)"
        }
    }

    fun process(input: ShortArray, noiseReduction: Float): ShortArray {
        val output = ShortArray(input.size)
        if (!loaded) {
            // Fallback: return input unchanged
            System.arraycopy(input, 0, output, 0, input.size)
            return output
        }
        try {
            processAudio(input, output, input.size, noiseReduction)
        } catch (e: Exception) {
            e.printStackTrace()
            System.arraycopy(input, 0, output, 0, input.size)
        }
        return output
    }

    fun isAvailable(): Boolean = loaded
}