package justpressok.tv

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Rect
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import android.view.KeyEvent
import android.view.View
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import java.io.IOException
import java.util.concurrent.Executors

/** For the helper: shows pictures from Wikipedia for the name of a tile. The app never picks one by itself. */
class LogoActivity : Activity() {
    private val worker = Executors.newSingleThreadExecutor()
    private lateinit var requests: LogoRequests
    private lateinit var tile: Tile
    private lateinit var languages: List<String>
    private lateinit var grid: GridLayout
    private lateinit var message: TextView
    private lateinit var retry: View
    private lateinit var none: View
    @Volatile private var stopped = false

    /** True from the start of a search until the focus leaves the status line. */
    private var waiting = false
    private var focusMovedAt = 0L

    // Only used on the worker thread. After an error the search goes on with the same language.
    private var nextLanguage = 0
    private val seen = mutableSetOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val version = packageManager.getPackageInfo(packageName, 0).versionName
        requests = LogoRequests("JustPressOK/$version (Android TV home screen)")
        tile = TileList.fromJson(intent.getStringExtra(EXTRA_TILE)).firstOrNull() ?: return finish()
        languages = LogoSearch.languages(resources.configuration.locales[0].language)
        setContentView(R.layout.logo)
        grid = findViewById(R.id.pictures)
        message = findViewById(R.id.message)
        retry = findViewById(R.id.retry)
        none = findViewById(R.id.no_logo)
        findViewById<TextView>(R.id.title).text = getString(R.string.logo_title, tile.title)
        message.setOnFocusChangeListener { _, focused -> if (!focused) waiting = false }
        retry.setOnClickListener { search() }
        none.setOnClickListener { pick(null) }
        search()
    }

    /** After Back, Android may take ten seconds until it calls onStop. */
    override fun onPause() {
        if (isFinishing) stopSearch()
        super.onPause()
    }

    /** Leaving the screen, also with Home or standby, ends the search. Coming back shows the setup. */
    override fun onStop() {
        stopSearch()
        finish()
        super.onStop()
    }

    override fun onDestroy() {
        stopSearch()
        super.onDestroy()
    }

    private fun stopSearch() {
        stopped = true
        requests.stop()
        worker.shutdownNow()
    }

    private fun search() {
        // OK on "Try again" can still arrive after Back.
        if (stopped) return
        say(R.string.logo_searching)
        // OK does nothing here, so a double press cannot remove the logo.
        message.requestFocus()
        waiting = true
        retry.visibility = View.GONE
        worker.execute {
            val complete = try {
                searchAll()
                true
            } catch (e: Exception) {
                // Old Android versions also throw other exceptions than IOException for network problems.
                // Neither name nor address of the tile belongs in the log, and the message may contain them.
                if (!stopped) Log.w(TAG, "Search failed: ${e.javaClass.name}, HTTP ${requests.lastCode}")
                false
            }
            show { searched(complete) }
        }
    }

    private fun searchAll() {
        var pause = false
        while (nextLanguage < languages.size) {
            // Several searches within a second are more than Wikipedia likes. stopSearch() ends the pause.
            if (pause) Thread.sleep(PAUSE_MS)
            pause = true
            searchIn(languages[nextLanguage])
            nextLanguage++
        }
    }

    private fun searchIn(language: String) {
        val answer = requests.get(LogoSearch.url(language, tile.title), MAX_ANSWER) ?: throw IOException("No answer")
        for (hit in LogoSearch.parse(answer.toString(Charsets.UTF_8))) {
            if (hit.file in seen) continue
            val picture = requests.get(hit.url, MAX_PICTURE)?.let(::decode)
            // After the request: a picture lost to an error gets another chance.
            seen += hit.file
            if (picture == null) {
                Log.w(TAG, "Picture skipped, HTTP ${requests.lastCode}")
            } else {
                show { add(hit.article, picture) }
            }
        }
    }

    private fun decode(data: ByteArray): Bitmap? {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(data, 0, data.size, options)
        val size = maxOf(options.outWidth, options.outHeight)
        if (size <= 0) return null
        options.inJustDecodeBounds = false
        // The next power of two that does not go below the wanted size. The rest is scaled exactly.
        options.inSampleSize = Integer.highestOneBit(maxOf(size / MAX_PIXELS, 1))
        val raw = BitmapFactory.decodeByteArray(data, 0, data.size, options) ?: return null
        val scale = MAX_PIXELS.toFloat() / maxOf(raw.width, raw.height)
        if (scale >= 1) return raw
        val width = (raw.width * scale).toInt().coerceAtLeast(1)
        val height = (raw.height * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(raw, width, height, true)
    }

    /** Runs on the main thread, unless the screen is gone by then. */
    private fun show(change: () -> Unit) = runOnUiThread { if (!stopped) change() }

    private fun add(article: String, picture: Bitmap) {
        val view = layoutInflater.inflate(R.layout.logo_hit, grid, false)
        view.findViewById<ImageView>(R.id.picture).setImageBitmap(picture)
        view.findViewById<TextView>(R.id.article).text = article
        view.setOnClickListener { pick(picture) }
        grid.addView(view)
        moveFocusTo(view)
        keepFocusVisible()
    }

    private fun searched(complete: Boolean) {
        when {
            !complete -> {
                say(R.string.logo_error)
                retry.visibility = View.VISIBLE
                moveFocusTo(retry)
            }
            grid.childCount == 0 -> {
                say(R.string.logo_nothing)
                // With a logo, OK on this button removes it. Then the helper has to go there.
                if (tile.logo == null) moveFocusTo(none)
            }
            else -> {
                // Never leave it to Android where the focus goes when the line disappears.
                if (message.isFocused) focusByItself(grid.getChildAt(0))
                message.visibility = View.GONE
            }
        }
        keepFocusVisible()
    }

    /** Only from the status line, and only if the helper has not moved since the search started. */
    private fun moveFocusTo(view: View) {
        if (waiting) focusByItself(view)
    }

    private fun focusByItself(view: View) {
        view.requestFocus()
        focusMovedAt = SystemClock.uptimeMillis()
    }

    /** New pictures push the entries below them down, maybe off the screen. */
    private fun keepFocusVisible() {
        val focused = currentFocus ?: return
        // As far from the edge as the layout asks for, because some TVs crop it.
        val margin = findViewById<View>(R.id.content).paddingBottom
        focused.post {
            focused.requestRectangleOnScreen(Rect(0, -margin, focused.width, focused.height + margin))
        }
    }

    private fun say(text: Int) {
        message.setText(text)
        message.visibility = View.VISIBLE
    }

    /**
     * New file, then the tile, and the old file only goes once the tile is written.
     * Whatever fails, the tile keeps its old logo.
     */
    private fun pick(picture: Bitmap?) {
        // A second press before the screen is gone.
        if (stopped) return
        stopSearch()
        val logos = LogoStore(this)
        val name = picture?.let(logos::save)
        val store = TileStore(this)
        val tiles = TileList.withLogo(store.tiles, intent.getIntExtra(EXTRA_INDEX, 0), tile, name)
        if (tiles != null && (picture == null || name != null) && store.save(tiles)) {
            logos.delete(tile.logo)
        } else {
            logos.delete(name)
            Toast.makeText(this, R.string.logo_not_saved, Toast.LENGTH_LONG).show()
        }
        finish()
    }

    /** An OK meant for the status line must not hit what has just got the focus by itself, nor a key held down. */
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val tooEarly = event.repeatCount > 0 || event.eventTime - focusMovedAt < KEY_GRACE_MS
        if (event.action == KeyEvent.ACTION_DOWN && event.keyCode in OK_KEYS && tooEarly) return true
        return super.dispatchKeyEvent(event)
    }

    companion object {
        private const val TAG = "LogoSearch"
        private const val PAUSE_MS = 2_000L
        private const val KEY_GRACE_MS = 500L
        private val OK_KEYS = setOf(
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER,
            KeyEvent.KEYCODE_NUMPAD_ENTER, KeyEvent.KEYCODE_SPACE,
        )
        private const val EXTRA_INDEX = "index"
        private const val EXTRA_TILE = "tile"
        private const val MAX_ANSWER = 1024 * 1024
        private const val MAX_PICTURE = 2 * 1024 * 1024
        private const val MAX_PIXELS = 500

        /** Carries the whole tile, so that the logo cannot end up on another one. */
        fun intent(context: Context, index: Int, tile: Tile): Intent = Intent(context, LogoActivity::class.java)
            .putExtra(EXTRA_INDEX, index)
            .putExtra(EXTRA_TILE, TileList.toJson(listOf(tile)))
    }
}
