package io.github.probably_oxy.drift.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Paint
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import io.github.probably_oxy.drift.MainActivity
import io.github.probably_oxy.drift.R
import io.github.probably_oxy.drift.data.SettingsStore
import io.github.probably_oxy.drift.ui.theme.ThemePreset

/**
 * Pulsar widget (0.6.25-pulsar): the home-screen widget. One widget, resizable: a player strip
 * (mix name, play/pause, stop) with mix buttons under it: one small row of up to six on a widget one
 * cell tall (its own compact layout, 0.6.26-pulsar), two rows of three when it is taller. It is drawn with
 * RemoteViews and takes its colours from the theme picked in the app.
 *
 * The playback service reports its state through [onServiceState]; the widget's buttons start
 * [WidgetActionActivity], which talks to the service the same way the app does.
 */
object PulsarWidget {
    private const val TAG = "PulsarWidget"

    /** The service's last report. Only this process's own service can set it, so a widget drawn
     *  in a fresh process (after a reboot or an app update) shows "stopped", never a stale "playing". */
    private var state = WidgetPlayState()
    private var lastKey: String? = null

    private val MIX = intArrayOf(R.id.w_mix1, R.id.w_mix2, R.id.w_mix3, R.id.w_mix4, R.id.w_mix5, R.id.w_mix6)
    private val MIX_FILL = intArrayOf(
        R.id.w_mix1_fill, R.id.w_mix2_fill, R.id.w_mix3_fill, R.id.w_mix4_fill, R.id.w_mix5_fill, R.id.w_mix6_fill,
    )
    private val MIX_LINE = intArrayOf(
        R.id.w_mix1_line, R.id.w_mix2_line, R.id.w_mix3_line, R.id.w_mix4_line, R.id.w_mix5_line, R.id.w_mix6_line,
    )
    private val MIX_TEXT = intArrayOf(
        R.id.w_mix1_text, R.id.w_mix2_text, R.id.w_mix3_text, R.id.w_mix4_text, R.id.w_mix5_text, R.id.w_mix6_text,
    )
    private val ROWS = intArrayOf(R.id.w_row1, R.id.w_row2)

    // Request slots that keep each button's PendingIntent apart (mix buttons use 0..5).
    private const val SLOT_PLAY = 10
    private const val SLOT_STOP = 11

    /**
     * Called by the playback service every time its state may have changed (that is often: every
     * volume drag). Only a real change of what the widget shows gets as far as a redraw.
     */
    fun onServiceState(context: Context, playing: Boolean, hasLayers: Boolean, title: String?, subtitle: String?) {
        try {
            val key = "$playing|$hasLayers|$title|$subtitle"
            if (key == lastKey) return
            lastKey = key
            state = WidgetPlayState(playing, hasLayers, title, subtitle)
            val app = context.applicationContext
            if (hasLayers && title != null && title.isNotBlank()) WidgetStore.saveLastTitle(app, title)
            refresh(app)
        } catch (e: Exception) {
            Log.w(TAG, "state update failed", e)
        }
    }

    /** Redraw every widget of this app that is on a home screen. Never throws. */
    fun refresh(context: Context) {
        try {
            val app = context.applicationContext
            val manager = AppWidgetManager.getInstance(app)
            val ids = manager.getAppWidgetIds(ComponentName(app, PulsarWidgetProvider::class.java))
            if (ids.isNotEmpty()) update(app, manager, ids)
        } catch (e: Exception) {
            Log.w(TAG, "refresh failed", e)
        }
    }

    /** Draw the given widgets (called by the provider and by [refresh]). Never throws (0.6.27-pulsar). */
    fun update(context: Context, manager: AppWidgetManager, ids: IntArray) {
        if (ids.isEmpty()) return
        val app = context.applicationContext
        var failure: Exception? = null
        try {
            val palette = widgetPalette(chosenTheme(app).colors)
            val available = WidgetMixes.all(app).map { it.name }.toSet()
            val lastTitle = WidgetStore.lastTitle(app)
            for (id in ids) {
                try {
                    val views = build(app, id, manager.getAppWidgetOptions(id), palette, state, available, lastTitle)
                    manager.updateAppWidget(id, views)
                } catch (e: Exception) {
                    Log.w(TAG, "widget $id not updated", e)
                    failure = e
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "widgets not updated", e)
            failure = e
        }
        // The setup screen shows the last drawing error, so a widget that stays as it was can be diagnosed.
        runCatching { WidgetStore.saveError(app, failure) }
    }

    /** The theme picked in the app (automatic light/dark switching is not followed here). */
    private fun chosenTheme(context: Context): ThemePreset {
        val name = SettingsStore(context).themeName
        return ThemePreset.entries.firstOrNull { it.name == name } ?: ThemePreset.PHOSPHOR
    }

    /**
     * The widget's size (dp) as its launcher reported it, for the way the phone is held (0.6.27-pulsar).
     * A launcher reports the sizes for both ways up and may leave numbers out; a 0 means unknown.
     */
    private fun sizeDp(context: Context, options: Bundle?): WidgetSize {
        if (options == null) return WidgetSize(0, 0)
        val landscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val width = WidgetPlan.widthDp(
            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0),
            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0),
            landscape,
        )
        val height = WidgetPlan.heightDp(
            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0),
            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0),
            landscape,
        )
        return WidgetSize(width, height)
    }

    /** For the setup screen: what the launcher reported for this widget, the layout that gives, and the last drawing error. */
    internal fun diagnostics(context: Context, widgetId: Int): String {
        val options = AppWidgetManager.getInstance(context).getAppWidgetOptions(widgetId)
        val note = WidgetPlan.sizeNote(
            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0),
            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0),
            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0),
            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0),
            WidgetPlan.mixRows(sizeDp(context, options).heightDp),
        )
        val error = WidgetStore.lastError(context)
        return if (error == null) note else note + "\nLast widget error: " + error
    }

    private fun build(
        context: Context,
        widgetId: Int,
        options: Bundle?,
        pal: WidgetPalette,
        play: WidgetPlayState,
        available: Set<String>,
        lastTitle: String?,
    ): RemoteViews {
        // 0.6.26-pulsar: a widget one cell tall (one row of mix buttons) has its own compact layout.
        // 0.6.27-pulsar: that is the default whatever the launcher reports (some report only the widget's
        // minimum size, or nothing); two rows only when it says the widget is two cells tall or more.
        val reported = sizeDp(context, options)
        val mixRows = WidgetPlan.mixRows(reported.heightDp)
        val compact = mixRows == 1
        val v = RemoteViews(context.packageName, if (compact) R.layout.pulsar_widget_compact else R.layout.pulsar_widget)
        val picks = WidgetPlan.cleanSelection(WidgetStore.mixesOf(context, widgetId) ?: WidgetPlan.DEFAULT_MIXES, available)
        val target = WidgetPlan.playTarget(lastTitle, picks, available)
        val loaded = play.hasLayers
        val open = openAppIntent(context)

        // Frame; a tap anywhere that is not a button opens the app.
        v.setInt(R.id.w_bg, "setColorFilter", pal.bg)
        v.setInt(R.id.w_bg_line, "setColorFilter", pal.bgLine)
        v.setOnClickPendingIntent(R.id.w_root, open)

        // Player strip: what plays (or what play would start), and its status.
        val title = when {
            loaded -> play.title ?: "Pulsar"
            target != null -> target
            else -> "Pulsar"
        }
        val titleColor = when {
            !loaded -> pal.titleIdle
            play.playing -> pal.titlePlaying
            else -> pal.titlePaused
        }
        v.setTextViewText(R.id.w_title, title)
        v.setTextColor(R.id.w_title, titleColor)
        v.setTextViewText(R.id.w_sub, if (!loaded && target == null) "tap to open" else WidgetPlan.statusLine(play))
        v.setTextColor(R.id.w_sub, pal.sub)
        v.setOnClickPendingIntent(R.id.w_info, open)

        // Play / pause. With nothing loaded and nothing to start it just opens the app.
        val showPause = loaded && play.playing
        v.setImageViewResource(R.id.w_play_icon, if (showPause) R.drawable.ic_w_pause else R.drawable.ic_w_play)
        v.setInt(R.id.w_play_icon, "setColorFilter", pal.playIcon)
        v.setInt(R.id.w_play_fill, "setColorFilter", pal.tile)
        v.setInt(R.id.w_play_line, "setColorFilter", pal.playLine)
        v.setContentDescription(R.id.w_play, if (showPause) "Pause" else "Play")
        v.setOnClickPendingIntent(
            R.id.w_play,
            when {
                showPause -> actionIntent(context, widgetId, WidgetActionActivity.ACTION_PAUSE, SLOT_PLAY, null)
                loaded || target != null ->
                    actionIntent(context, widgetId, WidgetActionActivity.ACTION_RESUME, SLOT_PLAY, target)
                else -> open
            },
        )

        // Stop (Stop All): only while something is loaded.
        v.setViewVisibility(R.id.w_stop, if (loaded) View.VISIBLE else View.GONE)
        v.setInt(R.id.w_stop_icon, "setColorFilter", pal.stopIcon)
        v.setInt(R.id.w_stop_fill, "setColorFilter", pal.stopFill)
        v.setInt(R.id.w_stop_line, "setColorFilter", pal.stopLine)
        v.setContentDescription(R.id.w_stop, "Stop all")
        if (loaded) {
            v.setOnClickPendingIntent(
                R.id.w_stop,
                actionIntent(context, widgetId, WidgetActionActivity.ACTION_STOP, SLOT_STOP, null),
            )
        }

        // Mix buttons: one row of up to six small buttons on a widget shorter than two cells (the compact
        // layout, 0.6.26-pulsar); two rows of three when it is taller.
        val rows = WidgetPlan.splitRows(picks, mixRows)
        if (compact) {
            val names = rows.firstOrNull() ?: emptyList()
            val metrics = context.resources.displayMetrics
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            val measure = { sp: Float, text: String ->
                paint.textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp, metrics)
                paint.measureText(text)
            }
            val labelWidth = WidgetPlan.compactLabelDp(reported.widthDp, names.size) * metrics.density
            for (slot in 0 until WidgetPlan.MAX_MIXES) {
                val name = names.getOrNull(slot)
                bindMix(context, v, widgetId, pal, loaded, play, slot, name)
                if (name == null) continue
                // Each label gets the biggest size at which its words fit the narrow button.
                val label = WidgetPlan.fitLabel(name, labelWidth, WidgetPlan.LABEL_SIZES, measure)
                v.setTextViewText(MIX_TEXT[slot], label.text)
                v.setTextViewTextSize(MIX_TEXT[slot], TypedValue.COMPLEX_UNIT_SP, label.sp)
            }
        } else {
            for (r in 0 until ROWS.size) {
                val names = rows.getOrNull(r) ?: emptyList()
                v.setViewVisibility(ROWS[r], if (names.isEmpty()) View.GONE else View.VISIBLE)
                for (c in 0 until WidgetPlan.PER_ROW) {
                    bindMix(context, v, widgetId, pal, loaded, play, r * WidgetPlan.PER_ROW + c, names.getOrNull(c))
                }
            }
        }
        return v
    }

    /** One mix button: its name, its colours (lit while that mix is the one playing) and its tap. A null [name] hides it. */
    private fun bindMix(
        context: Context,
        v: RemoteViews,
        widgetId: Int,
        pal: WidgetPalette,
        loaded: Boolean,
        play: WidgetPlayState,
        slot: Int,
        name: String?,
    ) {
        if (name == null) {
            v.setViewVisibility(MIX[slot], View.GONE)
            return
        }
        val on = loaded && play.title == name
        v.setViewVisibility(MIX[slot], View.VISIBLE)
        v.setTextViewText(MIX_TEXT[slot], name)
        v.setTextColor(MIX_TEXT[slot], if (on) pal.tileTextOn else pal.tileText)
        v.setInt(MIX_FILL[slot], "setColorFilter", if (on) pal.tileOn else pal.tile)
        v.setInt(MIX_LINE[slot], "setColorFilter", if (on) pal.tileOnLine else pal.tileLine)
        v.setContentDescription(MIX[slot], "Play $name")
        v.setOnClickPendingIntent(
            MIX[slot],
            actionIntent(context, widgetId, WidgetActionActivity.ACTION_MIX, slot, name),
        )
    }

    /** Same intent the notification uses to open the app. */
    private fun openAppIntent(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context,
            1,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    /**
     * A button's intent for [WidgetActionActivity]. Its identity is action + data, and extras do
     * not count, so every button of every widget gets a data URI of its own.
     */
    private fun actionIntent(context: Context, widgetId: Int, action: String, slot: Int, mix: String?): PendingIntent {
        val intent = Intent(context, WidgetActionActivity::class.java)
            .setAction(action)
            .setData(Uri.parse("pulsar-widget://$widgetId/$slot"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
        if (mix != null) intent.putExtra(WidgetActionActivity.EXTRA_MIX, mix)
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }
}
