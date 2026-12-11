package com.personalkanban.app.domain.model

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

data class PositionedDayBlock(
    val task: TaskItem,
    val startMinuteOfDay: Int,
    val endMinuteOfDay: Int,
    val columnIndex: Int,
    val totalColumns: Int
)

data class DayTimelineData(
    val allDayTasks: List<TaskItem>,
    val timedBlocks: List<PositionedDayBlock>,
    val totalTimelineMinutes: Int = 24 * 60
)

data class WeekGap(
    val startMinuteOfDay: Int,
    val endMinuteOfDay: Int
) {
    val durationMinutes: Int get() = (endMinuteOfDay - startMinuteOfDay).coerceAtLeast(0)
}

sealed class WeekTimelineEntry {
    data class TaskEntry(
        val task: TaskItem,
        val startMin: Int,
        val endMin: Int,
        val isOverlapping: Boolean = false
    ) : WeekTimelineEntry()

    data class GapEntry(
        val gap: WeekGap
    ) : WeekTimelineEntry()
}

object PlanningEngine {

    fun tasksByDate(
        tasks: List<TaskItem>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Map<LocalDate, List<TaskItem>> {
        return tasks.asSequence()
            .filter { !it.isDeleted && !it.isArchived && it.dueAt != null }
            .groupBy { task ->
                Instant.ofEpochMilli(task.dueAt!!).atZone(zoneId).toLocalDate()
            }
    }

    fun layoutDayTimeline(
        tasksForDay: List<TaskItem>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): DayTimelineData {
        val allDay = tasksForDay.filter { !it.hasTime || it.dueAt == null }
        val timed = tasksForDay.filter { it.hasTime && it.dueAt != null }

        if (timed.isEmpty()) {
            return DayTimelineData(allDayTasks = allDay, timedBlocks = emptyList())
        }

        data class RawInterval(
            val task: TaskItem,
            val startMin: Int,
            val endMin: Int
        )

        val intervals = timed.map { task ->
            val zdt = Instant.ofEpochMilli(task.dueAt!!).atZone(zoneId)
            val start = (zdt.hour * 60 + zdt.minute).coerceIn(0, 24 * 60 - 1)
            val duration = task.durationMinutes.coerceIn(15, 720)
            val end = start + duration
            RawInterval(task, start, end)
        }.sortedWith(
            compareBy<RawInterval> { it.startMin }
                .thenByDescending { it.endMin - it.startMin }
        )

        // Group into connected overlapping clusters
        val clusters = mutableListOf<MutableList<RawInterval>>()
        var currentCluster = mutableListOf<RawInterval>()
        var clusterMaxEnd = -1

        for (item in intervals) {
            if (currentCluster.isEmpty() || item.startMin < clusterMaxEnd) {
                currentCluster.add(item)
                if (item.endMin > clusterMaxEnd) clusterMaxEnd = item.endMin
            } else {
                clusters.add(currentCluster)
                currentCluster = mutableListOf(item)
                clusterMaxEnd = item.endMin
            }
        }
        if (currentCluster.isNotEmpty()) {
            clusters.add(currentCluster)
        }

        val positioned = mutableListOf<PositionedDayBlock>()
        for (cluster in clusters) {
            val columnEndTimes = mutableListOf<Int>()
            val assigned = mutableListOf<Pair<RawInterval, Int>>()

            for (item in cluster) {
                var col = columnEndTimes.indexOfFirst { it <= item.startMin }
                if (col == -1) {
                    col = columnEndTimes.size
                    columnEndTimes.add(item.endMin)
                } else {
                    columnEndTimes[col] = item.endMin
                }
                assigned.add(item to col)
            }

            val totalCols = columnEndTimes.size.coerceAtLeast(1)
            for ((item, col) in assigned) {
                positioned.add(
                    PositionedDayBlock(
                        task = item.task,
                        startMinuteOfDay = item.startMin,
                        endMinuteOfDay = item.endMin,
                        columnIndex = col,
                        totalColumns = totalCols
                    )
                )
            }
        }

        val totalMinutes = maxOf(
            24 * 60,
            positioned.maxOfOrNull { it.endMinuteOfDay } ?: (24 * 60)
        )
        return DayTimelineData(
            allDayTasks = allDay,
            timedBlocks = positioned,
            totalTimelineMinutes = totalMinutes
        )
    }

    fun buildWeekDayEntries(
        tasksForDay: List<TaskItem>,
        zoneId: ZoneId = ZoneId.systemDefault(),
        minGapMinutes: Int = 15
    ): Pair<List<TaskItem>, List<WeekTimelineEntry>> {
        val allDay = tasksForDay.filter { !it.hasTime || it.dueAt == null }
        val timed = tasksForDay
            .filter { it.hasTime && it.dueAt != null }
            .map { task ->
                val zdt = Instant.ofEpochMilli(task.dueAt!!).atZone(zoneId)
                val start = (zdt.hour * 60 + zdt.minute).coerceIn(0, 24 * 60 - 1)
                val duration = task.durationMinutes.coerceIn(15, 720)
                val end = start + duration
                Triple(task, start, end)
            }
            .sortedWith(
                compareBy<Triple<TaskItem, Int, Int>> { it.second }
                    .thenByDescending { it.third }
                    .thenByDescending { it.first.priority.weight }
            )

        val entries = mutableListOf<WeekTimelineEntry>()
        var maxEndSoFar: Int? = null

        for ((task, start, end) in timed) {
            val prevEnd = maxEndSoFar
            if (prevEnd != null && start - prevEnd >= minGapMinutes) {
                entries.add(WeekTimelineEntry.GapEntry(WeekGap(prevEnd, start)))
            }
            val overlapping = prevEnd != null && start < prevEnd
            entries.add(WeekTimelineEntry.TaskEntry(task, start, end, isOverlapping = overlapping))
            maxEndSoFar = if (prevEnd == null) end else maxOf(prevEnd, end)
        }

        return allDay to entries
    }

    fun sortDayTasks(
        tasksForDay: List<TaskItem>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<TaskItem> {
        val allDay = tasksForDay
            .filter { !it.hasTime || it.dueAt == null }
            .sortedByDescending { it.priority.weight }
        val timed = tasksForDay
            .filter { it.hasTime && it.dueAt != null }
            .sortedWith(
                compareBy<TaskItem> {
                    val zdt = Instant.ofEpochMilli(it.dueAt!!).atZone(zoneId)
                    zdt.hour * 60 + zdt.minute
                }.thenByDescending { it.priority.weight }
            )
        return allDay + timed
    }

    fun unscheduledTasks(tasks: List<TaskItem>): List<TaskItem> {
        return tasks.filter {
            !it.isDeleted && !it.isArchived && it.dueAt == null && it.status != TaskStatus.DONE
        }
    }

    fun weekDaysFor(anchorDate: LocalDate): List<LocalDate> {
        val monday = anchorDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        return (0L..6L).map { monday.plusDays(it) }
    }

    fun monthGridDaysFor(yearMonth: YearMonth): List<LocalDate?> {
        val firstDay = yearMonth.atDay(1)
        val leadingEmpty = (firstDay.dayOfWeek.value - DayOfWeek.MONDAY.value + 7) % 7
        val daysInMonth = yearMonth.lengthOfMonth()
        val totalCellsRaw = leadingEmpty + daysInMonth
        val trailingEmpty = (7 - (totalCellsRaw % 7)) % 7

        val result = ArrayList<LocalDate?>(totalCellsRaw + trailingEmpty)
        repeat(leadingEmpty) { result.add(null) }
        for (day in 1..daysInMonth) {
            result.add(yearMonth.atDay(day))
        }
        repeat(trailingEmpty) { result.add(null) }
        return result
    }

    fun workloadLevel(taskCount: Int): Int = when {
        taskCount <= 0 -> 0
        taskCount <= 2 -> 1
        taskCount <= 4 -> 2
        taskCount <= 6 -> 3
        else -> 4
    }

    fun formatMinuteOfDay(minuteOfDay: Int): String {
        if (minuteOfDay <= 0) return "00:00"
        if (minuteOfDay == 24 * 60) return "24:00"
        val normalized = if (minuteOfDay > 24 * 60) minuteOfDay % (24 * 60) else minuteOfDay
        val h = normalized / 60
        val m = normalized % 60
        return "%02d:%02d".format(h, m)
    }
}
