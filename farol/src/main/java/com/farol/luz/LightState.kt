package com.farol.luz

/** SHOW acende; OFF encerra e apaga a tela; CLOSE só fecha a tela preta. */
enum class Act { NONE, SHOW, OFF, CLOSE }

/** Decide quando a luz acende e apaga. Sem Android aqui, para poder testar. */
class LightState {
    val pending = LinkedHashMap<String, Int>()
    var showing = false; private set
    var near = false
    private var screenOn = true
    private var armed = false
    var expired = false; private set

    val waiting get() = armed && pending.isNotEmpty()

    fun posted(key: String, color: Int) { pending.remove(key); pending[key] = color; armed = true }
    fun removed(key: String) { pending.remove(key) }

    fun decide(): Act = when {
        showing && (!waiting || near) -> { showing = false; Act.OFF }
        !showing && waiting && !near && !screenOn -> { showing = true; Act.SHOW }
        else -> Act.NONE
    }

    fun screenOn(): Act { screenOn = true; return Act.NONE }

    fun screenOff(): Act {
        screenOn = false
        // Tela apagou com a luz acesa: a pessoa apertou o botão. Só volta com aviso novo.
        return if (showing) dismissed() else decide()
    }

    fun dismissed(): Act { armed = false; expired = false; return if (showing) { showing = false; Act.CLOSE } else Act.NONE }
    fun timeout(): Act { armed = false; expired = pending.isNotEmpty(); return decide() }
    /** Lembrete: acende de novo o que apagou sozinho e continua sem ler. */
    fun remind(): Act { if (expired && pending.isNotEmpty()) armed = true; expired = false; return decide() }
    fun unlocked(): Act { pending.clear(); return dismissed() }
    /** A tela preta não abriu: volta ao estado anterior para o próximo aviso tentar de novo. */
    fun failed() { showing = false }
}
