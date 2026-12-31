package justpressok.tv

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** APP: target is a package name. HLS: https address of a playlist. WEB: https address of a page. */
enum class TileKind { APP, HLS, WEB }

/**
 * [logo] is a file name in LogoStore, null for tiles without a picked logo.
 * [channel] is the number of the channel to start with, null opens the app as usual. See StartChannel.
 */
data class Tile(
    val title: String,
    val kind: TileKind,
    val target: String,
    val logo: String? = null,
    val channel: String? = null,
)

/** Pure operations on the list of tiles. Every function returns a new list. */
object TileList {
    /** More than six tiles would get too small to read from the sofa. */
    const val MAX = 6

    fun add(tiles: List<Tile>, tile: Tile) = if (tiles.size < MAX) tiles + tile else tiles

    fun move(tiles: List<Tile>, index: Int, by: Int): List<Tile> {
        val to = index + by
        if (index !in tiles.indices || to !in tiles.indices) return tiles
        return tiles.toMutableList().apply { add(to, removeAt(index)) }
    }

    fun rename(tiles: List<Tile>, index: Int, title: String): List<Tile> {
        val clean = title.trim()
        if (clean.isEmpty()) return tiles
        return tiles.mapIndexed { i, tile -> if (i == index) tile.copy(title = clean) else tile }
    }

    fun remove(tiles: List<Tile>, index: Int) = tiles.filterIndexed { i, _ -> i != index }

    /**
     * Sets the logo of [tile], which was at [index] when the helper opened the search.
     * Looks for it elsewhere if it was moved since. Null if it is gone.
     */
    fun withLogo(tiles: List<Tile>, index: Int, tile: Tile, logo: String?): List<Tile>? {
        val at = if (tiles.getOrNull(index) == tile) index else tiles.indexOf(tile)
        return if (at < 0) null else tiles.mapIndexed { i, it -> if (i == at) it.copy(logo = logo) else it }
    }

    fun withChannel(tiles: List<Tile>, index: Int, channel: String?) =
        tiles.mapIndexed { i, tile -> if (i == index) tile.copy(channel = channel) else tile }

    fun columnsFor(count: Int) = when (count) {
        0, 1 -> 1
        2, 4 -> 2
        else -> 3
    }

    fun toJson(tiles: List<Tile>): String = JSONArray().apply {
        tiles.forEach {
            // org.json leaves out a logo or channel that is null.
            put(
                JSONObject().put("title", it.title).put("kind", it.kind.name).put("target", it.target)
                    .put("logo", it.logo).put("channel", it.channel),
            )
        }
    }.toString()

    /** Skips entries it cannot read: a TV that shows fewer tiles beats one that crashes. */
    fun fromJson(json: String?): List<Tile> {
        val array = try {
            JSONArray(json ?: return emptyList())
        } catch (_: JSONException) {
            return emptyList()
        }
        return (0 until array.length()).mapNotNull { i ->
            val item = array.optJSONObject(i) ?: return@mapNotNull null
            val kind = TileKind.entries.find { it.name == item.optString("kind") }
            val title = item.optString("title")
            val target = item.optString("target")
            val logo = (item.opt("logo") as? String)?.takeIf(LogoStore::isName)
            val channel = (item.opt("channel") as? String)?.let(StartChannel::parse)
            if (kind == null || title.isEmpty() || target.isEmpty()) null else Tile(title, kind, target, logo, channel)
        }.take(MAX)
    }
}
