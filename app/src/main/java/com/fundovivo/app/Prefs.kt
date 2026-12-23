package com.fundovivo.app

import android.content.Context
import android.content.SharedPreferences

class Prefs(ctx: Context) {
    val sp: SharedPreferences = ctx.applicationContext.getSharedPreferences("fundo", Context.MODE_PRIVATE)
    var current: String
        get() = sp.getString("current", "") ?: ""
        set(v) = sp.edit().putString("current", v).apply()
    var favs: Set<String>
        get() = sp.getStringSet("favs", emptySet())!!.toSet()
        set(v) = sp.edit().putStringSet("favs", v).apply()
    /** 0..200 (%) */
    var depth: Int get() = sp.getInt("depth", 100); set(v) = sp.edit().putInt("depth", v).apply()
    var fx: Int get() = sp.getInt("fx", 100); set(v) = sp.edit().putInt("fx", v).apply()
    var speed: Int get() = sp.getInt("speed", 100); set(v) = sp.edit().putInt("speed", v).apply()
    /** 0 = economia, 1 = equilibrado, 2 = máxima */
    var quality: Int get() = sp.getInt("quality", 1); set(v) = sp.edit().putInt("quality", v).apply()
    /** Troca automática: minutos; 0 = desligada, 1 = a cada desbloqueio */
    var shuffle: Int get() = sp.getInt("shuffle", 0); set(v) = sp.edit().putInt("shuffle", v).apply()
    var lastShuffle: Long get() = sp.getLong("lastShuffle", 0); set(v) = sp.edit().putLong("lastShuffle", v).apply()

    companion object {
        fun shuffleDue(everyMin: Int, last: Long, now: Long): Boolean = when (everyMin) {
            0 -> false
            1 -> now - last > 5_000
            else -> now - last >= everyMin * 60_000L
        }
    }
}
