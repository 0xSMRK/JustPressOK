package justpressok.tv

/** What lies behind clock and tiles, in either look. PLAIN stays the default: an update changes nothing. */
enum class Background {
    PLAIN, GIGANTES, RAMBLA, CLIFFS, ANAGA;

    /** Wraps around, so one button reaches all of them. */
    fun next(): Background = entries[(ordinal + 1) % entries.size]

    companion object {
        /** Unknown or missing names fall back to PLAIN, so a damaged preference never changes the screen. */
        fun parse(value: String?): Background = entries.find { it.name == value } ?: PLAIN
    }
}
