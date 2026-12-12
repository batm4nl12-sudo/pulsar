package io.github.probably_oxy.drift.data

/**
 * Built-in starter presets. These are the web app's named mixes, but reduced to
 * layers that are actually playable today: the remaining SYN sounds (forest,
 * radio, warp) have no audio yet, so presets that leaned on them are trimmed to
 * their REC layers, and the all-SYN ones (e.g. "Warp Corridor") are omitted.
 * They will fill back out when the synth sounds return as pre-rendered files.
 * (Propulsion is no longer SYN — it was retired in favour of `thruster`, a
 * real recording, so its presets no longer need trimming.)
 *
 * variantId is carried for forward-compatibility; variants aren't audibly
 * applied yet (that lands with the output/filter work).
 */
object PresetLibrary {
    val builtIn: List<Preset> = listOf(
        Preset(
            name = "Hull Storm", blurb = "Rain below decks",
            layers = listOf(
                PresetLayer("rain", "below", 0.65f),
                PresetLayer("wind", null, 0.30f),
            ),
        ),
        Preset(
            name = "Planetfall", blurb = "Wind over water",
            layers = listOf(
                PresetLayer("wind", null, 0.22f),
                PresetLayer("brook", null, 0.45f),
            ),
        ),
        Preset(
            name = "Contact", blurb = "Something vast nearby",
            layers = listOf(
                PresetLayer("spaceWhale", "normal", 0.65f),
                PresetLayer("interstellarplasma", "raw", 0.45f),
            ),
        ),
        Preset(
            name = "Green Sector", blurb = "Stream at midday",
            layers = listOf(
                PresetLayer("brook", null, 0.40f),
                PresetLayer("rain", "openair", 0.35f),
            ),
        ),
        Preset(
            name = "Canopy Dark", blurb = "Rain on the hull",
            layers = listOf(
                PresetLayer("rain", "below", 0.45f),
                PresetLayer("brook", null, 0.35f),
            ),
        ),
        Preset(
            name = "Drift Orbit", blurb = "Mars wind, vents humming",
            layers = listOf(
                PresetLayer("marswind", null, 0.35f),
                PresetLayer("lifesupport", null, 0.40f),
            ),
        ),
        Preset(
            name = "Atmospheric Cruise", blurb = "Engine roar, vents below decks",
            layers = listOf(
                PresetLayer("thruster", null, 0.30f),
                PresetLayer("lifesupport", null, 0.35f),
            ),
        ),
        Preset(
            name = "Deep Sleep", blurb = "Brown rumble, Delta waves (headphones)",
            layers = listOf(
                PresetLayer("brownnoise", null, 0.50f),
                PresetLayer("binDelta", null, 0.45f),
                PresetLayer("rain", "below", 0.20f),
            ),
        ),
        Preset(
            name = "Focus Field", blurb = "Pink noise and Beta waves (headphones)",
            layers = listOf(
                PresetLayer("pinknoise", null, 0.45f),
                PresetLayer("binBeta", null, 0.40f),
            ),
        ),
        Preset(
            name = "Zero Gravity", blurb = "Alpha calm, vents humming (headphones)",
            layers = listOf(
                PresetLayer("binAlpha", null, 0.45f),
                PresetLayer("lifesupport", null, 0.30f),
                PresetLayer("marswind", null, 0.20f),
            ),
        ),
        Preset(
            name = "Meditation Deck", blurb = "Theta waves over a quiet stream (headphones)",
            layers = listOf(
                PresetLayer("binTheta", null, 0.45f),
                PresetLayer("brook", null, 0.30f),
                PresetLayer("pinknoise", null, 0.20f),
            ),
        ),
        Preset(
            name = "Peak Signal", blurb = "White noise and Gamma waves (headphones)",
            layers = listOf(
                PresetLayer("whitenoise", null, 0.35f),
                PresetLayer("binGamma", null, 0.35f),
            ),
        ),
        Preset(
            name = "Night Watch", blurb = "Crickets, embers, deep dark",
            layers = listOf(
                PresetLayer("crickets", null, 0.35f),
                PresetLayer("fire", null, 0.30f),
                PresetLayer("brownnoise", null, 0.25f),
            ),
        ),
        Preset(
            name = "Storm Front", blurb = "Thunder rolling over heavy rain",
            layers = listOf(
                PresetLayer("thunder", "normal", 0.40f),
                PresetLayer("rain", "openair", 0.55f),
                PresetLayer("wind", null, 0.25f),
            ),
        ),
        Preset(
            name = "Cabin Fire", blurb = "Fire inside, rain outside",
            layers = listOf(
                PresetLayer("fire", null, 0.55f),
                PresetLayer("rain", "below", 0.30f),
            ),
        ),
        Preset(
            name = "Energy Core", blurb = "Beta pulses, hiss and engine drive",
            layers = listOf(
                PresetLayer("binBeta", null, 0.45f),
                PresetLayer("whitenoise", null, 0.30f),
                PresetLayer("thruster", null, 0.20f),
            ),
        ),
        Preset(
            name = "Ignition", blurb = "Reactor hum under a fast pulse",
            layers = listOf(
                PresetLayer("reactorHum", null, 0.40f),
                PresetLayer("binBeta", null, 0.35f),
                PresetLayer("pinknoise", null, 0.25f),
            ),
        ),
    )
}
