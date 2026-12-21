package app.volumekeys

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews

/** A launcher shortcut with no update timer, service or audio access. */
class MixerWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val views = RemoteViews(context.packageName, R.layout.mixer_widget)
        views.setOnClickPendingIntent(R.id.open_mixer, context.mixerPending())
        manager.updateAppWidget(ids, views)
    }
}
