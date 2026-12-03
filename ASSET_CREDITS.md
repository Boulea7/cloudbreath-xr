# 素材致谢与许可 / Asset Credits

云息 Cloudbreath 完全离线分发，所有随 APK 打包的音频均为 **CC0 1.0（Public Domain Dedication）** 素材，
逐文件从本机 CC0 素材库 `~/Developer/Personal/pico-asset-library`（其 `audio/manifest.json` 记录了
文件级许可与来源）复制并核对校验和。复制日期：**2026-12-04**。

CC0 无法定署名义务；按素材库 `CATALOG.md` 的建议，在此逐条致谢作者与来源。
本仓库代码以 [MIT License](LICENSE) 发布；应用内图标（云品牌标、日历、雨滴、鸟鸣、风等）为仓库内
原创单色矢量（`app/src/main/kotlin/io/github/boulea7/cloudbreath/ui/CloudIcons.kt`）。
启动器与商店图标管线全部基于同一个原创云标：`tools/make_cloud_source.py` 把
`CloudbreathIcons.CloudBrand` 的贝塞尔路径栅格化为 1024×1024 透明源图
`store/source/icon-source-1024.png`（约 400 px 宽的发光柔白云团，带 #4A63E8
底部淡 shade 与白/蓝柔光晕）；随后
`tools/make_icon.py --accent '#4A63E8'` 生成品牌蓝玻璃卡片中层并由该源图生成
`store/icon-1024.jpg`、
`app/src/main/res/mipmap-xxxhdpi/ic_spatial_launcher.png`、R1001 三层图标
（`drawable/icon_3d_layer_{0,1,2}.png`）、SDF 深度掩码与 `values/drawables_3d.xml`，
并通过 `tools/make_icon.py --check` 的内切圆 alpha=255 红线校验。
`store/poster-2560x1440.jpg`、`store/detail-1.jpg` … `store/detail-3.jpg` 与
`store/square-poster-1024.jpg` 由 `tools/make_poster.py` 合成：海报与详情图的
界面部分取自 Roborazzi/Robolectric 在 JVM 上渲染的真实 Compose 截图
（`store/screens/real-*.png`，测试见 `app/src/test/.../screenshot/`），
文字使用内置 OFL 字体（`tools/fonts/NotoSansSC-VF.ttf`，Noto Sans SC，
SIL OFL 1.1），方海报使用上述云图标。上述脚本与生成图均不包含
vibelab-starter 的 Hello Space 占位标，也不再包含脚本手绘的界面 mock
（见 `store/README.md`）。

**未复制任何 CC-BY / OGA-BY 等带署名义务的文件**（素材库中 Packsmithy、Gregor Quendel、
Eric Matyas、Brylie Christopher Oxley 等署名组均未使用）。三套音景均可独立开关、独立音量并任意混音。

## 音频文件清单（`app/src/main/assets/audio/`）

| 仓库内路径 | 用途 | 原始文件 / 来源 | 作者 | 许可 | 大小 |
| --- | --- | --- | --- | --- | --- |
| `ambient_rain.ogg` | 雨音景循环（默认开启，音量 40%） | OpenGameArt 包「30 CC0 SFX Loops」中的 `rain.ogg`；https://opengameart.org/content/30-cc0-sfx-loops | rubberduck（OpenGameArt） | [CC0-1.0](https://creativecommons.org/publicdomain/zero/1.0/) | 189,015 B |
| `ambient_birds.ogg` | 森林鸟鸣音景循环（默认关闭，音量 50%） | Freesound #427085 `427085_black-river-phonogram_forest-birds-singing_hq.ogg`；https://freesound.org/people/Black_River_Phonogram/sounds/427085/ | Black_River_Phonogram | [CC0-1.0](https://creativecommons.org/publicdomain/zero/1.0/) | 519,677 B |
| `ambient_wind.ogg` | 风音景循环（文件名标注 loopable；默认关闭，音量 50%） | Freesound #638434 `638434_the-isot-is-back_cold-howling-wind-breeze-loopable_hq.ogg`；https://freesound.org/people/The_Isot_is_Back/sounds/638434/ | The_Isot_is_Back | [CC0-1.0](https://creativecommons.org/publicdomain/zero/1.0/) | 447,600 B |
| `cue_bell.ogg` | 呼吸相位切换轻柔钟声（受「相位提示音」开关与音量控制，默认音量 35%） | Freesound #846674 `846674_nikoletb_little-bell_hq.ogg`（Little bell）；https://freesound.org/people/NikoletB/sounds/846674/ | NikoletB | [CC0-1.0](https://creativecommons.org/publicdomain/zero/1.0/) | 134,784 B |
| `complete_jingle.ogg` | 自然完成练习时的完成轻音 | Freesound #619840 `619840_cogfirestudios_achievement-accomplish-jingle-app-ui_hq.ogg`（Achievement / Accomplish jingle app UI）；https://freesound.org/people/CogFireStudios/sounds/619840/ | CogFireStudios | [CC0-1.0](https://creativecommons.org/publicdomain/zero/1.0/) | 39,483 B |

音频总量约 1.33 MiB（目标 < 2 MB，单文件 ≤ 1 MB）。所有 `.ogg` 已在
`app/build.gradle.kts` 的 `androidResources.noCompress` 中声明，以 `Stored` 方式打包，
供 `MediaPlayer` / `AssetFileDescriptor` 直接读取。

## 系统音效（非打包素材）

UI 提交反馈（选择 / 点击 / 关闭 / 成功）使用 PICO Spatial SDK 的系统音效
`com.pico.spatial.ui.platform.SpatialAudioEffectPlayer.playSystem(SpatialSoundEffect.*)`，
由 PICO OS 6 系统提供，不属于本仓库分发的音频文件。

## 备选素材（未入库）

- 森林鸟鸣备选：`audio/opengameart/garden-birds/choco-birds-forest-320kbps.ogg`
  （OpenGameArt「Choco birds forest 2023」，CC0-1.0，2,195,621 B）。因单文件超过 1 MB
  目标且主选 Freesound #427085 已满足质量与循环需求，未复制入库；若真机听感需要替换，
  按本表格式登记后放入 `app/src/main/assets/audio/` 并更新 `AmbientMixer` 路径。
