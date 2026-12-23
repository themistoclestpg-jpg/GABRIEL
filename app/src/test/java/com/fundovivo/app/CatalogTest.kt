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
            val need = if (w.scene) listOf(w.shader, w.thumb) else listOf(w.image, w.depth, w.thumb)
            for (f in need) assertTrue("falta $f", File(assets, f).length() > 0)
        }
    }

    @Test fun catalogoCoerente() {
        assertEquals(all.size, all.map { it.id }.toSet().size)
        for (w in all) {
            assertTrue(w.cat, w.cat in Catalog.CATEGORIES)
            assertTrue(w.fx, w.fx in Catalog.FX)
        }
        for (c in Catalog.CATEGORIES.keys - Catalog.ALL - Catalog.FAV) assertTrue("categoria vazia: $c", all.any { it.cat == c })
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
