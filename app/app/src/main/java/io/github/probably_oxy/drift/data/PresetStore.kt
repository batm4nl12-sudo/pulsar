package io.github.probably_oxy.drift.data

import android.content.Context
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Persists the user's saved mixes as a JSON file in the app's private storage —
 * the native equivalent of the web app's localStorage[drift_user_presets].
 * Reads/writes are best-effort: a corrupt or missing file yields an empty list
 * rather than crashing.
 */
class PresetStore(context: Context) {

    private val file = File(context.filesDir, "user_presets.json")
    private val deliveredFile = File(context.filesDir, "delivered_mixes.json")

    fun load(): List<Preset> =
        if (file.exists()) {
            runCatching { DriftJson.decodeFromString<List<Preset>>(file.readText()) }
                .getOrDefault(emptyList())
        } else {
            emptyList()
        }

    fun save(presets: List<Preset>) {
        runCatching { file.writeText(DriftJson.encodeToString(presets)) }
    }

    /**
     * The saved mixes, after adding the place mixes ([LocationMixes]) that were not
     * delivered yet. The record of what was delivered is written only once the mixes
     * themselves are on disk, so a failed write is simply retried at the next start.
     */
    fun loadWithPlaceMixes(): List<Preset> {
        val merged = LocationMixes.merge(load(), loadDelivered())
        if (merged.changed) {
            val saved = runCatching { file.writeText(DriftJson.encodeToString(merged.presets)) }.isSuccess
            if (saved) {
                runCatching { deliveredFile.writeText(DriftJson.encodeToString(merged.delivered)) }
            }
        }
        return merged.presets
    }

    private fun loadDelivered(): Map<String, DeliveredMix> =
        if (deliveredFile.exists()) {
            runCatching { DriftJson.decodeFromString<Map<String, DeliveredMix>>(deliveredFile.readText()) }
                .getOrDefault(emptyMap())
        } else {
            emptyMap()
        }

    companion object {
        /** Shared across UI and service so preset JSON round-trips identically. */
        val DriftJson = Json { ignoreUnknownKeys = true }
    }
}
