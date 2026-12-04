# Store materials / 提交物料

This folder holds the PICO Vibe Lab and PICO Space Program marketing assets for
**云息 Cloudbreath**. The poster and detail images are composed by
`../tools/make_poster.py` from the **real Compose screens** in `screens/`
(JVM-rendered by the Roborazzi screenshot tests, see below), the original
Cloudbreath cloud brand mark (the same silhouette as
`CloudbreathIcons.CloudBrand` in the app) and the bundled OFL Noto Sans SC
font; the store icon is built by `../tools/make_icon.py`. No template artwork
from `vibelab-starter` remains in the committed images, and the poster/detail
images no longer contain script-drawn mock UI.

## Specs (from `../docs/VIBELAB_RULES.md`, evidence 2026-12-04)

| File | Spec | Required by |
| --- | --- | --- |
| `icon-1024.jpg` | 1024×1024 JPG, ≤ 4 MiB, sRGB, no EXIF | Vibe Lab app icon (optional in the form) |
| `poster-2560x1440.jpg` | 2560×1440 (16:9) JPG, ≤ 5 MiB | Wide poster, **required** |
| `detail-1.jpg` … `detail-3.jpg` | 2560×1440 JPG/PNG, ≤ 5 MiB each, 1–7 images | Detail screenshots, **required** (three real-screen composites) |
| `square-poster-1024.jpg` | 1024×1024 JPG, ≤ 5 MiB | Space Program contest square poster |

The in-package launcher assets are not in this folder: `../app/src/main/res/`
contains the `PXRC-Package-R1001` three-layer PNG icon
(`drawable/icon_3d_layer_{0,1,2}.png`), the matching SDF/depth masks
(`drawable/icon_3d_sdf_{0,1,2}.png`), the flat `mipmap-xxxhdpi/ic_spatial_launcher.png`,
and the `icon_3d_list` / `icon_sdf_list` arrays in
`values/drawables_3d.xml`. The suffix convention matches the official PICO icon
tool and the proven template: **`layer_0` is the opaque inscribed-circle
background** (the R1001 alpha == 255 redline layer), `layer_1` is the middle
glass plate/ring, and `layer_2` is the front Cloudbreath cloud mark; the XML
arrays list the stack as `[layer_2, layer_1, layer_0]`.

## Regenerate the cloud source and the icon set

```sh
# Recommended on Homebrew/uv (PEP 668 externally-managed) Python:
python3 -m venv .venv && .venv/bin/pip install pillow
# then run the scripts with .venv/bin/python tools/<script>.py

# 1) Rasterise the original CloudBrand vector path (CloudIcons.kt) to the
#    1024x1024 transparent source: the glowing soft-white cloud with a faint
#    #4A63E8 base shade and soft white/blue halos, sized to ~400 px wide.
.venv/bin/python tools/make_cloud_source.py
#    -> store/source/icon-source-1024.png

# 2) Build store/icon-1024.jpg, the flat launcher PNG, the three R1001 color
#    layers, the SDF masks and drawables_3d.xml (brand accent #4A63E8).
.venv/bin/python tools/make_icon.py --accent '#4A63E8'

# 3) Verify the PXRC redline + JPG limits.
.venv/bin/python tools/make_icon.py --check
```

`make_icon.py` verifies the PXRC redline (1024×1024 and every pixel inside the
inscribed circle of `icon_3d_layer_0.png` has alpha == 255) and the JPG byte
limit. Its `--init-source` flag still writes the starter's generic four-point
sparkle fallback; Cloudbreath does **not** use it — the committed source comes
from `make_cloud_source.py`.

Best source artwork convention: a 1024×1024 transparent PNG with the mark centered
at roughly a 400 px width. The source is used verbatim as the front layer
(`icon_3d_layer_2.png`); `make_icon.py` generates the opaque inscribed-circle
background (`layer_0`) and a single brand-blue glass card (`layer_1`, box
x 224..800 / y 316..708, 576×392, radius 100) around it. The 400 px soft-white
cloud silhouette is ~69% of the card width with ~15% padding on every side, so
it never touches or clips at the card border. The earlier orbit ring + rounded
plate double frame was removed to keep the composition to one card plus the
required circle background.

## Regenerate the poster and detail images

```sh
# Pillow is required; the repo .venv already has it (or create one with
# python3 -m venv .venv && .venv/bin/pip install pillow).
#
# Defaults composite the latest real JVM-rendered screens from store/screens/:
#   poster-2560x1440.jpg  <- real-stage-inhale-zh.png (left title / right stage)
#   detail-1.jpg           <- real-stage-inhale-zh.png (wide stage frame)
#   detail-2.jpg           <- real-settings-soundscape-zh.png (soundscape mix + bullets)
#   detail-3.jpg           <- real-journal-calendar-zh.png (calendar + bullets)
#   square-poster-1024.jpg <- store/icon-1024.jpg + 云息 / Cloudbreath
.venv/bin/python tools/make_poster.py
```

Optional overrides (any size; images are aspect-matched into their glass
frames, so the whole screen stays visible):

```sh
# Use a future real-headset capture for the poster and detail-1:
.venv/bin/python tools/make_poster.py --screenshot docs/screenshots/01-stage.png

# Or replace individual detail sources / copy:
.venv/bin/python tools/make_poster.py \
  --stage store/screens/real-stage-ready-zh.png \
  --settings store/screens/real-settings-soundscape-zh.png \
  --journal store/screens/real-journal-calendar-zh.png \
  --title "云息" --title-en "Cloudbreath"
```

The script uses the bundled OFL font `../tools/fonts/NotoSansSC-VF.ttf`
(Noto Sans SC, SIL OFL 1.1, license alongside the font) so Chinese title text
renders deterministically offline. Outputs are re-encoded below the 5 MiB limit
and checked for exact pixel dimensions.

## Regenerate the JVM-rendered real Compose screens (`store/screens/`)

The five `store/screens/real-*.png` images are **real Compose UI rendered on
the JVM**, not mock artwork and not hierarchy diagrams. The screenshot tests
live in `../app/src/test/kotlin/io/github/boulea7/cloudbreath/screenshot/`
(`StoreScreenScreenshotTest` + `StoreScreenFixtures`) and use:

- **Roborazzi 1.49.0** + **roborazzi-compose 1.49.0** to host and rasterize
  the real Compose trees;
- **Robolectric 4.18.1** with `app/src/test/resources/robolectric.properties`
  set to `graphicsMode=NATIVE` (the real Skia-backed graphics runtime — without
  it Roborazzi silently outputs its hierarchy-dump visualization);
- **androidx.test:core 1.6.1**;
- all four are `testImplementation` only and never reach the debug/release APK.

Roborazzi 1.8x was deliberately rejected: its Kotlin 2.3 metadata is
unreadable by this repo's Kotlin 2.1.20 compiler. The Test tasks open the JDK
21 modules Robolectric reflects on (`java.base/java.io`,
`java.base/java.lang`, `java.base/java.util` via `--add-opens`) and
`testOptions.unitTests.isIncludeAndroidResources = true` gives the tests the
merged manifest/resources. PNG dimensions are asserted by parsing the IHDR
chunk (BitmapFactory trips Robolectric's FileDescriptor interceptor on JDK 21).

The tests render the extracted inner content composables — `BreathStagePanel`
(the exact `MainPlanarWindow` panel tree: top bar, 440dp config panel, cloud
stage, phase/countdown, progress and CTA), `SettingsSubwindowContent` (the
360dp-wide right Subwindow, scrolled to the three-channel soundscape mix) and
`JournalWindowContent` (the independent `cloudbreath_journal` 760x960dp
window with the near-7-day trend card, compact 50dp calendar cells and a
150dp recent-records list). The Spatial-only hosts (`DefaultWindowContainer` / `WindowContainer`,
the `Subwindow` wrapper, the `Augment` status pill ornament,
`LocalSpatialNavigator` / haptic / audio CompositionLocals and the frame pump)
are not rendered; the production call sites and behavior are unchanged and the
extracted composables are the same trees inside the panels. Sample state is
built through the app's own `CloudbreathController` / `BreathSession` /
`BreathTimeline` / `JournalRepository` / `JournalStats` pipeline with an
injected clock and in-memory repository (no Android Context, no disk); every
action callback is an empty lambda. The journal fixture runs 22 real sessions
across 12 consecutive days ending today (metrics 12 streak / 137 minutes /
22 sessions / 4 December days), spanning calendar intensity tiers 1–4.

```sh
# First resolution needs the network once (the versions are already in the
# local Gradle cache from the sibling lamp-letters-xr pilot); afterwards add
# --offline. JDK 21 is required for Robolectric 4.18 on this machine.
JAVA_HOME=$HOME/.local/share/mise/installs/java/temurin-21 \
ANDROID_HOME=$HOME/Library/Android/sdk \
  ./gradlew --no-daemon :app:recordStoreScreens

# Equivalent full verification (also runs the 93 pure-JVM domain tests plus
# the 5 screenshot tests = 98 tests); screenshot PNGs then land under
# app/build/store-screens/ instead of the tracked store/screens/.
JAVA_HOME=$HOME/.local/share/mise/installs/java/temurin-21 \
ANDROID_HOME=$HOME/Library/Android/sdk \
  ./gradlew --offline assembleDebug testDebugUnitTest
```

The committed renders (xhdpi density 2.0, so dp panel sizes map to 2× pixels):

| File | Size (px) | Panel size from code | Screen |
| --- | --- | --- | --- |
| `store/screens/real-stage-ready-zh.png` | 2240×1360 | 1120×680dp (`AndroidManifest` `pico.spatial.windowcontainer.defaultsize=1120x680`; `CloudbreathTokens.MainWindowWidth/Height`) | Breathing main stage, first-launch READY, Chinese defaults (Resonant mode, Rain 40%) |
| `store/screens/real-stage-inhale-zh.png` | 2240×1360 | 1120×680dp | Same stage driven 2.8 s into the 4-7-8 inhale: 吸气 + countdown 2, expanded cloud, locked config, 剩余 04:58, 暂停/结束 |
| `store/screens/real-settings-soundscape-zh.png` | 720×1360 | 360×680dp (`CloudbreathTokens.SubwindowWidth=360`, `heightIn(max=680)`) | Settings Subwindow scrolled to 音景混音: Rain 45% / Forest birds 60% / Wind 35% with toggles and sliders |
| `store/screens/real-journal-calendar-zh.png` | 1520×1920 | 760×960dp (`Main.kt` `WindowContainerSize(760, 960)`; `CloudbreathTokens.JournalWidth/Height`; qualifier `w760dp-h960dp-xhdpi`) | Check-in journal second window: 12-day streak, 137 minutes, 22 sessions, 4 month days; new near-7-day trend card (7 bars, today brand blue, weekday labels), full six-week grid with bold `CheckBold` ticks / five tiers / today ring, legible disabled next-month arrow, and the first complete recent-record row in the first screen |
| `store/screens/real-stage-ready-en.png` | 2240×1360 | 1120×680dp | Main stage in English locale (Journal / Settings / Rhythm / Soundscape / Start) |

`tools/make_poster.py` composites these renders directly by default:
`real-stage-inhale-zh.png` feeds the wide poster and `detail-1.jpg`,
`real-settings-soundscape-zh.png` feeds `detail-2.jpg`, and
`real-journal-calendar-zh.png` feeds `detail-3.jpg`; the square poster uses
the generated `icon-1024.jpg`. Any render can be swapped via
`--stage` / `--settings` / `--journal` or `--screenshot` (the latter overrides
the stage for the poster and detail-1). The wiring follows the
lamp-letters-xr pilot (`tools/make_poster.py` reading `store/screens/real-*.png`).

## Before submission

1. The committed `poster-2560x1440.jpg`, `detail-1.jpg` … `detail-3.jpg` and
   `square-poster-1024.jpg` are composites of the JVM-rendered real screens in
   `store/screens/real-*.png` (see the regeneration sections above), not
   script-drawn mocks. When a PICO Space Pro is available, optionally replace
   the sources with real headset captures at 2560×1440 (pass them via
   `--screenshot` / `--stage` / `--settings` / `--journal`) and re-run the
   pipeline; the recommended narrative order is hook frame → core breathing
   flow (cloud + phase + countdown) → soundscape mix / settings → check-in
   calendar second window → completion panel → art/brand. A completion-panel
   screen can be added as `detail-4.jpg` and listed in `vibelab.yaml` (1–7
   detail images allowed).
2. Re-run the cloud source / icon / poster scripts after changing the brand
   accent or name.
3. Run `python3 -I tools/vibelab_check.py` from the repo root to validate the
   manifest, assets and project static rules. After a release build it
   auto-detects the APK and also runs the `zipalign -P 16` / ELF 16 KB alignment
   checks (or pass
   `--apk app/build/outputs/apk/release/app-release-unsigned.apk` explicitly).
