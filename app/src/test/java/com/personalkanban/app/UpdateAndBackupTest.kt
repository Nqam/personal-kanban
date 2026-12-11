package com.personalkanban.app

import com.personalkanban.app.data.local.TaskSnapshotDto
import com.personalkanban.app.data.remote.BackupCommentDto
import com.personalkanban.app.data.remote.BackupEpicDto
import com.personalkanban.app.data.remote.BackupPayload
import com.personalkanban.app.data.remote.GitHubUpdateService
import com.personalkanban.app.domain.model.TaskStatus
import com.personalkanban.app.ui.components.DateTimeFormatters
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class UpdateAndBackupTest {

    @Test
    fun `semver comparison detects newer versions accurately`() {
        val service = GitHubUpdateService(
            context = io.mockk.mockk(relaxed = true),
            okHttpClient = OkHttpClient(),
            json = Json { ignoreUnknownKeys = true }
        )

        assertTrue(service.isNewerVersion("1.0.1", "1.0.0"))
        assertTrue(service.isNewerVersion("1.1.0", "1.0.9"))
        assertTrue(service.isNewerVersion("2.0.0", "1.9.9"))
        assertFalse(service.isNewerVersion("1.0.0", "1.0.0"))
        assertFalse(service.isNewerVersion("0.9.9", "1.0.0"))
    }

    @Test
    fun `backup sha256 checksum is deterministic and detects tampering`() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val tasks = listOf(
            TaskSnapshotDto(id = "1", title = "Test", createdAt = 100L, updatedAt = 100L)
        )
        val comments = listOf(
            BackupCommentDto(id = "c1", taskId = "1", text = "Hello", createdAt = 100L, updatedAt = 100L)
        )

        val hash1 = BackupPayload.computeDataChecksum(tasks, comments, emptyList(), json)
        val hash2 = BackupPayload.computeDataChecksum(tasks, comments, emptyList(), json)
        assertEquals(hash1, hash2)
        assertEquals(64, hash1.length)

        val tampered = listOf(
            TaskSnapshotDto(id = "1", title = "Tampered", createdAt = 100L, updatedAt = 100L)
        )
        val hash3 = BackupPayload.computeDataChecksum(tampered, comments, emptyList(), json)
        assertNotEquals(hash1, hash3)
    }

    @Test
    fun `legacy backup statuses deserialize safely without crashing`() {
        val json = Json { ignoreUnknownKeys = true }
        val legacyJson = """
            [
              {"id":"1","title":"A","status":"INBOX","createdAt":100,"updatedAt":100},
              {"id":"2","title":"B","status":"PLANNED","createdAt":100,"updatedAt":100},
              {"id":"3","title":"C","status":"WAITING","createdAt":100,"updatedAt":100},
              {"id":"4","title":"D","status":"REVIEW","createdAt":100,"updatedAt":100},
              {"id":"5","title":"E","status":"DONE","createdAt":100,"updatedAt":100}
            ]
        """.trimIndent()
        val parsed = json.decodeFromString<List<TaskSnapshotDto>>(legacyJson)
        assertEquals(TaskStatus.TODO, parsed[0].status)
        assertEquals(TaskStatus.TODO, parsed[1].status)
        assertEquals(TaskStatus.IN_PROGRESS, parsed[2].status)
        assertEquals(TaskStatus.IN_PROGRESS, parsed[3].status)
        assertEquals(TaskStatus.DONE, parsed[4].status)
    }

    @Test
    fun `utc date picker round-trip preserves exact calendar date across positive and negative timezones`() {
        val targetDate = LocalDate.of(2026, 12, 15)
        listOf(ZoneId.of("Europe/Moscow"), ZoneId.of("America/New_York")).forEach { zone ->
            val localEndOfDay = DateTimeFormatters.endOfDayMillis(targetDate, zone)
            val utcPickerMillis = DateTimeFormatters.localDateToUtcPickerMillis(localEndOfDay, zone)
            val decoded = DateTimeFormatters.utcPickerMillisToLocalDate(utcPickerMillis)
            assertEquals(targetDate, decoded)
        }
    }

    @Test
    fun `applyDatePreservingTime keeps hour and minute when hasTime is true`() {
        val zone = ZoneId.of("Europe/Moscow")
        val initial = LocalDate.of(2026, 12, 11).atTime(14, 30).atZone(zone).toInstant().toEpochMilli()
        val movedDate = LocalDate.of(2026, 12, 20)

        val updated = DateTimeFormatters.applyDatePreservingTime(initial, hasTime = true, newDate = movedDate, zone = zone)
        val zdt = Instant.ofEpochMilli(updated).atZone(zone)
        assertEquals(movedDate, zdt.toLocalDate())
        assertEquals(14, zdt.hour)
        assertEquals(30, zdt.minute)
    }

    @Test
    fun `backup payload round-trips epics and defaults to empty list for older backups`() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val payloadWithEpics = BackupPayload(
            exportedAt = 1000L,
            appVersionName = "1.0.26",
            tasks = emptyList(),
            comments = emptyList(),
            customers = emptyList(),
            epics = listOf(BackupEpicDto(id = "e1", name = "Work", createdAt = 100L, updatedAt = 100L))
        )
        val encoded = json.encodeToString(BackupPayload.serializer(), payloadWithEpics)
        val decoded = json.decodeFromString(BackupPayload.serializer(), encoded)
        assertEquals(1, decoded.epics.size)
        assertEquals("Work", decoded.epics.first().name)

        val oldJson = """{"exportedAt":1000,"appVersionName":"1.0.25","tasks":[],"comments":[],"customers":[]}"""
        val decodedOld = json.decodeFromString(BackupPayload.serializer(), oldJson)
        assertTrue(decodedOld.epics.isEmpty())
    }
}
