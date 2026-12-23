package com.example.keyviewer

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.SharedPreferences
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.view.*
import android.widget.LinearLayout
import android.widget.TextView

/** Satu tombol -> 1 titik (keymap) atau beberapa titik berurutan (macro). */
class Bind(val key: Int, val delay: Int, val points: List<Pair<Int, Int>>)

object Binds {
    fun load(sp: SharedPreferences): List<Bind> = (sp.getString("binds", "") ?: "").lines().mapNotNull { l ->
        val p = l.split("|")
        if (p.size != 3) null else Bind(p[0].toInt(), p[1].toInt(),
            p[2].split(";").map { val (x, y) = it.split(","); x.toInt() to y.toInt() })
    }
    fun save(sp: SharedPreferences, list: List<Bind>) = sp.edit().putString("binds",
        list.joinToString("\n") { b -> "${b.key}|${b.delay}|" + b.points.joinToString(";") { "${it.first},${it.second}" } }).apply()
}

class MacroEngine(private val service: AccessibilityService) {
    private val wm = service.getSystemService(AccessibilityService.WINDOW_SERVICE) as WindowManager
    private val views = ArrayList<View>()
    private val markers = ArrayList<View>()

    /** true = tombol dipakai keymap, jangan diteruskan ke game. */
    fun handle(e: KeyEvent): Boolean {
        val sp = Prefs.sp(service)
        if (!sp.getBoolean("macro_on", false) || views.isNotEmpty()) return false
        val b = Binds.load(sp).firstOrNull { it.key == e.keyCode } ?: return false
        if (e.action == KeyEvent.ACTION_DOWN && e.repeatCount == 0) {
            val g = GestureDescription.Builder()
            b.points.forEachIndexed { i, (x, y) ->
                val path = Path().apply { moveTo(x.toFloat(), y.toFloat()) }
                g.addStroke(GestureDescription.StrokeDescription(path, i * b.delay.toLong(), 25L))
            }
            service.dispatchGesture(g.build(), null, null)
        }
        return true
    }

    private fun dp(v: Int) = (v * service.resources.displayMetrics.density).toInt()

    private fun window(v: View, px: Int, py: Int): WindowManager.LayoutParams {
        val p = WindowManager.LayoutParams(-2, -2, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT)
        p.gravity = Gravity.TOP or Gravity.START
        p.x = px; p.y = py
        wm.addView(v, p); views.add(v)
        return p
    }

    private fun chip(t: String, color: Int) = TextView(service).apply {
        text = t; textSize = 14f; setTextColor(-1); gravity = Gravity.CENTER
        setPadding(dp(12), dp(10), dp(12), dp(10))
        background = GradientDrawable().apply { setColor(color); cornerRadius = dp(22).toFloat(); setStroke(dp(1), -1) }
    }

    private fun addMarker() {
        if (markers.size >= 10) return
        val m = chip("${markers.size + 1}", 0xCC8B5CFF.toInt()).apply { minWidth = dp(44) }
        val p = window(m, dp(120 + markers.size * 30), dp(140))
        var ox = 0f; var oy = 0f
        m.setOnTouchListener { _, e ->
            if (e.action == MotionEvent.ACTION_DOWN) { ox = e.rawX - p.x; oy = e.rawY - p.y }
            else { p.x = (e.rawX - ox).toInt(); p.y = (e.rawY - oy).toInt(); wm.updateViewLayout(m, p) }
            true
        }
        markers.add(m)
    }

    fun edit(key: Int, delay: Int) {
        close()
        val bar = LinearLayout(service)
        fun button(t: String, action: () -> Unit) = bar.addView(chip(t, 0xEE140A34.toInt()).apply { setOnClickListener { action() } })
        button("+ Titik") { addMarker() }
        button("Simpan " + KeyEvent.keyCodeToString(key).removePrefix("KEYCODE_")) {
            val pts = markers.map { m ->
                val xy = IntArray(2); m.getLocationOnScreen(xy)
                (xy[0] + m.width / 2).coerceAtLeast(0) to (xy[1] + m.height / 2).coerceAtLeast(0)
            }
            val sp = Prefs.sp(service)
            close()
            Binds.save(sp, Binds.load(sp).filter { it.key != key } + Bind(key, delay, pts))
        }
        button("Batal") { close() }
        window(bar, dp(16), dp(16))
        addMarker()
    }

    fun close() { views.forEach { wm.removeView(it) }; views.clear(); markers.clear() }
}
