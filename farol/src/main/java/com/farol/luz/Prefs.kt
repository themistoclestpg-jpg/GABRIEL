package com.farol.luz

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import java.util.Calendar

const val PLACE_RING = 0
const val PLACE_EDGE = 1
const val PLACE_BOTH = 2

class Prefs(private val ctx: Context) {
    val sp: SharedPreferences = ctx.getSharedPreferences("farol", Context.MODE_PRIVATE)

    val light get() = sp.getBoolean("light", true)
    val place get() = sp.getInt("place", PLACE_RING)
    val style get() = sp.getInt("style", 0)
    val blink get() = sp.getBoolean("blink", true)
    /** 0 = até desbloquear. */
    val minutes get() = sp.getInt("minutes", 30)
    val brightness get() = sp.getInt("brightness", 40)
    val pocket get() = sp.getBoolean("pocket", true)
    val quiet get() = sp.getBoolean("quiet", false)
    val quietFrom get() = sp.getInt("quietFrom", 23 * 60)
    val quietTo get() = sp.getInt("quietTo", 7 * 60)

    val island get() = sp.getBoolean("island", true)
    val seconds get() = sp.getInt("seconds", 5)
    val hideText get() = sp.getBoolean("hideText", false)
    val music get() = sp.getBoolean("music", true)
    val charging get() = sp.getBoolean("charging", true)

    val dx get() = sp.getInt("dx", 0)
    val dy get() = sp.getInt("dy", 0)
    val scale get() = sp.getInt("scale", 100)

    fun put(key: String, v: Any) = sp.edit().run {
        when (v) { is Boolean -> putBoolean(key, v); is Int -> putInt(key, v); else -> error(key) }
        apply()
    }

    fun appOn(pkg: String) = sp.getBoolean("on_$pkg", true)
    /** Cor escolhida pela pessoa, ou nulo para automática. */
    fun customColor(pkg: String): Int? = if (sp.contains("color_$pkg")) sp.getInt("color_$pkg", 0) else null
    fun setColor(pkg: String, c: Int?) = sp.edit().run { if (c == null) remove("color_$pkg") else putInt("color_$pkg", c); apply() }

    fun colorOf(pkg: String, fallback: Int = 0): Int = customColor(pkg) ?: autoColor(pkg, fallback)

    fun autoColor(pkg: String, fallback: Int = 0): Int = cache.getOrPut(pkg) {
        val icon = runCatching { ctx.packageManager.getApplicationIcon(pkg) }.getOrNull()
        icon?.let { vivid(it.pixels(48)) } ?: fallback.takeIf { it != 0 }?.let { vivid(intArrayOf(it or (255 shl 24))) } ?: DEFAULT
    }

    fun inQuietNow(): Boolean {
        if (!quiet) return false
        val c = Calendar.getInstance()
        return inQuiet(c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE), quietFrom, quietTo)
    }

    fun hole(): Hole {
        val m = ctx.resources.displayMetrics
        val base = screenHole(ctx) ?: Hole(m.widthPixels / 2f, 24 * m.density, 22 * m.density, 22 * m.density)
        return Hole(base.cx + dx * m.density / 2, base.cy + dy * m.density / 2, base.w * scale / 100f, base.h * scale / 100f)
    }

    private companion object {
        val cache = java.util.concurrent.ConcurrentHashMap<String, Int>()
        const val DEFAULT = 0xFFFFB547.toInt()
    }
}

fun Drawable.toBitmap(size: Int): Bitmap {
    val b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val old = copyBounds()
    setBounds(0, 0, size, size); draw(Canvas(b)); bounds = old
    return b
}

private fun Drawable.pixels(size: Int): IntArray =
    IntArray(size * size).also { toBitmap(size).getPixels(it, 0, size, 0, 0, size, size) }
