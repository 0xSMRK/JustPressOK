package justpressok.tv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeySequenceTest {
    private fun feed(s: KeySequence, vararg keys: Int) = keys.map(s::onKey)

    @Test fun firesOnlyOnCompleteSequence() {
        val s = KeySequence(listOf(1, 1, 2, 2))
        assertEquals(listOf(false, false, false, true), feed(s, 1, 1, 2, 2))
        assertFalse(s.onKey(2))
    }

    @Test fun extraKeyBeforeStartDoesNotMatter() {
        val s = KeySequence(listOf(1, 1, 2, 2))
        assertTrue(feed(s, 1, 1, 1, 2, 2).last())
    }

    @Test fun wrongKeyBreaksIt() {
        val s = KeySequence(listOf(1, 1, 2, 2))
        assertFalse(feed(s, 1, 1, 3, 2, 2).any { it })
    }
}
