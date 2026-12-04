# 云息 Cloudbreath · 3 分钟路演套件

> 适用：PICO Space Program / Vibe Lab 现场路演与评审演示。本文所有功能、按键与界面文案均与当前仓库代码一致（核对日期 2026-12-04）；演示前请按「演示前检查」走一遍。
>
> 一句话定位：云息是一款完全离线的 PICO 空间呼吸练习应用——把呼吸节律变成主窗口里一朵随相位缩放的原创柔白云团，并在独立的打卡日历第二窗口顶部提供实时「呼吸伴侣条」，练习完成自动打卡。

## 1. 三分钟分镜表（0:00–3:00）

| 时间 | 环节 | 演示者操作 | 评委看到 / 讲解要点 |
| --- | --- | --- | --- |
| 0:00–0:20 | 钩子 | 戴上头显，停在云息主窗口；不操作，观察待机云的装饰预览呼吸 | 1120×680dp 主窗口中央，原创 Canvas 柔白云以约 10.9 秒共振周期缓慢胀缩（READY 装饰预览，无相位文字/倒计时）；相位大字与 44sp 倒计时在 1:05 点开始后出现；顶部「云息 Cloudbreath」品牌栏、底部状态胶囊。台词：「这是云息，一个只把呼吸这件事做透的空间应用。」 |
| 0:20–0:45 | 问题 | 切到一张手机呼吸 App 的记忆点（口述即可，不展示第三方画面） | 痛点：节奏只能听或盯小屏、计时与打卡割裂、多数产品要账号联网、在头显里没有空间感。云息的答案：节律=空间云团 + 逐毫秒相位；打卡=完成自动写入第二窗口；全程离线、无账号、无权限。 |
| 0:45–0:55 | 选节律 | 注视「方块呼吸」卡片，捏合选中（或按键盘 `2`；手柄射线+扳机）；点「3 分钟」时长 | 三张节律卡：4-7-8（吸4·屏7·呼8）、方块（吸屏呼屏 4-4-4-4）、共振（约 5.5 次/分，默认）；选中卡变品牌蓝并出现对勾。讲解：三种节律的时间数学在纯 Kotlin 核心里逐毫秒实现，有单测。 |
| 0:55–1:05 | 首屏控件 | 先在左侧配置列内用射线按住上滑，露出滚动列末尾的「音景 无/雨/鸟鸣/风」分段；再指向配置面板底部固定的「提示音」一行，拨动开关、拖动音量；回到音景段点「雨」 | 本次版式重排后，「提示音」开关与音量是配置面板底部的固定紧凑行，默认首屏（1120×680）无需滚动即可见；音景四段（无/雨/鸟鸣/风）与选中通道音量在滚动列末尾，需在配置列内上滑露出，列底淡入提示可滚动；完整三通道混音在设置子窗口。 |
| 1:05–1:25 | 核心演示 | 注视云团捏合开始（或点蓝色「开始」按钮 / 按 `Space`）；保持注视云团约 20 秒 | 推荐方块呼吸：云团随 吸4→屏4→呼4→屏4 缩放明暗；相位大字「吸气/屏息/呼气」与倒计时秒数同步切换；若提示音开启，相位切换有轻柔钟声。讲解：云形变是 `BreathFrame` 的纯函数，暂停冻结不跳变。 |
| 1:25–1:35 | 暂停/继续 | 捏合云团（或点「暂停」/按 `Space`）；再一次恢复 | 暂停时云团上出现「已暂停」胶囊，相位与数字冻结，CTA 变「继续」；暂停不计活跃时间。 |
| 1:35–1:50 | 多窗口 | 点顶部「打卡日历」按钮（或按 `C`）打开第二窗口；指向窗口顶部条 | 760×980dp 独立日历窗口打开；顶部 slim「实时呼吸伴侣条」：小云点脉冲 +「吸气」+「2 秒」+ 相位进度条，与主窗口同一状态源实时一致；下方四指标（连续天数/累计分钟/练习次数/本月打卡）、近 7 天趋势柱、六周月历五档强度格与粗对勾。 |
| 1:50–2:25 | 空间特性与闭环 | 按 `S` 或点「设置」打开右侧子窗口，切一次语言（点 `EN`/「中文」），展示字号/透明度/动效开关后关闭；回到主窗口点「结束」→「结束并记录」；在完成面板点「查看打卡日历」 | 设置 Subwindow（360dp 右侧悬浮）：中英双语即时切换、三档字号、减少透明度实底、减少动效、触觉/提示音、三通道 CC0 音景混音、清空数据二次确认。结束确认→完成面板（本次文案 + 连续天数/累计分钟/本月打卡 + 再来一次/查看打卡日历/返回）；进入日历可见新记录行，伴侣条在会话结束后自动隐藏。强调：主窗口、日历窗、设置子窗口共享同一个 `CloudbreathController` 单例。 |
| 2:25–2:45 | 开源与工程 | 摘下头显或切到投屏画面，展示仓库 README / 商店详情图 | 代码 MIT 开源（仓库 `github.com/Boulea7/cloudbreath-xr`）；音景为 CC0 并逐条署名；163 个测试全绿（145 个纯 JVM 领域/状态/i18n/ui 测试，含 46 模拟分钟固定种子浸泡 `SoakSimulationTest`、五序列边界与跨窗控制契约、codec 数值归一、序列名回显与日格过滤契约，+ 18 个 Roborazzi/Robolectric 真实 Compose 截图测试，覆盖中英/特大字号/引导/日格矩阵）；30 分钟头显浸泡协议见 `docs/SOAK_CHECKLIST.md`；商店 1 张横版海报 + 1 张方海报 + 6 张 2560×1440 详情图全部由 JVM 渲染的真实界面合成；CI 构建 release 并跑规则校验；Manifest 不声明任何权限。 |
| 2:45–3:00 | 收尾 | 回到主窗口 READY 画面（完成面板点「返回」），云团恢复待机 | 台词：「云息 Cloudbreath——完全离线的空间呼吸伴侣。代码、素材、测试与物料都在公开仓库，欢迎评审复现。」停在主窗口与海报同框画面。 |

时间控制：现场演示的练习一律选「方块呼吸 + 3 分钟」，一个完整周期 16 秒，20 秒内可让评委看到全部三种相位；不要在台上等 8 分钟序列或 5 分钟自然完成，闭环用「结束并记录」快速到达完成面板。可选在配置面板点「深度睡眠」（五序列 3+2 网格中品牌蓝选中态 + 序列说明「共振 5 分钟 → 4-7-8 10 分钟」）讲 15 分钟睡前叙事，只点选不开始，避免台上等待。

## 2. 头显演示操作手册（Runbook）

### 2.1 演示前检查（开场前 10 分钟）

1. 头显电量充足、佩戴贴合、瞳距调好；PICO OS 6 / PICO Spatial SDK 6.3.x 环境；投屏或录制链路正常。
2. 云息已安装并能从 PICO 启动器找到「云息」（英文系统下显示 `Cloudbreath`）。安装包由云端构建或本机 `./gradlew assembleRelease` 产物提供；Agent 不执行 adb 安装，安装由本人完成。
3. 先完整彩排一遍下面的步骤；确认音量：头显媒体音量非零，应用内「提示音」开关打开、音量约 35%，音景选「雨」且音量约 40%（均为默认值）。
4. 准备好兜底输入：PICO 手柄电量充足并已配对；如有物理键盘可蓝牙配对备用。
5. 若要展示有数据的日历：彩排时先完成 1–2 次练习（或使用仓库截图中的示例数据口径）；现场全新安装的日历为空状态也是真实界面（空趋势占位 + 空月历 + 空记录文案），可如实讲解。

### 2.2 正式步骤（按顺序）

| # | 操作（头显内） | 评委应看到 | 代码依据 |
| --- | --- | --- | --- |
| 1 | 从启动器打开「云息」 | 主窗口 `MainPlanarWindow`，默认 1120×680dp；左侧配置面板、中央云团待机、右下蓝色「开始」；底部玻璃状态胶囊显示「准备就绪」 | `AndroidManifest.xml` 的 `pico.spatial.windowcontainer.defaultsize=1120x680`；`Main.kt` `DefaultWindowContainer` |
| 2 | 注视左侧「方块呼吸」卡，待悬停高亮后捏合；或手柄射线指向卡片扣扳机；或键盘按 `2` | 「方块呼吸」卡变品牌蓝 + 对勾，其余卡变淡（READY 下不锁定） | `BreathStageScreen.kt` `ModeCard` 的 `spatialHoverEffect()+clickable`；快捷键 `KEYCODE_2`（仅 READY、无遮罩时生效） |
| 3 | 点「3 分钟」分段 | 「3 分钟」选中蓝底；默认选中是「5 分钟」 | `CloudControls.kt` `CloudChoiceChip`；`BreathStageScreen.kt` 时长组 |
| 4 | 视线移到左侧面板最底部的「提示音」紧凑行 | 同一行内有喇叭图标、「提示音」标签、开关（默认开）、音量滑块（默认 35%）与百分比；无需滚动即完整可见 | `CloudControls.kt` `CueSoundCompactRow`；`BreathStageScreen.kt` `ConfigPanel` 固定页脚 + 滚动区底部淡入 |
| 5 | 捏合「提示音」开关一次再打开；拖动滑块到任意值；然后在左侧配置列内用射线按住上滑，露出滚动列末尾的「音景 无/雨/鸟鸣/风」分段，点「雨」 | 开关/滑块即时响应并持久化；上滑后音景四段与选中通道音量完整可见，「雨」段选中；设置经 `SharedPreferences` 立即保存 | `CloudbreathController.updateSettings`；`platform/SettingsPrefs.kt`；`BreathStageScreen.kt` `SoundscapeSegmentedRow`（滚动列末尾）与 `CueSoundCompactRow`（固定页脚） |
| 6 | 注视中央云团捏合（或点「开始」按钮；或按 `Space`） | 会话开始：CTA 变「暂停」、出现「结束」；云团按方块节律缩放；相位「吸气」+ 倒计时（4→3→2→1），随后「屏息」「呼气」；剩余时间与进度条出现 | `BreathStageScreen.kt` `StagePanel` 云点击 `onCloudToggle`；`CloudCanvas.kt`；`core/BreathTimeline.kt` |
| 7 | 观察约 20 秒 | 依次看到 吸气/屏息/呼气/屏息 与秒数；相位切换时若提示音开启有钟声；云的缩放与相位进度一致 | `core/BreathPatterns.kt` 方块 4-4-4-4；`audio/AmbientMixer.kt` / `spatial/SpatialAudioCuePlayer.kt` |
| 8 | 捏合云团或点「暂停」（或 `Space`） | 「已暂停」胶囊覆盖云团，相位/数字冻结，CTA 变「继续」；再操作一次恢复 | `CloudbreathController.pauseSession/resumeSession`；`BreathStageScreen.kt` 暂停徽标 |
| 9 | 点顶部「打卡日历」按钮（或按 `C`）打开日历窗；练习中直接点伴侣条尾部的品牌蓝暂停按钮（或在无焦点控件时按 `Space`），再点一次（播放图标）继续 | 独立第二窗口 `cloudbreath_journal`（默认 760×980dp）打开；顶部伴侣条显示当前相位（如「吸气 2 秒」+ 进度条 + 脉冲云点），条尾实心蓝按钮在 RUNNING 时为白色暂停 glyph、PAUSED 时换播放 glyph 与「继续」语义；点暂停后主窗云团冻结并显示「已暂停」，再点继续恢复——跨窗口控制同一练习；日历/指标/趋势可见。空日历的记录卡内有主色「开始第一次呼吸」CTA，点击即从日历窗启动练习 | `Main.kt` `WindowContainer(CLOUDBREATH_JOURNAL_ID, 760, 980)`；`ui/JournalWindow.kt`（`onToggleSession`/`onStartFirst` + bubble `onKeyEvent` Space）；`ui/BreathCompanionBar.kt`（独立 IconButton + `BreathCompanionMapper.snapshot.paused` 开关图标）；`state/CloudbreathController.toggleSession/startSession` |
| 10 | 在日历窗内展示月历翻页箭头、趋势柱、最近记录；点一个有记录的日期格（如今天 4 日）打开当日记录卡，点遮罩或卡内「关闭」收起；最后按 `C` 或 `Esc` 或点标题行「关闭」 | 月份可翻历史月，到当前月时右箭头为不透明暖灰禁用态（点击空操作）；趋势卡标题带分钟单位，最高柱与今日柱上方显示分钟数、柱下有暖灰基线；今天格有渐变环 + 右上角蓝点；点日格弹出当日记录卡（日期、序列/模式+分钟、完成标记）；`C/Esc/标题关闭` 关闭窗口并回到主窗口 | `JournalWindow.kt` 月份切换、`CalendarCell`（56dp 视觉格 + 60dp 热区 + `clickable` 下钻）、`DayRecordsOverlay`、`recentRecordSubtitle` 与 `onPreviewKeyEvent`（Esc/C 关闭） |
| 11 | 点顶部「设置」（或按 `S`） | 右侧 360dp `Subwindow`：语言、字号三档、减少透明度、减少动效、触觉、提示音、三通道音景混音、数据隐私、关于 | `ui/SettingsSubwindow.kt`；`BreathStageScreen.kt` `S` 快捷键与 `Subwindow` 宿主 |
| 12 | 点主窗口顶部 `EN` 圆形按钮 | 全界面即时切英文（按钮变「中文」）；再点切回中文 | `CloudbreathStrings.kt` 中英双语数据类；`CloudbreathController.toggleLocale` |
| 13 | 回到主窗口点「结束」→ 确认卡「结束并记录」 | 弹出结束确认（显示已练习时长）；确认后出现完成/记录面板：模式时长、连续天数、累计分钟、本月打卡；可「再来一次」「查看打卡日历」「返回」 | `EndConfirmCard` / `CompletionPanel`（`ui/Overlays.kt`）；`CloudbreathController.confirmEndEarly` |
| 14 | 点「查看打卡日历」 | 日历窗中出现刚写入的记录行（提前结束标「提前结束」，自然完成标「自然完成」）；此时会话已结束，顶部伴侣条隐藏 | `JournalRepository.append` → `journalView` 快照；`BreathCompanionMapper.snapshot` 对 COMPLETED 返回 null |
| 15 | 点完成面板「返回」 | 回到 READY 主画面，云团恢复待机；路演收尾 | `CloudbreathController.backToReady` |

### 2.3 兜底方案（注视/捏合失败时）

按优先级使用，三条输入路径在代码中等价汇聚到同一批控制器动作：

1. **手柄路径（首选兜底）**：用 PICO 6DoF 手柄射线指向任意控件，悬停高亮后扣扳机即点击（与注视捏合走同一套 Compose `clickable` / PICO 控件）。指向中央云团或「开始/暂停」按钮扣扳机即可切换会话；指向顶部「打卡日历 / 设置」按钮打开对应表面。手柄 **B/Y 键**触发系统返回链，依次关闭：清空确认 → 结束确认 → 设置子窗口 → 结束确认 → 完成面板 → 日历窗 → 退出应用（`platform/LaunchActivity.kt` 注册 `OnBackInvokedCallback`，调用 `CloudbreathController.handleBackNavigation()`）。
2. **物理键盘路径（代码已实现并可在彩排时验证）**：蓝牙键盘连接头显后——
   - `Tab` 在控件间移动焦点，`Enter` 激活当前聚焦的 PICO 按钮/开关/滑块（主窗口刻意不在捕获阶段拦截 Enter，保证聚焦控件自身响应）；
   - `Space`：当焦点不在按钮/开关/芯片上时，全局等价切换 开始/暂停/继续；若焦点在某个控件上，Space 先激活该控件（与 PICO 焦点链一致）；
   - `1` / `2` / `3`：READY 且无遮罩时分别选 4-7-8 / 方块 / 共振；
   - `C`：主窗口打开日历窗；日历窗内 `C` 或 `Esc` 关闭日历；日历窗内 `Space` 在焦点不在按钮/箭头/CTA 上时经 bubble 阶段全局切换同一练习（焦点在伴侣条暂停按钮、月份箭头或空日历 CTA 上时由控件自身先消费 Space 激活）；
   - `S`：打开设置子窗口；`Esc`：走完整返回优先级链。
   - 以上键位见 `BreathStageScreen.kt` 的 `onPreviewKeyEvent` / `onKeyEvent` 与 `JournalWindow.kt` 的 `onPreviewKeyEvent`。
3. **追踪/佩戴问题**：重新佩戴、调整瞳距与光照；若注视点漂移，直接改用手柄射线，不要反复尝试捏合造成冷场。
4. **无声**：检查头显媒体音量与应用内「提示音」开关/音量、音景通道开关；所有音频为随 APK 分发的本地 CC0 OGG，不依赖网络。
5. **窗口找不到**：主窗口是默认启动窗口；日历窗只在点击「打卡日历」或按 `C` 后声明打开，可用 PICO 系统窗口管理切换 `cloudbreath_journal`；设置是主窗口右侧悬浮 Subwindow，不是独立窗口。
6. **会话进行中改不了节律/时长**：这是有意的锁定（界面有「练习进行中，模式与时长将在下次练习生效」提示，未选中卡片变淡）；先「结束」并记录或等本次结束，回到 READY 再选。

## 3. 官方评分维度 → 云息功能与代码对照

| 评分维度（分值） | 云息对应实现（均为仓库现有功能） | 关键文件引用 |
| --- | --- | --- |
| 创新（25） | ① 呼吸节律不是静态动画，而是由纯 Kotlin 时间线逐毫秒计算 `BreathFrame`（相位/相位进度/倒计时/周期/会话进度），原创 Canvas 云是帧的纯函数；② 五个无语音练习序列（睡前放松 8 分钟、快速重置 6 分钟、深度睡眠 15 分钟、考前镇定 5 分钟、专注准备 5 分钟单段）以 3+2 FlowRow 网格呈现，按半开分段边界自动切换节律并显示「序列 i/n」胶囊；③ 第二日历窗口顶部「实时呼吸伴侣条」与主窗口共享同一控制器状态：既跨窗口镜像 吸/停/呼 + 秒数 + 相位进度 + 脉冲云点，又在条尾提供品牌蓝暂停/继续按钮（图标与语义随 PAUSED 切换），空日历记录卡另有「开始第一次呼吸」主 CTA，可在日历窗直接控制同一练习、主窗云团与「已暂停」徽标实时联动；④ 完全离线、零权限、无账号的空间健康闭环 | `core/BreathTimeline.kt`、`core/BreathPatterns.kt`、`core/SessionProgram.kt`、`ui/CloudCanvas.kt`、`ui/CloudIcons.kt`、`ui/BreathCompanionBar.kt`、`state/CloudbreathController.kt`、`AndroidManifest.xml` |
| 界面视觉（15） | 统一白色液态玻璃令牌体系（暖奶白玻璃面、1dp 渐变反光边、暖墨文字、雾云蓝强调色、五档日历蓝阶）；圆角/间距/字号/阴影全部令牌化；原创云标与云团矢量；中英双语全套文案；商店物料为真实 Compose 界面的 JVM 渲染 + Pillow 合成（海报 2560×1440、6 张详情图），字体随仓 OFL Noto Sans SC | `tokens/CloudbreathTokens.kt`、`i18n/CloudbreathStrings.kt`、`ui/CloudControls.kt`、`tools/make_poster.py`、`store/README.md`、`store/screens/` |
| 交互体验（15，含多窗口） | 三通道输入等价：注视+捏合（系统输入链 + `spatialHoverEffect`/`clickable`）、手柄射线+扳机与 B/Y 返回、物理键盘（Space/1/2/3/C/S/Esc，Tab+Enter 焦点激活）；所有可点区域 ≥60dp；暂停冻结、结束二次确认、Android 13+ 返回优先级链；多窗口：默认主窗口 + 独立 `cloudbreath_journal` WindowContainer（760×980）+ 右侧设置 Subwindow（360）+ 底部 Augment 状态胶囊；日历窗与主窗口实时同步，伴侣条固定顶部；无障碍：双语、三档字号、减少透明度/动效、触觉可关、语义 contentDescription | `ui/BreathStageScreen.kt`、`ui/JournalWindow.kt`、`ui/BreathCompanionBar.kt`、`ui/SettingsSubwindow.kt`、`platform/LaunchActivity.kt`、`Main.kt`、`tokens/CloudbreathTokens.kt`（`spatialHitTarget`） |
| 功能设计（25） | 完整练习闭环：三种节律 + 五个序列 + 3/5/10/15/20 五档时长；开始/暂停/继续/结束确认/自然完成；相位提示钟声 + 三通道 CC0 音景（独立开关/音量/混音、淡入淡出）+ 完成音 + 触觉；完成自动打卡（自然/提前），月历五档强度、粗对勾、今天环、翻月限制；近 7 天趋势、连续天数/累计分钟/次数/本月天数、最近记录；设置持久化；journal JSON 原子写 + `.bak` 备份 + 损坏隔离恢复；恢复提示条 | `core/BreathSession.kt`、`core/CheckIn.kt`、`core/JournalStore.kt`、`core/JournalRepository.kt`、`core/JournalStats.kt`、`core/CloudbreathCalendar.kt`、`core/CloudbreathSettings.kt`、`audio/AmbientMixer.kt`、`spatial/SpatialAudioCuePlayer.kt`、`spatial/SpatialHapticFeedback.kt`、`platform/SettingsPrefs.kt` |
| 完成度（10） | 163 个测试全绿（145 纯 JVM 核心/状态/i18n/ui 单测，含 46 模拟分钟浸泡 `SoakSimulationTest`、codec 数值归一、五序列半开边界、`JournalControlWiringTest` 跨窗控制契约、伴侣条相位映射专测、`JournalRecentRecordCopyTest` 双语序列回显与 `JournalStats` 按日过滤/跨月契约；+ 18 个 Roborazzi/Robolectric 真实 Compose 截图测试）；CI 在 JDK17 构建 unsigned release 并跑规则校验与 Python 工具测试；文档齐全（README、PRIVACY、docs/SPEC、docs/SOAK_CHECKLIST、store/README、ASSET_CREDITS、本路演套件）；vibelab.yaml 清单与 6 张详情图/海报/图标齐备并通过官方检查器（0 FAIL）；`spatial-lint --strict` 0 error 0 warning | `app/src/test/`、`app/src/test/kotlin/io/github/boulea7/cloudbreath/ui/BreathCompanionMappingTest.kt`、`app/src/test/kotlin/io/github/boulea7/cloudbreath/ui/JournalRecentRecordCopyTest.kt`、`app/src/test/kotlin/io/github/boulea7/cloudbreath/state/SoakSimulationTest.kt`、`.github/workflows/ci.yml`、`vibelab.yaml`、`docs/SPEC.md`、`docs/SOAK_CHECKLIST.md`、`PRIVACY.md`、`ASSET_CREDITS.md` |
| 路演（10） | 本文件提供 3 分钟逐秒分镜、15 步头显操作手册（每步含评委所见与代码依据）、注视失败时的手柄/键盘兜底、评分对照与 8 个问答；商店 6 张详情图按叙事排序（舞台→音景→日历→伴侣条→完成闭环→无障碍），可直接配合讲解 | `docs/ROADSHOW.md`（本文件）、`store/detail-1.jpg`…`store/detail-6.jpg`、`store/poster-2560x1440.jpg`、`store/README.md` |

## 4. 评委可能问的 8 个问题（诚实简答）

**Q1：云息的创新点是什么？和手机上的呼吸 App 有什么不同？**
A：三点空间化差异：呼吸节奏是驱动原创 3D 感云团的逐毫秒相位函数，而不是播动画；打卡日历是独立第二窗口，练习时顶部还有与主窗口实时同步的呼吸伴侣条；整个体验在头显里用注视捏合/手柄/键盘三通道操作，且完全离线、无账号、不申请任何权限。需要诚实说明：当前版本是 PICO Spatial Compose 的**平面窗口**空间 UI（玻璃材质、视点跟随胶囊、6DoF 控制器），还不是全体积 3D 云或透视空间锚定。

**Q2：呼吸节律的参数有科学依据吗？**
A：4-7-8（吸 4 屏 7 呼 8）、箱式 4-4-4-4、共振约每分钟 5.5 次（吸 5.5s 呼 5.4s）都是常见的放松呼吸练习参数。我们把相位时长、半开区间边界、倒计时取整全部放在纯 Kotlin 核心里，并有逐毫秒单测（如 2.8s 进入 4s 吸气时倒计时为 2）。云息是练习工具，不是医疗设备，不提供诊断或治疗建议。

**Q3：两个窗口的数据和相位是怎么同步的？**
A：应用是单进程，`Main.kt` 把同一个 `CloudbreathController.shared` 单例传给主窗口、日历 `WindowContainer` 和设置子窗口。控制器用 Compose 可观察状态持有 `settings`、`sessionStatus`、`frame`（最新 `BreathFrame`）和 `journalView`；主窗口的帧泵每帧调用 `controller.pump()` 更新 `frame`，日历窗的伴侣条与主舞台读取的是同一个字段，所以相位、秒数、进度天然一致；打卡写入后 `journalView` 快照刷新，日历实时重组。同步范围是同设备同进程，没有跨进程或跨设备同步。

**Q4：任务提到 SharedFlow/StateFlow，为什么代码里是 Compose State？**
A：本项目的 UI 状态源是控制器上的 Compose `mutableStateOf`（`settings`/`sessionStatus`/`frame`/`journalView`），它本身就是可观察状态，主窗口与第二窗口在同一 Compose 运行时中订阅；伴侣条的相位映射是纯函数 `BreathCompanionMapper` 并有独立单测。引入额外 Flow 层不会改变「同一状态源」的事实，反而增加样板；如果后续要跨进程或后台服务，再把控制器状态桥接到 StateFlow 即可。

**Q5：隐私和权限怎么做的？**
A：`AndroidManifest.xml` 没有声明任何 `uses-permission`，因此没有 INTERNET 权限，也不申请麦克风/相机/位置；不集成统计、广告或崩溃上报 SDK，依赖只有 AndroidX 与 PICO Spatial SDK。设置存 `SharedPreferences`；打卡数据以 org.json 原子写在应用私有目录 `filesDir/cloudbreath/journal.json`（临时文件 + fsync + 改名，保留 `.bak`，损坏隔离并尝试恢复），`allowBackup="false"`；三套音景与提示音是随 APK 分发的 CC0 音频，播放不产生网络请求。

**Q6：无障碍和输入兼容性如何？**
A：界面全量中英双语；字号有标准/大/特大三档并作用于所有文字；可关闭减少透明度（切换纯白实底）与减少动效；可关闭触觉与提示音；所有可点区域通过 `spatialHitTarget` 保证 ≥60dp；控件带 `contentDescription`/选中语义，伴侣条合并为一个语义节点。输入支持注视+捏合（由 PICO 系统输入链提供悬停与点击）、手柄射线+扳机与 B/Y 返回、物理键盘快捷键。局限：我们没有在系统读屏（TalkBack）上做真机专项验证，注视追踪体验依赖头显系统与佩戴状态，所以路演准备了手柄/键盘兜底。

**Q7：测试和质量验证到什么程度？**
A：本地 JDK 21 + Android SDK 离线跑 `testDebugUnitTest assembleDebug`：163 个测试全部通过（145 个纯 JVM 测试覆盖节律数学、五序列边界、暂停计时、streak、近 7 天聚合、日历档位、JSON 恢复与数值归一、设置归一化、完成竞态、写队列、46 模拟分钟固定种子浸泡 `SoakSimulationTest`、`JournalControlWiringTest` 跨窗暂停/继续/CTA 契约、序列名双语回显与日格过滤/跨月，以及 7 个伴侣条相位映射测试；18 个 Robolectric NATIVE + Roborazzi 测试渲染真实 Compose 树并产出商店截图，矩阵含中英、1.3 倍特大字号、首次引导与日历日格下钻）。CI 在 JDK 17 构建 release unsigned APK 并运行官方规则检查器与 Python 工具测试；最终物料通过 `vibelab_check.py`（0 FAIL，含 zipalign 与 16KB ELF 对齐）。30 分钟真机浸泡协议与风险审计见 `docs/SOAK_CHECKLIST.md`。边界：开发环境不执行 adb，真机安装、30 分钟 soak 与真机截图由用户在 PICO Space Pro 上验收；JVM 截图证明的是同一套 Compose 树与令牌，不等同于真机渲染。

**Q8：现在的完成度和已知局限是什么？下一步？**
A：已交付完整闭环：配置（三节律/五序列/五档时长/音景/提示音）→ 练习（云舞台、相位倒计时、钟声、音景、触觉、暂停/结束）→ 完成（面板 + 自动打卡 + 统计）→ 第二窗口（伴侣条、趋势、月历、最近记录）→ 设置（双语/字号/透明度/动效/混音/清空/关于）→ 商店物料与开源仓库。已知局限：仅构建 arm64-v8a，针对 PICO Spatial SDK 6.3.4 与 PICO OS 6 验证；练习序列为固定五组、暂不支持自定义编排；音景为三通道；没有账号、云同步、社交、课程或语音引导；路演现场建议用 3 分钟方块呼吸演示。后续可做：真机截图替换 JVM 商店图、更多序列与音景、读屏专项、跨窗口拖拽/窗口位置记忆、可选的健康数据导出。

## 5. 复现命令（评审/维护者）

```sh
# 代码 + 全部单测 + Debug APK（本机 JDK 21）
JAVA_HOME=$HOME/.local/share/mise/installs/java/temurin-21 \
ANDROID_HOME=$HOME/Library/Android/sdk \
  ./gradlew --offline testDebugUnitTest assembleDebug

# 重新渲染 18 张真实 Compose 商店截图到 store/screens/，并构建 Release APK
JAVA_HOME=$HOME/.local/share/mise/installs/java/temurin-21 \
ANDROID_HOME=$HOME/Library/Android/sdk \
  ./gradlew --offline :app:recordStoreScreens assembleRelease

# 由真实截图合成海报与 detail-1..6（仓库 .venv 已装 Pillow）
.venv/bin/python tools/make_poster.py

# 官方清单/物料/APK 规则检查（仓库自带检查器，要求 0 FAIL）
python3 -I tools/vibelab_check.py
```

物料与截图管线的完整说明见 [store/README.md](../store/README.md)，产品规格见 [docs/SPEC.md](SPEC.md)，隐私说明见 [PRIVACY.md](../PRIVACY.md)。
