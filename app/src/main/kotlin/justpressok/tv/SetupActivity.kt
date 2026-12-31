package justpressok.tv

import android.app.Activity
import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast

/** For the helper, not for the viewer: choose, name and sort the tiles. */
class SetupActivity : Activity() {
    private lateinit var store: TileStore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = TileStore(this)
        setContentView(R.layout.setup)
        findViewById<View>(R.id.add).setOnClickListener { chooseKind() }
        findViewById<View>(R.id.look).setOnClickListener { switchLook() }
        findViewById<View>(R.id.background).setOnClickListener { switchBackground() }
        findViewById<View>(R.id.device_settings).setOnClickListener { openDeviceSettings() }
        findViewById<View>(R.id.amazon_home).setOnClickListener { openAmazonHome() }
        findViewById<View>(R.id.done).setOnClickListener { finish() }
        showTiles()
        showLook()
        showBackground()
        findViewById<View>(R.id.add).requestFocus()
    }

    /** Returns false if the tiles could not be written and the old ones stay. */
    private fun save(tiles: List<Tile>, focus: Int? = null): Boolean {
        val saved = store.save(tiles)
        showTiles()
        val list = findViewById<LinearLayout>(R.id.tiles)
        (focus?.let(list::getChildAt) ?: findViewById(R.id.add)).requestFocus()
        return saved
    }

    private fun switchLook() {
        store.look = store.look.next()
        showLook()
    }

    private fun showLook() {
        val name = when (store.look) {
            Look.CLASSIC -> R.string.look_classic
            Look.MODERN -> R.string.look_modern
        }
        findViewById<Button>(R.id.look).text = getString(R.string.look, getString(name))
    }

    private fun switchBackground() {
        store.background = store.background.next()
        showBackground()
    }

    private fun showBackground() {
        val name = when (store.background) {
            Background.PLAIN -> R.string.background_plain
            Background.GIGANTES -> R.string.background_gigantes
            Background.RAMBLA -> R.string.background_rambla
            Background.CLIFFS -> R.string.background_cliffs
            Background.ANAGA -> R.string.background_anaga
        }
        findViewById<Button>(R.id.background).text = getString(R.string.background, getString(name))
    }

    private fun showTiles() {
        val list = findViewById<LinearLayout>(R.id.tiles)
        list.removeAllViews()
        store.tiles.forEachIndexed { index, tile ->
            val button = layoutInflater.inflate(R.layout.setup_tile, list, false) as Button
            button.text = getString(R.string.numbered_tile, index + 1, tile.title)
            button.setOnClickListener { edit(index) }
            list.addView(button)
        }
    }

    private fun edit(index: Int) {
        val tiles = store.tiles
        val tile = tiles[index]
        // Apps bring their own icon.
        val logo = if (tile.kind == TileKind.APP) null else R.string.logo
        val channel = if (StartChannel.supports(tile)) R.string.start_channel else null
        val actions = listOfNotNull(R.string.rename, logo, channel, R.string.move_forward, R.string.move_back, R.string.remove)
        choose(tile.title, actions.map(::getString)) { action ->
            when (actions[action]) {
                R.string.rename -> ask(R.string.name, tile.title) { save(TileList.rename(tiles, index, it), index) }
                R.string.logo -> startActivity(LogoActivity.intent(this, index, tile))
                R.string.start_channel -> askChannel(index, tile.channel.orEmpty())
                R.string.move_forward -> save(TileList.move(tiles, index, -1), maxOf(index - 1, 0))
                R.string.move_back -> save(TileList.move(tiles, index, 1), minOf(index + 1, tiles.lastIndex))
                R.string.remove -> if (save(TileList.remove(tiles, index))) LogoStore(this).delete(tile.logo)
            }
        }
    }

    private fun chooseKind() {
        if (store.tiles.size >= TileList.MAX) {
            toast(getString(R.string.tiles_full, TileList.MAX))
            return
        }
        choose(
            getString(R.string.add_tile),
            listOf(R.string.installed_app, R.string.live_stream, R.string.web_page).map(::getString),
        ) { kind ->
            when (kind) {
                0 -> chooseApp()
                1 -> askAddress(TileKind.HLS, "")
                2 -> askAddress(TileKind.WEB, "")
            }
        }
    }

    private fun chooseApp() {
        val apps = Apps.installed(this)
        choose(getString(R.string.installed_app), apps.map { it.label }) {
            add(Tile(apps[it].label, TileKind.APP, apps[it].packageName))
        }
    }

    private fun askAddress(kind: TileKind, previous: String) {
        val page = kind == TileKind.WEB
        val hint = if (page) R.string.page_address_hint else R.string.address_hint
        ask(hint, previous, InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI) { input ->
            val url = if (page) StreamAddress.normalizePage(input) else StreamAddress.normalize(input)
            if (url == null) {
                toast(getString(if (page) R.string.page_address_invalid else R.string.address_invalid))
                askAddress(kind, input)
            } else {
                val fallback = getString(if (page) R.string.web_page else R.string.live_stream)
                ask(R.string.name, "") { name ->
                    add(Tile(name.trim().ifEmpty { fallback }, kind, url))
                }
            }
        }
    }

    /** An empty number opens the app as usual. */
    private fun askChannel(index: Int, previous: String) {
        ask(R.string.start_channel_hint, previous, InputType.TYPE_CLASS_NUMBER) { input ->
            val channel = StartChannel.parse(input)
            if (channel == null && input.isNotBlank()) {
                toast(getString(R.string.start_channel_invalid))
                askChannel(index, input)
            } else {
                save(TileList.withChannel(store.tiles, index, channel), index)
            }
        }
    }

    private fun add(tile: Tile) = save(TileList.add(store.tiles, tile))

    private fun openDeviceSettings() = try {
        HomeButtonService.pause(HomeButtonService.PAUSE_FOR_SETTINGS_MS)
        startActivity(Intent(Settings.ACTION_SETTINGS))
    } catch (_: ActivityNotFoundException) {
        toast(getString(R.string.settings_unavailable))
    }

    private fun openAmazonHome() = try {
        HomeButtonService.pause(HomeButtonService.PAUSE_FOR_AMAZON_HOME_MS)
        startActivity(
            Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME)
                .setPackage(HomeButtonService.AMAZON_LAUNCHER)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    } catch (_: ActivityNotFoundException) {
        HomeButtonService.resume()
        toast(getString(R.string.amazon_home_unavailable))
    }

    private fun choose(title: String, items: List<String>, onChosen: (Int) -> Unit) {
        AlertDialog.Builder(this)
            .setTitle(title)
            .setItems(items.toTypedArray()) { _, which -> onChosen(which) }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun ask(title: Int, value: String, type: Int = InputType.TYPE_CLASS_TEXT, onEntered: (String) -> Unit) {
        val field = EditText(this).apply {
            inputType = type
            setText(value)
            setSelection(value.length)
            contentDescription = getString(title)
            // Down would otherwise reach Cancel first and lose the text.
            nextFocusDownId = android.R.id.button1
        }
        AlertDialog.Builder(this)
            .setTitle(title)
            .setView(field)
            .setPositiveButton(R.string.ok) { _, _ -> onEntered(field.text.toString()) }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_LONG).show()
}
