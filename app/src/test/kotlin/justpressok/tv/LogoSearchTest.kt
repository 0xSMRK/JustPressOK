package justpressok.tv

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class LogoSearchTest {
    @Test fun startsWithTheLanguageOfTheDevice() {
        assertEquals(listOf("es", "en", "de"), LogoSearch.languages("es"))
        assertEquals(listOf("de", "en", "es"), LogoSearch.languages("de"))
        assertEquals(listOf("en", "de", "es"), LogoSearch.languages("fr"))
    }

    @Test fun encodesTheNameOfTheTile() {
        val url = LogoSearch.url("es", "RTVE 24h & más")
        assertTrue(url, url.startsWith("https://es.wikipedia.org/w/api.php?"))
        assertTrue(url, url.endsWith("&gsrsearch=RTVE+24h+%26+m%C3%A1s"))
        assertTrue(url, LogoSearch.trusted(url))
    }

    @Test fun ordersByIndexAndLeavesOutArticlesWithoutPicture() {
        val json = """{"batchcomplete":"","query":{"pages":{
            "11":{"index":3,"title":"Third","pageimage":"C.svg","thumbnail":{"source":"https://example.org/c.png"}},
            "12":{"index":2,"title":"No picture"},
            "13":{"index":1,"title":"First & best","pageimage":"A.svg","thumbnail":{"source":"https://example.org/a.png"}}
        }}}"""
        assertEquals(
            listOf(
                LogoHit("First & best", "A.svg", "https://example.org/a.png"),
                LogoHit("Third", "C.svg", "https://example.org/c.png"),
            ),
            LogoSearch.parse(json),
        )
    }

    @Test fun takesAtMostFivePicturesPerAnswer() {
        val pages = (1..8).joinToString(",") {
            """"$it":{"index":$it,"title":"$it","pageimage":"$it.svg","thumbnail":{"source":"https://example.org/$it.png"}}"""
        }
        val hits = LogoSearch.parse("""{"query":{"pages":{$pages}}}""")
        assertEquals(listOf("1", "2", "3", "4", "5"), hits.map { it.article })
    }

    @Test fun nothingFoundIsNotAnError() {
        assertEquals(emptyList<LogoHit>(), LogoSearch.parse("""{"batchcomplete":""}"""))
    }

    @Test fun errorsAndDamagedAnswersThrow() {
        listOf(
            """{"error":{"code":"cirrussearch-too-busy-error"}}""",
            "<html>",
            "",
            "{\"a\":".repeat(100_000),
        ).forEach { assertThrows(IOException::class.java) { LogoSearch.parse(it) } }
    }

    @Test fun onlyAsksWikimediaOverHttps() {
        listOf("https://upload.wikimedia.org/x/a.png", "https://en.wikipedia.org/a.png").forEach {
            assertTrue(it, LogoSearch.trusted(it))
        }
        listOf(
            "http://upload.wikimedia.org/a.png",
            "https://example.org/a.png",
            "https://wikimedia.org.example.org/a.png",
            "https://notwikimedia.org/a.png",
            "https://upload.wikimedia.org@example.org/a.png",
            "https://example.org\\@upload.wikimedia.org/a.png",
            "file:///data/a.png",
            "//upload.wikimedia.org/a.png",
            "",
        ).forEach { assertFalse(it, LogoSearch.trusted(it)) }
    }

    @Test fun readsUpToTheLimitAndNoFurther() {
        val requests = LogoRequests("Test")
        val data = ByteArray(40_000) { it.toByte() }
        val later = System.nanoTime() + 60_000_000_000L
        assertArrayEquals(data, requests.read(data.inputStream(), data.size, later))
        assertNull(requests.read(data.inputStream(), data.size - 1, later))
    }

    @Test fun givesUpOnSlowAnswers() {
        val past = System.nanoTime() - 1
        assertThrows(IOException::class.java) { LogoRequests("Test").read(ByteArray(10).inputStream(), 100, past) }
    }
}
