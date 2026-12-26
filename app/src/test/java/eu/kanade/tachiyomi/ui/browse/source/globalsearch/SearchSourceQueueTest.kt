package eu.kanade.tachiyomi.ui.browse.source.globalsearch

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.IOException

/**
 * SY-specific file
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SearchSourceQueueTest {
    @Test
    fun largeSearchNeverExceedsConcurrencyAndCompletesEverySource() = runTest {
        val completed = mutableListOf<Int>()
        var active = 0
        var peak = 0

        forEachSearchSource((0 until 500).toList(), concurrency = 8) { source ->
            active++
            peak = maxOf(peak, active)
            delay(10)
            completed.add(source)
            active--
        }

        assertEquals(8, peak)
        assertEquals((0 until 500).toList(), completed.sorted())
    }

    @Test
    fun timeoutsAndBrokenExtensionsDoNotBlockOtherSources() = runTest {
        val results = mutableMapOf<Int, Result<Int>>()
        forEachSearchSource((0..9).toList(), concurrency = 2) { source ->
            results[source] = searchSourceWithTimeout(timeoutMillis = 50) {
                when (source) {
                    0 -> awaitCancellation()
                    1 -> throw IOException("Server unavailable")
                    2 -> throw NoClassDefFoundError("Broken extension")
                    else -> {
                        delay(10)
                        source
                    }
                }
            }
        }

        assertEquals(10, results.size)
        assertTrue(results.getValue(0).isFailure)
        assertTrue(results.getValue(1).isFailure)
        assertTrue(results.getValue(2).isFailure)
        assertEquals((3..9).toList(), (3..9).map { results.getValue(it).getOrThrow() })
    }

    @Test
    fun cancellingSearchStopsQueuedWorkAndIsNotReportedAsAnError() = runTest {
        val started = mutableListOf<Int>()
        val completed = mutableListOf<Int>()
        var cancellationObserved = false
        val job = launch {
            forEachSearchSource((0..99).toList(), concurrency = 3) { source ->
                started.add(source)
                try {
                    searchSourceWithTimeout(timeoutMillis = 1_000) {
                        delay(500)
                        source
                    }
                    completed.add(source)
                } catch (e: CancellationException) {
                    cancellationObserved = true
                    throw e
                }
            }
        }
        advanceTimeBy(10)
        job.cancel()
        job.join()
        runCurrent()

        assertEquals(3, started.size)
        assertTrue(completed.isEmpty())
        assertTrue(cancellationObserved)
    }
}
