package justpressok.tv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StartChannelTest {
    private val magenta = Tile("MagentaTV", TileKind.APP, StartChannel.MAGENTA_TV)

    @Test fun acceptsChannelNumbersOnly() {
        assertEquals("1", StartChannel.parse(" 1 "))
        assertEquals("104", StartChannel.parse("0104"))
        listOf("", " ", "0", "000", "-1", "1.5", "12345", "ZDF", "1 2").forEach {
            assertEquals(it, null, StartChannel.parse(it))
        }
    }

    @Test fun onlyForAppsThatCanDoIt() {
        assertTrue(StartChannel.supports(magenta))
        assertFalse(StartChannel.supports(Tile("DAZN", TileKind.APP, "com.dazn")))
        assertFalse(StartChannel.supports(Tile("Page", TileKind.WEB, StartChannel.MAGENTA_TV)))
    }

    @Test fun channelSurvivesSaveLoadRenameAndMove() {
        val tiles = TileList.withChannel(listOf(Tile("DAZN", TileKind.APP, "com.dazn"), magenta), 1, "1")
        assertEquals(listOf(null, "1"), tiles.map { it.channel })
        assertEquals(tiles, TileList.fromJson(TileList.toJson(tiles)))
        assertEquals("1", TileList.rename(tiles, 1, "TV")[1].channel)
        assertEquals("1", TileList.move(tiles, 1, -1)[0].channel)
        assertEquals(null, TileList.withChannel(tiles, 1, null)[1].channel)
    }

    @Test fun oldAndDamagedChannelsAreIgnored() {
        listOf("", ""","channel":"x"""", ""","channel":7""", ""","channel":null""").forEach {
            val json = """[{"title":"M","kind":"APP","target":"${StartChannel.MAGENTA_TV}"$it}]"""
            assertEquals(it, null, TileList.fromJson(json).single().channel)
        }
    }
}
