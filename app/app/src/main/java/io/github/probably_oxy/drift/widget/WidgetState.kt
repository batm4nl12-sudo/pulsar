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

/** A widget's size in dp as the launcher reported it, for the way the phone is held; 0 = not reported (0.6.27-pulsar). */
internal data class WidgetSize(val widthDp: Int, val heightDp: Int)

internal object WidgetPlan {
    /** Mix buttons one widget can hold, and how many of them sit in a row of the two-row layout. */
    const val MAX_MIXES = 6
    const val PER_ROW = 3

    // 0.6.26-pulsar: one row is the compact layout (all six buttons, small); two rows (three buttons each)
    // start where they always did. 0.6.27-pulsar: the compact row is the default (every widget shorter than
    // two cells, and every widget whose height the launcher did not report), so there is no height below
    // which the widget falls back to the player strip alone any more.
    /** Widget height (dp) from which two rows of mix buttons fit under the player strip. */
    const val TWO_ROWS_MIN_DP = 165

    /** Label sizes (sp) tried on the compact row, largest first. */
    val LABEL_SIZES: List<Float> = listOf(9f, 8.5f, 8f, 7.5f, 7f)

    /** The mixes a new widget starts with (those that exist); the setup screen changes them. */
    val DEFAULT_MIXES: List<String> = listOf("Deep Sleep", "Focus Field", "Cabin Fire", "The Rainy Cafe")

    /** Rows of mix buttons a widget of this height shows: 1 = the compact row (also for an unknown height), 2 = two rows. */
    fun mixRows(heightDp: Int): Int = if (heightDp >= TWO_ROWS_MIN_DP) 2 else 1

    // 0.6.27-pulsar: the size a launcher reports. It gives a widget's size for both ways up, so the taller
    // height and the narrower width are the portrait ones. A number it left out (0) is ignored.

    /** The widget's height (dp) as the phone is held now: the taller number in portrait, the shorter in landscape; 0 = unknown. */
    fun heightDp(minHeight: Int, maxHeight: Int, landscape: Boolean): Int {
        val known = listOf(minHeight, maxHeight).filter { it > 0 }
        return (if (landscape) known.minOrNull() else known.maxOrNull()) ?: 0
    }

    /** The widget's width (dp) as the phone is held now: the narrower number in portrait, the wider in landscape; 0 = unknown. */
    fun widthDp(minWidth: Int, maxWidth: Int, landscape: Boolean): Int {
        val known = listOf(minWidth, maxWidth).filter { it > 0 }
        return (if (landscape) known.maxOrNull() else known.minOrNull()) ?: 0
    }

    /** One line for the setup screen: the four numbers the launcher reported and the layout they give. */
    fun sizeNote(minWidth: Int, minHeight: Int, maxWidth: Int, maxHeight: Int, rows: Int): String =
        "Launcher size (dp): min ${minWidth}x$minHeight, max ${maxWidth}x$maxHeight. Layout: " +
            (if (rows >= 2) "two rows" else "compact")

    /**
     * The mix names laid out over [rows] rows. One row (the compact layout) holds all of them, up to
     * six; two rows share the names evenly with at most [PER_ROW] a row (4 = 2 + 2, 5 = 3 + 2, 6 = 3 + 3).
     */
    fun splitRows(names: List<String>, rows: Int): List<List<String>> {
        if (rows <= 0 || names.isEmpty()) return emptyList()
        val capped = names.take(MAX_MIXES)
        if (rows == 1) return listOf(capped)
        if (capped.size <= PER_ROW) return listOf(capped)
        val first = (capped.size + 1) / 2
        return listOf(capped.take(first), capped.drop(first))
    }

    // 0.6.26-pulsar: labels on the compact row. Six buttons share the widget's width, so each label is
    // written at the biggest size that fits its button (PulsarWidget measures the real text).

    /**
     * Width (dp) of one button's label on the compact row: the widget's width less the frame padding
     * (4 dp a side), the gaps between buttons (3 dp) and the label's own padding (2 dp a side), with
     * 1 dp to spare. [count] buttons share the row; an unknown width ([widgetWidthDp] 0) counts as 280.
     */
    fun compactLabelDp(widgetWidthDp: Int, count: Int): Float {
        val width = if (widgetWidthDp > 0) widgetWidthDp else 280
        val n = maxOf(count, 1)
        return (width - 8f - 3f * n) / n - 5f
    }

    /** A button's label: the text to write and its size in sp. */
    data class Label(val text: String, val sp: Float)

    /**
     * How to write [name] on a button whose label area is [width] wide: the biggest of [sizes] (largest
     * first) at which no word is wider than the area and the name needs at most two lines. When no size
     * does that, the smallest is used and a word that is still too wide is clipped with an ellipsis, so
     * a word is never broken in the middle. [measure] gives the width of a text at a size, in the same
     * unit as [width].
     */
    fun fitLabel(name: String, width: Float, sizes: List<Float>, measure: (Float, String) -> Float): Label {
        val words = name.split(' ').filter { it.isNotEmpty() }
        if (words.isEmpty() || sizes.isEmpty()) return Label(name, sizes.firstOrNull() ?: 9f)
        for (sp in sizes) {
            if (lineCount(words, width) { measure(sp, it) } <= 2) return Label(words.joinToString(" "), sp)
        }
        val smallest = sizes.last()
        return Label(words.joinToString(" ") { word -> clip(word, width) { measure(smallest, it) } }, smallest)
    }

    /** Lines [words] take when broken only between words; [Int.MAX_VALUE] if a word alone is wider than [width]. */
    private fun lineCount(words: List<String>, width: Float, measure: (String) -> Float): Int {
        val space = measure(" ")
        var lines = 1
        var used = 0f
        var empty = true
        for (word in words) {
            val w = measure(word)
            if (w > width) return Int.MAX_VALUE
            val joined = if (empty) w else used + space + w
            if (joined <= width) {
                used = joined
            } else {
                lines++
                used = w
            }
            empty = false
        }
        return lines
    }

    /** [word] cut short, with an ellipsis, until it is no wider than [width]. */
    private fun clip(word: String, width: Float, measure: (String) -> Float): String {
        if (measure(word) <= width) return word
        var n = word.length - 1
        while (n > 1 && measure(word.substring(0, n) + "\u2026") > width) n--
        return word.substring(0, n) + "\u2026"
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
    private const val KEY_ERROR = "last_error"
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

    /** The last error from drawing a widget (a short text; 0.6.27-pulsar), for the setup screen; null when the last drawing worked. */
    fun lastError(context: Context): String? = prefs(context).getString(KEY_ERROR, null)

    fun saveError(context: Context, error: Throwable?) {
        val text = error?.let { "${it.javaClass.simpleName}: ${it.message ?: ""}".take(160) }
        if (text == lastError(context)) return
        prefs(context).edit {
            if (text == null) remove(KEY_ERROR) else putString(KEY_ERROR, text)
        }
    }
}

/** The mixes the widget can start: the user's own first, then the built-in ones, one per name. */
internal object WidgetMixes {
    fun all(context: Context): List<Preset> =
        (PresetStore(context).load() + PresetLibrary.builtIn).distinctBy { it.name }

    fun find(context: Context, name: String): Preset? = all(context).firstOrNull { it.name == name }
}
