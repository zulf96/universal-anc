# Universal ANC — إلغاء الضوضاء الشامل

تطبيق Android يضيف **إلغاء الضوضاء (ANC)** عبر البرمجيات إلى **أي سماعة** (سلكية أو Bluetooth) لا تحتوي على تقنية ANC، مع ميزات تحسين الصوت المتقدمة.

## الميزات

### 🎧 ANC & Noise Suppression
- **ANC برمجي** — يعمل مع أي سماعة (سلكية/Bluetooth)
- **RNNoise** — RNN-based noise suppression (native C via NDK)
- **DeepFilterNet** — Deep learning noise suppression (Rust/JNI)
- **Spectral gating** — adaptive noise profile calibration

### 🎚️ Equalizer & Audio Effects
- **10-band EQ** — 10 bands (31Hz–16kHz) مع 10 presets
- **Parametric EQ** — peaking, low/high shelf, HP/LP (AutoEq PEQ)
- **Bass/Treble/Voice Clarity** boost
- **Virtualizer (3D Sound)** + Loudness Enhancer
- **Reverb** (6 presets)

### 🎧 Headphone Profiles (AutoEq)
- **10 headphone profiles** — Sennheiser, Sony, Apple, Bose, AKG, Moondrop
- Auto-apply EQ based on selected headphone
- PEQ settings from AutoEq database

### 🎵 Source Separation (Demucs-inspired)
- Vocal isolation / removal (karaoke mode)
- Bass/treble enhancement
- Mono vocal removal

### 🌐 Web Version
- WebView + Web Audio API
- Browser-based ANC

### 💾 Other
- **حفظ الإعدادات** — SharedPreferences
- **Foreground Service** — ANC في الخلفية + notification
- **Auto-detect** — كشف تلقائي لاتصال السماعة
- **Error dialog** — عرض stack trace عند تعطل
- **Reset button** — إعادة تعيين للإعدادات الافتراضية

## Presets (10)
FLAT, ROCK, POP, JAZZ, CLASSICAL, BASS_BOOST, VOCAL, ELECTRONIC, ACOUSTIC, PODCAST

## البناء (Build APK من GitHub)

1. Fork هذا المستودع
2. انتقل إلى **Actions** → **Build APK**
3. اضغط **Run workflow**
4. حمّل APK من **Artifacts**

أو قم بالبناء محلياً:
```bash
./gradlew assembleDebug
# APK في: app/build/outputs/apk/debug/
```

## الصلاحيات المطلوبة

- `RECORD_AUDIO` — لالتقاط الضوضاء المحيطة
- `MODIFY_AUDIO_SETTINGS` — لتعديل إعدادات الصوت
- `BLUETOOTH_CONNECT` — للكشف عن اتصال Bluetooth
- `FOREGROUND_SERVICE` — للعمل في الخلفية
- `POST_NOTIFICATIONS` — للإشعارات (Android 13+)

## التقنيات

- Kotlin + Android SDK (API 24-34)
- NDK (C++) for RNNoise
- Rust (cargo-ndk) for DeepFilterNet
- AudioRecord / AudioTrack (real-time DSP)
- Android AudioEffect: Equalizer, BassBoost, Virtualizer, LoudnessEnhancer
- AutoEq headphone profiles
- GitHub Actions CI/CD for APK builds

## Phases Completed

- [x] Phase 0: Foundation (ANC + EQ + UI)
- [x] Phase 1: Headphone Profiles (AutoEq)
- [x] Phase 2: RNNoise (Native NDK/JNI)
- [x] Phase 3: Parametric EQ (AutoEq PEQ)
- [x] Phase 4: DeepFilterNet (Rust/JNI)
- [x] Phase 5: Source Separation (Demucs)
- [x] Phase 6: Web Version (WebView + Web Audio)
- [x] Phase 7: Polish & Release

## الترخيص

MIT License