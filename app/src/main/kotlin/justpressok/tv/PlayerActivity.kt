package justpressok.tv

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView

/** Plays a live stream full screen and keeps trying until the picture is back. */
class PlayerActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private val retry = Runnable { load() }
    private val slow = Runnable { sayProblem() }
    private val stuck = Runnable { retryLater() }
    private var player: ExoPlayer? = null
    private var attempt = 0
    private lateinit var message: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContentView(R.layout.player)
        message = findViewById(R.id.message)
    }

    @OptIn(UnstableApi::class)
    override fun onStart() {
        super.onStart()
        attempt = 0
        val audio = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()
        // By default, a playlist could also point to files on the device or to the data of other apps.
        val network = DefaultMediaSourceFactory(DefaultHttpDataSource.Factory())
        player = ExoPlayer.Builder(this, network).setAudioAttributes(audio, true).build().also {
            findViewById<PlayerView>(R.id.player).player = it
            it.addListener(listener)
            it.playWhenReady = true
        }
        say(R.string.please_wait)
        load()
    }

    override fun onStop() {
        handler.removeCallbacksAndMessages(null)
        findViewById<PlayerView>(R.id.player).player = null
        player?.release()
        player = null
        super.onStop()
    }

    /** Always starts from the original address, because redirects can carry expiring tokens. */
    private fun load() {
        val item = MediaItem.Builder()
            .setUri(intent.data)
            .setMimeType(MimeTypes.APPLICATION_M3U8)
            .build()
        player?.run {
            setMediaItem(item)
            prepare()
        }
        watchForStall()
    }

    /**
     * A dead connection can take the player a minute to notice. Until then the picture just freezes,
     * so tell the viewer early and reconnect without waiting for an error.
     */
    private fun watchForStall() {
        handler.removeCallbacksAndMessages(null)
        handler.postDelayed(slow, SLOW_MILLIS)
        handler.postDelayed(stuck, STUCK_MILLIS)
    }

    private val listener = object : Player.Listener {
        override fun onPlaybackStateChanged(state: Int) {
            when (state) {
                Player.STATE_BUFFERING -> watchForStall()
                Player.STATE_READY -> {
                    handler.removeCallbacksAndMessages(null)
                    attempt = 0
                    message.visibility = View.GONE
                }
                // A live stream has no end, so the broadcaster interrupted it.
                Player.STATE_ENDED -> retryLater()
                else -> Unit
            }
        }

        override fun onPlayerError(error: PlaybackException) = retryLater()
    }

    private fun retryLater() {
        sayProblem()
        handler.removeCallbacksAndMessages(null)
        handler.postDelayed(retry, RetryDelay.millis(attempt++))
    }

    private fun sayProblem() {
        val online = getSystemService(ConnectivityManager::class.java).activeNetwork != null
        say(if (online) R.string.stream_problem else R.string.no_internet)
    }

    private fun say(text: Int) {
        message.setText(text)
        message.visibility = View.VISIBLE
    }

    companion object {
        private const val SLOW_MILLIS = 8_000L
        private const val STUCK_MILLIS = 25_000L

        fun intent(context: Context, url: String): Intent =
            Intent(context, PlayerActivity::class.java).setData(android.net.Uri.parse(url))
    }
}
