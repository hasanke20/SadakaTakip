package com.sadakatakip

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.Telephony
import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import java.util.Locale

/** id == 0 → SMS'ten gelen kayıt, id != 0 → elle eklenen (silinebilir) kayıt. */
data class Donation(val date: LocalDate, val cat: String, val note: String = "", val id: Long = 0L) {
    val manual: Boolean get() = id != 0L
}

data class State(
    val streak: Int, val start: LocalDate?, val freezes: Int,
    val doneToday: Boolean, val total: Int, val best: Int,
    val iceUsed: List<LocalDate> = emptyList()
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

/** Kullanıcı ayarları (hatırlatma saatleri, bildirim tercihleri). Saatler "günün dakikası" olarak tutulur (20:00 = 1200). */
object Settings {
    private fun p(c: Context) = c.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun remindOn(c: Context) = p(c).getBoolean("remindOn", true)
    fun setRemindOn(c: Context, v: Boolean) = p(c).edit().putBoolean("remindOn", v).apply()
    fun iceOn(c: Context) = p(c).getBoolean("iceOn", true)
    fun setIceOn(c: Context, v: Boolean) = p(c).edit().putBoolean("iceOn", v).apply()

    // Cuma / dini gün / özet bildirimleri (saatler günün dakikası: 09:00 = 540, 21:00 = 1260)
    fun cumaOn(c: Context) = p(c).getBoolean("cumaOn", true)
    fun setCumaOn(c: Context, v: Boolean) = p(c).edit().putBoolean("cumaOn", v).apply()
    fun cumaMin(c: Context) = p(c).getInt("cumaMin", 540)
    fun setCumaMin(c: Context, v: Int) = p(c).edit().putInt("cumaMin", v).apply()
    fun holyOn(c: Context) = p(c).getBoolean("holyOn", true)
    fun setHolyOn(c: Context, v: Boolean) = p(c).edit().putBoolean("holyOn", v).apply()
    fun holyMin(c: Context) = p(c).getInt("holyMin", 540)
    fun setHolyMin(c: Context, v: Int) = p(c).edit().putInt("holyMin", v).apply()
    fun sumOn(c: Context) = p(c).getBoolean("sumOn", true)
    fun setSumOn(c: Context, v: Boolean) = p(c).edit().putBoolean("sumOn", v).apply()
    fun sumMin(c: Context) = p(c).getInt("sumMin", 1260)
    fun setSumMin(c: Context, v: Int) = p(c).edit().putInt("sumMin", v).apply()

    // Otomatik yedekleme
    fun bkTree(c: Context): String? = p(c).getString("bkTree", null)
    fun setBkTree(c: Context, v: String) = p(c).edit().putString("bkTree", v).apply()
    fun bkOn(c: Context) = p(c).getBoolean("bkOn", true)
    fun setBkOn(c: Context, v: Boolean) = p(c).edit().putBoolean("bkOn", v).apply()
    fun bkLast(c: Context): LocalDate? = try { LocalDate.parse(p(c).getString("bkLast", null)) } catch (e: Exception) { null }
    fun bkTry(c: Context): LocalDate? = try { LocalDate.parse(p(c).getString("bkTry", null)) } catch (e: Exception) { null }
    fun bkFile(c: Context): String? = p(c).getString("bkFile", null)
    fun bkErr(c: Context): String? = p(c).getString("bkErr", null)
    fun setBkTry(c: Context) = p(c).edit().putString("bkTry", LocalDate.now().toString()).apply()
    fun setBkDone(c: Context, file: String) =
        p(c).edit().putString("bkLast", LocalDate.now().toString()).putString("bkFile", file).remove("bkErr").apply()
    fun setBkErr(c: Context, msg: String) = p(c).edit().putString("bkErr", msg).apply()

    fun reminders(c: Context): List<Int> =
        (p(c).getString("times", "1200") ?: "").split(",")
            .mapNotNull { it.trim().toIntOrNull() }.filter { it in 0..1439 }.distinct().sorted()

    fun setReminders(c: Context, l: List<Int>) =
        p(c).edit().putString("times", l.distinct().sorted().joinToString(",")).apply()

    fun fmt(min: Int): String = String.format(Locale.ROOT, "%02d:%02d", min / 60, min % 60)

    fun toJson(c: Context): JSONObject =
        JSONObject().put("remindOn", remindOn(c)).put("iceOn", iceOn(c)).put("times", JSONArray(reminders(c)))
            .put("cumaOn", cumaOn(c)).put("cumaMin", cumaMin(c)).put("holyOn", holyOn(c)).put("holyMin", holyMin(c))
            .put("sumOn", sumOn(c)).put("sumMin", sumMin(c))

    fun fromJson(c: Context, o: JSONObject) {
        val e = p(c).edit()
        val t = o.optJSONArray("times")
        if (t != null) {
            val l = ArrayList<Int>()
            for (i in 0 until t.length()) l.add(t.getInt(i))
            e.putString("times", l.filter { it in 0..1439 }.distinct().sorted().take(5).joinToString(","))
        }
        if (o.has("remindOn")) e.putBoolean("remindOn", o.getBoolean("remindOn"))
        if (o.has("iceOn")) e.putBoolean("iceOn", o.getBoolean("iceOn"))
        for (k in listOf("cumaOn", "holyOn", "sumOn")) if (o.has(k)) e.putBoolean(k, o.getBoolean(k))
        for (k in listOf("cumaMin", "holyMin", "sumMin")) if (o.has(k) && o.getInt(k) in 0..1439) e.putInt(k, o.getInt(k))
        e.apply()
    }
}

/**
 * inbox   = gelen kutusundan okunan liste
 * live    = SMS anında yakalananlar (inbox'a düşene kadar)
 * archive = yedekten geri yüklenen SMS kayıtları (yeni telefonda SMS geçmişi yoksa seri kaybolmasın)
 * manual  = elle eklenenler (her biri ayrı kayıt, silinebilir)
 */
object Store {
    private fun p(c: Context) = c.getSharedPreferences("alev", Context.MODE_PRIVATE)
    private fun read(c: Context, k: String): JSONArray =
        try { JSONArray(p(c).getString(k, "[]")) } catch (e: Exception) { JSONArray() }

    private fun counts(a: JSONArray): Map<Pair<String, String>, Int> {
        val m = HashMap<Pair<String, String>, Int>()
        for (i in 0 until a.length()) {
            val o = a.getJSONObject(i); val k = Pair(o.getString("d"), o.getString("c")); m[k] = (m[k] ?: 0) + 1
        }
        return m
    }

    /** Sadece SMS kaynaklı bağışlar. */
    fun sms(c: Context): List<Donation> {
        val a = counts(read(c, "inbox")); val b = counts(read(c, "live")); val r = counts(read(c, "archive"))
        return (a.keys + b.keys + r.keys).toSet().flatMap { k ->
            List(maxOf(a[k] ?: 0, b[k] ?: 0, r[k] ?: 0)) { Donation(LocalDate.parse(k.first), k.second) }
        }
    }

    fun manual(c: Context): List<Donation> {
        val a = read(c, "manual"); val out = ArrayList<Donation>()
        for (i in 0 until a.length()) {
            try {
                val o = a.getJSONObject(i)
                out.add(Donation(LocalDate.parse(o.getString("d")), o.getString("c"), o.optString("n", ""), o.getLong("id")))
            } catch (e: Exception) { }
        }
        return out
    }

    fun load(c: Context): List<Donation> = sms(c) + manual(c)

    fun addManual(c: Context, date: LocalDate, cat: String, note: String) {
        val a = read(c, "manual")
        val id = System.currentTimeMillis() * 1000 + (0..999).random()
        a.put(JSONObject().put("id", id).put("d", date.toString()).put("c", cat.trim()).put("n", note.trim()))
        p(c).edit().putString("manual", a.toString()).apply()
    }

    fun deleteManual(c: Context, id: Long) {
        val a = read(c, "manual"); val keep = JSONArray()
        for (i in 0 until a.length()) { val o = a.getJSONObject(i); if (o.optLong("id") != id) keep.put(o) }
        p(c).edit().putString("manual", keep.toString()).apply()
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

    // ---- Yedekleme ----

    fun exportJson(c: Context): String {
        val root = JSONObject().put("app", "SadakaTakip").put("version", 1).put("exported", LocalDate.now().toString())
        root.put("manual", read(c, "manual"))
        val smsArr = JSONArray()
        sms(c).forEach { smsArr.put(JSONObject().put("d", it.date.toString()).put("c", it.cat)) }
        root.put("sms", smsArr)
        root.put("settings", Settings.toJson(c))
        return root.toString(2)
    }

    /** Yedeği mevcut verinin ÜSTÜNE ekler (silmez). Eklenen yeni manuel kayıt sayısını döndürür. Geçersiz dosyada istisna fırlatır. */
    fun importJson(c: Context, text: String): Int {
        val root = JSONObject(text)
        if (root.optString("app") != "SadakaTakip") throw IllegalArgumentException("Geçersiz yedek")

        val cur = read(c, "manual"); val have = HashSet<Long>()
        for (i in 0 until cur.length()) have.add(cur.getJSONObject(i).getLong("id"))
        var added = 0
        val inM = root.optJSONArray("manual") ?: JSONArray()
        for (i in 0 until inM.length()) {
            val o = inM.getJSONObject(i)
            val id = o.getLong("id"); LocalDate.parse(o.getString("d"))
            if (id != 0L && id !in have) {
                cur.put(JSONObject().put("id", id).put("d", o.getString("d")).put("c", o.getString("c")).put("n", o.optString("n", "")))
                have.add(id); added++
            }
        }

        val arch = HashMap<Pair<String, String>, Int>(counts(read(c, "archive")))
        val inS = root.optJSONArray("sms") ?: JSONArray()
        for ((k, v) in counts(inS)) { LocalDate.parse(k.first); arch[k] = maxOf(arch[k] ?: 0, v) }
        val archArr = JSONArray()
        for ((k, v) in arch) repeat(v) { archArr.put(JSONObject().put("d", k.first).put("c", k.second)) }

        p(c).edit().putString("manual", cur.toString()).putString("archive", archArr.toString()).apply()
        root.optJSONObject("settings")?.let { Settings.fromJson(c, it) }
        return added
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
        val ice = ArrayList<LocalDate>()
        while (!d.isAfter(today)) {
            if (d in dates) {
                if (s == 0) start = d
                s++; best = maxOf(best, s)
                if (s % 7 == 0 && fr < 2) fr++
            } else if (d != today) {
                if (fr > 0) { fr--; ice.add(d) } else { s = 0; start = null }
            }
            d = d.plusDays(1)
        }
        return State(s, start, fr, today in dates, all.size, best, ice)
    }
}

/** Her gün için "o günün sonunda seri kaçtı" tablosu (yıllık özet için). */
fun dailyStreaks(c: Context, today: LocalDate = LocalDate.now()): Map<LocalDate, Int> {
    val dates = Store.load(c).map { it.date }.filter { !it.isAfter(today) }.toSet()
    if (dates.isEmpty()) return emptyMap()
    var d = dates.minByOrNull { it.toEpochDay() }!!
    var s = 0; var fr = 0
    val out = HashMap<LocalDate, Int>()
    while (!d.isAfter(today)) {
        if (d in dates) { s++; if (s % 7 == 0 && fr < 2) fr++ }
        else if (d != today) { if (fr > 0) fr-- else s = 0 }
        out[d] = s
        d = d.plusDays(1)
    }
    return out
}

object Tr { val months = arrayOf("Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran", "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık") }

object Stats {
    class Range(val days: Int, val entries: Int, val span: Int, val top: List<Pair<String, Int>>)

    /** from..to (dahil) aralığında: sadaka verilen gün sayısı, toplam kayıt, gün sayısı, kategori sıralaması. */
    fun range(all: List<Donation>, from: LocalDate, to: LocalDate): Range {
        val l = all.filter { !it.date.isBefore(from) && !it.date.isAfter(to) }
        val top = l.groupingBy { it.cat }.eachCount().entries.sortedByDescending { it.value }.map { Pair(it.key, it.value) }
        return Range(l.map { it.date }.toSet().size, l.size, (ChronoUnit.DAYS.between(from, to) + 1).toInt(), top)
    }
}

/** Seçilen klasöre (SAF) haftada bir otomatik JSON yedeği alır. Her seferinde yeni dosya yazar, eskisini siler. */
object AutoBackup {
    fun due(c: Context): Boolean {
        if (!Settings.bkOn(c) || Settings.bkTree(c) == null) return false
        val today = LocalDate.now()
        if (Settings.bkTry(c) == today) return false            // bugün zaten denendi (hata varsa her açılışta tekrarlama)
        val last = Settings.bkLast(c) ?: return true
        return !today.isBefore(last.plusDays(7))
    }

    fun run(c: Context): Boolean {
        val tree = Settings.bkTree(c)?.let { Uri.parse(it) } ?: return false
        Settings.setBkTry(c)
        return try {
            val r = c.contentResolver
            val parent = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
            val name = "sadaka-takip-yedek-${LocalDate.now()}.json"
            val doc = DocumentsContract.createDocument(r, parent, "application/json", name)
                ?: throw IllegalStateException("Dosya oluşturulamadı")
            r.openOutputStream(doc, "wt")?.use { it.write(Store.exportJson(c).toByteArray(Charsets.UTF_8)) }
                ?: throw IllegalStateException("Dosya yazılamadı")
            val old = Settings.bkFile(c)
            if (old != null && old != doc.toString()) {
                try { DocumentsContract.deleteDocument(r, Uri.parse(old)) } catch (e: Exception) { }
            }
            Settings.setBkDone(c, doc.toString())
            true
        } catch (e: Exception) {
            Settings.setBkErr(c, e.message ?: "Bilinmeyen hata"); false
        }
    }
}

object Mascot {
    /** Maskot pozu: özel gün → bayram hali; bugün verildi → sevinçli; seri yok → uykulu; 19:00'dan sonra verilmediyse → telaşlı; aksi halde sakin. */
    fun res(s: State, hour: Int = LocalTime.now().hour, today: LocalDate = LocalDate.now()): Int = when {
        HolyDays.on(today) != null -> R.drawable.mascot_special   // kandil, bayram vb. özel günler
        s.doneToday -> R.drawable.mascot_happy
        s.streak == 0 -> R.drawable.mascot_sleepy
        hour >= 19 -> R.drawable.mascot_worried
        else -> R.drawable.mascot_idle
    }
}

object Badges {
    val marks = listOf(7, 30, 100, 365)
    fun emoji(n: Int) = when (n) { 7 -> "🌱"; 30 -> "🌙"; 100 -> "⭐"; else -> "👑" }
    fun title(n: Int) = when (n) { 7 -> "Filiz"; 30 -> "Hilal"; 100 -> "Yıldız"; else -> "Taç" }
}

object Messages {
    private fun pick(l: List<String>, seed: Int) = l[Math.floorMod(seed, l.size)]

    fun milestone(n: Int): String = when (n) {
        7 -> "7 günlük seri! Bir haftayı devirdin 🌱 Allah devamını nasip etsin."
        30 -> "30 gün! Koca bir ay boyunca aksatmadın 🌙 Maşallah!"
        100 -> "100 günlük seri! Maşallah, yüz gün boyunca devam ettin ⭐"
        else -> "365 gün! Tam bir yıl boyunca her gün... Allah kabul etsin 👑"
    }

    /** shift: maskota dokundukça mesaj değişsin diye. Aynı gün/durum için mesaj sabit kalır. */
    fun forState(s: State, hour: Int, today: LocalDate, shift: Int): String {
        val seed = today.toEpochDay().toInt() + shift
        val iceYesterday = today.minusDays(1) in s.iceUsed
        val holy = HolyDays.on(today)
        val friday = today.dayOfWeek == DayOfWeek.FRIDAY
        return when {
            s.doneToday && s.streak in Badges.marks -> milestone(s.streak)
            holy != null -> HolyDays.bubble(holy, s.doneToday)
            friday && s.doneToday -> pick(listOf(
                "Hayırlı Cumalar! Sadakan da tamam ✓",
                "Cuma günün mübarek olsun 🤍 Bugünkü sadakan tamam."
            ), seed)
            s.doneToday -> pick(listOf(
                "Maşallah! Bugünkü sadakan tamam ✓",
                "Allah kabul etsin 🤲",
                "${s.streak}. gün de tamam, hayırlı olsun!",
                "Bugünün hayrını yaptın, gönlün ferah olsun.",
                "Alevin parlıyor, devam! 🔥",
                "Elinden gelen güzel işi yaptın, helal olsun.",
                "Bereketli bir gün olsun inşallah.",
                "Bugünlük görev tamam, yarın da buradayım!"
            ), seed)
            s.streak == 0 -> pick(listOf(
                "Yeni bir seri başlatalım mı?",
                "Bir sadakayla yeniden başlamak için güzel bir gün.",
                "Küçük bir adım yeter, bugün başlayalım.",
                "Alevi yeniden yakmaya ne dersin? 🔥",
                "Başlamak için en iyi zaman şimdi.",
                "Sana yeni bir seri yakışır, başlayalım mı?"
            ), seed)
            iceYesterday -> pick(listOf(
                "Dün 1 buz kullandık, serin güvende 🧊 Bugün alevi tazele!",
                "Buzun seni kurtardı! Bugün sadakayı aksatma.",
                "Dün buz eridi, serin devam ediyor. Bugün verelim mi?"
            ), seed)
            hour >= 19 -> pick(listOf(
                "Az kaldı! Alevin sönmesin!",
                "Gün bitmeden bir sadaka verelim mi? ⏳",
                "Akşam oldu, alevin seni bekliyor 🔥",
                "${s.streak} günlük serin tehlikede, bugün bir sadaka ver!",
                "Küçük bir sadaka bile seriyi kurtarır.",
                "Son saatler! Alevi korumak senin elinde."
            ), seed)
            friday -> pick(listOf(
                "Hayırlı Cumalar! Bugün bir sadaka verelim mi? 🤍",
                "Cuma günü gelmişken bir sadaka ile Cuma'yı karşılayalım.",
                "Cumanız mübarek olsun! Alevi canlı tutalım 🔥"
            ), seed)
            else -> pick(listOf(
                "Bugün bir sadaka verelim mi?",
                "Bugün hangi hayra vesile olalım?",
                "Bugünün sadakası için güzel bir gün.",
                "${s.streak} günlük serin seni bekliyor, devam edelim mi?",
                "Az da olsa düzenli vermek güzel.",
                "Alevi canlı tutalım 🔥",
                "Bugün elini hayra uzatmaya ne dersin?",
                "Gün daha uzun, hayra vesile olmak için bol vakit var."
            ), seed)
        }
    }
}
