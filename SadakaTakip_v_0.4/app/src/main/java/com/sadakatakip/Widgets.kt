package com.sadakatakip

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

class FlameWidget : AppWidgetProvider() {
    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) = Widgets.refresh(c)
}
class FlameWidgetLarge : AppWidgetProvider() {
    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) = Widgets.refresh(c)
}

object Widgets {
    /** sync=true: önce gelen kutusunu tarar (uygulama kapalıyken kaçan SMS olursa yakalar). */
    fun refresh(c: Context, sync: Boolean = true) {
        if (sync) Data.sync(c)
        val s = Data.state(c); val m = AppWidgetManager.getInstance(c)
        listOf(FlameWidget::class.java to R.layout.widget_small, FlameWidgetLarge::class.java to R.layout.widget_large)
            .forEach { (cls, layout) ->
                val ids = m.getAppWidgetIds(ComponentName(c, cls))
                if (ids.isNotEmpty()) m.updateAppWidget(ids, build(c, layout, s))
            }
    }

    private fun build(c: Context, layout: Int, s: State): RemoteViews {
        val v = RemoteViews(c.packageName, layout)
        v.setTextViewText(R.id.count, s.streak.toString())
        v.setImageViewResource(R.id.flame, if (s.doneToday) R.drawable.flame_on else R.drawable.flame_off)
        v.setImageViewResource(R.id.mascot, Mascot.res(s))
        v.setOnClickPendingIntent(R.id.root,
            PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))
        return v
    }
}
