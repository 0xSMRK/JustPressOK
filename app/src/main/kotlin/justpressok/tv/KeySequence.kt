package justpressok.tv

/** Recognises a fixed series of key presses, however slowly it is entered. */
class KeySequence(private val expected: List<Int>) {
    private val recent = ArrayDeque<Int>()

    fun onKey(key: Int): Boolean {
        recent.addLast(key)
        if (recent.size > expected.size) recent.removeFirst()
        if (recent != expected) return false
        recent.clear()
        return true
    }
}
