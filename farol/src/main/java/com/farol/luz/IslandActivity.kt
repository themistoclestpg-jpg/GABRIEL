package com.farol.luz

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.Toast

/** Aparência da ilha. A própria ilha, no topo da tela, mostra cada mudança na hora. */
class IslandActivity : Activity() {
    private val prefs by lazy { Prefs(this) }
    private lateinit var body: LinearLayout

    /** Conjuntos prontos: cada um acerta vários ajustes de uma vez. */
    private val presets: List<Pair<String, Map<String, Int>>> = listOf(
        "Padrão" to mapOf("pillSkin" to 0, "theme" to 0, "border" to 0, "opacity" to 100, "corner" to 28),
        "Vidro" to mapOf("pillSkin" to 1, "theme" to 2, "border" to 0, "opacity" to 85, "corner" to 32),
        "Neon" to mapOf("pillSkin" to 0, "theme" to 4, "border" to 3, "borderW" to 2, "color1" to 0xFF2BC8FF.toInt(), "color2" to 0xFFE84DFF.toInt(), "opacity" to 100),
        "Aurora" to mapOf("pillSkin" to 2, "theme" to 3, "border" to 1, "opacity" to 100, "corner" to 30),
        "Pôr do sol" to mapOf("pillSkin" to 2, "theme" to 8, "color1" to 0xFF8C2F6B.toInt(), "color2" to 0xFFE0703A.toInt(), "border" to 1, "opacity" to 100, "corner" to 30),
        "Papel" to mapOf("pillSkin" to 0, "theme" to 5, "border" to 1, "opacity" to 100, "corner" to 18),
    )

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        tab = intent.getIntExtra("tab", 0)
        body = column(label("Design da ilha", 32f, bold = true).lp(l = 4, t = 8, b = 18))
        body.addView(Tabs(this, listOf("Pílula" to null, "Cartão" to null, "Animação" to null, "Ajustes" to null), tab) { tab = it; draw() }.apply { background = Glass(dp(28).toFloat(), 0x33FFFFFF) }.lp(MATCH_PARENT, dp(56), b = 6))
        page = column(); body.addView(page.wide())
        bar = row().apply { background = Glass(dp(36).toFloat(), 0, .45f); setPadding(dp(22), dp(8), dp(10), dp(8)) }
        stage("Design da ilha", body, bar); draw()
    }

    private lateinit var bar: LinearLayout
    private lateinit var page: LinearLayout
    private var tab = 0
    private var group = 0

    private fun set(key: String, v: Any) { prefs.put(key, v); Hub.service?.island?.restyle() }

    private fun draw() {
        page.removeAllViews()
        when (tab) { 0 -> pill(); 1 -> cards(); 2 -> motions(); else -> adjust() }
        drawBar()
    }

    /** Barra de baixo: o que está em uso, favorito e teste. */
    private fun drawBar() {
        bar.removeAllViews()
        val name = when (tab) { 1 -> THEMES[prefs.theme]; 2 -> MOTIONS[prefs.motion].name; else -> SKINS[prefs.pillSkin].name }
        bar.addView(column(label("Em uso", 12f, MUTED), label(name, 16f, bold = true, lines = 1).wide(3)).lp(0, weight = 1f))
        if (tab == 0 || tab == 2) {
            val on = name in prefs.stars
            bar.addView(label(if (on) "★" else "☆", 26f, AMBER).apply {
                gravity = Gravity.CENTER; background = tappable(null, dp(24)); contentDescription = if (on) "Tirar dos favoritos" else "Marcar como favorito"
                setOnClickListener { prefs.put("stars", (if (on) prefs.stars - name else prefs.stars + name).joinToString(",")); draw() }
            }.lp(dp(48), dp(48), r = 8))
        }
        bar.addView(button("Testar na ilha", AMBER, INK) { if (Hub.service == null) toast("Permita a acessibilidade na tela inicial primeiro.") else Hub.service?.island?.sample() })
    }

    /** Grade de três colunas com miniaturas. */
    private fun grid(items: List<Int>, names: (Int) -> String, chosen: Int, card: Boolean, pick: (Int) -> Unit) {
        for (line in items.chunked(3)) {
            val r = row()
            for (n in 0..2) {
                val i = line.getOrNull(n)
                if (i == null) { r.addView(View(this).lp(0, 1, 1f, l = 4, r = 4)); continue }
                val on = i == chosen
                val art = SkinView(this, i, card, Theme(if (card) i else prefs.theme, prefs.color1, prefs.color2, Photo.get(this)), on)
                r.addView(column(
                    FrameLayout(this).apply { background = shape(PANEL2, dp(16)); clipToOutline = true; addView(art) }.lp(MATCH_PARENT, dp(76)),
                    label(names(i), 13f, if (on) AMBER else TEXT, true, 1).apply { gravity = Gravity.CENTER }.wide(8),
                ).apply {
                    setPadding(dp(5), dp(5), dp(5), dp(10)); background = tappable(if (on) shape(PANEL, dp(20), AMBER, dp(2)) else Glass(dp(20).toFloat(), PANEL), dp(20))
                    isSelected = on; contentDescription = names(i); setOnClickListener { pick(i) }
                }.lp(0, weight = 1f, l = 4, r = 4))
            }
            page.addView(r.wide(8))
        }
    }

    private fun pill() {
        page.addView(choices("Estilos de pílula", GROUPS, group) { group = it; draw() })
        val shown = SKINS.indices.filter { group == 0 || SKINS[it].group == group || group == 1 && SKINS[it].name in prefs.stars }
        if (shown.isEmpty()) page.addView(label("Toque na estrela da barra de baixo para guardar o estilo em uso aqui.", 14f, MUTED).lp(l = 4, t = 14))
        grid(shown, { SKINS[it].name }, prefs.pillSkin, false) { set("pillSkin", it); draw() }
        page.addView(card(
            toggle("Desenho em movimento", "Para sozinho na economia de bateria.", prefs.pillMove) { set("pillMove", it) },
            choices("Efeito por cima", PILLS, prefs.pill) { set("pill", it) },
        ).wide(18))
    }

    private fun cards() {
        page.addView(label("Estilos de cartão", 16f).lp(l = 4, t = 8, b = 4))
        grid(THEMES.indices.toList(), { THEMES[it] }, prefs.theme, true) { if (it == 9 && Photo.get(this) == null) choosePhoto() else { set("theme", it); draw() } }
        page.addView(card(
            choices("Formato", LAYOUTS, prefs.layout) { set("layout", it) },
            slider("Largura", 60, 100, prefs.cardW, { "$it%" }) { set("cardW", it) },
            slider("Cantos", 0, 44, prefs.corner, { "$it" }) { set("corner", it) },
            link("Foto no fundo", if (Photo.get(this) == null) "Escolher uma imagem do celular" else "Trocar a imagem") { choosePhoto() },
        ).wide(18))
    }

    private var kind = 0
    private fun motions() {
        page.addView(choices("Como o cartão abre", MOTION_GROUPS, kind) { kind = it; draw() })
        val shown = MOTIONS.indices.filter { kind == 0 || MOTIONS[it].group == kind || kind == 1 && MOTIONS[it].name in prefs.stars }
        if (shown.isEmpty()) page.addView(label("Toque na estrela da barra de baixo para guardar a animação em uso aqui.", 14f, MUTED).lp(l = 4, t = 14))
        val theme = Theme(prefs.theme, prefs.color1, prefs.color2, Photo.get(this))
        for (line in shown.chunked(2)) {
            val r = row()
            for (n in 0..1) {
                val i = line.getOrNull(n)
                if (i == null) { r.addView(View(this).lp(0, 1, 1f, l = 4, r = 4)); continue }
                val on = i == prefs.motion; val art = MotionView(this, MOTIONS[i], prefs, theme, i)
                r.addView(column(
                    FrameLayout(this).apply { background = shape(PANEL2, dp(18)); clipToOutline = true; addView(art) }.lp(MATCH_PARENT, dp(96)),
                    label(MOTIONS[i].name, 15f, if (on) AMBER else TEXT, true, 1).lp(l = 8, t = 11),
                ).apply {
                    setPadding(dp(6), dp(6), dp(6), dp(13)); background = tappable(if (on) shape(PANEL, dp(24), AMBER, dp(2)) else Glass(dp(24).toFloat(), PANEL), dp(24))
                    isSelected = on; contentDescription = MOTIONS[i].name; setOnClickListener { prefs.put("motion", i); draw() }
                }.lp(0, weight = 1f, l = 4, r = 4))
            }
            page.addView(r.wide(10))
        }
        page.addView(card(
            slider("Velocidade", 40, 200, prefs.animSpeed, { "$it%" }) { prefs.put("animSpeed", it) },
            toggle("Vibrar ao mostrar", "Um toque leve quando o cartão abre.", prefs.haptic) { prefs.put("haptic", it) },
        ).wide(18))
    }

    private fun adjust() {
        val now = presets.indexOfFirst { p -> p.second.all { (k, v) -> prefs.sp.getInt(k, DEFAULTS[k] ?: 0) == v } }
        page.addView(card(choices("Conjuntos prontos", presets.map { it.first }, now) { i ->
            prefs.sp.edit().apply { presets[i].second.forEach { (k, v) -> putInt(k, v) } }.apply()
            Hub.service?.island?.restyle(); draw()
        }).wide())
        fun signed(v: Int) = if (v > 0) "+$v" else "$v"
        page.addView(heading("Posição e tamanho"))
        page.addView(card(
            slider("Horizontal", -160, 160, prefs.ix, ::signed) { set("ix", it) },
            slider("Vertical", -30, 200, prefs.iy, ::signed) { set("iy", it) },
            slider("Largura da pílula", -20, 120, prefs.pillW, ::signed) { set("pillW", it) },
            slider("Altura da pílula", -10, 30, prefs.pillH, ::signed) { set("pillH", it) },
        ).wide())
        page.addView(heading("Transparência, contorno e cores"))
        fun color(name: String, key: String, v: Int) = row(label(name, 16f).lp(0, weight = 1f), View(this).lp(dp(36), dp(36)).apply { background = shape(v, dp(18), 0x66FFFFFF) })
            .apply { minimumHeight = dp(60); wide(); contentDescription = "Escolher $name"; setOnClickListener { palette(name, start = v) { set(key, it); draw() } } }
        page.addView(card(
            slider("Opacidade", 20, 100, prefs.opacity, { "$it%" }) { set("opacity", it) },
            choices("Contorno", BORDERS, prefs.border) { set("border", it) },
            slider("Espessura do contorno", 1, 6, prefs.borderW, { "$it" }) { set("borderW", it) },
            color("Minha cor 1", "color1", prefs.color1), color("Minha cor 2", "color2", prefs.color2),
        ).wide())
        page.addView(button("Restaurar tudo", PANEL2, TEXT) { KEYS.forEach { prefs.sp.edit().remove(it).apply() }; Hub.service?.island?.restyle(); draw() }.wide(18))
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()

    private fun choosePhoto() {
        val i = Intent(Intent.ACTION_GET_CONTENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE)
        if (runCatching { startActivityForResult(i, 1) }.isFailure) toast("Nenhum app de imagens encontrado.")
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(q: Int, r: Int, d: Intent?) {
        val uri = d?.data
        if (r == RESULT_OK && uri != null) { if (Photo.save(this, uri)) set("theme", 9) else toast("Não consegui abrir essa imagem. Tente outra.") }
        draw()
    }

    private companion object {
        val DEFAULTS = mapOf("opacity" to 100, "corner" to 28, "borderW" to 2)
        val KEYS = listOf("ix", "iy", "pillW", "pillH", "cardW", "corner", "opacity", "pillSkin", "pillMove", "motion", "animSpeed", "theme", "border", "borderW", "color1", "color2", "pill", "layout")
    }
}
