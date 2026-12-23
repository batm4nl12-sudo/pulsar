package io.github.probably_oxy.drift.widget

import io.github.probably_oxy.drift.data.PresetLibrary
import io.github.probably_oxy.drift.ui.theme.DaylightColors
import io.github.probably_oxy.drift.ui.theme.PhosphorColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// 0.6.25-pulsar widget tests

/** The widget's small decisions: how many mix buttons fit, what play starts, what it says, its colours. */
class WidgetPlanTest {

    private val six = listOf("a", "b", "c", "d", "e", "f")

    // 0.6.27-pulsar: the compact row is the default; only a height of two cells or more shows two rows.
    @Test
    fun heightDecidesHowManyRowsOfMixButtonsShow() {
        assertEquals(1, WidgetPlan.mixRows(0))
        assertEquals(1, WidgetPlan.mixRows(40))
        assertEquals(1, WidgetPlan.mixRows(93))
        assertEquals(1, WidgetPlan.mixRows(164))
        assertEquals(2, WidgetPlan.mixRows(165))
        assertEquals(2, WidgetPlan.mixRows(700))
    }

    @Test
    fun theHeightIsTheNumberThatMatchesHowThePhoneIsHeld() {
        assertEquals(93, WidgetPlan.heightDp(46, 93, false))
        assertEquals(46, WidgetPlan.heightDp(46, 93, true))
        assertEquals(199, WidgetPlan.heightDp(199, 199, false))
        assertEquals(93, WidgetPlan.heightDp(0, 93, true))
        assertEquals(93, WidgetPlan.heightDp(93, 0, false))
        assertEquals(0, WidgetPlan.heightDp(0, 0, false))
    }

    @Test
    fun theWidthIsTheNumberThatMatchesHowThePhoneIsHeld() {
        assertEquals(292, WidgetPlan.widthDp(292, 560, false))
        assertEquals(560, WidgetPlan.widthDp(292, 560, true))
        assertEquals(250, WidgetPlan.widthDp(250, 0, true))
        assertEquals(0, WidgetPlan.widthDp(0, 0, true))
    }

    @Test
    fun aLauncherThatReportsLittleStillGetsTheCompactRowAndATallOneKeepsTwoRows() {
        // Some launchers report only the widget's declared minimum (250 x 40 dp) for a one-cell widget.
        assertEquals(1, WidgetPlan.mixRows(WidgetPlan.heightDp(40, 40, false)))
        assertEquals(1, WidgetPlan.mixRows(WidgetPlan.heightDp(0, 0, false)))
        // A widget two cells tall is about 200 dp in portrait (and about 107 dp when the phone lies on its side).
        assertEquals(2, WidgetPlan.mixRows(WidgetPlan.heightDp(107, 199, false)))
        assertEquals(1, WidgetPlan.mixRows(WidgetPlan.heightDp(107, 199, true)))
    }

    @Test
    fun theSizeNoteSaysWhatTheLauncherReportedAndWhichLayoutThatGives() {
        assertEquals(
            "Launcher size (dp): min 250x40, max 292x93. Layout: compact",
            WidgetPlan.sizeNote(250, 40, 292, 93, 1),
        )
        assertEquals(
            "Launcher size (dp): min 0x0, max 0x0. Layout: compact",
            WidgetPlan.sizeNote(0, 0, 0, 0, 1),
        )
        assertEquals(
            "Launcher size (dp): min 292x199, max 292x199. Layout: two rows",
            WidgetPlan.sizeNote(292, 199, 292, 199, 2),
        )
    }

    @Test
    fun twoRowsShareTheMixesEvenly() {
        assertEquals(listOf(listOf("a", "b", "c"), listOf("d", "e", "f")), WidgetPlan.splitRows(six, 2))
        assertEquals(listOf(listOf("a", "b", "c"), listOf("d", "e")), WidgetPlan.splitRows(six.take(5), 2))
        assertEquals(listOf(listOf("a", "b"), listOf("c", "d")), WidgetPlan.splitRows(six.take(4), 2))
        assertEquals(listOf(listOf("a", "b", "c")), WidgetPlan.splitRows(six.take(3), 2))
        assertEquals(listOf(listOf("a")), WidgetPlan.splitRows(six.take(1), 2))
    }

    // 0.6.26-pulsar: the one-row (compact) layout holds every mix, up to six.
    @Test
    fun oneRowShowsAllTheMixes() {
        assertEquals(listOf(six), WidgetPlan.splitRows(six, 1))
        assertEquals(listOf(listOf("a", "b")), WidgetPlan.splitRows(six.take(2), 1))
        assertEquals(listOf(six), WidgetPlan.splitRows(six + "g", 1))
    }

    // A fake ruler: every letter is half a size unit wide.
    private val halfWidth: (Float, String) -> Float = { sp, text -> text.length * sp * 0.5f }

    @Test
    fun aLabelTakesTheBiggestSizeThatFitsInTwoLines() {
        val sizes = WidgetPlan.LABEL_SIZES
        assertEquals(WidgetPlan.Label("Ignition", 9f), WidgetPlan.fitLabel("Ignition", 40f, sizes, halfWidth))
        assertEquals(WidgetPlan.Label("Meditation Deck", 8f), WidgetPlan.fitLabel("Meditation Deck", 40f, sizes, halfWidth))
        assertEquals(WidgetPlan.Label("The Rainy Cafe", 8.5f), WidgetPlan.fitLabel("The Rainy Cafe", 40f, sizes, halfWidth))
        assertEquals(WidgetPlan.Label("Fire", 9f), WidgetPlan.fitLabel("  Fire ", 40f, sizes, halfWidth))
    }

    @Test
    fun aWordThatFitsAtNoSizeIsClippedNotBroken() {
        assertEquals(
            WidgetPlan.Label("Atmosph\u2026 Cruise", 7f),
            WidgetPlan.fitLabel("Atmospheric Cruise", 30f, WidgetPlan.LABEL_SIZES, halfWidth),
        )
    }

    @Test
    fun theCompactLabelAreaIsTheButtonLessPaddingAndGaps() {
        assertEquals(39.33f, WidgetPlan.compactLabelDp(292, 6), 0.01f)
        assertEquals(86.67f, WidgetPlan.compactLabelDp(292, 3), 0.01f)
        assertEquals(WidgetPlan.compactLabelDp(280, 6), WidgetPlan.compactLabelDp(0, 6), 0.001f)
    }

    @Test
    fun noRowsOrNoMixesShowNoButtons() {
        assertEquals(emptyList<List<String>>(), WidgetPlan.splitRows(six, 0))
        assertEquals(emptyList<List<String>>(), WidgetPlan.splitRows(emptyList(), 2))
    }

    @Test
    fun moreThanSixMixesAreCutOff() {
        val nine = (1..9).map { it.toString() }
        assertEquals(listOf(listOf("1", "2", "3"), listOf("4", "5", "6")), WidgetPlan.splitRows(nine, 2))
        assertEquals(WidgetPlan.MAX_MIXES, WidgetPlan.cleanSelection(nine, nine.toSet()).size)
    }

    @Test
    fun aSelectionKeepsOnlyExistingMixesOnceEach() {
        val available = setOf("Deep Sleep", "Cabin Fire")
        assertEquals(
            listOf("Cabin Fire", "Deep Sleep"),
            WidgetPlan.cleanSelection(listOf("Cabin Fire", "Gone", "Deep Sleep", "Cabin Fire"), available),
        )
    }

    @Test
    fun theDefaultMixesAreAllBuiltInOrPlaceMixes() {
        val builtIn = PresetLibrary.builtIn.map { it.name }.toSet()
        // The Rainy Cafe is a place mix, delivered into the user's own mixes; the rest are built in.
        assertEquals(setOf("The Rainy Cafe"), WidgetPlan.DEFAULT_MIXES.filter { it !in builtIn }.toSet())
    }

    @Test
    fun playStartsTheLastMixIfItStillExistsElseTheFirstOnTheWidget() {
        val available = setOf("A", "B", "C")
        assertEquals("C", WidgetPlan.playTarget("C", listOf("A", "B"), available))
        assertEquals("A", WidgetPlan.playTarget("Rain + Thunder +1", listOf("A", "B"), available))
        assertEquals("A", WidgetPlan.playTarget(null, listOf("A", "B"), available))
        assertEquals("B", WidgetPlan.playTarget("Gone", listOf("Gone too", "B"), available))
        assertNull(WidgetPlan.playTarget(null, emptyList(), available))
    }

    @Test
    fun theStatusLineSaysWhatIsGoingOn() {
        assertEquals("stopped", WidgetPlan.statusLine(WidgetPlayState()))
        assertEquals(
            "3 sounds \u00B7 timer 42m",
            WidgetPlan.statusLine(WidgetPlayState(playing = true, hasLayers = true, subtitle = "3 sounds \u00B7 timer 42m")),
        )
        assertEquals(
            "paused \u00B7 2 sounds",
            WidgetPlan.statusLine(WidgetPlayState(playing = false, hasLayers = true, subtitle = "2 sounds")),
        )
        assertEquals("playing", WidgetPlan.statusLine(WidgetPlayState(playing = true, hasLayers = true)))
        assertEquals("paused", WidgetPlan.statusLine(WidgetPlayState(playing = false, hasLayers = true, subtitle = " ")))
    }

    @Test
    fun blendingLaysATranslucentColourOverTheBackground() {
        assertEquals(0xFF123456.toInt(), blend(0xFF123456.toInt(), 0xFF000000.toInt()))
        assertEquals(0xFF808080.toInt(), blend(0x80FFFFFF.toInt(), 0xFF000000.toInt()))
        assertEquals(0xFF000000.toInt(), blend(0x00FFFFFF.toInt(), 0xFF000000.toInt()))
        assertEquals(0xFFFFFFFF.toInt(), blend(0x00FFFFFF.toInt(), 0xFFFFFFFF.toInt()))
    }

    @Test
    fun everyWidgetColourIsOpaque() {
        for (colors in listOf(PhosphorColors, DaylightColors)) {
            val p = widgetPalette(colors)
            val all = listOf(
                p.bg, p.bgLine, p.tile, p.tileLine, p.tileOn, p.tileOnLine, p.tileText, p.tileTextOn,
                p.titlePlaying, p.titlePaused, p.titleIdle, p.sub, p.playIcon, p.playLine,
                p.stopFill, p.stopLine, p.stopIcon,
            )
            all.forEach { assertEquals(0xFF, (it ushr 24) and 0xFF) }
        }
    }

    @Test
    fun theWidgetKeepsTheAppsBackgroundAndItsLitColour() {
        val p = widgetPalette(PhosphorColors)
        assertEquals(0xFF060A07.toInt(), p.bg)
        assertEquals(0xFF2FE04A.toInt(), p.titlePlaying)
        assertTrue(widgetPalette(DaylightColors).bg != p.bg)
    }
}
