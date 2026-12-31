package justpressok.tv

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent

/**
 * Prototype: brings the tiles back whenever the Amazon home screen appears.
 * Fire OS always sends the Home button to its own launcher, and disabling that launcher is not safe.
 */
class HomeButtonService : AccessibilityService() {
    private val handler by lazy { Handler(Looper.getMainLooper()) }
    private val afterPause = Runnable { if (amazonHomeInFront) showTiles() }
    private var amazonHomeInFront = false

    override fun onServiceConnected() {
        instance = this
        // After switching on, the Amazon home screen may already be there, without a new event.
        showTiles()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        val fromLauncher = event.packageName == AMAZON_LAUNCHER
        amazonHomeInFront = fromLauncher && isHomeScreen(event.className)
        if (amazonHomeInFront) {
            showTiles()
        } else if (fromLauncher && isSettings(event.className)) {
            // The settings are open, from now on Home should lead to the tiles again.
            resume()
        }
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        handler.removeCallbacks(afterPause)
        if (instance === this) instance = null
        super.onDestroy()
    }

    /** Pressing Home on the Amazon home screen causes no event, so the end of a pause needs its own check. */
    private fun checkAfter(milliseconds: Long) {
        handler.removeCallbacks(afterPause)
        handler.postDelayed(afterPause, milliseconds)
    }

    private fun showTiles() {
        if (SystemClock.elapsedRealtime() < pausedUntil) return
        // Without tiles there is nothing to show, and the helper still needs the Amazon home screen.
        if (TileStore(this).tiles.isEmpty()) return
        startActivity(
            Intent(this, HomeActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION),
        )
    }

    companion object {
        const val AMAZON_LAUNCHER = "com.amazon.tv.launcher"

        /** Upper limit. The pause ends as soon as the settings are open. */
        const val PAUSE_FOR_SETTINGS_MS = 5_000L

        /** Time for the helper to install apps. */
        const val PAUSE_FOR_AMAZON_HOME_MS = 10 * 60 * 1000L

        private var pausedUntil = 0L
        private var instance: HomeButtonService? = null

        /** HomeActivity_vNext on Fire OS 8. The name may differ slightly in other versions. */
        fun isHomeScreen(className: CharSequence?) = className?.contains("HomeActivity") == true

        fun isSettings(className: CharSequence?) = className?.contains("SettingsActivity") == true

        fun pause(milliseconds: Long) {
            pausedUntil = SystemClock.elapsedRealtime() + milliseconds
            instance?.checkAfter(milliseconds + 100)
        }

        fun resume() {
            pausedUntil = 0L
        }
    }
}
