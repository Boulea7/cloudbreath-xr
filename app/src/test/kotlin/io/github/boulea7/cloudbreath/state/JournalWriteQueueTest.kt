package io.github.boulea7.cloudbreath.state

import io.github.boulea7.cloudbreath.core.JournalData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Collections
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

/**
 * [JournalWriteQueue] semantics (SPEC 6.2 review fix): 300 ms coalescing keeps
 * only the latest snapshot, [JournalWriteQueue.flush] cancels the pending
 * coalesced write and commits immediately with a wait, and persist failures are
 * reported to [onPersistError] without escaping into the caller.
 */
class JournalWriteQueueTest {

    private fun data(updatedAt: Long): JournalData = JournalData(updatedAtEpochMs = updatedAt)

    private fun waitUntil(timeoutMs: Long = 2_000L, condition: () -> Boolean): Boolean {
        val deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMs)
        while (System.nanoTime() < deadline) {
            if (condition()) return true
            Thread.sleep(5L)
        }
        return condition()
    }

    @Test
    fun coalescesRapidRequestsToLatestSnapshotOnly() {
        val writes = Collections.synchronizedList(mutableListOf<Long>())
        val firstWrite = CountDownLatch(1)
        val queue = JournalWriteQueue(
            persist = { d ->
                writes.add(d.updatedAtEpochMs)
                firstWrite.countDown()
            },
            coalesceDelayMs = 40L,
            flushTimeoutMs = 2_000L,
        )
        try {
            queue.requestSave(data(1))
            queue.requestSave(data(2))
            queue.requestSave(data(3))
            assertTrue("coalesced write should fire", firstWrite.await(2, TimeUnit.SECONDS))
            assertEquals(listOf(3L), writes.toList())

            queue.requestSave(data(4))
            assertTrue(waitUntil { writes.size == 2 })
            assertEquals(listOf(3L, 4L), writes.toList())
        } finally {
            queue.shutdown()
        }
    }

    @Test
    fun flushCancelsPendingCoalesceAndWritesGivenSnapshot() {
        val writes = Collections.synchronizedList(mutableListOf<Long>())
        val queue = JournalWriteQueue(
            persist = { d -> writes.add(d.updatedAtEpochMs) },
            coalesceDelayMs = 60_000L,
            flushTimeoutMs = 2_000L,
        )
        try {
            queue.requestSave(data(1)) // coalesce task 60s out
            val completed = queue.flush(data(2))
            assertTrue("flush should complete within timeout", completed)
            assertEquals(listOf(2L), writes.toList())
            // The cancelled coalesced task must not write the stale snapshot later.
            Thread.sleep(120L)
            assertEquals(listOf(2L), writes.toList())
        } finally {
            queue.shutdown()
        }
    }

    @Test
    fun persistFailureIsReportedAndDoesNotEscape() {
        val errors = Collections.synchronizedList(mutableListOf<Throwable>())
        val errorLatch = CountDownLatch(1)
        val queue = JournalWriteQueue(
            persist = { _ -> throw java.io.IOException("ENOSPC simulated") },
            onPersistError = { t ->
                errors.add(t)
                errorLatch.countDown()
            },
            coalesceDelayMs = 20L,
            flushTimeoutMs = 2_000L,
        )
        try {
            // requestSave path: the queue catches the failure and reports it.
            queue.requestSave(data(1))
            assertTrue(errorLatch.await(2, TimeUnit.SECONDS))
            assertEquals(1, errors.size)
            assertTrue(errors.single() is java.io.IOException)

            // flush path also reports instead of throwing to the onStop caller.
            val flushError = AtomicReference<Throwable>()
            val queue2 = JournalWriteQueue(
                persist = { _ -> throw IllegalStateException("boom") },
                onPersistError = { flushError.set(it) },
                coalesceDelayMs = 300L,
            )
            try {
                val ok = queue2.flush(data(2))
                assertTrue(ok) // task ran to completion (error is callback-only)
                assertTrue(waitUntil { flushError.get() != null })
                assertTrue(flushError.get() is IllegalStateException)
            } finally {
                queue2.shutdown()
            }
        } finally {
            queue.shutdown()
        }
    }

    @Test
    fun runIoTasksRunSeriallyOnTheQueueThread() {
        val threads = Collections.synchronizedSet(mutableSetOf<String>())
        val latch = CountDownLatch(3)
        val queue = JournalWriteQueue(
            persist = { },
            coalesceDelayMs = 60_000L,
        )
        try {
            repeat(3) {
                queue.runIo {
                    threads.add(Thread.currentThread().name)
                    Thread.sleep(10L)
                    latch.countDown()
                }
            }
            assertTrue(latch.await(2, TimeUnit.SECONDS))
            assertEquals(1, threads.size)
            assertTrue(threads.single().startsWith("cloudbreath-journal-io"))
        } finally {
            queue.shutdown()
        }
    }
}
