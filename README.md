# Universal ANC — إلغاء الضوضاء الشامل

تطبيق Android يضيف **إلغاء الضوضاء (ANC)** عبر البرمجيات إلى **أي سماعة** (سلكية أو Bluetooth) لا تحتوي على تقنية ANC، مع ميزات تحسين الصوت المتقدمة.

## الميزات

- 🎧 **ANC برمجي** — يعمل مع أي سماعة (سلكية/Bluetooth)
- 🔇 **تقليل الضوضاء** — spectral gating + adaptive filtering (معايرة تلقائية 0.5s)
- 🎵 **تنقية الموسيقى** — إزالة الضوضاء من الموسيقى
- 🎚️ **10-полосный эквалайзер** — 10 bands (31Hz–16kHz) مع 10 presets
- 🔊 **Bass Boost / Treble Boost / Voice Clarity**
- 🌐 **Virtualizer (3D Sound)** + Loudness Enhancer
- 🎭 **Reverb** (6 presets: None/Small/Medium/Large Room/Plate/Hall)
- 💾 **حفظ الإعدادات** — SharedPreferences (تلقائي)
- 🔔 **Foreground Service** — ANC يعمل في الخلفية مع notification
- 🎧 **Auto-detect** — كشف تلقائي لاتصال السماعة (سلكية/Bluetooth)
- 📱 **Android 7.0+** (API 24+)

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
- AudioRecord / AudioTrack (real-time DSP)
- Android AudioEffect: Equalizer, BassBoost, Virtualizer, LoudnessEnhancer, EnvironmentalReverb
- Adaptive filtering + spectral subtraction
- GitHub Actions CI/CD for APK builds

## الترخيص

MIT License