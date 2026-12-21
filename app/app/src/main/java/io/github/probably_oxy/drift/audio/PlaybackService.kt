package io.github.probably_oxy.drift.audio

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.os.Bundle
import android.os.CountDownTimer
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.graphics.createBitmap
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionError
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import io.github.probably_oxy.drift.R
import io.github.probably_oxy.drift.data.SoundLibrary
import io.github.probably_oxy.drift.data.OutputMode
import io.github.probably_oxy.drift.data.Preset
import io.github.probably_oxy.drift.data.PresetLibrary
import io.github.probably_oxy.drift.data.PresetStore
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString

/**
 * The MediaSessionService hosts a [PlaybackEngine] (many layers) fronted by a
 * [MixerPlayer] (one transport for the system). Standard play/pause/stop flow
 * through the MixerPlayer; everything that isn't a standard Player operation —
 * toggling a layer, setting a layer's volume, the sleep timer — goes through
 * custom session commands.
 *
 * The sleep timer lives HERE, in the always-alive service, not in the Activity:
 * it must keep counting with the screen off and the app backgrounded (the whole
 * point of a sleep timer). Its end time is broadcast to the UI once, via the
 * session extras, and the UI counts down by itself; the service only wakes
 * once a minute (for the notification subtitle). At zero the mix fades out
 * gently rather than hard-stopping - or, with the Deep Sleep switch on, glides into the
 * built-in Deep Sleep mix and keeps playing until the user stops it.
 */
class PlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private lateinit var engine: PlaybackEngine
    private lateinit var player: MixerPlayer
    private var sleepTimer: CountDownTimer? = null

    /** When the sleep timer ends, on the [SystemClock.elapsedRealtime] clock;
     *  [TIMER_INACTIVE] when no timer runs. */
    private var timerEndsAt = TIMER_INACTIVE
    private var outputMode = OutputMode.SPEAKER
    private var lastPhones: Boolean? = null

    /** Output lock: while on, headphones coming or going never change the output
     *  mode; only the user's own choice does. Saved with the mode. */
    private var outputLocked = false

    /** Sleep timer end: true = glide into the built-in Deep Sleep mix and keep playing until the
     *  user stops it; false = fade out and stop. Saved. */
    private var sleepToDeep = false
    private val audioManager by lazy { getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    private val deviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) = syncOutputToDevices()
        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) = syncOutputToDevices()
    }

    private val prefs by lazy { getSharedPreferences("drift_settings", Context.MODE_PRIVATE) }

    override fun onCreate() {
        super.onCreate()
        // The service can start without the Activity (e.g. resumed from the
        // notification), so it loads the user's imports itself.
        SoundLibrary.init(this)
        engine = PlaybackEngine(this)
        player = MixerPlayer(engine, logoArtwork())
        // MixerPlayer's init wired engine.onStateChanged to invalidate its own
        // state. Chain a re-publish of the session extras so UI-facing state the
        // engine changes on its own (notably the mute flag auto-resetting when the
        // mix empties) reaches the Activity, not just notification/transport state.
        val notifyPlayer = engine.onStateChanged
        engine.onStateChanged = {
            notifyPlayer?.invoke()
            publishExtras()
        }
        setMediaNotificationProvider(
            androidx.media3.session.DefaultMediaNotificationProvider.Builder(this).build()
                .also { it.setSmallIcon(R.drawable.ic_stat_pulsar) },
        )
        val openApp = android.app.PendingIntent.getActivity(
            this, 0,
            android.content.Intent(this, io.github.probably_oxy.drift.MainActivity::class.java)
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP),
            android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT,
        )
        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(openApp)
            .setCallback(MixerCallback())
            .build()
        // Notification/lock-screen controls: just play/pause (from MixerPlayer)
        // plus this Stop. With no prev/next commands, Stop takes that slot.
        mediaSession?.setCustomLayout(
            listOf(
                CommandButton.Builder(CommandButton.ICON_STOP)
                    .setDisplayName("Stop")
                    .setSessionCommand(SessionCommand(ACTION_STOP_ALL, Bundle.EMPTY))
                    .build(),
            ),
        )

        // Restore the saved output mode (global setting, not part of a preset).
        outputMode = OutputMode.fromName(prefs.getString(PREF_OUTPUT_MODE, null))
        outputLocked = prefs.getBoolean(PREF_OUTPUT_LOCKED, false)
        sleepToDeep = prefs.getBoolean(PREF_SLEEP_TO_DEEP, false)
        AudioFiles.headphones = outputMode == OutputMode.PHONES
        engine.setOutputMode(outputMode)
        publishExtras()
        audioManager.registerAudioDeviceCallback(deviceCallback, Handler(Looper.getMainLooper()))
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        mediaSession

    override fun onDestroy() {
        audioManager.unregisterAudioDeviceCallback(deviceCallback)
        sleepTimer?.cancel()
        sleepTimer = null
        cancelGlide()
        mediaSession?.run {
            player.release() // MixerPlayer.handleRelease() releases the engine
            release()
        }
        mediaSession = null
        // 0.6.25-pulsar: the widget must not keep saying "playing" once the service is gone.
        io.github.probably_oxy.drift.widget.PulsarWidget.onServiceState(applicationContext, false, false, null, null)
        super.onDestroy()
    }

    // ── Sleep timer ──────────────────────────────────────────────────────────

    private fun startSleepTimer(durationMs: Long) {
        sleepTimer?.cancel()
        timerEndsAt = SystemClock.elapsedRealtime() + durationMs
        // Battery (GitHub #12): one tick a minute, only to refresh the
        // notification subtitle. This used to tick (and re-send every extra to
        // every controller) once a second, all night.
        sleepTimer = object : CountDownTimer(durationMs, 60_000) {
            override fun onTick(msUntilFinished: Long) = publishExtras()
            override fun onFinish() {
                sleepTimer = null
                timerEndsAt = TIMER_INACTIVE
                publishExtras()
                onSleepTimerEnd()
            }
        }.start()
    }

    private fun cancelSleepTimer() {
        sleepTimer?.cancel()
        sleepTimer = null
        timerEndsAt = TIMER_INACTIVE
        publishExtras()
    }

    // ── Sleep timer → Deep Sleep ─────────────────────────────────

    /** The timer reached zero: glide into the Deep Sleep mix when that switch is on, else fade out and stop. */
    private fun onSleepTimerEnd() {
        if (sleepToDeep && engine.isPlaying && glideToDeepSleep()) return
        engine.fadeOutAndStop(TIMER_FADE_MS)
    }

    /** One glide in progress: per sound, the volume it starts from and the one it is heading for. */
    private class Glide(val startedAt: Long, val startVol: Map<String, Float>, val goalVol: Map<String, Float>)

    private var glide: Glide? = null
    private val glideHandler = Handler(Looper.getMainLooper())
    private val glideTick = object : Runnable {
        override fun run() {
            val g = glide ?: return
            if (!engine.hasLayers) { // the user stopped the mix meanwhile
                glide = null
                return
            }
            val p = ((SystemClock.elapsedRealtime() - g.startedAt).toFloat() / GLIDE_MS).coerceIn(0f, 1f)
            applyGlide(g, p)
            if (p >= 1f) glide = null else glideHandler.postDelayed(this, GLIDE_TICK_MS)
        }
    }

    /**
     * Move the live mix over to the built-in "Deep Sleep" mix over [GLIDE_MS]: its layers fade in
     * (or change level) while the layers it does not use fade out. New layers are added before
     * old ones leave, so the mix never goes empty on the way. Returns false, touching nothing,
     * when Deep Sleep has no layer with audio.
     */
    private fun glideToDeepSleep(): Boolean {
        val preset = PresetLibrary.builtIn.firstOrNull { it.name == DEEP_SLEEP_PRESET } ?: return false
        val goals = preset.layers.mapNotNull { layer ->
            val sound = SoundLibrary.byId(layer.soundId) ?: return@mapNotNull null
            val source = AudioFiles.sourceFor(sound, layer.variantId) ?: return@mapNotNull null
            Triple(layer, sound, source)
        }
        if (goals.isEmpty()) return false
        // Already playing exactly that mix (a second timer, say): leave it as the user has it.
        if (engine.activeLayerIds() == goals.map { it.first.soundId }.toSet()) return true
        cancelGlide()
        appliedPreset = preset
        val current = engine.activeLayersSnapshot().associate { it.soundId to it.volume }
        val startVol = HashMap<String, Float>()
        val goalVol = HashMap<String, Float>()
        for ((layer, sound, source) in goals) {
            val variantOk = layer.variantId == null || sound.variants.any { it.id == layer.variantId }
            if (engine.isLayerActive(layer.soundId)) {
                if (variantOk) engine.setVariant(layer.soundId, layer.variantId)
                startVol[layer.soundId] = current[layer.soundId] ?: layer.volume
            } else {
                source.volume = 0f // comes up from silence along with the glide
                if (variantOk) source.variantId = layer.variantId
                engine.addLayer(source)
                startVol[layer.soundId] = 0f
            }
            goalVol[layer.soundId] = layer.volume
        }
        engine.activeLayerIds().filter { it !in goalVol }.forEach { engine.removeLayer(it, GLIDE_MS) }
        glide = Glide(SystemClock.elapsedRealtime(), startVol, goalVol)
        glideHandler.postDelayed(glideTick, GLIDE_TICK_MS)
        return true
    }

    /** Put every glide target that is still playing [p] (0..1) of the way from its start to its goal volume. */
    private fun applyGlide(g: Glide, p: Float) {
        val eased = p * p * (3f - 2f * p) // smoothstep: gentle at both ends
        for ((id, goal) in g.goalVol) {
            if (!engine.isLayerActive(id)) continue
            val start = g.startVol[id] ?: goal
            engine.setVolume(id, if (p >= 1f) goal else start + (goal - start) * eased)
        }
    }

    /** End a running glide where it was heading: every volume jumps to its goal. */
    private fun finishGlide() {
        val g = glide ?: return
        glideHandler.removeCallbacks(glideTick)
        glide = null
        applyGlide(g, 1f)
    }

    /** Drop a running glide as it is (the mix is about to be replaced or stopped anyway). */
    private fun cancelGlide() {
        glideHandler.removeCallbacks(glideTick)
        glide = null
    }

    // ── Presets ────────────────────────────────────────────────────────────────

    /** Set the live mix to exactly [preset]'s layers (skipping any without audio). */
    private fun applyPreset(preset: Preset) {
        appliedPreset = preset
        val wanted = preset.layers.associateBy { it.soundId }
        engine.activeLayerIds()
            .filter { it !in wanted }
            .forEach { engine.removeLayer(it) }
        preset.layers.forEach { layer ->
            val sound = SoundLibrary.byId(layer.soundId) ?: return@forEach
            val source = AudioFiles.sourceFor(sound, layer.variantId) ?: return@forEach // SYN: no audio yet
            source.volume = layer.volume
            // A saved preset may predate a variant being renamed/removed; fall
            // back to the sound's default rather than throwing.
            if (layer.variantId == null || sound.variants.any { it.id == layer.variantId }) {
                source.variantId = layer.variantId
            }
            if (engine.isLayerActive(layer.soundId)) {
                engine.setVolume(layer.soundId, layer.volume)
                if (layer.variantId == null || sound.variants.any { it.id == layer.variantId }) {
                    engine.setVariant(layer.soundId, layer.variantId)
                }
            } else {
                engine.addLayer(source)
            }
        }
    }

    /** Broadcast current UI-facing state (timer + output mode + mute + active
     *  layers) to all controllers. */
    private fun publishExtras() {
        mediaSession?.sessionExtras = Bundle().apply {
            putLong(EXTRA_TIMER_ENDS_AT, timerEndsAt)
            putString(EXTRA_OUTPUT_MODE, outputMode.name)
            putBoolean(EXTRA_OUTPUT_LOCKED, outputLocked)
            putBoolean(EXTRA_SLEEP_TO_DEEP, sleepToDeep)
            putBoolean(EXTRA_MUTED, engine.isMuted)
            putString(EXTRA_ACTIVE_LAYERS, PresetStore.DriftJson.encodeToString(engine.activeLayersSnapshot()))
        }
        player.subtitle = notificationSubtitle()
        player.title = notificationTitle()
        // 0.6.25-pulsar: the home-screen widget shows what plays; it only redraws when this changes.
        io.github.probably_oxy.drift.widget.PulsarWidget.onServiceState(
            applicationContext, engine.isPlaying, engine.hasLayers, player.title, player.subtitle,
        )
    }

    /** Preset last applied by name while its exact sounds are still playing. */
    private var appliedPreset: Preset? = null

    /** Active preset's name, else the playing sounds' names ("Rain + Thunder +1"). */
    private fun notificationTitle(): String {
        val ids = engine.activeLayerIds()
        if (ids.isEmpty()) return "Pulsar"
        val match = appliedPreset?.takeIf { p -> p.layers.map { it.soundId }.toSet() == ids }
            ?: io.github.probably_oxy.drift.data.PresetLibrary.builtIn.firstOrNull { p -> p.layers.map { it.soundId }.toSet() == ids }
        if (match != null) return match.name
        val names = ids.map { SoundLibrary.byId(it)?.name ?: it }
        return if (names.size <= 2) names.joinToString(" + ") else names.take(2).joinToString(" + ") + " +" + (names.size - 2)
    }

    /** "3 sounds · muted · timer 42m". Whole minutes, rounded up but ignoring
     *  up to 1s over (a minute tick can land a few ms early or late). */
    private fun notificationSubtitle(): String {
        val n = engine.activeLayerIds().size
        return buildList {
            add(if (n == 1) "1 sound" else "$n sounds")
            if (engine.isMuted) add("muted")
            if (timerEndsAt != TIMER_INACTIVE) {
                val remainingMs = (timerEndsAt - SystemClock.elapsedRealtime()).coerceAtLeast(0)
                add("timer ${(remainingMs + 59_000) / 60_000}m")
            }
        }.joinToString(" · ")
    }

    /** Headphones/BT/USB audio plugged in -> PHONES, otherwise SPEAKER. Runs only when that
     *  state changes, so a manual choice stays until the next plug/unplug. Does nothing
     *  while the output is locked. */
    private fun syncOutputToDevices() {
        if (outputLocked) return
        val phones = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any {
            when (it.type) {
                AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
                AudioDeviceInfo.TYPE_USB_HEADSET, AudioDeviceInfo.TYPE_HEARING_AID -> true
                else -> Build.VERSION.SDK_INT >= 31 && it.type == AudioDeviceInfo.TYPE_BLE_HEADSET
            }
        }
        if (phones == lastPhones) return
        lastPhones = phones
        val target = if (phones) OutputMode.PHONES else OutputMode.SPEAKER
        if (outputMode != target) setOutputMode(target)
    }

    /** Live swap of binaural cards between binaural (PHONES) and isochronic (other modes). */
    private fun swapBinaural() {
        val ids = setOf("binDelta", "binTheta", "binAlpha", "binBeta", "binGamma")
        engine.activeLayersSnapshot().filter { it.soundId in ids }.forEach { l ->
            val sound = SoundLibrary.byId(l.soundId) ?: return@forEach
            val src = AudioFiles.sourceFor(sound) ?: return@forEach
            src.volume = l.volume
            src.variantId = l.variantId
            engine.replaceLayer(src)
        }
    }

    private fun setOutputMode(mode: OutputMode) {
        val wasPhones = AudioFiles.headphones
        AudioFiles.headphones = mode == OutputMode.PHONES
        if (wasPhones != AudioFiles.headphones) swapBinaural()
        outputMode = mode
        prefs.edit { putString(PREF_OUTPUT_MODE, mode.name) }
        engine.setOutputMode(mode)
        publishExtras()
    }

    /** Lock or unlock the output mode. Unlocking hands control back to the devices:
     *  the mode is re-derived from what is plugged in right now. */
    private fun setOutputLock(locked: Boolean) {
        outputLocked = locked
        prefs.edit { putBoolean(PREF_OUTPUT_LOCKED, locked) }
        if (!locked) {
            lastPhones = null // forget the last reading so the sync below really applies
            syncOutputToDevices()
        }
        publishExtras()
    }

    /** Turn the sleep timer's hand-over to the Deep Sleep mix on or off. Saved; read when the timer ends. */
    private fun updateSleepToDeep(on: Boolean) {
        sleepToDeep = on
        prefs.edit { putBoolean(PREF_SLEEP_TO_DEEP, on) }
        publishExtras()
    }

    /** Grants and handles Drift's custom session commands. */
    private inner class MixerCallback : MediaSession.Callback {

        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
        ): MediaSession.ConnectionResult {
            val sessionCommands =
                MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon()
                    .add(SessionCommand(ACTION_TOGGLE_LAYER, Bundle.EMPTY))
                    .add(SessionCommand(ACTION_SET_VOLUME, Bundle.EMPTY))
                    .add(SessionCommand(ACTION_SET_TIMER, Bundle.EMPTY))
                    .add(SessionCommand(ACTION_CANCEL_TIMER, Bundle.EMPTY))
                    .add(SessionCommand(ACTION_APPLY_PRESET, Bundle.EMPTY))
                    .add(SessionCommand(ACTION_SET_OUTPUT_MODE, Bundle.EMPTY))
                    .add(SessionCommand(ACTION_SET_OUTPUT_LOCK, Bundle.EMPTY))
                    .add(SessionCommand(ACTION_SET_SLEEP_TO_DEEP, Bundle.EMPTY))
                    .add(SessionCommand(ACTION_SET_MUTE, Bundle.EMPTY))
                    .add(SessionCommand(ACTION_SET_VARIANT, Bundle.EMPTY))
                    .add(SessionCommand(ACTION_SET_TRIM, Bundle.EMPTY))
                    .add(SessionCommand(ACTION_STOP_ALL, Bundle.EMPTY))
                    .build()
            return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(sessionCommands)
                .build()
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle,
        ): ListenableFuture<SessionResult> {
            // A manual change of the mix ends a running glide first: the volumes jump to where the glide
            // was heading and the user's own change lands on top of that. A new preset or a stop just drops it.
            when (customCommand.customAction) {
                ACTION_TOGGLE_LAYER, ACTION_SET_VOLUME, ACTION_SET_VARIANT -> finishGlide()
                ACTION_APPLY_PRESET, ACTION_STOP_ALL -> cancelGlide()
            }
            when (customCommand.customAction) {
                ACTION_TOGGLE_LAYER -> {
                    val id = args.getString(KEY_SOUND_ID)
                    val source = id?.let { SoundLibrary.byId(it) }
                        ?.let { AudioFiles.sourceFor(it, args.getString(KEY_VARIANT_ID)) }
                    if (source != null) {
                        if (args.containsKey(KEY_VOLUME)) {
                            source.volume = args.getFloat(KEY_VOLUME)
                        }
                        val variantId = args.getString(KEY_VARIANT_ID)
                        if (variantId == null || source.variants.any { it.id == variantId }) {
                            source.variantId = variantId
                        }
                        engine.toggleLayer(source)
                        return success()
                    }
                }
                ACTION_SET_VOLUME -> {
                    val id = args.getString(KEY_SOUND_ID)
                    if (id != null && args.containsKey(KEY_VOLUME)) {
                        engine.setVolume(id, args.getFloat(KEY_VOLUME))
                        return success()
                    }
                }
                ACTION_SET_VARIANT -> {
                    val id = args.getString(KEY_SOUND_ID)
                    val variantId = args.getString(KEY_VARIANT_ID)
                    val sound = id?.let(SoundLibrary::byId)
                    if (sound != null &&
                        (variantId == null || sound.variants.any { it.id == variantId })
                    ) {
                        engine.setVariant(id, args.getString(KEY_VARIANT_ID))
                        return success()
                    }
                }
                ACTION_SET_TRIM -> {
                    val id = args.getString(KEY_SOUND_ID)
                    if (id != null && args.containsKey(KEY_GAIN)) {
                        engine.setGainTrim(id, args.getFloat(KEY_GAIN))
                        return success()
                    }
                }
                ACTION_SET_TIMER -> {
                    val ms = args.getLong(KEY_TIMER_MS, 0L)
                    if (ms > 0L) {
                        startSleepTimer(ms)
                        return success()
                    }
                }
                ACTION_CANCEL_TIMER -> {
                    cancelSleepTimer()
                    return success()
                }
                ACTION_APPLY_PRESET -> {
                    val json = args.getString(KEY_PRESET_JSON)
                    val preset = json?.let {
                        runCatching { PresetStore.DriftJson.decodeFromString<Preset>(it) }.getOrNull()
                    }
                    if (preset != null) {
                        applyPreset(preset)
                        return success()
                    }
                }
                ACTION_SET_OUTPUT_MODE -> {
                    setOutputMode(OutputMode.fromName(args.getString(KEY_OUTPUT_MODE)))
                    return success()
                }
                ACTION_SET_OUTPUT_LOCK -> {
                    setOutputLock(args.getBoolean(KEY_OUTPUT_LOCKED))
                    return success()
                }
                ACTION_SET_SLEEP_TO_DEEP -> {
                    updateSleepToDeep(args.getBoolean(KEY_SLEEP_TO_DEEP))
                    return success()
                }
                ACTION_STOP_ALL -> {
                    // Same path as the in-app STOP (MixerPlayer.handleStop).
                    player.stop()
                    return success()
                }
                ACTION_SET_MUTE -> {
                    // engine.setMuted fires onStateChanged → publishExtras, so the
                    // new mute flag reaches the UI without an explicit publish here.
                    engine.setMuted(args.getBoolean(KEY_MUTED))
                    return success()
                }
            }
            return Futures.immediateFuture(SessionResult(SessionError.ERROR_NOT_SUPPORTED))
        }

        private fun success() =
            Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
    }

    /** The launcher icon (logo on its dark background) as PNG bytes, for the
     *  notification artwork. Null if the drawable can't be loaded. */
    private fun logoArtwork(): ByteArray? {
        val logo = ContextCompat.getDrawable(this, R.drawable.ic_fg_6b) ?: return null
        val size = ARTWORK_SIZE_PX
        val bitmap = createBitmap(size, size)
        Canvas(bitmap).apply {
            drawColor(Color.rgb(0x05, 0x09, 0x0D)) // ic_bg_cyan (icon 6B)
            logo.setBounds(0, 0, size, size)
            logo.draw(this)
        }
        return java.io.ByteArrayOutputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
            it.toByteArray()
        }
    }

    companion object {
        private const val ARTWORK_SIZE_PX = 432 // the logo PNG's native size
        const val ACTION_TOGGLE_LAYER = "io.github.probably_oxy.drift.TOGGLE_LAYER"
        const val ACTION_SET_VOLUME = "io.github.probably_oxy.drift.SET_VOLUME"
        const val ACTION_SET_TIMER = "io.github.probably_oxy.drift.SET_TIMER"
        const val ACTION_CANCEL_TIMER = "io.github.probably_oxy.drift.CANCEL_TIMER"
        const val ACTION_APPLY_PRESET = "io.github.probably_oxy.drift.APPLY_PRESET"
        const val ACTION_SET_OUTPUT_MODE = "io.github.probably_oxy.drift.SET_OUTPUT_MODE"
        const val ACTION_SET_OUTPUT_LOCK = "io.github.probably_oxy.drift.SET_OUTPUT_LOCK"
        const val ACTION_SET_SLEEP_TO_DEEP = "io.github.probably_oxy.drift.SET_SLEEP_TO_DEEP"
        const val ACTION_SET_MUTE = "io.github.probably_oxy.drift.SET_MUTE"
        const val ACTION_SET_VARIANT = "io.github.probably_oxy.drift.SET_VARIANT"
        const val ACTION_SET_TRIM = "io.github.probably_oxy.drift.SET_TRIM"
        const val ACTION_STOP_ALL = "io.github.probably_oxy.drift.STOP_ALL"
        const val KEY_SOUND_ID = "soundId"
        const val KEY_GAIN = "gain"
        const val KEY_VOLUME = "volume"
        const val KEY_VARIANT_ID = "variantId"
        const val KEY_TIMER_MS = "timerMs"
        const val KEY_PRESET_JSON = "presetJson"
        const val KEY_OUTPUT_MODE = "outputMode"
        const val KEY_OUTPUT_LOCKED = "outputLocked"
        const val KEY_SLEEP_TO_DEEP = "sleepToDeep"
        const val KEY_MUTED = "muted"

        /** Session-extras keys the UI reads. The timer's end is an
         *  [SystemClock.elapsedRealtime] time; [TIMER_INACTIVE] = timer off. */
        const val EXTRA_TIMER_ENDS_AT = "timerEndsAt"
        const val EXTRA_OUTPUT_MODE = "outputMode"
        const val EXTRA_OUTPUT_LOCKED = "outputLocked"
        const val EXTRA_SLEEP_TO_DEEP = "sleepToDeep"
        const val EXTRA_MUTED = "muted"
        const val EXTRA_ACTIVE_LAYERS = "activeLayers"
        const val TIMER_INACTIVE = -1L

        private const val TIMER_FADE_MS = 4000L

        /** The glide into Deep Sleep: its length, how often volumes are stepped, and the built-in mix it aims for. */
        private const val GLIDE_MS = 15_000L
        private const val GLIDE_TICK_MS = 500L
        private const val DEEP_SLEEP_PRESET = "Deep Sleep"
        private const val PREF_OUTPUT_MODE = "outputMode"
        private const val PREF_OUTPUT_LOCKED = "outputLocked"
        private const val PREF_SLEEP_TO_DEEP = "sleepToDeep"
    }
}
