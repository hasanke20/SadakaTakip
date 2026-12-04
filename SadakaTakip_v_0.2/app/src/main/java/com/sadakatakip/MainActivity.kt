package com.sadakatakip

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class MainActivity : Activity() {
    private val gold = Color.parseColor("#F0D98A"); private val cream = Color.parseColor("#E6F0EA")
    private val dark = Color.parseColor("#0B3D2E"); private val ice = Color.parseColor("#BFE6F5")
    private var showAll = false
    private lateinit var holder: LinearLayout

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
        root.addView(ScrollView(this).apply { addView(holder) })
        setContentView(root)
    }
    override fun onResume() { super.onResume(); update() }
    override fun onRequestPermissionsResult(r: Int, p: Array<out String>, g: IntArray) = update()

    private fun update() { Data.sync(this); Widgets.refresh(this, sync = false); render() }

    private fun dp(i: Int) = (i * resources.displayMetrics.density).toInt()
    private fun t(text: String, sp: Float, col: Int, bold: Boolean = false, g: Int = Gravity.START) =
        TextView(this).apply { this.text = text; textSize = sp; setTextColor(col); gravity = g; if (bold) setTypeface(null, Typeface.BOLD) }
    private fun lp(w: Int = MATCH_PARENT, h: Int = WRAP_CONTENT, top: Int = 0, weight: Float = 0f) =
        LinearLayout.LayoutParams(w, h, weight).apply { topMargin = dp(top) }
    private fun shape(fill: Int, radius: Int, stroke: Int = 0, oval: Boolean = false) = GradientDrawable().apply {
        setColor(fill); if (oval) this.shape = GradientDrawable.OVAL else cornerRadius = dp(radius).toFloat()
        if (stroke != 0) setStroke(dp(1), stroke)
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

    private fun render() {
        holder.removeAllViews()
        val s = Data.state(this); val all = Store.load(this); val today = LocalDate.now()
        val fmt = DateTimeFormatter.ofPattern("dd.MM.yyyy")

        holder.addView(LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(ImageView(context).apply { setImageResource(R.drawable.app_logo); layoutParams = LinearLayout.LayoutParams(dp(44), dp(44)) })
            addView(t("Sadaka Takip", 24f, gold, true).apply { setPadding(dp(12), 0, 0, 0) })
        })

        // Kahraman kart: maskot + konuşma balonu + alev + gün
        val hero = card(16)
        val bubbleText = when {
            s.doneToday -> "Maşallah! Bugünkü sadakan tamam ✓"
            s.streak == 0 -> "Yeni bir seri başlatalım mı?"
            java.time.LocalTime.now().hour >= 19 -> "Az kaldı! Alevin sönmesin!"
            else -> "Bugün bir sadaka verelim mi?"
        }
        hero.addView(LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(ImageView(context).apply { setImageResource(Mascot.res(s)); layoutParams = LinearLayout.LayoutParams(dp(130), dp(130)) })
            addView(t(bubbleText, 15f, dark, true).apply {
                background = shape(cream, 18); setPadding(dp(14), dp(12), dp(14), dp(12))
                layoutParams = LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { marginStart = dp(8) }
            })
        })
        hero.addView(LinearLayout(this).apply {
            gravity = Gravity.CENTER; layoutParams = lp(top = 6)
            addView(ImageView(context).apply { setImageResource(if (s.doneToday) R.drawable.flame_on else R.drawable.flame_off); layoutParams = LinearLayout.LayoutParams(dp(72), dp(72)) })
            addView(t("${s.streak}", 56f, gold, true).apply { setPadding(dp(10), 0, dp(8), 0) })
            addView(t("günlük\nseri", 14f, cream))
        })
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

        // Bağış alanları (ilk 10 + "daha fazla")
        val counts = all.groupingBy { it.cat }.eachCount().entries.sortedByDescending { it.value }
        val box = card(); box.addView(t("☪ Bağış alanları", 16f, gold, true))
        if (counts.isEmpty()) box.addView(t("Henüz Hayrat Yardım SMS'i bulunamadı. SMS iznini verdiğinden emin ol.", 13f, cream).apply { setPadding(0, dp(8), 0, 0) })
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
    }
}
