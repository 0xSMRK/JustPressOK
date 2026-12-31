package justpressok.tv

import org.junit.Assert.assertEquals
import org.junit.Test

class TileListTest {
    private fun app(name: String) = Tile(name, TileKind.APP, "pkg.$name")
    private val abc = listOf(app("a"), app("b"), app("c"))
    private fun List<Tile>.names() = joinToString("") { it.title }

    @Test fun addsUpToSixTiles() {
        val six = (1..6).fold(emptyList<Tile>()) { list, i -> TileList.add(list, app("$i")) }
        assertEquals(6, six.size)
        assertEquals(six, TileList.add(six, app("7")))
    }

    @Test fun movesWithinBounds() {
        assertEquals("bac", TileList.move(abc, 0, 1).names())
        assertEquals("acb", TileList.move(abc, 2, -1).names())
        assertEquals("abc", TileList.move(abc, 0, -1).names())
        assertEquals("abc", TileList.move(abc, 2, 1).names())
    }

    @Test fun renamesButIgnoresBlankNames() {
        assertEquals("aXc", TileList.rename(abc, 1, "  X ").names())
        assertEquals("abc", TileList.rename(abc, 1, "   ").names())
    }

    @Test fun survivesSaveAndLoad() {
        val tiles = listOf(
            app("Señal \"1\""),
            Tile("Own", TileKind.HLS, "https://example.org/a.m3u8?x=1&y=2"),
            Tile("Page", TileKind.WEB, "https://example.org/watch"),
        )
        assertEquals(tiles, TileList.fromJson(TileList.toJson(tiles)))
    }

    @Test fun damagedDataNeverCrashesAndKeepsGoodTiles() {
        assertEquals(emptyList<Tile>(), TileList.fromJson(null))
        assertEquals(emptyList<Tile>(), TileList.fromJson("{oops"))
        val mixed = """[{"title":"a","kind":"APP","target":"pkg.a"},{"title":"x","kind":"CATALOG","target":"y"},7]"""
        assertEquals("a", TileList.fromJson(mixed).names())
    }

    @Test fun logoIsOptionalAndSurvivesSaveAndLoad() {
        val old = """[{"title":"Own","kind":"WEB","target":"https://example.org/watch"}]"""
        assertEquals(null, TileList.fromJson(old).single().logo)
        val tiles = listOf(Tile("Own", TileKind.WEB, "https://example.org/watch", "0a1b-2c.png"), app("a"))
        assertEquals(tiles, TileList.fromJson(TileList.toJson(tiles)))
        assertEquals("0a1b-2c.png", TileList.rename(tiles, 0, "X").first().logo)
    }

    @Test fun logoNeverPointsOutsideItsFolder() {
        listOf("\"../tiles.png\"", "\"/data/a.png\"", "\"a/b.png\"", "\"..\"", "\".png\"", "\"a.png\\n\"", "\"\"", "7", "null").forEach {
            val json = """[{"title":"Own","kind":"HLS","target":"https://example.org/a.m3u8","logo":$it}]"""
            val tile = TileList.fromJson(json).single()
            assertEquals(it, null, tile.logo)
        }
    }

    @Test fun logoGoesToTheTileItWasPickedFor() {
        val twins = listOf(app("a"), app("b"), app("a"))
        fun logos(tiles: List<Tile>?) = tiles?.map { it.logo }
        assertEquals(listOf(null, null, "x.png"), logos(TileList.withLogo(twins, 2, app("a"), "x.png")))
        // Moved meanwhile.
        assertEquals(listOf(null, "x.png", null), logos(TileList.withLogo(twins, 0, app("b"), "x.png")))
        // Removed meanwhile.
        assertEquals(null, TileList.withLogo(twins, 1, app("c"), "x.png"))
    }

    @Test fun gridStaysReadable() {
        assertEquals(listOf(1, 2, 3, 2, 3, 3), (1..6).map(TileList::columnsFor))
    }
}
