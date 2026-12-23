package io.github.probably_oxy.drift.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import io.github.probably_oxy.drift.data.Preset
import io.github.probably_oxy.drift.data.PresetLibrary
import io.github.probably_oxy.drift.data.PresetStore
import io.github.probably_oxy.drift.data.SettingsStore
import io.github.probably_oxy.drift.ui.mixer.PresetChip
import io.github.probably_oxy.drift.ui.mixer.SectionLabel
import io.github.probably_oxy.drift.ui.theme.DriftTheme
import io.github.probably_oxy.drift.ui.theme.JetBrainsMono
import io.github.probably_oxy.drift.ui.theme.LocalDriftColors
import io.github.probably_oxy.drift.ui.theme.ShareTechMono
import io.github.probably_oxy.drift.ui.theme.ThemePreset

/**
 * Pulsar widget (0.6.25-pulsar): the setup screen. The launcher opens it when the widget is added
 * (and, on Android 12+, from the widget's settings), and the widget is only placed if it ends with
 * SAVE. The picked mixes become the widget's buttons, in the order they were picked.
 */
class WidgetConfigActivity : ComponentActivity() {

    private var widgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The launcher drops a widget whose setup came back cancelled, so stay cancelled until SAVE.
        setResult(RESULT_CANCELED)
        widgetId = intent?.extras?.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        // The user's own mixes (saved ones and the place mixes), then the built-in ones; one per name.
        val mine = PresetStore(this).loadWithPlaceMixes().distinctBy { it.name }
        val mineNames = mine.map { it.name }.toSet()
        val builtIn = PresetLibrary.builtIn.filter { it.name !in mineNames }.distinctBy { it.name }
        val available = (mine + builtIn).map { it.name }.toSet()
        val start = WidgetStore.mixesOf(this, widgetId) ?: WidgetPlan.DEFAULT_MIXES
        val initial = WidgetPlan.cleanSelection(start, available)
        // 0.6.27-pulsar: for troubleshooting, the setup screen tells what the launcher reported about this widget's size.
        val note = try {
            PulsarWidget.diagnostics(this, widgetId)
        } catch (e: Exception) {
            ""
        }

        setContent {
            val context = LocalContext.current
            val settings = remember { SettingsStore(context) }
            val theme = ThemePreset.entries.firstOrNull { it.name == settings.themeName } ?: ThemePreset.PHOSPHOR
            val isLight = theme.colors.isLight
            // Dark status/navigation bar icons on the light DAYLIGHT theme, light ones otherwise.
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = isLight
                    isAppearanceLightNavigationBars = isLight
                }
            }
            DriftTheme(colors = theme.colors) {
                WidgetConfigScreen(
                    mine = mine,
                    builtIn = builtIn,
                    initial = initial,
                    note = note,
                    onSave = { names -> save(names) },
                    onCancel = { finish() },
                )
            }
        }
    }

    private fun save(names: List<String>) {
        WidgetStore.saveMixes(this, widgetId, names)
        PulsarWidget.refresh(this)
        setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
        finish()
    }
}

@Composable
private fun WidgetConfigScreen(
    mine: List<Preset>,
    builtIn: List<Preset>,
    initial: List<String>,
    note: String,
    onSave: (List<String>) -> Unit,
    onCancel: () -> Unit,
) {
    val colors = LocalDriftColors.current
    val picked = remember { mutableStateListOf<String>().apply { addAll(initial) } }

    fun toggle(name: String) {
        if (name in picked) {
            picked.remove(name)
        } else if (picked.size < WidgetPlan.MAX_MIXES) {
            picked.add(name)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .systemBarsPadding()
            .padding(horizontal = 22.dp),
    ) {
        Spacer(Modifier.height(18.dp))
        Text(
            text = "WIDGET MIXES",
            color = colors.greenDim,
            fontFamily = ShareTechMono,
            fontSize = 15.sp,
            letterSpacing = 5.sp,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            // 0.6.26-pulsar: the widget shows every pick at any height now; a taller one shows them bigger.
            text = "Pick up to ${WidgetPlan.MAX_MIXES} mixes for the widget's buttons. A taller widget shows " +
                "them bigger. The numbers are the button order.",
            color = colors.textDim,
            fontFamily = JetBrainsMono,
            fontSize = 12.sp,
            lineHeight = 17.sp,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "${picked.size} / ${WidgetPlan.MAX_MIXES} picked",
            color = if (picked.isEmpty()) colors.greenFaint else colors.greenBright,
            fontFamily = JetBrainsMono,
            fontSize = 12.sp,
        )
        if (note.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = note,
                color = colors.greenFaint,
                fontFamily = JetBrainsMono,
                fontSize = 10.sp,
                lineHeight = 14.sp,
            )
        }
        Spacer(Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (mine.isNotEmpty()) {
                item { SectionLabel("YOUR MIXES") }
                items(mine) { preset ->
                    MixRow(
                        name = preset.name,
                        order = picked.indexOf(preset.name) + 1,
                        canAdd = picked.size < WidgetPlan.MAX_MIXES,
                        onClick = { toggle(preset.name) },
                    )
                }
            }
            item { SectionLabel("BUILT-IN") }
            items(builtIn) { preset ->
                MixRow(
                    name = preset.name,
                    order = picked.indexOf(preset.name) + 1,
                    canAdd = picked.size < WidgetPlan.MAX_MIXES,
                    onClick = { toggle(preset.name) },
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PresetChip(
                label = "CANCEL",
                enabled = true,
                onClick = onCancel,
                modifier = Modifier.weight(1f),
            )
            PresetChip(
                label = "SAVE",
                enabled = true,
                onClick = { onSave(picked.toList()) },
                modifier = Modifier.weight(1f),
                accent = true,
            )
        }
        Spacer(Modifier.height(12.dp))
    }
}

/** One mix in the list: a box that shows its place in the button order once picked. */
@Composable
private fun MixRow(name: String, order: Int, canAdd: Boolean, onClick: () -> Unit) {
    val colors = LocalDriftColors.current
    val on = order > 0
    val shape = RoundedCornerShape(7.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (on) colors.cardBgOn else colors.cardBg)
            .border(1.dp, if (on) colors.greenBright else colors.cardLine, shape)
            .clickable(enabled = on || canAdd, role = Role.Checkbox, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .border(1.dp, if (on) colors.greenBright else colors.greenFaint, RoundedCornerShape(3.dp)),
            contentAlignment = Alignment.Center,
        ) {
            if (on) {
                Text(
                    text = order.toString(),
                    color = colors.greenBright,
                    fontFamily = JetBrainsMono,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = name,
            color = if (on) colors.greenBright else if (canAdd) colors.greenMid else colors.greenFaint,
            fontFamily = JetBrainsMono,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
