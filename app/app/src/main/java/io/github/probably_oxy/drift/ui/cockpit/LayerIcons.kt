package io.github.probably_oxy.drift.ui.cockpit

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.probably_oxy.drift.ui.theme.LocalDriftColors

/**
 * Per-sound line glyphs for the Telemetry layer cards, drawn in the design's
 * 1.6dp round-cap style on a 24-unit viewport. The id→glyph mapping lives here
 * (NOT on Sound.kt — readout/icon data is derived, per the Phase 4 decisions).
 *
 * Each sound's glyph is a redraw of its icon from the earlier Web Audio app,
 * except where a prototype glyph fit better: wind = `wave`, interstellarplasma = `target`,
 * thruster = `nozzle` (carried over from the retired `propulsion` id). Approved
 * by oxy 2026-06-21.
 */
@Composable
fun LayerIcon(
    soundId: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 19.dp,
) {
    val colors = LocalDriftColors.current
    val tint = if (active) colors.greenBright else colors.greenDim
    Canvas(modifier = modifier.size(size)) {
        val draw = ICON_DRAWERS[soundId] ?: ICON_DRAWERS.getValue("_default")
        draw(iconScope(tint))
    }
}

/** Build an [IconScope] in the current [DrawScope], scaled from the 24-unit viewport. */
internal fun DrawScope.iconScope(color: Color): IconScope {
    val s = size.minDimension / 24f
    val stroke = Stroke(width = 1.6f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
    return IconScope(this, s, color, stroke)
}

/** Thin context handed to each glyph drawer so it can work in 24-unit coordinates. */
internal class IconScope(
    val ds: DrawScope,
    val s: Float,
    val color: Color,
    val stroke: Stroke,
) {
    fun line(x1: Float, y1: Float, x2: Float, y2: Float) {
        ds.drawLine(color, Offset(x1 * s, y1 * s), Offset(x2 * s, y2 * s), stroke.width, stroke.cap)
    }

    fun path(block: Path.() -> Unit) {
        val p = Path().apply(block)
        ds.drawPath(p, color, style = stroke)
    }

    fun circle(cx: Float, cy: Float, r: Float, fill: Boolean = false) {
        if (fill) {
            ds.drawCircle(color, r * s, Offset(cx * s, cy * s))
        } else {
            ds.drawCircle(color, r * s, Offset(cx * s, cy * s), style = stroke)
        }
    }

    /** Stroked rounded rectangle. */
    fun rrect(x: Float, y: Float, w: Float, h: Float, r: Float) {
        ds.drawRoundRect(
            color, Offset(x * s, y * s), Size(w * s, h * s),
            CornerRadius(r * s, r * s), style = stroke,
        )
    }

    /** Stroked arc (no center) around (cx,cy), radius r; angles in degrees, 0°=east, CW. */
    fun arc(cx: Float, cy: Float, r: Float, startDeg: Float, sweepDeg: Float) {
        ds.drawArc(
            color, startDeg, sweepDeg, useCenter = false,
            topLeft = Offset((cx - r) * s, (cy - r) * s),
            size = Size(2 * r * s, 2 * r * s), style = stroke,
        )
    }

    /** Move/line/quad in 24-unit space, scaling to px. */
    fun Path.moveTo24(x: Float, y: Float) = moveTo(x * s, y * s)
    fun Path.lineTo24(x: Float, y: Float) = lineTo(x * s, y * s)
    fun Path.quadTo24(cx: Float, cy: Float, x: Float, y: Float) =
        quadraticTo(cx * s, cy * s, x * s, y * s)
    fun Path.cubicTo24(c1x: Float, c1y: Float, c2x: Float, c2y: Float, x: Float, y: Float) =
        cubicTo(c1x * s, c1y * s, c2x * s, c2y * s, x * s, y * s)
}

private typealias IconDrawer = IconScope.() -> Unit

/** [cycles] full sine cycles across the glyph, [amp] = peak height (24-unit space). */
private fun IconScope.waves(cycles: Int, amp: Float) {
    val w = 20f / (cycles * 2)
    path {
        moveTo24(2f, 12f)
        var x = 2f
        var up = true
        repeat(cycles * 2) {
            quadTo24(x + w / 2, if (up) 12f - amp * 2 else 12f + amp * 2, x + w, 12f)
            x += w
            up = !up
        }
    }
}

@Suppress("UNUSED_PARAMETER")
private val ICON_DRAWERS: Map<String, IconDrawer> = mapOf(

    // 01 Rain — three diagonal falling streaks
    "rain" to {
        line(6f, 4f, 4f, 20f)
        line(12f, 4f, 10f, 20f)
        line(18f, 4f, 16f, 20f)
    },

    // 02 Brook — a single gentle water wave
    "brook" to {
        path {
            moveTo24(3f, 13f); quadTo24(9f, 9f, 12f, 13f); quadTo24(15f, 17f, 21f, 13f)
        }
    },

    // 03 Fireplace — flame outline
    "fire" to {
        path {
            moveTo24(3f, 22f); lineTo24(7f, 12f); lineTo24(11f, 16f)
            lineTo24(15f, 5f); lineTo24(18f, 13f); lineTo24(21f, 22f)
        }
    },

    // 04 Wind — three stacked sine lines (prototype `wave`)
    "wind" to {
        path { moveTo24(2f, 8f); quadTo24(5f, 5f, 7f, 8f); quadTo24(9f, 11f, 12f, 8f); quadTo24(15f, 5f, 17f, 8f); quadTo24(19f, 11f, 22f, 8f) }
        path { moveTo24(2f, 12f); quadTo24(5f, 9f, 7f, 12f); quadTo24(9f, 15f, 12f, 12f); quadTo24(15f, 9f, 17f, 12f); quadTo24(19f, 15f, 22f, 12f) }
        path { moveTo24(2f, 16f); quadTo24(5f, 13f, 7f, 16f); quadTo24(9f, 19f, 12f, 16f); quadTo24(15f, 13f, 17f, 16f); quadTo24(19f, 19f, 22f, 16f) }
    },

    // Crickets — three short chirp pulses of varying height
    "crickets" to {
        line(5f, 16f, 5f, 10f)
        line(12f, 18f, 12f, 6f)
        line(19f, 16f, 19f, 11f)
    },

    // 05 Interstellar Plasma — concentric rings + dot (prototype `target`)
    "interstellarplasma" to {
        circle(12f, 12f, 9f)
        circle(12f, 12f, 5f)
        circle(12f, 12f, 1.3f, fill = true)
    },

    // 06 Mars Wind — wind streaks + a small planet disc
    "marswind" to {
        path { moveTo24(2f, 15f); quadTo24(7f, 11f, 12f, 14f); quadTo24(17f, 17f, 22f, 13f) }
        path { moveTo24(5f, 10f); quadTo24(8f, 8f, 11f, 10f) }
        circle(18f, 7f, 2.5f)
    },

    // 07 Space Whale — whale-tail curve + flukes
    "spaceWhale" to {
        path { moveTo24(2f, 15f); cubicTo24(6f, 8f, 11f, 8f, 14f, 13f); quadTo24(18f, 17f, 22f, 11f) }
        line(19f, 9f, 22f, 11f)
        line(22f, 11f, 19f, 13f)
    },

    // 08 Forest — pine tree
    "forest" to {
        path {
            moveTo24(12f, 3f); lineTo24(5f, 13f); lineTo24(9f, 13f); lineTo24(7f, 19f)
            lineTo24(17f, 19f); lineTo24(15f, 13f); lineTo24(19f, 13f); close()
        }
        line(12f, 19f, 12f, 22f)
    },

    // 09 Thruster — engine nozzle bell + thrust lines (prototype `nozzle` feel)
    "thruster" to {
        path {
            moveTo24(5f, 9f); lineTo24(5f, 15f); lineTo24(14f, 17f); lineTo24(14f, 7f); close()
        }
        line(14f, 9f, 20f, 6f)
        line(14f, 12f, 22f, 12f)
        line(14f, 15f, 20f, 18f)
    },

    // 10 Warp — star + radiating spokes
    "warp" to {
        circle(12f, 12f, 2f)
        line(12f, 2f, 12f, 8f)
        line(12f, 16f, 12f, 22f)
        line(2f, 12f, 8f, 12f)
        line(16f, 12f, 22f, 12f)
        line(5.5f, 5.5f, 8.8f, 8.8f)
        line(15.2f, 15.2f, 18.5f, 18.5f)
        line(18.5f, 5.5f, 15.2f, 8.8f)
        line(8.8f, 15.2f, 5.5f, 18.5f)
    },

    // 11 Radio Chatter — emitter dot + broadcast arcs
    "radio" to {
        circle(12f, 13f, 1.5f, fill = true)
        path { moveTo24(9f, 10f); quadTo24(7f, 13f, 9f, 16f) }
        path { moveTo24(15f, 10f); quadTo24(17f, 13f, 15f, 16f) }
        path { moveTo24(6f, 7f); quadTo24(2f, 13f, 6f, 19f) }
        path { moveTo24(18f, 7f); quadTo24(22f, 13f, 18f, 19f) }
    },

    // Thunder — lightning bolt
    "thunder" to {
        path {
            moveTo24(13f, 2f); lineTo24(6f, 13f); lineTo24(12f, 13f)
            lineTo24(10f, 22f); lineTo24(19f, 10f); lineTo24(13f, 10f); close()
        }
    },

    // Life Support — ring with a cross
    "lifesupport" to {
        circle(12f, 12f, 9f)
        line(12f, 7f, 12f, 17f)
        line(7f, 12f, 17f, 12f)
    },

    // White noise — dense, irregular ticks
    "whitenoise" to {
        line(3f, 10f, 3f, 14f)
        line(6f, 6f, 6f, 18f)
        line(9f, 9f, 9f, 15f)
        line(12f, 4f, 12f, 20f)
        line(15f, 8f, 15f, 16f)
        line(18f, 5f, 18f, 19f)
        line(21f, 10f, 21f, 14f)
    },

    // Pink noise — bars falling off toward the highs (1/f)
    "pinknoise" to {
        line(4f, 3f, 4f, 21f)
        line(8f, 6f, 8f, 18f)
        line(12f, 8.5f, 12f, 15.5f)
        line(16f, 10f, 16f, 14f)
        line(20f, 11f, 20f, 13f)
    },

    // Brown noise — one slow, heavy swell over a floor line
    "brownnoise" to {
        path { moveTo24(2f, 15f); quadTo24(7f, 3f, 12f, 13f); quadTo24(17f, 21f, 22f, 8f) }
        line(2f, 21f, 22f, 21f)
    },

    // Reactor Hum — hexagonal core
    "reactorHum" to {
        path {
            moveTo24(21f, 12f); lineTo24(16.5f, 19.8f); lineTo24(7.5f, 19.8f)
            lineTo24(3f, 12f); lineTo24(7.5f, 4.2f); lineTo24(16.5f, 4.2f); close()
        }
        circle(12f, 12f, 2.5f, fill = true)
    },

    // Brain-wave bands — sine glyphs, more cycles = higher frequency
    "binDelta" to { waves(1, 7f) },
    "binTheta" to { waves(2, 7f) },
    "binAlpha" to { waves(3, 6f) },
    "binBeta" to { waves(4, 5f) },
    "binGamma" to { waves(6, 4f) },

    // Synthesised additions (0.6.18)
    // Ocean Waves - a curling crest over a swell
    "ocean" to {
        path {
            moveTo24(2f, 16f); cubicTo24(4f, 10f, 9f, 5f, 14f, 7f); quadTo24(18f, 9f, 16f, 12.5f)
        }
        path {
            moveTo24(2f, 20f); quadTo24(7f, 16f, 12f, 20f); quadTo24(17f, 24f, 22f, 20f)
        }
    },

    // Leaves - one leaf with its vein
    "leaves" to {
        path {
            moveTo24(5f, 19f); quadTo24(4f, 8f, 19f, 5f); quadTo24(20f, 17f, 5f, 19f)
        }
        line(5f, 19f, 14f, 10f)
        line(3f, 21f, 5f, 19f)
    },

    // Birdsong - a perched songbird
    "birds" to {
        path {
            moveTo24(3f, 18f); lineTo24(8f, 14f); quadTo24(8f, 7f, 15f, 7f); quadTo24(19f, 7f, 19f, 11f); quadTo24(19f, 17f, 11f, 18f); close()
        }
        line(19f, 10f, 22f, 11.5f)
        circle(16f, 10f, 0.9f, fill = true)
        line(10f, 18f, 10f, 21f)
        line(13f, 17.5f, 13f, 21f)
    },

    // Seagulls - gull wings over the sea
    "gulls" to {
        path {
            moveTo24(2f, 11f); quadTo24(7f, 3f, 12f, 11f); quadTo24(17f, 3f, 22f, 11f)
        }
        path {
            moveTo24(4f, 18f); quadTo24(8f, 15.5f, 12f, 18f); quadTo24(16f, 20.5f, 20f, 18f)
        }
    },

    // Cafe - a steaming cup
    "cafe" to {
        path {
            moveTo24(4f, 10f); lineTo24(4f, 15f); quadTo24(4f, 19f, 8f, 19f); lineTo24(12f, 19f); quadTo24(16f, 19f, 16f, 15f); lineTo24(16f, 10f); close()
        }
        path {
            moveTo24(16f, 12f); quadTo24(21f, 12f, 20f, 15f); quadTo24(19.5f, 17f, 15.5f, 17f)
        }
        path {
            moveTo24(8f, 7f); quadTo24(7f, 5.5f, 8f, 4f)
        }
        path {
            moveTo24(12f, 7f); quadTo24(11f, 5.5f, 12f, 4f)
        }
    },

    // Cups - a cup on its saucer, with clinks
    "cups" to {
        path {
            moveTo24(5f, 9f); lineTo24(5f, 13f); quadTo24(5f, 16.5f, 9f, 16.5f); quadTo24(13f, 16.5f, 13f, 13f); lineTo24(13f, 9f); close()
        }
        path {
            moveTo24(13f, 10f); quadTo24(17f, 10f, 16.5f, 12.5f); quadTo24(16f, 14f, 13f, 14f)
        }
        path {
            moveTo24(3f, 19f); quadTo24(9f, 22.5f, 15f, 19f)
        }
        line(19f, 4f, 19f, 6.5f)
        line(15.5f, 5.2f, 17f, 7.2f)
        line(22.5f, 5.2f, 21f, 7.2f)
    },

    // Pages - an open book with a line or two of text on each page
    "pages" to {
        path {
            moveTo24(12f, 7f); quadTo24(8f, 4.5f, 3f, 5.5f); lineTo24(3f, 18f); quadTo24(8f, 17f, 12f, 19.5f)
        }
        path {
            moveTo24(12f, 7f); quadTo24(16f, 4.5f, 21f, 5.5f); lineTo24(21f, 18f); quadTo24(16f, 17f, 12f, 19.5f)
        }
        line(12f, 7f, 12f, 19.5f)
        line(5.5f, 9f, 9.5f, 9.8f)
        line(5.5f, 12.2f, 9.5f, 13f)
        line(14.5f, 9.8f, 18.5f, 9f)
        line(14.5f, 13f, 18.5f, 12.2f)
    },

    // Pulsar - a pulse profile: a tall sharp pulse, a smaller one, a flat baseline
    "pulsar" to {
        path {
            moveTo24(2f, 18f); lineTo24(6f, 18f); lineTo24(8f, 4f); lineTo24(10f, 18f); lineTo24(14f, 18f); lineTo24(16f, 11f); lineTo24(18f, 18f); lineTo24(22f, 18f)
        }
    },

    // fallback — gentle double wave
    "_default" to {
        path { moveTo24(3f, 12f); quadTo24(8f, 8f, 12f, 12f); quadTo24(16f, 16f, 21f, 12f) }
        path { moveTo24(3f, 16f); quadTo24(8f, 12f, 12f, 16f); quadTo24(16f, 20f, 21f, 16f) }
    },
)
