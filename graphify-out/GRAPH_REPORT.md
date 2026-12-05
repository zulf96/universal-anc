# Graph Report - android-anc-app  (2026-12-05)

## Corpus Check
- cluster-only mode — file stats not available

## Summary
- 365 nodes · 652 edges · 22 communities (11 shown, 11 thin omitted)
- Extraction: 97% EXTRACTED · 3% INFERRED · 0% AMBIGUOUS · INFERRED: 22 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `ac32954c`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- MainActivity
- kiss_fft_state
- arch.h
- denoise.c
- pitch.c
- with
- AncForegroundService.kt
- ParametricEqualizer
- PresetManager
- native-lib.cpp
- HeadphoneProfileManager
- Preset
- Mode
- RNNoiseProcessor
- DeepFilterNetProcessor
- HeadphoneReceiver.kt
- WebActivity.kt
- lib.rs
- OnSeekBarChangeListener
- deepfilternet-anc

## God Nodes (most connected - your core abstractions)
1. `MainActivity` - 30 edges
2. `kiss_fft_state` - 24 edges
3. `AudioEffectManager` - 16 edges
4. `kiss_fft_cpx` - 16 edges
5. `PresetManager` - 15 edges
6. `Preset` - 13 edges
7. `compute_frame_features()` - 13 edges
8. `ParametricEqualizer` - 10 edges
9. `AncForegroundService` - 9 edges
10. `rnn_fft_impl()` - 9 edges

## Surprising Connections (you probably didn't know these)
- `MainActivity` --calls--> `DeepFilterNetProcessor`  [INFERRED]
  app/src/main/java/com/universalanc/app/MainActivity.kt → app/src/main/java/com/universalanc/app/DeepFilterNetProcessor.kt
- `MainActivity` --calls--> `HeadphoneProfileManager`  [INFERRED]
  app/src/main/java/com/universalanc/app/MainActivity.kt → app/src/main/java/com/universalanc/app/HeadphoneProfileManager.kt
- `MainActivity` --calls--> `ParametricEqualizer`  [INFERRED]
  app/src/main/java/com/universalanc/app/MainActivity.kt → app/src/main/java/com/universalanc/app/ParametricEqualizer.kt
- `MainActivity` --calls--> `PresetManager`  [INFERRED]
  app/src/main/java/com/universalanc/app/MainActivity.kt → app/src/main/java/com/universalanc/app/PresetManager.kt
- `MainActivity` --calls--> `RNNoiseProcessor`  [INFERRED]
  app/src/main/java/com/universalanc/app/MainActivity.kt → app/src/main/java/com/universalanc/app/RNNoiseProcessor.kt

## Import Cycles
- None detected.

## Communities (22 total, 11 thin omitted)

### Community 0 - "MainActivity"
Cohesion: 0.07
Nodes (5): AudioEffectManager, MainActivity, OnItemSelectedListener, OnItemSelectedListener, OnItemSelectedListener

### Community 1 - "kiss_fft_state"
Cohesion: 0.09
Nodes (28): arch_fft_state, is_supported, priv, compute_bitrev_table(), compute_twiddles(), kf_bfly2(), kf_bfly3(), kf_bfly4() (+20 more)

### Community 2 - "arch.h"
Cohesion: 0.09
Nodes (9): _celt_fatal(), celt_isnan(), SAT16(), compute_dense(), compute_gru(), compute_rnn(), relu(), sigmoid_approx() (+1 more)

### Community 3 - "denoise.c"
Cohesion: 0.14
Nodes (26): rnnoise_alloc(), rnnoise_free(), apply_window(), biquad(), check_init(), compute_band_corr(), compute_band_energy(), compute_frame_features() (+18 more)

### Community 4 - "pitch.c"
Cohesion: 0.16
Nodes (11): rnn_autocorr(), rnn_lpc(), celt_fir5(), celt_inner_prod(), compute_pitch_gain(), dual_inner_prod(), find_best_pitch(), rnn_pitch_downsample() (+3 more)

### Community 5 - "with"
Cohesion: 0.09
Nodes (21): runs-on, steps, jobs, build, name, on, pull_request, push (+13 more)

### Community 7 - "ParametricEqualizer"
Cohesion: 0.23
Nodes (3): BiquadFilter, ParametricEqualizer, PeqBandConfig

### Community 9 - "native-lib.cpp"
Cohesion: 0.21
Nodes (4): Java_com_universalanc_app_RNNoiseProcessor_initNative(), Java_com_universalanc_app_RNNoiseProcessor_nativeVersion(), Java_com_universalanc_app_RNNoiseProcessor_processAudio(), Java_com_universalanc_app_RNNoiseProcessor_releaseNative()

### Community 10 - "HeadphoneProfileManager"
Cohesion: 0.27
Nodes (3): HeadphoneProfile, HeadphoneProfileManager, PeqBand

### Community 11 - "Preset"
Cohesion: 0.17
Nodes (11): Preset, ACOUSTIC, BASS_BOOST, CLASSICAL, ELECTRONIC, FLAT, JAZZ, PODCAST (+3 more)

### Community 12 - "Mode"
Cohesion: 0.20
Nodes (7): SourceSeparator, Mode, BASS_BOOST, FULL, INSTRUMENTAL, TREBLE_BOOST, VOCALS_ONLY

## Knowledge Gaps
- **25 isolated node(s):** `is_supported`, `priv`, `arch_fft`, `bitrev`, `factors` (+20 more)
  These have ≤1 connection - possible missing edges. (Counts symbols only; 118 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **11 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `MainActivity` connect `MainActivity` to `ParametricEqualizer`, `PresetManager`, `HeadphoneProfileManager`, `Mode`, `RNNoiseProcessor`, `DeepFilterNetProcessor`?**
  _High betweenness centrality (0.169) - this node is a cross-community bridge._
- **Are the 6 inferred relationships involving `MainActivity` (e.g. with `DeepFilterNetProcessor` and `HeadphoneProfileManager`) actually correct?**
  _`MainActivity` has 6 INFERRED edges - model-reasoned connections that need verification._
- **What connects `is_supported`, `priv`, `arch_fft` to the rest of the system?**
  _25 weakly-connected nodes found - possible missing edges._
- **Should `MainActivity` be split into smaller, more focused modules?**
  _Cohesion score 0.06610169491525424 - nodes in this community are weakly interconnected._
- **Why does `AudioEffectManager` connect `MainActivity` to `Preset`?**
  _High betweenness centrality (0.042) - this node is a cross-community bridge._
- **Should `kiss_fft_state` be split into smaller, more focused modules?**
  _Cohesion score 0.09358974358974359 - nodes in this community are weakly interconnected._
- **Why does `PresetManager` connect `PresetManager` to `MainActivity`?**
  _High betweenness centrality (0.039) - this node is a cross-community bridge._