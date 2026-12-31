package justpressok.tv

import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.window.OnBackInvokedDispatcher

/** The only screen the viewer needs: a few big tiles. */
class HomeActivity : Activity() {
    private val setupKeys = KeySequence(
        listOf(
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_UP,
            KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_DOWN,
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT,
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT,
        ),
    )
    private lateinit var store: TileStore
    private var shown: Pair<Look, List<Tile>>? = null
    private var shownBackground = Background.PLAIN

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = TileStore(this)
        setContentView(R.layout.home)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            onBackInvokedDispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT) {}
        }
        if (savedInstanceState == null && store.tiles.isEmpty()) openSetup()
    }

    override fun onStart() {
        super.onStart()
        shownSinceStart = true
        HomeButtonService.resume()
        val now = store.look to store.tiles
        // Only rebuild on changes, so that the focus stays on the tile last used.
        if (now != shown) show(now.first, now.second)
        // Without tiles only the hint is left, and no photo gives it the contrast it needs.
        showBackground(if (now.second.isEmpty()) Background.PLAIN else store.background)
    }

    /** The photo lies behind either look. PLAIN hides it, so the look's own background shows. */
    private fun showBackground(background: Background) {
        if (background == shownBackground) return
        shownBackground = background
        val resource = when (background) {
            Background.PLAIN -> 0
            Background.GIGANTES -> R.drawable.photo_gigantes
            Background.RAMBLA -> R.drawable.photo_rambla
            Background.CLIFFS -> R.drawable.photo_cliffs
            Background.ANAGA -> R.drawable.photo_anaga
        }
        val visibility = if (resource == 0) View.GONE else View.VISIBLE
        findViewById<ImageView>(R.id.photo).apply {
            // Each photo takes about 8 MB: let go of the old one before the next is decoded.
            setImageDrawable(null)
            if (resource != 0) setImageResource(resource)
            this.visibility = visibility
        }
        findViewById<View>(R.id.shade).visibility = visibility
    }

    private fun show(look: Look, tiles: List<Tile>) {
        shown = look to tiles
        val modern = look == Look.MODERN
        window.setBackgroundDrawableResource(if (modern) R.drawable.background_modern else R.color.background)
        findViewById<View>(R.id.empty).visibility = if (tiles.isEmpty()) View.VISIBLE else View.GONE
        val grid = findViewById<LinearLayout>(R.id.grid)
        grid.removeAllViews()
        grid.gravity = if (modern) Gravity.CENTER else Gravity.TOP or Gravity.START
        if (modern) addModernTiles(grid, tiles) else addClassicTiles(grid, tiles)
        grid.requestFocus()
    }

    private fun addClassicTiles(grid: LinearLayout, tiles: List<Tile>) {
        val columns = TileList.columnsFor(tiles.size)
        tiles.chunked(columns).forEach { rowTiles ->
            val row = LinearLayout(this).apply { clipChildren = false }
            grid.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
            rowTiles.forEach { row.addView(tileView(it, row, columns)) }
            // Keeps the tiles of an incomplete last row as wide as the others.
            repeat(columns - rowTiles.size) {
                val spacer = layoutInflater.inflate(R.layout.tile, row, false)
                spacer.visibility = View.INVISIBLE
                row.addView(spacer)
            }
        }
    }

    /**
     * All tiles share one parent, so that the raised tile is drawn above those in both rows.
     * An incomplete last row starts at the left edge of the block.
     */
    private fun addModernTiles(grid: LinearLayout, tiles: List<Tile>) {
        val block = GridLayout(this).apply {
            columnCount = TileList.columnsFor(tiles.size)
            clipChildren = false
            clipToPadding = false
        }
        grid.addView(block, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        tiles.forEachIndexed { position, tile -> block.addView(modernTileView(tile, block, position)) }
    }

    private fun modernTileView(tile: Tile, block: ViewGroup, position: Int): View {
        val view = layoutInflater.inflate(R.layout.tile_modern, block, false)
        view.background = GradientDrawable().apply {
            setColor(TileColors.at(position))
            // Belongs to the radius in tile_modern_outline.xml, change both together.
            cornerRadius = dp(12)
        }
        view.clipToOutline = true
        view.contentDescription = tile.title
        val banner = if (tile.kind == TileKind.APP) Apps.banner(this, tile.target) else null
        if (banner != null) {
            view.findViewById<ImageView>(R.id.banner).apply {
                setImageDrawable(banner)
                visibility = View.VISIBLE
            }
            view.findViewById<View>(R.id.label).visibility = View.GONE
        } else {
            val title = view.findViewById<TextView>(R.id.title)
            title.text = tile.title
            if (showLogo(view, tile)) {
                title.maxLines = 1
                title.textSize = 20f
            }
            val icon = if (tile.kind == TileKind.APP) Apps.icon(this, tile.target) else null
            if (icon != null) {
                view.findViewById<ImageView>(R.id.icon).apply {
                    setImageDrawable(icon)
                    visibility = View.VISIBLE
                }
            }
        }
        view.setOnClickListener { open(tile) }
        view.setOnFocusChangeListener { v, focused ->
            val scale = if (focused) 1.07f else 1f
            val raise = if (focused) dp(16) else 0f
            v.animate().scaleX(scale).scaleY(scale).translationZ(raise).setDuration(150).start()
        }
        return view
    }

    /** Returns false if the tile has no logo or its file cannot be read: it then looks as without one. */
    private fun showLogo(view: View, tile: Tile): Boolean {
        val logo = LogoStore(this).load(tile.logo) ?: return false
        view.findViewById<ImageView>(R.id.logo).apply {
            setImageBitmap(logo)
            visibility = View.VISIBLE
        }
        return true
    }

    private fun dp(value: Int) = value * resources.displayMetrics.density

    private fun tileView(tile: Tile, row: ViewGroup, columns: Int): View {
        val view = layoutInflater.inflate(R.layout.tile, row, false)
        view.findViewById<TextView>(R.id.title).apply {
            text = tile.title
            setTextSize(TypedValue.COMPLEX_UNIT_SP, if (columns < 3) 40f else 32f)
        }
        val icon = if (tile.kind == TileKind.APP) Apps.icon(this, tile.target) else getDrawable(R.drawable.ic_live)
        view.findViewById<ImageView>(R.id.icon).apply {
            setImageDrawable(icon)
            visibility = if (icon == null || showLogo(view, tile)) View.GONE else View.VISIBLE
        }
        view.setOnClickListener { open(tile) }
        view.setOnFocusChangeListener { v, focused ->
            val scale = if (focused) 1.04f else 1f
            v.animate().scaleX(scale).scaleY(scale).setDuration(120).start()
        }
        return view
    }

    private fun open(tile: Tile) {
        val intent = when (tile.kind) {
            TileKind.APP -> StartChannel.intent(this, tile) ?: Apps.launchIntent(this, tile.target)
            TileKind.HLS -> PlayerActivity.intent(this, tile.target)
            TileKind.WEB -> WebActivity.intent(this, tile.target)
        }
        if (intent == null || !start(intent)) {
            val dialog = AlertDialog.Builder(this)
                .setMessage(getString(R.string.tile_unavailable, tile.title))
                .setPositiveButton(R.string.ok, null)
                .show()
            // The default sizes are too small to read from the sofa.
            dialog.findViewById<TextView>(android.R.id.message)?.textSize = 30f
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).textSize = 30f
        }
    }

    /** False if the app is gone or does not let others start it. A crash here would also end the Home button service. */
    private fun start(intent: Intent): Boolean = try {
        startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }

    private fun openSetup() = startActivity(Intent(this, SetupActivity::class.java))

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val pressed = event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0
        if (pressed && setupKeys.onKey(event.keyCode)) {
            openSetup()
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    /** There is nothing behind the home screen, so Back must not leave it. */
    @Deprecated("Used up to Android 12, see onCreate for newer versions")
    @SuppressLint("GestureBackNavigation", "MissingSuperCall")
    override fun onBackPressed() = Unit

    companion object {
        /** Since this process started. HomeButtonService keeps the process alive. */
        var shownSinceStart = false
            private set
    }
}
