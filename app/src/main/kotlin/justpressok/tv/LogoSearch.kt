package justpressok.tv

import org.json.JSONException
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URISyntaxException
import java.net.URL
import java.net.URLEncoder

/** The main picture of an article. [file] names the picture, the same one can turn up in several languages. */
data class LogoHit(val article: String, val file: String, val url: String)

/** Builds the questions to Wikipedia and reads the answers. */
object LogoSearch {
    private val LANGUAGES = listOf("en", "de", "es")
    private const val MAX_HITS = 5
    private val HOSTS = listOf("wikipedia.org", "wikimedia.org")

    /** All languages of the app, the one of the device first. */
    fun languages(device: String): List<String> = LANGUAGES.sortedByDescending { it == device }

    /** pilicense=any: most logos are not free and would otherwise be left out. */
    fun url(language: String, name: String): String =
        "https://$language.wikipedia.org/w/api.php?action=query&format=json&generator=search&gsrlimit=5" +
            "&prop=pageimages&piprop=thumbnail%7Cname&pilicense=any&pithumbsize=500" +
            "&gsrsearch=" + URLEncoder.encode(name, "UTF-8")

    /** At most five pictures, best match first. Throws IOException if the answer is an error or cannot be read. */
    fun parse(json: String): List<LogoHit> {
        val answer = try {
            JSONObject(json)
        } catch (e: JSONException) {
            throw IOException(e)
        } catch (_: StackOverflowError) {
            // Android's parser has no limit for nested data.
            throw IOException("Nested too deeply")
        }
        if (answer.has("error")) throw IOException(answer.optJSONObject("error")?.optString("code"))
        val pages = answer.optJSONObject("query")?.optJSONObject("pages") ?: return emptyList()
        return pages.keys().asSequence()
            .mapNotNull(pages::optJSONObject)
            .sortedBy { it.optInt("index", Int.MAX_VALUE) }
            .map {
                val picture = it.optJSONObject("thumbnail")?.optString("source").orEmpty()
                LogoHit(it.optString("title"), it.optString("pageimage"), picture)
            }
            .filter { it.file.isNotEmpty() && it.url.isNotEmpty() }
            .take(MAX_HITS)
            .toList()
    }

    /** True for encrypted addresses of Wikipedia and its picture server. */
    fun trusted(url: String): Boolean {
        val uri = try {
            URI(url)
        } catch (_: URISyntaxException) {
            return false
        }
        val host = uri.host?.lowercase() ?: return false
        return uri.scheme == "https" && uri.userInfo == null && HOSTS.any { host == it || host.endsWith(".$it") }
    }
}

/** Fetches one address at a time. Only [stop] may be called from another thread. */
class LogoRequests(private val userAgent: String) {
    @Volatile private var stopped = false
    @Volatile private var current: HttpURLConnection? = null

    /** HTTP code of the last request, null if there was no answer. For the log. */
    var lastCode: Int? = null
        private set

    /**
     * Returns null if this address has nothing usable: not Wikimedia, not found or more than [limit] bytes.
     * Throws IOException if asking further makes no sense right now: no network, too many requests, stopped.
     */
    fun get(address: String, limit: Int): ByteArray? {
        val deadline = System.nanoTime() + TIMEOUT_MS * 1_000_000L
        var url = address
        lastCode = null
        repeat(MAX_HOPS) {
            // Redirects are followed by hand, so that every single address is checked.
            if (!LogoSearch.trusted(url)) return null
            val connection = URL(url).openConnection() as HttpURLConnection
            current = connection
            try {
                if (stopped) throw IOException("Stopped")
                connection.connectTimeout = TIMEOUT_MS
                connection.readTimeout = TIMEOUT_MS
                connection.instanceFollowRedirects = false
                connection.setRequestProperty("User-Agent", userAgent)
                val code = connection.responseCode
                lastCode = code
                when {
                    code == HttpURLConnection.HTTP_OK ->
                        return connection.inputStream.use { read(it, limit, deadline) }
                    code in 300..399 ->
                        url = URL(URL(url), connection.getHeaderField("Location") ?: return null).toString()
                    code == HTTP_TOO_MANY_REQUESTS || code >= 500 -> throw IOException("HTTP $code")
                    else -> return null
                }
            } finally {
                current = null
                connection.disconnect()
            }
        }
        return null
    }

    /** Ends a running request as well. Closing a connection counts as network use, so not on the main thread. */
    fun stop() {
        stopped = true
        val running = current ?: return
        Thread { running.disconnect() }.start()
    }

    internal fun read(input: InputStream, limit: Int, deadline: Long): ByteArray? {
        val result = ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) return result.toByteArray()
            if (stopped) throw IOException("Stopped")
            if (System.nanoTime() > deadline) throw IOException("Too slow")
            if (result.size() + count > limit) return null
            result.write(buffer, 0, count)
        }
    }

    private companion object {
        const val TIMEOUT_MS = 15_000
        const val MAX_HOPS = 4
        const val HTTP_TOO_MANY_REQUESTS = 429
    }
}
