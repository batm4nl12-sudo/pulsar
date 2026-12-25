package io.github.probably_oxy.drift.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Guards against a sound rename or removal silently breaking the built-in data. */
class CatalogueTest {

    @Test
    fun soundIdsAreUnique() {
        val ids = Catalogue.sounds.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun noBuiltInUsesTheImportPrefix() {
        Catalogue.sounds.forEach { assertTrue(it.id, !it.id.startsWith(CustomSound.ID_PREFIX)) }
    }

    @Test
    fun recSoundsHaveAudioAndSaneGain() {
        Catalogue.sounds.filter { it.type == SoundType.REC }.forEach {
            assertTrue("${it.id} has no segments", it.segmentCount > 0)
            assertTrue("${it.id} gainTrim ${it.gainTrim}", it.gainTrim in 0.25f..2.5f)
        }
    }

    @Test
    fun defaultVariantsExist() {
        Catalogue.sounds.forEach { sound ->
            sound.defaultVariantId?.let { def ->
                assertTrue("${sound.id} default '$def'", sound.variants.any { it.id == def })
            }
        }
    }

    @Test
    fun builtInPresetsReferencePlayableSoundsAndRealVariants() {
        PresetLibrary.builtIn.forEach { preset ->
            assertTrue("${preset.name} is empty", preset.layers.isNotEmpty())
            preset.layers.forEach { layer ->
                val sound = Catalogue.byId(layer.soundId)
                assertNotNull("${preset.name}: unknown sound '${layer.soundId}'", sound)
                assertTrue("${preset.name}: ${layer.soundId} has no audio", sound!!.segmentCount > 0)
                layer.variantId?.let { v ->
                    assertTrue("${preset.name}: ${layer.soundId} variant '$v'", sound.variants.any { it.id == v })
                }
                assertTrue("${preset.name}: volume ${layer.volume}", layer.volume in 0f..1f)
            }
        }
    }

    @Test
    fun pulsarVariantsAreSourcesWithOneFileEach() {
        val pulsar = Catalogue.byId("pulsar")
        assertNotNull("pulsar missing", pulsar)
        assertEquals(listOf("slow", "vela", "crab"), pulsar!!.variants.map { it.id })
        assertTrue(pulsar.variants.all { it.kind == VariantKind.SOURCE })
        assertEquals("slow", pulsar.defaultVariantId)
        assertEquals(1, pulsar.segmentCount)
    }

    /** 0.6.24 added BUSY / NORM / RARE to these. The built-in and saved mixes name no variant for
     *  them, so the default has to stay "no gaps" or those mixes would suddenly sound different. */
    @Test
    fun soundsThatAlwaysPlayedContinuouslyStillDoByDefault() {
        listOf("fire", "wind", "leaves", "crickets").forEach { id ->
            val sound = Catalogue.byId(id)
            assertNotNull("$id missing", sound)
            assertEquals(id, listOf("busy", "normal", "rare"), sound!!.variants.map { it.id })
            assertEquals(id, "busy", sound.defaultVariantId)
            val busy = sound.variants.first { it.id == "busy" }
            assertEquals(id, VariantKind.FREQUENCY, busy.kind)
            assertEquals(id, 0L, busy.maxGapMs)
        }
    }

    @Test
    fun frequencyGapsAreOrderedFromBusyToRare() {
        Catalogue.sounds.forEach { sound ->
            val freq = sound.variants.filter { it.kind == VariantKind.FREQUENCY }
            freq.forEach { v ->
                assertTrue("${sound.id}/${v.id} gap range", v.minGapMs in 0L..v.maxGapMs)
            }
            val normal = freq.firstOrNull { it.id == "normal" }
            val rare = freq.firstOrNull { it.id == "rare" }
            if (normal != null && rare != null) {
                assertTrue(
                    "${sound.id}: RARE should be sparser than NORM",
                    rare.maxGapMs > normal.maxGapMs && rare.minGapMs >= normal.minGapMs,
                )
            }
        }
    }

    /** 0.6.28-pulsar: Pages is a sound of single events like Cups: six clips, the three breaks, NORM by default. */
    @Test
    fun pagesIsAnEventSoundThatPlaysWithBreaksByDefault() {
        val pages = Catalogue.byId("pages")
        assertNotNull("pages missing", pages)
        assertEquals(6, pages!!.segmentCount)
        assertEquals(listOf("busy", "normal", "rare"), pages.variants.map { it.id })
        assertTrue(pages.variants.all { it.kind == VariantKind.FREQUENCY })
        assertEquals("normal", pages.defaultVariantId)
        assertEquals(1f, pages.gainTrim, 0f)
    }

    /** The speech mix has to stay a bed under a voice: three quiet layers, no tone and no brainwave band. */
    @Test
    fun listeningRoomIsAQuietBedWithoutTonesOrBrainwaves() {
        val mix = PresetLibrary.builtIn.firstOrNull { it.name == "Listening Room" }
        assertNotNull("Listening Room missing", mix)
        assertEquals(listOf("brownnoise", "pinknoise", "pages"), mix!!.layers.map { it.soundId })
        assertEquals("rare", mix.layers.first { it.soundId == "pages" }.variantId)
        assertTrue(mix.layers.all { it.volume <= 0.35f })
    }
}
