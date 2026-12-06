package com.tessera.launcher

import com.tessera.launcher.data.helper.GoogleDriveBackupManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GoogleDriveBackupManagerTest {

    @Test
    fun `parseDriveFilesListResponse extracts latest backup metadata`() {
        val json = """
            {
              "files": [
                {
                  "id": "file_abc_123",
                  "name": "tessera_launcher_backup.json",
                  "modifiedTime": "2026-12-06T15:30:00.000Z",
                  "size": "4096"
                }
              ]
            }
        """.trimIndent()

        val meta = GoogleDriveBackupManager.parseDriveFilesListResponse(json)
        assertNotNull(meta)
        assertEquals("file_abc_123", meta!!.fileId)
        assertEquals("tessera_launcher_backup.json", meta.name)
        assertEquals("2026-12-06T15:30:00.000Z", meta.modifiedTimeIso)
        assertEquals(4096L, meta.sizeBytes)
    }

    @Test
    fun `parseDriveFilesListResponse returns null when empty`() {
        assertNull(GoogleDriveBackupManager.parseDriveFilesListResponse("""{"files": []}"""))
        assertNull(GoogleDriveBackupManager.parseDriveFilesListResponse("invalid"))
    }

    @Test
    fun `buildMultipartCreateBody includes appDataFolder metadata and backup json`() {
        val bodyBytes = GoogleDriveBackupManager.buildMultipartCreateBody(
            boundary = "test_boundary",
            fileName = "tessera_launcher_backup.json",
            jsonPayload = """{"version":1}"""
        )
        val body = bodyBytes.toString(Charsets.UTF_8)
        assertTrue(body.contains("--test_boundary\r\n"))
        assertTrue(body.contains(""""parents":["appDataFolder"]"""))
        assertTrue(body.contains(""""name":"tessera_launcher_backup.json""""))
        assertTrue(body.contains("""{"version":1}"""))
        assertTrue(body.contains("--test_boundary--"))
    }

    @Test
    fun `parseDriveErrorMessage handles 401 and API error body`() {
        val expired = GoogleDriveBackupManager.parseDriveErrorMessage("{}", 401)
        assertTrue(expired.contains("expirada", ignoreCase = true))

        val apiErr = GoogleDriveBackupManager.parseDriveErrorMessage(
            """{"error":{"code":403,"message":"Insufficient Permission"}}""",
            403
        )
        assertEquals("Google Drive (403): Insufficient Permission", apiErr)
    }

    @Test
    fun `shouldRunAutoBackup enforces enabled state and 24h interval`() {
        val interval = GoogleDriveBackupManager.AUTO_BACKUP_INTERVAL_MS
        val now = 10_000_000_000L

        assertFalse(GoogleDriveBackupManager.shouldRunAutoBackup(enabled = false, lastBackupAtMs = 0L, nowMs = now))
        assertTrue(GoogleDriveBackupManager.shouldRunAutoBackup(enabled = true, lastBackupAtMs = 0L, nowMs = now))
        assertFalse(GoogleDriveBackupManager.shouldRunAutoBackup(enabled = true, lastBackupAtMs = now - interval + 10_000L, nowMs = now))
        assertTrue(GoogleDriveBackupManager.shouldRunAutoBackup(enabled = true, lastBackupAtMs = now - interval, nowMs = now))
    }
}
