package io.github.boulea7.cloudbreath.ui

import android.view.KeyEvent as AndroidKeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.IconButton
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.icons.PicoIcons
import com.pico.spatial.ui.design.icons.outlined.ArrowLeft
import com.pico.spatial.ui.design.icons.outlined.ArrowRight
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect
import com.pico.spatial.ui.platform.containers.LocalSpatialNavigator
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import io.github.boulea7.cloudbreath.core.BreathMode
import io.github.boulea7.cloudbreath.core.CalendarMonth
import io.github.boulea7.cloudbreath.core.CheckIn
import io.github.boulea7.cloudbreath.core.CloudbreathCalendar
import io.github.boulea7.cloudbreath.core.JournalStats
import io.github.boulea7.cloudbreath.core.MonthCell
import io.github.boulea7.cloudbreath.i18n.CloudbreathCopy
import io.github.boulea7.cloudbreath.i18n.CloudbreathStrings
import io.github.boulea7.cloudbreath.spatial.rememberSpatialAudioCuePlayer
import io.github.boulea7.cloudbreath.spatial.rememberSpatialHapticFeedback
import io.github.boulea7.cloudbreath.state.CloudbreathController
import io.github.boulea7.cloudbreath.tokens.CloudbreathTokens
import io.github.boulea7.cloudbreath.tokens.cloudGlassSurface
import io.github.boulea7.cloudbreath.tokens.spatialHitTarget

/** Stable container id for the independent check-in journal window (SPEC 5.2). */
const val CLOUDBREATH_JOURNAL_ID: String = "cloudbreath_journal"

/**
 * One-line bilingual subtitle for a recent-record row or a day-detail card
 * (interaction P2-11): a guided-sequence record echoes its program name
 * (`睡前放松 · 8 分钟` / `Wind-down · 8 min`); a plain single-mode record
 * echoes the mode name (`4-7-8 呼吸 · 5 分钟` / `4-7-8 Breathing · 5 min`).
 * The planned duration always goes through the localized minutes option so
 * the unit follows the active locale.
 */
internal fun recentRecordSubtitle(record: CheckIn, copy: CloudbreathCopy): String {
    val modeName = copy.modeName[BreathMode.fromId(record.mode)] ?: record.mode
    val programName = record.programId?.let { copy.programName[it] }
    val duration = copy.minutesOption(record.plannedMinutes)
    return if (programName != null) {
        "$programName · $duration"
    } else {
        "$modeName · $duration"
    }
}

/**
 * The independent second planar window: four headline metrics, the Monday-first
 * 6x7 check-in calendar with five cloud-blue intensity tiers + check marks +
 * today ring, and the bounded recent-records list. It only reads the shared
 * [CloudbreathController.journalView]; every check-in written by the main
 * window recomposes this window immediately (same singleton / process).
 */
@Composable
fun JournalWindow(controller: CloudbreathController) {
    val copy = CloudbreathStrings.forLocale(controller.settings.locale)
    val navigator = LocalSpatialNavigator.current
    val haptic = rememberSpatialHapticFeedback()
    val audioCue = rememberSpatialAudioCuePlayer()

    // The journal window controls the SAME shared session as the main window;
    // deliberate button commits get the same haptic/selection cue as the main
    // stage. The Spatial locals are provided by the second WindowContainer's
    // composition in Main.kt; the helpers no-op defensively off-device.
    val toggleWithFeedback = {
        if (controller.settings.hapticsEnabled) haptic.confirmSelection()
        audioCue.playSelectionCue()
        controller.toggleSession()
    }
    val startWithFeedback = {
        if (controller.settings.hapticsEnabled) haptic.confirmSelection()
        audioCue.playSelectionCue()
        controller.startSession()
    }

    fun closeJournal() {
        runCatching {
            navigator.closeWindowContainer(CLOUDBREATH_JOURNAL_ID, CLOUDBREATH_JOURNAL_ID)
        }
        controller.markJournalClosed()
    }

    // Let the activity-level back chain close this window too.
    DisposableEffect(navigator) {
        controller.registerJournalCloser { closeJournal() }
        onDispose {
            controller.registerJournalCloser(null)
            // Also covers closure via the system window affordance.
            controller.markJournalClosed()
        }
    }

    // The exact window content tree is extracted as [JournalWindowContent] so
    // the JVM Roborazzi screenshot tests render the real calendar window
    // without the Spatial-only navigator local / WindowContainer host.
    JournalWindowContent(
        controller = controller,
        copy = copy,
        onClose = ::closeJournal,
        onToggleSession = toggleWithFeedback,
        onStartFirst = startWithFeedback,
    )
}

/**
 * The renderable 2D content of the independent check-in journal window: four
 * headline metrics, the near-7-day minutes trend card, the Monday-first 6x7
 * check-in calendar with five cloud-blue intensity tiers + bold check marks +
 * today ring, and the bounded recent-records list. It contains no Spatial SDK
 * host APIs (no navigator / WindowContainer), so the JVM screenshot tests
 * render this exact tree with sample consecutive check-in data.
 */
@Composable
internal fun JournalWindowContent(
    controller: CloudbreathController,
    copy: CloudbreathCopy,
    onClose: () -> Unit,
    onToggleSession: () -> Unit = {},
    onStartFirst: () -> Unit = {},
    modifier: Modifier = Modifier,
    /**
     * Test seam for the calendar day drill-down: production starts with no
     * selected day (`null`); the JVM store screenshot passes today's
     * `yyyy-MM-dd` key to render the day-detail card deterministically.
     */
    initialSelectedDayKey: String? = null,
) {
    val ts = controller.settings.textScale
    val opaque = controller.settings.reduceTransparency

    val view = controller.journalView
    val calendar = remember { CloudbreathCalendar() }
    val nowMs = remember { System.currentTimeMillis() }
    val today = remember(nowMs) { calendar.today(nowMs) }
    var yearMonth by remember { mutableStateOf(today.year to today.monthValue) }

    // Calendar day drill-down (interaction P2-10): day key -> that day's
    // check-ins; a cell is clickable only when its day has at least one record.
    val recordsByDay = remember(view.revision) { JournalStats.groupByDay(view.checkIns) }
    var selectedDayKey by remember { mutableStateOf(initialSelectedDayKey) }

    val month: CalendarMonth = remember(view.revision, yearMonth, today) {
        JournalStats.monthGrid(
            year = yearMonth.first,
            month = yearMonth.second,
            checkIns = view.checkIns,
            today = today,
        )
    }
    val recent: List<CheckIn> = remember(view.revision) {
        JournalStats.recent(view.checkIns)
    }
    val stats = view.stats

    // Same shared controller state the main window's cloud stage reads: the
    // strip is null outside RUNNING/PAUSED, so it is hidden when no session runs.
    val companion = BreathCompanionMapper.snapshot(controller.sessionStatus, controller.frame)

    // Root Box hosts the journal glass Column plus the modal day-detail
    // overlay stacked above it when a drill-down day is selected.
    Box(modifier = modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { event ->
                val native = event.nativeKeyEvent
                if (native.action != android.view.KeyEvent.ACTION_DOWN) return@onPreviewKeyEvent false
                // Held keys must not repeatedly close/reopen the window.
                if (native.repeatCount != 0) return@onPreviewKeyEvent false
                when (native.keyCode) {
                    AndroidKeyEvent.KEYCODE_ESCAPE, AndroidKeyEvent.KEYCODE_C -> {
                        onClose()
                        true
                    }
                    else -> false
                }
            }
            // Bubble-phase Space global toggle, matching the main stage's
            // convention: a focused month arrow / close / companion button /
            // empty-state CTA consumes Space itself to activate; this handler
            // only toggles the shared session when no focused control handled
            // the key, so it never hijacks the calendar paging buttons.
            .onKeyEvent { event ->
                val native = event.nativeKeyEvent
                if (native.action != android.view.KeyEvent.ACTION_DOWN) return@onKeyEvent false
                if (native.repeatCount != 0) return@onKeyEvent false
                if (native.keyCode == AndroidKeyEvent.KEYCODE_SPACE) {
                    onToggleSession()
                    true
                } else {
                    false
                }
            }
            .padding(CloudbreathTokens.WindowPadding)
            .cloudGlassSurface(
                shape = RoundedCornerShape(CloudbreathTokens.RadiusWindow),
                fill = CloudbreathTokens.GlassWindow,
                opaque = opaque,
            )
            // Tighter inner padding (was 24dp all sides) so the enlarged
            // 760x940 window fits trend card + full six-week calendar + a
            // recent row in the first rendered screen.
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(CloudbreathTokens.GapMin),
    ) {
        // 0. Live breath companion strip (multi-window shared phase) ----------
        companion?.let { snapshot ->
            BreathCompanionBar(
                snapshot = snapshot,
                copy = copy,
                textScale = ts,
                opaque = opaque,
                reduceMotion = controller.settings.reduceMotion,
                onToggleSession = onToggleSession,
            )
        }

        // The scroll column is wrapped in a Box so a short bottom fade can mark
        // the fold (the journal content is taller than the 980/1040dp window);
        // the fade only appears while the column can still scroll forward.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            val journalScrollState = rememberScrollState()
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(journalScrollState),
                // Section-stack rhythm only: this column stacks whole sections
                // (title / metrics / trend / calendar / recent records); every
                // interactive control inside carries a 60dp spatial hit target.
                // spatial-lint-disable-next-line SP-ERG-002
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
            // 1. Title + close -------------------------------------------------
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = CloudbreathIcons.Calendar,
                        contentDescription = null,
                        tint = CloudbreathTokens.AccentInk,
                        modifier = Modifier.size(28.dp),
                    )
                    Text(
                        text = copy.journalTitle,
                        fontSize = CloudbreathTokens.scaled(CloudbreathTokens.TitleSize, ts),
                        fontWeight = CloudbreathTokens.StrongWeight,
                        color = CloudbreathTokens.TextPrimary,
                    )
                }
                // J6: the window close is a secondary glass control, matching
                // the main screen's 设置/打卡日历 buttons and the settings
                // subwindow close (warm GlassControl + warm ink), not a
                // brand-blue primary action.
                Button(
                    onClick = onClose,
                    modifier = Modifier.spatialHitTarget(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CloudbreathTokens.GlassControl,
                        contentColor = CloudbreathTokens.TextPrimary,
                    ),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = PicoIcons.Outlined.ArrowLeft,
                            contentDescription = null,
                            tint = CloudbreathTokens.TextPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = copy.journalClose,
                            fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, ts),
                            fontWeight = CloudbreathTokens.StrongWeight,
                        )
                    }
                }
            }

            // 2. Four headline metrics ----------------------------------------
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CloudbreathTokens.GapMin),
            ) {
                MetricTile(
                    value = stats?.streak ?: 0,
                    label = copy.statStreak,
                    textScale = ts,
                    opaque = opaque,
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    value = stats?.totalMinutes ?: 0,
                    label = copy.statTotalMinutes,
                    textScale = ts,
                    opaque = opaque,
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    value = stats?.sessionCount ?: view.checkIns.size,
                    label = copy.statSessions,
                    textScale = ts,
                    opaque = opaque,
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    value = stats?.monthDays ?: 0,
                    label = copy.statMonthDays,
                    textScale = ts,
                    opaque = opaque,
                    modifier = Modifier.weight(1f),
                )
            }

            // 2b. Last-7-days trend (oldest -> today; labels are the actual
            // weekday of each bar, indexed into the Monday-first copy list).
            val trendMinutes = remember(view.revision, today) {
                JournalStats.last7DayMinutes(view.checkIns, today)
            }
            val trendDayLabels = remember(today, copy) {
                (6 downTo 0).map { offset ->
                    copy.trendDayLabels[today.minusDays(offset.toLong()).dayOfWeek.value - 1]
                }
            }
            WeeklyTrendCard(
                copy = copy,
                minutes = trendMinutes,
                dayLabels = trendDayLabels,
                textScale = ts,
                opaque = opaque,
            )

            // 3. Month calendar ------------------------------------------------
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .cloudGlassSurface(
                        shape = RoundedCornerShape(CloudbreathTokens.RadiusPanel),
                        fill = CloudbreathTokens.GlassCard,
                        opaque = opaque,
                    )
                    .padding(CloudbreathTokens.PanelPadding),
                // The card's 10dp rhythm separates the nav row / weekday header
                // / six-week grid groups; the week rows themselves use 4dp and
                // every arrow/cell hit target is >= 60dp. Not button packing.
                // spatial-lint-disable-next-line SP-ERG-002
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val canGoNext = yearMonth.first < today.year ||
                    (yearMonth.first == today.year && yearMonth.second < today.monthValue)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(
                        onClick = {
                            val shifted = JournalStats.shiftMonth(yearMonth.first, yearMonth.second, -1)
                            yearMonth = shifted
                        },
                        modifier = Modifier.spatialHitTarget(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CloudbreathTokens.GlassControl,
                            contentColor = CloudbreathTokens.TextPrimary,
                        ),
                        shape = RoundedCornerShape(CloudbreathTokens.RadiusControl),
                    ) {
                        Icon(
                            imageVector = PicoIcons.Outlined.ArrowLeft,
                            contentDescription = copy.monthPrev,
                            tint = CloudbreathTokens.TextPrimary,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Text(
                        text = copy.monthTitle(yearMonth.first, yearMonth.second),
                        fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MonthTitleSize, ts),
                        fontWeight = CloudbreathTokens.StrongWeight,
                        color = CloudbreathTokens.TextPrimary,
                    )
                    IconButton(
                        onClick = {
                            if (canGoNext) {
                                val shifted = JournalStats.shiftMonth(yearMonth.first, yearMonth.second, 1)
                                yearMonth = JournalStats.clampToCurrentMonth(
                                    shifted.first, shifted.second, nowMs, calendar,
                                )
                            }
                        },
                        // The PICO design ButtonDefaults.buttonColors only takes
                        // container/content colors (no disabled* slots) and the
                        // disabled IconButton fades its whole subtree (~0.3 alpha
                        // in the r3 frame, which made the future-month chevron
                        // nearly invisible). Keep the button enabled and guard
                        // the click; the boundary state is expressed by the
                        // full-opacity muted chevron on the opaque #F1EDE3
                        // GlassControl fill (TextMuted on GlassControl is
                        // ~5.1:1), matching the planned disabled colors.
                        modifier = Modifier.spatialHitTarget(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CloudbreathTokens.GlassControl,
                            contentColor = CloudbreathTokens.TextPrimary,
                        ),
                        shape = RoundedCornerShape(CloudbreathTokens.RadiusControl),
                    ) {
                        Icon(
                            imageVector = PicoIcons.Outlined.ArrowRight,
                            contentDescription = copy.monthNext,
                            tint = if (canGoNext) {
                                CloudbreathTokens.TextPrimary
                            } else {
                                CloudbreathTokens.TextMuted
                            },
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }

                // Monday-first weekday header, same 7-column anchors as the grid.
                Row(modifier = Modifier.fillMaxWidth()) {
                    copy.weekdayHeaders.forEach { header ->
                        Text(
                            text = header,
                            modifier = Modifier.weight(1f),
                            fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, ts),
                            fontWeight = CloudbreathTokens.StrongWeight,
                            color = CloudbreathTokens.TextMuted,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                    }
                }

                // The six week rows form their own tight group: the calendar
                // card's 10dp spacedBy must not also separate weeks (that pushed
                // the 6th week past the journal window viewport). Cells already
                // carry 2dp padding, so 4dp between rows is enough.
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    month.weeks.forEach { week ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            week.forEach { cell ->
                                // MonthCell.date is the canonical LocalDate; its
                                // toString() is exactly the CheckIn.date key.
                                val cellDayKey = cell.date.toString()
                                val dayHasRecords = recordsByDay[cellDayKey]?.isNotEmpty() == true
                                CalendarCell(
                                    cell = cell,
                                    copy = copy,
                                    textScale = ts,
                                    modifier = Modifier.weight(1f),
                                    onClick = if (dayHasRecords) {
                                        { selectedDayKey = cellDayKey }
                                    } else {
                                        null
                                    },
                                )
                            }
                        }
                    }
                }
            }

            // 4. Recent records (bounded LazyColumn) ---------------------------
            Text(
                text = copy.recentTitle,
                fontSize = CloudbreathTokens.scaled(CloudbreathTokens.TitleSize, ts),
                fontWeight = CloudbreathTokens.StrongWeight,
                color = CloudbreathTokens.TextPrimary,
            )
            if (recent.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 160.dp)
                        .cloudGlassSurface(
                            shape = RoundedCornerShape(CloudbreathTokens.RadiusPanel),
                            fill = CloudbreathTokens.GlassCard,
                            opaque = opaque,
                        )
                        .padding(CloudbreathTokens.CardPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    // Empty calendar is also the first-practice entry point:
                    // the primary CTA starts the shared session directly from
                    // this window (same controller as the main stage).
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(CloudbreathTokens.GapMin),
                    ) {
                        Text(
                            text = copy.recentEmpty,
                            fontSize = CloudbreathTokens.scaled(CloudbreathTokens.BodySize, ts),
                            fontWeight = CloudbreathTokens.BodyWeight,
                            color = CloudbreathTokens.TextMuted,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                        Button(
                            onClick = onStartFirst,
                            modifier = Modifier.spatialHitTarget(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CloudbreathTokens.AccentSurface,
                                contentColor = CloudbreathTokens.TextOnAccent,
                            ),
                        ) {
                            Text(
                                text = copy.journalEmptyCta,
                                fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, ts),
                                fontWeight = CloudbreathTokens.StrongWeight,
                                color = CloudbreathTokens.TextOnAccent,
                                maxLines = 1,
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(recent, key = { it.id }) { record ->
                        RecentRecordRow(record = record, copy = copy, textScale = ts, opaque = opaque)
                    }
                }
            }
            } // scrollable journal column

            // Soft bottom fade over the fold: a partially visible record card
            // dissolves into the glass instead of being hard-cut mid-card. The
            // overlay is non-interactive and hidden when all content fits.
            JournalScrollBottomFade(
                visible = journalScrollState.maxValue > journalScrollState.value + 1,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        } // scroll box
    } // journal glass Column

        // Calendar day drill-down card (interaction P2-10): stacked above the
        // journal tree with its own warm scrim; scrim tap and close button both
        // clear the selection. The list reuses RecentRecordRow so each record
        // shows its localized date, program/mode subtitle and completion tag.
        selectedDayKey?.let { dayKey ->
            DayRecordsOverlay(
                dayKey = dayKey,
                records = JournalStats.recordsForDay(view.checkIns, dayKey),
                copy = copy,
                textScale = ts,
                opaque = opaque,
                onDismiss = { selectedDayKey = null },
            )
        }
    } // root overlay Box
}

/**
 * Modal card listing every [CheckIn] of one calendar day. The full-window
 * [CloudbreathTokens.Scrim] dismisses on tap; the glass card consumes its own
 * taps so interaction inside the list never reaches the scrim. The header
 * close uses the same de-emphasized GlassControl language as the journal and
 * settings window close buttons.
 */
@Composable
private fun DayRecordsOverlay(
    dayKey: String,
    records: List<CheckIn>,
    copy: CloudbreathCopy,
    textScale: Float,
    opaque: Boolean,
    onDismiss: () -> Unit,
) {
    // Modal scrim: tapping the dim area closes the day card. This is a scrim
    // rather than a redrawn button; the card's PICO close Button is the
    // standard interaction control (approved CE-010 exception).
    // spatial-lint-disable-next-line CE-010
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CloudbreathTokens.Scrim)
            .clickable { onDismiss() },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .width(560.dp)
                .heightIn(max = 720.dp)
                .cloudGlassSurface(
                    shape = RoundedCornerShape(CloudbreathTokens.RadiusWindow),
                    fill = CloudbreathTokens.GlassElevated,
                    opaque = opaque,
                )
                .padding(CloudbreathTokens.WindowPadding)
                // Consume taps on the card itself so they do not dismiss via scrim.
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { },
            verticalArrangement = Arrangement.spacedBy(CloudbreathTokens.GapMin),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = copy.recordDate(dayKey),
                    fontSize = CloudbreathTokens.scaled(CloudbreathTokens.TitleSize, textScale),
                    fontWeight = CloudbreathTokens.StrongWeight,
                    color = CloudbreathTokens.TextPrimary,
                )
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.spatialHitTarget(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CloudbreathTokens.GlassControl,
                        contentColor = CloudbreathTokens.TextPrimary,
                    ),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = PicoIcons.Outlined.ArrowLeft,
                            contentDescription = null,
                            tint = CloudbreathTokens.TextPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = copy.journalClose,
                            fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, textScale),
                            fontWeight = CloudbreathTokens.StrongWeight,
                        )
                    }
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                records.forEach { record ->
                    RecentRecordRow(
                        record = record,
                        copy = copy,
                        textScale = textScale,
                        opaque = opaque,
                    )
                }
            }
        }
    }
}

/**
 * Bottom edge fade for the journal scroll column. The gradient stays fully
 * transparent through its upper ~55% and ramps to the opaque window milk
 * ([CloudbreathTokens.GlassWindowOpaque]) only over the last ~12dp at the
 * clip edge, so a record card crossing the fold dissolves into the glass
 * instead of being hard-cut mid-card while a whole line just above the fold
 * stays legible (same short-ramp philosophy as the stage config fade).
 */
@Composable
private fun JournalScrollBottomFade(visible: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(28.dp)
            .alpha(if (visible) 1f else 0f)
            .background(
                Brush.verticalGradient(
                    0.0f to androidx.compose.ui.graphics.Color.Transparent,
                    0.55f to androidx.compose.ui.graphics.Color.Transparent,
                    1.0f to CloudbreathTokens.GlassWindowOpaque,
                ),
            ),
    )
}

/**
 * Near-7-day minutes bar card. [minutes] is oldest -> today (last bar is
 * today): the today bar uses the brand accent, earlier positive bars use a
 * 35% accent wash, and zero-day bars render a 6dp rounded 20% TextMuted
 * placeholder (not a hairline that reads as a stray rule) so the seven-column
 * rhythm stays stable. Each column carries a fixed 18dp value slot above the
 * bar: only the week's tallest positive bar and the today bar print the minute
 * count (the card title carries the 分钟/minutes unit); every other slot stays
 * empty so all bar bottoms stay aligned. A 1dp warm HairlineStrong baseline
 * sits between each bar and its weekday label. Bar heights scale 6..44dp
 * against the week's maximum. Each bar exposes a bilingual content description.
 */
@Composable
private fun WeeklyTrendCard(
    copy: CloudbreathCopy,
    minutes: List<Int>,
    dayLabels: List<String>,
    textScale: Float,
    opaque: Boolean,
    modifier: Modifier = Modifier,
) {
    val maxMinutes = minutes.maxOrNull() ?: 0
    Column(
        modifier = modifier
            .fillMaxWidth()
            .cloudGlassSurface(
                shape = RoundedCornerShape(CloudbreathTokens.RadiusPanel),
                fill = CloudbreathTokens.GlassCard,
                opaque = opaque,
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = copy.trendTitle,
            fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, textScale),
            fontWeight = CloudbreathTokens.StrongWeight,
            color = CloudbreathTokens.TextPrimary,
            maxLines = 1,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 76.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            minutes.forEachIndexed { index, minutesValue ->
                val isToday = index == minutes.lastIndex
                val isPeak = minutesValue > 0 && minutesValue == maxMinutes
                // Only the tallest bar and today's bar carry a number; the
                // fixed slot keeps the column rhythm and bar-bottom alignment.
                val showValue = isToday || isPeak
                val label = dayLabels.getOrElse(index) { index.toString() }
                val isZero = minutesValue <= 0
                val barColor = when {
                    isZero -> CloudbreathTokens.TextMuted.copy(alpha = 0.20f)
                    isToday -> CloudbreathTokens.AccentSurface
                    else -> CloudbreathTokens.AccentSurface.copy(alpha = 0.35f)
                }
                val barHeight = if (isZero) {
                    6.dp
                } else {
                    (4f + 40f * (minutesValue.toFloat() / maxOf(1, maxMinutes))).dp
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(18.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (showValue) {
                            Text(
                                text = minutesValue.toString(),
                                fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, textScale),
                                fontWeight = CloudbreathTokens.StrongWeight,
                                color = CloudbreathTokens.TextSecondary,
                                maxLines = 1,
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(barHeight)
                            .background(
                                barColor,
                                RoundedCornerShape(if (isZero) 3.dp else 4.dp),
                            )
                            .semantics {
                                contentDescription = copy.trendBarDescription(label, minutesValue)
                            },
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(CloudbreathTokens.HairlineStrong),
                    )
                    Text(
                        text = label,
                        fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, textScale),
                        fontWeight = CloudbreathTokens.BodyWeight,
                        color = CloudbreathTokens.TextMuted,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    value: Int,
    label: String,
    textScale: Float,
    opaque: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .cloudGlassSurface(
                shape = RoundedCornerShape(CloudbreathTokens.RadiusPanel),
                fill = CloudbreathTokens.GlassCard,
                opaque = opaque,
            )
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = value.toString(),
            fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetricNumberSize, textScale),
            fontWeight = CloudbreathTokens.StrongWeight,
            color = CloudbreathTokens.AccentInk,
        )
        Text(
            text = label,
            fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, textScale),
            fontWeight = CloudbreathTokens.BodyWeight,
            color = CloudbreathTokens.TextMuted,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            maxLines = 2,
        )
    }
}

@Composable
private fun CalendarCell(
    cell: MonthCell,
    copy: CloudbreathCopy,
    textScale: Float,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(CloudbreathTokens.RadiusCell)
    Box(
        modifier = modifier
            // SPEC 5.2: visual cell >= 56dp; spatialHitTarget raises the
            // gaze/pinch hot zone to the 60dp ergonomic minimum.
            .heightIn(min = 56.dp)
            .spatialHitTarget()
            .spatialHoverEffect()
            .then(
                if (onClick != null) {
                    Modifier.clickable(role = Role.Button, onClick = onClick)
                } else {
                    Modifier
                },
            )
            .padding(2.dp)
            .semantics {
                contentDescription = copy.calendarCellDescription(
                    cell.dayOfMonth,
                    cell.minutes,
                    cell.checked,
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    color = if (cell.inMonth) CloudbreathTokens.calendarTierFill(cell.tier) else ColorTransparent,
                    shape = shape,
                )
                .then(
                    if (cell.isToday) {
                        Modifier.border(width = 1.5.dp, brush = CloudbreathTokens.TodayRing, shape = shape)
                    } else {
                        Modifier
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = cell.dayOfMonth.toString(),
                    fontSize = CloudbreathTokens.scaled(CloudbreathTokens.CalendarDaySize, textScale),
                    fontWeight = if (cell.isToday) CloudbreathTokens.StrongWeight else CloudbreathTokens.BodyWeight,
                    // All filled tiers are opaque milk->blue pre-blends with
                    // dark ink contrast >= 6:1 (CloudbreathTokens.calendarTierFill);
                    // only out-of-month padding days stay muted.
                    color = if (!cell.inMonth) {
                        CloudbreathTokens.TextMuted.copy(alpha = 0.35f)
                    } else {
                        CloudbreathTokens.TextPrimary
                    },
                )
                if (cell.checked) {
                    Icon(
                        imageVector = CloudbreathIcons.CheckBold,
                        contentDescription = null,
                        tint = CloudbreathTokens.calendarCheckTint(cell.tier),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        // V15/J5: a solid accent dot at the top-end corner reinforces today
        // even on the deepest tier-4 blue fill where the gradient ring alone
        // can compete with the cell's strong fill. The 1.5dp TodayRing stays.
        if (cell.isToday) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(CloudbreathTokens.AccentSurface),
            )
        }
    }
}

@Composable
private fun RecentRecordRow(
    record: CheckIn,
    copy: CloudbreathCopy,
    textScale: Float,
    opaque: Boolean,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .cloudGlassSurface(
                shape = RoundedCornerShape(CloudbreathTokens.RadiusControl),
                fill = CloudbreathTokens.GlassCard,
                opaque = opaque,
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = copy.recordDate(record.date),
                fontSize = CloudbreathTokens.scaled(CloudbreathTokens.BodySize, textScale),
                fontWeight = CloudbreathTokens.StrongWeight,
                color = CloudbreathTokens.TextPrimary,
            )
            Text(
                text = recentRecordSubtitle(record, copy),
                fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, textScale),
                fontWeight = CloudbreathTokens.BodyWeight,
                color = CloudbreathTokens.TextMuted,
                overflow = TextOverflow.Ellipsis,
                maxLines = 1,
            )
        }
        RecordTag(
            completed = record.completed,
            label = if (record.completed) copy.recordCompletedTag else copy.recordEarlyTag,
            textScale = textScale,
        )
    }
}

@Composable
private fun RecordTag(completed: Boolean, label: String, textScale: Float) {
    val shape = RoundedCornerShape(CloudbreathTokens.RadiusPill)
    Row(
        modifier = Modifier
            .background(
                color = if (completed) CloudbreathTokens.OkSurface else CloudbreathTokens.AccentSoft,
                shape = shape,
            )
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (completed) {
            Icon(
                imageVector = CloudbreathIcons.CheckBold,
                contentDescription = null,
                tint = CloudbreathTokens.OkInk,
                modifier = Modifier.size(16.dp),
            )
        }
        Text(
            text = label,
            fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, textScale),
            fontWeight = CloudbreathTokens.StrongWeight,
            color = if (completed) CloudbreathTokens.OkInk else CloudbreathTokens.AccentInk,
            maxLines = 1,
        )
    }
}

/** Local transparent alias to keep the cell fill expression readable. */
private val ColorTransparent: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color.Transparent
