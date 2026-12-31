package justpressok.tv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StreamAddressTest {
    @Test fun acceptsHttpsPlaylists() {
        assertEquals("https://example.org/live.m3u8", StreamAddress.normalize(" https://example.org/live.m3u8 "))
        assertEquals("https://example.org/a.M3U8?t=1", StreamAddress.normalize("https://example.org/a.M3U8?t=1"))
    }

    @Test fun addsMissingScheme() {
        assertEquals("https://example.org/live.m3u8", StreamAddress.normalize("example.org/live.m3u8"))
    }

    @Test fun rejectsEverythingElse() {
        listOf(
            "", "   ", "http://example.org/a.m3u8", "file:///a.m3u8", "https:///a.m3u8",
            "https://example.org/", "https://example.org/watch?u=a.m3u8",
            "https://user:pw@example.org/a.m3u8", "https://exa mple.org/a.m3u8",
        ).forEach { assertNull(it, StreamAddress.normalize(it)) }
    }

    @Test fun acceptsAnyHttpsPage() {
        assertEquals("https://example.org/watch?v=1", StreamAddress.normalizePage(" example.org/watch?v=1 "))
        listOf("", "http://example.org/", "file:///a.html", "javascript:alert(1)", "https://user:pw@example.org/")
            .forEach { assertNull(it, StreamAddress.normalizePage(it)) }
    }
}
