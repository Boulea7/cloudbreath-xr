package io.github.boulea7.cloudbreath.i18n

import io.github.boulea7.cloudbreath.core.AppLocale
import io.github.boulea7.cloudbreath.core.BreathMode
import io.github.boulea7.cloudbreath.core.JournalStats
import io.github.boulea7.cloudbreath.core.SessionPrograms

/**
 * All user-facing copy for Cloudbreath in one bilingual data class (same pattern
 * as the starter's StarterStrings). The in-app language defaults to Simplified
 * Chinese ([AppLocale.ZH_CN]) and switches instantly; Android resource strings
 * under `res/values*` only keep the launcher label and system resources.
 *
 * Keep every string short enough for the calibrated spatial type scale
 * (body >= 17sp, metadata >= 15sp; the phase countdown is 44sp).
 */
data class CloudbreathCopy(
    // Brand / top bar
    val brandTitle: String,
    val brandSubtitle: String,
    val openJournal: String,
    val languageLabel: String,
    val languageShortOther: String,
    val localeZhName: String,
    val localeEnName: String,
    val openSettings: String,
    // Config sections
    val sectionRhythm: String,
    val sectionDuration: String,
    val sectionSoundscape: String,
    val sectionAudioMix: String,
    // Guided practice sequences (segmented auto-switching rhythms)
    val sectionPrograms: String,
    val programName: Map<String, String>,
    val programSequence: Map<String, String>,
    val programSegmentIndicator: (Int, Int, String) -> String,
    val modeName: Map<BreathMode, String>,
    val modeSubtitle: Map<BreathMode, String>,
    val minutesOption: (Int) -> String,
    val configLockedHint: String,
    /** Shown under the sequence grid: selecting a program drives rhythm/duration. */
    val programDrivenHint: String,
    val channelRain: String,
    val channelBirds: String,
    val channelWind: String,
    /** Short labels for the compact 无/雨/鸟鸣/风 segmented picker in the main panel. */
    val soundNone: String,
    val soundBirdsShort: String,
    val channelVolume: (String, Int) -> String,
    val cueLabel: String,
    val cueVolumeLabel: String,
    /** Short label for the compact one-row cue control pinned in the main config panel. */
    val cueCompactLabel: String,
    // Breath stage
    val hintReady: String,
    val hintReadyModes: String,
    val phaseInhale: String,
    val phaseHold: String,
    val phaseExhale: String,
    val pausedBadge: String,
    val pausedHint: String,
    val remainingLabel: (String) -> String,
    val cycleCount: (Int) -> String,
    val cloudA11yStart: String,
    val cloudA11yRunning: (String) -> String,
    val cloudA11yPaused: String,
    val start: String,
    val pause: String,
    val resume: String,
    val end: String,
    // Augment status pill
    val augmentReady: String,
    val augmentRunning: (String) -> String,
    val augmentPaused: String,
    val augmentCompleted: String,
    // End confirmation
    val endConfirmTitle: String,
    val endConfirmBody: (String) -> String,
    val continuePractice: String,
    val endAndRecord: String,
    // Completion panel
    val completedTitle: String,
    val endedTitle: String,
    val completedSubtitle: (String, Int) -> String,
    val earlySubtitle: (String, Int, Int) -> String,
    val statStreak: String,
    val statTotalMinutes: String,
    val statSessions: String,
    val statMonthDays: String,
    val playAgain: String,
    val viewJournal: String,
    val backToReady: String,
    // Journal window
    val journalTitle: String,
    val journalClose: String,
    /** Slim live breath-companion strip at the top of the journal window. */
    val companionSeconds: (Int) -> String,
    val companionA11y: (String, Int) -> String,
    val monthTitle: (Int, Int) -> String,
    val monthPrev: String,
    val monthNext: String,
    val weekdayHeaders: List<String>,
    val calendarCellDescription: (Int, Int, Boolean) -> String,
    val recentTitle: String,
    val recentEmpty: String,
    /** Primary CTA in the empty journal card that starts the first session. */
    val journalEmptyCta: String,
    val recordCompletedTag: String,
    val recordEarlyTag: String,
    val recordDate: (String) -> String,
    // Journal weekly trend card
    val trendTitle: String,
    /** Monday-first weekday labels indexed by [java.time.DayOfWeek.value] - 1. */
    val trendDayLabels: List<String>,
    val trendBarDescription: (String, Int) -> String,
    // Settings subwindow
    val settingsTitle: String,
    val settingsClose: String,
    val settingLanguage: String,
    val settingReduceTransparency: String,
    val settingTextSize: String,
    val textSizeNormal: String,
    val textSizeLarge: String,
    val textSizeLarger: String,
    val settingReduceMotion: String,
    val settingHaptics: String,
    val settingCueSound: String,
    val settingCueVolume: String,
    val sectionDataPrivacy: String,
    val privacyBody: String,
    val clearData: String,
    val clearConfirmTitle: String,
    val clearConfirmBody: String,
    val clearConfirmCancel: String,
    val clearConfirmConfirm: String,
    val sectionAbout: String,
    val aboutVersion: String,
    val aboutLicense: String,
    // Recovery / error notices
    val recoveryRestored: String,
    val recoveryReset: String,
    val recoveryUnknownVersion: String,
    val recoveryWriteFailed: String,
    val noticeDismiss: String,
)

object CloudbreathStrings {

    private val zhCn = CloudbreathCopy(
        brandTitle = "云息",
        brandSubtitle = "Cloudbreath",
        openJournal = "打卡日历",
        languageLabel = "语言",
        languageShortOther = "EN",
        localeZhName = "简体中文",
        localeEnName = "English",
        openSettings = "设置",
        sectionRhythm = "节律",
        sectionDuration = "时长",
        sectionSoundscape = "音景",
        sectionAudioMix = "音景混音",
        sectionPrograms = "练习序列",
        programName = mapOf(
            SessionPrograms.BEDTIME_ID to "睡前放松",
            SessionPrograms.RESET_ID to "快速重置",
            SessionPrograms.DEEP_SLEEP_ID to "深度睡眠",
            SessionPrograms.EXAM_CALM_ID to "考前镇定",
            SessionPrograms.FOCUS_BOX_ID to "专注准备",
        ),
        programSequence = mapOf(
            SessionPrograms.BEDTIME_ID to "共振 3 分钟 → 4-7-8 5 分钟",
            SessionPrograms.RESET_ID to "方块 3 分钟 → 4-7-8 3 分钟",
            SessionPrograms.DEEP_SLEEP_ID to "共振 5 分钟 → 4-7-8 10 分钟",
            SessionPrograms.EXAM_CALM_ID to "4-7-8 2 分钟 → 方块 3 分钟",
            SessionPrograms.FOCUS_BOX_ID to "方块 5 分钟单段",
        ),
        programSegmentIndicator = { i, n, m -> "序列 $i/$n · $m" },
        modeName = mapOf(
            BreathMode.FOUR_SEVEN_EIGHT to "4-7-8 呼吸",
            BreathMode.BOX to "方块呼吸",
            BreathMode.RESONANT to "共振呼吸",
        ),
        modeSubtitle = mapOf(
            BreathMode.FOUR_SEVEN_EIGHT to "吸 4 · 屏 7 · 呼 8 秒",
            BreathMode.BOX to "吸屏呼屏 4-4-4-4",
            BreathMode.RESONANT to "约每分钟 5.5 次",
        ),
        minutesOption = { n -> "$n 分钟" },
        configLockedHint = "练习进行中，模式与时长将在下次练习生效",
        programDrivenHint = "序列模式下节律与时长由序列自动安排",
        channelRain = "雨",
        channelBirds = "森林鸟鸣",
        channelWind = "风",
        soundNone = "无",
        soundBirdsShort = "鸟鸣",
        channelVolume = { name, percent -> "${name}音量 $percent%" },
        cueLabel = "相位提示音（轻柔钟声）",
        cueVolumeLabel = "提示音音量",
        cueCompactLabel = "提示音",
        hintReady = "注视云团，捏合开始",
        hintReadyModes = "4-7-8 · 方块 4-4-4-4 · 共振约 5.5 次/分",
        phaseInhale = "吸气",
        phaseHold = "屏息",
        phaseExhale = "呼气",
        pausedBadge = "已暂停",
        pausedHint = "捏合云团继续",
        remainingLabel = { time -> "剩余 $time" },
        cycleCount = { n -> "第 $n 个周期" },
        cloudA11yStart = "开始或暂停呼吸练习",
        cloudA11yRunning = { phase -> "暂停呼吸练习，当前$phase" },
        cloudA11yPaused = "继续呼吸练习",
        start = "开始",
        pause = "暂停",
        resume = "继续",
        end = "结束",
        augmentReady = "准备就绪",
        augmentRunning = { time -> "练习中 · $time" },
        augmentPaused = "已暂停",
        augmentCompleted = "已打卡",
        endConfirmTitle = "结束本次练习？",
        endConfirmBody = { time -> "已练习 $time，将记入打卡。" },
        continuePractice = "继续练习",
        endAndRecord = "结束并记录",
        completedTitle = "本次练习完成",
        endedTitle = "已记录本次练习",
        completedSubtitle = { mode, minutes -> "$mode · $minutes 分钟" },
        earlySubtitle = { mode, minutes, seconds ->
            val m = seconds / 60
            val s = seconds % 60
            "$mode · 计划 $minutes 分钟 · 实际 ${m}分${s}秒"
        },
        statStreak = "连续天数",
        statTotalMinutes = "累计分钟",
        statSessions = "练习次数",
        statMonthDays = "本月打卡",
        playAgain = "再来一次",
        viewJournal = "查看打卡日历",
        backToReady = "返回",
        journalTitle = "打卡日历",
        journalClose = "关闭",
        companionSeconds = { seconds -> "$seconds 秒" },
        companionA11y = { phase, seconds -> "实时呼吸伴侣：当前$phase，本阶段剩余 $seconds 秒" },
        monthTitle = { year, month -> "${year} 年 ${month} 月" },
        monthPrev = "上一个月",
        monthNext = "下一个月",
        weekdayHeaders = listOf("一", "二", "三", "四", "五", "六", "日"),
        calendarCellDescription = { day, minutes, checked ->
            buildString {
                append("${day}日")
                if (checked) append("，已打卡")
                if (minutes > 0) append("，练习 $minutes 分钟")
            }
        },
        recentTitle = "最近记录",
        recentEmpty = "完成第一次练习后，这里会出现打卡记录",
        journalEmptyCta = "开始第一次呼吸",
        recordCompletedTag = "自然完成",
        recordEarlyTag = "提前结束",
        recordDate = { key ->
            // Safe parse: a semantically bad day key is shown verbatim instead
            // of crashing the recent-records row during composition.
            JournalStats.parseDayKey(key)?.let { "${it.monthValue}月${it.dayOfMonth}日" } ?: key
        },
        trendTitle = "近 7 天趋势",
        trendDayLabels = listOf("一", "二", "三", "四", "五", "六", "日"),
        trendBarDescription = { d, m -> "周$d 练习 $m 分钟" },
        settingsTitle = "设置",
        settingsClose = "关闭",
        settingLanguage = "语言",
        settingReduceTransparency = "减少透明度",
        settingTextSize = "字号",
        textSizeNormal = "标准",
        textSizeLarge = "大",
        textSizeLarger = "特大",
        settingReduceMotion = "减少动效",
        settingHaptics = "触觉反馈",
        settingCueSound = "相位提示音",
        settingCueVolume = "提示音音量",
        sectionDataPrivacy = "数据与隐私",
        privacyBody = "云息完全离线运行，没有账号，不收集任何数据。打卡记录只保存在本设备应用私有目录，可随时清空。",
        clearData = "清空全部打卡数据",
        clearConfirmTitle = "清空全部打卡数据？",
        clearConfirmBody = "将删除本机全部打卡记录与日历统计，且无法恢复。",
        clearConfirmCancel = "取消",
        clearConfirmConfirm = "清空",
        sectionAbout = "关于",
        aboutVersion = "云息 Cloudbreath · v0.1.0",
        aboutLicense = "代码 MIT · 音景 CC0（见仓库 ASSET_CREDITS.md）",
        recoveryRestored = "打卡主文件不可读，已从备份恢复",
        recoveryReset = "打卡数据文件损坏，已隔离并以空记录启动",
        recoveryUnknownVersion = "打卡数据来自更新版本，当前版本无法读取",
        recoveryWriteFailed = "打卡写入磁盘失败，本次练习仍保留在内存中；请检查存储空间",
        noticeDismiss = "知道了",
    )

    private val enUs = CloudbreathCopy(
        brandTitle = "Cloudbreath",
        brandSubtitle = "云息",
        openJournal = "Journal",
        languageLabel = "Language",
        languageShortOther = "中文",
        localeZhName = "简体中文",
        localeEnName = "English",
        openSettings = "Settings",
        sectionRhythm = "Rhythm",
        sectionDuration = "Duration",
        sectionSoundscape = "Soundscape",
        sectionAudioMix = "Soundscape mix",
        sectionPrograms = "Guided sequences",
        programName = mapOf(
            SessionPrograms.BEDTIME_ID to "Wind-down",
            SessionPrograms.RESET_ID to "Quick reset",
            SessionPrograms.DEEP_SLEEP_ID to "Deep sleep",
            SessionPrograms.EXAM_CALM_ID to "Exam calm",
            SessionPrograms.FOCUS_BOX_ID to "Focus prep",
        ),
        programSequence = mapOf(
            SessionPrograms.BEDTIME_ID to "Resonant 3 min → 4-7-8 5 min",
            SessionPrograms.RESET_ID to "Box 3 min → 4-7-8 3 min",
            SessionPrograms.DEEP_SLEEP_ID to "Resonant 5 min → 4-7-8 10 min",
            SessionPrograms.EXAM_CALM_ID to "4-7-8 2 min → Box 3 min",
            SessionPrograms.FOCUS_BOX_ID to "Box 5 min single segment",
        ),
        programSegmentIndicator = { i, n, m -> "Sequence $i/$n · $m" },
        modeName = mapOf(
            BreathMode.FOUR_SEVEN_EIGHT to "4-7-8 Breathing",
            BreathMode.BOX to "Box Breathing",
            BreathMode.RESONANT to "Resonant",
        ),
        modeSubtitle = mapOf(
            BreathMode.FOUR_SEVEN_EIGHT to "Inhale 4 · Hold 7 · Exhale 8",
            BreathMode.BOX to "Inhale-Hold-Exhale-Hold 4-4-4-4",
            BreathMode.RESONANT to "~5.5 breaths per minute",
        ),
        minutesOption = { n -> "$n min" },
        configLockedHint = "Session in progress; mode and duration apply next time",
        programDrivenHint = "Rhythm and duration follow the selected sequence automatically",
        channelRain = "Rain",
        channelBirds = "Forest birds",
        channelWind = "Wind",
        soundNone = "Off",
        soundBirdsShort = "Birds",
        channelVolume = { name, percent -> "$name volume $percent%" },
        cueLabel = "Phase cue tone (soft bell)",
        cueVolumeLabel = "Cue volume",
        cueCompactLabel = "Cue",
        hintReady = "Look at the cloud and pinch to begin",
        hintReadyModes = "4-7-8 · Box 4-4-4-4 · Resonant ~5.5/min",
        phaseInhale = "Inhale",
        phaseHold = "Hold",
        phaseExhale = "Exhale",
        pausedBadge = "Paused",
        pausedHint = "Pinch the cloud to resume",
        remainingLabel = { time -> "Left $time" },
        cycleCount = { n -> "Cycle $n" },
        cloudA11yStart = "Start or pause the breathing exercise",
        cloudA11yRunning = { phase -> "Pause the breathing exercise; $phase now" },
        cloudA11yPaused = "Resume the breathing exercise",
        start = "Start",
        pause = "Pause",
        resume = "Resume",
        end = "End",
        augmentReady = "Ready",
        augmentRunning = { time -> "In session · $time" },
        augmentPaused = "Paused",
        augmentCompleted = "Check-in saved",
        endConfirmTitle = "End this session?",
        endConfirmBody = { time -> "You practiced $time. It will be saved to your journal." },
        continuePractice = "Continue",
        endAndRecord = "End & save",
        completedTitle = "Session complete",
        endedTitle = "Session saved",
        completedSubtitle = { mode, minutes -> "$mode · $minutes min" },
        earlySubtitle = { mode, planned, seconds ->
            val m = seconds / 60
            val s = seconds % 60
            "$mode · planned $planned min · actual ${m}m ${s}s"
        },
        statStreak = "Day streak",
        statTotalMinutes = "Total minutes",
        statSessions = "Sessions",
        statMonthDays = "This month",
        playAgain = "Play again",
        viewJournal = "View journal",
        backToReady = "Done",
        journalTitle = "Check-in journal",
        journalClose = "Close",
        companionSeconds = { seconds -> "${seconds}s" },
        companionA11y = { phase, seconds -> "Live breath companion: $phase, $seconds seconds left in this phase" },
        monthTitle = { year, month -> "${MONTH_NAMES_EN[month - 1]} $year" },
        monthPrev = "Previous month",
        monthNext = "Next month",
        weekdayHeaders = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"),
        calendarCellDescription = { day, minutes, checked ->
            buildString {
                append("Day $day")
                if (checked) append(", checked in")
                if (minutes > 0) append(", $minutes minutes")
            }
        },
        recentTitle = "Recent sessions",
        recentEmpty = "Complete your first session and your check-ins will appear here.",
        journalEmptyCta = "Start your first breath",
        recordCompletedTag = "Completed",
        recordEarlyTag = "Early end",
        recordDate = { key ->
            // Safe parse: bad day keys render verbatim instead of crashing.
            JournalStats.parseDayKey(key)?.let {
                "${MONTH_ABBR_EN[it.monthValue - 1]} ${it.dayOfMonth}"
            } ?: key
        },
        trendTitle = "Last 7 days",
        trendDayLabels = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"),
        trendBarDescription = { d, m -> "$d: $m min" },
        settingsTitle = "Settings",
        settingsClose = "Close",
        settingLanguage = "Language",
        settingReduceTransparency = "Reduce transparency",
        settingTextSize = "Text size",
        textSizeNormal = "Standard",
        textSizeLarge = "Large",
        textSizeLarger = "Largest",
        settingReduceMotion = "Reduce motion",
        settingHaptics = "Haptics",
        settingCueSound = "Phase cue tone",
        settingCueVolume = "Cue volume",
        sectionDataPrivacy = "Data & privacy",
        privacyBody = "Cloudbreath works fully offline with no account and no data collection. Check-ins are stored only in this app's private storage and can be erased at any time.",
        clearData = "Clear all check-in data",
        clearConfirmTitle = "Clear all check-ins?",
        clearConfirmBody = "This permanently deletes every check-in and calendar statistic on this device. It cannot be undone.",
        clearConfirmCancel = "Cancel",
        clearConfirmConfirm = "Clear all",
        sectionAbout = "About",
        aboutVersion = "Cloudbreath · v0.1.0",
        aboutLicense = "Code MIT · Soundscapes CC0 (see ASSET_CREDITS.md)",
        recoveryRestored = "The main journal file was unreadable; restored from backup",
        recoveryReset = "The journal file was corrupt; it was quarantined and a fresh journal started",
        recoveryUnknownVersion = "The journal uses a newer schema and cannot be read by this version",
        recoveryWriteFailed = "Could not write the check-in to disk; this session is kept in memory. Check storage.",
        noticeDismiss = "Dismiss",
    )

    private val MONTH_NAMES_EN = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December",
    )
    private val MONTH_ABBR_EN = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
    )

    fun forLocale(locale: AppLocale): CloudbreathCopy = when (locale) {
        AppLocale.ZH_CN -> zhCn
        AppLocale.EN_US -> enUs
    }
}
