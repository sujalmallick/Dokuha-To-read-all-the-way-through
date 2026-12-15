package core.util

import kotlinx.coroutines.CancellationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class SuspendUtilsTest {

    @Test
    fun runSuspendCatching_rethrowsCancellationException() {
        assertFailsWith<CancellationException> {
            runSuspendCatching {
                throw CancellationException("coroutine cancelled")
            }
        }
    }

    @Test
    fun runSuspendCatching_wrapsOtherExceptionsInFailure() {
        val result = runSuspendCatching {
            throw IllegalStateException("network error")
        }
        assertTrue(result.isFailure)
        assertEquals("network error", result.exceptionOrNull()?.message)
    }

    @Test
    fun runSuspendCatching_returnsSuccessOnValue() {
        val result = runSuspendCatching { 42 }
        assertEquals(Result.success(42), result)
    }
}
