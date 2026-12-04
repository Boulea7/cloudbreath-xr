# 云息 Cloudbreath — 产品与交互规格（SPEC）

> 版本 v0.1（2026-12-04）｜状态：实现基线。代码与本文冲突时，先改本文再改代码。
> 平台：PICO Space Pro（PICO OS 6 / Android 16），PICO Spatial SDK 6.3.4 Spatial Compose（Kotlin 2.1.20、AGP 8.13.2、Gradle 8.13；本地 JDK 21、云构建 JDK 17；compile/target SDK 35、minSdk 32、仅 arm64-v8a）。
> 包名 `io.github.boulea7.cloudbreath`；应用名「云息 / Cloudbreath」；仓库公开 `github.com/Boulea7/cloudbreath-xr`；代码许可 MIT，CC0 素材登记于 `ASSET_CREDITS.md`。
> 赛事：PICO Space Program 2026 中国区，报名与提交截止 **2026-12-19 09:00（UTC+8）**，赛道「Android 空间应用（Kotlin Compose）」，经 Vibe Lab 云打包提交（GitHub 仓库 URL + 完整 40 位 Commit SHA）。
> 工程基线：本仓已由 vibelab-starter 完成包名迁移，保留可编译的主窗口 + 独立第二 `WindowContainer` + `Subwindow` + `Augment` + 液态玻璃 tokens + 触觉/系统音效 helper + 中英资源 + CI 与规则校验器。本 SPEC 规定把 Hello 演示替换为云息业务；不确定的 Spatial API 先查 `~/Developer/Personal/wordspace-xr/docs/dev/SPATIAL_API_NOTES.md`，不凭空写。

---

## 1. 一句话与产品定义

**云息（Cloudbreath）是一款完全离线、无账号、无数据收集的 PICO 空间呼吸练习应用：一朵发光的柔白云团悬浮在用户前方，按三种经核验的呼吸节律缩放与明暗变化，配合节律提示文字、可选轻柔提示音与三套可混音的 CC0 空间音景、3/5/10 分钟计时；练习完成自动打卡，独立第二窗口承载打卡日历、连续天数与累计分钟统计。**

- 核心隐喻只有一个：**云是呼吸的空间化身**。吸气云胀亮、屏息云持稳、呼气云缩暗；用户注视云团捏合即可开始/暂停，全程可以不看按钮。
- 产品是「工具」而非「内容库」：不做课程、不做引导语音故事、不做社区；把节律、计时、音景、打卡四件事做到克制、可靠、可长期使用。
- 全流程无网络可用；不申请 `INTERNET` 与任何运行时敏感权限；所有数据只保存在设备应用私有目录。

## 2. 目标用户与场景

**目标用户**

1. 有日常呼吸/冥想习惯（用过 Calm、Headspace、潮汐、小睡眠或手机呼吸练习）的用户，想要比手机 2D 圆圈更安静、更有空间陪伴感的练习方式。
2. PICO Space Pro 早期用户与 Space Program 评委：在 Shared Space 中佩戴头显、以注视+捏合操作，看重原生 Spatial Compose 完成度与多窗口协同。
3. 睡前或办公间隙需要 3–10 分钟减压的人：坐姿、环境有背景噪声，需要雨/鸟鸣/风音景与不刺眼的柔白界面。
4. 无障碍敏感用户：需要实底高对比、大字号、低动效、纯手柄或纯键盘路径、可关闭触觉与提示音。

**核心场景**

- 晚间睡前：戴头显坐于床上，主窗口云团停在前方约 1.5–2 m；选「共振呼吸 + 10 分钟 + 雨音景」，注视云捏合开始，跟随云呼吸，结束自动打卡。
- 工作间隙：5 分钟方块呼吸 + 森林鸟鸣；结束后打开第二窗口查看本月日历与连续天数。
- 评委演示：主窗口跑 3 分钟会话并同时打开打卡日历窗；完成一次练习后日历格与连续天数即时变化，无需解释即可验证多窗口数据同步。
- 离线/飞行/弱网：应用与全部音景随 APK 分发，飞行模式下完整流程与统计可用。

## 3. 对标与差异化

| 参照（仅品类对标，不复制品牌与素材） | 其形态与局限 | 云息的差异化对策 |
| --- | --- | --- |
| Tripp（VR 冥想代表） | 全沉浸 3D 世界 + 引导课程，视觉丰富但偏重、偏内容订阅，依赖场景加载 | 不做全沉浸世界与课程；一朵云 + 三种节律的极简空间舞台，秒级开始、3–10 分钟闭环；Planar 窗口与真实房间并存 |
| Calm / Headspace | 手机内容库 + 订阅制，睡眠故事/课程为主，呼吸只是功能之一 | 不做内容库与账号付费；呼吸工具本身节律精确、音景可混音、打卡可长期积累；免费、开源、离线 |
| 手机呼吸 App（潮汐/小睡眠等） | 2D 圆圈动画 + 音效，手机需手持或放置，无注视交互 | 空间中悬浮云团与真实环境共存；注视云 + 捏合免手持开始/暂停；主练习窗 + 独立日历窗多窗协同 |
| PICO 商店现有放松类应用 | 多为全景视频/Unity 场景或静态引导，缺精确节律状态机与持久打卡闭环 | Kotlin Spatial Compose 原生；节律引擎为可单测纯逻辑；JSON 打卡统计；30 分钟 soak 与 Vibe Lab 云构建对齐 |

差异化一句话：**别人卖内容与场景，云息只把「一次呼吸练习」在空间里做到最安静、最准确、最可坚持。** 视觉取白色液态玻璃套件（`~/Developer/Personal/pico-design-lab/glass/v1` 的 README 与 `compose/GlassTokens.kt`）的四层材质、渐变反光边与对比度核算，但品牌强调色改为柔雾云蓝；云团为原创 Compose Canvas 绘制；不使用任何对标产品的名称、Logo、文案或素材。

## 4. 呼吸模型与核心体验流程

### 4.1 三种节律（唯一数学实现，常量在 `breath/BreathPatterns.kt`，配 JVM 单测）

| 模式 id | 中文 / English | 相位序列（毫秒常量） | 周期 | 频率 |
| --- | --- | --- | --- | --- |
| `478` | 4-7-8 呼吸 / 4-7-8 | 吸 `INHALE 4000` → 屏 `HOLD_IN 7000` → 呼 `EXHALE 8000`（无呼气后屏） | 19.0 s | ≈3.2 次/分 |
| `box` | 方块呼吸 / Box | 吸 4000 → 屏 4000 → 呼 4000 → 屏 `HOLD_OUT 4000` | 16.0 s | 3.75 次/分 |
| `resonant` | 共振呼吸 / Resonant | 吸 `INHALE 5500` → 呼 `EXHALE 5400`（无屏息） | 10.9 s | ≈5.5 次/分 |

- 相位枚举 `Phase { INHALE, HOLD_IN, EXHALE, HOLD_OUT }`；引擎按模式相位表循环，输出 `phase`、`phaseRemainingMs`（倒计时显示 `ceil(remainingMs/1000)` 秒）、`cycleCount`、`sessionRemainingMs`、`sessionProgress`。
- 计时只累计 `RUNNING` 的活跃毫秒；`PAUSED` 冻结时钟与相位进度；会话时长取 `durationMinutes ∈ {3,5,10}`，`sessionRemainingMs = plannedMs - activeElapsedMs`。
- 云团形变是引擎相位进度的纯函数（不使用独立动画时钟，保证暂停/切后台后不错位）：吸气进度 `p∈[0,1]` 用正弦映射 `e = 0.5 - 0.5*cos(πp)`，缩放 `scale = 0.88 + 0.22*e`（0.88↔1.10），光晕 alpha `0.45 + 0.55*e`；呼气反向；两个屏息相位保持端点值，仅允许 ≤2% 的极慢光晕呼吸（`reduceMotion` 时关闭）。
- 相位文案键：`phase_inhale`=吸气/Inhale、`phase_hold`=屏息/Hold、`phase_exhale`=呼气/Exhale；倒计时数字 44sp SemiBold；相位切换文字淡入 150–260ms。

#### 4.1.1 无语音练习序列（`SessionProgram`，候选 #2）

序列是「多个已核验节律分段」的时间线组合，**不新增第 4 个 `BreathMode`、不引入 CALM_46**：所有分段都取自上表三种模式，序列只负责按时间自动切换节律与显示分段进度，不包含语音/引导内容。

| 程序 id | 名称（中 / EN） | 分段（mode, minutes） | 总时长 |
| --- | --- | --- | --- |
| `bedtime` | 睡前放松 / Wind-down | `resonant` 3min → `478` 5min | 8 min（480000 ms） |
| `reset` | 快速重置 / Quick reset | `box` 3min → `478` 3min | 6 min（360000 ms） |

- 领域模型（纯 Kotlin，JVM 单测覆盖 `SessionProgramTest`）：`ProgramSegment(mode, minutes)`（`minutes>0`）；`SessionProgram(id, segments)` 提供 `totalMinutes=sumOf{it.minutes}`、`plannedMs=totalMinutes*CloudbreathTime.MINUTE_MS`、`segmentIndexAt(activeElapsedMs)` 与 `segmentAt(...)`；`SessionPrograms.ALL/byId` 为唯一注册表。
- **半开分段边界**：累计边界 `b_i = Σ_{j≤i} minutes_j*60000`；查找规则为 `elapsed < b_i || i == lastIndex` 命中第 i 段——恰好落在边界属于下一段（段内相位进度 0），`elapsed == plannedMs` 归最后一段。
- 时间线：`BreathTimeline.frameForPlan(segments: List<PlanSegment>, activeElapsedMs, plannedMs)` 先按各段 `durationMs` 累计边界定位当前段与段起点 `segStart`，段内时间走该模式既有相位表数学（抽为 `walkPattern(pattern, localElapsed)` helper，相位/周期/倒计时语义与 §4.1 完全一致）；`sessionRemainingMs/sessionProgress` 仍用全局 elapsed/planned；返回 `BreathFrame.mode` 为当前段模式，并在参数列表末尾追加带默认值的 `segmentIndex=0`、`segmentCount=1`。旧 `BreathTimeline.frame(mode, elapsed, planned)` 委托 `frameForPlan(listOf(PlanSegment(mode, planned.coerceAtLeast(1L))), …)`，既有断言逐字节不变（含超计划时长的纯函数循环数学）。
- 配置与持久化：`SessionConfig` 增加末参 `programId: String? = null`；`normalized()` 先 `SessionPrograms.byId(programId)`，命中则返回 `mode=BreathMode.fromId(mode.id)`、`durationMinutes=program.totalMinutes`、`programId=program.id`（**绕过 3/5/10 时长白名单**），未命中走原逻辑且 `programId` 归一为 null；`fromRaw` 增加同名末参透传。`CloudbreathSettings.lastProgramId: String?`（位于 `lastDurationMinutes` 后）经 `normalized()` 用 `byId` 归一未知 id 为 null，SharedPreferences key 为 `lastProgramId`（`SettingsPrefs` load/persist，null 写入即移除）。
- 控制器：`selectProgram(id?)` 在非锁定态写入归一后的 `lastProgramId`（UI 对已选程序再点一次传 null 即取消）；`selectMode/selectDurationMinutes` 的 copy 同时把 `lastProgramId` 置 null（手动选单节律/时长即退出序列）；`startSession()` 把 `settings.lastProgramId` 传入 `SessionConfig` 后 `.normalized()`，序列总时长自动生效；完成面板「再来一次」走同一 `startSession()`，重放同一序列。会话进行中配置锁定，序列卡与模式/时长卡同一 `enabled=!locked` + 选中卡满透明度规则。
- 打卡增量字段：`CheckIn` 末尾增加 `programId: String? = null`，`CheckInFactory.create` 增加同名末参；`BreathSession.finish()` 的记录模式取 `program?.segmentAt(activeElapsedMs)?.mode ?: config.mode`（自然完成时即末段模式，如 bedtime 记录 `mode="478"`、`plannedMinutes=8`、`programId="bedtime"`）。`JournalCodec.checkInToJson` 写 `programId`（null 时 org.json 省略），`checkInFromJson` 仅在字段存在且非 JSON null 时读取，旧 `journal.json` 无此字段解析为 null；**`schemaVersion` 保持 1**（纯增量可选字段）。
- UI 可见记忆点：`ConfigPanel` 滚动列最顶部新增「练习序列 / Guided sequences」组（`CloudSectionLabel` + 一行两个 `weight(1f)` 的 `ProgramSequenceChip`，复用 ModeCard 玻璃卡样式与语义 `selected`/`contentDescription="$name，$sequence"`），选中卡下方一行 MetaSize/TextMuted 序列文案；`StagePanel` 底部相位 Column 最前面在 `active && frame.segmentCount>1` 时渲染玻璃胶囊 `copy.programSegmentIndicator(i,n,mode)`（中「序列 i/n · 模式名」/ 英「Sequence i/n · mode」），即自动换节律的可见分段进度。

### 4.2 界面状态机

```
READY（配置态）
  │ 注视云团捏合 / 点「开始」/ 按 Space
  ▼
RUNNING（按相位循环）◀── 捏合云团或「继续」/ Space ──▶ PAUSED（冻结）
  │ 计时到 plannedMs                          ▲ 捏合云团或「暂停」/ Space
  ▼                                          │
COMPLETED（自动写打卡 + 完成面板）            │
  │ 「再来一次」→ 同配置立即开始新会话         │
  │ 「查看打卡日历」→ 打开第二窗口             │
  │ 「完成」→ READY                           │
RUNNING/PAUSED ──「结束」──▶ END_CONFIRM（主窗口内确认卡）
  ├─「继续练习」→ 回到原状态
  └─「结束并记录」→ 写 CheckIn（actualSeconds≥60 才点亮打卡日）→ 完成面板
```

### 4.3 逐步流程与每一步的界面状态

| # | 步骤 | 输入 | 界面状态（主窗口） |
| --- | --- | --- | --- |
| 1 | 启动 | 点图标 | `LaunchActivity` → `SpatialApplication` 初始化；主窗口进入 **READY**：顶部品牌「云息 Cloudbreath」+「打卡日历」「语言」「设置」按钮；中央云团静止在 scale≈0.92、柔光；云下提示「注视云团，捏合开始」，首启额外显示一行三模式说明；模式默认 `resonant`、时长默认 5 分钟、音景默认「雨」音量 40%、提示音开 |
| 2 | 配置 | 注视分段/滑杆并捏合 | 模式卡 3 张（整卡 ≥60dp，选中态云蓝填充 + 渐变 rim）、时长分段 3/5/10、音景通道（无/雨/森林鸟鸣/风）与各通道音量、提示音开关；改动即时持久化；RUNNING 中模式/时长控件禁用并提示「下次练习生效」，音景混音可实时调整 |
| 3 | 开始 | 注视云团出现系统 hover 高亮后捏合；或点「开始」；或 Space/Enter | 触觉 `confirmSelection` + 系统选择音；云团进入 RUNNING 相位动画；提示切换为相位名 + 倒计时；云下显示剩余 `mm:ss` 与总进度条；已启用音景 800ms 淡入循环；Augment 胶囊显示「练习中 · mm:ss」；主按钮变「暂停」 |
| 4 | 跟随呼吸 | 无操作 | 云团按 4.1 缩放/明暗；相位切换时文字与倒计时更新；提示音开启时播一次轻柔钟声（独立低音量通道）；不产生逐相位触觉；进度条按总会话时长推进；每完成一个周期 `cycleCount +1`（小字，不打扰） |
| 5 | 暂停 | 注视云捏合 /「暂停」/ 手柄扳机 / Space | 触觉一次；引擎冻结，云停在当前缩放；音景 `pause()`；进入 **PAUSED**：云上柔和显示「已暂停」与「捏合云团继续」；主 CTA 变「继续」，次按钮「结束」；倒计时与进度冻结 |
| 6 | 继续 | 同步骤 5 任一等价输入 | 引擎从冻结的活跃时长继续；云动画无缝接续、相位进度不跳变；音景淡入恢复；回到 RUNNING |
| 7 | 自然完成 | 计时到 | 云团完成一次缓慢收敛后回到静止柔光；播完成轻音（CC0 jingle 或系统 `StateSuccess`）+ 成功触觉；`JournalStore` 原子写入 `completed=true` 的 CheckIn；音景淡出停止；主窗口切 **COMPLETED 完成面板**：「本次练习完成」、模式名、时长、最新连续天数与累计分钟（由仓库重算）；按钮：主「再来一次」（同配置立即开始）、次「查看打卡日历」（打开第二窗口并定位当月）、文字按钮「返回」（回 READY） |
| 8 | 提前结束 | 「结束」→ 确认卡 | 主窗口内确认卡：「结束本次练习？已练习 X 分 Y 秒，将记入打卡。」按钮「继续练习」（主）与「结束并记录」（与其他控件间距 24dp，柔红语义面，无黑边）；确认后写 CheckIn（`completed=false`；`actualSeconds<60` 写记录但不点亮日历日），进入完成面板，文案改为「已记录本次练习」 |
| 9 | 查看日历 | 完成面板/顶部按钮 | `LocalSpatialNavigator.openWindowContainer("cloudbreath_journal", "cloudbreath_journal", Bundle())` 打开独立第二窗口；主窗口状态不受影响；第二窗口订阅同一 `JournalStore`，新打卡即时出现 |
| 10 | 退出 | 手柄 B/Y、系统返回、Esc | 返回优先级：设置 Subwindow/结束确认卡 → 完成面板 → READY → 系统关闭应用（沿用 `OnBackInvokedCallback` 与控制器返回处理模式）；会话进行中按返回先弹结束确认；`Application.onStop` 强制落盘设置与 journal |

## 5. 窗口结构与信息架构

### 5.1 主窗口（Manifest 默认容器 `MainPlanarWindow`，`Form.Planar`，默认 1120×680 dp，`materialbackground=1`）

单屏「呼吸舞台」，移除脚手架的 Hello 三路由 TabBar。内容区 padding 24dp，所有控件 ≥60dp：

```
┌ 云息 Cloudbreath .................... [打卡日历] [EN] [设置] ┐
│ 节律  ( 4-7-8 )  ( 方块 4-4-4-4 )  ( 共振 约5.5 )           │
│ 时长  ( 3 分钟 ) ( 5 分钟 ) ( 10 分钟 )                      │
│            ┌────────────────────────────┐                   │
│            │   柔白云团（Canvas 绘制）    │                   │
│            │        吸 气                 │                   │
│            │          4                  │                   │
│            │   剩余 04:32  ▓▓▓▓▓░░░       │                   │
│            └────────────────────────────┘                   │
│ 滚动列末尾：音景 无/雨/鸟鸣/风 四段 + 选中通道音量（底部淡入  │
│ 提示该列可继续上滑）                                          │
│ 配置面板底部固定行：提示音 [开]  音量 ──●──（scroll=0 即见）  │
│            [ 开始 / 暂停 ]   [ 结束 ]                        │
│ 底部 Augment 玻璃胶囊：状态文案（准备/练习中 mm:ss/已暂停/   │
│ 已打卡）+ 语言快捷切换                                        │
└──────────────────────────────────────────────────────────────┘
```

- 云舞台区 `weight(1f)` 居中；云团视觉直径约 360–440dp（随窗口约束缩放，最小 300dp）。云团整体是一个 `spatialHoverEffect()` + `clickable(role = Role.Button)` 的大包含形状，`semantics` 描述「开始或暂停呼吸练习」与当前会话状态；云外不加黑色描边或硬边框。
- 配置区是左侧 440dp 面板：节律卡、时长分段、五个练习序列与音景四段（无/雨/鸟鸣/风）+ 选中通道音量位于 bounded `verticalScroll` 滚动列内（CE-008），滚动列末尾是音景段与通道音量，列底有短渐变 fade 提示可继续滚动；「相位提示音」开关 + 音量是配置面板底部**固定**的 `CueSoundCompactRow`（`BreathStageScreen.kt` ConfigPanel 页脚挂载、`CloudControls.kt`），scroll=0 即在 1120×680 首屏完整可见。RUNNING 时模式/时长锁定，音景与主控制常驻。
- 顶部「设置」打开右侧原生 `Subwindow`（`SubwindowPlacement.Right`，宽 360dp，`followViewpoints = {Front, Left/Right}` 按 RTL）：语言、减少透明度、字号三档、减少动效、触觉开关、提示音开关与音量、三个音景通道音量、数据与隐私说明、关于（版本、MIT、素材致谢）。Subwindow 必须有关闭按钮并接入返回优先级（lint CE-011）。
- 底部 `Augment` 胶囊沿用脚手架参数（Bottom 锚点、`enableMaterialBackground = !opaqueSurfaces`），只放状态与语言切换，不堆按钮。

### 5.2 独立第二窗口：打卡日历 `cloudbreath_journal`（Space Program 多窗口基本要求）

- 声明：`WindowContainer(id = "cloudbreath_journal", resizeType = ContainerResizeType.Automatic, defaultSize = WindowContainerSize(760.dp, 980.dp, 0.dp), form = Form.Planar, worldScale = WorldScale.Dynamic, enableMaterialBackground = true)`（与 `Main.kt` 实际值及 README/ROADSHOW 一致；早期 720×820 因首屏放不下指标+趋势+完整六周日历+一条记录而扩大，`Main.kt` 注释记录了 720×820→980 的校准）；由主窗口按钮经 `LocalSpatialNavigator` 打开，窗口内「关闭」按钮为暖玻璃 `GlassControl` + 暖墨 `TextPrimary` 的 `Button`（`PicoIcons.Outlined.ArrowLeft` + `journalClose` 文案），调 `closeWindowContainer`。
- 数据：与主窗口同进程、同 `CloudbreathController.shared` / `JournalStore` 单例；第二窗口只读收集状态，不持有独立数据、不直接写库。完成打卡后两窗口同帧重组刷新——「主窗口完成一次练习 → 日历格点亮、连续天数 +1」是评委可直接验证的多窗口价值。
- 内容（自上而下，全部 bounded）：
  1. 标题「打卡日历 / Check-in journal」+ 关闭按钮；
  2. 四个大数字指标：连续天数 `streak`、累计分钟 `totalMinutes`、累计练习次数 `sessionCount`、本月打卡天数 `monthDays`；
  3. 月历：`‹ 2026 年 12 月 ›`（`ArrowLeft/ArrowRight` 60dp 按钮，可翻历史月，不可翻到当前月之后；到当前月时右箭头保持不透明暖墨 `TextMuted` 全对比禁用态，点击为空操作）；周一至周日表头；6×7 格子，单元格 `heightIn(min = 56.dp)` 视觉格 ≥56dp，根修饰再叠 `spatialHitTarget()`（≥60dp 点击热区）与 `spatialHoverEffect()`；日期数字按当日分钟数分 5 档云蓝预混填充；打卡日加 `PicoIcons.Outlined.Check` 标记（不仅靠颜色）；今天用 1.5dp 渐变 rim 圆环 + 右上角 6dp 品牌蓝圆点（`AccentSurface`）双重标记；**日格下钻**：当日有任意 CheckIn 时单元格带 `clickable(role = Role.Button)`，点击在窗口根叠当日记录卡（`Scrim` 点击关闭 + 玻璃卡列出当日全部 CheckIn 的日期、序列/模式名+分钟副标题与完成标记，卡内关闭钮清空选中）；
  3b. 近 7 天趋势卡：标题含单位（中「近 7 天练习（分钟）」/ 英「Last 7 days (minutes)」）；七柱 oldest→today，柱体上方固定 18dp 数值槽，仅周最高柱与今日柱显示分钟数（`TextSecondary`），其余留空保持柱底对齐；柱底与星期标签间有 1dp `HairlineStrong` 基线；零值日为 6dp 圆角 `TextMuted` 20% 占位柱；
  4. 最近记录 `LazyColumn`（最多 20 条，bounded 高度）：日期、模式名、时长、完成/提前标记；空态「完成第一次练习后，这里会出现打卡记录」。
- 窗口可被用户移动/缩放/关闭；稳定 id+tag 保证单例，不创建多份。

### 5.3 窗口拓扑

主 `DefaultWindowContainer`（活动入口）＋ 独立 `cloudbreath_journal` `WindowContainer` ＋ 条件 `Subwindow` 设置 ＋ `Augment` 状态胶囊，全部同一 Application 进程。v1 不使用 `Stage`/Full Space（见 §9.2）。

## 6. 数据模型与持久化

不引入 Room/ksp/kotlinx-serialization 插件（离线缓存与云构建口径）；设置用 `SharedPreferences`，打卡数据用 `org.json` + 原子文件写。

### 6.1 设置（`SharedPreferences("cloudbreath_settings")`，`apply()` 即时持久化，启动恢复）

| key | 类型 | 默认 | 说明 |
| --- | --- | --- | --- |
| `locale` | string | `zh-CN` | `zh-CN` / `en-US`，应用内即时切换，不依赖系统语言 |
| `reduceTransparency` | bool | false | true 时所有玻璃面与 Augment 改纯白实底（沿用 `opaqueSurfaces` 模式） |
| `textScale` | float | 1.0 | 1.0 / 1.15 / 1.3 三档 |
| `reduceMotion` | bool | false | 关闭装饰动效；呼吸缩放保留但降幅度 |
| `hapticsEnabled` | bool | true | 提交/完成触觉总开关（悬停始终零震动） |
| `cueSoundEnabled` | bool | true | 相位切换轻柔提示音 |
| `cueVolume` | float | 0.35 | 0–1 |
| `ambient_rain_enabled` / `ambient_rain_volume` | bool / float | true / 0.40 | 雨通道 |
| `ambient_birds_enabled` / `ambient_birds_volume` | bool / float | false / 0.50 | 森林鸟鸣通道 |
| `ambient_wind_enabled` / `ambient_wind_volume` | bool / float | false / 0.50 | 风通道 |
| `lastMode` | string | `resonant` | `478` / `box` / `resonant` |
| `lastDurationMinutes` | int | 5 | 3 / 5 / 10 |
| `lastProgramId` | string? | null | `bedtime` / `reset`；选中练习序列时持久化，手动选节律/时长或再次点选已选序列时清空；未知 id 归一为 null（见 §4.1.1） |

### 6.2 打卡文件 `filesDir/cloudbreath/journal.json`

原子写：先写 `journal.json.tmp`（flush + `fd.sync()`）→ 旧主文件复制为 `journal.json.bak` → 同目录 `renameTo`；写入经单线程 IO 执行器并合并 300ms 内连续请求；会话结束、设置变更、`Application.onStop` 强制落盘。启动加载顺序：主文件 → `.bak` → 两者皆损则把坏文件隔离为 `journal.corrupt-<epochMs>.json` 并以空记录启动、状态条提示；任何 IO 异常捕获后内存继续可用，不崩溃。

```json
{
  "schemaVersion": 1,
  "updatedAtEpochMs": 1733300000000,
  "checkIns": [
    {
      "id": "ci-20261204-1733300000000",
      "date": "2026-12-04",
      "mode": "box",
      "plannedMinutes": 5,
      "actualSeconds": 300,
      "completed": true,
      "startedAtEpochMs": 1733299700000,
      "endedAtEpochMs": 1733300000000
    }
  ]
}
```

- `date` 为设备本地时区 `yyyy-MM-dd`；`completed=true` 仅当活跃时长达到计划时长（自然完成）；提前结束为 `false`。
- 打卡日判定：当天存在 `actualSeconds >= 60` 的记录即点亮日历；不足 60 秒的记录保留在最近列表但不点亮、不计分钟。
- 派生统计集中在纯函数 `JournalStats`（配单测）：`streak` = 从今天向前连续有打卡日的天数；今天无记录但昨天有则从昨天起算（不断签）；`totalMinutes = floor(sum(actualSeconds)/60)`；`sessionCount = checkIns.size`；`monthDays` = 当月去重打卡日数；日历格强度按当日累计分钟分 0 / 1–4 / 5–9 / 10–19 / ≥20 五档。
- `schemaVersion` 当前 1，预留迁移链，新字段一律给默认值。设置内提供「清空全部打卡数据」（确认对话框 + 24dp 破坏性间距），删除 journal 文件并重置内存仓库。
- 打卡记录可选字段 `programId`（`bedtime` / `reset`，见 §4.1.1）：序列会话写入所运行程序 id，`mode` 取结束时刻所在分段的模式；普通单节律会话与旧 journal.json 无此字段，解析为 null，不升 schemaVersion。

## 7. 音频与触觉

### 7.1 CC0 音景选品（只复制下列 CC0 文件到 `app/src/main/assets/audio/`；实现时逐文件核对素材库 `audio/manifest.json`）

| 通道 | 素材（素材库相对路径，库根 `~/Developer/Personal/pico-asset-library`） | 来源 / 作者 | 许可 | 备注 |
| --- | --- | --- | --- | --- |
| 雨 `rain` | `audio/opengameart/ambient-atmosphere/sfx-loops/rain.ogg` | OpenGameArt「30 CC0 SFX Loops」rubberduck，https://opengameart.org/content/30-cc0-sfx-loops | CC0-1.0 | 循环雨床，189 KB |
| 森林鸟鸣 `birds` | `audio/freesound/garden-birds/427085_black-river-phonogram_forest-birds-singing_hq.ogg` | Freesound #427085 Black_River_Phonogram，https://freesound.org/people/Black_River_Phonogram/sounds/427085/ | CC0-1.0 | 520 KB；备选 `audio/opengameart/garden-birds/choco-birds-forest-320kbps.ogg`（CC0） |
| 风 `wind` | `audio/freesound/ambient-atmosphere/638434_the-isot-is-back_cold-howling-wind-breeze-loopable_hq.ogg` | Freesound #638434 The_Isot_is_Back（文件名标注 loopable），https://freesound.org/people/The_Isot_is_Back/sounds/638434/ | CC0-1.0 | 448 KB，明确可循环 |
| 相位提示音 `cue` | `audio/freesound/gentle-notification/846674_nikoletb_little-bell_hq.ogg` | Freesound #846674 NikoletB「Little bell」，https://freesound.org/people/NikoletB/sounds/846674/ | CC0-1.0 | 轻铃，低音量，135 KB |
| 完成音 `complete` | `audio/freesound/gentle-notification/619840_cogfirestudios_achievement-accomplish-jingle-app-ui_hq.ogg` | Freesound #619840 CogFireStudios，https://freesound.org/people/CogFireStudios/sounds/619840/ | CC0-1.0 | 39 KB；也可直接用系统 `StateSuccess` |

禁止复制任何 CC-BY 文件（如 `morning-birdsong.flac`、Packsmithy、Gregor Quendel、Eric Matyas 组）。复制后在仓库根新建 `ASSET_CREDITS.md`，逐条登记仓库内路径、原始文件名、来源 URL、作者、许可链接（CC0 1.0）与复制日期；CC0 无法定署名义务，按素材库 `CATALOG.md` 建议致谢。音频总量目标 < 2 MB、单文件 ≤ 1 MB；若循环接缝明显，用同通道备选或离线首尾交叉淡化（预处理脚本放 `tools/`，产物入库）。

### 7.2 播放与混音（`audio/AmbientMixer.kt`）

- 三个音景通道各一个 `MediaPlayer`（`setDataSource("file:///android_asset/audio/<file>")`、`isLooping = true`），开关与音量独立，可任意叠加即混音；提示音/完成音用 `SoundPool` 或短 `MediaPlayer`。所有调用 `try/catch` 防御，无音频服务或预览环境不崩。
- 会话开始按设置创建/启动已启用通道并 800ms 淡入；暂停 `pause()` 保留位置；继续 `start()` + 淡入；完成/退出淡出后 `pause()`/`seekTo(0)`，会话结束释放本次 player；设置中实时调音量与开关。
- UI 点击/选择沿用脚手架 `SpatialAudioCuePlayer`（`LocalAudioEffectPlayer` 系统音）；资源在 `DisposableEffect`/生命周期释放，保证 30 分钟 soak 无泄漏。
- 不申请音频权限、不使用网络音频；若 asset 压缩导致 `MediaPlayer` 播放失败，把 `.ogg` 加入 `app/build.gradle.kts` 的 `androidResources.noCompress`。

### 7.3 触觉

- 根内容继续包 `LocalControllerHapticConfiguration provides ZeroHoverBuzzHapticConfiguration`：视线扫过控件零震动。
- 仅刻意提交时给脉冲（复用 `SpatialHapticFeedback`，受 `hapticsEnabled` 控制，关闭即跳过）：开始/暂停/设置确认 = `confirmSelection()`（level 32 / 220Hz / 14ms）；完成打卡 = `commitPinch()`（45 / 180Hz / 18ms）；清空数据 = `destructiveConfirm()`。
- v1 不做逐相位震动（节律由云与文字承载，震动干扰放松）；不放入口。

## 8. 无障碍、多输入与双语

- **降低透明度**：开关持久化；开启后所有 `spatialGlassSurface(opaque = true)` 渲染纯白实底、`Augment(enableMaterialBackground = false)`、日历窗同步；文字使用经对比度核算的加深墨色（参考 GlassTokens：`#4C463C`/`#6B6354` 在奶白玻璃上 ≥ 4.5:1）。
- **大字号**：`textScale` 三档乘到所有 sp 令牌（相位倒计时最大档约 58sp）；布局用 `weight` + 滚动兜底，任何档位不截断相位文案与按钮文字。
- **减少动效**：关闭入场错落、回弹弹簧、光晕循环、进度流光等装饰动效（时长归零或淡入替代）；呼吸云缩放是核心节律信息，保留但幅度 0.22→0.10、曲线改线性；相位文字 + 倒计时 + 提示音构成不依赖动效的完整替代通道。
- **不仅靠颜色**：相位始终有文字与秒数；日历打卡有对勾 + 填充 + 日期数字；开关有语义状态；图标控件均有 `contentDescription`；云按钮有 `semantics` 状态描述。
- **人因硬指标**：所有可点区域 `Modifier.spatialHitTarget()`（≥60×60dp），相邻控件间距 ≥16dp，破坏性操作前间距 ≥24dp；通过 spatial-lint `SP-ERG-001/002`。
- **视觉红线**：全应用禁止黑色或深灰实色描边，玻璃边只用 `EdgeLight` 渐变反光刷（1dp），分隔线用低透明度暖灰/云蓝发丝线；禁止 emoji 当图标；图标只用已核验的 `PicoIcons` 矢量（6.3.4 含 `Outlined.Cloud / PlayerPlay / PlayerPause / Check / CheckCircle / Clock / VolumeLoud / VolumeNone / ArrowLeft / ArrowRight / Gear / Info` 与 `Filled.Grid/Gear/Cube`）或自绘单色矢量（日历、雨滴、鸟鸣、风、云品牌标），`tint` 随语义色。
- **输入等价映射（三条通道都必须走通）**：

| 操作 | 裸手眼手 | PICO 手柄 | 物理键盘 |
| --- | --- | --- | --- |
| 开始/暂停/继续 | 注视云团 + 捏合 | 射线指云 + 扳机 | `Space` / `Enter`（云或主 CTA 聚焦时） |
| 切换模式/时长/音景 | 注视控件 + 捏合 | 射线 + 扳机 | `Tab` 移焦点 + `Enter`；模式快捷 `1/2/3` |
| 打开/关闭日历窗 | 顶部按钮捏合 | 扳机 | `C` 打开；`Esc` 关闭 |
| 设置 Subwindow | 齿轮按钮捏合 | 扳机 | `S` 打开；`Esc` 关闭 |
| 结束会话/返回 | 「结束」+ 确认 / 系统手势 | 手柄 B/Y | `Esc` 触发同一返回处理器 |

  键盘实现：会话根用 `onPreviewKeyEvent` 消费 `Space`（避免与聚焦按钮重复触发）；确认卡打开时快捷键不穿透；焦点顺序与视觉顺序一致。无键盘/手柄时眼手路径完整，反之亦然。
- **双语**：默认简体中文，设置或底部胶囊一键切 English 并持久化；所有用户可见文案走 `CloudbreathStrings` 双语数据类（与 `StarterStrings` 同模式），`res/values*` 仅保留 `app_name` 等系统资源。核心术语：云息/Cloudbreath；吸气/Inhale；屏息/Hold；呼气/Exhale；4-7-8 呼吸/4-7-8 Breathing；方块呼吸/Box Breathing；共振呼吸/Resonant Breathing；开始/Start；暂停/Pause；继续/Resume；结束/End；打卡日历/Check-in Journal；连续天数/Day streak；累计分钟/Total minutes；音景/Soundscape；提示音/Cue tone；减少透明度/Reduce transparency；大字号/Larger text；减少动效/Reduce motion。
- **权限**：Manifest 仅保留 `android.hardware.vr.headtracking`（`required="false"`）与实验 API meta-data；不声明 `INTERNET`，不申请眼动/手势/麦克风权限（注视+捏合由系统输入链提供）。

## 9. 范围

### 9.1 v1.0 参赛版必须交付（2026-12-19 前锁定 Commit）

1. 包名 `io.github.boulea7.cloudbreath` 的原生 Kotlin Spatial Compose 应用，Space Pro（PICO OS 6）可安装、启动、退出、恢复；`assembleDebug`、`testDebugUnitTest`、`assembleRelease`（默认无签名 unsigned）与 `tools/vibelab_check.py` 全通过。
2. 主窗口呼吸舞台：原创 Canvas 柔白云团、三种精确节律、相位文字 + 倒计时、会话剩余与总进度、3/5/10 分钟计时、暂停/继续/结束确认、完成面板与自动打卡。
3. 配置：模式/时长、三套 CC0 音景三通道可混音 + 独立音量、相位提示音开关/音量、触觉开关、中英切换、减少透明度、三档字号、减少动效；全部持久化。
4. 独立第二窗口 `cloudbreath_journal`：月历打卡、连续天数、累计分钟/次数、本月天数、最近记录；与主窗口单例状态实时同步。
5. `BreathEngine`/`BreathPatterns`/`JournalStore`/`JournalStats` 纯逻辑与持久化，配 JVM 单测（相位常量与周期、暂停不计、streak 跨月/断签、分钟聚合、日历强度档、JSON 原子写恢复）。
6. CC0 素材复制入库 + `ASSET_CREDITS.md` 逐条登记；`store/` 物料与 `vibelab.yaml` 按规则填真实信息（AI 工具/模型如实、`repo_url`、标签/特性枚举；参赛前缀按当期表单/FAQ 复核）。
7. §8 无障碍与多输入全部条目；60dp 热区与 lint 干净；无黑边、无 emoji 图标。
8. §11 的 30 分钟 soak 证据与离线验收；README 更新为云息说明与构建/验证步骤；LICENSE 保留 MIT。

### 9.2 明确不做（v1.1+，参赛版不得留半成品入口）

- 账号、登录、云同步、多设备、排行榜、社交/分享卡片、UGC。
- 在线音频/流媒体、自定义音频导入、呼吸课程/引导语音/付费内容、健康平台（心率/睡眠）接入。
- Full Space `Stage` 与真实 3D 云/粒子/空间锚定（v1 云为 Planar 窗内 Compose Canvas 2D 绘制；Core ECS 3D 路径赛后再验证）。
- 凝视驻留（dwell）确认模式、语音控制、眼动追踪专属交互与 SensePack 运行时权限。
- 中文/英文以外语种、手机/平板 2D 版、数据导出文件、桌面小组件、定时提醒/后台练习。
- Agent 不对头显执行任何 adb 写操作（安装/启动/截图由用户本人执行；Agent 验证以编译、单测、lint、代码审查与可在 JVM/预览验证的逻辑为界）。

## 10. 工程基线与实现约束

- 本机构建：`JAVA_HOME=$HOME/.local/share/mise/installs/java/temurin-21 ANDROID_HOME=$HOME/Library/Android/sdk ./gradlew --offline assembleDebug testDebugUnitTest`；云端口径用 temurin-17 跑 `assembleRelease`；提交前 `python3 -I tools/vibelab_check.py`（检测到 APK 时追加 `zipalign -c -P 16` 与 ELF `p_align ≥ 0x4000` 检查）。
- 复用脚手架已验证件：`platform/SpatialApplication.kt`（`launch(::mainApp)`）、`platform/LaunchActivity.kt`（`SpatialLaunchActivity` + OnBackInvoked）、`spatial/SpatialHapticFeedback.kt`、`spatial/SpatialAudioCuePlayer.kt`、`tokens/SpatialTokens.kt`（扩展为云息令牌：新增云蓝/云白色板与云团参数，保留 `spatialGlassSurface`/`spatialHitTarget`）、`i18n/StarterStrings.kt` 双语模式、Manifest 容器 meta 与 R1001 三层图标数组。
- 关键 API 事实（详见 SPATIAL_API_NOTES）：控件只用 `com.pico.spatial.ui.design.*`（无 material3）；四个 Compose 聚合排除块必须保留；第二窗口用 `LocalSpatialNavigator.openWindowContainer/closeWindowContainer`；声明 `WindowContainer(id=…)` 不会自动打开；无 `Close` 图标；触觉/音频 Local 在无运行时环境可能 no-op，所有调用 try/catch；单例持有 `applicationContext`、不存 Activity 引用；长列表用 `androidx.compose.foundation.lazy.LazyColumn`。
- 建议包结构：`breath/BreathPatterns.kt`、`breath/BreathEngine.kt`（时钟注入以便单测）、`journal/JournalStore.kt`、`journal/JournalStats.kt`、`audio/AmbientMixer.kt`、`ui/BreathStageScreen.kt`、`ui/JournalWindow.kt`、`ui/SettingsSubwindow.kt`、`tokens/CloudbreathTokens.kt`、`i18n/CloudbreathStrings.kt`；测试位于 `app/src/test/kotlin/io/github/boulea7/cloudbreath/`。

## 11. 验收清单

**构建与静态检查**

- [ ] 规定 JDK21 命令下 `assembleDebug` 与 `testDebugUnitTest` 全绿；单测覆盖 §4.1 全部相位常量/周期与 §6.2 统计口径。
- [ ] JDK17 离线 `assembleRelease` 成功产出 unsigned APK；`python3 -I tools/vibelab_check.py` 无 FAIL；APK `zipalign -c -P 16` 与 `.so` `p_align ≥ 0x4000` 通过；ABI 仅 arm64-v8a。
- [ ] Manifest 无 `INTERNET`、无敏感权限；`settings.gradle.kts` 仅公开仓库、无 `mavenLocal()`；仓库无 `local.properties`/keystore/密钥。
- [ ] 离线构建全程不依赖网络；依赖与素材均在仓内或本机离线缓存。

**核心流程（真机操作由用户执行；Agent 以编译、单测、lint、代码审查与 JVM 可验逻辑为证据）**

- [ ] 首启进入 READY，30 秒内可开始；三种模式相位/周期与 §4.1 表逐毫秒一致（单测 + 常量审查）。
- [ ] 注视云捏合开始/暂停/继续；云缩放与相位同步、暂停冻结不跳变；按钮与 Space/Enter 等价。
- [ ] 3/5/10 分钟计时准确（暂停时长不计）；自然完成写 `completed=true` 并弹完成面板；提前结束确认与 60 秒规则正确。
- [ ] 第二窗口可打开/关闭/移动；打卡后日历格、连续天数、累计分钟、本月天数即时刷新；反复开关 20 次无异常。
- [ ] 月历翻月、今天标记、强度档、最近记录正确；streak 连续/昨天起算/断签用例通过。
- [ ] 三套音景与提示音可播放、循环、独立开关与音量、叠加混音、暂停/恢复、完成淡出；`ASSET_CREDITS.md` 与实际文件一一对应且全部 CC0。
- [ ] 中文默认、English 切换即时；减少透明度/字号/减少动效/触觉/音频设置杀进程重启后保留。

**稳定性与离线**

- [ ] 飞行模式（关闭所有网络）下：启动 → 配置 → 完整 3 分钟会话 → 打卡 → 日历窗 → 设置切换，全流程可用。
- [ ] 30 分钟连续运行 soak：循环至少 6 个会话（覆盖三种模式、3/5/10 时长、中途暂停、提前结束、音景切换与混音、日历窗反复开关、语言/透明度/字号切换）；无崩溃、ANR、卡死；logcat 无未捕获异常；`dumpsys meminfo` 内存无持续增长，MediaPlayer/AudioResource/文件句柄无泄漏；journal.json 多次原子写后可解析、`.bak` 恢复路径有效。
- [ ] 头显真机 30 分钟佩戴：云团亮度、字号、玻璃对比在彩色透视与暗环境下可读、无明显视疲劳；60dp 热区在眼手捏合下命中率良好（用户验收并记录）。

**人因、合规与提交**

- [ ] 所有可点区域 ≥60dp、间距 16/24dp；spatial-lint 与规则校验无 ergonomics 错误。
- [ ] UI 代码与截图目检：无黑色/深灰实色描边、无 emoji 图标；图标均为 PicoIcons 或单色矢量。
- [ ] 公开仓库内容无真实姓名、手机号、邮箱、序列号、内网 IP；`vibelab.yaml` 信息真实（AI 工具/模型按实际生产链填写）；物料尺寸/体积符合 `docs/VIBELAB_RULES.md` §5；提交信息为英文 conventional commits 并带规定的 Co-Authored-By 尾行；提交后记录 40 位 SHA 供 Vibe Lab 锁定；不 push、不对头显执行 adb 写操作。
