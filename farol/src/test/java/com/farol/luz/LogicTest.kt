package com.farol.luz

import org.junit.Assert.*
import org.junit.Test

class LogicTest {
    private val ok = NotifFacts(own = false, ongoing = false, groupSummary = false, silent = false,
        blockedByDnd = false, category = "msg", hasText = true, onlyAlertOnce = false, seen = false, sameText = false)

    @Test fun alertsOnlyForNewAudibleNotifications() {
        assertTrue(shouldAlert(ok))
        assertTrue(shouldAlert(ok.copy(seen = true)))
        assertFalse(shouldAlert(ok.copy(seen = true, onlyAlertOnce = true)))
        assertTrue(shouldAlert(ok.copy(onlyAlertOnce = true)))
        assertFalse(shouldAlert(ok.copy(seen = true, sameText = true)))
        assertFalse(shouldAlert(ok.copy(own = true)))
        assertFalse(shouldAlert(ok.copy(ongoing = true)))
        assertFalse(shouldAlert(ok.copy(groupSummary = true)))
        assertFalse(shouldAlert(ok.copy(silent = true)))
        assertFalse(shouldAlert(ok.copy(blockedByDnd = true)))
        assertFalse(shouldAlert(ok.copy(hasText = false)))
        assertFalse(shouldAlert(ok.copy(category = "transport")))
        assertFalse(shouldAlert(ok.copy(category = "call")))
    }

    @Test fun quietHoursCrossMidnight() {
        assertTrue(inQuiet(1, 23 * 60, 7 * 60))
        assertTrue(inQuiet(23 * 60, 23 * 60, 7 * 60))
        assertFalse(inQuiet(7 * 60, 23 * 60, 7 * 60))
        assertTrue(inQuiet(13 * 60, 12 * 60, 14 * 60))
        assertFalse(inQuiet(15 * 60, 12 * 60, 14 * 60))
        assertFalse(inQuiet(600, 600, 600))
    }

    @Test fun blink() {
        assertTrue(blinkOn(999_999, blink = false))
        assertTrue(blinkOn(0, blink = true))
        assertFalse(blinkOn(BLINK_ON_MS, blink = true))
        assertTrue(blinkOn(BLINK_CYCLE_MS, blink = true))
    }

    @Test fun vividPicksTheColourfulPart() {
        val px = IntArray(100) { if (it < 70) 0xFFFFFFFF.toInt() else 0xFF1FA855.toInt() }
        val c = vivid(px)!!
        assertTrue((c shr 8 and 255) > (c shr 16 and 255)); assertTrue((c shr 8 and 255) > (c and 255))
        assertNull(vivid(IntArray(50) { 0xFF808080.toInt() }))
        assertNull(vivid(IntArray(50)))
    }

    @Test fun holeSitsOnTheCameraEvenWhenCutoutStartsAtTheTop() {
        assertEquals(Hole(720f, 80f, 60f, 60f), holeFrom(690f, 0f, 750f, 110f))
        assertEquals(Hole(720f, 78f, 60f, 60f), holeFrom(690f, 48f, 750f, 108f))
        assertEquals(Hole(720f, 60f, 300f, 80f), holeFrom(570f, 20f, 870f, 100f))
    }

    private fun off() = LightState().apply { screenOff() }

    @Test fun lightsOnlyWhenScreenIsOff() {
        val s = LightState(); s.posted("a", 1)
        assertEquals(Act.NONE, s.decide())
        assertEquals(Act.SHOW, s.screenOff())
        assertEquals(Act.NONE, s.screenOn())
        assertTrue(s.showing)
    }

    @Test fun dismissedStaysOffUntilANewNotification() {
        val s = off(); s.posted("a", 1); assertEquals(Act.SHOW, s.decide())
        assertEquals(Act.CLOSE, s.dismissed())
        assertEquals(Act.NONE, s.screenOff())
        s.posted("b", 2); assertEquals(Act.SHOW, s.decide())
        s.screenOn()
        assertEquals(Act.CLOSE, s.screenOff()) // botão liga/desliga
        assertEquals(Act.NONE, s.screenOff())
    }

    @Test fun pocketBlocksAndReleases() {
        val s = off(); s.near = true; s.posted("a", 1)
        assertEquals(Act.NONE, s.decide())
        s.near = false; assertEquals(Act.SHOW, s.decide()); s.screenOn()
        s.near = true; assertEquals(Act.OFF, s.decide())
        assertEquals(Act.NONE, s.screenOff())
        s.near = false; assertEquals(Act.SHOW, s.decide())
    }

    @Test fun endsWhenReadElsewhereOrTimedOut() {
        val s = off(); s.posted("a", 1); s.posted("b", 2); s.decide(); s.screenOn()
        s.removed("a"); assertEquals(Act.NONE, s.decide())
        s.removed("b"); assertEquals(Act.OFF, s.decide())
        assertEquals(Act.NONE, s.screenOff())
        s.posted("c", 3); s.decide(); s.screenOn()
        assertEquals(Act.OFF, s.timeout()); assertEquals(Act.NONE, s.screenOff())
    }

    @Test fun unlockClearsEverything() {
        val s = off(); s.posted("a", 1); s.decide(); s.screenOn()
        assertEquals(Act.CLOSE, s.unlocked())
        assertEquals(Act.NONE, s.screenOff())
    }
}
