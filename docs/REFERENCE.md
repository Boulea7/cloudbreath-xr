# 云息 · 界面与物料参考

[返回首页](../README.md)

## 截图与商店物料

横版主海报与六张详情图由 `tools/make_poster.py` 把**真实 Compose 界面**
（Roborazzi/Robolectric 在 JVM 上渲染的 `store/screens/real-*.png`，与真机
同一套 Compose 树、颜色、圆角与文案令牌）按左标题右界面版式合成，文字使用
随仓 OFL Noto Sans SC；商店图标由 `tools/make_icon.py` 基于原创云标
（与应用内 `CloudbreathIcons.CloudBrand` 同一条贝塞尔路径）生成。

| 横版主海报 `store/poster-2560x1440.jpg`（2560×1440） | Space Program 方海报 `store/square-poster-1024.jpg`（1024×1024） |
| --- | --- |
| ![云息 Cloudbreath 横版主海报](../store/poster-2560x1440.jpg) | ![云息 Cloudbreath 方海报](../store/square-poster-1024.jpg) |

详情图（均为 2560×1440，真实界面合成）：

| `store/detail-1.jpg` 呼吸舞台（4-7-8 吸气进行中） | `store/detail-2.jpg` 音景混音 · 三通道 CC0 | `store/detail-3.jpg` 打卡日历第二窗口（近 7 天趋势） |
| --- | --- | --- |
| ![云息详情图：空间呼吸舞台](../store/detail-1.jpg) | ![云息详情图：音景混音设置](../store/detail-2.jpg) | ![云息详情图：打卡日历](../store/detail-3.jpg) |

| `store/detail-4.jpg` 完成闭环 · 自动打卡与成长统计 | `store/detail-5.jpg` 无障碍设置 · 中英 / 字号 / 透明度 / 动效 | `store/detail-6.jpg` 打卡日历 · 顶部实时呼吸伴侣条 |
| --- | --- | --- |
| ![云息详情图：完成面板](../store/detail-4.jpg) | ![云息详情图：无障碍设置](../store/detail-5.jpg) | ![云息详情图：日历伴侣条](../store/detail-6.jpg) |

商店图标 `store/icon-1024.jpg`（1024×1024，品牌蓝玻璃卡片 + 居中留白的发光柔白云团，
单一卡片框架；包内另有 PXRC-Package-R1001 三层图标与 SDF 深度掩码）：

![云息 Cloudbreath 应用图标](../store/icon-1024.jpg)

**可选真机补拍**：现有商店图已使用 JVM 渲染的真实 Compose 界面；若日后在
PICO Space Pro（PICO OS 6）上补拍 2560×1440、JPG/PNG、单张 ≤5 MiB 的真机
截屏，可放入 `docs/screenshots/` 并通过 `tools/make_poster.py --screenshot`
/ `--stage` / `--settings` / `--journal` 替换对应来源后重跑管线：

- [ ] `docs/screenshots/01-stage.png` — 主窗口呼吸舞台：柔白云团、相位文字与 44sp 倒计时
- [ ] `docs/screenshots/02-patterns-sound.png` — 三种节律、3/5/10/15/20 分钟五档时长与三通道 CC0 音景混音
- [ ] `docs/screenshots/03-journal.png` — 第二窗口打卡日历：五档月历强度格、连续天数与累计统计
- [ ] `docs/screenshots/04-complete.png` — 完成面板与自动打卡反馈
- [ ] `docs/screenshots/05-settings.png` — 设置：中英切换、三档字号、减少动效、数据与隐私说明

物料生成与校验流程见 [store/README.md](../store/README.md)。

## 屏幕清单

| 窗口 / 表面 | 内容 |
| --- | --- |
| 主窗口 `MainPlanarWindow`（默认 1120×680 dp，`Form.Planar`） | 顶部品牌与「打卡日历 / 语言 / 设置」；左侧配置面板：可滚动列含顶部「练习序列」组（睡前放松 / 快速重置 / 深度睡眠 / 考前镇定 / 专注准备五张序列卡，3+2 FlowRow 网格 + 选中序列文案）、三模式卡、3/5/10/15/20 五档时长 FlowRow 芯片（默认一行、特大字号换行）、音景 无/雨/鸟鸣/风 分段与所选通道音量（滚动区底部有 淡入），面板底部固定紧凑「提示音」开关 + 音量行（首屏 scroll=0 即可见）；中央云舞台（Canvas 云、相位名、44sp 倒计时、序列分段胶囊、暂停徽标、剩余 mm:ss、总进度条、周期数）；主 CTA（开始/暂停/继续）与「结束」；底部 `Augment` 状态胶囊 + 语言快切 |
| 结束确认卡（主窗口内模态） | 「结束本次练习？已练习 mm:ss，将记入打卡」；「继续练习」（主）与「结束并记录」（柔红语义面，24dp 间距） |
| 完成面板（主窗口内模态） | 自然完成 / 提前记录文案、模式与时长（或实际秒数）、连续天数 / 累计分钟 / 本月天数；「再来一次」「查看打卡日历」「返回」 |
| 第二窗口 `cloudbreath_journal`（默认 760×980 dp，独立 `WindowContainer`） | 顶部固定 slim「实时呼吸伴侣条」（脉冲云点 + 吸/停/呼相位 + 剩余秒数 + 相位进度，读共享 `controller.frame`，无会话时隐藏；条尾品牌蓝 `IconButton` 随 RUNNING/PAUSED 切换 PlayerPause/PlayerPlay glyph 与暂停/继续语义，可跨窗控制同一练习，独立可聚焦语义节点）；标题 + 关闭；四个大数字指标；近 7 天练习分钟趋势柱卡（今天为品牌蓝、零值日发丝占位、每柱语义描述）；周一起始 6×7 月历（五档云蓝强度、粗对勾 + 填充 + 日期数字、今天渐变 rim、可翻历史月不可翻未来、禁用下月箭头清晰可辨）；最近 20 条 `LazyColumn` 记录与空状态（空记录卡内居中「开始第一次呼吸」主色 CTA，直接 `startSession()`） |
| 设置 `Subwindow`（右侧 360dp） | 语言、减少透明度、字号三档、减少动效、触觉、提示音开关/音量、三音景通道音量、数据与隐私说明、清空全部打卡（二次确认）、关于（版本 / MIT / CC0 致谢） |
| `Augment` 底部胶囊 | 状态文案（准备就绪 / 练习中 mm:ss / 已暂停 / 已打卡）+ 语言快捷切换 |
| 恢复提示条 | journal 主文件损坏从备份恢复 / 隔离重置 / 高版本 schema 只读错误 |

## 关键交互

- **注视云团捏合**（或射线 + 扳机、Space）等价切换 开始 → 暂停 → 继续；云形变是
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
app/src/test/.../          core、state、ui、i18n 单测及 screenshot 界面渲染测试
```

## 交互与视觉实现

- [SessionProgram.kt](../app/src/main/kotlin/io/github/boulea7/cloudbreath/core/SessionProgram.kt) 按累计练习时间选择分段。每段包含起点、不含终点，到达边界时立即切到下一段。舞台底部显示当前段与节律，记录保留 `programId`，「再来一次」重放同一序列。
- [CloudbreathTokens.kt](../app/src/main/kotlin/io/github/boulea7/cloudbreath/tokens/CloudbreathTokens.kt) 集中定义暖白玻璃面、渐变反光边、暖墨文字与云蓝强调色。可用减少透明度、特大字号和减少动效检查布局及可读性。
- [三分钟路演](ROADSHOW.md) 包含分镜、15 步头显操作、手柄与键盘备用方案、评分项与代码对照、评委问答及已知限制。
- [浸泡测试](SOAK_CHECKLIST.md) 区分 46 分钟模拟时间与 30 分钟真机观察。构建和检查步骤见[贡献指南](../CONTRIBUTING.md)。
