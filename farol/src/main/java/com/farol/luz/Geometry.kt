package com.farol.luz

/** Furo da câmera em pixels da tela: centro e tamanho. */
data class Hole(val cx: Float, val cy: Float, val w: Float, val h: Float) {
    val left get() = cx - w / 2; val right get() = cx + w / 2
    val top get() = cy - h / 2; val bottom get() = cy + h / 2
}

/**
 * Muitos aparelhos informam o recorte desde o topo da tela (y = 0), mais alto que o furo.
 * Nesse caso o furo é o círculo encostado embaixo. Recorte bem mais largo que alto é uma pílula.
 */
fun holeFrom(l: Float, t: Float, r: Float, b: Float): Hole {
    val w = r - l; val h = b - t
    return when {
        h > w -> Hole((l + r) / 2, b - w / 2, w, w)
        w > h * 1.6f -> Hole((l + r) / 2, (t + b) / 2, w, h)
        else -> Hole((l + r) / 2, (t + b) / 2, h, h)
    }
}
