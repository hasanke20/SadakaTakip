package com.hayrat.alev

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

class FlameWidget : AppWidgetProvider() {
    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) {
        ids.forEach { m.updateAppWidget(it, build(c)) }
    }
    companion object {
        fun build(c: Context): RemoteViews {
            val s = Data.state(c)
            val v = RemoteViews(c.packageName, R.layout.widget_flame)
            v.setTextViewText(R.id.count, "${s.streak} gün")
            v.setTextViewText(R.id.ice, "🧊 ${s.freezes}")
            v.setFloat(R.id.flame, "setAlpha", if (s.doneToday) 1f else 0.25f)
            v.setTextViewText(R.id.sub, when {
                s.doneToday -> "☪ Bugün tamam ✓ Allah kabul etsin"
                s.streak > 0 -> "☪ Alevini yakmak için sadaka ver"
                else -> "☪ Bir sadaka ile başla"
            })
            val pi = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
            v.setOnClickPendingIntent(R.id.root, pi)
            return v
        }
        fun refresh(c: Context) {
            val m = AppWidgetManager.getInstance(c)
            m.getAppWidgetIds(ComponentName(c, FlameWidget::class.java)).forEach { m.updateAppWidget(it, build(c)) }
        }
    }
}
