package eu.kanade.tachiyomi.ui.browse.source.globalsearch

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger

// SY -->
internal const val MAX_CONCURRENT_SOURCE_SEARCHES = 8
internal const val SOURCE_SEARCH_TIMEOUT_MILLIS = 25_000L

/**
 * Run a fixed number of workers instead of starting a coroutine for every source.
 * A worker holds its slot until the search (including suspensions) finishes.
 */
internal suspend fun <T : Any> forEachSearchSource(
    sources: List<T>,
    concurrency: Int = MAX_CONCURRENT_SOURCE_SEARCHES,
    search: suspend (T) -> Unit,
) = coroutineScope {
    require(concurrency > 0)
    val next = AtomicInteger(0)
    repeat(minOf(concurrency, sources.size)) {
        launch {
            while (true) {
                ensureActive()
                val source = sources.getOrNull(next.getAndIncrement()) ?: break
                search(source)
            }
        }
    }
}

internal suspend fun <T : Any> searchSourceWithTimeout(
    timeoutMillis: Long = SOURCE_SEARCH_TIMEOUT_MILLIS,
    search: suspend () -> T,
): Result<T> {
    return try {
        val value = withTimeoutOrNull(timeoutMillis) { search() }
            ?: throw IOException("Source search timed out")
        Result.success(value)
    } catch (e: CancellationException) {
        // A new query or leaving the screen must cancel the entire old search.
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    } catch (e: LinkageError) {
        // An incompatible extension should not crash the whole search.
        Result.failure(e)
    }
}
// SY <--
