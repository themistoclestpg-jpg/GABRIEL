package com.farol.luz

/** O que interessa de uma notificação para decidir se ela merece luz ou ilha. */
data class NotifFacts(
    val own: Boolean, val ongoing: Boolean, val groupSummary: Boolean, val silent: Boolean,
    val blockedByDnd: Boolean, val category: String?, val hasText: Boolean,
    val onlyAlertOnce: Boolean, val seen: Boolean, val sameText: Boolean,
)

private val SKIP = setOf("transport", "service", "progress", "sys", "call", "navigation", "status")

fun shouldAlert(f: NotifFacts): Boolean =
    !f.own && !f.ongoing && !f.groupSummary && !f.silent && !f.blockedByDnd && f.hasText &&
        f.category !in SKIP && !(f.seen && (f.onlyAlertOnce || f.sameText))

/**
 * Marca do que a notificação diz, para não alertar de novo em atualizações iguais.
 * Em conversas a hora entra na conta: dois "oi" seguidos são duas mensagens. No teste do Farol, toda vez conta.
 */
fun mark(title: String, text: String, category: String?, at: Long, test: Boolean, now: Long): Int =
    listOf(title, text, if (test) now else if (category == "msg") at else 0L).hashCode()

/** Horas em minutos desde a meia-noite; o intervalo pode atravessar a meia-noite. */
fun inQuiet(now: Int, from: Int, to: Int): Boolean =
    if (from <= to) now in from until to else now >= from || now < to

/** Acesa por [on] ms, apagada por [gap] ms. Sem intervalo, fica acesa. */
fun blinkOn(ms: Long, on: Long, gap: Long): Boolean = gap <= 0 || ms % (on + gap) < on

/** Atividade em andamento que ganha a pílula, tirada de uma notificação. */
enum class Live { CALLING, CALL, TIMER, ROUTE, PROGRESS }

data class LiveFacts(
    val category: String?, val callType: Int, val chrono: Boolean, val progress: Int, val progressMax: Int,
    val ongoing: Boolean, val answer: Boolean, val decline: Boolean,
)

fun liveKind(f: LiveFacts): Live? = when {
    f.category == "call" && f.callType == 1 -> Live.CALLING
    f.category == "call" && !f.chrono && f.callType == 0 && f.answer && f.decline -> Live.CALLING
    !f.ongoing -> null
    f.category == "call" -> Live.CALL
    f.category == "navigation" -> Live.ROUTE
    f.progressMax > 0 -> if (f.progress < f.progressMax) Live.PROGRESS else null
    f.chrono -> Live.TIMER
    else -> null
}

fun clock(ms: Long): String {
    val s = maxOf(ms, 0) / 1000
    return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60) else "%d:%02d".format(s / 60, s % 60)
}

/** Botões do painel na ordem salva; nulo = todos na ordem padrão. */
fun panelOrder(saved: String?, all: List<String>): List<String> = saved?.split(',')?.filter { it in all } ?: all

/** Cor mais marcante de um ícone, clareada para brilhar no preto. Nulo se o ícone não tem cor. */
fun vivid(px: IntArray): Int? {
    val weight = FloatArray(24); val hues = FloatArray(24); val sats = FloatArray(24)
    var seen = 0
    for (p in px) {
        if ((p ushr 24) < 128) continue
        seen++
        val (h, s, v) = hsv(p)
        if (s < .25f || v < .2f) continue
        val w = s * v; val b = (h / 15f).toInt().coerceAtMost(23)
        weight[b] += w; hues[b] += h * w; sats[b] += s * w
    }
    val b = weight.indices.maxByOrNull { weight[it] } ?: return null
    if (seen == 0 || weight[b] < seen * .02f) return null
    return fromHsv(hues[b] / weight[b], (sats[b] / weight[b]).coerceIn(.65f, 1f), 1f)
}

fun hsv(c: Int): Triple<Float, Float, Float> {
    val r = (c shr 16 and 255) / 255f; val g = (c shr 8 and 255) / 255f; val b = (c and 255) / 255f
    val max = maxOf(r, g, b); val d = max - minOf(r, g, b)
    val h = when {
        d == 0f -> 0f
        max == r -> 60f * (((g - b) / d + 6f) % 6f)
        max == g -> 60f * ((b - r) / d + 2f)
        else -> 60f * ((r - g) / d + 4f)
    }
    return Triple(h % 360f, if (max == 0f) 0f else d / max, max)
}

fun fromHsv(h: Float, s: Float, v: Float): Int {
    fun ch(n: Float): Int {
        val k = (n + ((h % 360f + 360f) % 360f) / 60f) % 6f
        return ((v - v * s * maxOf(0f, minOf(k, 4f - k, 1f))) * 255f + .5f).toInt()
    }
    return 255 shl 24 or (ch(5f) shl 16) or (ch(3f) shl 8) or ch(1f)
}

/** Quanto falta para uma data fixada, curto o bastante para a pílula. */
fun remaining(ms: Long): String = when {
    ms < 0 -> "Hoje!"
    ms >= 86_400_000 -> "${ms / 86_400_000} d"
    ms >= 3_600_000 -> "${ms / 3_600_000} h"
    else -> clock(ms)
}
