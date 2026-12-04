# 云息 Cloudbreath · 30 分钟头显浸泡（Soak）与稳定性审计清单

> 适用：PICO Space Pro（PICO OS 6 / PICO Spatial SDK 6.3.x）上的云息 `0.1.0`。
> 本文件是参赛要求的「30 分钟无崩溃运行」验收协议，同时记录 2026-12-04 对
> `core/` 与 `state/` 控制器/状态机做的代码审计、风险→代码位置对照，以及自动化
> 浸泡模拟 `SoakSimulationTest` 的覆盖范围与结果。
>
> 分工边界：头显由机主本人操作；Agent 不对头显执行任何 `adb` 写操作（不安装、
> 不启动、不注入事件）。下文 `adb` 命令全部是机主可选的只读观测命令，由机主
> 自行在本机终端执行。

## 1. 结论速览

- 自动化侧：新增纯 JVM、确定性假时钟、固定随机种子的 `SoakSimulationTest`，
  驱动 **46 个模拟分钟（2 760 个一秒步长，≥ 要求的 45 分钟）** 的真实
  `CloudbreathController` / `BreathSession` / `BreathTimeline` /
  `JournalRepository` / `JournalStore` / `JournalCodec` / `JournalWriteQueue`
  链路，断言无异常、状态机不变量、所有投影有界、持久化往返相等、计数器非负。
  测试在本机 JDK 21 下数秒内完成（< 20 s 硬性断言）。
- 代码审计侧：会话期间运行的核心控制器与状态机已具备单写者持久化队列、
  有界 UI 投影、归一化设置、可取消帧循环与有界复用的音频/播放器集合；
  本轮修复了审计中发现的低成本真实问题（见 §5），其余为已知、可观测、
  不影响 30 分钟稳定性的项，登记在 §4 表中。
- 真机侧：`SoakSimulationTest` 不能覆盖 GPU 渲染帧率、真实 MediaPlayer/
  音频路由、热与内存曲线、手柄/注视输入延迟；这些由 §2 的机主 30 分钟
  协议与 §3 的通过/失败判据验收。

## 2. 机主 30 分钟头显浸泡协议

### 2.1 开始前（约 5 分钟）

1. 头显电量 ≥ 80% 或接电源；佩戴贴合、瞳距调好；记录开始时间与头显温度手感。
2. 安装待验收包：云端构建产物或本机
   `JAVA_HOME=$HOME/.local/share/mise/installs/java/temurin-21 ANDROID_HOME=$HOME/Library/Android/sdk ./gradlew --offline assembleRelease`
   产出的 `app/build/outputs/apk/release/app-release-unsigned.apk`
   （需要真机安装时由机主用自己的签名/`-Pvibelab.localDebugSigning=true`
   构建后自行 `adb install`；Agent 不执行 adb）。
3. 保持/准备一份已有打卡数据（不要先清空），用于同时验证持久化与列表边界；
   若想测空状态也可先在「设置 → 数据与隐私 → 清空全部打卡数据」清空一次。
4. 可选：用 USB 连接头显并在机主自己的终端开启只读观测
   （包名 `io.github.boulea7.cloudbreath`）：

   ```sh
   # 内存：每 5 分钟看一次 TOTAL PSS / Java Heap / Native Heap / Graphics
   adb shell dumpsys meminfo io.github.boulea7.cloudbreath

   # 帧率与卡顿：浸泡结束后看 Janky frames 比例与各帧耗时
   adb shell dumpsys gfxinfo io.github.boulea7.cloudbreath

   # 崩溃 / ANR / 异常日志（只读过滤）
   adb logcat -v time | grep -E "cloudbreath|AndroidRuntime|FATAL|ANR"

   # 进程与线程数（线程数不应随会话数线性增长）
   adb shell dumpsys activity processes | grep -A2 cloudbreath
   ```

   没有 adb 环境也可以只做人工观测；命令不是验收必需项。

### 2.2 30 分钟流程与每 5 分钟检查点

启动云息后，按下面的脚本循环；**每 5 分钟（第 5/10/15/20/25/30 分钟）
停下来做一次检查点记录**（纸面或备忘录记：卡顿次数、音频异常、输入丢失、
温度、内存读数）。

| 时间 | 主动作（真实使用，不要只停在一个画面） | 每 5 分钟检查点要看什么 |
| --- | --- | --- |
| 0:00–5:00 | 主窗口默认 READY；切一次 English 再切回中文；打开「设置」子窗口，拖一次提示音音量、切字号/减少动效后关闭；打开「打卡日历」第二窗口；回到主窗口选「4-7-8 + 5 分钟」，注视云团捏合（或 Space）开始；打开日历看顶部伴侣条 | 云团缩放是否平滑无掉帧；开始时音景 800ms 淡入；相位切换有轻柔钟声且无爆音；伴侣条相位/秒数与主窗口一致；两个窗口都无半切文字/卡片 |
| 5:00 检查点 | 暂停一次（捏合/Space），停 10 秒，再继续 | 暂停时云/倒计时/伴侣条冻结；继续后时间不跳变；`dumpsys meminfo` 记第一次读数 |
| 5:00–10:00 | 让 4-7-8 跑到至少 2 个完整周期；中途拖动雨声音量、开关一次「森林鸟鸣」通道 | 音频淡入淡出正常、无重复叠音/杂音；滑块拖动跟手；配置锁定提示出现但不遮挡控件 |
| 10:00 检查点 | 再暂停/继续一次；切一次语言；开关设置子窗口 | 无卡顿累积；切换语言后所有文案即时变化且无截断/重叠；内存读数与 5 分钟相比不应大幅爬升 |
| 10:00–15:00 | 点「结束」→「继续练习」（验证结束确认卡 Continue 恢复）；再点「结束」→「结束并记录」，走到完成面板；点「查看打卡日历」看新记录 | 结束确认两条路径都正确；提前记录生成 `completed=false` 行；完成面板统计正确；日历最近记录出现新行且列表可滚动、最多 20 条投影 |
| 15:00 检查点 | 在日历窗口上下滚动最近记录与月历；翻历史月份再翻回（下月箭头禁用）；关闭日历 | 滚动顺滑、无卡片硬切；月份边界正确；`meminfo` 第三次读数；logcat 无 FATAL |
| 15:00–20:00 | 主窗口选「睡前放松」序列（8 分钟）开始；观察 180 秒处自动从共振切到 4-7-8，舞台胶囊变「序列 2/2」 | 序列分段自动切换无异常；节律/倒计时/云形变连续；提示音在换节律相位时正常 |
| 20:00 检查点 | 暂停序列 15 秒后继续；切语言；调节三通道音量 | 暂停不计时间、分段边界不错位；音频通道混音正常；温度是否明显升高 |
| 20:00–25:00 | 让序列自然跑完（或在第 25 分钟前用结束确认记录）；验证自然完成面板（「自然完成」标签、连续天数/累计分钟/本月打卡）；点「再来一次」立刻开新会话 | 自然完成只写一条打卡、只弹一次面板、完成音+触觉一次；「再来一次」配置与序列正确重放；`meminfo` 第四次读数 |
| 25:00 检查点 | 打开日历核对累计次数/分钟/连续天数与实际会话数一致；滚动趋势卡/月历；可选再抓一次 `gfxinfo` | 统计与记录一致；无重复打卡；线程数稳定；gfxinfo 无大量 janky frames |
| 25:00–30:00 | 再做 1–2 次短会话（可用「快速重置」或手动 3 分钟，或提前结束）；期间反复打开/关闭日历与设置、反复暂停/继续、切换语言 ≥ 5 次 | 全程输入（注视捏合/手柄扳机/键盘）无丢失或重复触发；无音频泄漏式叠音；画面始终可交互 |
| 30:00 收尾 | 让最后一个会话自然完成或结束记录；回到 READY；**彻底退出应用**（PICO 最近任务划掉或 `adb shell am force-stop io.github.boulea7.cloudbreath`，由机主执行）；重新启动云息，打开日历与设置 | 重启后打卡历史、语言、字号、音量、开关全部保留（journal.json + SharedPreferences 往返）；重启后首屏正常 |

### 2.3 每 5 分钟人工记录模板

```
时间点   卡顿/掉帧(次/主观)   音频异常( dropout/爆音/叠音 )   输入丢失/误触   头显温度(凉/温/热/烫)   meminfo TOTAL PSS(KB, 可选)   备注
05:00
10:00
15:00
20:00
25:00
30:00
重启后持久化：□ 打卡记录在  □ 设置在
```

## 3. 通过 / 失败判据

**通过（全部满足）：**

1. 30 分钟内无崩溃、无 ANR、无「应用无响应」；`logcat` 无 `FATAL EXCEPTION`。
2. 呼吸云/倒计时/伴侣条动画持续平滑；主观无持续卡顿；可选 `gfxinfo` 的
   Janky frames 占比维持在低位（经验阈值 < 5%，且无逐分钟恶化趋势）。
3. 音频：淡入淡出按设计工作；相位钟声/完成音不丢失、不重叠累积；
   暂停/恢复/结束后通道状态正确，无后台仍发声。
4. 输入：注视捏合、手柄射线+扳机、（如有）键盘 Space/数字键/C/S/Esc
   全程响应；按键自动重复被忽略，无一次捏合触发两次状态切换。
5. 内存（可选 adb）：`dumpsys meminfo` 的 TOTAL PSS 在初始爬升后进入平台期，
   最后 20 分钟无线性增长（允许 ±10% 波动）；Java/Native heap 不持续单调上升；
   进程线程数不随会话次数增长。
6. 热：头显背面无烫手感；未出现因热降频导致的持续掉帧（短暂温热正常）。
7. 数据：每个会话恰好产生一条打卡（自然/提前标签正确）；日历指标与记录一致；
   30 分钟后 force-stop 重启，journal 与设置完整保留。
8. 两个窗口（主窗口 / 打卡日历）与设置子窗口在反复开关后无重叠、无半切
   文字/卡片、无状态错乱。

**失败（任一即不通过，需修复后重跑完整 30 分钟）：**

- 任何崩溃 / ANR / 卡死需重启应用；
- 内存随会话数线性上涨且不回落（疑似泄漏），或 PSS 翻倍；
- 音频播放器/回调泄漏导致叠音、无声或退出后仍播放；
- 输入丢失到无法完成流程，或一次操作触发多次会话状态跳转；
- 明显持续掉帧、热降频或头显过热；
- 重启后打卡/设置丢失或统计错误。

## 4. 30 分钟风险 → 代码位置对照与审计结论

| 风险类别 | 代码位置 | 现有缓解（审计时已存在） | 本轮结论 / 残余项 |
| --- | --- | --- | --- |
| 帧循环协程不取消 / 每帧异常杀死循环 | `ui/BreathStageScreen.kt` `BreathStageScreen` 的 `LaunchedEffect(Unit){ while(true){ withFrameNanos { controller.pump() } } }`；`state/CloudbreathController.kt` `pump()` | `LaunchedEffect` 绑定组合生命周期，离开组合即取消；`pump()` 整体 `runCatching` 兜底，单帧错误不杀循环；引擎只累积 RUNNING 时间 | 无问题。截图测试渲染的是抽出的 `BreathStagePanel`（不含帧泵），真机帧泵由 Activity 生命周期持有 |
| 无限动画每帧分配对象 | `ui/CloudCanvas.kt` `drawCloudShape()`（每帧新建 `Path`、4 个 `Brush`、颜色/Offset 列表）；`ui/BreathCompanionBar.kt` `CompanionPulseDot` 的 `rememberInfiniteTransition` | 云形变是 `BreathFrame` 纯函数、无独立动画时钟；暂停/减少动效时云用静态 scale、脉冲点 `scale=1/alpha=1`；分配均为年轻代短生命周期对象，ART 常规 GC 可承受 30 分钟 | 低风险、不泄漏。**残余优化（未在本轮改动以避免视觉回归）**：可把与尺寸无关的静态 `Path`/`Brush` 用 `remember(size)` 缓存、halo 颜色按 `glowAlpha` 仅重建一个 brush；建议后续配合截图基线验证 |
| MediaPlayer / SoundPool / AudioTrack 未释放 | `audio/AmbientMixer.kt`（3 个循环通道 `LoopChannel` + 复用的 `cuePlayer`/`completePlayer` 共 ≤5 个 `MediaPlayer`）；`spatial/SpatialAudioCuePlayer.kt`（系统音效 player） | 播放器集合固定且跨会话复用，不按会话/重组新建；`release()` 移除 Handler 回调并释放全部 player；`AmbientMixer` 只持有 Application Context（`SpatialApplication.attach`），不持有 Activity；所有音频调用防御性 try/catch，无音频服务时静默降级 | 无增长型泄漏。`AmbientMixer.release()` 当前仅测试/未来退出路径调用；控制器是进程级单例、Application 作用域，进程死亡由系统回收，30 分钟 soak 内播放器数量恒定为 5 |
| 淡入淡出 Handler 回调 / 定时器残留 | `audio/AmbientMixer.kt` `fadeVolume()` / `fadeToken`；`state/JournalWriteQueue.kt` 单线程 `ScheduledExecutor` | 每次新淡入 `fadeToken` 自增，旧延时步骤触发时 token 不匹配即返回且不再续排；`release()` 用 `removeCallbacksAndMessages(null)`；写队列是 daemon 单线程、300ms 合并、`flush` 带 8s 超时、`shutdown()` 可供测试释放 | 无问题。写队列每控制器一个；生产用 `CloudbreathController.shared` 单例，测试注入并在结束 `shutdown()` |
| 协程 / 线程 / 监听器重复注册 | `platform/LaunchActivity.kt`（`OnBackInvokedCallback` onCreate 注册 / onDestroy 反注册）；`platform/SpatialApplication.kt`（`ActivityLifecycleCallbacks` 仅注册一次）；`ui/JournalWindow.kt` `DisposableEffect` 注册 `journalCloser` 并在 `onDispose` 清空 | 返回回调成对注册/反注册；Application 回调匿名对象只注册一次；日历窗 closer 用 `DisposableEffect(navigator)` 管理，控制器只保存单个 closer 引用（重复注册即覆盖）；Compose 状态订阅随组合自动取消 | 无问题。按键处理忽略 `repeatCount != 0`，避免长按重复切换 |
| 列表 / Map / 缓存无界增长 | `core/JournalStats.kt` `recent()`（上限 `BreathPatterns.MAX_RECENT_RECORDS=20`）、`monthGrid()`（固定 42 格）、`last7DayMinutes()`（固定 7）；`core/CloudbreathSettings.kt` `normalized()`（音量 0..1、字号三档、时长白名单、locale/program 归一）；`state/JournalView` 快照 | UI 投影全部有命名上限；设置任何写入都经 `normalized()`；`JournalRepository.records` 是**有意的全量持久历史**（连续天数/月历/统计需要），每条记录约数百字节、增长速率≈每会话一条，且「清空全部打卡」会删除主文件/备份/临时/隔离文件 | 投影有界（SoakSimulationTest 每步/检查点断言）。全量历史是设计而非泄漏；长期使用的 JSON 体积与 `JournalStore` 原子重写成本在可接受范围，后续可加按年归档（本轮不做） |
| Bitmap / 图片缓存持有 | 全仓 `app/src/main` 无 `Bitmap`/`BitmapFactory` 缓存；图标为 Vector/资源；截图测试只解析 PNG IHDR | 无 Bitmap 驻留风险 | 无问题 |
| 持久化写坏 / 恢复路径 | `core/JournalStore.kt`（tmp+fsync+原子 rename、`.bak` 复制、损坏隔离 `journal.corrupt-*.json`、高版本 schema 只读）；`core/JournalCodec.kt`（单条坏记录跳过、坏日期跳过、可选 `programId` 兼容）；`state/JournalWriteQueue.kt` 失败回调 | 写失败不影响内存打卡与完成面板，控制器发恢复提示 key；`onActivityStopped` 强制 flush | 本轮补充了 codec 数值字段的防御性归一（见 §5），防止损坏/手工编辑的越界数值进入统计 |
| 多窗口状态不一致 | `state/CloudbreathController.kt` 单例；`ui/JournalWindow.kt` 只读 `journalView`；`ui/BreathCompanionBar.kt` 读同一 `frame` | 主窗口写入后 `publishJournal()` 刷新快照，两窗口 Compose 状态同源；伴侣条在 READY/COMPLETED 返回 null 自动隐藏 | 无问题；SoakSimulationTest 断言 `controller.journalView.checkIns == repo.checkIns` |

## 5. 本轮审计修复（各带单元测试）

1. **`JournalCodec` 数值字段防御性归一**（`core/JournalCodec.kt`）：从磁盘恢复的
   `plannedMinutes` / `actualSeconds` 若被损坏或外部改写为负数 / 超大值，
   旧代码直接 `optInt` 进入 `CheckIn` 与 `JournalStats` 的 `sumOf`，可能产生
   负的累计分钟或 Int 溢出。现在解析时把 `actualSeconds` 钳到
   `0..MAX_RECORD_ACTIVE_SECONDS`（24 小时）、`plannedMinutes` 钳到
   `0..MAX_PLANNED_MINUTES`（120 分钟；负值归 0），正常 3/5/6/8/10 分钟记录与
   既有往返测试行为不变。新增 `JournalCodecSanitizeTest` 覆盖负值/超大值/
   正常值透传与统计非负。
2. **折叠处半切标题/卡片**（ITEM 1，见提交 `fix:`）：主配置面板滚动列在
   默认 1120×680 首屏把「音景」标题/分段、锁定提示或时长卡切在折叠边并被
   底部淡入洗白；调整折叠间距与淡入梯度，使滚动边落在组分隔空白处；
   日历窗口最近记录列表新增滚动感知底部淡入，伴侣帧重录后第二张卡片不再
   硬切。全部 11 张真实 Compose 截图重录并逐张目检。

> 说明：ITEM 1 的 UI 折叠修复由 Roborazzi 真实渲染截图测试 + 人工 Read PNG
> 验收；§5.1 的 codec 修复由纯 JVM 单测验收；46 分钟状态机浸泡由
> `SoakSimulationTest` 验收。

## 6. 自动化浸泡模拟结果（SoakSimulationTest）

- 命令：

  ```sh
  JAVA_HOME=$HOME/.local/share/mise/installs/java/temurin-21 \
  ANDROID_HOME=$HOME/Library/Android/sdk \
  ./gradlew --offline :app:testDebugUnitTest --tests "io.github.boulea7.cloudbreath.state.SoakSimulationTest"
  ```

- 场景：固定种子 `20261204`、假时钟起点 `2026-12-04 10:00 +08:00`，
  2 760 步每步推进 1 秒并调用 `controller.pump()`；种子动作流包含
  语言切换（抖动间隔）、READY 下配置微调、三种手动时长与两个引导序列的
  启动、自然跑完计划、6–95 秒活跃后提前结束（含结束确认卡确认/取消两条
  路径）、随机暂停/继续、完成面板「再来一次」、每 240 秒一次
  `onActivityStopped` 强制落盘 + 新建 `JournalStore` 重载逐字段相等、
  第 1 440 步清空全部打卡。
- 断言：无异常/无持久化错误；状态枚举合法；RUNNING/PAUSED 帧的
  progress/countdown/remaining 有界且 `plannedMs` 与当前计划一致；
  设置全部在归一化范围；`completionHapticSignal`/`revision` 单调非负；
  最近记录 ≤ 20 且等于 `min(总数,20)`、月历恒 42 格 6 周、趋势恒 7 柱、
  统计非负、每条记录 `0 ≤ actualSeconds ≤ plannedMinutes*60` 且计划时长
  ∈ {3,5,6,8,10}；保存→重载 `CheckIn` 列表与 codec 往返相等；
  同种子两次独立运行的最终记录 id 序列与完成计数完全一致（确定性）；
  主场景墙钟 < 20 s（测试内硬性断言）。
- 实测结果（JDK 21 Temurin，离线 Gradle，`testDebugUnitTest` XML 实测）：
  `SoakSimulationTest` 2 个用例全部通过，类耗时约 0.04 s，其中 46 分钟场景的
  模拟循环本体仅几十毫秒（测试内 `< 20 s` 硬性断言通过；墙钟随机器负载在
  33–37 ms 间波动，两次全量运行计数完全一致）。最近一次全量运行标准输出为
  `SOAK_RESULT seed=20261204 simMinutes=46 elapsedMs=37 committed=10
  natural=4 early=6 localeSwitches=71 pauses=62/resumes=62 playAgain=4
  checkpoints=11 finalRecords=7 persistErrors=0`（第 1 440 步清空后最终保留
  7 条记录；清空前后的完成计数累计为 10）。同种子两次独立 600 秒运行的
  最终记录 id 序列与自然/提前完成计数完全一致（确定性用例通过）。
  加入本测试与 codec 归一测试后，全量单测为 130 个、0 失败/0 错误/0 跳过
  （11 个 Roborazzi 截图测试仍全部通过）。
- **覆盖不到的部分**（必须靠 §2 真机协议）：真实 Skia/Compose 光栅化帧率与
  GPU/内存图形分量；`AmbientMixer` 的真实 `MediaPlayer`/音频路由与淡入
  时序（纯 JVM 测试不 attach Android Context，控制器 `mixer=null`）；
  PICO 运行时触觉/系统音效；头显热、电池、PSS/线程曲线；注视/射线/扳机的
  端到端输入延迟与空间窗口合成；Robolectric NATIVE 图形与真机渲染的细微
  字体度量差异（截图已用 xhdpi 限定符固定尺寸并人工目检）。

## 7. 复现与回归

```sh
# 全量单测 + Debug 组装（含 SoakSimulationTest 与 11 张截图测试）
JAVA_HOME=$HOME/.local/share/mise/installs/java/temurin-21 \
ANDROID_HOME=$HOME/Library/Android/sdk \
./gradlew --offline testDebugUnitTest assembleDebug

# 重录 store/screens 真实截图
JAVA_HOME=$HOME/.local/share/mise/installs/java/temurin-21 \
ANDROID_HOME=$HOME/Library/Android/sdk \
./gradlew --offline :app:recordStoreScreens

# 用变更帧重生成海报/详情图
.venv/bin/python tools/make_poster.py

# 提交物料/清单静态校验（要求 FAIL 0）
python3 -I /Users/ln/Developer/Personal/vibelab-starter/tools/vibelab_check.py /Users/ln/Developer/Personal/cloudbreath-xr
```
