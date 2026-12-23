package com.fundovivo.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

/** Um papel de parede: arte 8K com profundidade ("img") ou cena 3D calculada em tempo real ("scene"). */
data class Wall(val id: String, val cat: String, val title: String, val fx: List<String>, val scene: Boolean, val scale: Float,
                val light: Pair<Double, Double>? = null, val spark: Pair<Double, Double>? = null,
                val mesh: Boolean = false, val photo: String = "", val dir: String? = null) {
    val image get() = if (dir != null) "$dir/img.webp" else "wall/$id.webp"
    val depth get() = if (dir != null) "$dir/depth.webp" else "depth/$id.webp"
    val thumb get() = if (dir != null) "$dir/thumb.webp" else "thumb/$id.webp"
    val shader get() = "shaders/$id.frag"

    /** Liga no image.frag só os efeitos desta arte. */
    val defines get() = buildString {
        for (f in fx) append("#define FX_${f.uppercase(Locale.ROOT)}\n")
        light?.let { append(vec("LIGHT", it)) }
        spark?.let { append(vec("SPARK", it)) }
    }

    private fun vec(n: String, p: Pair<Double, Double>) = "#define $n vec2(%.4f,%.4f)\n".format(Locale.ROOT, p.first, p.second)
}

object Catalog {
    const val ALL = "todos"
    const val FAV = "favoritos"

    /** Ordem e nome das categorias na tela. */
    val CATEGORIES = linkedMapOf(
        ALL to "✨ Todos", FAV to "❤️ Favoritos", MyPhotos.CAT to "📷 Minhas fotos", "vivo3d" to "🌀 3D em tempo real", "anime" to "⛩️ Animes",
        "games" to "🎮 Games", "filmes" to "🎬 Filmes", "carros" to "🚗 Carros", "baixos" to "🔥 Carros Baixos",
        "corrida" to "🏁 Corrida", "paisagem" to "🏔️ Paisagens", "cyberpunk" to "🌃 Cyberpunk", "espaco" to "🪐 Espaço",
        "fantasia" to "🐉 Fantasia", "animais" to "🐺 Animais", "oceano" to "🌊 Oceano", "abstrato" to "💎 Abstrato",
    )

    @Volatile private var cache: List<Wall>? = null

    fun load(ctx: Context): List<Wall> = cache ?: (MyPhotos.list(ctx) + parse(
        ctx.assets.open("catalog.json").bufferedReader().use { it.readText() }
    )).also { cache = it }

    fun reload() { cache = null }

    fun parse(json: String): List<Wall> {
        val a = JSONArray(json)
        return List(a.length()) {
            val o = a.getJSONObject(it)
            Wall(o.getString("id"), o.getString("cat"), o.getString("title"), o.optString("fx").split(" ").filter { it.isNotEmpty() },
                o.optBoolean("scene"), o.optDouble("scale", 1.0).toFloat(), point(o, "light"), point(o, "spark"),
                o.optBoolean("mesh"), o.optString("photo"))
        }
    }

    private fun point(o: JSONObject, k: String) = o.optJSONArray(k)?.let { it.getDouble(0) to it.getDouble(1) }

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
