# Cloudbreath · 云息

[简体中文](README.md) · [繁體中文](README.zh-TW.md) · [English](README.en.md) · [日本語](README.ja.md) · [Русский](README.ru.md)

Cloudbreath is an offline breathing app for **PICO Space Pro (PICO OS 6)**, built for Vibe Lab / PICO Space Program. A cloud expands and contracts in the main window. Open the journal in a second window to follow and control the same session. The interface defaults to Simplified Chinese and can switch to English.

![Breathing stage](store/screens/real-stage-ready-en.png)

## Try a three-minute session

1. Keep the default Resonant rhythm and select 3 minutes. Look at the cloud and pinch, or point a controller at it and press the trigger. Repeat to pause or resume.
2. Follow the phase label and countdown. Mix rain, birdsong and wind at independent volumes, or use just the chime. Settings also let you disable haptics, reduce motion and transparency, and change the text size.
3. Open Journal and pause from the top bar. Check that the countdown freezes on the main stage, then resume. When the timer expires, one new entry should appear automatically. Select a date for details or check the chart for minutes practiced over the last seven days.

Ending early requires confirmation. Sessions under **60 active seconds** still appear in the log and session count. They do not mark a calendar day, add minutes or extend a streak. Pauses never count as practice.

## Rhythms and sequences

Choose 3, 5, 10, 15 or 20 minutes before starting. Rhythm and duration lock during practice. In the main window, Space starts, pauses or resumes the session. C opens Journal, S opens Settings and Esc goes back.

| Key | Rhythm | One cycle (seconds) |
| --- | --- | --- |
| 1 | 4-7-8 | Inhale 4 → Hold 7 → Exhale 8 |
| 2 | Box | Inhale 4 → Hold 4 → Exhale 4 → Hold 4 |
| 3 | Resonant | Inhale 5.5 → Exhale 5.4 |

Five sequences set the timing and switch rhythms automatically, without narration. Replay repeats the same sequence.

| Sequence | Segments (minutes) |
| --- | --- |
| Wind-down | Resonant (3) → 4-7-8 (5) |
| Quick reset | Box (3) → 4-7-8 (3) |
| Deep sleep | Resonant (5) → 4-7-8 (10) |
| Exam calm | 4-7-8 (2) → Box (3) |
| Focus prep | Box (5) |

## Local data

No account is needed. The [app manifest](app/src/main/AndroidManifest.xml) declares no permissions, including internet access. Settings stay on the headset. Journal writes are atomic and keep a local backup. Clear the journal under data and privacy in Settings and confirm the prompt. Uninstalling removes all local data.

- `SharedPreferences("cloudbreath_settings")`
- `filesDir/cloudbreath/journal.json` · `journal.json.bak`

[Privacy policy](PRIVACY.md)

## Build and verify

The app uses Kotlin and PICO Spatial SDK 6.3.4 (Spatial Compose) and packages only arm64-v8a. Match CI with JDK 17, Android SDK 35 and Build Tools 35.0.0. The first build needs network access to fetch dependencies.

```sh
./gradlew assembleDebug testDebugUnitTest
./gradlew assembleRelease
```

The second command produces an unsigned APK for Vibe Lab to sign. JVM renders cannot validate gaze, pinch or haptics. The headset user handles installation, launch, captures and the 30-minute device check. Detailed project guides are in Chinese.

[Contributing and checks](CONTRIBUTING.md) · [Headset checklist](docs/SOAK_CHECKLIST.md) · [Specification](docs/SPEC.md) · [Three-minute demo](docs/ROADSHOW.md)

## UI gallery

The interface shown here is rendered by Compose on the JVM. The cloud logo and graphics are original. All five audio clips use CC0. Posters use Noto Sans SC.

[UI gallery](docs/REFERENCE.md) · [Store assets](store/README.md) · [Audio credits](ASSET_CREDITS.md) · [CC0-1.0](https://creativecommons.org/publicdomain/zero/1.0/) · [Noto Sans SC (OFL 1.1)](tools/fonts/NotoSansSC-OFL.txt)

[MIT License](LICENSE) © 2026 Boulea7
