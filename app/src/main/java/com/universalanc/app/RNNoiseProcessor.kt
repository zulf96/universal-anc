package com.universalanc.app

class RNNoiseProcessor {

    companion object {
        init {
            try {
                System.loadLibrary("universalanc")
            } catch (e: UnsatisfiedLinkError) {
                e.printStackTrace()
            }
        }
    }

    external fun nativeVersion(): String
    external fun initNative()
    external fun releaseNative()
    external fun processAudio(input: ShortArray, output: ShortArray, length: Int, noiseReductionLevel: Float)

    fun getVersion(): String {
        return try {
            nativeVersion()
        } catch (e: Exception) {
            "Native library not available: ${e.message}"
        }
    }

    fun process(input: ShortArray, noiseReductionLevel: Float): ShortArray {
        val output = ShortArray(input.size)
        try {
            processAudio(input, output, input.size, noiseReductionLevel)
        } catch (e: Exception) {
            e.printStackTrace()
            // Fallback: return input unchanged
            System.arraycopy(input, 0, output, 0, input.size)
        }
        return output
    }
}