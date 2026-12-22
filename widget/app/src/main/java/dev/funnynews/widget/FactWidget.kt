package dev.funnynews.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import java.time.Instant

/** Shows one fact that is valid right now and plans its own next change. Works offline. */
class FactWidget : AppWidgetProvider() {

    override fun onEnabled(context: Context) {
        RefreshWorker.schedule(context)
    }

    override fun onDisabled(context: Context) {
        RefreshWorker.cancel(context)
        context.getSystemService(AlarmManager::class.java).cancel(changeIntent(context))
    }

    /** Called by the system when a widget is added and after a restart, and by our own alarm. */
    override fun onUpdate(context: Context, manager: AppWidgetManager, widgetIds: IntArray) {
        redraw(context)
    }

    companion object {

        fun redraw(context: Context) {
            val widget = ComponentName(context, FactWidget::class.java)
            val manager = AppWidgetManager.getInstance(context)
            val widgetIds = manager.getAppWidgetIds(widget)
            if (widgetIds.isEmpty()) return

            val storage = Storage(context)
            val batch = storage.batch
            val now = Instant.now()
            val fact = batch?.factAt(now)
            val text = fact?.text ?: context.getString(
                when {
                    storage.place == null -> R.string.widget_no_place
                    batch == null -> R.string.widget_loading
                    else -> R.string.widget_no_facts
                },
            )
            val views = RemoteViews(context.packageName, R.layout.fact_widget)
            views.setTextViewText(R.id.fact_text, text)
            views.setTextViewText(R.id.fact_attribution, fact?.attribution.orEmpty())
            views.setOnClickPendingIntent(R.id.fact_root, openAppIntent(context))
            manager.updateAppWidget(widgetIds, views)

            if (batch != null) {
                // Inexact and without waking the device: nobody looks at the widget while the screen is off.
                context.getSystemService(AlarmManager::class.java)
                    .set(AlarmManager.RTC, batch.nextChangeAfter(now).toEpochMilli(), changeIntent(context))
            }
        }

        private fun changeIntent(context: Context): PendingIntent {
            val intent = Intent(context, FactWidget::class.java)
                .setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                // The base class ignores updates without ids. The value does not matter, redraw() finds them itself.
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, intArrayOf(0))
            return PendingIntent.getBroadcast(
                context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        private fun openAppIntent(context: Context) = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
