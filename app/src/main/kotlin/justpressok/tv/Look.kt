package justpressok.tv

/** Visual style of the home screen. CLASSIC stays the default: an update must not change what viewers already see. */
enum class Look {
    CLASSIC, MODERN;

    fun next(): Look = if (this == CLASSIC) MODERN else CLASSIC

    companion object {
        /** Unknown or missing names fall back to CLASSIC, so a damaged preference never changes the screen. */
        fun parse(value: String?): Look = entries.find { it.name == value } ?: CLASSIC
    }
}

/**
 * Background colours for the tiles, as opaque ARGB Ints. Each is dark enough for white text
 * at 7:1 or better, which is what a sofa-distance TV needs. Neighbours differ so that
 * adjacent tiles never blend into one block.
 */
object TileColors {
    val all: List<Int> = listOf(
        0xFF8F2F1D.toInt(),
        0xFF17598A.toInt(),
        0xFF484E55.toInt(),
        0xFF7A1620.toInt(),
        0xFF1F5F4A.toInt(),
        0xFF6E4A0E.toInt(),
    )

    /** Wraps around, so any tile position has a colour. */
    fun at(position: Int): Int = all[Math.floorMod(position, all.size)]
}
