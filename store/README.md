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
| `detail-1.jpg` … `detail-6.jpg` | 2560×1440 JPG/PNG, ≤ 5 MiB each, 1–7 images | Detail screenshots, **required** (six real-screen composites: stage / soundscape / journal / journal companion bar / completion loop / accessibility settings) |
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
#   detail-3.jpg           <- real-journal-calendar-zh.png (calendar + trend + bullets)
#   detail-4.jpg           <- real-completion-zh.png (completion panel, wide frame)
#   detail-5.jpg           <- real-settings-top-zh.png (accessibility top + bullets)
#   detail-6.jpg           <- real-journal-companion-zh.png (live companion bar + calendar)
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
  --companion store/screens/real-journal-companion-zh.png \
  --title "云息" --title-en "Cloudbreath"
```

The script uses the bundled OFL font `../tools/fonts/NotoSansSC-VF.ttf`
(Noto Sans SC, SIL OFL 1.1, license alongside the font) so Chinese title text
renders deterministically offline. Outputs are re-encoded below the 5 MiB limit
and checked for exact pixel dimensions.

## Regenerate the JVM-rendered real Compose screens (`store/screens/`)

The eighteen `store/screens/real-*.png` images are **real Compose UI rendered on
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
(the exact `MainPlanarWindow` panel tree: top bar, 440dp config panel with
the 练习序列 group, cloud stage, phase/countdown, segment capsule, progress
and CTA), `CompletionPanel` (the real completion modal over the stage),
`SettingsSubwindowContent` (the 360dp-wide right Subwindow, either scrolled
to the three-channel soundscape mix or at the accessibility top) and
`JournalWindowContent` (the independent `cloudbreath_journal` 760x980dp
window with the fixed top live companion bar, the near-7-day trend card,
56dp-min / 60dp-hit calendar cells and a 150dp recent-records list; the
companion and empty shots use a 760x1160dp resized frame so the strip, full
calendar plus one complete record / the empty CTA stay unclipped after the
r4 cell and trend growth). The Spatial-only hosts (`DefaultWindowContainer` / `WindowContainer`,
the `Subwindow` wrapper, the `Augment` status pill ornament,
`LocalSpatialNavigator` / haptic / audio CompositionLocals and the frame pump)
are not rendered; the production call sites and behavior are unchanged and the
extracted composables are the same trees inside the panels. Sample state is
built through the app's own `CloudbreathController` / `BreathSession` /
`BreathTimeline` / `JournalRepository` / `JournalStats` pipeline with an
injected clock and in-memory repository (no Android Context, no disk); every
action callback is an empty lambda. Fixtures cover first-launch READY (zh/en),
a mid-inhale 4-7-8 session, the bedtime sequence at segment 2/2, a paused
frame, the natural-completion panel after three real sessions (3-day streak /
13 minutes / 3 month days on the fixed 2026-12-04 machine date), the
accessibility settings top (opaque glass + Large text + reduced motion), an
empty journal, the journal fixture running 22 real sessions across 12
consecutive days ending today (metrics 12 streak / 137 minutes /
22 sessions / 4 December days), spanning calendar intensity tiers 1–4, and
the same journal plus a live 4-7-8 inhale for the companion-bar frame. The
phase→吸/停/呼 mapping is additionally covered by
`app/src/test/kotlin/.../ui/BreathCompanionMappingTest.kt` (7 pure JVM tests).
The expanded matrix adds the English Safety-notes and English empty-journal
frames, the 1.3x largest-text READY stage and journal frames, the first-run
onboarding frame and the today day-detail frame (the last via the
`JournalWindowContent(initialSelectedDayKey = …)` test seam);
`JournalRecentRecordCopyTest` pins the bilingual program/mode subtitle and the
`JournalStats` day-group/filter tests cover same-day ordering and cross-month
keys.

```sh
# First resolution needs the network once (the versions are already in the
# local Gradle cache from the sibling lamp-letters-xr pilot); afterwards add
# --offline. JDK 21 is required for Robolectric 4.18 on this machine.
JAVA_HOME=$HOME/.local/share/mise/installs/java/temurin-21 \
ANDROID_HOME=$HOME/Library/Android/sdk \
  ./gradlew --no-daemon :app:recordStoreScreens

# Equivalent full verification (also runs the 145 pure-JVM core/state/ui/i18n
# tests plus the 18 screenshot tests = 163 tests); screenshot PNGs then land
# under app/build/store-screens/ instead of the tracked store/screens/.
JAVA_HOME=$HOME/.local/share/mise/installs/java/temurin-21 \
ANDROID_HOME=$HOME/Library/Android/sdk \
  ./gradlew --offline assembleDebug testDebugUnitTest
```

The committed renders (xhdpi density 2.0, so dp panel sizes map to 2× pixels;
all eighteen are regenerated by `:app:recordStoreScreens`; renders whose source
tree did not change stay byte-identical across re-runs):

| File | Size (px) | Panel size from code | Screen |
| --- | --- | --- | --- |
| `store/screens/real-stage-ready-zh.png` | 2240×1360 | 1120×680dp (`AndroidManifest` `pico.spatial.windowcontainer.defaultsize=1120x680`; `CloudbreathTokens.MainWindowWidth/Height`) | Breathing main stage, first-launch READY, Chinese defaults (Resonant mode, Rain 40%); top config group 练习序列 shows all five two-line program chips in a 3+2 `FlowRow` grid (睡前放松 / 快速重置 / 深度睡眠 / 考前镇定 / 专注准备) and the duration row offers five tiers 3/5/10/15/20 as compact chips; the 提示音 switch + cue volume share one compact glass row pinned as the ConfigPanel footer (visible at scroll=0), with a subtle bottom fade on the scroll column; cloud base uses the feathered radial soft shadow |
| `store/screens/real-stage-inhale-zh.png` | 2240×1360 | 1120×680dp | Same stage driven 2.8 s into the 4-7-8 inhale: 吸气 + countdown 2, expanded cloud, locked config, 剩余 04:58, 暂停/结束 |
| `store/screens/real-stage-program-zh.png` | 2240×1360 | 1120×680dp | Bedtime sequence at 182.8 s (past the 180 s boundary): selected blue 睡前放松 card with 8 分钟 and the sequence line 共振 3 分钟 → 4-7-8 5 分钟; stage capsule 序列 2/2 · 4-7-8 呼吸; 吸气 + countdown 2; cloud expanded |
| `store/screens/real-stage-deep-sleep-zh.png` | 2240×1360 | 1120×680dp (qualifier `w1120dp-h680dp-xhdpi`) | READY stage with the 15-minute 深度睡眠 sequence selected via the real controller fixture: the 深度睡眠 chip is solid brand blue with 15 分钟, the 3+2 grid shows all five program names unclipped, the sequence caption reads 共振 5 分钟 → 4-7-8 10 分钟 and the program-driven hint 序列模式下节律与时长由序列自动安排 sits under it; while a program is selected the three rhythm cards and five duration chips show no manual check (the program chip is the single selection truth), so the old contradictory blue 共振 card + blue 5 分钟 chip are gone |
| `store/screens/real-stage-onboarding-zh.png` | 2240×1360 | 1120×680dp (`StoreScreenFixtures.onboardingController`, `onboardingSeen=false`) | First-run three-step guide over the dimmed stage: 560dp GlassElevated card with title 开始第一次呼吸, three numbered brand-blue circles with the rhythm / start / journal steps, the controller/Space/1-2-3 input hint, the non-medical safety line 练习中如头晕或不适，请立即停止。云息不是医疗设备。, and the full-width 开始第一次练习 (Accent) / 先自己看看 (GlassControl) actions; the warm Scrim consumes taps without closing |
| `store/screens/real-stage-paused-zh.png` | 2240×1360 | 1120×680dp | The same mid-inhale 4-7-8 frame frozen by pause: 已暂停 badge over the cloud, frozen 吸气 / 2 and 捏合云团继续 hint, primary CTA becomes 继续 |
| `store/screens/real-completion-zh.png` | 2240×1360 | 1120×680dp | Real `CompletionPanel` (with scrim) over the stage after three controller-driven sessions (2 days ago Resonant 3 min, yesterday Box 5 min, today 4-7-8 5 min): 本次练习完成, 4-7-8 呼吸 · 5 分钟, stats 3 连续天数 / 13 累计分钟 / 3 本月打卡, 再来一次 / 查看打卡日历 / 返回 |
| `store/screens/real-stage-ready-en.png` | 2240×1360 | 1120×680dp | Main stage in English locale (Journal / Settings / Guided sequences with Wind-down / Quick reset / Deep sleep / Exam calm / Focus prep in the 3+2 grid, Duration 3/5/10/15/20, Rhythm / Soundscape / Start); English chip labels stay inside their cards without overflow |
| `store/screens/real-settings-soundscape-zh.png` | 720×1360 | 360×680dp (`CloudbreathTokens.SubwindowWidth=360`, `heightIn(max=680)`) | Settings Subwindow scrolled to 音景混音 (scroll offset retuned after the replay row was added): the divider + section label and all three channel blocks are fully framed — Rain 45% / Forest birds 60% / Wind 35%, each with its enabled toggle, icon, percentage and complete slider |
| `store/screens/real-settings-top-zh.png` | 720×1660 | 360×830dp (qualifier `w360dp-h830dp-xhdpi`; `SettingsSubwindowContent(panelMaxHeight = 830.dp)` capture seam matches the taller frame) | Settings top in the accessibility state (Large text scale 1.15): 标题/关闭 (warm GlassControl + warm ink, same language as the journal close), 语言 with 简体中文 selected over English, 减少透明度 on (opaque solid GlassElevated), 字号 大 selected among 标准/大/特大, 减少动效 on, 触觉反馈 on, the full-width GlassControl 重新查看首次引导 replay button, and the complete 相位提示音 switch + 提示音音量 row (speaker icon, 35% slider) with clean card padding below. The originally specified 360×720 frame (720×1440) still clipped the cue-volume row: every row carries a 60dp hit minimum and the Large step makes the chain ~820dp tall, and the production panel self-caps at 680dp; the 830dp retune follows the same height-growth precedent as the 1160dp journal frames. The soundscape-mix / privacy-safety / clear-data / about rows stay in the scroll column below |
| `store/screens/real-settings-safety-en.png` | 720×1360 | 360×680dp (`SETTINGS_QUALIFIERS`; English locale, initial scroll 2600px over-max and clamped to the content max) | Settings Subwindow in English framed at the bottom of the scroll column: the Data & privacy paragraph, the `Safety notes` label and the FULL non-medical `safetyNoteFull` paragraph (all eight lines, ending `consult a qualified clinician first.`) wrap inside the 624px content column without truncation, the warm DangerSurface `Clear all check-in data` button is complete, and the About block (`Cloudbreath · v0.1.0`, MIT/CC0 license) follows; the target safety copy and action are fully visible with no half-cut glyph |
| `store/screens/real-journal-calendar-zh.png` | 1520×1960 | 760×980dp (`Main.kt` `WindowContainerSize(760, 980)`; `CloudbreathTokens.JournalWidth/Height`; qualifier `w760dp-h980dp-xhdpi`) | Check-in journal second window: 12-day streak, 137 minutes, 22 sessions, 4 month days; trend card titled 近 7 天练习（分钟） with seven bars (today brand blue, peak 30 分钟 and today 5 分钟 value slots above the bars, 1dp warm baseline, rounded zero placeholders), full six-week grid with bold `CheckBold` ticks / five tiers / today gradient ring + 6dp accent corner dot; cells are 56dp-min visual with 60dp hover/hit targets and recorded days are drillable; the next-month arrow at the current month renders full-opacity TextMuted on opaque #F1EDE3 (contrast ~5.1:1) instead of the old near-invisible disabled fade; the title close is a warm GlassControl button; the first complete recent-record row is at the fold with the soft bottom fade |
| `store/screens/real-journal-companion-zh.png` | 1520×2320 | 760×1160dp (same `cloudbreath_journal` container, resized via `ContainerResizeType.Automatic`; qualifier `w760dp-h1160dp-xhdpi`; retuned from 1040 after the r4 cell/trend growth) | Same 12-day journal fixture plus a live 4-7-8 session parked 2.8 s into inhale (captured with `reduceMotion=true` so the static JVM frame settles): the fixed top 实时呼吸伴侣条 shows the merged state cluster (cloud mark, 吸气, 2 秒, 70% phase-progress bar) from the shared `CloudbreathController.frame`, and its tail carries a solid brand-blue 60dp-hit `IconButton` with the white PlayerPause glyph (RUNNING -> pause; PAUSED swaps to PlayerPlay + 继续 semantics) wired to the same controller; the taller frame keeps the full calendar (with the new 60dp cells / today dot / trend values) and one complete recent record (`12月4日` / `4-7-8 呼吸 · 5 分钟` / `✓ 自然完成`) with the next row under the soft bottom fade (detail-6 source) |
| `store/screens/real-journal-empty-zh.png` | 1520×2320 | 760×1160dp (qualifier `w760dp-h1160dp-xhdpi`; the taller frame fits the empty card's copy plus the primary CTA without clipping after the r4 layout growth) | Fresh controller with no sessions: four zero metrics, the unit-bearing trend title 近 7 天练习（分钟）, seven 6dp rounded 20% TextMuted zero placeholders on the warm baseline with weekday labels and a `0` value on the today slot, empty current-month grid with today ring + accent dot and the legible muted next arrow, and the empty-state card with the localized r3 copy 还没有打卡记录。完成一次练习后，这里会出现练习日期、节律与时长。 plus a primary brand-blue CTA 开始第一次呼吸 (`Button` + `spatialHitTarget`, calls `controller.startSession()`) |
| `store/screens/real-journal-empty-en.png` | 1520×2320 | 760×1160dp (`JOURNAL_EMPTY_QUALIFIERS`, English locale) | Same empty journal in English: `Check-in journal` / `Recent sessions`, trend title `Last 7 days (minutes)`, English weekday headers Mon–Sun, empty-state copy and the `Start your first breath` CTA; all English strings stay inside their containers |
| `store/screens/real-stage-ready-large-zh.png` | 2240×1360 | 1120×680dp (`STAGE_QUALIFIERS`; `textScale = TEXT_SCALE_LARGER` 1.3x; fixture sets reduceMotion for a deterministic static cloud) | First-launch READY Chinese stage at the largest text step: brand bar, all five 练习序列 program chips in the 3+2 grid with their minute captions, all three 节律 mode cards (共振 selected), the stage hint + cloud and the primary 开始 button; the pinned 提示音 compact footer row (switch + 35% slider) stays fully visible at scroll=0; 1.3x text has no overlap with chips/cards/sliders, and the 时长 tiers + soundscape block remain reachable in the config scroll column |
| `store/screens/real-journal-calendar-large-zh.png` | 1520×2320 | 760×1160dp (`JOURNAL_LARGE_QUALIFIERS`, taller so the 「最近记录」 heading is not cut at the fold; seeded 12-day journal, `textScale = 1.3`) | The journal at the largest text step in the production 980dp window: metric numbers/labels, the unit-bearing trend title + scaled peak/today value slots and weekday labels, the complete six-week calendar with scaled headers/day numbers/checks and the today ring + dot; no overlapping text and the calendar card is fully rounded; the 最近记录 header reaches the soft bottom fade (the ellipsized recent-row subtitle is exercised in the normal-scale `real-journal-calendar-zh.png` row) |
| `store/screens/real-journal-day-detail-zh.png` | 1520×1960 | 760×980dp (`JOURNAL_QUALIFIERS`; `JournalCaptureHost(initialSelectedDayKey = today)`) | The journal with the today day-detail card open through the test seam: warm `Scrim` over the calendar, a 560dp GlassElevated card centered with `12月4日` title + warm GlassControl `关闭` button, listing today's real seeded CheckIn (`4-7-8 呼吸 · 5 分钟` + `自然完成` tag via `recentRecordSubtitle`); scrim tap and close clear the selection in production |

The cloud lighting was reworked to match the store icon cloud source
(`tools/make_cloud_source.py`): the body uses a three-stage vertical gradient
(`CloudWhiteTop` #FFFFFF → `CloudWhiteMid` #F4F8FF → `CloudWhiteBottom`
#E9F0FC), the three upper-left puff highlights are larger/stronger with a faint
#C9D8FF bounce on the right lobe, the rim is three layers (6dp CloudRim 10%
outer glow, 2dp 16% mid edge, 1.2dp asymmetric White-0.9 → CloudRim-0.22
gradient stroke) instead of one uniform 1.4dp outline, and the ground shadow is
a neutral warm-grey `CloudContactShade` #5E5240 radial core (alpha
0.16/0.05/0, `scaleY=0.30`, radius 30) plus a fainter cool-blue reflection
ellipse (CloudShade 8%, radius 34, `scaleY=0.28`) — the old blue "water
puddle" is gone. In READY with reduced motion off the cloud runs a decorative
10.9 s resonant-style preview breath (`BreathMotion.readyPreviewScale`
0.92–1.00 / `readyPreviewGlow` 0.62–0.85, unit-tested); reduced motion and
COMPLETED keep the static 0.92 / 0.72 idle pose. All cloud-bearing renders
(ready zh/en, onboarding, inhale, paused, program, deep-sleep, completion)
were re-recorded with the new lighting.

`tools/make_poster.py` composites these renders directly by default:
`real-stage-inhale-zh.png` feeds the wide poster and `detail-1.jpg`,
`real-settings-soundscape-zh.png` feeds `detail-2.jpg`,
`real-journal-calendar-zh.png` feeds `detail-3.jpg` (side layout, frame left),
`real-completion-zh.png` feeds `detail-4.jpg` (wide caption-band layout),
`real-settings-top-zh.png` feeds `detail-5.jpg` (side layout, frame right with
the accessibility bullets), and `real-journal-companion-zh.png` feeds
`detail-6.jpg` (side layout, frame right with the multi-window companion
bullets); the square poster uses the generated `icon-1024.jpg`. Any render
can be swapped via `--stage` / `--settings` / `--journal` / `--companion` /
`--completion` / `--settings-top` or `--screenshot` (the latter overrides the
stage for the poster and detail-1); `--out-dir` may point outside the repo
root (the final path log falls back to the absolute path). The wiring follows
the lamp-letters-xr pilot (`tools/make_poster.py` reading `store/screens/real-*.png`).

## Before submission

1. The committed `poster-2560x1440.jpg`, `detail-1.jpg` … `detail-6.jpg` and
   `square-poster-1024.jpg` are composites of the JVM-rendered real screens in
   `store/screens/real-*.png` (see the regeneration sections above), not
   script-drawn mocks. `detail-4.jpg` is the real completion-panel render
   (`real-completion-zh.png`, `make_detail_wide`), `detail-5.jpg` is the real
   accessibility settings top (`real-settings-top-zh.png`,
   `make_detail_side` with the four accessibility bullets) and `detail-6.jpg`
   is the real journal window with the live companion bar
   (`real-journal-companion-zh.png`, `make_detail_side` with the four
   multi-window bullets); all six are listed in `vibelab.yaml` (1–7 detail
   images allowed). When a PICO Space Pro is available, optionally replace the
   sources with real headset captures at 2560×1440 (pass them via
   `--screenshot` / `--stage` / `--settings` / `--journal` / `--companion` /
   `--completion` / `--settings-top`) and re-run the pipeline; the recommended
   narrative order is hook frame → core breathing flow (cloud + phase +
   countdown + sequence switch + above-the-fold cue row) → soundscape /
   settings accessibility → check-in journal (trend + calendar) → live
   companion bar across windows → completion panel.
2. Re-run the cloud source / icon / poster scripts after changing the brand
   accent or name.
3. Run `python3 -I tools/vibelab_check.py` from the repo root to validate the
   manifest, assets and project static rules. After a release build it
   auto-detects the APK and also runs the `zipalign -P 16` / ELF 16 KB alignment
   checks (or pass
   `--apk app/build/outputs/apk/release/app-release-unsigned.apk` explicitly).
