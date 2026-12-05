#include <jni.h>
#include <android/log.h>
#include <vector>
#include <cmath>
#include <cstring>

extern "C" {
#include "rnnoise.h"
}

#define LOG_TAG "UniversalANC"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

static DenoiseState* denoiseState = nullptr;
static float inBuf[480];
static float outBuf[480];
static int framePos = 0;

extern "C" JNIEXPORT jstring JNICALL
Java_com_universalanc_app_RNNoiseProcessor_nativeVersion(JNIEnv* env, jobject) {
    return env->NewStringUTF("RNNoise v0.1.1 (real, built-in model)");
}

extern "C" JNIEXPORT void JNICALL
Java_com_universalanc_app_RNNoiseProcessor_initNative(JNIEnv* env, jobject) {
    if (denoiseState == nullptr) {
        denoiseState = rnnoise_create(nullptr);  // built-in model
        framePos = 0;
        LOGI("RNNoise initialized");
    }
}

extern "C" JNIEXPORT void JNICALL
Java_com_universalanc_app_RNNoiseProcessor_releaseNative(JNIEnv* env, jobject) {
    if (denoiseState != nullptr) {
        rnnoise_destroy(denoiseState);
        denoiseState = nullptr;
        LOGI("RNNoise released");
    }
}

// Process 16-bit PCM PCM at 48kHz, 480 samples per frame
extern "C" JNIEXPORT void JNICALL
Java_com_universalanc_app_RNNoiseProcessor_processAudio(
        JNIEnv* env, jobject,
        jshortArray input, jshortArray output, jint length,
        jfloat noiseReductionLevel) {

    if (denoiseState == nullptr) {
        Java_com_universalanc_app_RNNoiseProcessor_initNative(env, nullptr);
    }
    if (denoiseState == nullptr) {
        LOGE("RNNoise init failed");
        return;
    }

    jshort* in = env->GetShortArrayElements(input, nullptr);
    jshort* out = env->GetShortArrayElements(output, nullptr);

    for (int i = 0; i < length; i++) {
        // Convert PCM16 to float [-1,1]
        inBuf[framePos] = (float)in[i] / 32768.0f;
        framePos++;

        if (framePos >= 480) {
            // Process one frame
            float vad = rnnoise_process_frame(denoiseState, outBuf, inBuf);
            framePos = 0;

            // Convert back to PCM16 and apply noise reduction strength
            for (int j = 0; j < 480; j++) {
                if (i - 479 + j >= length) break;
                float sample = outBuf[j] * 32768.0f;
                // blend with original based on noise reduction level
                float orig = (float)in[i - 479 + j];
                out[i - 479 + j] = (jshort)(sample * noiseReductionLevel + orig * (1.0f - noiseReductionLevel));
            }
        }
    }

    env->ReleaseShortArrayElements(input, in, JNI_ABORT);
    env->ReleaseShortArrayElements(output, out, 0);
}