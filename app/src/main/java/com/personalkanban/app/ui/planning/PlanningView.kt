package com.personalkanban.app.ui.planning

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.personalkanban.app.domain.model.DurationPresets
import com.personalkanban.app.domain.model.PlanningEngine
import com.personalkanban.app.domain.model.PlanningRange
import com.personalkanban.app.domain.model.TaskFilterEngine
import com.personalkanban.app.domain.model.TaskItem
import com.personalkanban.app.domain.model.TaskStatus
import com.personalkanban.app.domain.model.WeekTimelineEntry
import com.personalkanban.app.ui.theme.LocalIsDarkTheme
import com.personalkanban.app.ui.theme.accentColor
import com.personalkanban.app.ui.theme.color
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ruLocale = Locale("ru", "RU")
private val HOUR_HEIGHT_DP = 48.dp

@Composable
fun PlanningView(
    tasks: List<TaskItem>,
    planningRange: PlanningRange,
    selectedDate: LocalDate,
    onSelectRange: (PlanningRange) -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onTaskClick: (TaskItem) -> Unit,
    onQuickAddAt: (dueAtMillis: Long, hasTime: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val zone = remember { ZoneId.systemDefault() }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            nowMillis = System.currentTimeMillis()
        }
    }
    val today = remember(nowMillis, zone) { Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate() }
    val tasksMap = remember(tasks, zone) { PlanningEngine.tasksByDate(tasks, zone) }
    val unscheduled = remember(tasks) { PlanningEngine.unscheduledTasks(tasks) }
    var showUnscheduled by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        // Compact segmented range switcher (Сегодня / Неделя / Месяц)
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 3.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .padding(2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                PlanningRange.entries.forEach { range ->
                    val selected = planningRange == range
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
                        shadowElevation = if (selected) 1.dp else 0.dp,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSelectRange(range) }
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = range.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Period navigation row
        PeriodNavigator(
            planningRange = planningRange,
            selectedDate = selectedDate,
            today = today,
            onPrev = {
                val next = when (planningRange) {
                    PlanningRange.DAY -> selectedDate.minusDays(1)
                    PlanningRange.WEEK -> selectedDate.minusWeeks(1)
                    PlanningRange.MONTH -> selectedDate.minusMonths(1)
                }
                onSelectDate(next)
            },
            onNext = {
                val next = when (planningRange) {
                    PlanningRange.DAY -> selectedDate.plusDays(1)
                    PlanningRange.WEEK -> selectedDate.plusWeeks(1)
                    PlanningRange.MONTH -> selectedDate.plusMonths(1)
                }
                onSelectDate(next)
            },
            onToday = { onSelectDate(today) }
        )

        if (unscheduled.isNotEmpty()) {
            val isDark = LocalIsDarkTheme.current
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showUnscheduled = !showUnscheduled }
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Без срока (${unscheduled.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Icon(
                            imageVector = if (showUnscheduled) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = if (showUnscheduled) "Свернуть" else "Развернуть",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (showUnscheduled) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            unscheduled.forEach { task ->
                                AllDayTaskPill(
                                    task = task,
                                    isDark = isDark,
                                    nowMillis = nowMillis,
                                    onClick = { onTaskClick(task) }
                                )
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        when (planningRange) {
            PlanningRange.DAY -> {
                DayTimelineView(
                    date = selectedDate,
                    today = today,
                    nowMillis = nowMillis,
                    tasksForDay = tasksMap[selectedDate].orEmpty(),
                    zone = zone,
                    onTaskClick = onTaskClick,
                    onQuickAddAt = onQuickAddAt
                )
            }
            PlanningRange.WEEK -> {
                WeekScheduleView(
                    anchorDate = selectedDate,
                    today = today,
                    nowMillis = nowMillis,
                    tasksMap = tasksMap,
                    zone = zone,
                    onSelectDayForDetail = { day ->
                        onSelectDate(day)
                        onSelectRange(PlanningRange.DAY)
                    },
                    onTaskClick = onTaskClick,
                    onQuickAddAt = onQuickAddAt
                )
            }
            PlanningRange.MONTH -> {
                MonthHeatmapView(
                    selectedDate = selectedDate,
                    today = today,
                    nowMillis = nowMillis,
                    tasksMap = tasksMap,
                    zone = zone,
                    onSelectDate = onSelectDate,
                    onOpenDay = { day ->
                        onSelectDate(day)
                        onSelectRange(PlanningRange.DAY)
                    },
                    onTaskClick = onTaskClick,
                    onQuickAddForDay = { day ->
                        val due = day.atTime(23, 59).atZone(zone).toInstant().toEpochMilli()
                        onQuickAddAt(due, false)
                    }
                )
            }
        }
    }
}

@Composable
private fun PeriodNavigator(
    planningRange: PlanningRange,
    selectedDate: LocalDate,
    today: LocalDate,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit
) {
    val label = remember(planningRange, selectedDate) {
        when (planningRange) {
            PlanningRange.DAY -> {
                val fmt = DateTimeFormatter.ofPattern("EEE, d MMMM", ruLocale)
                selectedDate.format(fmt).replaceFirstChar { it.uppercase(ruLocale) }
            }
            PlanningRange.WEEK -> {
                val days = PlanningEngine.weekDaysFor(selectedDate)
                val fmt = DateTimeFormatter.ofPattern("d MMM", ruLocale)
                "${days.first().format(fmt)} – ${days.last().format(fmt)}"
            }
            PlanningRange.MONTH -> {
                val fmt = DateTimeFormatter.ofPattern("LLLL yyyy", ruLocale)
                selectedDate.format(fmt).replaceFirstChar { it.uppercase(ruLocale) }
            }
        }
    }

    val isCurrentPeriod = when (planningRange) {
        PlanningRange.DAY -> selectedDate == today
        PlanningRange.WEEK -> today in PlanningEngine.weekDaysFor(selectedDate)
        PlanningRange.MONTH -> YearMonth.from(selectedDate) == YearMonth.from(today)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 0.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(onClick = onPrev, modifier = Modifier.size(32.dp)) {
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = "Назад")
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            if (!isCurrentPeriod) {
                TextButton(onClick = onToday) {
                    Text("Сегодня", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        IconButton(onClick = onNext, modifier = Modifier.size(32.dp)) {
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = "Вперёд")
        }
    }
}

@Composable
private fun DayTimelineView(
    date: LocalDate,
    today: LocalDate,
    nowMillis: Long,
    tasksForDay: List<TaskItem>,
    zone: ZoneId,
    onTaskClick: (TaskItem) -> Unit,
    onQuickAddAt: (Long, Boolean) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val timelineData = remember(tasksForDay) { PlanningEngine.layoutDayTimeline(tasksForDay, zone) }
    val scrollState = rememberScrollState()
    val density = LocalDensity.current

    LaunchedEffect(date) {
        val targetHour = if (date == today) (LocalTime.now(zone).hour - 2).coerceIn(0, 14) else 8
        val px = with(density) { (HOUR_HEIGHT_DP * targetHour).roundToPx() }
        scrollState.scrollTo(px)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (timelineData.allDayTasks.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Весь день (${timelineData.allDayTasks.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    timelineData.allDayTasks.forEach { task ->
                        AllDayTaskPill(
                            task = task,
                            isDark = isDark,
                            nowMillis = nowMillis,
                            onClick = { onTaskClick(task) }
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
        ) {
            val extraHours = ((timelineData.totalTimelineMinutes - 24 * 60 + 59) / 60).coerceAtLeast(0)
            val gridHours = 24 + extraHours
            val totalGridHeight = HOUR_HEIGHT_DP * gridHours
            val containerHeight = totalGridHeight + 28.dp

            // Hour grid background
            Column(modifier = Modifier.fillMaxWidth().height(containerHeight)) {
                for (hour in 0 until gridHours) {
                    val isOverflowHour = hour >= 24
                    val hourModifier = if (!isOverflowHour) {
                        Modifier
                            .fillMaxWidth()
                            .height(HOUR_HEIGHT_DP)
                            .clickable {
                                val due = date.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()
                                onQuickAddAt(due, true)
                            }
                    } else {
                        Modifier
                            .fillMaxWidth()
                            .height(HOUR_HEIGHT_DP)
                    }
                    Box(modifier = hourModifier) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = "%02d:00".format(hour % 24),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isOverflowHour) {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier
                                    .width(44.dp)
                                    .padding(start = 8.dp, top = 1.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                HorizontalDivider(
                                    color = if (isOverflowHour) {
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    }
                                )
                                Spacer(modifier = Modifier.height(HOUR_HEIGHT_DP / 2 - 1.dp))
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                )
                            }
                        }
                    }
                }
                if (extraHours == 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "24:00",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier
                                .width(44.dp)
                                .padding(start = 8.dp)
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(28.dp))
            }

            // Current time red line
            if (date == today) {
                val nowTime = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalTime()
                val nowMinutes = nowTime.hour * 60 + nowTime.minute
                val yOffset = HOUR_HEIGHT_DP * (nowMinutes / 60f)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset(y = (yOffset - 4.dp).coerceAtLeast(0.dp))
                        .padding(start = 38.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.error)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(1.5.dp)
                            .background(MaterialTheme.colorScheme.error)
                    )
                }
            }

            // Proportional timed task blocks
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(containerHeight)
                    .padding(start = 46.dp, end = 10.dp)
            ) {
                val totalWidth = maxWidth
                timelineData.timedBlocks.forEach { block ->
                    val yOffset = HOUR_HEIGHT_DP * (block.startMinuteOfDay / 60f)
                    val durationHours = (block.endMinuteOfDay - block.startMinuteOfDay) / 60f
                    val blockHeight = (HOUR_HEIGHT_DP * durationHours - 1.5.dp).coerceAtLeast(18.dp)
                    val colWidth = totalWidth / block.totalColumns
                    val xOffset = colWidth * block.columnIndex
                    val cardWidth = (colWidth - 2.dp).coerceAtLeast(12.dp)

                    TimelineTaskCard(
                        task = block.task,
                        startMin = block.startMinuteOfDay,
                        endMin = block.endMinuteOfDay,
                        cardHeight = blockHeight,
                        isDark = isDark,
                        nowMillis = nowMillis,
                        onClick = { onTaskClick(block.task) },
                        modifier = Modifier
                            .offset(x = xOffset, y = yOffset)
                            .width(cardWidth)
                            .height(blockHeight)
                    )
                }
            }
        }
    }
}

@Composable
private fun WeekScheduleView(
    anchorDate: LocalDate,
    today: LocalDate,
    nowMillis: Long,
    tasksMap: Map<LocalDate, List<TaskItem>>,
    zone: ZoneId,
    onSelectDayForDetail: (LocalDate) -> Unit,
    onTaskClick: (TaskItem) -> Unit,
    onQuickAddAt: (Long, Boolean) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val weekDays = remember(anchorDate) { PlanningEngine.weekDaysFor(anchorDate) }
    val dayFmt = remember { DateTimeFormatter.ofPattern("EEE, d MMM", ruLocale) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        items(weekDays, key = { it.toEpochDay() }) { day ->
            val dayTasks = tasksMap[day].orEmpty()
            val (allDay, entries) = remember(dayTasks) {
                PlanningEngine.buildWeekDayEntries(dayTasks, zone)
            }
            val isToday = day == today

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                border = BorderStroke(
                    width = if (isToday) 1.5.dp else 1.dp,
                    color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Day header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSelectDayForDetail(day) }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = day.format(dayFmt).replaceFirstChar { it.uppercase(ruLocale) },
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            if (isToday) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "Сегодня",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (dayTasks.isNotEmpty()) {
                                Text(
                                    text = "${dayTasks.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = {
                                    val due = day.atTime(23, 59).atZone(zone).toInstant().toEpochMilli()
                                    onQuickAddAt(due, false)
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = "Добавить", modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    if (allDay.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            allDay.forEach { task ->
                                AllDayTaskPill(
                                    task = task,
                                    isDark = isDark,
                                    nowMillis = nowMillis,
                                    onClick = { onTaskClick(task) }
                                )
                            }
                        }
                    }

                    if (entries.isEmpty() && allDay.isEmpty()) {
                        Text(
                            text = "Свободный день",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        entries.forEach { entry ->
                            when (entry) {
                                is WeekTimelineEntry.GapEntry -> {
                                    val gap = entry.gap
                                    val gapHeight = (gap.durationMinutes * 0.35f).dp.coerceIn(26.dp, 52.dp)
                                    val gapLabel = "Окно · ${DurationPresets.formatDuration(gap.durationMinutes)} " +
                                        "(${PlanningEngine.formatMinuteOfDay(gap.startMinuteOfDay)}–${PlanningEngine.formatMinuteOfDay(gap.endMinuteOfDay)})"
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(gapHeight)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                val h = (gap.startMinuteOfDay / 60).coerceIn(0, 23)
                                                val m = (gap.startMinuteOfDay % 60).coerceIn(0, 59)
                                                val due = day.atTime(h, m).atZone(zone).toInstant().toEpochMilli()
                                                onQuickAddAt(due, true)
                                            }
                                    ) {
                                        Box(
                                            modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                                            contentAlignment = Alignment.CenterStart
                                        ) {
                                            Text(
                                                text = "+ $gapLabel",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                is WeekTimelineEntry.TaskEntry -> {
                                    val proportionalHeight: Dp = (26f + entry.task.durationMinutes * 0.65f).dp.coerceIn(36.dp, 184.dp)
                                    TimelineTaskCard(
                                        task = entry.task,
                                        startMin = entry.startMin,
                                        endMin = entry.endMin,
                                        cardHeight = proportionalHeight,
                                        isDark = isDark,
                                        nowMillis = nowMillis,
                                        isOverlapping = entry.isOverlapping,
                                        onClick = { onTaskClick(entry.task) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(proportionalHeight)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthHeatmapView(
    selectedDate: LocalDate,
    today: LocalDate,
    nowMillis: Long,
    tasksMap: Map<LocalDate, List<TaskItem>>,
    zone: ZoneId,
    onSelectDate: (LocalDate) -> Unit,
    onOpenDay: (LocalDate) -> Unit,
    onTaskClick: (TaskItem) -> Unit,
    onQuickAddForDay: (LocalDate) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val yearMonth = remember(selectedDate) { YearMonth.from(selectedDate) }
    val gridDays = remember(yearMonth) { PlanningEngine.monthGridDaysFor(yearMonth) }
    val selectedDayTasks = remember(tasksMap, selectedDate, zone) {
        PlanningEngine.sortDayTasks(tasksMap[selectedDate].orEmpty(), zone)
    }
    val dayHeaderFmt = remember { DateTimeFormatter.ofPattern("d MMMM", ruLocale) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Weekday headers
        Row(modifier = Modifier.fillMaxWidth()) {
            listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс").forEach { wd ->
                Text(
                    text = wd,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Calendar grid rows
        gridDays.chunked(7).forEach { week ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                week.forEach { day ->
                    if (day == null) {
                        Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                    } else {
                        val dayTasks = tasksMap[day].orEmpty()
                        val count = dayTasks.size
                        val level = PlanningEngine.workloadLevel(count)
                        val hasOverdue = dayTasks.any { TaskFilterEngine.isOverdue(it, nowMillis, zone) }
                        val isSelected = day == selectedDate
                        val isToday = day == today
                        val bgColor = workloadColor(level, isDark)

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(bgColor)
                                .border(
                                    width = if (isSelected || isToday) 1.5.dp else 0.5.dp,
                                    color = when {
                                        isSelected -> MaterialTheme.colorScheme.primary
                                        isToday -> MaterialTheme.colorScheme.tertiary
                                        else -> MaterialTheme.colorScheme.outlineVariant
                                    },
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { onSelectDate(day) }
                                .padding(4.dp)
                        ) {
                            Text(
                                text = "${day.dayOfMonth}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.align(Alignment.TopStart)
                            )

                            if (hasOverdue) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.error)
                                        .align(Alignment.TopEnd)
                                )
                            }

                            if (count > 0) {
                                Text(
                                    text = "$count",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.align(Alignment.BottomEnd)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Gradient Legend
        WorkloadLegend(isDark = isDark)

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Selected day summary & tasks
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Задачи на ${selectedDate.format(dayHeaderFmt)} (${selectedDayTasks.size})",
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = { onOpenDay(selectedDate) }) {
                    Text("День")
                }
                OutlinedButton(
                    onClick = { onQuickAddForDay(selectedDate) },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("+ Задача")
                }
            }
        }

        if (selectedDayTasks.isEmpty()) {
            Text(
                text = "На выбранный день задач нет",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            selectedDayTasks.forEach { task ->
                val dueTime = if (task.hasTime && task.dueAt != null) {
                    val zdt = java.time.Instant.ofEpochMilli(task.dueAt).atZone(zone)
                    val startMin = zdt.hour * 60 + zdt.minute
                    val endMin = startMin + task.durationMinutes.coerceIn(15, 720)
                    startMin to endMin
                } else null

                if (dueTime != null) {
                    val proportionalHeight = (26f + task.durationMinutes * 0.65f).dp.coerceIn(36.dp, 184.dp)
                    TimelineTaskCard(
                        task = task,
                        startMin = dueTime.first,
                        endMin = dueTime.second,
                        cardHeight = proportionalHeight,
                        isDark = isDark,
                        nowMillis = nowMillis,
                        onClick = { onTaskClick(task) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(proportionalHeight)
                    )
                } else {
                    AllDayTaskPill(
                        task = task,
                        isDark = isDark,
                        nowMillis = nowMillis,
                        onClick = { onTaskClick(task) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun WorkloadLegend(isDark: Boolean) {
    val gradientColors = (0..4).map { workloadColor(it, isDark) }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "Нагрузка по количеству задач",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Brush.horizontalGradient(gradientColors))
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                listOf("0", "1–2", "3–4", "5–6", "7+").forEach { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun workloadColor(level: Int, isDark: Boolean): Color {
    val base = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    return when (level) {
        0 -> base
        1 -> Color(0xFF34D399).copy(alpha = if (isDark) 0.24f else 0.22f)
        2 -> Color(0xFF38BDF8).copy(alpha = if (isDark) 0.30f else 0.28f)
        3 -> Color(0xFFF59E0B).copy(alpha = if (isDark) 0.34f else 0.32f)
        else -> Color(0xFFEF4444).copy(alpha = if (isDark) 0.38f else 0.34f)
    }
}

@Composable
private fun TimelineTaskCard(
    task: TaskItem,
    startMin: Int,
    endMin: Int,
    cardHeight: Dp,
    isDark: Boolean,
    nowMillis: Long,
    isOverlapping: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val priorityColor = task.priority.color(isDark)
    val statusColor = task.status.accentColor(isDark)
    val isOverdue = remember(task.dueAt, task.hasTime, task.status, nowMillis) {
        TaskFilterEngine.isOverdue(task, nowMillis)
    }
    val baseTimeLabel = "${PlanningEngine.formatMinuteOfDay(startMin)}–${PlanningEngine.formatMinuteOfDay(endMin)}"
    val timeLabel = if (isOverlapping) "$baseTimeLabel · пересечение" else baseTimeLabel
    val isUltraCompact = cardHeight < 36.dp
    val showExpandedMeta = cardHeight >= 66.dp
    val cornerRadius = if (isUltraCompact) 7.dp else 10.dp
    val verticalPadding = when {
        cardHeight < 24.dp -> 0.dp
        isUltraCompact -> 1.dp
        else -> 2.dp
    }

    Surface(
        shape = RoundedCornerShape(cornerRadius),
        color = statusColor.copy(alpha = if (isDark) 0.18f else 0.12f),
        border = BorderStroke(
            width = if (isOverdue) 1.5.dp else 1.dp,
            color = if (isOverdue) MaterialTheme.colorScheme.error else statusColor.copy(alpha = 0.45f)
        ),
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(
                        color = priorityColor,
                        size = Size(3.5.dp.toPx(), size.height)
                    )
                }
                .padding(
                    start = if (isUltraCompact) 8.dp else 9.dp,
                    end = if (isUltraCompact) 6.dp else 8.dp,
                    top = verticalPadding,
                    bottom = verticalPadding
                ),
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = if (task.status == TaskStatus.DONE) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = DurationPresets.formatDuration(task.durationMinutes),
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor
                )
            }
            if (!isUltraCompact) {
                Text(
                    text = timeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (showExpandedMeta) {
                val extraInfo = listOfNotNull(
                    task.customerName?.takeIf { it.isNotBlank() },
                    task.epicName?.takeIf { it.isNotBlank() },
                    task.description.takeIf { it.isNotBlank() }
                ).firstOrNull()
                if (extraInfo != null) {
                    Text(
                        text = extraInfo,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun AllDayTaskPill(
    task: TaskItem,
    isDark: Boolean,
    nowMillis: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val priorityColor = task.priority.color(isDark)
    val statusColor = task.status.accentColor(isDark)
    val isOverdue = remember(task.dueAt, task.hasTime, task.status, nowMillis) {
        TaskFilterEngine.isOverdue(task, nowMillis)
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = statusColor.copy(alpha = if (isDark) 0.16f else 0.10f),
        border = BorderStroke(
            width = if (isOverdue) 1.5.dp else 1.dp,
            color = if (isOverdue) MaterialTheme.colorScheme.error else statusColor.copy(alpha = 0.4f)
        ),
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = task.title,
            style = MaterialTheme.typography.labelMedium.copy(
                textDecoration = if (task.status == TaskStatus.DONE) TextDecoration.LineThrough else TextDecoration.None
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .drawBehind {
                    drawRect(
                        color = priorityColor,
                        size = Size(3.dp.toPx(), size.height)
                    )
                }
                .padding(start = 9.dp, end = 10.dp, top = 6.dp, bottom = 6.dp)
        )
    }
}
