package com.hayrat.alev

import android.content.Context
import android.provider.Telephony
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

data class Donation(val date: LocalDate, val cat: String)

data class State(
    val streak: Int, val start: LocalDate?, val freezes: Int,
    val doneToday: Boolean, val total: Int, val best: Int
)

object Parser {
    // Örn: "... 02.12.2026 tarihinde yapmis oldugunuz Gazze Kis Yardimlari bagisiniz kurumumuza ulasmistir ..."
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

object Store {
    private fun p(c: Context) = c.getSharedPreferences("alev", Context.MODE_PRIVATE)
    fun load(c: Context): List<Donation> {
        val a = JSONArray(p(c).getString("list", "[]"))
        return (0 until a.length()).map { val o = a.getJSONObject(it); Donation(LocalDate.parse(o.getString("d")), o.getString("c")) }
    }
    fun save(c: Context, l: List<Donation>) {
        val a = JSONArray(); l.forEach { a.put(JSONObject().put("d", it.date.toString()).put("c", it.cat)) }
        p(c).edit().putString("list", a.toString()).apply()
    }
    fun add(c: Context, d: Donation) = save(c, load(c) + d)
}

object Data {
    /** Gelen kutusunu tarar, listeyi baştan kurar (çift sayım olmaz). */
    fun sync(c: Context) {
        try {
            val out = mutableListOf<Donation>()
            val cur = c.contentResolver.query(Telephony.Sms.Inbox.CONTENT_URI, arrayOf("body"),
                "body LIKE ?", arrayOf("%kurumumuza%"), null) ?: return
            cur.use { while (it.moveToNext()) Parser.parse(it.getString(0))?.let(out::add) }
            Store.save(c, out)
        } catch (e: SecurityException) { }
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
                if (s % 7 == 0 && fr < 2) fr++          // her 7 günde 1 buz (en fazla 2)
            } else if (d != today) {                     // bugün henüz bitmedi
                if (fr > 0) fr-- else { s = 0; start = null }
            }
            d = d.plusDays(1)
        }
        return State(s, start, fr, today in dates, all.size, best)
    }
}
