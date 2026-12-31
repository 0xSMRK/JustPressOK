package justpressok.tv

import org.junit.Assert.assertEquals
import org.junit.Test

class BackgroundTest {
    @Test fun unknownBackgroundFallsBackToPlain() {
        listOf(null, "", "gigantes", "OTHER").forEach { assertEquals(Background.PLAIN, Background.parse(it)) }
        assertEquals(Background.RAMBLA, Background.parse("RAMBLA"))
    }

    @Test fun nextVisitsAllAndReturnsToPlain() {
        val visited = generateSequence(Background.PLAIN) { it.next() }.take(6).toList()
        assertEquals(
            listOf(
                Background.PLAIN, Background.GIGANTES, Background.RAMBLA,
                Background.CLIFFS, Background.ANAGA, Background.PLAIN,
            ),
            visited,
        )
    }
}
