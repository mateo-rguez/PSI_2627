package com.psi.stairsteps.core.agents

import kotlinx.coroutines.channels.Channel

/**
 * Agente base, inspirado en `jade.core.Agent`.
 *
 * Ciclo de vida: [setup] → [run] → [takeDown]. En lugar de *behaviours* de JADE,
 * el comportamiento es una función `suspend` ([run]) que puede bloquearse en
 * [receive] sin bloquear hilos.
 */
abstract class Agent(val name: String) {

    lateinit var aid: AID
        private set
    protected lateinit var platform: AgentPlatform
        private set

    internal val mailbox = Channel<AclMessage>(Channel.UNLIMITED)

    /** Mensajes recibidos que no encajaban con la plantilla pedida en [receive]. */
    private val deferred = ArrayDeque<AclMessage>()

    internal fun attach(platform: AgentPlatform, aid: AID) {
        this.platform = platform
        this.aid = aid
    }

    /** Inicialización (registrar servicios, etc.). */
    open suspend fun setup() {}

    /** Comportamiento principal del agente. */
    abstract suspend fun run()

    /** Limpieza al terminar (se llama siempre, también si se cancela). */
    open fun takeDown() {}

    protected fun send(msg: AclMessage) = platform.deliver(msg)

    /**
     * Espera el siguiente mensaje que cumpla [template]. Los que no cumplan se guardan
     * y se devolverán en llamadas posteriores (como `receive(MessageTemplate)` de JADE).
     */
    protected suspend fun receive(template: MessageTemplate = MessageTemplate.ANY): AclMessage {
        val it = deferred.iterator()
        while (it.hasNext()) {
            val msg = it.next()
            if (template.matches(msg)) {
                it.remove()
                return msg
            }
        }
        while (true) {
            val msg = mailbox.receive()
            if (template.matches(msg)) return msg
            deferred.addLast(msg)
        }
    }

    override fun toString(): String = name
}
