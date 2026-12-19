# 云息 · Cloudbreath

[简体中文](README.md) · [繁體中文](README.zh-TW.md) · [English](README.en.md) · [日本語](README.ja.md) · [Русский](README.ru.md)

云息是为 **PICO Space Pro（PICO OS 6）** 开发的离线呼吸练习应用，面向 Vibe Lab / PICO Space Program。主窗口的云团随节律舒展、收拢，独立的打卡日历也能暂停和继续同一次练习。界面默认简体中文，可切换到英文。

![呼吸舞台](store/screens/real-stage-ready-zh.png)

## 第一次练习

1. 先选默认的「共振呼吸」和 3 分钟。注视云团并捏合，或用手柄射线指向云团并按扳机。重复动作即可暂停或继续。
2. 跟随相位文字和倒计时练习。随时可以混合雨声、森林鸟鸣与风声，分别调节音量，或只保留提示音。设置里还可以关闭触觉、减少动效和透明度、调整字号。
3. 打开「打卡日历」，在顶部伴侣条暂停，确认主窗口倒计时停止，再继续到结束。日历会自动新增一条记录。点选日期可查看当天明细，周趋势图显示最近 7 天的练习分钟数。

提前结束需要确认。单次有效练习不足 **60 秒**仍会保留记录并计入次数，但不计入累计分钟和连续天数，也不点亮日历。暂停时间不计入练习。

## 节律与序列

准备时可选 3、5、10、15 或 20 分钟。练习期间节律与时长锁定。主窗口用空格键开始、暂停或继续，C 打开日历，S 打开设置，Esc 返回。

| 按键 | 节律 | 一个周期（秒） |
| --- | --- | --- |
| 1 | 4-7-8 | 吸气 4 → 屏息 7 → 呼气 8 |
| 2 | 方块 | 吸气 4 → 屏息 4 → 呼气 4 → 屏息 4 |
| 3 | 共振 | 吸气 5.5 → 呼气 5.4 |

五个无语音序列自动安排节律和时长。「再来一次」会重放同一序列。

| 序列 | 分段（分钟） |
| --- | --- |
| 睡前放松 | 共振 (3) → 4-7-8 (5) |
| 快速重置 | 方块 (3) → 4-7-8 (3) |
| 深度睡眠 | 共振 (5) → 4-7-8 (10) |
| 考前镇定 | 4-7-8 (2) → 方块 (3) |
| 专注准备 | 方块 (5) |

## 本地数据

无需账号。[应用清单](app/src/main/AndroidManifest.xml)没有声明网络或其他权限。设置保存在本机，打卡记录采用原子写入并保留本地备份。可在「设置 → 数据与隐私」中二次确认清空记录。卸载会清除全部本地数据。

- `SharedPreferences("cloudbreath_settings")`
- `filesDir/cloudbreath/journal.json` · `journal.json.bak`

[隐私政策](PRIVACY.md)

## 构建与验证

项目使用 Kotlin 和 PICO Spatial SDK 6.3.4（Spatial Compose），仅打包 arm64-v8a。按 CI 配置 JDK 17、Android SDK 35 和 Build Tools 35.0.0。首次构建需要下载依赖。

```sh
./gradlew assembleDebug testDebugUnitTest
./gradlew assembleRelease
```

第二条命令生成供 Vibe Lab 签名的未签名 APK。JVM 渲染图无法验证头显上的注视、捏合和触觉。真机安装、启动、截图与 30 分钟测试由设备使用者执行。

[贡献与检查](CONTRIBUTING.md) · [真机测试](docs/SOAK_CHECKLIST.md) · [产品规格](docs/SPEC.md) · [三分钟路演](docs/ROADSHOW.md)

## 界面与图库

图中界面由 JVM 上的 Compose 渲染。云标与图形为原创，五段音频采用 CC0，海报使用 Noto Sans SC。

[界面与图库](docs/REFERENCE.md) · [商店物料](store/README.md) · [音频来源](ASSET_CREDITS.md) · [CC0-1.0](https://creativecommons.org/publicdomain/zero/1.0/) · [Noto Sans SC (OFL 1.1)](tools/fonts/NotoSansSC-OFL.txt)

[MIT License](LICENSE) © 2026 Boulea7
