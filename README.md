# 云息 · Cloudbreath

一款面向 **PICO Space Pro（PICO OS 6）与 Vibe Lab / PICO Space Program** 的完全离线
空间呼吸练习应用（Kotlin + PICO Spatial SDK 6.3.4 Spatial Compose）。

> 路演与评审套件：[docs/ROADSHOW.md](docs/ROADSHOW.md) 提供 0:00–3:00 三分钟分镜表、
> 头显内 15 步操作手册（每步含评委所见与代码依据，附注视/捏合失败时的手柄与键盘兜底）、
> 官方评分维度（创新/界面视觉/交互体验/功能设计/完成度/路演）到代码与物料的对照表，
> 以及 8 个评委问答（含已知局限）。

## 核心亮点

一朵原创 Canvas 绘制的发光柔白云团悬浮在主窗口中央，按三种经核验的呼吸节律缩放与明暗变化：

- **4-7-8 呼吸**：吸 4s → 屏 7s → 呼 8s（周期 19s）
- **方块呼吸 Box**：吸 / 屏 / 呼 / 屏各 4s（周期 16s）
- **共振呼吸 Resonant**：吸 5.5s → 呼 5.4s（周期 10.9s，约 5.5 次/分，默认模式）
- **练习序列（无语音）**：由上述三种已核验节律组合成五个自动换节律程序——「睡前放松」（共振 3 分钟 → 4-7-8 5 分钟，共 8 分钟）、「快速重置」（方块 3 分钟 → 4-7-8 3 分钟，共 6 分钟）、「深度睡眠」（共振 5 分钟 → 4-7-8 10 分钟，共 15 分钟）、「考前镇定」（4-7-8 2 分钟 → 方块 3 分钟，共 5 分钟）与「专注准备」（方块 5 分钟单段）；配置面板以 3+2 FlowRow 网格展示五张两行序列卡，特大字号自动换行不裁切；会话按累计时间的半开分段边界自动切换节律，舞台底部显示「序列 i/n · 当前节律」胶囊，打卡记录携带 `programId`，「再来一次」重放同一序列

配套节律提示文字与倒计时、可选轻柔钟声、三套可混音的 CC0 空间音景（雨 / 森林鸟鸣 / 风，
独立开关与音量）、3 / 5 / 10 / 15 / 20 分钟五档计时、注视云团 + 捏合开始/暂停（也支持手柄扳机与
Space/Enter、数字键 1/2/3、C/S/Esc）。主窗口左侧配置面板底部把「提示音」开关与音量
合并为固定紧凑行，默认 1120×680 首屏无需滚动即可见，配置滚动区带 subtle 底部淡入。
练习完成自动打卡；独立第二窗口
`cloudbreath_journal`（默认 760×980 dp）顶部有一条 slim「实时呼吸伴侣条」，与主窗口
共享同一个 `CloudbreathController` 状态源，实时镜像 吸/停/呼 相位、本阶段剩余秒数、
相位进度与脉冲云点（暂停时冻结；READY/完成时隐藏）；条尾的品牌蓝按钮可直接暂停/继续
同一练习（glyph 与 contentDescription 随 RUNNING/PAUSED 切换），空日历记录卡内的
「开始第一次呼吸」主按钮可从日历窗启动练习，日历窗内焦点不在控件上时按 Space 也可
全局切换；窗口内另提供近 7 天练习趋势柱卡、
月历打卡（五档强度、粗对勾、今天标记）、连续天数、累计分钟 / 次数、本月天数与最近记录，
与主窗口共享同一个状态控制器，打卡与控制动作在两窗口间实时联动。

**离线、无账号、无数据收集、不申请 INTERNET 或任何运行时敏感权限**；设置存
`SharedPreferences("cloudbreath_settings")`，打卡数据以 `org.json` + 原子文件写存于
应用私有目录 `filesDir/cloudbreath/journal.json`（含 `.bak` 备份与损坏隔离恢复）。

视觉为白色液态玻璃主题（暖奶白玻璃面、1dp 渐变反光边、暖墨文字、柔雾云蓝强调色），
令牌集中在 `app/src/main/kotlin/io/github/boulea7/cloudbreath/tokens/CloudbreathTokens.kt`；
支持减少透明度（纯白实底）、三档字号、减少动效、关闭触觉与提示音；所有可点区域 ≥ 60dp，
无黑色/深灰实色描边、无 emoji 图标。默认简体中文，可即时切换 English。

## 截图与商店物料

横版主海报与六张详情图由 `tools/make_poster.py` 把**真实 Compose 界面**
（Roborazzi/Robolectric 在 JVM 上渲染的 `store/screens/real-*.png`，与真机
同一套 Compose 树、颜色、圆角与文案令牌）按左标题右界面版式合成，文字使用
随仓 OFL Noto Sans SC；商店图标由 `tools/make_icon.py` 基于原创云标
（与应用内 `CloudbreathIcons.CloudBrand` 同一条贝塞尔路径）生成。

| 横版主海报 `store/poster-2560x1440.jpg`（2560×1440） | Space Program 方海报 `store/square-poster-1024.jpg`（1024×1024） |
| --- | --- |
| ![云息 Cloudbreath 横版主海报](store/poster-2560x1440.jpg) | ![云息 Cloudbreath 方海报](store/square-poster-1024.jpg) |

详情图（均为 2560×1440，真实界面合成）：

| `store/detail-1.jpg` 呼吸舞台（4-7-8 吸气进行中） | `store/detail-2.jpg` 音景混音 · 三通道 CC0 | `store/detail-3.jpg` 打卡日历第二窗口（近 7 天趋势） |
| --- | --- | --- |
| ![云息详情图：空间呼吸舞台](store/detail-1.jpg) | ![云息详情图：音景混音设置](store/detail-2.jpg) | ![云息详情图：打卡日历](store/detail-3.jpg) |

| `store/detail-4.jpg` 完成闭环 · 自动打卡与成长统计 | `store/detail-5.jpg` 无障碍设置 · 中英 / 字号 / 透明度 / 动效 | `store/detail-6.jpg` 打卡日历 · 顶部实时呼吸伴侣条 |
| --- | --- | --- |
| ![云息详情图：完成面板](store/detail-4.jpg) | ![云息详情图：无障碍设置](store/detail-5.jpg) | ![云息详情图：日历伴侣条](store/detail-6.jpg) |

商店图标 `store/icon-1024.jpg`（1024×1024，品牌蓝玻璃卡片 + 居中留白的发光柔白云团，
单一卡片框架；包内另有 PXRC-Package-R1001 三层图标与 SDF 深度掩码）：

![云息 Cloudbreath 应用图标](store/icon-1024.jpg)

**可选真机补拍**：现有商店图已使用 JVM 渲染的真实 Compose 界面；若日后在
PICO Space Pro（PICO OS 6）上补拍 2560×1440、JPG/PNG、单张 ≤5 MiB 的真机
截屏，可放入 `docs/screenshots/` 并通过 `tools/make_poster.py --screenshot`
/ `--stage` / `--settings` / `--journal` 替换对应来源后重跑管线：

- [ ] `docs/screenshots/01-stage.png` — 主窗口呼吸舞台：柔白云团、相位文字与 44sp 倒计时
- [ ] `docs/screenshots/02-patterns-sound.png` — 三种节律、3/5/10/15/20 分钟五档时长与三通道 CC0 音景混音
- [ ] `docs/screenshots/03-journal.png` — 第二窗口打卡日历：五档月历强度格、连续天数与累计统计
- [ ] `docs/screenshots/04-complete.png` — 完成面板与自动打卡反馈
- [ ] `docs/screenshots/05-settings.png` — 设置：中英切换、三档字号、减少动效、数据与隐私说明

物料生成与校验流程见 [store/README.md](store/README.md)。

## 屏幕清单

| 窗口 / 表面 | 内容 |
| --- | --- |
| 主窗口 `MainPlanarWindow`（默认 1120×680 dp，`Form.Planar`） | 顶部品牌与「打卡日历 / 语言 / 设置」；左侧配置面板：可滚动列含顶部「练习序列」组（睡前放松 / 快速重置 / 深度睡眠 / 考前镇定 / 专注准备五张序列卡，3+2 FlowRow 网格 + 选中序列文案）、三模式卡、3/5/10/15/20 五档时长 FlowRow 芯片（默认一行、特大字号换行）、音景 无/雨/鸟鸣/风 分段与所选通道音量（滚动区底部有 subtle 淡入），面板底部固定紧凑「提示音」开关 + 音量行（首屏 scroll=0 即可见）；中央云舞台（Canvas 云、相位名、44sp 倒计时、序列分段胶囊、暂停徽标、剩余 mm:ss、总进度条、周期数）；主 CTA（开始/暂停/继续）与「结束」；底部 `Augment` 状态胶囊 + 语言快切 |
| 结束确认卡（主窗口内模态） | 「结束本次练习？已练习 mm:ss，将记入打卡」；「继续练习」（主）与「结束并记录」（柔红语义面，24dp 间距） |
| 完成面板（主窗口内模态） | 自然完成 / 提前记录文案、模式与时长（或实际秒数）、连续天数 / 累计分钟 / 本月天数；「再来一次」「查看打卡日历」「返回」 |
| 第二窗口 `cloudbreath_journal`（默认 760×980 dp，独立 `WindowContainer`） | 顶部固定 slim「实时呼吸伴侣条」（脉冲云点 + 吸/停/呼相位 + 剩余秒数 + 相位进度，读共享 `controller.frame`，无会话时隐藏；条尾品牌蓝 `IconButton` 随 RUNNING/PAUSED 切换 PlayerPause/PlayerPlay glyph 与暂停/继续语义，可跨窗控制同一练习，独立可聚焦语义节点）；标题 + 关闭；四个大数字指标；近 7 天练习分钟趋势柱卡（今天为品牌蓝、零值日发丝占位、每柱语义描述）；周一起始 6×7 月历（五档云蓝强度、粗对勾 + 填充 + 日期数字、今天渐变 rim、可翻历史月不可翻未来、禁用下月箭头清晰可辨）；最近 20 条 `LazyColumn` 记录与空状态（空记录卡内居中「开始第一次呼吸」主色 CTA，直接 `startSession()`） |
| 设置 `Subwindow`（右侧 360dp） | 语言、减少透明度、字号三档、减少动效、触觉、提示音开关/音量、三音景通道音量、数据与隐私说明、清空全部打卡（二次确认）、关于（版本 / MIT / CC0 致谢） |
| `Augment` 底部胶囊 | 状态文案（准备就绪 / 练习中 mm:ss / 已暂停 / 已打卡）+ 语言快捷切换 |
| 恢复提示条 | journal 主文件损坏从备份恢复 / 隔离重置 / 高版本 schema 只读错误 |

## 关键交互

- **注视云团捏合**（或射线 + 扳机、Space/Enter）等价切换 开始 → 暂停 → 继续；云形变是
  引擎相位进度的纯函数（`BreathMotion`），暂停冻结不跳变，切后台回来按墙钟增量正确结算。
- 会话中模式 / 时长锁定并提示「下次练习生效」；音景混音可实时调整。
- 自然计时到点：写 `completed=true` 打卡、淡出音景、播 CC0 完成音 + 成功触觉、弹完成面板。
- 提前结束需确认；活跃时长 ≥ 60 秒才点亮日历日，不足 60 秒保留记录但不计分钟 / 连续。
- Android 13+ 返回（含手柄 B/Y、Esc）优先级：清空确认 → 结束确认 → 设置 Subwindow →
  进行中会话的结束确认 → 完成面板 → READY → 关闭应用；日历窗内 Esc/C 关闭。
- 多窗口：主窗口按钮经 `LocalSpatialNavigator.openWindowContainer("cloudbreath_journal", …)`
  打开；窗口稳定 id 单例；第二窗口与主窗口共享同一个 `CloudbreathController`——日历窗
  不仅订阅 `journalView` 实时同步打卡，伴侣条尾部暂停/继续按钮、空日历「开始第一次呼吸」
  CTA 与 bubble 阶段 Space 还能反向控制同一会话（开始/暂停/继续），真机路径带触觉与
  选择音反馈，JVM 截图宿主直接传控制器 lambda。

## 工程结构

```
app/src/main/kotlin/io/github/boulea7/cloudbreath/
  core/        纯 Kotlin 领域逻辑（无 Android 依赖，JVM 单测覆盖）
               BreathPatterns / BreathTimeline / BreathSession / BreathMotion
               CheckIn / CloudbreathCalendar / Clock / CloudbreathSettings
               JournalCodec / JournalStore / JournalRepository / JournalStats
  audio/       AmbientMixer（三循环 MediaPlayer + 提示/完成音，淡入淡出，全防御）
  state/       CloudbreathController（单例：设置、journal 快照、会话、覆盖层、返回链）
  platform/    SpatialApplication / LaunchActivity（OnBackInvoked）/ SettingsPrefs
  spatial/     ZeroHoverBuzz 触觉配置、SpatialHapticFeedback、系统音效 helper
  tokens/      CloudbreathTokens（颜色/圆角/间距/字号/反光边/日历档位 + glass/hit 修饰）
  i18n/        CloudbreathStrings（中英双语数据类）
  ui/          BreathStageScreen / BreathCompanionBar / JournalWindow /
               SettingsSubwindow / CloudCanvas（原创云）/ CloudIcons（原创矢量）/ CloudControls / Overlays
app/src/main/assets/audio/  5 个 CC0 OGG（见 ASSET_CREDITS.md）
app/src/test/.../            135 个测试（app/build/test-results XML 实测 0 失败/错误/跳过）：
                             123 个 core/state/ui 纯 JVM 单测（core 11 类 102 个，含 codec
                             数值归一与五个序列的半开边界；state 4 类 14 个，含 46 模拟分钟
                             固定种子浸泡 SoakSimulationTest 与 JournalControlWiring 跨窗
                             暂停/继续/CTA 契约；伴侣条相位映射 7 个；相位常量/周期、序列分段
                             边界、暂停不计、streak、近 7 天聚合、日历档位、JSON 增量字段与恢复、
                             设置归一化、完成竞态与写队列等），
                             另 12 个 screenshot Roborazzi/Robolectric 真实 Compose 渲染测试
                             （READY 中英、吸气、睡前序列、深度睡眠 READY、暂停、完成面板、
                             音景设置、无障碍设置顶部、打卡日历、日历伴侣条控制条、空日历 CTA）
```

## 构建与验证（本机）

```sh
# 规定的本地 JDK 21 + Android SDK（离线）
JAVA_HOME=$HOME/.local/share/mise/installs/java/temurin-21 \
ANDROID_HOME=$HOME/Library/Android/sdk \
./gradlew --offline assembleDebug testDebugUnitTest

# 云构建口径（JDK 17，产出 unsigned release APK）
JAVA_HOME=$HOME/.local/share/mise/installs/java/temurin-17 \
ANDROID_HOME=$HOME/Library/Android/sdk \
./gradlew --offline assembleRelease

# Vibe Lab 规则自检（APK 对齐 / 16KB ELF / 物料 / 清单）
python3 -I tools/vibelab_check.py
python3 -I -m unittest discover -s tools

# Spatial 人因 / 反例 lint（strict 模式应 0 error 0 warning）
# spatial-lint 位于同级的 pico-space-pro-kit 检出，路径按本机位置调整：
node ../pico-space-pro-kit/tools/spatial-lint/cli.mjs --strict \
  app/src/main/kotlin app/src/main/AndroidManifest.xml app/build.gradle.kts
```

真机安装、启动、截图与 30 分钟 soak 由用户本人在 PICO Space Pro 上执行
（Agent 不对头显执行任何 adb 写操作）；Agent 的验证边界为编译、JVM 单测、lint 与代码审查。
30 分钟头显浸泡协议（每 5 分钟检查点、观测项、可选 `adb dumpsys meminfo/gfxinfo`
只读命令、通过/失败判据）、风险→代码位置对照表与自动化 46 分钟浸泡模拟结果见
[docs/SOAK_CHECKLIST.md](docs/SOAK_CHECKLIST.md)。

## 隐私与数据

云息是**完全离线、无账号**的应用，默认且唯一的网络状态是不联网：

- `app/src/main/AndroidManifest.xml` 不声明任何 `uses-permission`，因此没有
  INTERNET 权限，也不申请麦克风、相机、位置、通讯录或存储等运行时权限；
- 不集成任何统计、广告、崩溃上报或第三方分析 SDK，依赖只有 AndroidX 与
  PICO Spatial SDK（平台 SDK）；
- 设置保存在本机 `SharedPreferences("cloudbreath_settings")`（语言、字号、
  透明度、动效、触觉、提示音与音景混音）；
- 打卡记录保存在应用私有目录 `filesDir/cloudbreath/journal.json`，采用
  临时文件 + fsync + 原子改名写入，保留 `journal.json.bak` 备份，主文件损坏时
  隔离并从备份恢复；`android:allowBackup="false"`，不进入系统云备份；
- 三套音景与提示音均为随 APK 分发的 CC0 音频，播放全程不产生网络请求；
- 可在「设置 → 数据与隐私 → 清空全部打卡数据」删除全部记录（二次确认），
  卸载应用即清除全部本地数据。

完整的简体中文隐私政策见 [PRIVACY.md](PRIVACY.md)。

## 许可与素材署名

- 应用代码以 [MIT License](LICENSE) 发布，Copyright (c) 2026 Boulea7。
- 雨 / 森林鸟鸣 / 风三套音景及相位钟声、完成轻音均为
  [CC0-1.0](https://creativecommons.org/publicdomain/zero/1.0/) 公有领域素材，
  逐条原始来源、作者与文件校验见 [ASSET_CREDITS.md](ASSET_CREDITS.md)；
  本仓库未复制任何带署名义务（CC-BY / OGA-BY 等）的音频。
- 应用图标、商店物料与界面内的云标、日历、雨滴、鸟鸣、风等图形均为仓库内
  原创矢量 / Pillow 绘制（`CloudIcons.kt`、`tools/make_cloud_source.py`）；
  海报字体为 Noto Sans SC（SIL Open Font License 1.1，许可文本见
  `tools/fonts/NotoSansSC-OFL.txt`）。
