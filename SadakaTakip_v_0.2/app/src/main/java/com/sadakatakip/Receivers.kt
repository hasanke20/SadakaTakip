package com.sadakatakip

import android.app.*
import android.content.*
import android.provider.Telephony
import java.util.Calendar

class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val body = Telephony.Sms.Intents.getMessagesFromIntent(i).joinToString("") { it.messageBody ?: "" }
        Parser.parse(body)?.let { Store.addLive(c, it); Widgets.refresh(c, sync = false) }
    }
}

object Scheduler {
    fun scheduleAll(c: Context) {
        at(c, 1, 20, 0, "REMIND")     // akşam hatırlatma + widget yenile
        at(c, 2, 19, 0, "REFRESH")    // maskot telaşlı pozuna geçsin
        at(c, 3, 0, 5, "REFRESH")     // gece yarısı alev sönsün
    }
    private fun at(c: Context, code: Int, h: Int, m: Int, action: String) {
        val am = c.getSystemService(AlarmManager::class.java)
        val pi = PendingIntent.getBroadcast(c, code, Intent(c, ReminderReceiver::class.java).setAction(action),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, h); set(Calendar.MINUTE, m); set(Calendar.SECOND, 0)
            if (before(Calendar.getInstance())) add(Calendar.DAY_OF_YEAR, 1)
        }
        am.setInexactRepeating(AlarmManager.RTC_WAKEUP, cal.timeInMillis, AlarmManager.INTERVAL_DAY, pi)
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (i.action == Intent.ACTION_BOOT_COMPLETED) Scheduler.scheduleAll(c)
        Widgets.refresh(c)
        if (i.action != "REMIND") return
        val s = Data.state(c)
        if (s.doneToday || s.streak == 0) return
        val nm = c.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("alev", "Sadaka hatırlatıcı", NotificationManager.IMPORTANCE_DEFAULT))
        val pi = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        nm.notify(1, Notification.Builder(c, "alev")
            .setSmallIcon(android.R.drawable.btn_star_big_on)
            .setContentTitle("Alevin sönmek üzere 🔥")
            .setContentText("${s.streak} günlük serini korumak için bugün bir sadaka ver.")
            .setContentIntent(pi).setAutoCancel(true).build())
    }
}
