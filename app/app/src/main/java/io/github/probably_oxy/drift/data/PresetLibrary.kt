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
 *
 * Levelled 2026-12-14: every preset sits at the same perceived loudness (within
 * about half a dB, measured on the mixed output for headphones and for the phone
 * speaker), none of them reaches the limiter, and the sounds added later (noise
 * beds, Reactor Hum, brainwave bands) now take part in the older mixes too.
 * Volumes are relative to each sound's gainTrim in Catalogue.
 */
object PresetLibrary {
    val builtIn: List<Preset> = listOf(
        Preset(
            name = "Hull Storm", blurb = "Rain below decks, reactor hum",
            layers = listOf(
                PresetLayer("rain", "below", 0.49f),
                PresetLayer("wind", null, 0.23f),
                PresetLayer("reactorHum", null, 0.13f),
            ),
        ),
        Preset(
            name = "Planetfall", blurb = "Wind over water, Theta calm (headphones)",
            layers = listOf(
                PresetLayer("wind", null, 0.23f),
                PresetLayer("brook", null, 0.48f),
                PresetLayer("binTheta", null, 0.14f),
            ),
        ),
        Preset(
            name = "Contact", blurb = "Something vast nearby, reactor hum",
            layers = listOf(
                PresetLayer("spaceWhale", "normal", 0.70f),
                PresetLayer("interstellarplasma", "raw", 0.49f),
                PresetLayer("reactorHum", null, 0.15f),
            ),
        ),
        Preset(
            name = "Green Sector", blurb = "Stream at midday, Alpha calm (headphones)",
            layers = listOf(
                PresetLayer("brook", null, 0.39f),
                PresetLayer("rain", "openair", 0.34f),
                PresetLayer("binAlpha", null, 0.13f),
            ),
        ),
        Preset(
            name = "Canopy Dark", blurb = "Rain on the hull, brown rumble",
            layers = listOf(
                PresetLayer("rain", "below", 0.39f),
                PresetLayer("brook", null, 0.31f),
                PresetLayer("brownnoise", null, 0.15f),
            ),
        ),
        Preset(
            name = "Drift Orbit", blurb = "Mars wind, vents, Theta drift (headphones)",
            layers = listOf(
                PresetLayer("marswind", null, 0.37f),
                PresetLayer("lifesupport", null, 0.42f),
                PresetLayer("binTheta", null, 0.18f),
            ),
        ),
        Preset(
            name = "Atmospheric Cruise", blurb = "Engine roar, vents, pink hush",
            layers = listOf(
                PresetLayer("thruster", null, 0.38f),
                PresetLayer("lifesupport", null, 0.44f),
                PresetLayer("pinknoise", null, 0.18f),
            ),
        ),
        Preset(
            name = "Deep Sleep", blurb = "Brown rumble, Delta waves (headphones)",
            layers = listOf(
                PresetLayer("brownnoise", null, 0.35f),
                PresetLayer("binDelta", null, 0.21f),
                PresetLayer("rain", "below", 0.14f),
            ),
        ),
        Preset(
            name = "Focus Field", blurb = "Pink noise and Beta waves (headphones)",
            layers = listOf(
                PresetLayer("pinknoise", null, 0.37f),
                PresetLayer("binBeta", null, 0.22f),
            ),
        ),
        Preset(
            name = "Zero Gravity", blurb = "Alpha calm, vents humming (headphones)",
            layers = listOf(
                PresetLayer("binAlpha", null, 0.37f),
                PresetLayer("lifesupport", null, 0.37f),
                PresetLayer("marswind", null, 0.25f),
            ),
        ),
        Preset(
            name = "Meditation Deck", blurb = "Theta waves over a quiet stream (headphones)",
            layers = listOf(
                PresetLayer("binTheta", null, 0.33f),
                PresetLayer("brook", null, 0.33f),
                PresetLayer("pinknoise", null, 0.22f),
            ),
        ),
        Preset(
            name = "Peak Signal", blurb = "White noise and Gamma waves (headphones)",
            layers = listOf(
                PresetLayer("whitenoise", null, 0.38f),
                PresetLayer("binGamma", null, 0.25f),
            ),
        ),
        Preset(
            name = "Night Watch", blurb = "Crickets, embers, Alpha calm (headphones)",
            layers = listOf(
                PresetLayer("crickets", null, 0.33f),
                PresetLayer("fire", null, 0.28f),
                PresetLayer("brownnoise", null, 0.24f),
                PresetLayer("binAlpha", null, 0.13f),
            ),
        ),
        Preset(
            name = "Storm Front", blurb = "Thunder over heavy rain, brown rumble",
            layers = listOf(
                PresetLayer("thunder", "normal", 0.30f),
                PresetLayer("rain", "openair", 0.41f),
                PresetLayer("wind", null, 0.18f),
                PresetLayer("brownnoise", null, 0.14f),
            ),
        ),
        Preset(
            name = "Cabin Fire", blurb = "Fire inside, rain outside, Theta (headphones)",
            layers = listOf(
                PresetLayer("fire", null, 0.48f),
                PresetLayer("rain", "below", 0.27f),
                PresetLayer("binTheta", null, 0.12f),
            ),
        ),
        Preset(
            name = "Energy Core", blurb = "Beta pulses, hiss, engine and reactor",
            layers = listOf(
                PresetLayer("binBeta", null, 0.30f),
                PresetLayer("whitenoise", null, 0.30f),
                PresetLayer("thruster", null, 0.20f),
                PresetLayer("reactorHum", null, 0.18f),
            ),
        ),
        Preset(
            name = "Ignition", blurb = "Reactor hum under a fast pulse",
            layers = listOf(
                PresetLayer("reactorHum", null, 0.27f),
                PresetLayer("binBeta", null, 0.28f),
                PresetLayer("pinknoise", null, 0.29f),
            ),
        ),
    )
}
