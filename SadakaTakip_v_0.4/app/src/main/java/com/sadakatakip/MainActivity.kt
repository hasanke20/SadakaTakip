package com.sadakatakip

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.*
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

class MainActivity : Activity() {
    private val gold = Color.parseColor("#F0D98A"); private val cream = Color.parseColor("#E6F0EA")
    private val dark = Color.parseColor("#0B3D2E"); private val ice = Color.parseColor("#BFE6F5")
    private val dim = Color.argb(150, 230, 240, 234); private val faint = Color.argb(80, 230, 240, 234)
    private val red = Color.parseColor("#FF9E9E")
    private val fmt = DateTimeFormatter.ofPattern("dd.MM.yyyy")

    private var showAll = false
    private var calMonth = YearMonth.now()
    private var selDay: LocalDate? = null
    private var msgShift = 0
    private var areaMode = 0                       // bağış alanları filtresi: 0 Tümü, 1 Yıl, 2 Ay
    private var areaYear = LocalDate.now().year
    private var areaMonth = YearMonth.now()
    private lateinit var holder: LinearLayout
    private lateinit var scroll: ScrollView

    companion object { const val REQ_EXPORT = 11; const val REQ_IMPORT = 12; const val REQ_TREE = 13 }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val need = mutableListOf<String>()
        listOf(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS).forEach {
            if (checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED) need += it
        }
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            need += Manifest.permission.POST_NOTIFICATIONS
        if (need.isNotEmpty()) requestPermissions(need.toTypedArray(), 1)
        Scheduler.scheduleAll(this)

        val root = FrameLayout(this)
        root.addView(ImageView(this).apply { setImageResource(R.drawable.bg_mosque); scaleType = ImageView.ScaleType.CENTER_CROP })
        holder = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(40), dp(16), dp(28)) }
        scroll = ScrollView(this).apply { addView(holder) }
        root.addView(scroll)
        setContentView(root)
    }
    override fun onResume() { super.onResume(); update() }
    override fun onRequestPermissionsResult(r: Int, p: Array<out String>, g: IntArray) = update()

    private fun update() {
        Data.sync(this); Widgets.refresh(this, sync = false); render()
        if (AutoBackup.due(this)) Thread { AutoBackup.run(this) }.start()   // haftalık otomatik yedek
    }

    // ---------- küçük yardımcılar ----------

    private fun dp(i: Int) = (i * resources.displayMetrics.density).toInt()
    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()
    private fun t(text: String, sp: Float, col: Int, bold: Boolean = false, g: Int = Gravity.START) =
        TextView(this).apply { this.text = text; textSize = sp; setTextColor(col); gravity = g; if (bold) setTypeface(null, Typeface.BOLD) }
    private fun lp(w: Int = MATCH_PARENT, h: Int = WRAP_CONTENT, top: Int = 0, weight: Float = 0f) =
        LinearLayout.LayoutParams(w, h, weight).apply { topMargin = dp(top) }
    private fun shape(fill: Int, radius: Int, stroke: Int = 0, oval: Boolean = false, sw: Int = 1) = GradientDrawable().apply {
        setColor(fill); if (oval) this.shape = GradientDrawable.OVAL else cornerRadius = dp(radius).toFloat()
        if (stroke != 0) setStroke(dp(sw), stroke)
    }
    private fun card(top: Int = 12) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(14), dp(16), dp(14))
        background = shape(Color.argb(190, 6, 42, 32), 24, Color.argb(110, 240, 217, 138)); layoutParams = lp(top = top)
    }
    private fun stat(label: String, value: String, valueCol: Int = gold) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(dp(8), dp(12), dp(8), dp(12))
        background = shape(Color.argb(190, 6, 42, 32), 18, Color.argb(90, 240, 217, 138))
        addView(t(value, 20f, valueCol, true, Gravity.CENTER)); addView(t(label, 12f, cream, false, Gravity.CENTER))
    }

    /** Koyu yeşil, yuvarlak köşeli diyalog penceresi gösterir. */
    private fun showStyled(content: View): AlertDialog {
        val d = AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert).setView(content).create()
        d.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        d.show()
        d.window?.setLayout((resources.displayMetrics.widthPixels * 0.92).toInt(), WRAP_CONTENT)
        return d
    }
    private fun dialogBox() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(18), dp(20), dp(16))
        background = shape(dark, 22, Color.argb(140, 240, 217, 138))
    }
    private fun pill(text: String, filled: Boolean) = t(text, 14f, if (filled) dark else gold, true, Gravity.CENTER).apply {
        background = if (filled) shape(gold, 22) else shape(Color.TRANSPARENT, 22, gold)
        setPadding(dp(16), dp(11), dp(16), dp(11))
    }

    // ---------- ana ekran ----------

    private fun render() {
        val keepY = scroll.scrollY
        holder.removeAllViews()
        val s = Data.state(this); val all = Store.load(this); val today = LocalDate.now()
        val hour = java.time.LocalTime.now().hour

        // Üst başlık + ⋮ menüsü
        holder.addView(LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(ImageView(context).apply { setImageResource(R.drawable.app_logo); layoutParams = LinearLayout.LayoutParams(dp(44), dp(44)) })
            addView(t("Sadaka Takip", 24f, gold, true).apply {
                setPadding(dp(12), 0, 0, 0); layoutParams = LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f)
            })
            addView(t("⋮", 28f, gold, true, Gravity.CENTER).apply {
                setPadding(dp(16), dp(4), dp(8), dp(4)); setOnClickListener { showMenu(it) }
            })
        })

        // Kahraman kart: maskot + konuşma balonu + alev + gün
        val milestone = s.doneToday && s.streak in Badges.marks
        val hero = card(16)
        hero.addView(LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(ImageView(context).apply { setImageResource(Mascot.res(s)); layoutParams = LinearLayout.LayoutParams(dp(130), dp(130)) })
            addView(t(Messages.forState(s, hour, today, msgShift), 15f, dark, true).apply {
                background = shape(if (milestone) gold else cream, 18); setPadding(dp(14), dp(12), dp(14), dp(12))
                layoutParams = LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { marginStart = dp(8) }
                setOnClickListener { msgShift++; render() }
            })
        })
        hero.addView(LinearLayout(this).apply {
            gravity = Gravity.CENTER; layoutParams = lp(top = 6)
            addView(ImageView(context).apply { setImageResource(if (s.doneToday) R.drawable.flame_on else R.drawable.flame_off); layoutParams = LinearLayout.LayoutParams(dp(72), dp(72)) })
            addView(t("${s.streak}", 56f, gold, true).apply { setPadding(dp(10), 0, dp(8), 0) })
            addView(t("günlük\nseri", 14f, cream))
        })
        if (today.minusDays(1) in s.iceUsed) {
            hero.addView(t("🧊 Dün 1 buz kullanıldı, serin korundu.", 13f, ice, true, Gravity.CENTER).apply {
                background = shape(Color.argb(50, 191, 230, 245), 14); setPadding(dp(12), dp(8), dp(12), dp(8)); layoutParams = lp(top = 8)
            })
        }
        holder.addView(hero)

        // İstatistikler
        holder.addView(LinearLayout(this).apply {
            layoutParams = lp(top = 12)
            addView(stat("Başlangıç", s.start?.format(fmt) ?: "-").apply { layoutParams = lp(0, WRAP_CONTENT, 0, 1f) })
            addView(stat("En uzun seri", "${s.best} gün").apply { layoutParams = lp(0, WRAP_CONTENT, 0, 1f).apply { marginStart = dp(8) } })
        })
        holder.addView(LinearLayout(this).apply {
            layoutParams = lp(top = 8)
            addView(stat("Toplam bağış", "${s.total}").apply { layoutParams = lp(0, WRAP_CONTENT, 0, 1f) })
            addView(stat("Buz (7 günde 1)", "🧊 ${s.freezes}/2", ice).apply { layoutParams = lp(0, WRAP_CONTENT, 0, 1f).apply { marginStart = dp(8) } })
        })

        // Manuel ekle
        holder.addView(pill("＋  Manuel sadaka ekle", true).apply {
            layoutParams = lp(top = 12); setOnClickListener { showAddDialog(today) }
        })

        // Son 7 gün
        val dates = all.map { it.date }.toSet()
        val names = arrayOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz")
        val week = card(); week.addView(t("Son 7 gün", 16f, gold, true))
        week.addView(LinearLayout(this).apply {
            layoutParams = lp(top = 10)
            for (i in 6 downTo 0) {
                val d = today.minusDays(i.toLong()); val done = d in dates
                addView(LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                    layoutParams = LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f)
                    addView(TextView(context).apply {
                        text = if (done) "✓" else ""; gravity = Gravity.CENTER; setTextColor(dark); setTypeface(null, Typeface.BOLD)
                        background = if (done) shape(gold, 0, oval = true) else shape(Color.TRANSPARENT, 0, if (i == 0) gold else Color.argb(120, 230, 240, 234), oval = true)
                        layoutParams = LinearLayout.LayoutParams(dp(34), dp(34))
                    })
                    addView(t(names[d.dayOfWeek.value - 1], 11f, if (i == 0) gold else cream, i == 0, Gravity.CENTER).apply { setPadding(0, dp(4), 0, 0) })
                })
            }
        })
        holder.addView(week)

        // Rozetler
        val bc = card(); bc.addView(t("🏅 Rozetler", 16f, gold, true))
        bc.addView(LinearLayout(this).apply {
            layoutParams = lp(top = 10)
            Badges.marks.forEach { n ->
                val got = s.streak >= n          // mevcut seri o güne ulaştıysa renkli
                val a = if (got) 1f else 0.25f   // ulaşmadıysa silik
                addView(LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                    layoutParams = LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f)
                    addView(t(Badges.emoji(n), 30f, gold, false, Gravity.CENTER).apply { alpha = a })
                    addView(t(Badges.title(n), 12f, if (got) gold else cream, got, Gravity.CENTER).apply { alpha = a })
                    addView(t("$n gün", 11f, cream, false, Gravity.CENTER).apply { alpha = a })
                })
            }
        })
        val next = Badges.marks.firstOrNull { it > s.streak }
        bc.addView(t(if (next != null) "Sıradaki hedef: $next gün — ${next - s.streak} gün kaldı" else "Tüm rozetleri topladın 👑",
            12f, dim, false, Gravity.CENTER).apply { setPadding(0, dp(10), 0, 0) })
        holder.addView(bc)

        // Takvim + seçili gün
        holder.addView(calendarCard(all, s, today))
        selDay?.let { d -> holder.addView(dayCard(d, all.filter { it.date == d })) }

        // Bağış alanları (ilk 10 + "daha fazla")
        val pool = when (areaMode) {
            1 -> all.filter { it.date.year == areaYear }
            2 -> all.filter { YearMonth.from(it.date) == areaMonth }
            else -> all
        }
        val counts = pool.groupingBy { it.cat }.eachCount().entries.sortedByDescending { it.value }
        val box = card()
        box.addView(LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(t("☪ Bağış alanları", 16f, gold, true).apply { layoutParams = LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f) })
            addView(t("${pool.size} bağış", 12f, dim))
        })
        box.addView(LinearLayout(this).apply {
            layoutParams = lp(top = 10)
            listOf("Tümü", "Yıl", "Ay").forEachIndexed { idx, label ->
                addView(t(label, 13f, if (areaMode == idx) dark else gold, true, Gravity.CENTER).apply {
                    background = if (areaMode == idx) shape(gold, 16) else shape(Color.TRANSPARENT, 16, gold)
                    setPadding(dp(8), dp(7), dp(8), dp(7))
                    layoutParams = LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { if (idx > 0) marginStart = dp(8) }
                    setOnClickListener { areaMode = idx; showAll = false; render() }
                })
            }
        })
        if (areaMode == 1) {
            val minY = all.minOfOrNull { it.date.year } ?: today.year
            box.addView(navRow("$areaYear", areaYear > minY, areaYear < today.year,
                { areaYear--; showAll = false; render() }, { areaYear++; showAll = false; render() }))
        } else if (areaMode == 2) {
            val minM = all.minOfOrNull { YearMonth.from(it.date) } ?: YearMonth.from(today)
            box.addView(navRow("${Tr.months[areaMonth.monthValue - 1]} ${areaMonth.year}",
                areaMonth.isAfter(minM), areaMonth.isBefore(YearMonth.from(today)),
                { areaMonth = areaMonth.minusMonths(1); showAll = false; render() },
                { areaMonth = areaMonth.plusMonths(1); showAll = false; render() }))
        }
        if (counts.isEmpty()) box.addView(t(
            if (areaMode == 0) "Henüz Hayrat Yardım SMS'i bulunamadı. SMS iznini verdiğinden emin ol." else "Bu dönemde kayıt yok.",
            13f, cream).apply { setPadding(0, dp(10), 0, 0) })
        val max = counts.firstOrNull()?.value ?: 1
        (if (showAll) counts else counts.take(10)).forEach { e ->
            box.addView(LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; layoutParams = lp(top = 12)
                addView(LinearLayout(context).apply {
                    addView(t(e.key, 14f, cream).apply { layoutParams = LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f) })
                    addView(t("${e.value} kez", 14f, gold, true))
                })
                addView(LinearLayout(context).apply {
                    layoutParams = lp(h = dp(6), top = 6); weightSum = max.toFloat(); background = shape(Color.argb(70, 230, 240, 234), 3)
                    addView(View(context).apply { background = shape(gold, 3); layoutParams = LinearLayout.LayoutParams(0, MATCH_PARENT, e.value.toFloat()) })
                })
            })
        }
        if (counts.size > 10) box.addView(t(if (showAll) "Daha az göster" else "Daha fazla göster (+${counts.size - 10})", 14f, gold, true, Gravity.CENTER).apply {
            background = shape(Color.TRANSPARENT, 20, gold); setPadding(dp(12), dp(10), dp(12), dp(10)); layoutParams = lp(top = 16)
            setOnClickListener { showAll = !showAll; render() }
        })
        holder.addView(box)

        scroll.post { scroll.scrollTo(0, keepY) }
    }

    // ---------- takvim ----------

    private fun calendarCard(all: List<Donation>, s: State, today: LocalDate): LinearLayout {
        val box = card()
        val doneDays = all.map { it.date }.toSet(); val iceDays = s.iceUsed.toSet()
        val months = arrayOf("Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran", "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık")
        val thisMonth = YearMonth.from(today)
        val canNext = calMonth.isBefore(thisMonth)
        val canPrev = calMonth.isAfter(thisMonth.minusMonths(36))

        box.addView(LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(t("‹", 28f, if (canPrev) gold else faint, true, Gravity.CENTER).apply {
                setPadding(dp(16), 0, dp(16), 0)
                if (canPrev) setOnClickListener { calMonth = calMonth.minusMonths(1); selDay = null; render() }
            })
            addView(t("${months[calMonth.monthValue - 1]} ${calMonth.year}", 16f, gold, true, Gravity.CENTER).apply {
                layoutParams = LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f)
            })
            addView(t("›", 28f, if (canNext) gold else faint, true, Gravity.CENTER).apply {
                setPadding(dp(16), 0, dp(16), 0)
                if (canNext) setOnClickListener { calMonth = calMonth.plusMonths(1); selDay = null; render() }
            })
        })

        val names = arrayOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz")
        box.addView(LinearLayout(this).apply {
            layoutParams = lp(top = 8)
            names.forEach { addView(t(it, 11f, dim, false, Gravity.CENTER).apply { layoutParams = LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f) }) }
        })

        val offset = calMonth.atDay(1).dayOfWeek.value - 1
        val len = calMonth.lengthOfMonth()
        val rows = (offset + len + 6) / 7
        for (r in 0 until rows) {
            box.addView(LinearLayout(this).apply {
                layoutParams = lp(top = 6)
                for (col in 0 until 7) {
                    val n = r * 7 + col - offset + 1
                    val cell = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; layoutParams = LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f) }
                    if (n in 1..len) {
                        val d = calMonth.atDay(n)
                        val done = d in doneDays; val isIce = d in iceDays && !done
                        val future = d.isAfter(today); val sel = d == selDay
                        val fill = when { done -> gold; isIce -> Color.argb(90, 191, 230, 245); else -> Color.TRANSPARENT }
                        val stroke = when { sel -> Color.WHITE; d == today -> if (done) cream else gold; isIce -> ice; else -> 0 }
                        val txt = when { done -> dark; future -> faint; else -> cream }
                        cell.addView(TextView(context).apply {
                            text = "$n"; textSize = 13f; gravity = Gravity.CENTER; setTextColor(txt)
                            if (done || sel || d == today) setTypeface(null, Typeface.BOLD)
                            background = shape(fill, 0, stroke, oval = true, sw = if (sel || d == today) 2 else 1)
                            layoutParams = LinearLayout.LayoutParams(dp(36), dp(36))
                            if (!future) setOnClickListener { selDay = if (selDay == d) null else d; render() }
                        })
                        val holy = HolyDays.on(d) != null
                        cell.addView(t(if (holy) "☪" else if (d.dayOfWeek == DayOfWeek.FRIDAY) "•" else " ", 10f, if (holy) gold else dim, false, Gravity.CENTER))
                    }
                    addView(cell)
                }
            })
        }
        box.addView(t("Altın: verilen gün  •  Mavi: buzla korunan  •  ☪ dini gün  •  Cuma", 11f, dim, false, Gravity.CENTER).apply { setPadding(0, dp(10), 0, 0) })
        return box
    }

    private fun dayCard(d: LocalDate, list: List<Donation>): LinearLayout {
        val box = card()
        box.addView(t(d.format(fmt), 16f, gold, true))
        HolyDays.on(d)?.let { box.addView(t("☪ ${it.name}", 13f, gold).apply { setPadding(0, dp(4), 0, 0) }) }
        if (d.dayOfWeek == DayOfWeek.FRIDAY) box.addView(t("🤍 Cuma", 12f, dim).apply { setPadding(0, dp(2), 0, 0) })
        if (list.isEmpty()) box.addView(t("Bu güne ait kayıt yok.", 13f, cream).apply { setPadding(0, dp(8), 0, 0) })
        list.forEach { e ->
            box.addView(LinearLayout(this).apply {
                gravity = Gravity.CENTER_VERTICAL; layoutParams = lp(top = 10)
                addView(LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f)
                    addView(t(e.cat, 14f, cream))
                    if (e.note.isNotBlank()) addView(t(e.note, 12f, dim))
                    addView(t(if (e.manual) "Elle eklendi" else "SMS", 11f, if (e.manual) ice else dim))
                })
                if (e.manual) addView(t("Sil", 13f, red, true).apply {
                    setPadding(dp(12), dp(8), dp(4), dp(8)); setOnClickListener { confirmDelete(e) }
                })
            })
        }
        box.addView(pill("＋  Bu güne ekle", false).apply { layoutParams = lp(top = 14); setOnClickListener { showAddDialog(d) } })
        return box
    }

    private fun confirmDelete(e: Donation) {
        AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
            .setTitle("Kayıt silinsin mi?")
            .setMessage("${e.cat} — ${e.date.format(fmt)}")
            .setPositiveButton("Sil") { _, _ -> Store.deleteManual(this, e.id); update() }
            .setNegativeButton("Vazgeç", null).show()
    }

    // ---------- manuel ekleme ----------

    private fun showAddDialog(initial: LocalDate) {
        var date = initial
        lateinit var dialog: AlertDialog
        val lay = dialogBox()
        lay.addView(t("Manuel sadaka ekle", 18f, gold, true))

        val dateBtn = t("📅  ${date.format(fmt)}", 15f, cream, true).apply {
            background = shape(Color.argb(60, 230, 240, 234), 12); setPadding(dp(14), dp(12), dp(14), dp(12)); layoutParams = lp(top = 14)
        }
        dateBtn.setOnClickListener {
            val picker = DatePickerDialog(this, { _, y, m, d ->
                date = LocalDate.of(y, m + 1, d); dateBtn.text = "📅  ${date.format(fmt)}"
            }, date.year, date.monthValue - 1, date.dayOfMonth)
            picker.datePicker.maxDate = System.currentTimeMillis()
            picker.show()
        }
        lay.addView(dateBtn)

        val catInput = EditText(this).apply {
            setText("Elden sadaka"); hint = "Kategori"; textSize = 15f; setSingleLine(true); setSelectAllOnFocus(true)
            setTextColor(Color.WHITE); setHintTextColor(dim)
            background = shape(Color.argb(60, 230, 240, 234), 12); setPadding(dp(14), dp(12), dp(14), dp(12)); layoutParams = lp(top = 12)
        }
        lay.addView(catInput)

        val chipRow = LinearLayout(this)
        listOf("Elden sadaka", "Kumbara", "Gıda / ihtiyaç", "Kurum bağışı").forEach { ch ->
            chipRow.addView(t(ch, 12f, gold).apply {
                background = shape(Color.TRANSPARENT, 16, gold); setPadding(dp(12), dp(6), dp(12), dp(6))
                layoutParams = lp(w = WRAP_CONTENT).apply { marginEnd = dp(8) }
                setOnClickListener { catInput.setText(ch); catInput.setSelection(ch.length) }
            })
        }
        lay.addView(HorizontalScrollView(this).apply {
            addView(chipRow); isHorizontalScrollBarEnabled = false; layoutParams = lp(top = 10)
        })

        val noteInput = EditText(this).apply {
            hint = "Not (isteğe bağlı)"; textSize = 14f; setSingleLine(true)
            setTextColor(Color.WHITE); setHintTextColor(dim)
            background = shape(Color.argb(60, 230, 240, 234), 12); setPadding(dp(14), dp(12), dp(14), dp(12)); layoutParams = lp(top = 12)
        }
        lay.addView(noteInput)

        val btns = LinearLayout(this).apply { gravity = Gravity.END; layoutParams = lp(top = 18) }
        btns.addView(t("Vazgeç", 14f, cream, true).apply {
            setPadding(dp(16), dp(11), dp(16), dp(11)); setOnClickListener { dialog.dismiss() }
        })
        btns.addView(t("Kaydet", 14f, dark, true).apply {
            background = shape(gold, 22); setPadding(dp(22), dp(11), dp(22), dp(11))
            setOnClickListener {
                val cat = catInput.text.toString().trim()
                if (cat.isEmpty()) { toast("Kategori boş olamaz"); return@setOnClickListener }
                Store.addManual(this@MainActivity, date, cat, noteInput.text.toString())
                calMonth = YearMonth.from(date); selDay = date
                dialog.dismiss(); update(); Notifier.celebrate(this@MainActivity)
            }
        })
        lay.addView(btns)
        dialog = showStyled(lay)
    }

    // ---------- ⋮ menü, ayarlar, yedekleme ----------

    private fun showMenu(anchor: View) {
        val m = PopupMenu(this, anchor)
        m.menu.add(0, 4, 0, "📊  Yıllık özet")
        m.menu.add(0, 1, 1, "⚙  Ayarlar")
        m.menu.add(0, 2, 2, "⬆  Yedeği dışa aktar")
        m.menu.add(0, 3, 3, "⬇  Yedekten geri yükle")
        m.setOnMenuItemClickListener {
            when (it.itemId) { 1 -> showSettings(); 2 -> exportBackup(); 3 -> importBackup(); 4 -> showYearSummary() }
            true
        }
        m.show()
    }

    private fun showSettings() {
        lateinit var dialog: AlertDialog
        val lay = dialogBox()
        lay.addView(t("⚙  Ayarlar", 18f, gold, true))

        lay.addView(Switch(this).apply {
            text = "Hatırlatıcılar"; textSize = 15f; setTextColor(cream); isChecked = Settings.remindOn(this@MainActivity)
            layoutParams = lp(top = 16)
            setOnCheckedChangeListener { _, on -> Settings.setRemindOn(this@MainActivity, on); Scheduler.scheduleAll(this@MainActivity) }
        })
        lay.addView(t("Bugün sadaka verilmediyse, seçtiğin saatlerde bildirim gelir.", 12f, dim).apply { setPadding(0, dp(4), 0, 0) })

        lay.addView(t("Hatırlatma saatleri", 14f, gold, true).apply { setPadding(0, dp(16), 0, 0) })
        val timesBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val addBtn = pill("＋  Saat ekle", false).apply { layoutParams = lp(top = 10) }
        fun fillTimes() {
            timesBox.removeAllViews()
            val l = Settings.reminders(this@MainActivity)
            if (l.isEmpty()) timesBox.addView(t("Hiç saat yok.", 13f, dim).apply { setPadding(0, dp(8), 0, 0) })
            l.forEach { m ->
                timesBox.addView(LinearLayout(this@MainActivity).apply {
                    gravity = Gravity.CENTER_VERTICAL; layoutParams = lp(top = 8)
                    background = shape(Color.argb(60, 230, 240, 234), 12); setPadding(dp(14), dp(4), dp(6), dp(4))
                    addView(t("⏰  ${Settings.fmt(m)}", 16f, cream, true).apply { layoutParams = LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f) })
                    addView(t("✕", 18f, red, true, Gravity.CENTER).apply {
                        setPadding(dp(14), dp(10), dp(14), dp(10))
                        setOnClickListener {
                            Settings.setReminders(this@MainActivity, Settings.reminders(this@MainActivity) - m)
                            Scheduler.scheduleAll(this@MainActivity); fillTimes()
                        }
                    })
                })
            }
            addBtn.visibility = if (l.size >= 5) View.GONE else View.VISIBLE
        }
        addBtn.setOnClickListener {
            TimePickerDialog(this, { _, h, mi ->
                Settings.setReminders(this, Settings.reminders(this) + (h * 60 + mi))
                Scheduler.scheduleAll(this); fillTimes()
            }, 23, 0, true).show()
        }
        fillTimes()
        lay.addView(timesBox); lay.addView(addBtn)

        lay.addView(t("Dini günler", 14f, gold, true).apply { setPadding(0, dp(22), 0, 0) })
        timeRow(lay, "Cuma hatırlatması", "Her Cuma seçtiğin saatte bildirim gelir.",
            Settings.cumaOn(this), Settings.cumaMin(this),
            { v -> Settings.setCumaOn(this, v); Scheduler.scheduleAll(this) },
            { m -> Settings.setCumaMin(this, m); Scheduler.scheduleAll(this) })
        timeRow(lay, "Kandil, bayram ve arefe", "Kandil geceleri, Kadir Gecesi, bayramlar, arefe, Ramazan başlangıcı, Hicri yılbaşı ve Aşure günü için (Diyanet takvimi, 2026-2027).",
            Settings.holyOn(this), Settings.holyMin(this),
            { v -> Settings.setHolyOn(this, v); Scheduler.scheduleAll(this) },
            { m -> Settings.setHolyMin(this, m); Scheduler.scheduleAll(this) })

        lay.addView(t("Özetler", 14f, gold, true).apply { setPadding(0, dp(22), 0, 0) })
        timeRow(lay, "Haftalık ve aylık özet", "Pazar akşamı haftalık, ayın son günü aylık özet bildirimi gelir. Yıl sonunda yıllık özet de hatırlatılır.",
            Settings.sumOn(this), Settings.sumMin(this),
            { v -> Settings.setSumOn(this, v); Scheduler.scheduleAll(this) },
            { m -> Settings.setSumMin(this, m); Scheduler.scheduleAll(this) })

        lay.addView(Switch(this).apply {
            text = "Buz ve rozet bildirimleri"; textSize = 15f; setTextColor(cream); isChecked = Settings.iceOn(this@MainActivity)
            layoutParams = lp(top = 20)
            setOnCheckedChangeListener { _, on -> Settings.setIceOn(this@MainActivity, on) }
        })
        lay.addView(t("Buz kullanıldığında ve 7/30/100/365. güne ulaştığında haber verir.", 12f, dim).apply { setPadding(0, dp(4), 0, 0) })

        lay.addView(t("Otomatik yedekleme", 14f, gold, true).apply { setPadding(0, dp(22), 0, 0) })
        val bkStatus = t("", 12f, dim).apply { setPadding(0, dp(6), 0, 0) }
        fun bkText() {
            val tree = Settings.bkTree(this@MainActivity)
            bkStatus.text = if (tree == null) "Klasör seçilmedi. Bir klasör seçersen haftada bir otomatik yedek alınır."
            else "Klasör: ${folderName(tree)}\nSon yedek: ${Settings.bkLast(this@MainActivity)?.format(fmt) ?: "henüz yok"}" +
                (Settings.bkErr(this@MainActivity)?.let { "\nSon hata: $it" } ?: "")
        }
        bkText()
        lay.addView(bkStatus)
        lay.addView(Switch(this).apply {
            text = "Haftada bir otomatik yedek"; textSize = 15f; setTextColor(cream); isChecked = Settings.bkOn(this@MainActivity)
            layoutParams = lp(top = 10)
            setOnCheckedChangeListener { _, on -> Settings.setBkOn(this@MainActivity, on) }
        })
        lay.addView(LinearLayout(this).apply {
            layoutParams = lp(top = 10)
            addView(pill("📁 Klasör seç", false).apply {
                layoutParams = LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f)
                setOnClickListener {
                    dialog.dismiss()
                    startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).addFlags(
                        Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION), REQ_TREE)
                }
            })
            addView(pill("Şimdi yedekle", false).apply {
                layoutParams = LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { marginStart = dp(8) }
                setOnClickListener {
                    if (Settings.bkTree(this@MainActivity) == null) { toast("Önce bir klasör seç"); return@setOnClickListener }
                    Thread {
                        val ok = AutoBackup.run(this@MainActivity)
                        runOnUiThread { toast(if (ok) "Yedek alındı ✓" else "Yedek alınamadı: ${Settings.bkErr(this@MainActivity) ?: ""}"); bkText() }
                    }.start()
                }
            })
        })

        lay.addView(t("Kapat", 14f, dark, true, Gravity.CENTER).apply {
            background = shape(gold, 22); setPadding(dp(22), dp(11), dp(22), dp(11)); layoutParams = lp(top = 20)
            setOnClickListener { dialog.dismiss() }
        })
        val ver = try { packageManager.getPackageInfo(packageName, 0).versionName ?: "?" } catch (e: Exception) { "?" }
        lay.addView(t("Sadaka Takip • Sürüm $ver", 12f, dim, false, Gravity.CENTER).apply { setPadding(0, dp(14), 0, 0) })
        dialog = showStyled(ScrollView(this).apply { addView(lay) })
    }

    private fun exportBackup() {
        val i = Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/json")
            .putExtra(Intent.EXTRA_TITLE, "sadaka-takip-yedek-${LocalDate.now()}.json")
        startActivityForResult(i, REQ_EXPORT)
    }

    private fun importBackup() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")
        startActivityForResult(i, REQ_IMPORT)
    }

    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        if (res != RESULT_OK) return
        val uri = data?.data ?: return
        try {
            when (req) {
                REQ_EXPORT -> {
                    contentResolver.openOutputStream(uri, "wt")?.use { it.write(Store.exportJson(this).toByteArray(Charsets.UTF_8)) }
                    toast("Yedek kaydedildi ✓")
                }
                REQ_IMPORT -> {
                    val text = contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
                        ?: throw IllegalStateException("Dosya okunamadı")
                    val n = Store.importJson(this, text)
                    Scheduler.scheduleAll(this); update()
                    toast("Yedek yüklendi ✓ ($n yeni manuel kayıt eklendi)")
                }
                REQ_TREE -> {
                    contentResolver.takePersistableUriPermission(uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                    Settings.setBkTree(this, uri.toString()); Settings.setBkOn(this, true)
                    Thread {
                        val ok = AutoBackup.run(this)
                        runOnUiThread { toast(if (ok) "Klasör seçildi, ilk yedek alındı ✓" else "Klasör kaydedildi ama yedek alınamadı: ${Settings.bkErr(this) ?: ""}") }
                    }.start()
                }
            }
        } catch (e: Exception) {
            toast(if (req == REQ_TREE) "Klasör seçilemedi. Başka bir klasör dene." else "İşlem başarısız. Geçerli bir Sadaka Takip yedeği olduğundan emin ol.")
        }
    }

    private fun folderName(tree: String): String {
        val seg = Uri.parse(tree).lastPathSegment ?: return tree
        val name = seg.substringAfter(':')
        return if (name.isBlank()) "Ana klasör" else name
    }

    /** ‹ etiket › şeklinde gezinme satırı. */
    private fun navRow(label: String, canPrev: Boolean, canNext: Boolean, onPrev: () -> Unit, onNext: () -> Unit) =
        LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL; layoutParams = lp(top = 6)
            addView(t("‹", 26f, if (canPrev) gold else faint, true, Gravity.CENTER).apply {
                setPadding(dp(16), 0, dp(16), 0); if (canPrev) setOnClickListener { onPrev() }
            })
            addView(t(label, 15f, gold, true, Gravity.CENTER).apply { layoutParams = LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f) })
            addView(t("›", 26f, if (canNext) gold else faint, true, Gravity.CENTER).apply {
                setPadding(dp(16), 0, dp(16), 0); if (canNext) setOnClickListener { onNext() }
            })
        }

    /** Ayarlar ekranı için: anahtar + saat seçici + açıklama. */
    private fun timeRow(parent: LinearLayout, label: String, hint: String, on: Boolean, min: Int,
                        onToggle: (Boolean) -> Unit, onTime: (Int) -> Unit) {
        parent.addView(Switch(this).apply {
            text = label; textSize = 15f; setTextColor(cream); isChecked = on; layoutParams = lp(top = 14)
            setOnCheckedChangeListener { _, v -> onToggle(v) }
        })
        var cur = min
        val tb = t("⏰  ${Settings.fmt(cur)}", 14f, gold, true).apply {
            background = shape(Color.TRANSPARENT, 16, gold); setPadding(dp(14), dp(6), dp(14), dp(6)); layoutParams = lp(w = WRAP_CONTENT, top = 8)
        }
        tb.setOnClickListener {
            TimePickerDialog(this, { _, h, m ->
                cur = h * 60 + m; tb.text = "⏰  ${Settings.fmt(cur)}"; onTime(cur)
            }, cur / 60, cur % 60, true).show()
        }
        parent.addView(tb)
        parent.addView(t(hint, 12f, dim).apply { setPadding(0, dp(4), 0, 0) })
    }

    // ---------- yıllık özet ----------

    private fun showYearSummary() {
        lateinit var dialog: AlertDialog
        val all = Store.load(this); val today = LocalDate.now()
        val minY = all.minOfOrNull { it.date.year } ?: today.year
        var year = today.year
        val streaks = dailyStreaks(this, today)
        val iceAll = Data.state(this, today).iceUsed
        val lay = dialogBox()
        val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        fun row(label: String, value: String) {
            body.addView(LinearLayout(this@MainActivity).apply {
                gravity = Gravity.CENTER_VERTICAL; layoutParams = lp(top = 10)
                background = shape(Color.argb(45, 230, 240, 234), 12); setPadding(dp(14), dp(11), dp(14), dp(11))
                addView(t(label, 14f, cream).apply { layoutParams = LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f) })
                addView(t(value, 15f, gold, true))
            })
        }

        fun fill() {
            body.removeAllViews()
            val from = LocalDate.of(year, 1, 1)
            val to = if (year == today.year) today else LocalDate.of(year, 12, 31)
            val r = Stats.range(all, from, to)
            if (r.entries == 0) {
                body.addView(t("Bu yıl için kayıt yok.", 14f, cream).apply { setPadding(0, dp(14), 0, dp(4)) })
                return
            }
            val best = streaks.filter { it.key.year == year }.values.maxOrNull() ?: 0
            val ice = iceAll.count { it.year == year }
            val monthDays = all.filter { it.date.year == year }.groupBy { it.date.monthValue }
                .mapValues { e -> e.value.map { it.date }.toSet().size }
            val bestMonth = monthDays.entries.maxByOrNull { it.value }
            row("Sadaka verilen gün", "${r.days} / ${r.span}  (%${r.days * 100 / r.span})")
            row("Toplam bağış", "${r.entries}")
            row("En uzun seri", "$best gün")
            row("En aktif ay", bestMonth?.let { "${Tr.months[it.key - 1]} (${it.value} gün)" } ?: "-")
            row("Kullanılan buz", "🧊 $ice")
            body.addView(t("En çok verilen alanlar", 14f, gold, true).apply { setPadding(0, dp(16), 0, 0) })
            r.top.take(3).forEachIndexed { idx, e ->
                body.addView(t("${idx + 1}. ${e.first} — ${e.second} kez", 13f, cream).apply { setPadding(0, dp(6), 0, 0) })
            }
        }

        val nav = LinearLayout(this)
        fun fillNav() {
            nav.removeAllViews()
            nav.addView(navRow("$year özetin", year > minY, year < today.year,
                { year--; fillNav(); fill() }, { year++; fillNav(); fill() }))
        }
        lay.addView(t("📊  Yıllık özet", 18f, gold, true))
        fillNav(); lay.addView(nav); fill(); lay.addView(body)
        lay.addView(t("Kapat", 14f, dark, true, Gravity.CENTER).apply {
            background = shape(gold, 22); setPadding(dp(22), dp(11), dp(22), dp(11)); layoutParams = lp(top = 20)
            setOnClickListener { dialog.dismiss() }
        })
        dialog = showStyled(ScrollView(this).apply { addView(lay) })
    }
}
