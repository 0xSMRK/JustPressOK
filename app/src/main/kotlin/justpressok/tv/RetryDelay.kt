package justpressok.tv

object RetryDelay {
    /** 2, 4, 8, 16, then always 30 seconds. */
    fun millis(attempt: Int): Long = if (attempt >= 4) 30_000L else 2_000L shl attempt
}
