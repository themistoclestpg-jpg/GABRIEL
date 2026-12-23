package com.fundovivo.app

import org.junit.Assert.*
import org.junit.Test
import java.io.File
import kotlin.random.Random

class CatalogTest {
    private val assets = File("src/main/assets")
    private val all = Catalog.parse(File(assets, "catalog.json").readText())

    @Test fun todosOsArquivosExistem() {
        for (w in all) {
            val need = if (w.mesh) listOf(w.thumb) + meshFiles(w.id) else if (w.scene) listOf(w.shader, w.thumb) + listOf(w.photo).filter { it.isNotEmpty() } else listOf(w.image, w.depth, w.thumb)
            for (f in need) assertTrue("falta $f", File(assets, f).length() > 0)
        }
    }

    private val scenes = org.json.JSONObject(File(assets, "scenes3d.json").readText())

    private fun meshFiles(id: String): List<String> {
        val c = scenes.getJSONObject(id)
        val f = File(assets, "mesh/${c.getString("mesh")}.mesh").readBytes()
        val b = java.nio.ByteBuffer.wrap(f).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        val m = org.json.JSONObject(String(f, 4, b.getInt(0)))
        val tri = m.getInt("opaque") + m.getInt("glass")
        assertEquals(id, 4 + b.getInt(0) + m.getInt("verts") * 24 + tri * 4 + 128 * 128, f.size)
        assertTrue(id, m.getJSONArray("mats").length() <= 24)   // tamanho dos vetores no shader
        for (k in c.getJSONObject("mats").keys()) assertTrue("$id: material $k", m.getJSONArray("mats").let { a -> (0 until a.length()).any { a.getJSONObject(it).getString("name") == k } })
        val tex = m.getJSONArray("tex").let { a -> (0 until a.length()).flatMap { i -> List(3) { a.getJSONArray(i).getString(it) } } }.filter { it.isNotEmpty() }
        return listOf("env/${c.getString("env")}.webp") + listOf(c.optString("bg")).filter { it.isNotEmpty() }.map { "env/$it.webp" } + tex.map { "mesh/$it" }
    }

    @Test fun minhasFotos() {
        val src = File(assets, "shaders/image.frag").readText()
        for (f in MyPhotos.EFFECTS.values.flatMap { it.split(" ") }) assertTrue(f, src.contains("FX_${f.uppercase()}"))
        val d = MyPhotos.normalize(MyPhotos.Depth(20, 10, FloatArray(200) { 5f + it }))
        assertEquals(0f, d.v.first(), 1e-6f); assertEquals(1f, d.v.last(), 1e-6f); assertEquals(.5f, d.v[100], .02f)
        val g = MyPhotos.guess()
        assertTrue(g.v[80 * 90 + 45] > g.v[80 * 90 + 2])   // centro mais perto que a borda
        val w = Wall("foto_1", MyPhotos.CAT, "Minha foto 1", listOf("aura_gold"), false, 1f, .5 to .5, dir = "/x/foto_1")
        assertEquals("/x/foto_1/depth.webp", w.depth)
        assertEquals("#define FX_AURA_GOLD\n#define LIGHT vec2(0.5000,0.5000)\n", w.defines)
    }

    @Test fun catalogoCoerente() {
        assertEquals(all.size, all.map { it.id }.toSet().size)
        for (w in all) {
            assertTrue(w.cat, w.cat in Catalog.CATEGORIES)
        }
        for (c in Catalog.CATEGORIES.keys - Catalog.ALL - Catalog.FAV - MyPhotos.CAT) assertTrue("categoria vazia: $c", all.any { it.cat == c })
    }

    /** Cada efeito pedido tem de existir no shader; faísca exige o ponto de origem. */
    @Test fun efeitosExistem() {
        val src = File(assets, "shaders/image.frag").readText()
        for (w in all.filter { !it.scene }) {
            assertTrue("${w.id} sem efeito", w.fx.isNotEmpty())
            for (f in w.fx) assertTrue("${w.id}: $f", Regex("FX_${f.uppercase()}\\b").containsMatchIn(src))
            assertNotNull(w.id, w.light)
            assertEquals(w.id, "sparks" in w.fx, w.spark != null)
        }
        val w = Wall("x", "anime", "X", listOf("rain", "neon"), false, 1f, .5 to .25)
        assertEquals("#define FX_RAIN\n#define FX_NEON\n#define LIGHT vec2(0.5000,0.2500)\n", w.defines)
    }

    /** Lê o cabeçalho WebP: a arte tem de ser mesmo 4320 x 7680. */
    @Test fun artesSao8k() {
        for (w in all.filter { !it.scene }) {
            val b = File(assets, w.image).inputStream().use { it.readNBytes(30) }
            fun u16(i: Int) = (b[i].toInt() and 255) or ((b[i + 1].toInt() and 255) shl 8)
            assertEquals("VP8 ", String(b, 12, 4))
            assertEquals(w.id, 4320 to 7680, (u16(26) and 0x3fff) to (u16(28) and 0x3fff))
        }
    }

    @Test fun filtro() {
        assertEquals(all, Catalog.filter(all, Catalog.ALL, emptySet()))
        assertEquals(listOf(all[1]), Catalog.filter(all, Catalog.FAV, setOf(all[1].id)))
        assertTrue(Catalog.filter(all, "vivo3d", emptySet()).all { it.scene })
    }

    @Test fun trocaAutomatica() {
        val fav = setOf(all[0].id, all[1].id)
        repeat(20) {
            assertNotEquals(all[0].id, Catalog.next(all, all[0].id, emptySet(), Random(it)).id)
            assertEquals(all[1].id, Catalog.next(all, all[0].id, fav, Random(it)).id)
        }
        assertFalse(Prefs.shuffleDue(0, 0, 1_000_000))
        assertTrue(Prefs.shuffleDue(1, 0, 6_000))
        assertFalse(Prefs.shuffleDue(60, 0, 3_599_999))
        assertTrue(Prefs.shuffleDue(60, 0, 3_600_000))
    }

    @Test fun amostragem() {
        assertEquals(2, WallRenderer.sampleFor(1080, 8192))
        assertEquals(2, WallRenderer.sampleFor(1440, 4096))
        assertEquals(4, WallRenderer.sampleFor(720, 4096))
    }
}
