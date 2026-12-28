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
    val speed get() = sp.getInt("speed", 100)
    val thick get() = sp.getInt("thick", 100)
    val onSec get() = sp.getInt("onSec", 4)
    val gapSec get() = sp.getInt("gapSec", 4)
    val blink get() = sp.getBoolean("blink", true)
    /** 0 = até desbloquear. */
    val minutes get() = sp.getInt("minutes", 30)
    val brightness get() = sp.getInt("brightness", 40)
    val pocket get() = sp.getBoolean("pocket", true)
    val quiet get() = sp.getBoolean("quiet", false)
    val quietFrom get() = sp.getInt("quietFrom", 23 * 60)
    val quietTo get() = sp.getInt("quietTo", 7 * 60)

    val theme get() = sp.getInt("theme", 0)
    val layout get() = sp.getInt("layout", 0)
    /** Desenho ao desbloquear; índice de UNLOCKS, 0 desliga. */
    val unlock get() = sp.getInt("unlock", 1)
    /** Formato; índice de UNLOCK_FORMS. A chave guarda o nome usado na 1.3. */
    val unlockForm get() = sp.getInt("unlockSize", 0)
    val unlockRgb get() = sp.getInt("unlockRgb", 0xFF5CC8FF.toInt())
    val unlockZoom get() = sp.getInt("unlockZoom", 100)
    val unlockW get() = sp.getInt("unlockW", 0)
    val unlockH get() = sp.getInt("unlockH", 0)
    /** 0 = igual à pílula; senão, índice de THEMES mais um. */
    val unlockBack get() = sp.getInt("unlockBack", 0)
    /** Tempo total na tela, em décimos de segundo. */
    val unlockTime get() = sp.getInt("unlockTime", 18)
    val unlockText: String get() = sp.getString("unlockText", "").orEmpty()
    val unlockColor get() = sp.getInt("unlockColor", 0)
    /** Silhueta do cartão; índice de SHAPES. */
    val shape get() = sp.getInt("shape", 0)
    // Personalização da ilha; medidas em dp.
    val ix get() = sp.getInt("ix", 0)
    val iy get() = sp.getInt("iy", 0)
    val pillW get() = sp.getInt("pillW", 0)
    val pillH get() = sp.getInt("pillH", 0)
    val cardW get() = sp.getInt("cardW", 100)
    val corner get() = sp.getInt("corner", 28)
    val opacity get() = sp.getInt("opacity", 100)
    val pillSkin get() = sp.getInt("pillSkin", 0)
    val pillMove get() = sp.getBoolean("pillMove", true)
    /** Favoritos da galeria, pelo nome do desenho. */
    val stars: Set<String> get() = sp.getString("stars", "").orEmpty().split(',').filter { it.isNotEmpty() }.toSet()
    val color1 get() = sp.getInt("color1", 0xFF6A5BFF.toInt())
    val color2 get() = sp.getInt("color2", 0xFFFF4DA6.toInt())
    val border get() = sp.getInt("border", 0)
    val borderW get() = sp.getInt("borderW", 2)
    val pillText: String get() = sp.getString("pillText", "").orEmpty()
    /** Animação de abertura; índice de MOTIONS. */
    val motion get() = sp.getInt("motion", 0)
    val animSpeed get() = sp.getInt("animSpeed", 100)
    val haptic get() = sp.getBoolean("haptic", true)
    val hideFull get() = sp.getBoolean("hideFull", true)
    /** O que a pílula mostra de cada lado da câmera; índices de INFOS. */
    val infoL get() = sp.getInt("infoL", 0)
    val infoR get() = sp.getInt("infoR", 0)
    val note: String get() = sp.getString("note", "").orEmpty()
    val countName: String get() = sp.getString("countName", "").orEmpty()
    val countAt get() = sp.getLong("countAt", 0)
    /** Responder sem abrir o app. */
    val reply get() = sp.getBoolean("reply", true)
    /** 0 = botão já no cartão; 1 = só no cartão ampliado. */
    val replyAt get() = sp.getInt("replyAt", 0)
    val quick get() = sp.getBoolean("quick", true)
    val quick1: String get() = sp.getString("quick1", "Ok 👍").orEmpty()
    val quick2: String get() = sp.getString("quick2", "Já te respondo").orEmpty()
    /** Ações dos gestos na pílula; índices de ACTIONS. */
    val gTap get() = sp.getInt("gTap", 1)
    val gHold get() = sp.getInt("gHold", 2)
    val gSide get() = sp.getInt("gSide", 0)
    val gDown get() = sp.getInt("gDown", 3)
    val row: List<String> get() = sp.getString("row", "").orEmpty().split(',').filter { it.isNotEmpty() }
    val lowBattery get() = sp.getBoolean("lowBattery", true)
    val ringer get() = sp.getBoolean("ringer", true)
    val minBattery get() = sp.getInt("minBattery", 0)
    val remind get() = sp.getInt("remind", 0)
    val idle get() = sp.getBoolean("idle", true)
    val pill get() = sp.getInt("pill", 0)
    val live get() = sp.getBoolean("live", true)
    val devices get() = sp.getBoolean("devices", true)
    val panel: List<String> get() = panelOrder(sp.getString("panel", null), TILES.map { it.id })
    val island get() = sp.getBoolean("island", true)
    val seconds get() = sp.getInt("seconds", 5)
    val hideText get() = sp.getBoolean("hideText", false)
    val music get() = sp.getBoolean("music", true)
    val charging get() = sp.getBoolean("charging", true)

    val dx get() = sp.getInt("dx", 0)
    val dy get() = sp.getInt("dy", 0)
    val scale get() = sp.getInt("scale", 100)

    fun put(key: String, v: Any) = sp.edit().run {
        when (v) { is Boolean -> putBoolean(key, v); is Int -> putInt(key, v); is String -> putString(key, v); is Long -> putLong(key, v); else -> error(key) }
        apply()
    }

    fun appOn(pkg: String) = sp.getBoolean("on_$pkg", true)
    /** Cor escolhida pela pessoa, ou nulo para automática. */
    fun customColor(pkg: String): Int? = if (sp.contains("color_$pkg")) sp.getInt("color_$pkg", 0) else null
    fun setColor(pkg: String, c: Int?) = sp.edit().run { if (c == null) remove("color_$pkg") else putInt("color_$pkg", c); apply() }

    fun colorOf(pkg: String, fallback: Int = 0): Int = customColor(pkg) ?: if (pkg == ctx.packageName) DEFAULT else autoColor(pkg, fallback)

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
