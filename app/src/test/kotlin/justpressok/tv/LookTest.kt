package justpressok.tv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

class LookTest {
    /** WCAG 2.x contrast ratio between an opaque ARGB colour and white. Plain bit maths, no android.graphics. */
    private fun contrastWithWhite(argb: Int): Double {
        fun linear(channel: Int): Double {
            val s = channel / 255.0
            return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        val r = linear((argb shr 16) and 0xFF)
        val g = linear((argb shr 8) and 0xFF)
        val b = linear(argb and 0xFF)
        val luminance = 0.2126 * r + 0.7152 * g + 0.0722 * b
        return 1.05 / (luminance + 0.05)
    }

    @Test fun unknownLookFallsBackToClassic() {
        listOf(null, "", "modern", "GLASS").forEach { assertEquals(Look.CLASSIC, Look.parse(it)) }
        assertEquals(Look.MODERN, Look.parse("MODERN"))
    }

    @Test fun nextSwitchesBackAndForth() {
        assertEquals(Look.MODERN, Look.CLASSIC.next())
        assertEquals(Look.CLASSIC, Look.MODERN.next())
    }

    @Test fun sixDifferentColoursAreReadable() {
        assertEquals(6, TileColors.all.toSet().size)
        TileColors.all.forEach { assertTrue(contrastWithWhite(it) >= 7.0) }
    }

    @Test fun neighboursDiffer() =
        (0 until 5).forEach { assertNotEquals(TileColors.at(it), TileColors.at(it + 1)) }
}
