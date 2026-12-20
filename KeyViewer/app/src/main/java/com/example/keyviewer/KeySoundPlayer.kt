package com.example.keyviewer

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.view.KeyEvent
import kotlin.random.Random

/**
 * Memutar suara keyboard mekanik. Suara dipilih sesuai UKURAN tombol
 * (kecil / sedang / besar / jumbo) dan variasinya diacak supaya tidak monoton.
 * File suara ada di res/raw: kecil_down_01.ogg, kecil_up_1.ogg, dst.
 */
class KeySoundPlayer(private val ctx: Context) {

    private val pool: SoundPool = SoundPool.Builder()
        .setMaxStreams(8)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val down = HashMap<String, List<Int>>()
    private val up = HashMap<String, List<Int>>()
    private val last = HashMap<String, Int>()

    init {
        val counts = mapOf("kecil" to 16, "sedang" to 10, "besar" to 8, "jumbo" to 6)
        for ((tier, n) in counts) {
            down[tier] = (1..n).mapNotNull { load("${tier}_down_%02d".format(it)) }
            up[tier] = (1..4).mapNotNull { load("${tier}_up_$it") }
        }
    }

    private fun load(name: String): Int? {
        val id = ctx.resources.getIdentifier(name, "raw", ctx.packageName)
        return if (id != 0) pool.load(ctx, id, 1) else null
    }

    private fun tierOf(code: Int): String = when (code) {
        KeyEvent.KEYCODE_SPACE -> "jumbo"
        KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER,
        KeyEvent.KEYCODE_SHIFT_LEFT, KeyEvent.KEYCODE_SHIFT_RIGHT -> "besar"
        KeyEvent.KEYCODE_TAB, KeyEvent.KEYCODE_CAPS_LOCK, KeyEvent.KEYCODE_DEL,
        KeyEvent.KEYCODE_CTRL_LEFT, KeyEvent.KEYCODE_CTRL_RIGHT,
        KeyEvent.KEYCODE_ALT_LEFT, KeyEvent.KEYCODE_ALT_RIGHT,
        KeyEvent.KEYCODE_ESCAPE -> "sedang"
        else -> "kecil"
    }

    /** @param volume 0..1 */
    fun play(keyCode: Int, isDown: Boolean, volume: Float) {
        if (volume <= 0f) return
        val tier = tierOf(keyCode)
        val list = (if (isDown) down else up)[tier] ?: return
        if (list.isEmpty()) return
        val mapKey = tier + isDown
        var i = Random.nextInt(list.size)
        if (list.size > 1 && i == last[mapKey]) i = (i + 1) % list.size
        last[mapKey] = i
        val rate = 0.95f + Random.nextFloat() * 0.1f
        pool.play(list[i], volume, volume, 1, 0, rate)
    }

    fun release() = pool.release()
}
