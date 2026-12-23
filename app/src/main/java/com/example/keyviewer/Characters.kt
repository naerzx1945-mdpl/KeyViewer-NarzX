package com.example.keyviewer

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import kotlin.math.abs
import kotlin.math.sin

/** Jenis karakter chibi (semua desain orisinal, digambar lewat kode). */
enum class Kind { CAT, DOG, RABBIT, BEAR, PANDA, GIRL, BOY, FOX, PENGUIN, HAMSTER }

class CharSpec(
    val name: String,
    val kind: Kind,
    val main: Int,    // warna bulu / kulit
    val dark: Int,    // telinga luar, garis tepi, bayangan
    val light: Int,   // perut, moncong, telapak
    val accent: Int,  // pipi, telinga dalam, baju
    val hair: Int = 0,
) {
    val isPerson get() = kind == Kind.GIRL || kind == Kind.BOY

    /** ikon kecil untuk menu pilihan di MainActivity */
    val emoji: String
        get() = when (kind) {
            Kind.CAT -> "🐱"
            Kind.DOG -> "🐶"
            Kind.RABBIT -> "🐰"
            Kind.BEAR -> "🐻"
            Kind.PANDA -> "🐼"
            Kind.GIRL -> "👧"
            Kind.BOY -> "👦"
            Kind.FOX -> "🦊"
            Kind.PENGUIN -> "🐧"
            Kind.HAMSTER -> "🐹"
        }
}

object Characters {
    private fun c(s: String) = Color.parseColor(s)

    val all = listOf(
        CharSpec("Kuceng Oranye", Kind.CAT, c("#F5A25D"), c("#C9742A"), c("#FFE9CF"), c("#F7A8B8")),
        CharSpec("Anjing gemoy", Kind.DOG, c("#E2B27A"), c("#9A6A36"), c("#FFF1DC"), c("#FF8FA3")),
        CharSpec("Kelinci Putih", Kind.RABBIT, c("#FFFFFF"), c("#C9B3C7"), c("#FFFFFF"), c("#F8A5C2")),
        CharSpec("Beruang Cokelat", Kind.BEAR, c("#A47552"), c("#6B4129"), c("#EBD2B6"), c("#F4A6A6")),
        CharSpec("Panda", Kind.PANDA, c("#FFFFFF"), c("#2B2B2B"), c("#F1F1F1"), c("#F8A5B8")),
        CharSpec("wedok Imut", Kind.GIRL, c("#FFE1C9"), c("#C98B63"), c("#FFFFFF"), c("#B794F6"), c("#EE7AA3")),
        CharSpec("Nar ganteng", Kind.BOY, c("#FFDDBF"), c("#C58A60"), c("#FFFFFF"), c("#4DA3FF"), c("#3B3F66")),
        // ---- karakter baru ----
        CharSpec("Kuceng Abu", Kind.CAT, c("#A9B0BD"), c("#5E6676"), c("#EEF1F6"), c("#F7A8B8")),
        CharSpec("Shiba Inu", Kind.DOG, c("#E8A24E"), c("#A8631F"), c("#FFF4E4"), c("#FF8FA3")),
        CharSpec("Beruang Kutub", Kind.BEAR, c("#F4F7FB"), c("#A9B8CC"), c("#FFFFFF"), c("#F8B4C8")),
        CharSpec("Kelinci Cokelat", Kind.RABBIT, c("#C99A6B"), c("#8A5E3A"), c("#F6E6D2"), c("#F8A5C2")),
        CharSpec("Rubah Oranye", Kind.FOX, c("#F08A3C"), c("#B85A1B"), c("#FFF3E6"), c("#F7A8B8")),
        CharSpec("Pinguin", Kind.PENGUIN, c("#2F3B52"), c("#1B2333"), c("#FFFFFF"), c("#FFB33F")),
        CharSpec("Hamster", Kind.HAMSTER, c("#F3C98B"), c("#B98446"), c("#FFF6E8"), c("#F9A8B5")),
        CharSpec("Cewek Biru", Kind.GIRL, c("#FFE1C9"), c("#C98B63"), c("#FFFFFF"), c("#FFD166"), c("#4E9BFF")),
        CharSpec("Cowok Blonde", Kind.BOY, c("#FFDDBF"), c("#C58A60"), c("#FFFFFF"), c("#FF6B6B"), c("#E8C65A")),
        CharSpec("NarzX", Kind.BOY, c("#FFD9C2"), c("#3A2470"), c("#FFFFFF"), c("#2A1B5E"), c("#1C1240")),
        CharSpec("Kitsune Biru", Kind.FOX, c("#5FA8FF"), c("#2F62B8"), c("#F0F7FF"), c("#F7A8B8")),
        CharSpec("Kucing Ungu", Kind.CAT, c("#A885F0"), c("#6A48B8"), c("#F1EAFF"), c("#FF9FC0")),
        CharSpec("Pinguin Pink", Kind.PENGUIN, c("#E86FA6"), c("#A83F72"), c("#FFFFFF"), c("#FFB33F")),
        CharSpec("Hamster Abu", Kind.HAMSTER, c("#C3C8D4"), c("#7D8496"), c("#FFFFFF"), c("#F9A8B5")),
        CharSpec("Cewek Ungu", Kind.GIRL, c("#FFE1C9"), c("#C98B63"), c("#FFFFFF"), c("#7CF0D0"), c("#8B5CFF")),
        CharSpec("Cowok Merah", Kind.BOY, c("#FFDDBF"), c("#C58A60"), c("#FFFFFF"), c("#34324A"), c("#C73A4A")),
    )

    val names: List<String> = listOf("Tanpa karakter") + all.map { it.name }
}

/**
 * Menggambar karakter chibi di atas keyboard.
 * Dipecah dua: drawBack (badan + kepala, di belakang keyboard)
 * dan drawArms (lengan + telapak, di atas keyboard supaya terlihat menekan tombol).
 */
class CharacterPainter(private val density: Float) {

    private fun dp(v: Float) = v * density

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val rect = RectF()
    private val path = Path()
    private val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }
    private val ink = Color.rgb(40, 30, 48)

    private fun alpha(color: Int, a: Int) = (a shl 24) or (color and 0x00FFFFFF)

    private fun oval(c: Canvas, cx: Float, cy: Float, rx: Float, ry: Float, color: Int) {
        fill.style = Paint.Style.FILL
        fill.color = color
        rect.set(cx - rx, cy - ry, cx + rx, cy + ry)
        c.drawOval(rect, fill)
    }

    private fun ring(c: Canvas, cx: Float, cy: Float, rx: Float, ry: Float, color: Int, w: Float) {
        line.color = color
        line.strokeWidth = w
        rect.set(cx - rx, cy - ry, cx + rx, cy + ry)
        c.drawOval(rect, line)
    }

    /** oval berisi + garis tepi tipis */
    private fun body(c: Canvas, cx: Float, cy: Float, rx: Float, ry: Float, color: Int, edge: Int) {
        oval(c, cx, cy, rx, ry, color)
        ring(c, cx, cy, rx, ry, edge, dp(1.1f))
    }

    private fun fillPath(c: Canvas, color: Int, edge: Int?) {
        fill.style = Paint.Style.FILL
        fill.color = color
        c.drawPath(path, fill)
        if (edge != null) {
            line.color = edge
            line.strokeWidth = dp(1.1f)
            c.drawPath(path, line)
        }
    }

    // ---------------------------------------------------------------- badan + kepala

    fun drawBack(
        c: Canvas, s: CharSpec, cx: Float, boxH: Float,
        eyesClosed: Boolean, bob: Float, totalW: Float,
        season: Int = 0, t: Float = 0f, jump: Float = 0f,
    ) {
        c.save()
        c.clipRect(0f, 0f, totalW, boxH) // badan berhenti di tepi atas keyboard
        if (season != 0) scene(c, season, cx, boxH, t, jump, totalW) // dekorasi musiman di belakang
        val hy = boxH - dp(38f) + bob     // pusat kepala

        // badan
        val torso = when {
            s.kind == Kind.PANDA -> s.main
            s.isPerson -> s.accent
            else -> s.main
        }
        body(c, cx, boxH - dp(6f), dp(23f), dp(21f), torso, s.dark)
        if (!s.isPerson && s.kind != Kind.PANDA) {
            oval(c, cx, boxH - dp(3f), dp(13f), dp(14f), s.light)
        }
        if (s.kind == Kind.PANDA) {
            oval(c, cx, boxH - dp(6f), dp(21f), dp(8f), s.dark) // "pita" hitam di bahu
        }

        // bagian belakang kepala (telinga / rambut belakang)
        when (s.kind) {
            Kind.CAT -> for (sg in floatArrayOf(-1f, 1f)) {
                path.reset()
                path.moveTo(cx + sg * dp(25f), hy - dp(6f))
                path.lineTo(cx + sg * dp(22f), hy - dp(32f))
                path.lineTo(cx + sg * dp(6f), hy - dp(20f))
                path.close()
                fillPath(c, s.main, s.dark)
                path.reset()
                path.moveTo(cx + sg * dp(22.5f), hy - dp(11f))
                path.lineTo(cx + sg * dp(20.5f), hy - dp(26f))
                path.lineTo(cx + sg * dp(11f), hy - dp(18f))
                path.close()
                fillPath(c, s.accent, null)
            }
            Kind.DOG -> for (sg in floatArrayOf(-1f, 1f)) {
                body(c, cx + sg * dp(29f), hy + dp(3f), dp(8f), dp(15f), s.dark, s.dark)
            }
            Kind.RABBIT -> for (sg in floatArrayOf(-1f, 1f)) {
                c.save()
                c.rotate(sg * 9f, cx + sg * dp(11f), hy - dp(14f))
                body(c, cx + sg * dp(11f), hy - dp(29f), dp(6.5f), dp(15f), s.main, s.dark)
                oval(c, cx + sg * dp(11f), hy - dp(27f), dp(3.3f), dp(11f), alpha(s.accent, 200))
                c.restore()
            }
            Kind.BEAR, Kind.PANDA -> for (sg in floatArrayOf(-1f, 1f)) {
                body(c, cx + sg * dp(21f), hy - dp(17f), dp(9f), dp(9f), s.dark, s.dark)
                if (s.kind == Kind.BEAR) oval(c, cx + sg * dp(21f), hy - dp(17f), dp(4.5f), dp(4.5f), s.light)
            }
            Kind.GIRL -> {
                body(c, cx, hy + dp(4f), dp(31f), dp(27f), s.hair, s.hair)
                for (sg in floatArrayOf(-1f, 1f)) { // kuncir dua
                    body(c, cx + sg * dp(33f), hy + dp(16f), dp(8f), dp(15f), s.hair, s.hair)
                }
            }
            Kind.FOX -> for (sg in floatArrayOf(-1f, 1f)) {
                path.reset()
                path.moveTo(cx + sg * dp(26f), hy - dp(4f))
                path.lineTo(cx + sg * dp(21f), hy - dp(37f))
                path.lineTo(cx + sg * dp(5f), hy - dp(20f))
                path.close()
                fillPath(c, s.main, s.dark)
                c.save()
                c.clipPath(path)
                fill.style = Paint.Style.FILL
                fill.color = s.dark // ujung telinga gelap
                c.drawRect(cx - dp(40f), hy - dp(40f), cx + dp(40f), hy - dp(29f), fill)
                c.restore()
                path.reset()
                path.moveTo(cx + sg * dp(22.5f), hy - dp(10f))
                path.lineTo(cx + sg * dp(20.5f), hy - dp(26f))
                path.lineTo(cx + sg * dp(11f), hy - dp(18f))
                path.close()
                fillPath(c, s.light, null)
            }
            Kind.HAMSTER -> for (sg in floatArrayOf(-1f, 1f)) {
                body(c, cx + sg * dp(20f), hy - dp(16f), dp(7.5f), dp(7.5f), s.main, s.dark)
                oval(c, cx + sg * dp(20f), hy - dp(16f), dp(4f), dp(4f), s.accent)
            }
            Kind.BOY, Kind.PENGUIN -> Unit
        }

        // kepala
        body(c, cx, hy, dp(28f), dp(23f), s.main, s.dark)

        // moncong
        if (s.kind == Kind.BEAR) oval(c, cx, hy + dp(8f), dp(10f), dp(7.5f), s.light)
        if (s.kind == Kind.DOG) {
            oval(c, cx + dp(11f), hy + dp(1f), dp(9f), dp(9.5f), alpha(s.dark, 190)) // bercak mata
            oval(c, cx, hy + dp(8f), dp(10f), dp(7.5f), s.light)
        }

        if (s.kind == Kind.FOX) {
            for (sg in floatArrayOf(-1f, 1f)) oval(c, cx + sg * dp(13f), hy + dp(9f), dp(11f), dp(8f), s.light)
            oval(c, cx, hy + dp(9f), dp(9f), dp(6.5f), s.light)
        }
        if (s.kind == Kind.HAMSTER) {
            for (sg in floatArrayOf(-1f, 1f)) oval(c, cx + sg * dp(17f), hy + dp(8f), dp(10f), dp(8f), s.light)
            oval(c, cx, hy + dp(8f), dp(9f), dp(7f), s.light)
        }
        if (s.kind == Kind.PENGUIN) { // topeng wajah putih berbentuk hati
            oval(c, cx - dp(11f), hy + dp(2f), dp(13.5f), dp(13.5f), s.light)
            oval(c, cx + dp(11f), hy + dp(2f), dp(13.5f), dp(13.5f), s.light)
            oval(c, cx, hy + dp(9f), dp(17f), dp(10f), s.light)
        }

        face(c, s, cx, hy, eyesClosed)

        // rambut depan + headphone (orang)
        if (s.kind == Kind.GIRL) {
            path.reset()
            path.moveTo(cx - dp(27f), hy - dp(3f))
            path.quadTo(cx - dp(22f), hy - dp(28f), cx, hy - dp(25f))
            path.quadTo(cx + dp(22f), hy - dp(28f), cx + dp(27f), hy - dp(3f))
            path.quadTo(cx + dp(12f), hy - dp(13f), cx, hy - dp(11f))
            path.quadTo(cx - dp(12f), hy - dp(13f), cx - dp(27f), hy - dp(3f))
            path.close()
            fillPath(c, s.hair, null)
            // pita
            c.save()
            c.rotate(-18f, cx - dp(19f), hy - dp(22f))
            oval(c, cx - dp(24f), hy - dp(22f), dp(5.5f), dp(3.6f), s.accent)
            oval(c, cx - dp(14f), hy - dp(22f), dp(5.5f), dp(3.6f), s.accent)
            c.restore()
            oval(c, cx - dp(19f), hy - dp(22f), dp(2.4f), dp(2.4f), Color.WHITE)
        }
        if (s.kind == Kind.BOY) {
            path.reset()
            path.moveTo(cx - dp(27f), hy - dp(2f))
            path.quadTo(cx - dp(31f), hy - dp(31f), cx, hy - dp(27f))
            path.quadTo(cx + dp(31f), hy - dp(31f), cx + dp(27f), hy - dp(2f))
            path.quadTo(cx + dp(20f), hy - dp(15f), cx + dp(8f), hy - dp(14f))
            path.lineTo(cx + dp(2f), hy - dp(7f))
            path.lineTo(cx - dp(5f), hy - dp(14f))
            path.quadTo(cx - dp(20f), hy - dp(15f), cx - dp(27f), hy - dp(2f))
            path.close()
            fillPath(c, s.hair, null)
        }
        if (s.isPerson) headphones(c, s, cx, hy)
        if (s.name == "NarzX") narzx(c, cx, hy, boxH, t, eyesClosed)

        if (season != 0) accessories(c, season, cx, hy)

        c.restore()
    }

    /** detail khusus maskot NarzX: rambut runcing bergradasi, mata biru menyala, lambang N */
    private fun narzx(c: Canvas, cx: Float, hy: Float, boxH: Float, t: Float, closed: Boolean) {
        path.reset()
        path.moveTo(cx - dp(28f), hy)
        val pts = floatArrayOf(-34f,-18f, -22f,-20f, -22f,-36f, -8f,-27f, 2f,-40f, 10f,-27f, 27f,-34f, 24f,-20f, 34f,-14f, 27f,1f, 20f,-13f, 12f,-6f, 8f,-16f, -3f,-3f, -7f,-16f, -18f,-7f, -21f,-14f)
        for (i in pts.indices step 2) path.lineTo(cx + dp(pts[i]), hy + dp(pts[i + 1]))
        path.close()
        fill.style = Paint.Style.FILL
        fill.color = Color.WHITE
        fill.shader = android.graphics.LinearGradient(cx - dp(25f), hy - dp(36f), cx + dp(25f), hy,
            Color.rgb(30, 18, 70), Color.rgb(130, 70, 235), android.graphics.Shader.TileMode.CLAMP)
        c.drawPath(path, fill)
        fill.shader = null
        line.color = Color.rgb(100, 200, 255); line.strokeWidth = dp(1f)
        c.drawPath(path, line)
        if (!closed) for (sg in floatArrayOf(-1f, 1f)) {
            val x = cx + sg * dp(10.5f)
            oval(c, x, hy + dp(2f), dp(4f), dp(5f), Color.rgb(35, 25, 90))
            oval(c, x, hy + dp(3.4f), dp(2.8f), dp(3f), Color.rgb(70, 190, 255))
            oval(c, x + dp(1.3f), hy, dp(1.5f), dp(1.5f), Color.WHITE)
        }
        val glow = (170 + 80 * sin(t * 4f)).toInt()
        ring(c, cx, boxH - dp(8f), dp(7f), dp(7f), alpha(Color.rgb(100, 200, 255), glow), dp(1.6f))
        txt.color = Color.WHITE; txt.textSize = dp(9f)
        c.drawText("N", cx, boxH - dp(4.8f), txt)
    }

    private fun headphones(c: Canvas, s: CharSpec, cx: Float, hy: Float) {
        line.color = Color.WHITE
        line.strokeWidth = dp(3.4f)
        rect.set(cx - dp(30f), hy - dp(31f), cx + dp(30f), hy + dp(27f))
        c.drawArc(rect, 192f, 156f, false, line)
        for (sg in floatArrayOf(-1f, 1f)) {
            body(c, cx + sg * dp(30f), hy + dp(3f), dp(5.5f), dp(8.5f), Color.WHITE, s.accent)
            oval(c, cx + sg * dp(30f), hy + dp(3f), dp(2.6f), dp(4.6f), s.accent)
        }
    }

    // ---------------------------------------------------------------- skin musiman

    private val tmpA = Path()
    private val tmpB = Path()

    /** Skin musiman tanpa karakter: hanya dekorasi (manusia salju, lampion, dst). */
    fun drawSeasonOnly(c: Canvas, season: Int, cx: Float, boxH: Float, t: Float, jump: Float, totalW: Float) {
        if (season == 0) return
        c.save()
        c.clipRect(0f, 0f, totalW, boxH)
        scene(c, season, cx, boxH, t, jump, totalW)
        c.restore()
    }

    /** season 1 = Natal (topi Santa + salju), 2 = Ramadhan (peci + bulan sabit & bintang) */
    private fun accessories(c: Canvas, season: Int, cx: Float, hy: Float) {
        if (season == 1) {
            // topi Santa
            path.reset()
            path.moveTo(cx - dp(22f), hy - dp(17f))
            path.quadTo(cx - dp(18f), hy - dp(46f), cx + dp(20f), hy - dp(42f))
            path.quadTo(cx + dp(23f), hy - dp(30f), cx + dp(22f), hy - dp(17f))
            path.close()
            fillPath(c, Color.rgb(214, 40, 57), Color.rgb(150, 20, 35))
            rect.set(cx - dp(25f), hy - dp(22f), cx + dp(25f), hy - dp(13f))
            fill.style = Paint.Style.FILL
            fill.color = Color.WHITE
            c.drawRoundRect(rect, dp(4.5f), dp(4.5f), fill)
            line.color = Color.rgb(200, 210, 225)
            line.strokeWidth = dp(0.9f)
            c.drawRoundRect(rect, dp(4.5f), dp(4.5f), line)
            oval(c, cx + dp(21f), hy - dp(42f), dp(5.2f), dp(5.2f), Color.WHITE)

            // butiran salju
            val pts = floatArrayOf(-50f, -30f, -40f, -4f, 44f, -8f, 38f, 14f, -44f, 16f, 14f, -46f)
            var i = 0
            while (i < pts.size) {
                val r = if ((i / 2) % 2 == 0) dp(2.1f) else dp(1.5f)
                oval(c, cx + dp(pts[i]), hy + dp(pts[i + 1]), r, r, alpha(Color.WHITE, 225))
                i += 2
            }
        } else if (season == 2) {
            // peci (songkok) hitam dengan pita emas
            path.reset()
            path.moveTo(cx - dp(17f), hy - dp(16f))
            path.lineTo(cx - dp(15f), hy - dp(31f))
            path.quadTo(cx, hy - dp(35f), cx + dp(15f), hy - dp(31f))
            path.lineTo(cx + dp(17f), hy - dp(16f))
            path.close()
            fillPath(c, Color.rgb(34, 34, 38), Color.BLACK)
            rect.set(cx - dp(17.5f), hy - dp(21f), cx + dp(17.5f), hy - dp(16f))
            fill.style = Paint.Style.FILL
            fill.color = Color.rgb(212, 175, 55)
            c.drawRoundRect(rect, dp(1.5f), dp(1.5f), fill)

            // bulan sabit
            val px = cx + dp(46f)
            val py = hy - dp(28f)
            tmpA.reset()
            tmpA.addCircle(px, py, dp(8f), Path.Direction.CW)
            tmpB.reset()
            tmpB.addCircle(px + dp(4f), py - dp(2f), dp(7f), Path.Direction.CW)
            tmpA.op(tmpB, Path.Op.DIFFERENCE)
            fill.style = Paint.Style.FILL
            fill.color = Color.rgb(250, 205, 80)
            c.drawPath(tmpA, fill)

            // bintang kecil (kerlip 4 sudut)
            val sx = cx + dp(31f)
            val sy = hy - dp(40f)
            val r = dp(4.5f)
            path.reset()
            path.moveTo(sx, sy - r)
            path.quadTo(sx, sy, sx + r, sy)
            path.quadTo(sx, sy, sx, sy + r)
            path.quadTo(sx, sy, sx - r, sy)
            path.quadTo(sx, sy, sx, sy - r)
            path.close()
            fill.color = Color.rgb(255, 230, 140)
            c.drawPath(path, fill)
        } else {
            accessoriesMore(c, season, cx, hy)
        }
    }

    /**
     * Manusia salju orisinal: jalan pelan kiri-kanan, memantul, bergoyang,
     * melambai, syal berkibar, dan melompat saat ada tombol ditekan (jump 0..1).
     * t = waktu dalam detik.
     */
    private fun snowman(c: Canvas, cx: Float, boxH: Float, t: Float, jump: Float) {
        val sx = maxOf(dp(18f), cx - dp(74f)) + sin(t * 0.9f) * dp(7f)
        val hop = abs(sin(t * 3.2f)) * dp(3f) + jump * dp(7f)
        val tilt = sin(t * 3.2f) * 5f
        val by = boxH - hop
        val snow = Color.rgb(244, 248, 255)
        val edge = Color.rgb(150, 172, 200)
        val twig = Color.rgb(123, 90, 58)
        val scarf = Color.rgb(198, 40, 57)

        c.save()
        c.rotate(tilt, sx, boxH)

        // lengan ranting (di belakang badan), melambai
        line.color = twig
        line.strokeWidth = dp(1.9f)
        c.drawLine(sx - dp(9f), by - dp(31f), sx - dp(21f), by - dp(39f) + sin(t * 4f) * dp(4f), line)
        c.drawLine(sx + dp(9f), by - dp(31f), sx + dp(21f), by - dp(35f) - sin(t * 4f + 1f) * dp(3f), line)

        // badan: 3 bola salju
        body(c, sx, by - dp(12f), dp(12.5f), dp(12.5f), snow, edge)
        body(c, sx, by - dp(31f), dp(10f), dp(10f), snow, edge)
        body(c, sx, by - dp(47f), dp(8f), dp(8f), snow, edge)

        // kancing
        for (k in 0..2) oval(c, sx, by - dp(33f) + k * dp(4.5f), dp(1.4f), dp(1.4f), Color.rgb(58, 63, 74))

        // wajah
        oval(c, sx - dp(2.9f), by - dp(48.5f), dp(1.2f), dp(1.2f), ink)
        oval(c, sx + dp(2.9f), by - dp(48.5f), dp(1.2f), dp(1.2f), ink)
        path.reset()
        path.moveTo(sx, by - dp(46.5f))
        path.lineTo(sx + dp(7.5f), by - dp(45f))
        path.lineTo(sx, by - dp(44f))
        path.close()
        fillPath(c, Color.rgb(242, 140, 40), null)
        for (k in -1..1) {
            oval(c, sx + k * dp(2.8f), by - dp(42.2f) + (if (k == 0) dp(0.8f) else 0f), dp(0.7f), dp(0.7f), ink)
        }

        // syal berkibar
        line.color = scarf
        line.strokeWidth = dp(3.4f)
        c.drawLine(sx - dp(8f), by - dp(39.5f), sx + dp(8f), by - dp(39.5f), line)
        val fl = sin(t * 5f) * dp(1.8f)
        path.reset()
        path.moveTo(sx + dp(5f), by - dp(39f))
        path.quadTo(sx + dp(8f) + fl, by - dp(34f), sx + dp(7f) + fl, by - dp(29f))
        line.strokeWidth = dp(3f)
        c.drawPath(path, line)

        // topi hitam kecil
        fill.style = Paint.Style.FILL
        fill.color = Color.rgb(36, 36, 42)
        rect.set(sx - dp(5.5f), by - dp(64f), sx + dp(5.5f), by - dp(54f))
        c.drawRoundRect(rect, dp(1.2f), dp(1.2f), fill)
        rect.set(sx - dp(9f), by - dp(55.5f), sx + dp(9f), by - dp(53f))
        c.drawRoundRect(rect, dp(1.2f), dp(1.2f), fill)
        fill.color = scarf
        rect.set(sx - dp(5.5f), by - dp(58f), sx + dp(5.5f), by - dp(55.5f))
        c.drawRect(rect, fill)

        c.restore()
    }

    // ---------------------------------------------------------------- aksesori musim (3..7)

    private fun sparkle(c: Canvas, x: Float, y: Float, r: Float, color: Int) {
        path.reset()
        path.moveTo(x, y - r)
        path.quadTo(x, y, x + r, y)
        path.quadTo(x, y, x, y + r)
        path.quadTo(x, y, x - r, y)
        path.quadTo(x, y, x, y - r)
        path.close()
        fill.style = Paint.Style.FILL
        fill.color = color
        c.drawPath(path, fill)
    }

    /** s = setengah lebar hati */
    private fun heart(c: Canvas, x: Float, y: Float, s: Float, color: Int) {
        path.reset()
        path.moveTo(x, y + s * 0.95f)
        path.cubicTo(x - s * 1.7f, y - s * 0.15f, x - s * 0.95f, y - s * 1.25f, x, y - s * 0.4f)
        path.cubicTo(x + s * 0.95f, y - s * 1.25f, x + s * 1.7f, y - s * 0.15f, x, y + s * 0.95f)
        path.close()
        fill.style = Paint.Style.FILL
        fill.color = color
        c.drawPath(path, fill)
    }

    private val gold = Color.rgb(244, 193, 62)

    private fun accessoriesMore(c: Canvas, season: Int, cx: Float, hy: Float) {
        when (season) {
            Seasons.IMLEK -> {
                val red = Color.rgb(205, 32, 44)
                val redEdge = Color.rgb(135, 14, 26)
                // topi merah bulat
                path.reset()
                path.moveTo(cx - dp(19f), hy - dp(16f))
                path.quadTo(cx - dp(21f), hy - dp(37f), cx, hy - dp(37f))
                path.quadTo(cx + dp(21f), hy - dp(37f), cx + dp(19f), hy - dp(16f))
                path.close()
                fillPath(c, red, redEdge)
                rect.set(cx - dp(21f), hy - dp(21f), cx + dp(21f), hy - dp(15f))
                fill.style = Paint.Style.FILL
                fill.color = gold
                c.drawRoundRect(rect, dp(2.5f), dp(2.5f), fill)
                line.color = Color.rgb(176, 130, 30)
                line.strokeWidth = dp(0.9f)
                c.drawRoundRect(rect, dp(2.5f), dp(2.5f), line)
                oval(c, cx, hy - dp(38.5f), dp(3.3f), dp(3.3f), gold)
                // koin emas di dahi topi
                oval(c, cx, hy - dp(28f), dp(4.4f), dp(4.4f), gold)
                fill.color = red
                c.drawRect(cx - dp(1.7f), hy - dp(29.7f), cx + dp(1.7f), hy - dp(26.3f), fill)
                sparkle(c, cx + dp(40f), hy - dp(26f), dp(4.2f), Color.rgb(255, 226, 140))
                sparkle(c, cx - dp(42f), hy - dp(8f), dp(3.2f), Color.rgb(255, 226, 140))
            }
            Seasons.HALLOWEEN -> {
                val hat = Color.rgb(58, 38, 88)
                val hatEdge = Color.rgb(28, 16, 46)
                // kerucut topi penyihir (ujung agak menekuk)
                path.reset()
                path.moveTo(cx - dp(17f), hy - dp(20f))
                path.quadTo(cx - dp(8f), hy - dp(34f), cx + dp(12f), hy - dp(53f))
                path.quadTo(cx + dp(12f), hy - dp(34f), cx + dp(17f), hy - dp(20f))
                path.close()
                fillPath(c, hat, hatEdge)
                // pita oranye + gesper
                path.reset()
                path.moveTo(cx - dp(16.5f), hy - dp(21f))
                path.lineTo(cx - dp(14.5f), hy - dp(28f))
                path.lineTo(cx + dp(14.5f), hy - dp(28f))
                path.lineTo(cx + dp(16.5f), hy - dp(21f))
                path.close()
                fillPath(c, Color.rgb(255, 135, 30), null)
                rect.set(cx - dp(3.4f), hy - dp(27.5f), cx + dp(3.4f), hy - dp(21.5f))
                line.color = gold
                line.strokeWidth = dp(1.3f)
                c.drawRect(rect, line)
                // brim
                body(c, cx, hy - dp(19f), dp(30f), dp(4.8f), hat, hatEdge)
                sparkle(c, cx - dp(42f), hy - dp(30f), dp(3.6f), Color.rgb(255, 160, 60))
                sparkle(c, cx + dp(40f), hy - dp(8f), dp(3f), Color.rgb(190, 140, 255))
            }
            Seasons.VALENTINE -> {
                // bando dengan dua hati
                line.color = Color.rgb(255, 140, 185)
                line.strokeWidth = dp(3f)
                path.reset()
                path.moveTo(cx - dp(25f), hy - dp(8f))
                path.quadTo(cx, hy - dp(40f), cx + dp(25f), hy - dp(8f))
                c.drawPath(path, line)
                heart(c, cx - dp(13f), hy - dp(25f), dp(6f), Color.rgb(240, 40, 90))
                heart(c, cx + dp(13f), hy - dp(25f), dp(6f), Color.rgb(240, 40, 90))
                oval(c, cx - dp(15.2f), hy - dp(27f), dp(1.3f), dp(1.3f), alpha(Color.WHITE, 220))
                oval(c, cx + dp(10.8f), hy - dp(27f), dp(1.3f), dp(1.3f), alpha(Color.WHITE, 220))
                sparkle(c, cx + dp(42f), hy - dp(22f), dp(3.6f), Color.rgb(255, 190, 215))
                sparkle(c, cx - dp(43f), hy - dp(12f), dp(3f), Color.rgb(255, 190, 215))
            }
            Seasons.KEMERDEKAAN -> {
                // ikat kepala merah putih
                val red = Color.rgb(225, 29, 46)
                val redEdge = Color.rgb(140, 14, 26)
                val y0 = hy - dp(14f)
                val y1 = hy - dp(8f)
                val ym = (y0 + y1) / 2f
                // ujung ikatan di sisi kanan
                path.reset()
                path.moveTo(cx + dp(22f), ym)
                path.lineTo(cx + dp(32f), y0 - dp(4f))
                path.lineTo(cx + dp(30f), y0 + dp(3f))
                path.close()
                fillPath(c, Color.WHITE, Color.rgb(150, 160, 175))
                path.reset()
                path.moveTo(cx + dp(22f), ym)
                path.lineTo(cx + dp(32f), y1 + dp(4f))
                path.lineTo(cx + dp(30f), y1 - dp(3f))
                path.close()
                fillPath(c, red, redEdge)
                fill.style = Paint.Style.FILL
                fill.color = red
                rect.set(cx - dp(24f), y0, cx, y1)
                c.drawRoundRect(rect, dp(2f), dp(2f), fill)
                fill.color = Color.WHITE
                rect.set(cx, y0, cx + dp(24f), y1)
                c.drawRoundRect(rect, dp(2f), dp(2f), fill)
                rect.set(cx - dp(24f), y0, cx + dp(24f), y1)
                line.color = Color.rgb(140, 150, 165)
                line.strokeWidth = dp(0.9f)
                c.drawRoundRect(rect, dp(2f), dp(2f), line)
            }
            Seasons.TAHUN_BARU -> {
                // topi pesta bergaris
                path.reset()
                path.moveTo(cx - dp(14f), hy - dp(17f))
                path.lineTo(cx + dp(1f), hy - dp(49f))
                path.lineTo(cx + dp(14f), hy - dp(17f))
                path.close()
                fill.style = Paint.Style.FILL
                fill.color = Color.rgb(255, 200, 60)
                c.drawPath(path, fill)
                c.save()
                c.clipPath(path)
                line.color = Color.rgb(140, 70, 220)
                line.strokeWidth = dp(4f)
                for (k in -2..3) {
                    c.drawLine(cx - dp(20f) + k * dp(9f), hy - dp(14f), cx - dp(2f) + k * dp(9f), hy - dp(50f), line)
                }
                c.restore()
                line.color = Color.rgb(160, 110, 20)
                line.strokeWidth = dp(1.1f)
                c.drawPath(path, line)
                oval(c, cx + dp(1f), hy - dp(50f), dp(4.6f), dp(4.6f), Color.rgb(255, 110, 170))
                // confetti
                val dots = floatArrayOf(-44f, -26f, -38f, 2f, 42f, -30f, 40f, 4f, 30f, -44f)
                val cols = intArrayOf(Color.rgb(255, 110, 170), Color.rgb(90, 220, 255), Color.rgb(255, 210, 70))
                var i = 0
                while (i < dots.size) {
                    oval(c, cx + dp(dots[i]), hy + dp(dots[i + 1]), dp(1.8f), dp(1.8f), cols[(i / 2) % 3])
                    i += 2
                }
            }
            else -> Unit
        }
    }

    // ---------------------------------------------------------------- dekorasi musim (animasi, di belakang karakter)

    private fun scene(c: Canvas, season: Int, cx: Float, boxH: Float, t: Float, jump: Float, totalW: Float) {
        val lx = maxOf(dp(18f), cx - dp(74f))   // titik jangkar kiri
        val rx = cx + dp(74f)                   // titik jangkar kanan
        val rightOk = rx + dp(14f) <= totalW
        when (season) {
            Seasons.NATAL -> snowman(c, cx, boxH, t, jump)
            Seasons.NARZX -> for (i in 0 until 12) {
                val a = t * 0.8f + i * 0.524f
                sparkle(c, cx + kotlin.math.cos(a) * dp(62f), dp(42f) + sin(a) * dp(24f),
                    dp(2f + i % 3) * (1f + jump), if (i % 2 == 0) Color.rgb(90, 200, 255) else Color.rgb(180, 110, 255))
            }
            Seasons.RAMADHAN -> {
                hangingMoon(c, lx, t)
                val tw = 0.65f + 0.35f * sin(t * 3f)
                sparkle(c, lx + dp(23f), dp(18f), dp(3.4f) * tw, Color.rgb(255, 232, 150))
                sparkle(c, lx + dp(31f), dp(40f), dp(2.4f) * (0.65f + 0.35f * sin(t * 3f + 2f)), Color.rgb(255, 232, 150))
                if (rightOk) fanous(c, rx, t)
            }
            Seasons.IMLEK -> {
                lantern(c, lx, dp(10f), dp(11f), t, 0f)
                if (rightOk) lantern(c, rx, dp(6f), dp(9f), t, 1.7f)
                if (jump > 0.05f) {
                    val a = (jump * 255).toInt()
                    sparkle(c, lx + dp(19f), dp(18f), dp(3.8f), alpha(Color.rgb(255, 226, 140), a))
                    sparkle(c, lx - dp(13f), dp(34f), dp(3f), alpha(Color.rgb(255, 226, 140), a))
                    if (rightOk) sparkle(c, rx + dp(15f), dp(22f), dp(3.4f), alpha(Color.rgb(255, 226, 140), a))
                }
            }
            Seasons.HALLOWEEN -> {
                ghost(c, lx + sin(t * 0.9f) * dp(6f), dp(34f) + sin(t * 1.8f) * dp(4f) - jump * dp(7f), t)
                if (rightOk) {
                    pumpkin(c, rx, boxH, t)
                    bat(c, rx - dp(16f) + sin(t * 1.1f) * dp(6f), dp(18f) + sin(t * 1.7f) * dp(3f), t)
                }
            }
            Seasons.VALENTINE -> {
                val pulse = 1f + 0.12f * sin(t * 5f) + jump * 0.25f
                heart(c, lx, dp(40f), dp(9f) * pulse, Color.rgb(255, 80, 130))
                oval(c, lx - dp(3.4f), dp(36.5f), dp(1.6f), dp(1.6f), alpha(Color.WHITE, 220))
                // hati kecil naik pelan
                val phases = floatArrayOf(0f, 0.27f, 0.53f, 0.8f)
                val xs = floatArrayOf(-18f, 8f, 0f, 18f)
                val base = floatArrayOf(lx, lx, rx, rx)
                val cols = intArrayOf(Color.rgb(255, 120, 160), Color.rgb(255, 190, 215), Color.rgb(255, 80, 130), Color.rgb(255, 160, 190))
                for (i in phases.indices) {
                    if (i >= 2 && !rightOk) continue
                    val p = (t * 0.32f + phases[i]) % 1f
                    val a = if (p < 0.15f) p / 0.15f else (1f - p) / 0.85f
                    val hx = (base[i] + dp(xs[i]) + sin(t * 2f + i * 1.7f) * dp(4f)).coerceIn(dp(8f), totalW - dp(8f))
                    heart(c, hx, boxH - p * (boxH - dp(8f)), dp(3.6f + i), alpha(cols[i], (a.coerceIn(0f, 1f) * 235).toInt()))
                }
            }
            Seasons.KEMERDEKAAN -> {
                flag(c, maxOf(dp(10f), cx - dp(76f)), 1f, t, 0f, boxH)
                if (rx + dp(8f) <= totalW) flag(c, rx + dp(2f), -1f, t, 1.3f, boxH)
            }
            Seasons.TAHUN_BARU -> {
                val k = 1f + jump * 0.25f
                burst(c, lx + dp(8f), dp(26f), (t / 2.4f) % 1f, Color.rgb(255, 205, 70), k)
                burst(c, lx + dp(26f), dp(48f), (t / 2.4f + 0.5f) % 1f, Color.rgb(90, 220, 255), k)
                if (rightOk) {
                    burst(c, rx, dp(28f), (t / 2.4f + 0.25f) % 1f, Color.rgb(255, 110, 170), k)
                    burst(c, rx - dp(20f), dp(50f), (t / 2.4f + 0.75f) % 1f, Color.rgb(255, 205, 70), k)
                }
            }
        }
    }

    private fun lantern(c: Canvas, x: Float, len: Float, r: Float, t: Float, phase: Float) {
        val ry = r * 0.82f
        val red = Color.rgb(205, 32, 44)
        val redEdge = Color.rgb(140, 16, 28)
        c.save()
        c.rotate(sin(t * 1.5f + phase) * 7f, x, 0f)
        line.color = gold
        line.strokeWidth = dp(1.1f)
        c.drawLine(x, 0f, x, len, line)
        val cy = len + dp(3f) + ry
        fill.style = Paint.Style.FILL
        fill.color = gold
        rect.set(x - r * 0.42f, len, x + r * 0.42f, len + dp(3f))
        c.drawRoundRect(rect, dp(1f), dp(1f), fill)
        rect.set(x - r * 0.42f, cy + ry - dp(0.5f), x + r * 0.42f, cy + ry + dp(2.5f))
        c.drawRoundRect(rect, dp(1f), dp(1f), fill)
        body(c, x, cy, r, ry, red, redEdge)
        ring(c, x, cy, r * 0.5f, ry, alpha(gold, 150), dp(0.9f))
        txt.color = gold
        txt.textSize = ry * 1.15f
        c.drawText("福", x, cy - (txt.descent() + txt.ascent()) / 2f, txt)
        // rumbai
        val ty = cy + ry + dp(2.5f)
        val sw = sin(t * 2.4f + phase) * dp(1.5f)
        line.color = gold
        line.strokeWidth = dp(1.2f)
        c.drawLine(x, ty, x + sw, ty + dp(9f), line)
        c.drawLine(x - dp(2f), ty, x - dp(2f) + sw, ty + dp(8f), line)
        c.drawLine(x + dp(2f), ty, x + dp(2f) + sw, ty + dp(8f), line)
        oval(c, x + sw, ty + dp(9.5f), dp(1.8f), dp(1.8f), gold)
        c.restore()
    }

    private fun hangingMoon(c: Canvas, x: Float, t: Float) {
        val moon = Color.rgb(250, 205, 80)
        c.save()
        c.rotate(sin(t * 1.2f) * 5f, x, 0f)
        line.color = Color.rgb(212, 175, 55)
        line.strokeWidth = dp(1f)
        c.drawLine(x, 0f, x, dp(13f), line)
        val my = dp(13f) + dp(11f)
        tmpA.reset()
        tmpA.addCircle(x, my, dp(11f), Path.Direction.CW)
        tmpB.reset()
        tmpB.addCircle(x + dp(5f), my - dp(2.5f), dp(9.5f), Path.Direction.CW)
        tmpA.op(tmpB, Path.Op.DIFFERENCE)
        fill.style = Paint.Style.FILL
        fill.color = moon
        c.drawPath(tmpA, fill)
        c.restore()
    }

    private fun fanous(c: Canvas, x: Float, t: Float) {
        val len = dp(8f)
        val glass = Color.rgb(24, 140, 150)
        val metal = Color.rgb(222, 180, 60)
        c.save()
        c.rotate(sin(t * 1.3f + 1f) * 6f, x, 0f)
        line.color = metal
        line.strokeWidth = dp(1f)
        c.drawLine(x, 0f, x, len, line)
        path.reset()
        path.moveTo(x - dp(7f), len + dp(9f))
        path.quadTo(x, len - dp(3f), x + dp(7f), len + dp(9f))
        path.close()
        fillPath(c, metal, null)
        path.reset()
        path.moveTo(x - dp(6.5f), len + dp(9f))
        path.lineTo(x + dp(6.5f), len + dp(9f))
        path.lineTo(x + dp(8.5f), len + dp(25f))
        path.lineTo(x - dp(8.5f), len + dp(25f))
        path.close()
        fillPath(c, alpha(glass, 235), metal)
        val flick = 0.7f + 0.3f * sin(t * 7f)
        oval(c, x, len + dp(17f), dp(3f), dp(5f), alpha(Color.rgb(255, 236, 150), (flick * 255).toInt()))
        fill.color = metal
        rect.set(x - dp(9.5f), len + dp(25f), x + dp(9.5f), len + dp(28f))
        c.drawRoundRect(rect, dp(1f), dp(1f), fill)
        oval(c, x, len + dp(31f), dp(1.6f), dp(1.6f), metal)
        c.restore()
    }

    private fun ghost(c: Canvas, gx: Float, gy: Float, t: Float) {
        path.reset()
        path.moveTo(gx - dp(9f), gy)
        rect.set(gx - dp(9f), gy - dp(9f), gx + dp(9f), gy + dp(9f))
        path.arcTo(rect, 180f, 180f, false)
        path.lineTo(gx + dp(9f), gy + dp(12f))
        path.quadTo(gx + dp(6f), gy + dp(8f), gx + dp(3f), gy + dp(12f))
        path.quadTo(gx, gy + dp(8f), gx - dp(3f), gy + dp(12f))
        path.quadTo(gx - dp(6f), gy + dp(8f), gx - dp(9f), gy + dp(12f))
        path.close()
        fillPath(c, Color.argb(238, 246, 246, 255), Color.rgb(170, 170, 205))
        oval(c, gx - dp(3.2f), gy - dp(1.5f), dp(1.5f), dp(2f), ink)
        oval(c, gx + dp(3.2f), gy - dp(1.5f), dp(1.5f), dp(2f), ink)
        oval(c, gx, gy + dp(3.6f), dp(1.6f), dp(2.1f) + sin(t * 3f) * dp(0.4f), ink)
        oval(c, gx - dp(6f), gy + dp(2.2f), dp(1.8f), dp(1.1f), alpha(Color.rgb(255, 150, 170), 150))
        oval(c, gx + dp(6f), gy + dp(2.2f), dp(1.8f), dp(1.1f), alpha(Color.rgb(255, 150, 170), 150))
    }

    private fun pumpkin(c: Canvas, x: Float, boxH: Float, t: Float) {
        val cy = boxH - dp(9f)
        val orange = Color.rgb(255, 125, 25)
        val dark = Color.rgb(190, 80, 10)
        body(c, x - dp(6.5f), cy, dp(8f), dp(9f), Color.rgb(235, 105, 15), dark)
        body(c, x + dp(6.5f), cy, dp(8f), dp(9f), Color.rgb(235, 105, 15), dark)
        body(c, x, cy, dp(8.5f), dp(9.5f), orange, dark)
        fill.style = Paint.Style.FILL
        fill.color = Color.rgb(70, 110, 40)
        rect.set(x - dp(1.5f), cy - dp(13f), x + dp(1.5f), cy - dp(8f))
        c.drawRoundRect(rect, dp(1f), dp(1f), fill)
        val glow = (0.75f + 0.25f * sin(t * 6f))
        fill.color = Color.rgb((255 * glow).toInt(), (215 * glow).toInt(), 70)
        for (sg in floatArrayOf(-1f, 1f)) {
            path.reset()
            path.moveTo(x + sg * dp(3.6f), cy - dp(5f))
            path.lineTo(x + sg * dp(6.4f), cy - dp(0.8f))
            path.lineTo(x + sg * dp(0.9f), cy - dp(0.8f))
            path.close()
            c.drawPath(path, fill)
        }
        path.reset()
        path.moveTo(x - dp(5.5f), cy + dp(2.2f))
        path.lineTo(x - dp(2.7f), cy + dp(4.8f))
        path.lineTo(x, cy + dp(2.4f))
        path.lineTo(x + dp(2.7f), cy + dp(4.8f))
        path.lineTo(x + dp(5.5f), cy + dp(2.2f))
        path.lineTo(x + dp(4f), cy + dp(6f))
        path.lineTo(x - dp(4f), cy + dp(6f))
        path.close()
        c.drawPath(path, fill)
    }

    private fun bat(c: Canvas, bx: Float, by: Float, t: Float) {
        val f = sin(t * 10f)
        val col = Color.rgb(50, 34, 70)
        for (sg in floatArrayOf(-1f, 1f)) {
            path.reset()
            path.moveTo(bx, by - dp(2f))
            path.quadTo(bx + sg * dp(9f), by - dp(9f) * f, bx + sg * dp(18f), by - dp(1f) * f)
            path.quadTo(bx + sg * dp(13f), by + dp(1f), bx + sg * dp(11f), by + dp(5f))
            path.quadTo(bx + sg * dp(7f), by + dp(2f), bx + sg * dp(5f), by + dp(5f))
            path.quadTo(bx + sg * dp(3f), by + dp(3f), bx, by + dp(3f))
            path.close()
            fillPath(c, col, null)
        }
        oval(c, bx, by + dp(0.5f), dp(3f), dp(4f), col)
        oval(c, bx - dp(1.2f), by - dp(0.8f), dp(0.7f), dp(0.7f), Color.rgb(255, 120, 80))
        oval(c, bx + dp(1.2f), by - dp(0.8f), dp(0.7f), dp(0.7f), Color.rgb(255, 120, 80))
    }

    /** Bendera Merah Putih berkibar. dir = +1 (berkibar ke kanan) atau -1 (ke kiri). */
    private fun flag(c: Canvas, poleX: Float, dir: Float, t: Float, phase: Float, boxH: Float) {
        val topY = dp(7f)
        val fw = dp(30f)
        val fh = dp(20f)
        line.color = Color.rgb(205, 207, 215)
        line.strokeWidth = dp(1.6f)
        c.drawLine(poleX, dp(3f), poleX, boxH, line)
        oval(c, poleX, dp(3.5f), dp(2.2f), dp(2.2f), gold)
        val n = 10
        val xs = FloatArray(n + 1)
        val w = FloatArray(n + 1)
        for (i in 0..n) {
            val f = i / n.toFloat()
            xs[i] = poleX + dir * f * fw
            w[i] = sin(t * 4.5f - f * 5.5f + phase) * dp(2.4f) * f
        }
        path.reset()
        path.moveTo(xs[0], topY + w[0])
        for (i in 1..n) path.lineTo(xs[i], topY + w[i])
        for (i in n downTo 0) path.lineTo(xs[i], topY + fh / 2f + w[i])
        path.close()
        fillPath(c, Color.rgb(225, 29, 46), null)
        path.reset()
        path.moveTo(xs[0], topY + fh / 2f + w[0])
        for (i in 1..n) path.lineTo(xs[i], topY + fh / 2f + w[i])
        for (i in n downTo 0) path.lineTo(xs[i], topY + fh + w[i])
        path.close()
        fillPath(c, Color.WHITE, null)
        path.reset()
        path.moveTo(xs[0], topY + w[0])
        for (i in 1..n) path.lineTo(xs[i], topY + w[i])
        for (i in n downTo 0) path.lineTo(xs[i], topY + fh + w[i])
        path.close()
        line.color = alpha(Color.rgb(150, 160, 178), 210)
        line.strokeWidth = dp(0.8f)
        c.drawPath(path, line)
    }

    /** Kembang api: tt 0..1 = naik (0..0.25) lalu meledak. */
    private fun burst(c: Canvas, x: Float, y: Float, tt: Float, color: Int, k: Float) {
        if (tt < 0.25f) {
            val up = tt / 0.25f
            oval(c, x, y + (1f - up) * dp(24f), dp(1.4f), dp(2.6f), color)
            return
        }
        val p = (tt - 0.25f) / 0.75f
        val r = (dp(3f) + p * dp(15f)) * k
        val a = ((1f - p) * 255).toInt().coerceIn(0, 255)
        line.color = alpha(color, a)
        line.strokeWidth = dp(1.5f)
        for (i in 0 until 10) {
            val ang = Math.toRadians(i * 36.0 + 18.0)
            val ca = kotlin.math.cos(ang).toFloat()
            val sa = sin(ang).toFloat()
            c.drawLine(x + ca * r * 0.55f, y + sa * r * 0.55f, x + ca * r, y + sa * r, line)
            oval(c, x + ca * r * 1.12f, y + sa * r * 1.12f, dp(1f), dp(1f), alpha(color, a))
        }
    }

    // ---------------------------------------------------------------- wajah

    private fun face(c: Canvas, s: CharSpec, cx: Float, hy: Float, closed: Boolean) {
        val ey = hy + dp(2f)
        val blush = if (s.isPerson) Color.rgb(245, 154, 168) else s.accent

        // pipi
        for (sg in floatArrayOf(-1f, 1f)) {
            oval(c, cx + sg * dp(19f), hy + dp(9f), dp(5f), dp(3.2f), alpha(blush, 150))
        }

        // bercak mata panda
        if (s.kind == Kind.PANDA) {
            for (sg in floatArrayOf(-1f, 1f)) {
                c.save()
                c.rotate(sg * -18f, cx + sg * dp(10.5f), ey)
                oval(c, cx + sg * dp(10.5f), ey, dp(6.8f), dp(8.4f), s.dark)
                c.restore()
            }
        }

        // mata
        for (sg in floatArrayOf(-1f, 1f)) {
            val x = cx + sg * dp(10.5f)
            if (closed) {
                line.color = if (s.kind == Kind.PANDA) Color.WHITE else ink
                line.strokeWidth = dp(1.7f)
                c.drawLine(x - dp(3.5f), ey, x + dp(3.5f), ey, line)
            } else if (s.kind == Kind.PANDA) {
                oval(c, x, ey, dp(3.2f), dp(4f), Color.WHITE)
                oval(c, x, ey, dp(1.9f), dp(2.6f), ink)
                oval(c, x + dp(0.8f), ey - dp(1.2f), dp(0.9f), dp(0.9f), Color.WHITE)
            } else {
                oval(c, x, ey, dp(3.4f), dp(4.4f), ink)
                oval(c, x + dp(1f), ey - dp(1.6f), dp(1.3f), dp(1.3f), Color.WHITE)
                oval(c, x - dp(0.9f), ey + dp(1.5f), dp(0.7f), dp(0.7f), alpha(Color.WHITE, 200))
            }
        }

        // hidung + mulut
        val ny = hy + dp(6.5f)
        when (s.kind) {
            Kind.CAT -> {
                oval(c, cx, ny, dp(2.2f), dp(1.5f), s.accent)
                wMouth(c, cx, hy + dp(8f))
                line.color = alpha(ink, 120)
                line.strokeWidth = dp(0.8f)
                for (sg in floatArrayOf(-1f, 1f)) {
                    c.drawLine(cx + sg * dp(17f), hy + dp(5f), cx + sg * dp(30f), hy + dp(2.5f), line)
                    c.drawLine(cx + sg * dp(17f), hy + dp(8f), cx + sg * dp(30f), hy + dp(9f), line)
                }
            }
            Kind.DOG -> {
                oval(c, cx, hy + dp(14f), dp(2.6f), dp(3.2f), s.accent) // lidah
                oval(c, cx, ny - dp(0.5f), dp(3.6f), dp(2.5f), ink)
                wMouth(c, cx, hy + dp(8.5f))
            }
            Kind.RABBIT -> {
                oval(c, cx, ny, dp(2.2f), dp(1.6f), s.accent)
                wMouth(c, cx, hy + dp(8f))
                rect.set(cx - dp(2.2f), hy + dp(11.8f), cx + dp(2.2f), hy + dp(16f))
                fill.style = Paint.Style.FILL
                fill.color = Color.WHITE
                c.drawRoundRect(rect, dp(1f), dp(1f), fill)
                line.color = alpha(ink, 150)
                line.strokeWidth = dp(0.8f)
                c.drawRoundRect(rect, dp(1f), dp(1f), line)
            }
            Kind.BEAR -> {
                oval(c, cx, ny, dp(3f), dp(2.1f), ink)
                wMouth(c, cx, hy + dp(8.5f))
            }
            Kind.PANDA -> {
                oval(c, cx, ny, dp(3f), dp(2.1f), ink)
                wMouth(c, cx, hy + dp(8.5f))
            }
            Kind.FOX -> {
                oval(c, cx, ny - dp(0.5f), dp(3.2f), dp(2.2f), ink)
                wMouth(c, cx, hy + dp(8.5f))
            }
            Kind.PENGUIN -> { // paruh oranye
                path.reset()
                path.moveTo(cx - dp(4.5f), hy + dp(5.5f))
                path.quadTo(cx, hy + dp(3.5f), cx + dp(4.5f), hy + dp(5.5f))
                path.quadTo(cx + dp(2f), hy + dp(11f), cx, hy + dp(11f))
                path.quadTo(cx - dp(2f), hy + dp(11f), cx - dp(4.5f), hy + dp(5.5f))
                path.close()
                fillPath(c, s.accent, Color.rgb(200, 120, 20))
            }
            Kind.HAMSTER -> {
                oval(c, cx, ny, dp(2.2f), dp(1.6f), s.accent)
                wMouth(c, cx, hy + dp(8f))
                rect.set(cx - dp(2f), hy + dp(11.8f), cx + dp(2f), hy + dp(15.5f))
                fill.style = Paint.Style.FILL
                fill.color = Color.WHITE
                c.drawRoundRect(rect, dp(1f), dp(1f), fill)
                line.color = alpha(ink, 150)
                line.strokeWidth = dp(0.8f)
                c.drawRoundRect(rect, dp(1f), dp(1f), line)
            }
            Kind.GIRL, Kind.BOY -> {
                line.color = ink
                line.strokeWidth = dp(1.3f)
                rect.set(cx - dp(3.6f), hy + dp(6f), cx + dp(3.6f), hy + dp(12f))
                c.drawArc(rect, 25f, 130f, false, line)
            }
        }
    }

    /** mulut berbentuk "w" kecil */
    private fun wMouth(c: Canvas, cx: Float, y: Float) {
        line.color = ink
        line.strokeWidth = dp(1.2f)
        rect.set(cx - dp(4.2f), y, cx, y + dp(4f))
        c.drawArc(rect, 0f, 180f, false, line)
        rect.set(cx, y, cx + dp(4.2f), y + dp(4f))
        c.drawArc(rect, 0f, 180f, false, line)
    }

    // ---------------------------------------------------------------- lengan

    /**
     * lx,ly = telapak kiri (di keyboard); rx,ry = telapak kanan (di mouse).
     * Koordinat sudah dalam piksel, sama dengan koordinat KeyboardView.
     */
    fun drawArms(
        c: Canvas, s: CharSpec, cx: Float, boxH: Float,
        lx: Float, ly: Float, rx: Float, ry: Float,
    ) {
        val sleeve = when {
            s.kind == Kind.PANDA -> s.dark
            s.isPerson -> s.accent
            else -> s.main
        }
        val hand = if (s.isPerson) s.main else s.light
        val sy = boxH - dp(8f)

        for (side in 0..1) {
            val sx = cx + if (side == 0) -dp(17f) else dp(17f)
            val px = if (side == 0) lx else rx
            val py = if (side == 0) ly else ry
            val bend = (sx - cx) * 0.35f
            path.reset()
            path.moveTo(sx, sy)
            path.quadTo((sx + px) / 2f + bend, (sy + py) / 2f - dp(1f), px, py)
            line.style = Paint.Style.STROKE
            line.color = s.dark
            line.strokeWidth = dp(11f)
            c.drawPath(path, line)
            line.color = sleeve
            line.strokeWidth = dp(8.6f)
            c.drawPath(path, line)

            body(c, px, py, dp(7.5f), dp(6.5f), hand, s.dark)
            if (!s.isPerson && s.kind != Kind.PANDA && s.kind != Kind.PENGUIN) { // bantalan kaki kecil
                oval(c, px, py + dp(1f), dp(2.6f), dp(2f), alpha(s.accent, 220))
            }
        }
    }
}
