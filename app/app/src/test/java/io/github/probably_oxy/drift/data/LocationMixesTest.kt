package io.github.probably_oxy.drift.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The place mixes must play, be delivered once, and never overwrite the user's own. */
class LocationMixesTest {

    private val park = LocationMixes.all.first { it.key == "park" }

    @Test
    fun keysAndNamesAreUnique() {
        val keys = LocationMixes.all.map { it.key }
        val names = LocationMixes.all.map { it.preset.name }
        assertEquals(keys.size, keys.toSet().size)
        assertEquals(names.size, names.toSet().size)
    }

    @Test
    fun layersReferencePlayableSoundsAndRealVariants() {
        LocationMixes.all.forEach { seed ->
            val preset = seed.preset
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
    fun firstRun_addsEveryMixAfterTheUsersOwn() {
        val own = Preset("Mine", layers = listOf(PresetLayer("rain", null, 0.4f)))
        val merged = LocationMixes.merge(listOf(own), emptyMap())
        assertEquals(own, merged.presets.first())
        assertEquals(1 + LocationMixes.all.size, merged.presets.size)
        assertEquals(LocationMixes.all.map { it.key }.toSet(), merged.delivered.keys)
        assertTrue(merged.changed)
    }

    @Test
    fun secondRun_changesNothing() {
        val first = LocationMixes.merge(emptyList(), emptyMap())
        val second = LocationMixes.merge(first.presets, first.delivered)
        assertEquals(first.presets, second.presets)
        assertFalse(second.changed)
    }

    @Test
    fun deletedMix_staysDeleted() {
        val first = LocationMixes.merge(emptyList(), emptyMap())
        val withoutPark = first.presets.filterNot { it == park.preset }
        val second = LocationMixes.merge(withoutPark, first.delivered)
        assertTrue(second.presets.none { it.name == park.preset.name })
        assertFalse(second.changed)
    }

    @Test
    fun usersOwnMixWithTheSameName_isKeptAndNotDuplicated() {
        val own = Preset(park.preset.name, layers = listOf(PresetLayer("rain", null, 0.4f)))
        val merged = LocationMixes.merge(listOf(own), emptyMap())
        assertEquals(1, merged.presets.count { it.name == park.preset.name })
        assertTrue(own in merged.presets)
    }

    @Test
    fun newRevision_replacesOnlyTheUntouchedCopy() {
        val old = Preset(park.preset.name, layers = listOf(PresetLayer("birds", "busy", 0.1f)))
        val record = LocationMixes.all.associate { it.key to DeliveredMix(it.rev, it.preset) } +
            ("park" to DeliveredMix(0, old))
        val replaced = LocationMixes.merge(listOf(old), record)
        assertEquals(listOf(park.preset), replaced.presets)
        // A different mix that happens to carry the same name is left alone.
        val edited = old.copy(layers = old.layers + PresetLayer("wind", null, 0.2f))
        val kept = LocationMixes.merge(listOf(edited), record)
        assertEquals(listOf(edited), kept.presets)
    }

    /** 0.6.28-pulsar: The Library is revision 2 and turns a page now and then (the NORM clips of Pages). */
    @Test
    fun theLibraryTurnsAPageNowAndThen() {
        val library = LocationMixes.all.first { it.key == "library" }
        assertEquals(2, library.rev)
        assertEquals("normal", library.preset.layers.first { it.soundId == "pages" }.variantId)
    }
}
