package io.github.probably_oxy.drift.data

import kotlinx.serialization.Serializable

/**
 * What was delivered for one place mix: its revision and the mix exactly as it was
 * delivered. Kept so that a deleted mix is known to have been delivered (it is not
 * added again) and so a later revision can replace the copy that is still untouched.
 */
@Serializable
data class DeliveredMix(val rev: Int, val preset: Preset)

/**
 * "Place" mixes (park, beach, cafe, ...) that Pulsar adds to the user's own saved
 * mixes, so they sit under + SAVE CURRENT MIX like mixes the user saved and are
 * deleted with the same × button. They are not built-in presets.
 *
 * Each one is delivered once: a mix the user deletes stays deleted, and a mix the
 * user already has under the same name is never overwritten or duplicated. To change
 * a place mix later, raise its [Seed.rev]; the new version then replaces the old one
 * only where the old one is still there unchanged. New places get a new key.
 *
 * Levelled 2026-12-16 against the built-in presets with the same loudness model
 * (equal perceived loudness on headphones and on the phone speaker; momentary peak
 * below -14.5 LUFS, sample peak below 0.6). Volumes are relative to each sound's
 * gainTrim in Catalogue, so re-balance them if a trim changes.
 */
object LocationMixes {

    class Seed(val key: String, val rev: Int, val preset: Preset)

    /** The saved mixes after delivery, what was delivered, and whether anything changed. */
    class Merged(
        val presets: List<Preset>,
        val delivered: Map<String, DeliveredMix>,
        val changed: Boolean,
    )

    val all: List<Seed> = listOf(
        Seed(
            "park", 1,
            Preset(
                name = "The Park",
                layers = listOf(
                    PresetLayer("birds", "busy", 0.52f),
                    PresetLayer("leaves", null, 0.31f),
                    PresetLayer("wind", null, 0.18f),
                    PresetLayer("brook", null, 0.34f),
                ),
            ),
        ),
        Seed(
            "beach", 1,
            Preset(
                name = "The Beach",
                layers = listOf(
                    PresetLayer("ocean", null, 0.44f),
                    PresetLayer("gulls", "normal", 0.60f),
                    PresetLayer("wind", null, 0.27f),
                ),
            ),
        ),
        Seed(
            "cafe", 1,
            Preset(
                name = "The Cafe",
                layers = listOf(
                    PresetLayer("cafe", null, 0.63f),
                    PresetLayer("cups", "normal", 0.72f),
                ),
            ),
        ),
        Seed(
            // Revision 2 (0.6.28-pulsar): a page turn now and then, from the new Pages sound.
            "library", 2,
            Preset(
                name = "The Library",
                layers = listOf(
                    PresetLayer("lifesupport", null, 0.43f),
                    PresetLayer("pinknoise", null, 0.33f),
                    PresetLayer("cafe", null, 0.17f),
                    PresetLayer("pages", "normal", 0.60f),
                ),
            ),
        ),
        Seed(
            "forest", 1,
            Preset(
                name = "The Forest",
                layers = listOf(
                    PresetLayer("wind", null, 0.27f),
                    PresetLayer("brook", null, 0.46f),
                    PresetLayer("birds", "rare", 0.50f),
                ),
            ),
        ),
        Seed(
            "campsite", 1,
            Preset(
                name = "The Campsite",
                layers = listOf(
                    PresetLayer("fire", null, 0.47f),
                    PresetLayer("crickets", null, 0.32f),
                    PresetLayer("brook", null, 0.17f),
                ),
            ),
        ),
        Seed(
            "rainycafe", 1,
            Preset(
                name = "The Rainy Cafe",
                layers = listOf(
                    PresetLayer("cafe", null, 0.47f),
                    PresetLayer("cups", "rare", 0.82f),
                    PresetLayer("rain", "below", 0.26f),
                ),
            ),
        ),
    )

    /**
     * Adds the place mixes that were not delivered yet to [saved] (after the user's
     * own mixes) and replaces untouched older revisions. [saved] and [delivered] are
     * not modified.
     */
    fun merge(saved: List<Preset>, delivered: Map<String, DeliveredMix>): Merged {
        val presets = saved.toMutableList()
        val record = delivered.toMutableMap()
        for (seed in all) {
            val before = record[seed.key]
            if (before == null) {
                // First delivery. A mix of the user's with the same name wins.
                if (presets.none { it.name == seed.preset.name }) presets.add(seed.preset)
                record[seed.key] = DeliveredMix(seed.rev, seed.preset)
            } else if (before.rev < seed.rev) {
                // A newer revision: swap it in only where the old copy is still
                // there unchanged. A deleted or different mix is left alone.
                val at = presets.indexOf(before.preset)
                if (at >= 0) presets[at] = seed.preset
                record[seed.key] = DeliveredMix(seed.rev, seed.preset)
            }
        }
        return Merged(presets, record, changed = presets != saved || record != delivered)
    }
}
