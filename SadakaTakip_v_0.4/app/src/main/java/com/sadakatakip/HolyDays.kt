package com.sadakatakip

import java.time.LocalDate

/**
 * type: 0 = kandil, 1 = Kadir Gecesi, 2 = bayram günü, 3 = arefe, 4 = Ramazan başlangıcı, 5 = diğer (Hicri yılbaşı, Aşure)
 * Kandil geceleri tabloda yazan tarihin AKŞAMINDA başlar.
 */
data class HolyDay(val date: LocalDate, val name: String, val type: Int)

/**
 * Diyanet İşleri Başkanlığı dini günler takvimi (2026 ve 2027).
 * 2028 ve sonrası için tablo güncellenmeli; tablo bitince uygulama yalnızca Cuma hatırlatmasına devam eder.
 * Yeni yıl eklemek için aşağıdaki listeye satır eklemek yeterli.
 */
object HolyDays {
    private fun h(y: Int, m: Int, d: Int, name: String, type: Int) = HolyDay(LocalDate.of(y, m, d), name, type)

    val list: List<HolyDay> = listOf(
        // ---- 2026 ----
        h(2026, 1, 15, "Miraç Kandili", 0),
        h(2026, 2, 2, "Berat Kandili", 0),
        h(2026, 2, 19, "Ramazan-ı Şerif Başlangıcı", 4),
        h(2026, 3, 16, "Kadir Gecesi", 1),
        h(2026, 3, 19, "Ramazan Bayramı Arefesi", 3),
        h(2026, 3, 20, "Ramazan Bayramı (1. Gün)", 2),
        h(2026, 3, 21, "Ramazan Bayramı (2. Gün)", 2),
        h(2026, 3, 22, "Ramazan Bayramı (3. Gün)", 2),
        h(2026, 5, 26, "Kurban Bayramı Arefesi", 3),
        h(2026, 5, 27, "Kurban Bayramı (1. Gün)", 2),
        h(2026, 5, 28, "Kurban Bayramı (2. Gün)", 2),
        h(2026, 5, 29, "Kurban Bayramı (3. Gün)", 2),
        h(2026, 5, 30, "Kurban Bayramı (4. Gün)", 2),
        h(2026, 6, 16, "Hicri Yılbaşı", 5),
        h(2026, 6, 25, "Aşure Günü", 5),
        h(2026, 8, 24, "Mevlid Kandili", 0),
        h(2026, 12, 10, "Regaip Kandili", 0),
        // ---- 2027 ----
        h(2027, 1, 4, "Miraç Kandili", 0),
        h(2027, 1, 22, "Berat Kandili", 0),
        h(2027, 2, 8, "Ramazan-ı Şerif Başlangıcı", 4),
        h(2027, 3, 5, "Kadir Gecesi", 1),
        h(2027, 3, 8, "Ramazan Bayramı Arefesi", 3),
        h(2027, 3, 9, "Ramazan Bayramı (1. Gün)", 2),
        h(2027, 3, 10, "Ramazan Bayramı (2. Gün)", 2),
        h(2027, 3, 11, "Ramazan Bayramı (3. Gün)", 2),
        h(2027, 5, 15, "Kurban Bayramı Arefesi", 3),
        h(2027, 5, 16, "Kurban Bayramı (1. Gün)", 2),
        h(2027, 5, 17, "Kurban Bayramı (2. Gün)", 2),
        h(2027, 5, 18, "Kurban Bayramı (3. Gün)", 2),
        h(2027, 5, 19, "Kurban Bayramı (4. Gün)", 2),
        h(2027, 6, 6, "Hicri Yılbaşı", 5),
        h(2027, 6, 15, "Aşure Günü", 5),
        h(2027, 8, 13, "Mevlid Kandili", 0),
        h(2027, 12, 2, "Regaip Kandili", 0),
        h(2027, 12, 24, "Miraç Kandili", 0)
    )

    private val byDate: Map<LocalDate, HolyDay> = list.associateBy { it.date }

    fun on(d: LocalDate): HolyDay? = byDate[d]

    /** Kısa tebrik cümlesi. */
    fun greeting(h: HolyDay): String = when (h.type) {
        0 -> "Bu akşam ${h.name}. Kandiliniz mübarek olsun 🕯️"
        1 -> "Bu akşam ${h.name}. Geceniz mübarek olsun 🌙"
        2 -> "${h.name}. Bayramınız mübarek olsun 🎉"
        3 -> "${h.name}. Hayırlı arefeler 🤲"
        4 -> "Hayırlı Ramazanlar! ${h.name} 🌙"
        else -> "${h.name} mübarek olsun 🤲"
    }

    /** Maskot balonu için: tebrik + sadaka durumuna göre ek cümle. */
    fun bubble(h: HolyDay, done: Boolean): String =
        greeting(h) + if (done) " Sadakan da tamam ✓" else " Bugün bir sadaka verelim mi?"

    fun notifyTitle(h: HolyDay): String = "☪ ${h.name}"

    fun notifyBody(h: HolyDay, done: Boolean): String =
        greeting(h) + if (done) " Bugünkü sadakan da tamam, Allah kabul etsin." else " Bugünü bir sadaka ile bereketlendirelim mi?"
}
