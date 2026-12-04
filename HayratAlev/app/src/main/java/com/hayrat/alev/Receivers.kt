package com.hayrat.alev

import android.app.*
import android.content.*
import android.os.Build
import android.provider.Telephony
import java.util.Calendar

class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val body = Telephony.Sms.Intents.getMessagesFromIntent(i).joinToString("") { it.messageBody ?: "" }
        Parser.parse(body)?.let { Store.add(c, it); FlameWidget.refresh(c) }
    }
}

object Scheduler {
    fun schedule(c: Context) {
        val am = c.getSystemService(AlarmManager::class.java)
        val pi = PendingIntent.getBroadcast(c, 1, Intent(c, ReminderReceiver::class.java).setAction("REMIND"),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 20); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
            if (before(Calendar.getInstance())) add(Calendar.DAY_OF_YEAR, 1)
        }
        am.setInexactRepeating(AlarmManager.RTC_WAKEUP, cal.timeInMillis, AlarmManager.INTERVAL_DAY, pi)
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (i.action == Intent.ACTION_BOOT_COMPLETED) { Scheduler.schedule(c); FlameWidget.refresh(c); return }
        FlameWidget.refresh(c)
        val s = Data.state(c)
        if (s.doneToday || s.streak == 0) return
        val nm = c.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("alev", "Alev hatırlatıcı", NotificationManager.IMPORTANCE_DEFAULT))
        val pi = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        nm.notify(1, Notification.Builder(c, "alev")
            .setSmallIcon(android.R.drawable.btn_star_big_on)
            .setContentTitle("Alevin sönmek üzere 🔥")
            .setContentText("${s.streak} günlük serini korumak için bugün bir sadaka ver.")
            .setContentIntent(pi).setAutoCancel(true).build())
    }
}
