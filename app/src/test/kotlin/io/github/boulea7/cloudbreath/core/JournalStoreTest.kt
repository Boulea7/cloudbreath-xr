package io.github.boulea7.cloudbreath.core

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * JournalStore / JournalCodec: full round-trip, atomic write artifacts,
 * main -> .bak recovery, double-corruption quarantine, future schema guard and
 * tolerant per-record parsing (SPEC 6.2).
 */
class JournalStoreTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val fixedNow = 1_733_300_000_000L
    private val fixedClock = object : Clock {
        override fun nowMillis(): Long = fixedNow
    }

    private fun newStore(name: String = "cloudbreath"): JournalStore {
        val dir = tempFolder.newFolder(name)
        return JournalStore(File(dir, "journal.json"), fixedClock)
    }

    private fun sampleCheckIn(id: String = "ci-20261204-1733300000000"): CheckIn = CheckIn(
        id = id,
        date = "2026-12-04",
        mode = "box",
        plannedMinutes = 5,
        actualSeconds = 300,
        completed = true,
        startedAtEpochMs = 1_733_299_700_000L,
        endedAtEpochMs = fixedNow,
    )

    @Test
    fun saveAndLoadRoundTripsJournal() {
        val store = newStore()
        val data = JournalData(
            updatedAtEpochMs = 0L,
            checkIns = listOf(sampleCheckIn(), sampleCheckIn("ci-20261205-1733386400000").copy(date = "2026-12-05", mode = "resonant", actualSeconds = 109, completed = false)),
        )
        store.save(data)

        val loaded = store.load()
        assertEquals(JournalRecoveryStatus.LOADED_MAIN, store.recoveryStatus)
        // save stamps updatedAt from the injected clock.
        assertEquals(fixedNow, loaded.updatedAtEpochMs)
        assertEquals(JournalData.CURRENT_SCHEMA, loaded.schemaVersion)
        assertEquals(2, loaded.checkIns.size)
        assertEquals(data.checkIns[0], loaded.checkIns[0])
        assertEquals(data.checkIns[1], loaded.checkIns[1])

        // Atomic-write artifacts: main exists, tmp renamed away.
        assertTrue(store.file.exists())
        assertFalse(File(store.file.parentFile, "journal.json.tmp").exists())
        // First save had no previous main, so no .bak yet.
        assertFalse(store.backupFile.exists())
    }

    @Test
    fun missingFilesLoadEmptyWithEmptyStatus() {
        val store = newStore("empty")
        val data = store.load()
        assertEquals(JournalRecoveryStatus.EMPTY, store.recoveryStatus)
        assertTrue(data.checkIns.isEmpty())
        assertEquals(JournalData.CURRENT_SCHEMA, data.schemaVersion)
    }

    @Test
    fun secondSaveCopiesPreviousMainToBackup() {
        val store = newStore("bak")
        store.save(JournalData(checkIns = listOf(sampleCheckIn("old-id"))))
        assertTrue(store.file.exists())
        // First save: no prior main -> no backup.
        assertFalse(store.backupFile.exists())

        store.save(JournalData(checkIns = listOf(sampleCheckIn("new-id"))))
        assertTrue(store.backupFile.exists())
        val backupJson = JSONObject(store.backupFile.readText(Charsets.UTF_8))
        assertEquals("old-id", JournalCodec.fromJson(backupJson).checkIns.single().id)

        val main = store.load()
        assertEquals(JournalRecoveryStatus.LOADED_MAIN, store.recoveryStatus)
        assertEquals("new-id", main.checkIns.single().id)
    }

    @Test
    fun corruptMainRestoredFromValidBackup() {
        val store = newStore("restore")
        store.file.writeText("{ this is not valid json !!!")
        store.backupFile.writeText(
            JournalCodec.toJson(JournalData(checkIns = listOf(sampleCheckIn("bak-record")))).toString(2),
            Charsets.UTF_8,
        )

        val loaded = store.load()
        assertEquals(JournalRecoveryStatus.RESTORED_FROM_BACKUP, store.recoveryStatus)
        assertEquals(JournalStore.RECOVERY_RESTORED, store.recoveryMessage)
        assertEquals(listOf("bak-record"), loaded.checkIns.map { it.id })
        // Main was rewritten from the backup.
        val rewritten = JournalCodec.fromJson(JSONObject(store.file.readText(Charsets.UTF_8)))
        assertEquals("bak-record", rewritten.checkIns.single().id)
    }

    @Test
    fun missingMainLoadedFromBackupAndRewritten() {
        val store = newStore("frombak")
        store.backupFile.writeText(
            JournalCodec.toJson(JournalData(checkIns = listOf(sampleCheckIn("only-bak")))).toString(),
            Charsets.UTF_8,
        )

        val loaded = store.load()
        assertEquals(JournalRecoveryStatus.LOADED_FROM_BACKUP, store.recoveryStatus)
        assertEquals("only-bak", loaded.checkIns.single().id)
        assertTrue(store.file.exists())
    }

    @Test
    fun bothMainAndBackupCorruptQuarantinesMainAndStartsEmpty() {
        val store = newStore("quarantine")
        store.file.writeText("not json at all", Charsets.UTF_8)
        store.backupFile.writeText("also broken {{{", Charsets.UTF_8)

        val loaded = store.load()
        assertEquals(JournalRecoveryStatus.RESET_FROM_CORRUPT, store.recoveryStatus)
        assertEquals(JournalStore.RECOVERY_RESET, store.recoveryMessage)
        assertTrue(loaded.checkIns.isEmpty())

        // Corrupt main was isolated as journal.corrupt-<epochMs>.json.
        val quarantined = store.file.parentFile
            .listFiles { f -> f.name.startsWith("journal.corrupt-") && f.name.endsWith(".json") }
            ?.toList()
        assertEquals(1, quarantined?.size)
        assertEquals("journal.corrupt-$fixedNow.json", quarantined!!.single().name)
        // The original corrupt main is gone (renamed).
        assertFalse(store.file.exists())
    }

    @Test
    fun corruptMainWithoutBackupQuarantinesAndResets() {
        val store = newStore("nobak")
        store.file.writeText("<<<broken>>>", Charsets.UTF_8)

        val loaded = store.load()
        assertEquals(JournalRecoveryStatus.RESET_FROM_CORRUPT, store.recoveryStatus)
        assertTrue(loaded.checkIns.isEmpty())
        assertNotNull(
            store.file.parentFile.listFiles { f -> f.name.startsWith("journal.corrupt-") }
                ?.singleOrNull(),
        )
    }

    @Test
    fun futureSchemaVersionThrowsAndLeavesFilesUntouched() {
        val store = newStore("future")
        val futureJson = """{"schemaVersion": 99, "updatedAtEpochMs": 1, "checkIns": []}"""
        store.file.writeText(futureJson, Charsets.UTF_8)

        val error = assertThrows(UnsupportedJournalSchemaException::class.java) { store.load() }
        assertEquals(99, error.foundVersion)
        assertEquals(JournalData.CURRENT_SCHEMA, error.currentVersion)
        assertEquals(JournalRecoveryStatus.UNKNOWN_VERSION, store.recoveryStatus)
        // No quarantine / overwrite for a newer schema.
        assertEquals(futureJson, store.file.readText(Charsets.UTF_8))
        assertFalse(
            store.file.parentFile.listFiles { f -> f.name.startsWith("journal.corrupt-") }
                ?.any() ?: false,
        )
    }

    @Test
    fun codecSkipsMalformedIndividualRecordsButKeepsValidOnes() {
        val json = JSONObject(
            """
            {
              "schemaVersion": 1,
              "updatedAtEpochMs": 1733300000000,
              "checkIns": [
                {
                  "id": "good",
                  "date": "2026-12-04",
                  "mode": "box",
                  "plannedMinutes": 5,
                  "actualSeconds": 300,
                  "completed": true,
                  "startedAtEpochMs": 1,
                  "endedAtEpochMs": 2
                },
                {"id": "missing-required-fields"},
                "not-an-object"
              ]
            }
            """.trimIndent(),
        )
        val data = JournalCodec.fromJson(json)
        assertEquals(1, data.checkIns.size)
        assertEquals("good", data.checkIns.single().id)
    }

    @Test
    fun codecAppliesDefaultsToNewFields() {
        // Minimal record with only the required identity/time fields.
        val json = JSONObject(
            """
            {"checkIns":[{"id":"x","date":"2026-12-04","mode":"resonant","endedAtEpochMs":123}]}
            """.trimIndent(),
        )
        val record = JournalCodec.checkInFromJson(json.optJSONArray("checkIns")!!.getJSONObject(0))
        assertEquals("x", record.id)
        assertEquals(0, record.plannedMinutes)
        assertEquals(0, record.actualSeconds)
        assertFalse(record.completed)
        assertEquals(0L, record.startedAtEpochMs)
        assertEquals(123L, record.endedAtEpochMs)
        // Envelope defaults schema version to current.
        assertEquals(JournalData.CURRENT_SCHEMA, JournalCodec.fromJson(json).schemaVersion)
    }

    @Test
    fun deleteAllRemovesMainBackupTmpAndQuarantineFiles() {
        val store = newStore("delete")
        store.save(JournalData(checkIns = listOf(sampleCheckIn())))
        store.backupFile.writeText("bak", Charsets.UTF_8)
        File(store.file.parentFile, "journal.json.tmp").writeText("tmp", Charsets.UTF_8)
        File(store.file.parentFile, "journal.corrupt-111.json").writeText("bad", Charsets.UTF_8)
        File(store.file.parentFile, "unrelated.txt").writeText("keep", Charsets.UTF_8)

        store.deleteAll()

        assertFalse(store.file.exists())
        assertFalse(store.backupFile.exists())
        assertFalse(File(store.file.parentFile, "journal.json.tmp").exists())
        assertFalse(File(store.file.parentFile, "journal.corrupt-111.json").exists())
        // Unrelated files are untouched.
        assertTrue(File(store.file.parentFile, "unrelated.txt").exists())
    }

    @Test
    fun saveCreatesParentDirectories() {
        val dir = tempFolder.newFolder("nested")
        val deepFile = File(dir, "cloudbreath/journal.json")
        val store = JournalStore(deepFile, fixedClock)
        store.save(JournalData(checkIns = listOf(sampleCheckIn())))
        assertTrue(deepFile.exists())
        assertEquals(1, store.load().checkIns.size)
    }
}
