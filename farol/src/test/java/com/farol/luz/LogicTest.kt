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

    @Test fun recognisesLiveActivities() {
        val f = LiveFacts(category = null, callType = 0, chrono = false, progress = 0, progressMax = 0, ongoing = true, answer = false, decline = false)
        assertNull(liveKind(f))
        assertEquals(Live.CALLING, liveKind(f.copy(category = "call", callType = 1, answer = true, decline = true)))
        assertEquals(Live.CALLING, liveKind(f.copy(category = "call", answer = true, decline = true)))
        assertEquals(Live.CALL, liveKind(f.copy(category = "call", chrono = true, decline = true)))
        assertNull(liveKind(f.copy(category = "missed_call", ongoing = false)))
        assertNull(liveKind(f.copy(category = "call", ongoing = false)))
        assertEquals(Live.ROUTE, liveKind(f.copy(category = "navigation")))
        assertEquals(Live.PROGRESS, liveKind(f.copy(progress = 0, progressMax = 100)))
        assertNull(liveKind(f.copy(progress = 100, progressMax = 100)))
        assertEquals(Live.TIMER, liveKind(f.copy(chrono = true)))
        assertNull(liveKind(f.copy(chrono = true, ongoing = false)))
    }

    @Test fun clock() {
        assertEquals("0:05", clock(5_900)); assertEquals("24:29", clock(1_469_000))
        assertEquals("1:00:01", clock(3_601_000)); assertEquals("0:00", clock(-50))
    }

    @Test fun panelOrderSurvivesUnknownAndMissingEntries() {
        val all = listOf("a", "b", "c")
        assertEquals(listOf("a", "b", "c"), panelOrder(null, all))
        assertEquals(listOf("c", "a"), panelOrder("c,x,a", all))
        assertEquals(emptyList<String>(), panelOrder("", all))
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
        assertTrue(blinkOn(0, 4_000, 8_000))
        assertFalse(blinkOn(4_000, 4_000, 8_000))
        assertTrue(blinkOn(12_000, 4_000, 8_000))
        assertTrue(blinkOn(999_999, 4_000, 0)) // sem intervalo: fica acesa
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

    @Test fun reminderRelightsOnlyWhatTimedOut() {
        val s = off(); s.posted("a", 1); s.decide(); s.screenOn(); s.timeout(); s.screenOff()
        assertEquals(Act.SHOW, s.remind()); s.screenOn()
        s.dismissed(); s.screenOff()
        assertEquals(Act.NONE, s.remind()) // a pessoa apagou: sem lembrete
        s.posted("b", 2); s.decide(); s.screenOn(); s.timeout(); s.unlocked(); s.screenOff()
        assertEquals(Act.NONE, s.remind())
    }

    @Test fun motionCurvesStartAtZeroAndEndAtOne() {
        assertEquals(0f, spring(0f, 1.6f, 6f), .001f); assertEquals(1f, spring(1f, 1.6f, 6f), 0f); assertEquals(1f, spring(.999f, 1.6f, 6f), .02f)
        assertTrue((0..100).any { spring(it / 100f, 1.6f, 6f) > 1.02f })
        assertEquals(0f, bounce(0f), 0f); assertEquals(1f, bounce(1f), 0f)
        for (i in 1..1000) assertTrue(kotlin.math.abs(bounce(i / 1000f) - bounce((i - 1) / 1000f)) < .01f) // sem salto
    }

    @Test fun everyMotionHasAGroupAndKeepsItsPlace() {
        for (m in MOTIONS) assertTrue(m.name, m.group in 2 until MOTION_GROUPS.size && m.ms in 300..1600)
        assertEquals(MOTIONS.size, MOTIONS.map { it.name }.toSet().size)
        // A escolha é guardada pela posição: as antigas não podem mudar de lugar.
        assertEquals("Mosaico", MOTIONS[13].name); assertEquals(3, MOTIONS.indexOfFirst { it.name == "Gota" })
        assertEquals(0f, breath(0f), 0f); assertEquals(1f, breath(1f), .001f)
        for (i in 1..1000) assertTrue(kotlin.math.abs(breath(i / 1000f) - breath((i - 1) / 1000f)) < .01f)
    }

    @Test fun animationPartsStayInsideTheirWindow() {
        assertEquals(0f, ease(.2f, .4f, .7f), 0f); assertEquals(1f, ease(.9f, .4f, .7f), 0f)
        assertTrue(ease(.5f, .4f, .7f) in .01f..(.99f)); assertTrue(ease(.6f, .4f, .7f) > ease(.5f, .4f, .7f))
    }

    @Test fun everyUnlockModelPointsToThingsThatExist() {
        for (m in UNLOCK_MODELS) { val u = m.spec; assertTrue(m.name, u.kind in 1 until UNLOCKS.size && u.form in UNLOCK_FORMS.indices && u.back in 0..THEMES.size && (m.theme == null || u.back > 0)) }
        assertEquals(UNLOCK_MODELS.size, UNLOCK_MODELS.map { it.name }.toSet().size); assertEquals(UNLOCK_MODELS.size, UNLOCK_MODELS.map { it.spec }.toSet().size)
    }

    @Test fun repeatedTestsAndMessagesAlertAgain() {
        fun m(cat: String?, at: Long, test: Boolean = false, now: Long = 0) = mark("Ana", "Oi", cat, at, test, now)
        assertEquals(m(null, 1), m(null, 2)) // atualização igual de um app comum: não repete
        assertEquals(m("msg", 1), m("msg", 1)); assertNotEquals(m("msg", 1), m("msg", 2)) // dois "oi" são duas mensagens
        assertNotEquals(m(null, 1, true, 10), m(null, 1, true, 11)) // o teste funciona quantas vezes a pessoa tocar
    }

    @Test fun noticeSizesFitTheSliders() {
        for ((n, s) in NOTICE_SIZES) assertTrue(n, s.w in 60..100 && s.h in 0..80 && s.zoom in 75..140 && s.lines in 1..6)
        assertEquals(NOTICE_SIZES.size, NOTICE_SIZES.map { it.second }.toSet().size); assertTrue(NOTICE_SIZES.any { it.second == NoticeSize() })
    }

    @Test fun everyReplyModelPointsToThingsThatExist() {
        for (m in REPLY_MODELS) { val s = m.spec; assertTrue(m.name, s.form in REPLY_FORMS.indices && s.write in REPLY_WRITES.indices && s.fill in REPLY_FILLS.indices && s.color in REPLY_COLORS.indices && s.h in 34..64 && s.w in 40..100 && s.round in 0..32) }
        assertEquals(REPLY_MODELS.size, REPLY_MODELS.map { it.name }.toSet().size); assertEquals(REPLY_MODELS.size, REPLY_MODELS.map { it.spec }.toSet().size)
        assertEquals(REPLY_FORMS.size, REPLY_MODELS.map { it.spec.form }.toSet().size)
    }

    @Test fun everyModelPointsToThingsThatExist() {
        for (m in MODELS) { assertTrue(m.name, m.theme >= 0 && m.motion >= 0 && m.layout in LAYOUTS.indices && m.shape in SHAPES.indices && m.group in 1 until MODEL_GROUPS.size) }
        assertEquals(MODELS.size, MODELS.map { it.name }.toSet().size); assertEquals(THEMES.size, THEMES.toSet().size)
    }

    @Test fun countdownText() {
        val day = 86_400_000L
        assertEquals("12 d", remaining(12 * day + 5)); assertEquals("5 h", remaining(5 * 3_600_000L + 1))
        assertEquals("0:59", remaining(59_000)); assertEquals("Hoje!", remaining(-1))
    }

    @Test fun unlockClearsEverything() {
        val s = off(); s.posted("a", 1); s.decide(); s.screenOn()
        assertEquals(Act.CLOSE, s.unlocked())
        assertEquals(Act.NONE, s.screenOff())
    }
}
