package com.bynahin.skyclock

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.work.*
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit

class SkyWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) { WidgetWork.schedule(context); WidgetWork.refresh(context) }
    override fun onEnabled(context: Context) { WidgetWork.schedule(context); WidgetWork.refresh(context) }
    override fun onDisabled(context: Context) { WorkManager.getInstance(context).cancelUniqueWork(WidgetWork.PERIODIC) }
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == REFRESH) WidgetWork.refresh(context)
    }
    companion object { internal const val REFRESH = "com.bynahin.skyclock.REFRESH" }
}
class ClockChangeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (WidgetWork.hasWidgets(context)) { WidgetWork.schedule(context); WidgetWork.refresh(context) }
    }
}
internal object WidgetWork {
    const val PERIODIC = "sky-clock-periodic"
    fun hasWidgets(context: Context) = AppWidgetManager.getInstance(context).getAppWidgetIds(ComponentName(context, SkyWidget::class.java)).isNotEmpty()
    fun schedule(context: Context) {
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(PERIODIC, ExistingPeriodicWorkPolicy.KEEP, PeriodicWorkRequestBuilder<SkyWorker>(15, TimeUnit.MINUTES).build())
    }
    fun refresh(context: Context) {
        WorkManager.getInstance(context).enqueueUniqueWork("sky-clock-refresh", ExistingWorkPolicy.REPLACE, OneTimeWorkRequestBuilder<SkyWorker>().build())
    }
}
class SkyWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        val c = applicationContext
        val manager = AppWidgetManager.getInstance(c)
        val ids = manager.getAppWidgetIds(ComponentName(c, SkyWidget::class.java))
        if (ids.isEmpty()) return Result.success()
        val zone = ZoneId.systemDefault()
        val date = LocalDate.now(zone)
        val site = SiteStore.read(c)
        val day = runCatching { SkyCalculator.calculate(date, zone, site) }.getOrNull()
        val views = RemoteViews(c.packageName, R.layout.sky_widget)
        views.setTextViewText(R.id.date_text, Bangla.date(date))
        views.setTextViewText(R.id.location_text, if (day == null) "গণনায় সমস্যা · আবার চেষ্টা করুন" else "${site.label} · অফলাইন")
        val values = listOf(R.id.sunrise to day?.sunrise, R.id.sunset to day?.sunset, R.id.moonrise to day?.moonrise, R.id.moonset to day?.moonset)
        values.forEach { (id, instant) -> views.setTextViewText(id, if (day == null) "—" else Bangla.time(instant, zone)) }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        views.setOnClickPendingIntent(R.id.refresh, PendingIntent.getBroadcast(c, 1, Intent(c, SkyWidget::class.java).setAction(SkyWidget.REFRESH), flags))
        views.setOnClickPendingIntent(R.id.widget_root, PendingIntent.getActivity(c, 2, Intent(c, MainActivity::class.java), flags))
        manager.updateAppWidget(ids, views)
        return if (day == null) Result.retry() else Result.success()
    }
}
