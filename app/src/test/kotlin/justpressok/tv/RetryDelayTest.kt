package justpressok.tv

import org.junit.Assert.assertEquals
import org.junit.Test

class RetryDelayTest {
    @Test fun growsAndThenStaysAtThirtySeconds() {
        assertEquals(listOf(2L, 4L, 8L, 16L, 30L, 30L), (0..5).map { RetryDelay.millis(it) / 1000 })
        assertEquals(30_000L, RetryDelay.millis(10_000))
    }
}
