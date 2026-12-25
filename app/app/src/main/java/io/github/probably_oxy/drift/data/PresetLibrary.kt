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
 * Levelled 2026-12-14 (two passes): every preset sits at about the same perceived
 * loudness (within roughly a dB), estimated with a loudness model on the mixed
 * output for headphones and for the phone speaker. The low, hum-heavy mixes
 * (Drift Orbit, Zero Gravity) are lifted a little more, since deep tones sound
 * quieter than their level suggests. None of them reaches the limiter, and the
 * sounds added later (noise beds, Reactor Hum, brainwave bands) take part in the
 * older mixes too. Volumes are relative to each sound's gainTrim in Catalogue.
 *
 * Neutron Star (0.6.22) is levelled the same way and sits a little under the middle,
 * like the other space mixes (the hum underneath counts for less than its level says).
 *
 * Listening Room (0.6.28-pulsar) is the one mix that is quiet on purpose: it is a bed under a
 * voice (a podcast, an audiobook), about 9 dB below the others (-32 LUFS against about -23).
 * It is mostly brown noise with a little pink: speech falls away steeply above 1 kHz and pink
 * noise does not, so pink at the same loudness covers the s and sh of a voice. Measured with
 * a voice at -16 LUFS, the quietest band between 250 Hz and 5.8 kHz stays 4.9 dB above this
 * bed, against 1.5 dB above a pink bed of the same loudness. The page turns are RARE (about
 * one a minute) and about 12 dB above the bed in the 2-4 kHz band where they live. Raise the
 * layers in the mixer if the bed is too faint where you listen.
 */
object PresetLibrary {
    val builtIn: List<Preset> = listOf(
        Preset(
            name = "Hull Storm", blurb = "Rain below decks, reactor hum",
            layers = listOf(
                PresetLayer("rain", "below", 0.47f),
                PresetLayer("wind", null, 0.22f),
                PresetLayer("reactorHum", null, 0.13f),
            ),
        ),
        Preset(
            name = "Planetfall", blurb = "Wind over water, Theta calm (headphones)",
            layers = listOf(
                PresetLayer("wind", null, 0.22f),
                PresetLayer("brook", null, 0.47f),
                PresetLayer("binTheta", null, 0.15f),
            ),
        ),
        Preset(
            name = "Contact", blurb = "Something vast nearby, reactor hum",
            layers = listOf(
                PresetLayer("spaceWhale", "normal", 0.78f),
                PresetLayer("interstellarplasma", "raw", 0.55f),
                PresetLayer("reactorHum", null, 0.17f),
            ),
        ),
        Preset(
            name = "Green Sector", blurb = "Stream at midday, birdsong, Alpha calm (headphones)",
            layers = listOf(
                PresetLayer("brook", null, 0.38f),
                PresetLayer("rain", "openair", 0.33f),
                PresetLayer("birds", "normal", 0.25f),
                PresetLayer("binAlpha", null, 0.14f),
            ),
        ),
        Preset(
            name = "Canopy Dark", blurb = "Rain on the hull, brown rumble",
            layers = listOf(
                PresetLayer("rain", "below", 0.38f),
                PresetLayer("brook", null, 0.30f),
                PresetLayer("brownnoise", null, 0.19f),
            ),
        ),
        Preset(
            name = "Drift Orbit", blurb = "Mars wind, vents, Theta drift (headphones)",
            layers = listOf(
                PresetLayer("marswind", null, 0.47f),
                PresetLayer("lifesupport", null, 0.53f),
                PresetLayer("binTheta", null, 0.25f),
            ),
        ),
        Preset(
            name = "Atmospheric Cruise", blurb = "Engine roar, vents, pink hush",
            layers = listOf(
                PresetLayer("thruster", null, 0.39f),
                PresetLayer("lifesupport", null, 0.45f),
                PresetLayer("pinknoise", null, 0.24f),
            ),
        ),
        Preset(
            name = "Deep Sleep", blurb = "Brown rumble, Delta waves (headphones)",
            layers = listOf(
                PresetLayer("brownnoise", null, 0.46f),
                PresetLayer("binDelta", null, 0.22f),
                PresetLayer("rain", "below", 0.14f),
            ),
        ),
        Preset(
            name = "Focus Field", blurb = "Pink noise and Beta waves (headphones)",
            layers = listOf(
                PresetLayer("pinknoise", null, 0.47f),
                PresetLayer("binBeta", null, 0.23f),
            ),
        ),
        Preset(
            name = "Zero Gravity", blurb = "Alpha calm, vents humming (headphones)",
            layers = listOf(
                PresetLayer("binAlpha", null, 0.49f),
                PresetLayer("lifesupport", null, 0.46f),
                PresetLayer("marswind", null, 0.30f),
            ),
        ),
        Preset(
            name = "Meditation Deck", blurb = "Theta waves over a quiet stream (headphones)",
            layers = listOf(
                PresetLayer("binTheta", null, 0.34f),
                PresetLayer("brook", null, 0.32f),
                PresetLayer("pinknoise", null, 0.27f),
            ),
        ),
        Preset(
            name = "Peak Signal", blurb = "White noise and Gamma waves (headphones)",
            layers = listOf(
                PresetLayer("whitenoise", null, 0.36f),
                PresetLayer("binGamma", null, 0.28f),
            ),
        ),
        Preset(
            name = "Night Watch", blurb = "Crickets, embers, Alpha calm (headphones)",
            layers = listOf(
                PresetLayer("crickets", null, 0.33f),
                PresetLayer("fire", null, 0.28f),
                PresetLayer("brownnoise", null, 0.32f),
                PresetLayer("binAlpha", null, 0.14f),
            ),
        ),
        Preset(
            name = "Storm Front", blurb = "Thunder over heavy rain, brown rumble",
            layers = listOf(
                PresetLayer("thunder", "normal", 0.29f),
                PresetLayer("rain", "openair", 0.40f),
                PresetLayer("wind", null, 0.17f),
                PresetLayer("brownnoise", null, 0.18f),
            ),
        ),
        Preset(
            name = "Cabin Fire", blurb = "Fire inside, rain outside, Theta (headphones)",
            layers = listOf(
                PresetLayer("fire", null, 0.47f),
                PresetLayer("rain", "below", 0.27f),
                PresetLayer("binTheta", null, 0.12f),
            ),
        ),
        Preset(
            name = "Energy Core", blurb = "Beta pulses, hiss, engine and reactor",
            layers = listOf(
                PresetLayer("binBeta", null, 0.32f),
                PresetLayer("whitenoise", null, 0.28f),
                PresetLayer("thruster", null, 0.21f),
                PresetLayer("reactorHum", null, 0.19f),
            ),
        ),
        Preset(
            name = "Ignition", blurb = "Reactor hum under a fast pulse",
            layers = listOf(
                PresetLayer("reactorHum", null, 0.27f),
                PresetLayer("binBeta", null, 0.30f),
                PresetLayer("pinknoise", null, 0.37f),
            ),
        ),
        Preset(
            name = "Neutron Star", blurb = "Pulsar ticking in the dark, low hum",
            layers = listOf(
                PresetLayer("pulsar", "slow", 0.45f),
                PresetLayer("lifesupport", null, 0.55f),
                PresetLayer("brownnoise", null, 0.24f),
            ),
        ),
        Preset(
            name = "Listening Room", blurb = "Soft hush under a voice, pages now and then",
            layers = listOf(
                PresetLayer("brownnoise", null, 0.15f),
                PresetLayer("pinknoise", null, 0.09f),
                PresetLayer("pages", "rare", 0.32f),
            ),
        ),
    )
}
