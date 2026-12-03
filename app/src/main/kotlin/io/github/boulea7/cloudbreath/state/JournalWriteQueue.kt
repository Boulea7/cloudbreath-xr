package io.github.boulea7.cloudbreath.state

import io.github.boulea7.cloudbreath.core.JournalData
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

/**
 * Single-writer journal persistence queue (SPEC 6.2).
 *
 * All disk work — coalesced `journal.json` rewrites, startup load and clear
 * file maintenance — runs on one daemon `cloudbreath-journal-io` scheduled
 * executor, so there is exactly one writer touching `journal.json` / `.bak` /
 * `.tmp` at a time. [io.github.boulea7.cloudbreath.core.JournalRepository]'s
 * internal lock is the second layer for in-memory reads from the main thread.
 *
 * - [requestSave] implements the SPEC 300 ms coalescing window: consecutive
 *   requests keep only the latest [JournalData] snapshot and one write happens
 *   after the window closes (a check-in is minutes apart in practice, but rapid
 *   state changes / future batch writes cannot amplify fsync + full `.bak`
 *   copies on the frame thread);
 * - [flush] is the forced commit for `Application.onStop`: it cancels a pending
 *   coalesced write, submits the latest snapshot immediately and waits with a
 *   timeout. It must not be called from the IO thread itself (single-thread
 *   self-wait would time out);
 * - [runIo] serialises load / clear tasks on the same thread;
 * - every persist failure is handed to [onPersistError] (the controller raises
 *   a RecoveryBanner key) and never propagates into the frame loop or click
 *   handlers; the in-memory journal and completion panel stay usable.
 *
 * This class depends only on the JDK, so its coalesce / flush / failure
 * semantics are directly JVM-testable with short windows.
 */
class JournalWriteQueue(
    private val persist: (JournalData) -> Unit,
    private val onPersistError: (Throwable) -> Unit = {},
    private val coalesceDelayMs: Long = DEFAULT_COALESCE_DELAY_MS,
    private val flushTimeoutMs: Long = DEFAULT_FLUSH_TIMEOUT_MS,
    threadName: String = "cloudbreath-journal-io",
) {
    private val executor = Executors.newSingleThreadScheduledExecutor { r ->
        Thread(r, threadName).apply { isDaemon = true }
    }

    private val stateLock = ReentrantLock()
    private var pendingData: JournalData? = null
    private var pendingTask: ScheduledFuture<*>? = null

    /** Runs a whole IO task (load / clear) on the unique journal IO thread. */
    fun runIo(task: () -> Unit) {
        executor.execute(task)
    }

    /**
     * Async save request entering the [coalesceDelayMs] merge window. Multiple
     * calls within the window overwrite the pending snapshot; the window expiry
     * drains exactly one write of the latest state on the IO thread.
     */
    fun requestSave(data: JournalData) {
        stateLock.withLock {
            pendingData = data
            if (pendingTask == null) {
                pendingTask = executor.schedule(
                    { drainPending() },
                    coalesceDelayMs,
                    TimeUnit.MILLISECONDS,
                )
            }
        }
    }

    private fun drainPending() {
        val data = takePending() ?: return
        try {
            persist(data)
        } catch (t: Throwable) {
            onPersistError(t)
        }
    }

    private fun takePending(): JournalData? = stateLock.withLock {
        pendingTask = null
        val data = pendingData
        pendingData = null
        return data
    }

    /**
     * Forced persistence (Application.onStop). Cancels the pending coalesced
     * task — its snapshot is superseded by [data], the controller's current
     * latest in-memory state — and writes [data] on the IO thread, waiting up
     * to [flushTimeoutMs].
     *
     * @return true when the write task finished within the timeout; false on
     *         timeout (the atomic rename still prevents a half-written main
     *         file). Persist errors are reported via [onPersistError].
     */
    fun flush(data: JournalData): Boolean {
        cancelPending()
        val future = executor.submit {
            try {
                persist(data)
            } catch (t: Throwable) {
                onPersistError(t)
            }
        }
        return try {
            future.get(flushTimeoutMs, TimeUnit.MILLISECONDS)
            true
        } catch (_: TimeoutException) {
            future.cancel(true)
            false
        } catch (_: Throwable) {
            false
        }
    }

    /** Cancels the pending coalesced write and drops its snapshot (before clear). */
    fun cancelPending() {
        stateLock.withLock {
            pendingTask?.cancel(false)
            pendingTask = null
            pendingData = null
        }
    }

    /** Shuts the queue down (process-lifetime singleton normally never calls this). */
    fun shutdown() {
        cancelPending()
        executor.shutdown()
    }

    companion object {
        /** SPEC 6.2: merge consecutive write requests within 300 ms. */
        const val DEFAULT_COALESCE_DELAY_MS: Long = 300L

        /** Wait cap for onStop flush; the journal is a small JSON document. */
        const val DEFAULT_FLUSH_TIMEOUT_MS: Long = 8_000L
    }
}
