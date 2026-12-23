package com.fundovivo.app

import android.content.Context
import org.json.JSONArray

/** Um papel de parede: arte 8K com profundidade ("img") ou cena 3D calculada em tempo real ("scene"). */
data class Wall(val id: String, val cat: String, val title: String, val fx: String, val scene: Boolean, val scale: Float) {
    val image get() = "wall/$id.webp"
    val depth get() = "depth/$id.webp"
    val thumb get() = "thumb/$id.webp"
    val shader get() = "shaders/$id.frag"
}

object Catalog {
    const val ALL = "todos"
    const val FAV = "favoritos"

    /** Ordem e nome das categorias na tela. */
    val CATEGORIES = linkedMapOf(
        ALL to "✨ Todos", FAV to "❤️ Favoritos", "vivo3d" to "🌀 3D em tempo real", "anime" to "⛩️ Animes",
        "games" to "🎮 Games", "filmes" to "🎬 Filmes", "carros" to "🚗 Carros", "baixos" to "🔥 Carros Baixos",
        "corrida" to "🏁 Corrida", "paisagem" to "🏔️ Paisagens", "cyberpunk" to "🌃 Cyberpunk", "espaco" to "🪐 Espaço",
        "fantasia" to "🐉 Fantasia", "animais" to "🐺 Animais", "oceano" to "🌊 Oceano", "abstrato" to "💎 Abstrato",
    )

    /** Número de cada efeito dentro do image.frag. */
    val FX = mapOf(
        "dust" to 0, "rain" to 1, "snow" to 2, "petals" to 3, "leaves" to 4, "embers" to 5, "stars" to 6,
        "fog" to 7, "bubbles" to 8, "fireflies" to 9, "speed" to 10,
    )

    @Volatile private var cache: List<Wall>? = null

    fun load(ctx: Context): List<Wall> = cache ?: parse(
        ctx.assets.open("catalog.json").bufferedReader().use { it.readText() }
    ).also { cache = it }

    fun parse(json: String): List<Wall> {
        val a = JSONArray(json)
        return List(a.length()) {
            val o = a.getJSONObject(it)
            Wall(o.getString("id"), o.getString("cat"), o.getString("title"), o.optString("fx", "dust"),
                o.optBoolean("scene"), o.optDouble("scale", 1.0).toFloat())
        }
    }

    fun filter(all: List<Wall>, cat: String, favs: Set<String>): List<Wall> = when (cat) {
        ALL -> all
        FAV -> all.filter { it.id in favs }
        else -> all.filter { it.cat == cat }
    }

    /** Próximo da troca automática: usa os favoritos se houver ao menos dois, senão todos; nunca repete o atual. */
    fun next(all: List<Wall>, current: String, favs: Set<String>, rnd: kotlin.random.Random = kotlin.random.Random): Wall {
        val pool = all.filter { it.id in favs }.takeIf { it.size > 1 } ?: all
        return pool.filter { it.id != current }.ifEmpty { pool }.random(rnd)
    }
}
