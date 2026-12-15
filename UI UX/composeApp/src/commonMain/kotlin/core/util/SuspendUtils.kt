package core.util

import kotlinx.coroutines.CancellationException

/**
 * Executes [block] and wraps non-cancellation failures in [Result],
 * rethrowing [CancellationException] so structured concurrency stays intact.
 */
inline fun <T> runSuspendCatching(block: () -> T): Result<T> =
    runCatching(block).onFailure { error ->
        if (error is CancellationException) throw error
    }
