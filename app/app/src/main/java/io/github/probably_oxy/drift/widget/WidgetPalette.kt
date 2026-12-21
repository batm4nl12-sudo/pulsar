package io.github.probably_oxy.drift.widget

import androidx.compose.ui.graphics.toArgb
import io.github.probably_oxy.drift.ui.theme.DriftColors

// Pulsar widget (0.6.25-pulsar): the widget's colours, taken from the app's theme.

/**
 * Every colour the widget draws with, as opaque ARGB ints. A widget cannot be see-through the way
 * the app's cards are (their fills are translucent over the near-black background), so each
 * translucent theme colour is laid over the background first.
 */
internal class WidgetPalette(
    val bg: Int,
    val bgLine: Int,
    val tile: Int,
    val tileLine: Int,
    val tileOn: Int,
    val tileOnLine: Int,
    val tileText: Int,
    val tileTextOn: Int,
    val titlePlaying: Int,
    val titlePaused: Int,
    val titleIdle: Int,
    val sub: Int,
    val playIcon: Int,
    val playLine: Int,
    val stopFill: Int,
    val stopLine: Int,
    val stopIcon: Int,
)

/** [top] (ARGB, any alpha) laid over the opaque colour [under]; the result is opaque. */
internal fun blend(top: Int, under: Int): Int {
    val alpha = (top ushr 24) and 0xFF
    if (alpha == 0xFF) return top
    fun channel(shift: Int): Int {
        val t = (top ushr shift) and 0xFF
        val u = (under ushr shift) and 0xFF
        return (t * alpha + u * (0xFF - alpha) + 127) / 0xFF
    }
    return (0xFF shl 24) or (channel(16) shl 16) or (channel(8) shl 8) or channel(0)
}

internal fun widgetPalette(c: DriftColors): WidgetPalette {
    val bg = c.bg.toArgb()
    return WidgetPalette(
        bg = bg,
        bgLine = blend(c.cardLine.toArgb(), bg),
        tile = blend(c.cardBg.toArgb(), bg),
        tileLine = blend(c.cardLine.toArgb(), bg),
        tileOn = blend(c.cardBgOn.toArgb(), bg),
        tileOnLine = c.greenBright.toArgb(),
        tileText = c.greenMid.toArgb(),
        tileTextOn = c.greenBright.toArgb(),
        titlePlaying = c.greenBright.toArgb(),
        titlePaused = c.greenMid.toArgb(),
        titleIdle = c.greenDim.toArgb(),
        sub = c.textDim.toArgb(),
        playIcon = c.greenBright.toArgb(),
        playLine = blend(c.greenLine.toArgb(), bg),
        stopFill = blend(c.redBg.toArgb(), bg),
        stopLine = blend(c.redLine.toArgb(), bg),
        stopIcon = c.red.toArgb(),
    )
}
