package com.sadakatakip

import android.app.*
import android.content.*
import android.provider.Telephony
import java.time.LocalDate
import java.util.Calendar

class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val body = Telephony.Sms.Intents.getMessagesFromIntent(i).joinToString("") { it.messageBody ?: "" }
        Parser.parse(body)?.let {
            Store.addLive(c, it)
            Widgets.refresh(c, sync = false)
            Notifier.celebrate(c)
        }
    }
}

object Notifier {
    private const val CH = "alev"

    fun send(c: Context, id: Int, title: String, text: String) {
        val nm = c.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CH, "Sadaka hatırlatıcı", NotificationManager.IMPORTANCE_DEFAULT))
        val pi = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        nm.notify(id, Notification.Builder(c, CH)
            .setSmallIcon(android.R.drawable.btn_star_big_on)
            .setContentTitle(title).setContentText(text)
            .setContentIntent(pi).setAutoCancel(true).build())
    }

    /** Dün buz kullanıldıysa (ve daha önce haber verilmediyse) bildirim gönderir. */
    fun iceCheck(c: Context) {
        if (!Settings.iceOn(c)) return
        val y = LocalDate.now().minusDays(1)
        val s = Data.state(c)
        if (y !in s.iceUsed) return
        val sp = c.getSharedPreferences("alev", Context.MODE_PRIVATE)
        if (sp.getString("iceNotified", "") == y.toString()) return
        sp.edit().putString("iceNotified", y.toString()).apply()
        send(c, 2, "🧊 Buz seni kurtardı", "Dün sadaka verilmedi, 1 buz kullanıldı. ${s.streak} günlük serin korundu. Bugün alevi tazele!")
    }

    /** Bugün 7/30/100/365. güne ulaşıldıysa bir kez kutlama bildirimi gönderir. */
    fun celebrate(c: Context) {
        if (!Settings.iceOn(c)) return
        val s = Data.state(c)
        if (!s.doneToday || s.streak !in Badges.marks) return
        val key = "${s.start}|${s.streak}"
        val sp = c.getSharedPreferences("alev", Context.MODE_PRIVATE)
        if (sp.getString("celebrated", "") == key) return
        sp.edit().putString("celebrated", key).apply()
        send(c, 3, "${Badges.emoji(s.streak)} ${s.streak} günlük seri!", Messages.milestone(s.streak))
    }
}

object Scheduler {
    /** Her alarm tek seferlik kurulur ve tetiklenince ertesi güne yeniden kurulur (Doze'da inexact repeating'den daha güvenilir). */
    private fun pi(c: Context, code: Int, action: String, minute: Int): PendingIntent =
        PendingIntent.getBroadcast(c, code,
            Intent(c, ReminderReceiver::class.java).setAction(action).putExtra("code", code).putExtra("min", minute),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    fun scheduleAll(c: Context) {
        val sp = c.getSharedPreferences("alev", Context.MODE_PRIVATE)
        val am = c.getSystemService(AlarmManager::class.java)
        // Önceki kurulumdan kalan hatırlatma alarmlarını (ve eski sürümün 1 numaralı alarmını) iptal et
        val old = (sp.getString("remCodes", "") ?: "").split(",").mapNotNull { it.toIntOrNull() }
        (old + 1).forEach { am.cancel(pi(c, it, "REMIND", 0)) }

        val mins = if (Settings.remindOn(c)) Settings.reminders(c) else emptyList()
        mins.forEach { schedule(c, 1000 + it, "REMIND", it) }
        sp.edit().putString("remCodes", mins.joinToString(",") { (1000 + it).toString() }).apply()

        schedule(c, 2, "REFRESH", 19 * 60)   // maskot telaşlı pozuna geçsin
        schedule(c, 3, "REFRESH", 5)         // gece yarısı alev sönsün + buz bildirimi
    }

    fun schedule(c: Context, code: Int, action: String, minute: Int) {
        val now = Calendar.getInstance()
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, minute / 60); set(Calendar.MINUTE, minute % 60)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            if (!after(now)) add(Calendar.DAY_OF_YEAR, 1)
        }
        c.getSystemService(AlarmManager::class.java)
            .setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi(c, code, action, minute))
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (i.action == Intent.ACTION_BOOT_COMPLETED) {
            Scheduler.scheduleAll(c); Widgets.refresh(c); return
        }
        val act = i.action ?: return
        val min = i.getIntExtra("min", -1); val code = i.getIntExtra("code", -1)

        if (act == "REMIND") {
            // Ayarlardan silinmiş / kapatılmış bir hatırlatma ise sessizce bırak (yeniden kurma)
            if (!Settings.remindOn(c) || min !in Settings.reminders(c)) return
            if (code >= 0) Scheduler.schedule(c, code, act, min)
            Widgets.refresh(c)
            val s = Data.state(c)
            if (s.doneToday || s.streak == 0) return
            if (min >= 22 * 60) {
                val ice = if (s.freezes > 0) " (🧊 ${s.freezes} buzun var ama gerek kalmasın)" else ""
                Notifier.send(c, 1, "Son saatler ⏳", "Gece yarısına az kaldı, ${s.streak} günlük serin için bir sadaka ver.$ice")
            } else {
                Notifier.send(c, 1, "Alevin sönmek üzere 🔥", "${s.streak} günlük serini korumak için bugün bir sadaka ver.")
            }
        } else {
            if (code >= 0 && min >= 0) Scheduler.schedule(c, code, act, min)
            Widgets.refresh(c)
            Notifier.iceCheck(c)
        }
    }
}
