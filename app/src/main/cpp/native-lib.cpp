#include <jni.h>
#include <android/log.h>
#include <vector>
#include <cmath>

#define LOG_TAG "UniversalANC"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

extern "C" JNIEXPORT jstring JNICALL
Java_com_universalanc_app_RNNoiseProcessor_nativeVersion(JNIEnv* env, jobject /*thiz*/) {
    return env->NewStringUTF("UniversalANC Native v1.0 (RNNoise placeholder)");
}

// Simple spectral subtraction noise suppression (placeholder for RNNoise)
// Input: PCM16 samples, output: denoised PCM16
extern "C" JNIEXPORT void JNICALL
Java_com_universalanc_app_RNNoiseProcessor_processAudio(
        JNIEnv* env, jobject /*thiz*/,
        jshortArray input, jshortArray output, jint length,
        jfloat noiseReductionLevel) {

    jshort* in = env->GetShortArrayElements(input, nullptr);
    jshort* out = env->GetShortArrayElements(output, nullptr);

    if (in == nullptr || out == nullptr) {
        LOGE("Null arrays");
        return;
    }

    // Simple noise gate + spectral subtraction placeholder
    // Real RNNoise would use RNN model here
    const float threshold = 500.0f * noiseReductionLevel;
    const float alpha = noiseReductionLevel;

    for (int i = 0; i < length; i++) {
        float sample = (float)in[i];
        float magnitude = std::fabs(sample);

        // Noise gate
        float gain = 1.0f;
        if (magnitude < threshold) {
            gain = 1.0f - alpha * 0.7f;
        }

        // Simple high-frequency emphasis reduction (music cleanup)
        if (i > 0) {
            float prev = (float)in[i-1];
            float diff = sample - prev;
            // Reduce harsh high-freq content
            sample -= diff * 0.1f * (1.0f - noiseReductionLevel);
        }

        out[i] = (jshort)(sample * gain);
    }

    env->ReleaseShortArrayElements(input, in, JNI_ABORT);
    env->ReleaseShortArrayElements(output, out, 0);
}