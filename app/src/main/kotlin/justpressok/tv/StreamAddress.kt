package justpressok.tv

import java.net.URI
import java.net.URISyntaxException

object StreamAddress {
    /** Returns a clean https address of an HLS playlist (.m3u8), or null if it is not one. */
    fun normalize(input: String): String? = https(input)
        ?.takeIf { it.path.orEmpty().endsWith(".m3u8", ignoreCase = true) }
        ?.toString()

    /** Returns a clean https address of a web page, or null if it is not one. */
    fun normalizePage(input: String): String? = https(input)?.toString()

    private fun https(input: String): URI? {
        val text = input.trim()
        val uri = try {
            URI(if ("://" in text) text else "https://$text")
        } catch (_: URISyntaxException) {
            return null
        }
        val valid = uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrEmpty() && uri.userInfo == null
        return if (valid) uri else null
    }
}
