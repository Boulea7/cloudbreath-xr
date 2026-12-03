package io.github.boulea7.cloudbreath.core

import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** Storage failure (write/persist); callers catch and keep the in-memory journal usable. */
open class JournalStorageException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** The journal file uses a schemaVersion newer than this build understands. */
class UnsupportedJournalSchemaException(
    val foundVersion: Int,
    val currentVersion: Int,
) : JournalStorageException("Unsupported journal schemaVersion $foundVersion (current $currentVersion)")

/** Outcome of the startup load recovery flow (drives the status-bar hint). */
enum class JournalRecoveryStatus {
    /** Main file parsed normally. */
    LOADED_MAIN,
    /** Main file absent; loaded from `.bak` and rewrote the main file. */
    LOADED_FROM_BACKUP,
    /** Main file corrupt; valid `.bak` restored over the main file. */
    RESTORED_FROM_BACKUP,
    /** Main and backup both unusable; corrupt main quarantined, empty journal. */
    RESET_FROM_CORRUPT,
    /** Main file schemaVersion is newer than this build (read-only error state). */
    UNKNOWN_VERSION,
    /** First launch / no files: empty journal. */
    EMPTY,
}

/**
 * Atomic `journal.json` persistence with backup and corruption recovery
 * (SPEC 6.2).
 *
 * File layout in the directory supplied by the Android layer
 * (`context.filesDir/cloudbreath/`):
 * - main `journal.json`;
 * - `journal.json.tmp` (write + flush + fsync, then atomic rename);
 * - `journal.json.bak` (previous main copied before each commit);
 * - `journal.corrupt-<epochMs>.json` (quarantined unreadable main).
 *
 * This class guarantees single-save atomicity and load recovery semantics and
 * is fully testable on the JVM with a temporary directory. Thread serialisation
 * and 300 ms write coalescing are the Android repository layer's responsibility.
 */
class JournalStore(
    val file: File,
    private val clock: Clock = SystemClock,
) {
    val backupFile: File get() = File(file.parentFile, file.name + ".bak")
    private val tmpFile: File get() = File(file.parentFile, file.name + ".tmp")

    /** Recovery outcome of the most recent [load]. */
    var recoveryStatus: JournalRecoveryStatus = JournalRecoveryStatus.EMPTY
        private set

    /** Recovery hint code (`journal_data_restored` / `journal_data_reset`) or null. */
    var recoveryMessage: String? = null
        private set

    /**
     * Loads the journal following the SPEC recovery order:
     * main -> `.bak` -> quarantine + empty start.
     *
     * @throws UnsupportedJournalSchemaException when the main file declares a
     *  newer schema version; files are left untouched.
     */
    fun load(): JournalData {
        if (!file.exists()) {
            val restored = loadFromBackup(restoreMain = true)
            if (restored != null) {
                recoveryStatus = JournalRecoveryStatus.LOADED_FROM_BACKUP
                recoveryMessage = null
                return restored
            }
            recoveryStatus = JournalRecoveryStatus.EMPTY
            recoveryMessage = null
            return JournalData()
        }

        val mainJson = readJsonObject(file)
        if (mainJson != null) {
            val version = mainJson.optInt("schemaVersion", JournalData.CURRENT_SCHEMA)
            if (version > JournalData.CURRENT_SCHEMA) {
                recoveryStatus = JournalRecoveryStatus.UNKNOWN_VERSION
                throw UnsupportedJournalSchemaException(version, JournalData.CURRENT_SCHEMA)
            }
            try {
                val data = JournalCodec.fromJson(mainJson)
                recoveryStatus = JournalRecoveryStatus.LOADED_MAIN
                recoveryMessage = null
                return data
            } catch (_: Exception) {
                // Structurally parseable envelope but codec failure: fall through to backup.
            }
        }

        val fromBackup = loadFromBackup(restoreMain = true)
        if (fromBackup != null) {
            recoveryStatus = JournalRecoveryStatus.RESTORED_FROM_BACKUP
            recoveryMessage = RECOVERY_RESTORED
            return fromBackup
        }

        quarantineCorruptMain()
        recoveryStatus = JournalRecoveryStatus.RESET_FROM_CORRUPT
        recoveryMessage = RECOVERY_RESET
        return JournalData()
    }

    private fun loadFromBackup(restoreMain: Boolean): JournalData? {
        val bak = backupFile
        if (!bak.exists()) return null
        val json = readJsonObject(bak) ?: return null
        val version = json.optInt("schemaVersion", JournalData.CURRENT_SCHEMA)
        if (version > JournalData.CURRENT_SCHEMA) return null
        return try {
            val data = JournalCodec.fromJson(json)
            if (restoreMain) {
                runCatching { bak.copyTo(file, overwrite = true) }
            }
            data
        } catch (_: Exception) {
            null
        }
    }

    private fun quarantineCorruptMain() {
        if (!file.exists()) return
        val quarantine = File(
            file.parentFile,
            "${file.nameWithoutExtension}.corrupt-${clock.nowMillis()}.json",
        )
        try {
            if (!file.renameTo(quarantine)) {
                Files.copy(file.toPath(), quarantine.toPath(), StandardCopyOption.REPLACE_EXISTING)
                file.delete()
            }
        } catch (_: Exception) {
            // Quarantine failure must not block the empty start.
        }
    }

    /**
     * Atomically persists [data]: write `journal.json.tmp` (flush + best-effort
     * fsync), copy the previous main to `.bak`, then rename over the main file
     * (falling back to atomic move / copy).
     */
    fun save(data: JournalData) {
        val parent = file.parentFile
        if (parent != null && !parent.exists()) parent.mkdirs()

        val stamped = data.copy(
            schemaVersion = JournalData.CURRENT_SCHEMA,
            updatedAtEpochMs = clock.nowMillis(),
        )
        val root = JournalCodec.toJson(stamped)

        try {
            FileOutputStream(tmpFile).use { fos ->
                OutputStreamWriter(fos, StandardCharsets.UTF_8).use { writer ->
                    writer.write(root.toString(2))
                    writer.flush()
                }
                try {
                    fos.fd.sync()
                } catch (_: java.io.IOException) {
                    // fsync may be refused by some sandboxes; the same-directory
                    // atomic rename is still the commit point.
                }
            }
        } catch (e: java.io.IOException) {
            // ENOSPC / unwritable directory / I/O failure: normalize to the
            // storage exception the controller catches at the write boundary so
            // the in-memory journal and completion flow stay alive (SPEC 6.2).
            throw JournalStorageException("Failed to write ${tmpFile.absolutePath}", e)
        }

        if (file.exists()) {
            runCatching { file.copyTo(backupFile, overwrite = true) }
        }

        if (!tmpFile.renameTo(file)) {
            try {
                Files.move(
                    tmpFile.toPath(),
                    file.toPath(),
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING,
                )
            } catch (_: Exception) {
                try {
                    Files.copy(tmpFile.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
                    tmpFile.delete()
                } catch (e: Exception) {
                    throw JournalStorageException("Failed to persist ${file.absolutePath}", e)
                }
            }
        }
    }

    /**
     * Deletes all journal data for "clear all check-in data" (SPEC 6.1):
     * main, tmp, backup and every quarantined corrupt isolate next to them.
     */
    fun deleteAll() {
        listOf(file, tmpFile, backupFile).forEach { f ->
            runCatching { if (f.exists()) f.delete() }
        }
        val parent = file.parentFile ?: return
        val prefix = "${file.nameWithoutExtension}.corrupt-"
        parent.listFiles { candidate ->
            candidate.isFile && candidate.name.startsWith(prefix) && candidate.name.endsWith(".json")
        }?.forEach { f ->
            runCatching { f.delete() }
        }
    }

    private fun readJsonObject(f: File): JSONObject? = try {
        JSONObject(f.readText(StandardCharsets.UTF_8))
    } catch (_: Exception) {
        null
    }

    companion object {
        const val RECOVERY_RESTORED: String = "journal_data_restored"
        const val RECOVERY_RESET: String = "journal_data_reset"
    }
}
