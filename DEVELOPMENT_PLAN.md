# 📋 خطة تطوير Universal ANC — تكامل الميزات من المشاريع المفتوحة

## 🎯 الهدف
تطوير تطبيق Android لإلغاء الضوضاء (ANC) وتحسين الصوت، باستلهام الميزات من 9 مشاريع مفتوحة المصدر.

---

## 📚 تحليل المشاريع

### 1. AutoEq (jaakkopasanen/AutoEq) — 16.5k ⭐
**الميزة:** معادلة تلقائية لسماعات من frequency responses
**التطبيق:**
- قاعدة بيانات frequency response لآلاف السماعات
- EQ profiles محسّنة لكل سماعة
- Web app + Python library + pre-computed results

**التكامل في Universal ANC:**
- إضافة "Headphone Profile" selection (اختيار سماعة → تطبيق EQ محسّن)
- تضمين AutoEq results (JSON) للسماعات الشائعة
- استيراد PEQ (Parametric EQ) settings

**الملفات:**
- `app/src/main/assets/headphone_profiles/*.json`
- `HeadphoneProfileManager.kt`
- UI: Dropdown لاختيار سماعة

---

### 2. RNNoise (xiph/rnnoise) — 6k ⭐
**الميزة:** RNN-based noise suppression (C library, real-time)
**التطبيق:**
- C library (librnnoise)
- real-time noise suppression
- small model (~100KB)

**التكامل:**
- Native code (JNI/NDK) لـ RNNoise
- استبدال spectral gating بـ RNNoise
- نموذج (model) مضمّن في assets

**الملفات:**
- `app/src/main/cpp/rnnoise/` (C code)
- `RNNoiseProcessor.kt` (JNI wrapper)
- `CMakeLists.txt`

---

### 3. DeepFilterNet (rikorose/DeepFilterNet) — 5.2k ⭐
**الميزة:** Deep learning noise suppression (Rust, real-time)
**التطبيق:**
- Rust library (libDF)
- LADSPA plugin (real-time)
- full-band (48kHz) audio

**التكامل:**
- Rust (via JNI) — أصعب من RNNoise
- بديل: استخدام pre-compiled .so
- نموذج DeepFilterNet2/3

**الملفات:**
- `app/src/main/rust/` (Rust code)
- `DeepFilterNetProcessor.kt`

---

### 4. Equalizer APO (topics) — Windows APO
**الميزة:** System-level audio processing (APO)
**التطبيق:**
- Windows Audio Processing Object
- system-wide EQ

**التكامل (Android):**
- استلهام architecture (audio effects chain)
- Android AudioEffect framework (Equalizer, BassBoost, etc.)
- system-level processing via AudioEffect

---

### 5. audio-effects-sdk-web (EffectsSDK)
**الميزة:** Web audio effects (browser-based)
**التطبيق:**
- Web Audio API effects
- real-time processing

**التكامل:**
- Web version of app (WebView + Web Audio)
- cross-platform support

---

### 6. resemble-enhance (resemble-ai)
**الميزة:** AI speech enhancement
**التطبيق:**
- Python-based
- speech enhancement + denoising

**التكامل:**
- Cloud-based enhancement (server-side)
- "Enhance recording" feature

---

### 7. Hush (pulp-vision)
**الميزة:** (بحث إضافي needed)
**التطبيق:** Noise cancellation

**التكامل:**
- بحث لاحق

---

### 8. Demucs (facebookresearch)
**الميزة:** Source separation (music/vocals/drums/bass)
**التكامل:**
- " isolate vocals" feature
- music cleanup (remove vocals/noise)

---

### 9. awesome-denoiser (xinliu9451)
**الميزة:** Collection of denoising projects
**التكامل:**
- مرجع for algorithms

---

## 🗺️ خطة التنفيذ (Roadmap)

### Phase 1: Foundation (الأساس) — 2 weeks
- [ ] إضافة Headphone Profile (AutoEq integration)
  - تضمين 100+ headphone profiles (JSON)
  - UI: dropdown لاختيار سماعة
  - تطبيق EQ profile تلقائياً
- [ ] إصلاح ANC crash (تم)
- [ ] تحسين DSP (spectral gating)

### Phase 2: Native Noise Suppression (RNNoise) — 3 weeks
- [ ] إعداد NDK + CMake
- [ ] تكامل RNNoise (C library)
- [ ] JNI wrapper
- [ ] بديل لـ spectral gating
- [ ] اختبار performance

### Phase 3: Advanced EQ (AutoEq PEQ) — 2 weeks
- [ ] Parametric EQ (peaking, shelf, high-pass, low-pass)
- [ ] استيراد AutoEq PEQ settings
- [ ] UI for PEQ bands
- [ ] حفظ/تحميل presets

### Phase 4: Deep Learning (DeepFilterNet) — 4 weeks
- [ ] Rust + JNI integration
- [ ] تحميل نموذج DeepFilterNet2
- [ ] real-time processing
- [ ] fallback to RNNoise

### Phase 5: Source Separation (Demucs) — 3 weeks
- [ ] isolating vocals from music
- [ ] "music cleanup" advanced
- [ ] cloud-based (server) processing

### Phase 6: Web Version — 2 weeks
- [ ] WebView + Web Audio API
- [ ] cross-platform

### Phase 7: Polish & Release — 2 weeks
- [ ] UI/UX improvements
- [ ] testing
- [ ] release on Play Store

---

## 📁 هيكل المشروع (محدّث)

```
universal-anc/
├── app/
│   ├── src/main/
│   │   ├── java/com/universalanc/app/
│   │   │   ├── MainActivity.kt
│   │   │   ├── AudioEffectManager.kt
│   │   │   ├── RNNoiseProcessor.kt      (NEW)
│   │   │   ├── DeepFilterNetProcessor.kt (NEW)
│   │   │   ├── HeadphoneProfileManager.kt (NEW)
│   │   │   ├── PresetManager.kt
│   │   │   └── ...
│   │   ├── cpp/                        (NEW - NDK)
│   │   │   ├── CMakeLists.txt
│   │   │   ├── rnnoise/
│   │   │   └── jni_bridge.cpp
│   │   ├── rust/                       (NEW - DeepFilterNet)
│   │   │   └── Cargo.toml
│   │   └── assets/
│   │       ├── headphone_profiles/     (NEW - AutoEq)
│   │       └── models/                 (NEW - RNNoise/DFN)
│   └── build.gradle
├── .github/workflows/
└── DEVELOPMENT_PLAN.md
```

---

## 🎯 الأولويات (حسب التأثير)

1. **RNNoise integration** — biggest impact on noise cancellation quality
2. **AutoEq headphone profiles** — personalized EQ for each headphone
3. **DeepFilterNet** — advanced AI noise suppression
4. **Parametric EQ** — professional audio tuning
5. **Source separation** — music cleanup

---

## ⚠️ التحديات

| التحدي | الحل |
|--------|------|
| NDK/Rust integration | استخدام pre-compiled .so files |
| Model size (DeepFilterNet ~50MB) | تحميل عند الطلب (download on demand) |
| Real-time performance | DSP optimization, buffer tuning |
| Battery drain | foreground service + efficient processing |
| Android AudioEffect limitations | JNI for custom processing |

---

## 📊 التقدم

- [x] Phase 0: Foundation (ANC + EQ + UI) — DONE
- [ ] Phase 1: Headphone Profiles (AutoEq)
- [ ] Phase 2: RNNoise integration
- [ ] Phase 3: Parametric EQ
- [ ] Phase 4: DeepFilterNet
- [ ] Phase 5: Source Separation
- [ ] Phase 6: Web Version
- [ ] Phase 7: Polish & Release

---

## 🔗 المراجع

- AutoEq: https://github.com/jaakkopasanen/AutoEq
- RNNoise: https://github.com/xiph/rnnoise
- DeepFilterNet: https://github.com/rikorose/deepfilternet
- Equalizer APO: https://github.com/topics/equalizer-apo
- EffectsSDK: https://github.com/EffectsSDK/audio-effects-sdk-web
- Resemble Enhance: https://github.com/resemble-ai/resemble-enhance
- Demucs: https://github.com/facebookresearch/demucs
- Hush: https://github.com/pulp-vision/Hush
- Awesome Denoiser: https://github.com/xinliu9451/awesome-denoiser