package io.github.probably_oxy.drift.audio

import android.net.Uri
import androidx.media3.datasource.RawResourceDataSource
import io.github.probably_oxy.drift.R
import io.github.probably_oxy.drift.data.Sound
import io.github.probably_oxy.drift.data.SoundLibrary

/**
 * The single place that ties [Sound] ids to playable audio: built-in sounds to
 * their res/raw resources, user imports to their copied files (via
 * [SoundLibrary]). Kept apart from the pure-data [io.github.probably_oxy.drift.data]
 * package so that R.raw (an Android-generated reference) never leaks into the
 * catalogue model. The engine asks here for a sound's [FileSoundSource].
 *
 * SYN sounds have no files yet, so they are simply absent from the map and
 * [segmentsFor] returns null for them.
 */
object AudioFiles {
    /** True only in headphone mode (set by the service): binaural tones need it. */
    @Volatile var headphones: Boolean = false

    /** Speaker/stereo stand-ins: isochronic pulses of the same band. */
    private val speakerAlt: Map<String, List<Int>> = mapOf(
        "binDelta" to listOf(R.raw.aud_isodelta_0),
        "binTheta" to listOf(R.raw.aud_isotheta_0),
        "binAlpha" to listOf(R.raw.aud_isoalpha_0),
        "binBeta" to listOf(R.raw.aud_isobeta20_0),
        "binGamma" to listOf(R.raw.aud_isogamma_0),
    )


    /**
     * Sounds whose variants are different recordings (VariantKind.SOURCE):
     * sound id -> variant id -> ordered R.raw resource ids, one per segment.
     * [sourceFor] picks the files by variant, so these sounds are not in [segments].
     */
    private val variantSegments: Map<String, Map<String, List<Int>>> = mapOf(
        "pulsar" to mapOf(
            "slow" to listOf(R.raw.aud_pulsar_0),
            "vela" to listOf(R.raw.aud_pulsar_1),
            "crab" to listOf(R.raw.aud_pulsar_2),
        ),
    )

    /** id -> ordered R.raw resource ids, one per segment. */
    private val segments: Map<String, List<Int>> = mapOf(
        "rain" to listOf(R.raw.aud_rain_0, R.raw.aud_rain_1, R.raw.aud_rain_2),
        "brook" to listOf(R.raw.aud_brook_0, R.raw.aud_brook_1),
        "fire" to listOf(R.raw.aud_fire_0, R.raw.aud_fire_1, R.raw.aud_fire_2, R.raw.aud_fire_3),
        "wind" to listOf(R.raw.aud_wind_0, R.raw.aud_wind_1, R.raw.aud_wind_2),
        "crickets" to listOf(R.raw.aud_crickets_0),
        "thunder" to listOf(
            R.raw.aud_thunder_0,
            R.raw.aud_thunder_1,
            R.raw.aud_thunder_2,
            R.raw.aud_thunder_3,
        ),
        // segment 2 dropped: shipped silent in v0.3.1 (process_audio.sh's -ss/-i
        // ordering bug, fixed; original source is lost so it can't be regenerated)
        "interstellarplasma" to listOf(
            R.raw.aud_interstellarplasma_0,
            R.raw.aud_interstellarplasma_1,
        ),
        "marswind" to listOf(R.raw.aud_marswind_0, R.raw.aud_marswind_1, R.raw.aud_marswind_2),
        "lifesupport" to listOf(
            R.raw.aud_lifesupport_0,
            R.raw.aud_lifesupport_1,
            R.raw.aud_lifesupport_2,
        ),
        "spaceWhale" to listOf(R.raw.aud_spacewhale_0, R.raw.aud_spacewhale_1, R.raw.aud_spacewhale_2),
        "thruster" to listOf(R.raw.aud_thruster_0, R.raw.aud_thruster_1, R.raw.aud_thruster_2),        "whitenoise" to listOf(R.raw.aud_whitenoise_0, R.raw.aud_whitenoise_1),
        "pinknoise" to listOf(R.raw.aud_pinknoise_0, R.raw.aud_pinknoise_1),
        "brownnoise" to listOf(R.raw.aud_brownnoise_0, R.raw.aud_brownnoise_1),
        "binDelta" to listOf(R.raw.aud_bindelta_0),
        "binTheta" to listOf(R.raw.aud_bintheta_0),
        "binAlpha" to listOf(R.raw.aud_binalpha_0),
        "binBeta" to listOf(R.raw.aud_binbeta_0),
        "binGamma" to listOf(R.raw.aud_bingamma_0),
        "isoBeta" to listOf(R.raw.aud_isobeta_0),
        "reactorHum" to listOf(R.raw.aud_reactorhum_0),
        "ocean" to listOf(R.raw.aud_ocean_0, R.raw.aud_ocean_1, R.raw.aud_ocean_2),
        "leaves" to listOf(R.raw.aud_leaves_0, R.raw.aud_leaves_1, R.raw.aud_leaves_2),
        "birds" to listOf(R.raw.aud_birds_0, R.raw.aud_birds_1, R.raw.aud_birds_2, R.raw.aud_birds_3),
        "gulls" to listOf(R.raw.aud_gulls_0, R.raw.aud_gulls_1, R.raw.aud_gulls_2, R.raw.aud_gulls_3),
        "cafe" to listOf(R.raw.aud_cafe_0, R.raw.aud_cafe_1, R.raw.aud_cafe_2),
        "cups" to listOf(R.raw.aud_cups_0, R.raw.aud_cups_1, R.raw.aud_cups_2, R.raw.aud_cups_3),
        "pages" to listOf(
            R.raw.aud_pages_0, R.raw.aud_pages_1, R.raw.aud_pages_2,
            R.raw.aud_pages_3, R.raw.aud_pages_4, R.raw.aud_pages_5,
        ),

    )

    /** True for sounds that actually have audio to play (built-in or imported). */
    fun isPlayable(sound: Sound): Boolean =
        segments.containsKey(sound.id) || variantSegments.containsKey(sound.id) ||
            SoundLibrary.customById(sound.id) != null

    /**
     * Build a [FileSoundSource] for [sound], or null if it has no audio files
     * (e.g. a SYN sound, or an import that has since been deleted). For a sound whose
     * variants are different files (VariantKind.SOURCE) [variantId] picks the files;
     * null or an unknown id means the sound's default variant.
     */
    fun sourceFor(sound: Sound, variantId: String? = null): FileSoundSource? {
        variantSegments[sound.id]?.let { perVariant ->
            val picked = variantId?.takeIf { v -> sound.variants.any { it.id == v } } ?: sound.defaultVariantId
            val resIds = picked?.let { perVariant[it] } ?: return null
            return FileSoundSource(
                sound,
                resIds.map { Segment(RawResourceDataSource.buildRawResourceUri(it).toString()) },
            ).also { it.variantId = picked }
        }
        segments[sound.id]?.let { builtIn ->
            val resIds = if (!headphones) (speakerAlt[sound.id] ?: builtIn) else builtIn
            return FileSoundSource(
                sound,
                resIds.map { Segment(RawResourceDataSource.buildRawResourceUri(it).toString()) },
            )
        }
        val custom = SoundLibrary.customById(sound.id) ?: return null
        return FileSoundSource(
            sound,
            custom.segments.map {
                Segment(Uri.fromFile(SoundLibrary.fileFor(custom, it.file)).toString(), it.startMs, it.endMs)
            },
        )
    }
}
