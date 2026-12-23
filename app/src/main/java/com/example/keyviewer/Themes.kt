package com.example.keyviewer

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color

class Theme(
    val name: String,
    val idle: Int,
    val pressed: Int,
    val stroke: Int,
    val text: Int,
    val pressedText: Int,
    val radiusDp: Float,
)

/** Skin musiman: dipilih lewat menu "Skin musiman", menimpa Tema biasa. */
class Season(val name: String, val emoji: String, val theme: Theme)

object Seasons {
    // id disimpan di Prefs.SEASON (0 = tanpa skin). Urutan list = id - 1, jangan diubah
    // supaya pilihan lama pengguna tidak bergeser; skin baru tambahkan di paling bawah.
    const val NATAL = 1
    const val RAMADHAN = 2
    const val IMLEK = 3
    const val HALLOWEEN = 4
    const val VALENTINE = 5
    const val KEMERDEKAAN = 6
    const val TAHUN_BARU = 7
    const val NARZX = 8

    val all = listOf(
        Season("Natal", "🎄", Theme("Natal", Color.argb(175, 12, 70, 35), Color.rgb(214, 32, 45),
            Color.rgb(245, 245, 245), Color.WHITE, Color.WHITE, 6f)),
        Season("Ramadhan", "🌙", Theme("Ramadhan", Color.argb(175, 8, 62, 54), Color.rgb(240, 190, 60),
            Color.rgb(225, 185, 80), Color.rgb(255, 240, 200), Color.rgb(30, 40, 30), 6f)),
        Season("Imlek", "🏮", Theme("Imlek", Color.argb(185, 120, 10, 22), Color.rgb(255, 198, 50),
            Color.rgb(244, 193, 62), Color.rgb(255, 228, 150), Color.rgb(100, 10, 18), 5f)),
        Season("Halloween", "🎃", Theme("Halloween", Color.argb(180, 30, 14, 44), Color.rgb(255, 122, 24),
            Color.rgb(160, 96, 220), Color.rgb(255, 192, 120), Color.BLACK, 5f)),
        Season("Valentine", "💗", Theme("Valentine", Color.argb(178, 112, 20, 62), Color.rgb(255, 64, 129),
            Color.rgb(255, 172, 204), Color.WHITE, Color.WHITE, 9f)),
        Season("17 Agustus", "🇮🇩", Theme("17 Agustus", Color.argb(180, 150, 14, 26), Color.WHITE,
            Color.WHITE, Color.WHITE, Color.rgb(190, 20, 32), 5f)),
        Season("Tahun Baru", "🎆", Theme("Tahun Baru", Color.argb(172, 14, 18, 44), Color.rgb(255, 205, 70),
            Color.rgb(255, 205, 70), Color.rgb(255, 236, 170), Color.rgb(20, 20, 44), 5f)),
        Season("NarzX", "🔑", Theme("NarzX", Color.argb(190, 18, 8, 52), Color.rgb(140, 80, 255),
            Color.rgb(80, 190, 255), Color.WHITE, Color.WHITE, 7f)),
    )
}

object Themes {
    val all = listOf(
        Theme("Classic", Color.argb(120, 60, 50, 45), Color.rgb(220, 30, 30),
            Color.argb(220, 225, 205, 180), Color.argb(230, 235, 215, 190), Color.WHITE, 3f),
        Theme("Neon", Color.argb(150, 10, 10, 35), Color.rgb(0, 255, 200),
            Color.rgb(255, 0, 200), Color.WHITE, Color.BLACK, 5f),
        Theme("Dark", Color.argb(160, 20, 20, 20), Color.rgb(235, 235, 235),
            Color.argb(200, 120, 120, 120), Color.argb(230, 220, 220, 220), Color.BLACK, 4f),
        Theme("Light", Color.argb(180, 245, 245, 245), Color.rgb(40, 120, 255),
            Color.rgb(90, 90, 90), Color.rgb(30, 30, 30), Color.WHITE, 4f),
        Theme("Pink", Color.argb(150, 60, 20, 50), Color.rgb(255, 80, 170),
            Color.rgb(255, 170, 220), Color.WHITE, Color.WHITE, 8f),
        Theme("Hacker", Color.argb(160, 0, 25, 0), Color.rgb(0, 230, 60),
            Color.rgb(0, 180, 50), Color.rgb(120, 255, 140), Color.BLACK, 1f),
        Theme("Biru", Color.argb(150, 10, 25, 60), Color.rgb(60, 140, 255),
            Color.rgb(120, 180, 255), Color.WHITE, Color.WHITE, 4f),
        // ---- tema baru (urutan baru ditambah di bawah) ----
        Theme("Sakura", Color.argb(185, 255, 232, 240), Color.rgb(255, 105, 160),
            Color.rgb(240, 150, 185), Color.rgb(150, 50, 90), Color.WHITE, 9f),
        Theme("Emas", Color.argb(170, 20, 16, 8), Color.rgb(255, 200, 60),
            Color.rgb(212, 175, 55), Color.rgb(240, 215, 140), Color.rgb(25, 18, 0), 4f),
        Theme("Ocean", Color.argb(160, 6, 40, 56), Color.rgb(40, 220, 215),
            Color.rgb(60, 190, 200), Color.rgb(190, 245, 245), Color.rgb(0, 30, 40), 6f),
        Theme("Sunset", Color.argb(160, 50, 18, 40), Color.rgb(255, 140, 60),
            Color.rgb(255, 120, 100), Color.rgb(255, 205, 170), Color.rgb(40, 10, 20), 6f),
        Theme("Cyber", Color.argb(165, 14, 14, 22), Color.rgb(255, 230, 0),
            Color.rgb(0, 240, 255), Color.rgb(0, 240, 255), Color.BLACK, 2f),
        Theme("Galaxy", Color.argb(175, 20, 12, 60), Color.rgb(150, 90, 255),
            Color.rgb(90, 160, 255), Color.rgb(225, 225, 255), Color.WHITE, 7f),
        Theme("Lava", 0xB02A0800.toInt(), 0xFFFF6A2A.toInt(), 0xFFFF3B1F.toInt(), -1, 0xFF101018.toInt(), 6f),
        Theme("Mint", 0xB00A2A24.toInt(), 0xFF7CF0C8.toInt(), 0xFF48D6AC.toInt(), -1, 0xFF101018.toInt(), 6f),
        Theme("Ungu Neon", 0xB01A0636.toInt(), 0xFFC86BFF.toInt(), 0xFFA24BFF.toInt(), -1, 0xFF101018.toInt(), 6f),
        Theme("Es", 0xB010263A.toInt(), 0xFFBFEFFF.toInt(), 0xFF8FD8FF.toInt(), -1, 0xFF101018.toInt(), 6f),
        Theme("Rose Gold", 0xB03A1C20.toInt(), 0xFFF4B6A6.toInt(), 0xFFE0A090.toInt(), -1, 0xFF101018.toInt(), 6f),
    )
}

object Prefs {
    const val THEME = "theme"
    const val SCALE = "scale"     // persen, 40..250
    const val ALPHA = "alpha"     // persen, 20..100
    const val LAYOUT = "layout"   // 0 full, 1 compact, 2 extended
    const val POS_X = "posx"      // persen 0..100
    const val POS_Y = "posy"      // persen 0..100
    const val SHOW_MOUSE = "mouse"
    const val ENABLED = "enabled" // tombol ON/OFF overlay
    const val CHAR = "char"       // 0 = tanpa karakter, 1.. = Characters.all
    const val SEASON = "season"   // 0 = tanpa, 1.. = Seasons.all
    val seasonNames = listOf("Tanpa (pakai Tema biasa)") + Seasons.all.map { it.name }
    const val FPS_ON = "fps_on"
    const val FPS_X = "fps_x"
    const val FPS_Y = "fps_y"
    const val SOUND_ON = "sound_on"
    const val SOUND_VOL = "sound_vol" // persen, 0..100

    fun isOn(c: Context) = sp(c).getBoolean(ENABLED, true)
    fun setOn(c: Context, on: Boolean) = sp(c).edit().putBoolean(ENABLED, on).apply()

    val layoutNames = listOf("Full (ESC-CTRL)", "Compact (QWER/ASDF)", "Extended (+F1-F5)")

    fun sp(c: Context): SharedPreferences = c.getSharedPreferences("kv", Context.MODE_PRIVATE)
}
