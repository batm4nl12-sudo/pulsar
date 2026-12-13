package io.github.probably_oxy.drift.data

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import io.github.probably_oxy.drift.R

/** Launcher icon choices; each one is an activity-alias in the manifest. */
object AppIcon {
    class Choice(val id: String, val fg: Int, val bg: Long)

    val choices = listOf(
        Choice("1a", R.drawable.ic_fg_1a, 0xFF070C07), Choice("1b", R.drawable.ic_fg_1b, 0xFF05090D),
        Choice("1c", R.drawable.ic_fg_1c, 0xFF0E0A05), Choice("1d", R.drawable.ic_fg_1d, 0xFF0E0705),
        Choice("6a", R.drawable.ic_fg_6a, 0xFF070C07), Choice("6b", R.drawable.ic_fg_6b, 0xFF05090D),
        Choice("6c", R.drawable.ic_fg_6c, 0xFF0E0A05), Choice("6d", R.drawable.ic_fg_6d, 0xFF0E0705),
    )

    private fun name(context: Context, id: String) =
        ComponentName(context, "io.github.probably_oxy.drift.IconAlias" + id.uppercase())

    fun current(context: Context): String {
        val pm = context.packageManager
        return choices.firstOrNull {
            val s = pm.getComponentEnabledSetting(name(context, it.id))
            s == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
                (s == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && it.id == "1a")
        }?.id ?: "1a"
    }

    /** Enable the chosen alias first, then disable the rest, so a launcher entry always exists. */
    fun set(context: Context, id: String) {
        val pm = context.packageManager
        pm.setComponentEnabledSetting(
            name(context, id), PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP,
        )
        choices.filter { it.id != id }.forEach {
            pm.setComponentEnabledSetting(
                name(context, it.id), PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP,
            )
        }
    }
}
