package justpressok.tv

import android.content.Context

/** Keeps tiles and settings on the device. This class sends nothing. A search for a logo does, see LogoActivity. */
class TileStore(context: Context) {
    private val prefs = context.getSharedPreferences("tiles", Context.MODE_PRIVATE)

    val tiles: List<Tile>
        get() = TileList.fromJson(prefs.getString(KEY, null))

    /** Waits until the tiles are written. Returns false if that failed, the old ones then stay. */
    fun save(tiles: List<Tile>): Boolean {
        val old = prefs.getString(KEY, null)
        val saved = prefs.edit().putString(KEY, TileList.toJson(tiles)).commit()
        // The new tiles are in memory even if writing failed.
        if (!saved) prefs.edit().putString(KEY, old).apply()
        return saved
    }

    /** Stored by enum name. An unknown or missing name reads as CLASSIC. */
    var look: Look
        get() = Look.parse(prefs.getString(LOOK_KEY, null))
        set(value) = prefs.edit().putString(LOOK_KEY, value.name).apply()

    /** Stored by enum name. An unknown or missing name reads as PLAIN. */
    var background: Background
        get() = Background.parse(prefs.getString(BACKGROUND_KEY, null))
        set(value) = prefs.edit().putString(BACKGROUND_KEY, value.name).apply()

    private companion object {
        const val KEY = "tiles"
        const val LOOK_KEY = "look"
        const val BACKGROUND_KEY = "background"
    }
}
