package com.sadakatakip

import android.content.Context
import android.provider.Telephony
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalTime

data class Donation(val date: LocalDate, val cat: String)

data class State(
    val streak: Int, val start: LocalDate?, val freezes: Int,
    val doneToday: Boolean, val total: Int, val best: Int
)

object Parser {
    // "... 02.12.2026 tarihinde yapmis oldugunuz Gazze Kis Yardimlari bagisiniz kurumumuza ulasmistir ..."
    private val re = Regex(
        """(\d{2})\.(\d{2})\.(\d{4})\s+tarihinde\s+yap\S*\s+old\S*\s+(.+?)\s+ba[gğ][iıIİ]\S*\s+kurumumuza""",
        RegexOption.IGNORE_CASE
    )
    fun parse(body: String?): Donation? {
        val m = re.find(body ?: return null) ?: return null
        return try {
            val d = LocalDate.of(m.groupValues[3].toInt(), m.groupValues[2].toInt(), m.groupValues[1].toInt())
            Donation(d, m.groupValues[4].trim().replace(Regex("\\s+"), " "))
        } catch (e: Exception) { null }
    }
}

/** inbox = gelen kutusundan okunan liste, live = SMS anında yakalananlar (inbox'a düşene kadar). */
object Store {
    private fun p(c: Context) = c.getSharedPreferences("alev", Context.MODE_PRIVATE)
    private fun read(c: Context, k: String) = JSONArray(p(c).getString(k, "[]"))

    private fun counts(a: JSONArray): Map<Pair<String, String>, Int> {
        val m = HashMap<Pair<String, String>, Int>()
        for (i in 0 until a.length()) {
            val o = a.getJSONObject(i); val k = Pair(o.getString("d"), o.getString("c")); m[k] = (m[k] ?: 0) + 1
        }
        return m
    }

    fun load(c: Context): List<Donation> {
        val a = counts(read(c, "inbox")); val b = counts(read(c, "live"))
        return (a.keys + b.keys).flatMap { k -> List(maxOf(a[k] ?: 0, b[k] ?: 0)) { Donation(LocalDate.parse(k.first), k.second) } }
    }

    fun saveInbox(c: Context, l: List<Donation>) {
        val a = JSONArray(); l.forEach { a.put(JSONObject().put("d", it.date.toString()).put("c", it.cat)) }
        val live = read(c, "live"); val keep = JSONArray(); val limit = System.currentTimeMillis() - 15 * 60 * 1000
        for (i in 0 until live.length()) if (live.getJSONObject(i).getLong("t") > limit) keep.put(live.getJSONObject(i))
        p(c).edit().putString("inbox", a.toString()).putString("live", keep.toString()).apply()
    }

    fun addLive(c: Context, d: Donation) {
        val live = read(c, "live")
        live.put(JSONObject().put("d", d.date.toString()).put("c", d.cat).put("t", System.currentTimeMillis()))
        p(c).edit().putString("live", live.toString()).apply()
    }
}

object Data {
    fun sync(c: Context) {
        try {
            val out = mutableListOf<Donation>()
            val cur = c.contentResolver.query(Telephony.Sms.Inbox.CONTENT_URI, arrayOf("body"),
                "body LIKE ?", arrayOf("%kurumumuza%"), null) ?: return
            cur.use { while (it.moveToNext()) Parser.parse(it.getString(0))?.let(out::add) }
            Store.saveInbox(c, out)
        } catch (e: Exception) { }
    }

    fun state(c: Context, today: LocalDate = LocalDate.now()): State {
        val all = Store.load(c).filter { !it.date.isAfter(today) }
        val dates = all.map { it.date }.toSet()
        if (dates.isEmpty()) return State(0, null, 0, false, 0, 0)
        var d = dates.minByOrNull { it.toEpochDay() }!!
        var s = 0; var fr = 0; var start: LocalDate? = null; var best = 0
        while (!d.isAfter(today)) {
            if (d in dates) {
                if (s == 0) start = d
                s++; best = maxOf(best, s)
                if (s % 7 == 0 && fr < 2) fr++
            } else if (d != today) {
                if (fr > 0) fr-- else { s = 0; start = null }
            }
            d = d.plusDays(1)
        }
        return State(s, start, fr, today in dates, all.size, best)
    }
}

object Mascot {
    /** Maskot pozu: bugün verildi → sevinçli; seri yok → uykulu; 19:00'dan sonra verilmediyse → telaşlı; aksi halde sakin. */
    fun res(s: State, hour: Int = LocalTime.now().hour): Int = when {
        s.doneToday -> R.drawable.mascot_happy
        s.streak == 0 -> R.drawable.mascot_sleepy
        hour >= 19 -> R.drawable.mascot_worried
        else -> R.drawable.mascot_idle
    }
}
