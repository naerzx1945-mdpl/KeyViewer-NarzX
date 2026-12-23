package com.example.keyviewer

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.Activity
import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.style.ForegroundColorSpan
import android.view.Gravity
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityManager
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import java.util.Calendar

private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
private const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
private const val REPO_URL = "https://github.com/naerzx1945-mdpl/KeyViewer-NarzX"

/** Palet warna UI aplikasi (gelap, aksen teal → biru). */
private object Ui {
    val bg = Color.parseColor("#07041A")
    val card = Color.parseColor("#D9130C33")
    val cardStroke = Color.parseColor("#4A3A9E")
    val previewBg = Color.parseColor("#C0060316")
    val chip = Color.parseColor("#231A52")
    val chipText = Color.parseColor("#C5CBD6")
    val text = Color.parseColor("#F1F4F9")
    val sub = Color.parseColor("#8E98A8")
    val accent = Color.parseColor("#9D7BFF")
    val accentSoft = Color.argb(40, 157, 123, 255)
    val accent2 = Color.parseColor("#3FA9FF")
    val bad = Color.parseColor("#FF6B6B")
}

class MainActivity : Activity() {

    private lateinit var preview: KeyboardView
    private val sp by lazy { Prefs.sp(this) }

    private var overlaySwitch: Switch? = null
    private var statusDot: View? = null
    private var statusTitle: TextView? = null
    private var statusDesc: TextView? = null
    private var statusBtn: TextView? = null
    private var stepsBox: LinearLayout? = null
    private var seasonRepaint: (() -> Unit)? = null
    private var seasonHint: TextView? = null

    // tombol ON/OFF juga bisa diubah dari hotkey / Quick Settings saat app terbuka
    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == Prefs.ENABLED) {
            val on = Prefs.isOn(this)
            overlaySwitch?.let { if (it.isChecked != on) it.isChecked = on }
        }
    }

    // ------------------------------------------------------------------ helper UI

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun rounded(color: Int, radiusDp: Int, strokeColor: Int = 0, strokeDp: Int = 0) =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(radiusDp).toFloat()
            setColor(color)
            if (strokeDp > 0) setStroke(dp(strokeDp), strokeColor)
        }

    private fun tv(t: CharSequence, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = t
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }

    private fun lp(w: Int = MATCH, h: Int = WRAP, top: Int = 0) =
        LinearLayout.LayoutParams(w, h).apply { topMargin = dp(top) }

    private fun hrow() = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }

    private fun vcol() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

    private fun card(root: LinearLayout, title: String? = null, sub: String? = null): LinearLayout {
        val c = vcol().apply {
            background = rounded(Ui.card, 20, Ui.cardStroke, 1)
            setPadding(dp(18), dp(16), dp(18), dp(18))
        }
        if (title != null) c.addView(tv(title, 16f, Ui.text, true))
        if (sub != null) c.addView(tv(sub, 12.5f, Ui.sub).apply { setPadding(0, dp(3), 0, 0) })
        root.addView(c, lp(top = 14))
        return c
    }

    private fun sectionLabel(parent: LinearLayout, title: String, sub: String? = null, top: Int = 20) {
        parent.addView(tv(title, 13.5f, Ui.text, true), lp(top = top))
        if (sub != null) parent.addView(tv(sub, 11.5f, Ui.sub).apply { setPadding(0, dp(1), 0, 0) })
    }

    private fun divider(parent: LinearLayout, top: Int = 16) {
        parent.addView(View(this).apply { setBackgroundColor(Ui.cardStroke) }, lp(MATCH, 1, top))
    }

    private fun switchRow(
        parent: LinearLayout, title: String, sub: String?, checked: Boolean,
        top: Int, onChange: (Boolean) -> Unit,
    ): Switch {
        val row = hrow()
        val col = vcol()
        col.addView(tv(title, 14.5f, Ui.text))
        if (sub != null) col.addView(tv(sub, 12f, Ui.sub).apply { setPadding(0, dp(2), dp(12), 0) })
        val sw = Switch(this).apply {
            isChecked = checked
            thumbTintList = ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                intArrayOf(Ui.accent, Color.parseColor("#C9CFDA"))
            )
            trackTintList = ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                intArrayOf(Color.argb(120, 157, 123, 255), Color.parseColor("#3A4050"))
            )
            setOnCheckedChangeListener { _, c -> onChange(c) }
        }
        row.addView(col, lp(0, WRAP).apply { weight = 1f })
        row.addView(sw)
        parent.addView(row, lp(top = top))
        return sw
    }

    private fun slider(parent: LinearLayout, title: String, key: String, min: Int, max: Int, def: Int, unit: String = "%") {
        val head = hrow()
        val value = tv("", 13f, Ui.accent, true)
        head.addView(tv(title, 14f, Ui.text), lp(0, WRAP).apply { weight = 1f })
        head.addView(value)
        val cur = sp.getInt(key, def).coerceIn(min, max)
        value.text = "$cur$unit"
        val sb = SeekBar(this).apply {
            this.max = max - min
            progress = cur - min
            progressTintList = ColorStateList.valueOf(Ui.accent)
            thumbTintList = ColorStateList.valueOf(Ui.accent)
            progressBackgroundTintList = ColorStateList.valueOf(Color.parseColor("#3A4050"))
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                    val v = p + min
                    value.text = "$v$unit"
                    sp.edit().putInt(key, v).apply()
                    preview.applyPrefs(sp)
                }
                override fun onStartTrackingTouch(s: SeekBar?) = Unit
                override fun onStopTrackingTouch(s: SeekBar?) = Unit
            })
        }
        parent.addView(head, lp(top = 16))
        parent.addView(sb, lp(top = 4))
    }

    private fun styleChip(v: TextView, selected: Boolean) {
        v.setTextColor(if (selected) Ui.accent else Ui.chipText)
        v.typeface = if (selected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        v.background = rounded(
            if (selected) Ui.accentSoft else Ui.chip, 18,
            if (selected) Ui.accent else Color.TRANSPARENT, 1
        )
    }

    /** Baris pilihan (chip) yang bisa digeser. Mengembalikan fungsi untuk menggambar ulang pilihan. */
    private fun chips(parent: LinearLayout, key: String, items: List<CharSequence>): () -> Unit {
        val grid = vcol()
        val views = ArrayList<TextView>()
        fun selected() = sp.getInt(key, 0).coerceIn(0, items.size - 1)
        fun paint() {
            val sel = selected()
            views.forEachIndexed { i, v -> styleChip(v, i == sel) }
        }
        items.forEachIndexed { i, label ->
            val v = TextView(this).apply {
                text = label
                textSize = 13.5f
                gravity = Gravity.CENTER
                setPadding(dp(4), dp(4), dp(4), dp(4)); maxLines = 2
                setOnClickListener {
                    sp.edit().putInt(key, i).apply()
                    preview.applyPrefs(sp)
                    paint()
                }
            }
            views.add(v)
            if (i % 3 == 0) grid.addView(hrow().apply { weightSum = 3f }, lp(top = 8))
            (grid.getChildAt(grid.childCount - 1) as LinearLayout).addView(v,
                LinearLayout.LayoutParams(0, dp(52), 1f).apply { rightMargin = dp(8) })
        }
        parent.addView(grid, lp(top = 4))
        paint()
        return ::paint
    }

    // ------------------------------------------------------------------ status layanan

    private fun serviceEnabled(): Boolean {
        val am = getSystemService(ACCESSIBILITY_SERVICE) as AccessibilityManager
        return am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            .any { it.resolveInfo.serviceInfo.packageName == packageName }
    }

    private fun refreshStatus() {
        val on = serviceEnabled()
        statusDot?.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(if (on) Ui.accent else Ui.bad)
        }
        statusTitle?.text = if (on) "Layanan aktif" else "Layanan belum aktif"
        statusDesc?.text =
            if (on) "NarzX KeyViewer siap membaca keyboard & mouse."
            else "Aktifkan di Aksesibilitas supaya overlay bisa membaca keyboard & mouse."
        statusBtn?.apply {
            text = if (on) "Pengaturan aksesibilitas" else "Aktifkan sekarang"
            setTextColor(if (on) Ui.chipText else Ui.bg)
            background = if (on) rounded(Ui.chip, 14) else rounded(Ui.accent, 14)
        }
        stepsBox?.visibility = if (on) View.GONE else View.VISIBLE
    }

    private fun stepRow(n: Int, t: String): LinearLayout {
        val row = hrow()
        row.addView(
            tv("$n", 12f, Ui.accent, true).apply {
                gravity = Gravity.CENTER
                background = rounded(Ui.accentSoft, 11)
            },
            lp(dp(22), dp(22))
        )
        row.addView(tv(t, 13f, Ui.chipText).apply { setPadding(dp(10), 0, 0, 0) }, lp(0, WRAP).apply { weight = 1f })
        return row
    }

    /** Skin yang pas dengan tanggal hari ini (hanya perayaan bertanggal tetap / perkiraan). */
    private fun suggestedSeason(): Int {
        val c = Calendar.getInstance()
        val md = (c.get(Calendar.MONTH) + 1) * 100 + c.get(Calendar.DAY_OF_MONTH)
        return when {
            md in 1201..1226 -> Seasons.NATAL
            md >= 1227 || md <= 105 -> Seasons.TAHUN_BARU
            md in 121..207 -> Seasons.IMLEK      // perkiraan jendela Tahun Baru Imlek
            md in 208..214 -> Seasons.VALENTINE
            md in 801..820 -> Seasons.KEMERDEKAAN
            md in 1015..1101 -> Seasons.HALLOWEEN
            else -> 0
        }
    }

    // ------------------------------------------------------------------ bagian layar

    private fun picture(res: Int) = android.widget.ImageView(this).apply {
        setImageResource(res); adjustViewBounds = true
    }

    private fun buildHeader(root: LinearLayout) {
        val c = card(root)
        c.addView(picture(R.drawable.narzx_logo), lp(dp(150), WRAP).apply { gravity = Gravity.CENTER_HORIZONTAL })
        c.addView(picture(R.drawable.narzx_title), lp())
    }

    private fun buildFps(root: LinearLayout) {
        val c = card(root, "Overlay FPS", "Menghitung refresh layar, bukan FPS render asli game.")
        switchRow(c, "Tampilkan FPS", null, sp.getBoolean(Prefs.FPS_ON, false), 12) {
            sp.edit().putBoolean(Prefs.FPS_ON, it).apply()
        }
        slider(c, "Letak horizontal", Prefs.FPS_X, 0, 100, 100)
        slider(c, "Letak vertikal", Prefs.FPS_Y, 0, 100, 0)
    }

    private fun showSplash(host: android.widget.FrameLayout) {
        val box = android.widget.FrameLayout(this).apply { setBackgroundColor(Color.parseColor("#1D1A22")) }
        val video = android.widget.VideoView(this)
        box.addView(video, android.widget.FrameLayout.LayoutParams(MATCH, MATCH, Gravity.CENTER))
        host.addView(box)
        val done = { video.stopPlayback(); host.removeView(box) }
        box.setOnClickListener { done() }
        video.setOnCompletionListener { done() }
        video.setOnErrorListener { _, _, _ -> done(); true }
        video.setVideoURI(Uri.parse("android.resource://$packageName/${R.raw.narzx_intro}"))
        video.start()
    }

    private fun buildStatus(root: LinearLayout) {
        val c = card(root)
        val top = hrow()
        statusDot = View(this)
        top.addView(statusDot, lp(dp(10), dp(10)).apply { rightMargin = dp(12) })
        val col = vcol()
        statusTitle = tv("", 15.5f, Ui.text, true)
        statusDesc = tv("", 12.5f, Ui.sub).apply { setPadding(0, dp(2), 0, 0) }
        col.addView(statusTitle)
        col.addView(statusDesc)
        top.addView(col, lp(0, WRAP).apply { weight = 1f })
        c.addView(top)

        statusBtn = TextView(this).apply {
            textSize = 14.5f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(13), dp(14), dp(13))
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        }
        c.addView(statusBtn, lp(top = 14))

        stepsBox = vcol().apply {
            addView(stepRow(1, "Pairing keyboard / mouse (Bluetooth atau OTG)"), lp(top = 4))
            addView(stepRow(2, "Aksesibilitas → NarzX KeyViewer → aktifkan"), lp(top = 10))
            addView(stepRow(3, "Atur tampilan di bawah, overlay langsung ikut berubah"), lp(top = 10))
        }
        c.addView(stepsBox, lp(top = 14))

        divider(c, 16)
        overlaySwitch = switchRow(
            c, "Tampilkan overlay", "Pintasan: CTRL + ALT + K, atau tile NarzX KeyViewer di Quick Settings.",
            Prefs.isOn(this), 14
        ) { Prefs.setOn(this, it) }
    }

    private fun buildPreview(root: LinearLayout) {
        val c = card(root)
        val hs = HorizontalScrollView(this).apply {
            isFillViewport = true
            isHorizontalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            background = rounded(Ui.previewBg, 16, Ui.cardStroke, 1)
            setPadding(dp(12), dp(18), dp(12), dp(18))
        }
        val holder = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_HORIZONTAL
        }
        holder.addView(preview, lp(WRAP, WRAP))
        hs.addView(holder, ViewGroup.LayoutParams(WRAP, WRAP))
        c.addView(hs, lp(top = 14))
    }

    private fun buildLook(root: LinearLayout) {
        var c = card(root, "Karakter")

                chips(c, Prefs.CHAR, listOf<CharSequence>("Tanpa") + Characters.all.map { "${it.emoji} ${it.name}" })

        sectionLabel(c, "Skin musiman", "Menimpa tema biasa, lengkap dengan dekorasi animasi")
        // saran skin sesuai tanggal
        val sug = suggestedSeason()
        if (sug != 0 && sp.getInt(Prefs.SEASON, 0) != sug) {
            val s = Seasons.all[sug - 1]
            seasonHint = tv("✨ Lagi musim ${s.name} — ketuk untuk pakai ${s.emoji}", 12.5f, Ui.accent, true).apply {
                setPadding(0, dp(8), 0, dp(2))
                setOnClickListener {
                    sp.edit().putInt(Prefs.SEASON, sug).apply()
                    preview.applyPrefs(sp)
                    seasonRepaint?.invoke()
                    visibility = View.GONE
                }
            }
            c.addView(seasonHint)
        }
        seasonRepaint = chips(
            c, Prefs.SEASON,
            listOf<CharSequence>("Tanpa") + Seasons.all.map { "${it.emoji} ${it.name}" }
        )

        c = card(themePage, "Tema")
        sectionLabel(c, "Warna", "Dipakai kalau skin musiman = Tanpa")
        chips(c, Prefs.THEME, Themes.all.map { th ->
            SpannableStringBuilder("●  ${th.name}").apply {
                setSpan(ForegroundColorSpan(th.pressed), 0, 1, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        })

        sectionLabel(c, "Layout")
        chips(c, Prefs.LAYOUT, Prefs.layoutNames)

    }

    private fun buildMouse(root: LinearLayout) {
        val c = card(root, "Mouse")
        switchRow(c, "Tampilkan mouse", null, sp.getBoolean(Prefs.SHOW_MOUSE, true), 12) {
            sp.edit().putBoolean(Prefs.SHOW_MOUSE, it).apply()
            preview.applyPrefs(sp)
        }
        sectionLabel(c, "Hiasan")
        chips(c, "mouse_deco", listOf("Neon N", "Polos", "RGB"))
        sectionLabel(c, "Warna mouse")
        chips(c, "mouse_theme", listOf("Ikut keyboard") + Themes.all.map { it.name })
    }

    private var bindList: LinearLayout? = null

    private fun buildMacro(root: LinearLayout) {
        val c = card(root, "Keymap & Macro", "1 titik = keymap, beberapa titik = macro. Hanya ketukan (tidak bisa tahan/joystick). Macro bisa membuat akun game diblokir.")
        switchRow(c, "Aktifkan", null, sp.getBoolean("macro_on", false), 12) { sp.edit().putBoolean("macro_on", it).apply() }
        slider(c, "Jeda antar titik macro", "edit_delay", 30, 1000, 100, " ms")
        c.addView(action("+ Tambah tombol") { captureKey() }, lp(top = 14))
        bindList = vcol()
        c.addView(bindList, lp(top = 6))
    }

    private fun action(t: String, onClick: () -> Unit) = tv(t, 14f, Color.WHITE, true).apply {
        gravity = Gravity.CENTER
        setPadding(dp(12), dp(12), dp(12), dp(12))
        background = rounded(Ui.chip, 14, Ui.accent, 1)
        setOnClickListener { onClick() }
    }

    private fun refreshBinds() {
        val box = bindList ?: return
        box.removeAllViews()
        Binds.load(sp).forEach { b ->
            val name = KeyEvent.keyCodeToString(b.key).removePrefix("KEYCODE_")
            val kind = if (b.points.size == 1) "keymap" else "macro ${b.points.size} titik, ${b.delay} ms"
            box.addView(action("$name  •  $kind   ✕ hapus") {
                Binds.save(sp, Binds.load(sp).filter { it.key != b.key })
                refreshBinds()
            }, lp(top = 8))
        }
    }

    private fun captureKey() {
        if (!serviceEnabled()) {
            android.widget.Toast.makeText(this, "Aktifkan layanan aksesibilitas dulu", android.widget.Toast.LENGTH_SHORT).show()
            return
        }
        AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
            .setTitle("Tekan tombol keyboard")
            .setMessage("Setelah itu muncul titik mengambang. Buka game, geser titik ke tombol di layar, lalu Simpan.")
            .setNegativeButton("Batal", null)
            .setOnKeyListener { d, code, e ->
                if (code == KeyEvent.KEYCODE_BACK || e.action != KeyEvent.ACTION_UP) false else {
                    sp.edit().putInt("edit_key", code).putLong("edit_req", System.currentTimeMillis()).apply()
                    d.dismiss(); true
                }
            }.show()
    }

    private fun buildSizePos(root: LinearLayout) {
        val c = card(root, "Ukuran & posisi", "Berlaku langsung ke overlay.")
        slider(c, "Ukuran", Prefs.SCALE, 40, 250, 100)
        slider(c, "Transparansi (opacity)", Prefs.ALPHA, 20, 100, 100)
        slider(c, "Posisi horizontal (kiri → kanan)", Prefs.POS_X, 0, 100, 0)
        slider(c, "Posisi vertikal (atas → bawah)", Prefs.POS_Y, 0, 100, 92)
    }

    private fun buildSound(root: LinearLayout) {
        val c = card(root, "Suara")
        switchRow(c, "Suara keyboard mekanik", "Diputar saat tombol keyboard ditekan.",
            sp.getBoolean(Prefs.SOUND_ON, true), 12) {
            sp.edit().putBoolean(Prefs.SOUND_ON, it).apply()
        }
        slider(c, "Volume suara", Prefs.SOUND_VOL, 0, 100, 80)
    }

    private fun buildFooter(root: LinearLayout) {
        root.addView(
            tv("Kembalikan tampilan ke default", 13.5f, Ui.chipText, true).apply {
                gravity = Gravity.CENTER
                setPadding(dp(14), dp(13), dp(14), dp(13))
                background = rounded(Color.TRANSPARENT, 14, Ui.cardStroke, 1)
                setOnClickListener { confirmReset() }
            }, lp(top = 18)
        )
        root.addView(
            tv("NarzX KeyViewer • github.com/naerzx1945-mdpl/KeyViewer-NarzX", 11.5f, Ui.sub).apply {
                gravity = Gravity.CENTER
                setPadding(dp(8), dp(8), dp(8), dp(8))
                setOnClickListener {
                    try {
                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(REPO_URL)))
                    } catch (e: ActivityNotFoundException) {
                        // tidak ada browser, abaikan
                    }
                }
            }, lp(top = 14)
        )
    }

    private fun confirmReset() {
        AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
            .setTitle("Kembalikan ke default?")
            .setMessage("Karakter, skin, tema, layout, ukuran, posisi, dan suara akan direset. Status overlay tidak berubah.")
            .setPositiveButton("Reset") { _, _ ->
                val e = sp.edit()
                listOf(
                    Prefs.THEME, Prefs.SCALE, Prefs.ALPHA, Prefs.LAYOUT, Prefs.POS_X, Prefs.POS_Y,
                    Prefs.SHOW_MOUSE, Prefs.CHAR, Prefs.SEASON, Prefs.SOUND_ON, Prefs.SOUND_VOL, Prefs.FPS_ON, Prefs.FPS_X, Prefs.FPS_Y
                ).forEach { e.remove(it) }
                e.apply()
                recreate()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    // ------------------------------------------------------------------ siklus hidup

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Ui.bg
        window.navigationBarColor = Ui.bg
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility =
            window.decorView.systemUiVisibility and View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR.inv()

        preview = KeyboardView(this).also { it.applyPrefs(sp) }

        preview.previewMode = true
        preview.applyPrefs(sp)
        val pages = List(6) { vcol().apply { setPadding(dp(14), 0, dp(14), dp(24)) } }
        buildHeader(pages[0]); buildStatus(pages[0]); buildFps(pages[0])
        themePage = pages[2]
        buildLook(pages[1])
        buildMouse(pages[3])
        buildMacro(pages[4])
        buildSizePos(pages[5]); buildSound(pages[5]); buildFooter(pages[5])

        val main = vcol()
        val top = vcol().apply { setPadding(dp(14), 0, dp(14), dp(8)) }
        buildPreview(top)
        main.addView(top)
        val scroll = ScrollView(this)
        val stack = vcol()
        pages.forEach { stack.addView(it) }
        scroll.addView(stack)
        main.addView(scroll, LinearLayout.LayoutParams(MATCH, 0, 1f))
        val bar = hrow().apply { setBackgroundColor(Color.parseColor("#F20C0824")) }
        val tabs = listOf("🏠\nBeranda", "🎭\nKarakter", "🎨\nTema", "🖱\nMouse", "⌨\nMacro", "⚙\nAtur")
            .map { tv(it, 11f, Ui.sub, true).apply { gravity = Gravity.CENTER; setPadding(0, dp(8), 0, dp(8)) } }
        fun open(n: Int) {
            tab = n
            pages.forEachIndexed { i, p -> p.visibility = if (i == n) View.VISIBLE else View.GONE }
            tabs.forEachIndexed { i, t -> t.setTextColor(if (i == n) Ui.accent else Ui.sub) }
            top.visibility = if (n in 1..3 || n == 5) View.VISIBLE else View.GONE
            scroll.scrollTo(0, 0)
        }
        tabs.forEachIndexed { i, t -> bar.addView(t, lp(0, WRAP).apply { weight = 1f }); t.setOnClickListener { open(i) } }
        main.addView(bar)
        open(savedInstanceState?.getInt("tab") ?: 0)

        val host = android.widget.FrameLayout(this)
        host.setBackgroundColor(Ui.bg)
        host.addView(android.widget.ImageView(this).apply {
            setImageResource(R.drawable.narzx_bg); scaleType = android.widget.ImageView.ScaleType.CENTER_CROP; alpha = 0.6f
        })
        host.addView(main)
        setContentView(host)
        if (savedInstanceState == null) showSplash(host)
    }

    private var tab = 0
    private lateinit var themePage: LinearLayout

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("tab", tab)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) refreshBinds()
    }

    override fun onResume() {
        super.onResume()
        refreshBinds()
        refreshStatus()
        sp.registerOnSharedPreferenceChangeListener(prefListener)
    }

    override fun onPause() {
        sp.unregisterOnSharedPreferenceChangeListener(prefListener)
        super.onPause()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        when (event.action) {
            KeyEvent.ACTION_DOWN -> preview.setKey(event.keyCode, true)
            KeyEvent.ACTION_UP -> preview.setKey(event.keyCode, false)
        }
        return super.dispatchKeyEvent(event)
    }

    // Preview mouse saat app terbuka
    override fun dispatchGenericMotionEvent(ev: MotionEvent): Boolean {
        if (ev.actionMasked == MotionEvent.ACTION_SCROLL) {
            val s = ev.getAxisValue(MotionEvent.AXIS_VSCROLL)
            if (s != 0f) preview.flashScroll(s > 0f)
        }
        return super.dispatchGenericMotionEvent(ev)
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (ev.source and InputDevice.SOURCE_MOUSE == InputDevice.SOURCE_MOUSE) {
            preview.setMouseButtons(
                if (ev.actionMasked == MotionEvent.ACTION_UP || ev.actionMasked == MotionEvent.ACTION_CANCEL) 0
                else ev.buttonState
            )
        }
        return super.dispatchTouchEvent(ev)
    }
}
