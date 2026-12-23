package io.github.probably_oxy.drift.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle

/**
 * Pulsar widget (0.6.25-pulsar): the system calls this when the widget is added, resized, or due
 * its (half-hourly) refresh. All the drawing is in [PulsarWidget].
 */
class PulsarWidgetProvider : AppWidgetProvider() {

    /** After this app is updated (0.6.27-pulsar) redraw the widgets at once, with the new version's layouts. */
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) PulsarWidget.refresh(context)
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        PulsarWidget.update(context, appWidgetManager, appWidgetIds)
    }

    /** A resize: the number of mix buttons that fit changes with the height. */
    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        PulsarWidget.update(context, appWidgetManager, intArrayOf(appWidgetId))
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        for (id in appWidgetIds) WidgetStore.forget(context, id)
    }
}
