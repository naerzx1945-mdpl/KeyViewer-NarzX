package com.example.keyviewer

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import kotlin.math.abs
import kotlin.math.sin

/** Jenis karakter chibi (semua desain orisinal, digambar lewat kode). */
enum class Kind { CAT, DOG, RABBIT, BEAR, PANDA, GIRL, BOY }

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
}

object Characters {
    private fun c(s: String) = Color.parseColor(s)

    val all = listOf(
        CharSpec("Kucing Oranye", Kind.CAT, c("#F5A25D"), c("#C9742A"), c("#FFE9CF"), c("#F7A8B8")),
        CharSpec("Anjing Imut", Kind.DOG, c("#E2B27A"), c("#9A6A36"), c("#FFF1DC"), c("#FF8FA3")),
        CharSpec("Kelinci Putih", Kind.RABBIT, c("#FFFFFF"), c("#C9B3C7"), c("#FFFFFF"), c("#F8A5C2")),
        CharSpec("Beruang Cokelat", Kind.BEAR, c("#A47552"), c("#6B4129"), c("#EBD2B6"), c("#F4A6A6")),
        CharSpec("Panda", Kind.PANDA, c("#FFFFFF"), c("#2B2B2B"), c("#F1F1F1"), c("#F8A5B8")),
        CharSpec("Cewek Imut", Kind.GIRL, c("#FFE1C9"), c("#C98B63"), c("#FFFFFF"), c("#B794F6"), c("#EE7AA3")),
        CharSpec("Cowok Imut", Kind.BOY, c("#FFDDBF"), c("#C58A60"), c("#FFFFFF"), c("#4DA3FF"), c("#3B3F66")),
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
            Kind.BOY -> Unit
        }

        // kepala
        body(c, cx, hy, dp(28f), dp(23f), s.main, s.dark)

        // moncong
        if (s.kind == Kind.BEAR) oval(c, cx, hy + dp(8f), dp(10f), dp(7.5f), s.light)
        if (s.kind == Kind.DOG) {
            oval(c, cx + dp(11f), hy + dp(1f), dp(9f), dp(9.5f), alpha(s.dark, 190)) // bercak mata
            oval(c, cx, hy + dp(8f), dp(10f), dp(7.5f), s.light)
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

        if (season != 0) accessories(c, season, cx, hy)
        if (season == 1) snowman(c, cx, boxH, t, jump)

        c.restore()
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

    /** Skin Natal tanpa karakter: hanya manusia salju. */
    fun drawSeasonOnly(c: Canvas, season: Int, cx: Float, boxH: Float, t: Float, jump: Float, totalW: Float) {
        if (season != 1) return
        c.save()
        c.clipRect(0f, 0f, totalW, boxH)
        snowman(c, cx, boxH, t, jump)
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
            if (!s.isPerson && s.kind != Kind.PANDA) { // bantalan kaki kecil
                oval(c, px, py + dp(1f), dp(2.6f), dp(2f), alpha(s.accent, 220))
            }
        }
    }
}
