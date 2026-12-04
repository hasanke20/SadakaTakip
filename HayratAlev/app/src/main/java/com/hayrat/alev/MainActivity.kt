package com.hayrat.alev

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import java.time.format.DateTimeFormatter

class MainActivity : Activity() {
    private val bg = Color.parseColor("#0B3D2E"); private val gold = Color.parseColor("#F0D98A")
    private val cream = Color.parseColor("#E6F0EA")

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val need = mutableListOf<String>()
        listOf(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS).forEach {
            if (checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED) need += it
        }
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            need += Manifest.permission.POST_NOTIFICATIONS
        if (need.isNotEmpty()) requestPermissions(need.toTypedArray(), 1)
        Scheduler.schedule(this)
    }
    override fun onResume() { super.onResume(); refresh() }
    override fun onRequestPermissionsResult(r: Int, p: Array<out String>, g: IntArray) { refresh() }

    private fun refresh() {
        Data.sync(this); FlameWidget.refresh(this); render()
    }
    private fun dp(i: Int) = (i * resources.displayMetrics.density).toInt()
    private fun tv(t: String, sp: Float, col: Int, bold: Boolean = false, g: Int = Gravity.START) =
        TextView(this).apply { text = t; textSize = sp; setTextColor(col); gravity = g
            if (bold) setTypeface(null, Typeface.BOLD); setPadding(0, dp(4), 0, dp(4)) }

    private fun render() {
        val s = Data.state(this); val fmt = DateTimeFormatter.ofPattern("dd.MM.yyyy")
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(24), dp(48), dp(24), dp(24)) }
        col.addView(tv("🔥", 80f, if (s.doneToday) Color.WHITE else Color.parseColor("#55FFFFFF"), g = Gravity.CENTER).also { it.alpha = if (s.doneToday) 1f else 0.3f })
        col.addView(tv("${s.streak} gün", 40f, gold, true, Gravity.CENTER))
        col.addView(tv(if (s.doneToday) "Bugün tamam ✓ Allah kabul etsin" else "Alevini yakmak için bugün sadaka ver", 14f, cream, g = Gravity.CENTER))
        col.addView(tv("🧊 Buz: ${s.freezes}/2   (her 7 günde 1 buz kazanırsın)", 14f, Color.parseColor("#BFE6F5"), g = Gravity.CENTER))
        col.addView(tv("\nBaşlangıç: ${s.start?.format(fmt) ?: "-"}", 15f, cream))
        col.addView(tv("En uzun seri: ${s.best} gün   •   Toplam bağış: ${s.total}", 15f, cream))
        col.addView(tv("\n☪ Bağış alanları", 18f, gold, true))
        val counts = Store.load(this).groupingBy { it.cat }.eachCount().entries.sortedByDescending { it.value }
        if (counts.isEmpty()) col.addView(tv("Henüz Hayrat SMS'i bulunamadı. SMS iznini verdiğinden emin ol.", 14f, cream))
        counts.forEach { col.addView(tv("•  ${it.key}  —  ${it.value} kez", 15f, cream)) }
        col.addView(Button(this).apply { text = "Yeniden tara"; setOnClickListener { refresh() } })
        setContentView(ScrollView(this).apply { setBackgroundColor(bg); addView(col) })
    }
}
