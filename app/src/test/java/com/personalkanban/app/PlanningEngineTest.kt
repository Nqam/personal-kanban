package com.personalkanban.app

import com.personalkanban.app.domain.model.PlanningEngine
import com.personalkanban.app.domain.model.TaskItem
import com.personalkanban.app.domain.model.TaskPriority
import com.personalkanban.app.domain.model.TaskStatus
import com.personalkanban.app.domain.model.WeekTimelineEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

class PlanningEngineTest {

    private val zone = ZoneId.of("UTC")
    private val day = LocalDate.of(2026, 12, 11)

    private fun timedTask(
        id: String,
        hour: Int,
        minute: Int = 0,
        durationMinutes: Int = 60
    ): TaskItem {
        val due = day.atTime(hour, minute).atZone(zone).toInstant().toEpochMilli()
        return TaskItem(
            id = id,
            title = "Task $id",
            status = TaskStatus.TODO,
            priority = TaskPriority.MEDIUM,
            dueAt = due,
            hasTime = true,
            durationMinutes = durationMinutes,
            createdAt = 100L,
            updatedAt = 100L
        )
    }

    private fun allDayTask(id: String): TaskItem {
        val due = day.atTime(23, 59).atZone(zone).toInstant().toEpochMilli()
        return TaskItem(
            id = id,
            title = "AllDay $id",
            status = TaskStatus.TODO,
            priority = TaskPriority.MEDIUM,
            dueAt = due,
            hasTime = false,
            createdAt = 100L,
            updatedAt = 100L
        )
    }

    @Test
    fun `layoutDayTimeline splits all-day and assigns columns for overlapping tasks`() {
        val ad = allDayTask("ad")
        val t1 = timedTask("1", hour = 10, minute = 0, durationMinutes = 90) // 10:00-11:30
        val t2 = timedTask("2", hour = 10, minute = 30, durationMinutes = 60) // 10:30-11:30 (overlaps t1)
        val t3 = timedTask("3", hour = 14, minute = 0, durationMinutes = 45) // 14:00-14:45 (separate)

        val result = PlanningEngine.layoutDayTimeline(listOf(ad, t1, t2, t3), zone)
        assertEquals(listOf("ad"), result.allDayTasks.map { it.id })
        assertEquals(3, result.timedBlocks.size)

        val b1 = result.timedBlocks.first { it.task.id == "1" }
        val b2 = result.timedBlocks.first { it.task.id == "2" }
        val b3 = result.timedBlocks.first { it.task.id == "3" }

        assertEquals(2, b1.totalColumns)
        assertEquals(2, b2.totalColumns)
        assertTrue(b1.columnIndex != b2.columnIndex)
        assertEquals(1, b3.totalColumns)
        assertEquals(0, b3.columnIndex)
        assertEquals(14 * 60 + 45, b3.endMinuteOfDay)
    }

    @Test
    fun `buildWeekDayEntries inserts visual gaps only for free windows of 15m or more`() {
        val t1 = timedTask("1", hour = 9, minute = 0, durationMinutes = 60) // 09:00-10:00
        val t2 = timedTask("2", hour = 11, minute = 30, durationMinutes = 30) // 11:30-12:00 (90m gap)
        val t3 = timedTask("3", hour = 12, minute = 0, durationMinutes = 60) // 12:00-13:00 (0m gap)

        val (_, entries) = PlanningEngine.buildWeekDayEntries(listOf(t1, t2, t3), zone)
        assertEquals(4, entries.size)
        assertTrue(entries[0] is WeekTimelineEntry.TaskEntry)
        assertTrue(entries[1] is WeekTimelineEntry.GapEntry)
        assertEquals(90, (entries[1] as WeekTimelineEntry.GapEntry).gap.durationMinutes)
        assertTrue(entries[2] is WeekTimelineEntry.TaskEntry)
        assertTrue(entries[3] is WeekTimelineEntry.TaskEntry)
    }

    @Test
    fun `weekDaysFor returns 7 days starting Monday`() {
        val week = PlanningEngine.weekDaysFor(day) // 2026-12-11 is Friday
        assertEquals(7, week.size)
        assertEquals(DayOfWeek.MONDAY, week.first().dayOfWeek)
        assertEquals(DayOfWeek.SUNDAY, week.last().dayOfWeek)
    }

    @Test
    fun `monthGridDaysFor aligns to Monday and is multiple of 7`() {
        val dec2026 = YearMonth.of(2026, 12)
        val grid = PlanningEngine.monthGridDaysFor(dec2026)
        assertEquals(0, grid.size % 7)
        assertEquals(31, grid.filterNotNull().size)
    }

    @Test
    fun `workloadLevel maps task counts to 5 gradient levels`() {
        assertEquals(0, PlanningEngine.workloadLevel(0))
        assertEquals(1, PlanningEngine.workloadLevel(1))
        assertEquals(1, PlanningEngine.workloadLevel(2))
        assertEquals(2, PlanningEngine.workloadLevel(3))
        assertEquals(2, PlanningEngine.workloadLevel(4))
        assertEquals(3, PlanningEngine.workloadLevel(5))
        assertEquals(3, PlanningEngine.workloadLevel(6))
        assertEquals(4, PlanningEngine.workloadLevel(7))
        assertEquals(4, PlanningEngine.workloadLevel(12))
    }

    @Test
    fun `layoutDayTimeline preserves full duration past midnight and keeps consecutive 15m tasks separate`() {
        val late = timedTask("late", hour = 23, minute = 55, durationMinutes = 60)
        val c1 = timedTask("c1", hour = 9, minute = 0, durationMinutes = 15)
        val c2 = timedTask("c2", hour = 9, minute = 15, durationMinutes = 15)

        val result = PlanningEngine.layoutDayTimeline(listOf(late, c1, c2), zone)
        val lateBlock = result.timedBlocks.first { it.task.id == "late" }
        val b1 = result.timedBlocks.first { it.task.id == "c1" }
        val b2 = result.timedBlocks.first { it.task.id == "c2" }

        assertEquals(23 * 60 + 55, lateBlock.startMinuteOfDay)
        assertEquals(23 * 60 + 55 + 60, lateBlock.endMinuteOfDay)
        assertEquals(23 * 60 + 55 + 60, result.totalTimelineMinutes)
        assertEquals("00:55", PlanningEngine.formatMinuteOfDay(lateBlock.endMinuteOfDay))
        assertEquals("24:00", PlanningEngine.formatMinuteOfDay(24 * 60))
        assertEquals(1, b1.totalColumns)
        assertEquals(1, b2.totalColumns)
        assertTrue(b1.endMinuteOfDay <= b2.startMinuteOfDay)
    }

    @Test
    fun `layoutDayTimeline places overlapping late-night tasks in columns without squishing`() {
        val t1 = timedTask("t1", hour = 23, minute = 30, durationMinutes = 60) // 23:30-00:30
        val t2 = timedTask("t2", hour = 23, minute = 50, durationMinutes = 30) // 23:50-00:20

        val result = PlanningEngine.layoutDayTimeline(listOf(t1, t2), zone)
        val b1 = result.timedBlocks.first { it.task.id == "t1" }
        val b2 = result.timedBlocks.first { it.task.id == "t2" }

        assertEquals(2, b1.totalColumns)
        assertEquals(2, b2.totalColumns)
        assertTrue(b1.columnIndex != b2.columnIndex)
        assertEquals(60, b1.endMinuteOfDay - b1.startMinuteOfDay)
        assertEquals(30, b2.endMinuteOfDay - b2.startMinuteOfDay)
    }

    @Test
    fun `buildWeekDayEntries flags overlapping tasks and breaks ties by duration then priority`() {
        val shortLow = timedTask("shortLow", hour = 10, minute = 0, durationMinutes = 30)
            .copy(priority = TaskPriority.LOW)
        val longHigh = timedTask("longHigh", hour = 10, minute = 0, durationMinutes = 90)
            .copy(priority = TaskPriority.HIGH)

        val (_, entries) = PlanningEngine.buildWeekDayEntries(listOf(shortLow, longHigh), zone)
        assertEquals(2, entries.size)
        val first = entries[0] as WeekTimelineEntry.TaskEntry
        val second = entries[1] as WeekTimelineEntry.TaskEntry
        assertEquals("longHigh", first.task.id)
        assertFalse(first.isOverlapping)
        assertEquals("shortLow", second.task.id)
        assertTrue(second.isOverlapping)
    }

    @Test
    fun `sortDayTasks places all-day first then timed chronologically and unscheduledTasks excludes done`() {
        val adLow = allDayTask("adLow").copy(priority = TaskPriority.LOW)
        val adHigh = allDayTask("adHigh").copy(priority = TaskPriority.CRITICAL)
        val tLate = timedTask("tLate", hour = 16, minute = 0)
        val tEarly = timedTask("tEarly", hour = 8, minute = 30)
        val unscheduledTodo = allDayTask("u1").copy(dueAt = null, status = TaskStatus.TODO)
        val unscheduledDone = allDayTask("u2").copy(dueAt = null, status = TaskStatus.DONE)

        val sorted = PlanningEngine.sortDayTasks(listOf(tLate, adLow, tEarly, adHigh), zone)
        assertEquals(listOf("adHigh", "adLow", "tEarly", "tLate"), sorted.map { it.id })

        val unscheduled = PlanningEngine.unscheduledTasks(listOf(unscheduledTodo, unscheduledDone, tEarly))
        assertEquals(listOf("u1"), unscheduled.map { it.id })
    }
}
