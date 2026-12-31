package justpressok.tv

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Shows the tiles after switching on. Newer Android versions may block this start. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        // Fire OS may send this more than a minute after the tiles are there. The viewer may be watching by then.
        if (HomeActivity.shownSinceStart) return
        context.startActivity(
            Intent(context, HomeActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}
