# 云息 · Cloudbreath

一款面向 **PICO Space Pro（PICO OS 6）与 Vibe Lab / PICO Space Program** 的完全离线
空间呼吸练习应用（Kotlin + PICO Spatial SDK 6.3.4 Spatial Compose）。

一朵原创 Canvas 绘制的发光柔白云团悬浮在主窗口中央，按三种经核验的呼吸节律缩放与明暗变化：

- **4-7-8 呼吸**：吸 4s → 屏 7s → 呼 8s（周期 19s）
- **方块呼吸 Box**：吸 / 屏 / 呼 / 屏各 4s（周期 16s）
- **共振呼吸 Resonant**：吸 5.5s → 呼 5.4s（周期 10.9s，约 5.5 次/分，默认模式）

配套节律提示文字与倒计时、可选轻柔钟声、三套可混音的 CC0 空间音景（雨 / 森林鸟鸣 / 风，
独立开关与音量）、3 / 5 / 10 分钟计时、注视云团 + 捏合开始/暂停（也支持手柄扳机与
Space/Enter、数字键 1/2/3、C/S/Esc）。练习完成自动打卡；独立第二窗口
`cloudbreath_journal` 提供月历打卡、连续天数、累计分钟 / 次数、本月天数与最近记录，
与主窗口共享同一个状态控制器，打卡后两窗口实时同步。

**离线、无账号、无数据收集、不申请 INTERNET 或任何运行时敏感权限**；设置存
`SharedPreferences("cloudbreath_settings")`，打卡数据以 `org.json` + 原子文件写存于
应用私有目录 `filesDir/cloudbreath/journal.json`（含 `.bak` 备份与损坏隔离恢复）。

视觉为白色液态玻璃主题（暖奶白玻璃面、1dp 渐变反光边、暖墨文字、柔雾云蓝强调色），
令牌集中在 `app/src/main/kotlin/io/github/boulea7/cloudbreath/tokens/CloudbreathTokens.kt`；
支持减少透明度（纯白实底）、三档字号、减少动效、关闭触觉与提示音；所有可点区域 ≥ 60dp，
无黑色/深灰实色描边、无 emoji 图标。默认简体中文，可即时切换 English。

## 屏幕清单

| 窗口 / 表面 | 内容 |
| --- | --- |
| 主窗口 `MainPlanarWindow`（默认 1120×680 dp，`Form.Planar`） | 顶部品牌与「打卡日历 / 语言 / 设置」；左侧可滚动配置面板（三模式卡、3/5/10 时长分段、三音景通道开关+音量、提示音开关+音量）；中央云舞台（Canvas 云、相位名、44sp 倒计时、暂停徽标、剩余 mm:ss、总进度条、周期数）；主 CTA（开始/暂停/继续）与「结束」；底部 `Augment` 状态胶囊 + 语言快切 |
| 结束确认卡（主窗口内模态） | 「结束本次练习？已练习 mm:ss，将记入打卡」；「继续练习」（主）与「结束并记录」（柔红语义面，24dp 间距） |
| 完成面板（主窗口内模态） | 自然完成 / 提前记录文案、模式与时长（或实际秒数）、连续天数 / 累计分钟 / 本月天数；「再来一次」「查看打卡日历」「返回」 |
| 第二窗口 `cloudbreath_journal`（720×820 dp，独立 `WindowContainer`） | 标题 + 关闭；四个大数字指标；周一起始 6×7 月历（五档云蓝强度、对勾 + 填充 + 日期数字、今天渐变 rim、可翻历史月不可翻未来）；最近 20 条 `LazyColumn` 记录与空状态 |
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
  打开；窗口稳定 id 单例；第二窗口只读 `CloudbreathController.journalView`。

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
  ui/          BreathStageScreen / JournalWindow / SettingsSubwindow /
               CloudCanvas（原创云）/ CloudIcons（原创矢量）/ CloudControls / Overlays
app/src/main/assets/audio/  5 个 CC0 OGG（见 ASSET_CREDITS.md）
app/src/test/.../core/      81 个 JVM 单测（相位常量/周期、暂停不计、streak、分钟聚合、
                             日历档位、JSON 原子写与恢复、设置归一化等）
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

# Spatial 人因 / 反例 lint（严格模式应 0 error 0 warning）
node /Users/ln/Developer/Personal/pico-space-pro-kit/tools/spatial-lint/cli.mjs --strict \
  app/src/main/kotlin app/src/main/AndroidManifest.xml app/build.gradle.kts
```

真机安装、启动、截图与 30 分钟 soak 由用户本人在 PICO Space Pro 上执行
（Agent 不对头显执行任何 adb 写操作）；Agent 的验证边界为编译、JVM 单测、lint 与代码审查。

## 许可

- 代码：[MIT](LICENSE)，Copyright (c) 2026 Boulea7。
- 音频：CC0-1.0，逐条来源 / 作者 / 校验见 [ASSET_CREDITS.md](ASSET_CREDITS.md)。
