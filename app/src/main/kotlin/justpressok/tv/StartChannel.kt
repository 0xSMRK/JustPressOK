package justpressok.tv

import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Lets a tile for MagentaTV start with a channel instead of the menu of the app.
 * Telekom does not document this call. Found in and tested with version 3.184 on Fire OS 8.
 */
object StartChannel {
    const val MAGENTA_TV = "de.telekom.magentatv.firetv"

    fun supports(tile: Tile) = tile.kind == TileKind.APP && tile.target == MAGENTA_TV

    /** The channel number without leading zeros, null if [input] is none. */
    fun parse(input: String): String? =
        input.trim().takeIf { it.length in 1..4 && it.all { c -> c in '0'..'9' } }?.trimStart('0')?.ifEmpty { null }

    /** Null if the tile has no start channel or the app no longer accepts the call. */
    fun intent(context: Context, tile: Tile): Intent? {
        if (tile.channel == null || !supports(tile)) return null
        return Intent("de.telekom.magentatv.androidtv.action.SWITCH_CHANNEL")
            .setData(Uri.parse("content://de.telekom.magentatv.androidtv/SWITCH_CHANNEL/"))
            .setPackage(tile.target)
            .putExtra("channelNumber", tile.channel)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .takeIf { it.resolveActivity(context.packageManager) != null }
    }
}
