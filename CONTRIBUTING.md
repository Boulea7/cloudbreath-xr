# 参与云息开发 · Contributing to Cloudbreath

[简体中文](README.md) · [繁體中文](README.zh-TW.md) · [English](README.en.md) · [日本語](README.ja.md) · [Русский](README.ru.md)

## Choose a starting point

Under [the app package](app/src/main/kotlin/io/github/boulea7/cloudbreath), follow the part of a session you want to change.

| Area | Start here | Check |
| --- | --- | --- |
| Timing | `core/BreathPatterns.kt`, `core/SessionProgram.kt`, `core/BreathSession.kt` | Test the instant before and at a segment change. Paused time must not advance the session. |
| Journal | `core/JournalStats.kt`, `core/JournalStore.kt`, `state/JournalWriteQueue.kt` | Compare 59 and 60 active seconds, reload saved data and cover recovery with temporary test files. |
| Windows | `state/CloudbreathController.kt`, `ui/BreathStageScreen.kt`, `ui/JournalWindow.kt` | Pause in the journal and resume on the stage. Check that one session produces one record. |
| Layout and copy | `tokens/CloudbreathTokens.kt`, `i18n/CloudbreathStrings.kt` | Check Simplified Chinese and English at the largest text size with reduced motion. |

## Build and test

Use JDK 17 for parity with [CI](.github/workflows/ci.yml). Local debug builds also use JDK 21. Set `JAVA_HOME` and `ANDROID_HOME` to the JDK and Android SDK roots. Install Android platform 35 and Build Tools 35.0.0. Allow dependency downloads on the first build. Use `--offline` only with a populated cache.

```sh
./gradlew assembleDebug testDebugUnitTest
./gradlew assembleRelease
python3 tools/vibelab_check.py --apk app/build/outputs/apk/release/app-release-unsigned.apk
python3 -I -m unittest discover -s tools
```

The checker uses Python 3.12 with PyYAML and Pillow in CI. The release APK is unsigned for Vibe Lab. CI builds that variant and checks the APK, store materials and Python tools. Run the [JVM suite](app/src/test/kotlin/io/github/boulea7/cloudbreath) locally as a separate check.

If you have the sibling `pico-space-pro-kit` checkout, run its spatial lint from this repository.

```sh
node ../pico-space-pro-kit/tools/spatial-lint/cli.mjs --strict \
  app/src/main/kotlin app/src/main/AndroidManifest.xml app/build.gradle.kts
```

## Before opening a pull request

- Describe the user-visible change and the steps to reproduce it. List the checks you ran. Report headset results separately from JVM simulations. Use the [30-minute protocol](docs/SOAK_CHECKLIST.md) for sustained headset testing.
- For visual changes, include the affected state and language. Only run `./gradlew :app:recordStoreScreens` when intentionally refreshing tracked PNGs in [store/screens](store/screens). Review the image diff and follow the [store guide](store/README.md).
- Keep the [offline privacy policy](PRIVACY.md) in sync with data handling and manifest changes. Document asset sources and licenses in [asset credits](ASSET_CREDITS.md). Check the [Vibe Lab rules](docs/VIBELAB_RULES.md) for packaging changes.
