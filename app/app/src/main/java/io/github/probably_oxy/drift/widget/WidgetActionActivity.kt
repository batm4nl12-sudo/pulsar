package io.github.probably_oxy.drift.widget

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import io.github.probably_oxy.drift.MainActivity
import io.github.probably_oxy.drift.audio.PlaybackService
import io.github.probably_oxy.drift.data.PresetStore
import kotlinx.serialization.encodeToString

/**
 * Pulsar widget (0.6.25-pulsar): what a tap on one of the widget's buttons does.
 *
 * A home-screen widget cannot call the playback service directly: an app that is in the
 * background may not start a foreground service on Android 12+, and a widget tap is the one
 * moment the app has a window to stand on. So each button opens this activity, which has no
 * window of its own (see Theme.Pulsar.Trampoline), connects to the playback service the way
 * the app does, sends one command, and closes again. The mix keeps playing in the service.
 */
class WidgetActionActivity : Activity() {

    private val handler = Handler(Looper.getMainLooper())
    private var future: ListenableFuture<MediaController>? = null
    private var action: String? = null
    private var acted = false
    private var closed = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val requested = intent?.action
        if (requested == null) {
            finish()
            return
        }
        action = requested
        // Never hang about: if the service does not answer, fall back to showing the app.
        handler.postDelayed({ giveUp() }, CONNECT_TIMEOUT_MS)
        connect(requested, intent?.getStringExtra(EXTRA_MIX))
    }

    private fun connect(requested: String, mix: String?) {
        val token = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        val connecting = MediaController.Builder(this, token).buildAsync()
        future = connecting
        connecting.addListener(
            {
                val controller: MediaController? =
                    try {
                        connecting.get()
                    } catch (e: Exception) {
                        Log.w(TAG, "could not reach the playback service", e)
                        null
                    }
                if (controller == null) giveUp() else perform(controller, requested, mix)
            },
            MoreExecutors.directExecutor(),
        )
    }

    private fun perform(c: MediaController, requested: String, mix: String?) {
        acted = true
        when (requested) {
            ACTION_PAUSE -> {
                if (c.isPlaying) c.pause()
                // The widget said "playing" but nothing is loaded any more: let it catch up.
                if (c.playbackState == Player.STATE_IDLE) PulsarWidget.onServiceState(this, false, false, null, null)
                closeSoon(SHORT_MS)
            }
            ACTION_STOP -> {
                c.stop()
                closeSoon(SHORT_MS)
            }
            ACTION_RESUME -> {
                if (c.playbackState != Player.STATE_IDLE) {
                    c.play() // a paused mix carries on
                    closeSoon(HOLD_MS)
                } else {
                    startMix(c, mix) // nothing loaded: start the mix the widget named
                }
            }
            ACTION_MIX -> startMix(c, mix)
            else -> closeSoon(0L)
        }
    }

    /** Apply a mix exactly as a tap on its chip in the app does, then make sure it is playing. */
    private fun startMix(c: MediaController, name: String?) {
        val preset = if (name == null) null else WidgetMixes.find(this, name)
        if (preset == null) {
            openApp()
            closeSoon(0L)
            return
        }
        val args = Bundle().apply {
            putString(PlaybackService.KEY_PRESET_JSON, PresetStore.DriftJson.encodeToString(preset))
        }
        val sent = c.sendCustomCommand(SessionCommand(PlaybackService.ACTION_APPLY_PRESET, Bundle.EMPTY), args)
        sent.addListener(
            {
                // A paused mix that shares sounds with the new one would stay paused otherwise.
                c.play()
                closeSoon(HOLD_MS)
            },
            MoreExecutors.directExecutor(),
        )
    }

    /** The service could not be reached in time. */
    private fun giveUp() {
        if (acted || closed) return
        if (action == ACTION_RESUME || action == ACTION_MIX) openApp()
        closeNow()
    }

    private fun openApp() {
        try {
            startActivity(
                Intent(this, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            )
        } catch (e: Exception) {
            Log.w(TAG, "could not open the app", e)
        }
    }

    /**
     * Close after a short hold. After a command the service may still need a moment to move
     * itself to the foreground, and that must happen while this window is still the one on screen.
     */
    private fun closeSoon(delayMs: Long) {
        handler.postDelayed({ closeNow() }, delayMs)
    }

    private fun closeNow() {
        if (closed) return
        closed = true
        handler.removeCallbacksAndMessages(null)
        future?.let { MediaController.releaseFuture(it) }
        future = null
        finish()
    }

    override fun onDestroy() {
        closed = true
        handler.removeCallbacksAndMessages(null)
        future?.let { MediaController.releaseFuture(it) }
        future = null
        super.onDestroy()
    }

    companion object {
        const val ACTION_PAUSE = "io.github.probably_oxy.drift.widget.PAUSE"
        const val ACTION_RESUME = "io.github.probably_oxy.drift.widget.RESUME"
        const val ACTION_STOP = "io.github.probably_oxy.drift.widget.STOP"
        const val ACTION_MIX = "io.github.probably_oxy.drift.widget.MIX"
        const val EXTRA_MIX = "mix"

        private const val TAG = "PulsarWidget"
        private const val CONNECT_TIMEOUT_MS = 5_000L
        private const val HOLD_MS = 700L
        private const val SHORT_MS = 200L
    }
}
