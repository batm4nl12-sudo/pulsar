package io.github.probably_oxy.drift.data

/**
 * The master sound catalogue: every IN APP sound, ported from
 * sounds/CATALOGUE.md and the per-sound LICENSE.txt files.
 * res/raw holds the audio; this holds everything else.
 *
 * [Sound.gainTrim] values below were measured 2026-07-24 via EBU R128
 * (`ffmpeg -af ebur128`) on the shipped res/raw files, averaged per sound
 * across segments, then scaled to a common -19.5 LUFS target (attenuation
 * only, except interstellarplasma which is capped at +2 dB boost to avoid
 * amplifying its already-wide dynamic range into clipping — see GitHub #9;
 * it still runs ~2.5 dB under target and needs a proper two-pass loudnorm
 * re-encode to close the gap). Re-measure and update if a sound is re-sourced.
 *
 * Exception: marswind and lifesupport were re-encoded 2026-12-01 (GitHub #10)
 * and are levelled by their AUDIBLE band (`highpass=f=150,ebur128`), not
 * full-band LUFS: both are mostly low hum phone speakers can't play, so
 * full-band LUFS over-reports how loud they sound. Don't re-trim them from a
 * full-band measurement — see their entries below.
 *
 * 2026-12-14: the later additions were levelled on the same scale, in two passes.
 * Brainwave bands (and their isochronic stand-ins): matched to the other sounds
 * on the rendered stereo output (trim 1.4). Reactor Hum: levelled by its audible
 * band like Mars Wind and Life Support (1.75). Noise beds: matched to rain and
 * brook by a loudness model instead of by RMS, so equal slider positions sound
 * equally loud (white 2.1, pink 1.55, brown 1.65). The isochronic files use a
 * 440 Hz carrier so the pulses still carry on a phone speaker. Preset volumes
 * assume these trims, so re-balance PresetLibrary after changing one.
 *
 * 0.6.18-pulsar: six synthesised soundscapes (ocean, leaves, birds, gulls, cafe,
 * cups). The continuous beds (ocean 1.69, leaves 1.86, cafe 1.73) are levelled like the
 * noise beds, by a blend of loudness-model parity and LUFS parity. The sparse
 * event sounds (birds, gulls, cups) are stored at their final level (trim 1):
 * birds and gulls to a momentary peak of -13 LUFS like thunder, cups by sample
 * peak (-3.5 dBFS), since a 40 ms clink hardly registers in a 400 ms window.
 *
 * 0.6.22-pulsar: Pulsar, three synthesised neutron-star pulse trains as the variants
 * SLOW (0.75 Hz), VELA (11 Hz) and CRAB (30 Hz). Each variant is its own seamless loop of
 * a whole number of pulse periods (48.1 s, 44.7 s, 43.8 s). The loudness model levelled
 * all three to about the level of the other sounds at full slider, so they are stored at
 * their final level (trim 1).
 *
 * 0.6.24-pulsar: BUSY / NORM / RARE for the sounds that come and go in nature: Fireplace,
 * Wind, Leaves and Crickets, plus the missing NORM for Thruster. BUSY is the default and
 * means no gaps, which is how these sounds always played, so the built-in mixes and the
 * saved ones (they name no variant for these sounds) sound exactly as before. NORM and RARE
 * add a random silence between clips; each sound has its own lengths, chosen so that NORM
 * plays about two thirds of the time and RARE about a third. The steady beds (Brook, Rain,
 * Ocean, Cafe, the noises and hums) get none: a silence there would sound like a dropout.
 *
 * 0.6.28-pulsar: Pages, six synthesised clips of single events (page turns, a double flip,
 * paper being shifted), for listening to a voice with a quiet room behind it. It plays like
 * Cups: BUSY / NORM / RARE with the same gaps, NORM by default. Every event starts at least
 * 1.8 s after the start of its clip (after a break the mixer fades a clip in over 1.5 s) and
 * ends at least 4.5 s before the end (the last 4.5 s of a clip fade out), so none is cut.
 * Stored at its final level (trim 1): the loudest page turn peaks at -6 dBFS and reaches
 * about -22 LUFS momentary, a little under birds and gulls, since a page is a softer sound
 * than a call. Paper itself is made of many tiny clicks, so each turn is a dense run of short
 * damped clicks (rising while the page lifts, densest as it swishes through the air), a band
 * of noise that sweeps upward, and a low thump when the page lands, in a small room.
 */
object Catalogue {

    private val muges = LicenseInfo(
        license = License.CC0,
        author = "Muges",
        url = "https://github.com/Muges/ambientsounds",
    )

    private val original = LicenseInfo(license = License.ORIGINAL)

    private val xkeril = LicenseInfo(
        license = License.CC0,
        author = "xkeril",
        url = "https://freesound.org/people/xkeril/sounds/609895/",
    )

    private val sanderboah = LicenseInfo(
        license = License.CC0,
        author = "Sanderboah",
        url = "https://freesound.org/people/Sanderboah/sounds/803852/",
    )

    private val bia12 = LicenseInfo(
        license = License.CC0,
        author = "Bia12",
        url = "https://freesound.org/people/Bia12/sounds/583754/",
    )

    private val fireBlend = LicenseInfo(
        license = License.CC0,
        author = "silencyo & PagDev (Freesound & OpenGameArt)",
    )

    private val wolfgang = LicenseInfo(
        license = License.CC0,
        author = "Wolfgang_ (OpenGameArt)",
        url = "https://opengameart.org/content/crickets-ambient-noise-loopable",
    )

    val sounds: List<Sound> = listOf(

        // ── REC: planetside ──────────────────────────────────────────────
        Sound(
            id = "rain", name = "Rain", description = "Forest rain",
            type = SoundType.REC, license = muges, segmentCount = 3,
            variants = listOf(
                Variant("openair", "AIR"),
                Variant("ondeck", "DECK"),
                Variant("below", "HULL"),
                Variant("distant", "FAR"),
            ),
            defaultVariantId = "openair",
            gainTrim = 0.750f, // measured -17.0 LUFS avg
        ),
        Sound(
            id = "brook", name = "Brook", description = "Flowing stream",
            type = SoundType.REC, license = bia12, segmentCount = 2,
            // measured -19.45 LUFS avg — already on target, no trim needed
        ),
        Sound(
            id = "ocean", name = "Ocean Waves", description = "Surf washing up a beach",
            type = SoundType.REC, license = original, segmentCount = 3,
            gainTrim = 1.69f, // synthesised; blend of loudness-model and LUFS parity
        ),
        Sound(
            id = "gulls", name = "Seagulls", description = "Gulls calling over the shore",
            type = SoundType.REC, license = original, segmentCount = 4,
            variants = listOf(
                Variant(
                    "busy", "BUSY", kind = VariantKind.FREQUENCY,
                    minGapMs = 0L, maxGapMs = 0L,
                ),
                Variant(
                    "normal", "NORM", kind = VariantKind.FREQUENCY,
                    minGapMs = 8_000L, maxGapMs = 25_000L,
                ),
                Variant(
                    "rare", "RARE", kind = VariantKind.FREQUENCY,
                    minGapMs = 20_000L, maxGapMs = 90_000L,
                ),
            ),
            defaultVariantId = "normal",
        ),
        Sound(
            id = "fire", name = "Fireplace", description = "Crackling fire",
            type = SoundType.REC, license = fireBlend, segmentCount = 4,
            variants = listOf(
                Variant(
                    "busy", "BUSY", kind = VariantKind.FREQUENCY,
                    minGapMs = 0L, maxGapMs = 0L,
                ),
                Variant(
                    "normal", "NORM", kind = VariantKind.FREQUENCY,
                    minGapMs = 6_000L, maxGapMs = 20_000L,
                ),
                Variant(
                    "rare", "RARE", kind = VariantKind.FREQUENCY,
                    minGapMs = 20_000L, maxGapMs = 70_000L,
                ),
            ),
            defaultVariantId = "busy",
            gainTrim = 1.076f, // measured -20.15 LUFS avg (seg 3 alone is -17.7, an outlier)
        ),
        Sound(
            id = "wind", name = "Wind", description = "Forest wind",
            type = SoundType.REC, license = muges, segmentCount = 3,
            variants = listOf(
                Variant(
                    "busy", "BUSY", kind = VariantKind.FREQUENCY,
                    minGapMs = 0L, maxGapMs = 0L,
                ),
                Variant(
                    "normal", "NORM", kind = VariantKind.FREQUENCY,
                    minGapMs = 8_000L, maxGapMs = 25_000L,
                ),
                Variant(
                    "rare", "RARE", kind = VariantKind.FREQUENCY,
                    minGapMs = 20_000L, maxGapMs = 90_000L,
                ),
            ),
            defaultVariantId = "busy",
            gainTrim = 0.947f, // measured -19.03 LUFS avg
        ),
        Sound(
            id = "leaves", name = "Leaves", description = "Leaves rustling in a light breeze",
            type = SoundType.REC, license = original, segmentCount = 3,
            variants = listOf(
                Variant(
                    "busy", "BUSY", kind = VariantKind.FREQUENCY,
                    minGapMs = 0L, maxGapMs = 0L,
                ),
                Variant(
                    "normal", "NORM", kind = VariantKind.FREQUENCY,
                    minGapMs = 8_000L, maxGapMs = 25_000L,
                ),
                Variant(
                    "rare", "RARE", kind = VariantKind.FREQUENCY,
                    minGapMs = 20_000L, maxGapMs = 90_000L,
                ),
            ),
            defaultVariantId = "busy",
            gainTrim = 1.86f, // synthesised; blend of loudness-model and LUFS parity
        ),
        Sound(
            id = "birds", name = "Birdsong", description = "Songbirds in the morning",
            type = SoundType.REC, license = original, segmentCount = 4,
            variants = listOf(
                Variant(
                    "busy", "BUSY", kind = VariantKind.FREQUENCY,
                    minGapMs = 0L, maxGapMs = 0L,
                ),
                Variant(
                    "normal", "NORM", kind = VariantKind.FREQUENCY,
                    minGapMs = 8_000L, maxGapMs = 25_000L,
                ),
                Variant(
                    "rare", "RARE", kind = VariantKind.FREQUENCY,
                    minGapMs = 20_000L, maxGapMs = 90_000L,
                ),
            ),
            defaultVariantId = "normal",
        ),
        Sound(
            id = "crickets", name = "Crickets", description = "Night insect chorus",
            type = SoundType.REC, license = wolfgang, segmentCount = 1,
            variants = listOf(
                Variant(
                    "busy", "BUSY", kind = VariantKind.FREQUENCY,
                    minGapMs = 0L, maxGapMs = 0L,
                ),
                Variant(
                    "normal", "NORM", kind = VariantKind.FREQUENCY,
                    minGapMs = 4_000L, maxGapMs = 12_000L,
                ),
                Variant(
                    "rare", "RARE", kind = VariantKind.FREQUENCY,
                    minGapMs = 12_000L, maxGapMs = 40_000L,
                ),
            ),
            defaultVariantId = "busy",
            gainTrim = 0.944f, // measured -19.0 LUFS
        ),
        Sound(
            id = "thunder", name = "Thunder", description = "Distant storm claps",
            type = SoundType.REC,
            license = LicenseInfo(
                license = License.CC0,
                author = "elmoustachio & onionbob (Freesound)",
                url = "https://freesound.org",
            ),
            segmentCount = 4,
            variants = listOf(
                Variant("busy", "BUSY", kind = VariantKind.FREQUENCY),
                Variant(
                    "normal", "NORM", kind = VariantKind.FREQUENCY,
                    minGapMs = 8_000L, maxGapMs = 25_000L,
                ),
                Variant(
                    "rare", "RARE", kind = VariantKind.FREQUENCY,
                    minGapMs = 20_000L, maxGapMs = 90_000L,
                ),
            ),
            defaultVariantId = "busy",
            gainTrim = 0.803f, // measured -17.6 LUFS avg
        ),

        // -- SYN: indoor ----------------------------------------------
        Sound(
            id = "cafe", name = "Cafe", description = "Murmur of voices in a quiet room",
            type = SoundType.REC, license = original, segmentCount = 3,
            gainTrim = 1.73f, // synthesised; blend of loudness-model and LUFS parity
        ),
        Sound(
            id = "cups", name = "Cups", description = "Cups, saucers and spoons clinking",
            type = SoundType.REC, license = original, segmentCount = 4,
            variants = listOf(
                Variant(
                    "busy", "BUSY", kind = VariantKind.FREQUENCY,
                    minGapMs = 0L, maxGapMs = 0L,
                ),
                Variant(
                    "normal", "NORM", kind = VariantKind.FREQUENCY,
                    minGapMs = 8_000L, maxGapMs = 25_000L,
                ),
                Variant(
                    "rare", "RARE", kind = VariantKind.FREQUENCY,
                    minGapMs = 20_000L, maxGapMs = 90_000L,
                ),
            ),
            defaultVariantId = "normal",
        ),

        Sound(
            id = "pages", name = "Pages", description = "Pages turning in a quiet room",
            type = SoundType.REC, license = original, segmentCount = 6,
            variants = listOf(
                Variant(
                    "busy", "BUSY", kind = VariantKind.FREQUENCY,
                    minGapMs = 0L, maxGapMs = 0L,
                ),
                Variant(
                    "normal", "NORM", kind = VariantKind.FREQUENCY,
                    minGapMs = 8_000L, maxGapMs = 25_000L,
                ),
                Variant(
                    "rare", "RARE", kind = VariantKind.FREQUENCY,
                    minGapMs = 20_000L, maxGapMs = 90_000L,
                ),
            ),
            defaultVariantId = "normal",
            // 0.6.28-pulsar: synthesised, stored at its final level (see the note at the top)
        ),

        // ── REC: space ───────────────────────────────────────────────────
        Sound(
            id = "interstellarplasma", name = "Interstellar Plasma",
            description = "Voyager 1 plasma waves",
            type = SoundType.REC,
            license = LicenseInfo(
                license = License.PUBLIC_DOMAIN,
                author = "NASA / JPL",
                url = "https://www.nasa.gov/solar-system/nasas-voyager-1-spacecraft-discovers-strange-and-threatening-sounds-of-interstellar-space/",
            ),
            segmentCount = 2,
            variants = listOf(Variant("raw"), Variant("drift")),
            defaultVariantId = "raw",
            // measured -22.6 LUFS — capped at +2 dB boost to avoid amplifying its
            // wide dynamic range (LRA ~10-12 LU) into clipping; still ~2.5 dB
            // under target. Needs a two-pass loudnorm re-encode to fully close.
            gainTrim = 1.259f,
        ),
        Sound(
            id = "pulsar", name = "Pulsar",
            description = "Spinning neutron stars. SLOW 0.75 Hz, VELA 11 Hz, CRAB 30 Hz",
            type = SoundType.REC, license = original, segmentCount = 1,
            // Pulse trains at the real spin periods of PSR B1919+21 (1.337 s), the Vela
            // pulsar (89 ms) and the Crab pulsar (34 ms). Each variant is its own file
            // (see AudioFiles.variantSegments), so changing it swaps the layer.
            variants = listOf(
                Variant("slow", "SLOW", kind = VariantKind.SOURCE),
                Variant("vela", "VELA", kind = VariantKind.SOURCE),
                Variant("crab", "CRAB", kind = VariantKind.SOURCE),
            ),
            defaultVariantId = "slow",
            gainTrim = 1f, // the level of each variant is baked into its file
        ),
        Sound(
            id = "marswind", name = "Mars Wind",
            description = "InSight lander recording",
            type = SoundType.REC,
            license = LicenseInfo(
                license = License.PUBLIC_DOMAIN,
                author = "NASA / JPL-Caltech",
                url = "https://www.nasa.gov/solar-system/nasa-insight-lander-detects-stunning-meteoroid-impact-on-mars/",
            ),
            segmentCount = 3,
            // Re-encoded 2026-12-01 (GitHub #10: still needed +6 dB user trim on
            // top of the old +3 dB gainTrim): highpass 200 + fixed +19.5 dB into a
            // -1.5 dBFS limiter instead of loudnorm (whose true-peak guard capped
            // it). Audible band (>150Hz) now -20.8 LUFS, the loud end of the
            // catalogue (cluster ~-21.5); full-band -16.7 is NOT the number to
            // level by. Recipe and numbers: tools/process_audio.sh,
            // sounds/marswind/notes.md. Old saved user trims are reset once
            // (SoundLibrary.RESET_TRIMS) so they don't stack on the louder file.
            gainTrim = 1f,
        ),
        Sound(
            id = "lifesupport", name = "Life Support",
            description = "Vents and machinery humming below decks",
            type = SoundType.REC, license = xkeril, segmentCount = 3,
            // Re-encoded 2026-12-01 (GitHub #10) with highpass 150 ahead of
            // loudnorm: audible band (>150Hz) -24.8 → -20.8 LUFS. Full-band
            // (~-18.9) would suggest attenuating; don't — see the header note.
            gainTrim = 1f,
        ),
        Sound(
            id = "thruster", name = "Thruster", description = "Ship engine roar",
            type = SoundType.REC, license = sanderboah, segmentCount = 3,
            variants = listOf(
                Variant("busy", "BUSY", kind = VariantKind.FREQUENCY),
                Variant(
                    "normal", "NORM", kind = VariantKind.FREQUENCY,
                    minGapMs = 6_000L, maxGapMs = 22_000L,
                ),
                Variant(
                    "rare", "RARE", kind = VariantKind.FREQUENCY,
                    minGapMs = 15_000L, maxGapMs = 60_000L,
                ),
            ),
            defaultVariantId = "busy",
            gainTrim = 0.844f, // measured -18.03 LUFS avg
        ),
        Sound(
            id = "spaceWhale", name = "Space Whale",
            description = "Something vast nearby",
            type = SoundType.REC,
            license = LicenseInfo(
                license = License.PUBLIC_DOMAIN,
                author = "NOAA / NPS / MBARI",
                url = "https://archive.org/details/WhaleSong_928",
            ),
            segmentCount = 3,
            variants = listOf(
                Variant(
                    "busy", "BUSY", kind = VariantKind.FREQUENCY,
                    minGapMs = 0L, maxGapMs = 0L,
                ),
                Variant(
                    "normal", "NORM", kind = VariantKind.FREQUENCY,
                    minGapMs = 10_000L, maxGapMs = 40_000L,
                ),
                Variant(
                    "rare", "RARE", kind = VariantKind.FREQUENCY,
                    minGapMs = 45_000L, maxGapMs = 120_000L,
                ),
            ),
            defaultVariantId = "normal",
            gainTrim = 0.794f, // measured -17.5 LUFS avg
        ),
        // -- SYN: noise beds -------------------------------------------
        Sound(
            id = "whitenoise", name = "White Noise",
            description = "Flat full-spectrum hiss",
            type = SoundType.REC, license = LicenseInfo(license = License.ORIGINAL),
            segmentCount = 2,
            gainTrim = 2.1f,
        ),
        Sound(
            id = "pinknoise", name = "Pink Noise",
            description = "Softer, tilted toward the low end",
            type = SoundType.REC, license = LicenseInfo(license = License.ORIGINAL),
            segmentCount = 2,
            gainTrim = 1.55f,
        ),
        Sound(
            id = "brownnoise", name = "Brown Noise",
            description = "Deep rumble, no high hiss",
            type = SoundType.REC, license = LicenseInfo(license = License.ORIGINAL),
            segmentCount = 2,
            gainTrim = 1.65f,
        ),
        Sound(
            id = "reactorHum", name = "Reactor Hum",
            description = "Warm, slowly pulsing low drone. A steady bed for any mix.",
            type = SoundType.SYN, license = LicenseInfo(license = License.ORIGINAL),
            segmentCount = 1,
            gainTrim = 1.75f,
        ),
        Sound(
            id = "binDelta", name = "Delta · Deep sleep",
            description = "Deep, dreamless sleep and recovery · 2 Hz. Binaural on headphones, isochronic pulses on speakers.",
            type = SoundType.SYN, license = LicenseInfo(license = License.ORIGINAL),
            segmentCount = 1,
            gainTrim = 1.4f,
        ),
        Sound(
            id = "binTheta", name = "Theta · Meditation",
            description = "Meditation and the drift into sleep · 6 Hz. Binaural on headphones, isochronic pulses on speakers.",
            type = SoundType.SYN, license = LicenseInfo(license = License.ORIGINAL),
            segmentCount = 1,
            gainTrim = 1.4f,
        ),
        Sound(
            id = "binAlpha", name = "Alpha · Relaxation",
            description = "Calm, relaxed and creative state · 10 Hz. Binaural on headphones, isochronic pulses on speakers.",
            type = SoundType.SYN, license = LicenseInfo(license = License.ORIGINAL),
            segmentCount = 1,
            gainTrim = 1.4f,
        ),
        Sound(
            id = "binBeta", name = "Beta · Focus",
            description = "Focus, study and active thinking · 20 Hz. Binaural on headphones, isochronic pulses on speakers.",
            type = SoundType.SYN, license = LicenseInfo(license = License.ORIGINAL),
            segmentCount = 1,
            gainTrim = 1.4f,
        ),
        Sound(
            id = "binGamma", name = "Gamma · Alertness",
            description = "Peak alertness and mental effort · 40 Hz. Binaural on headphones, isochronic pulses on speakers.",
            type = SoundType.SYN, license = LicenseInfo(license = License.ORIGINAL),
            segmentCount = 1,
            gainTrim = 1.4f,
        ),

    )

    fun byId(id: String): Sound? = sounds.find { it.id == id }
}
