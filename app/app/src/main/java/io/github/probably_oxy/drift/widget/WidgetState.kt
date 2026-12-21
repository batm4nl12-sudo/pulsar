package io.github.probably_oxy.drift.widget

import android.content.Context
import androidx.core.content.edit
import io.github.probably_oxy.drift.data.Preset
import io.github.probably_oxy.drift.data.PresetLibrary
import io.github.probably_oxy.drift.data.PresetStore

// Pulsar widget (0.6.25-pulsar): what the home-screen widget remembers, and the small decisions
// it makes (how many mix buttons fit, what the play button starts). The decisions are plain
// functions of plain values, so they can be unit-tested without Android.

/** What the playback service last reported: enough to draw the player strip. */
internal data class WidgetPlayState(
    val playing: Boolean = false,
    val hasLayers: Boolean = false,
    /** The mix's name, or the sounds playing ("Rain + Thunder +1"). */
    val title: String? = null,
    /** "3 sounds \u00B7 muted \u00B7 timer 42m", the same line the notification shows. */
    val subtitle: String? = null,
)

internal object WidgetPlan {
    /** Mix buttons one widget can hold, and how many of them sit in a row. */
    const val MAX_MIXES = 6
    const val PER_ROW = 3

    /** Widget height (dp) from which one / two rows of mix buttons fit under the player strip. */
    const val ONE_ROW_MIN_DP = 110
    const val TWO_ROWS_MIN_DP = 165

    /** The mixes a new widget starts with (those that exist); the setup screen changes them. */
    val DEFAULT_MIXES: List<String> = listOf("Deep Sleep", "Focus Field", "Cabin Fire", "The Rainy Cafe")

    /** Rows of mix buttons a widget of this height shows; 0 = the player strip alone. */
    fun mixRows(heightDp: Int): Int = when {
        heightDp >= TWO_ROWS_MIN_DP -> 2
        heightDp >= ONE_ROW_MIN_DP -> 1
        else -> 0
    }

    /**
     * The mix names laid out over [rows] rows of at most [PER_ROW] buttons. One row shows the
     * first three; two rows share the names evenly (4 = 2 + 2, 5 = 3 + 2, 6 = 3 + 3).
     */
    fun splitRows(names: List<String>, rows: Int): List<List<String>> {
        if (rows <= 0 || names.isEmpty()) return emptyList()
        val capped = names.take(MAX_MIXES)
        if (rows == 1) return listOf(capped.take(PER_ROW))
        if (capped.size <= PER_ROW) return listOf(capped)
        val first = (capped.size + 1) / 2
        return listOf(capped.take(first), capped.drop(first))
    }

    /** The picked mixes that still exist, in the order picked, without repeats, at most [MAX_MIXES]. */
    fun cleanSelection(picked: List<String>, available: Set<String>): List<String> =
        picked.filter { it in available }.distinct().take(MAX_MIXES)

    /**
     * What the play button starts when nothing is loaded: the mix that played last if it still
     * exists, else the first mix on the widget, else nothing (the button then opens the app).
     */
    fun playTarget(lastTitle: String?, picked: List<String>, available: Set<String>): String? =
        lastTitle?.takeIf { it in available } ?: picked.firstOrNull { it in available }

    /** The line under the mix name. */
    fun statusLine(state: WidgetPlayState): String {
        if (!state.hasLayers) return "stopped"
        val detail = state.subtitle?.takeIf { it.isNotBlank() }
        val head = if (state.playing) null else "paused"
        return listOfNotNull(head, detail).joinToString(" \u00B7 ").ifEmpty { "playing" }
    }
}

/** The widget's own small preferences file: the last mix that played, and each widget's mix buttons. */
internal object WidgetStore {
    private const val PREFS = "pulsar_widget"
    private const val KEY_LAST = "last_title"
    private const val KEY_MIXES = "mixes_"
    private const val SEP = "\n"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun lastTitle(context: Context): String? = prefs(context).getString(KEY_LAST, null)

    fun saveLastTitle(context: Context, title: String) {
        if (title == lastTitle(context)) return
        prefs(context).edit { putString(KEY_LAST, title) }
    }

    /** The mixes picked for one widget, in button order; null when it was never set up. */
    fun mixesOf(context: Context, widgetId: Int): List<String>? =
        prefs(context).getString(KEY_MIXES + widgetId, null)
            ?.split(SEP)
            ?.filter { it.isNotEmpty() }

    fun saveMixes(context: Context, widgetId: Int, names: List<String>) {
        prefs(context).edit { putString(KEY_MIXES + widgetId, names.joinToString(SEP)) }
    }

    fun forget(context: Context, widgetId: Int) {
        prefs(context).edit { remove(KEY_MIXES + widgetId) }
    }
}

/** The mixes the widget can start: the user's own first, then the built-in ones, one per name. */
internal object WidgetMixes {
    fun all(context: Context): List<Preset> =
        (PresetStore(context).load() + PresetLibrary.builtIn).distinctBy { it.name }

    fun find(context: Context, name: String): Preset? = all(context).firstOrNull { it.name == name }
}
