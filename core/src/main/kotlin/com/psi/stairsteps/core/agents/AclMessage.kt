package com.psi.stairsteps.core.agents

/** Identificador de agente (equivalente a `AID` de JADE). */
data class AID(val name: String) {
    override fun toString(): String = name
}

/** Subconjunto de los performativos FIPA-ACL que usa JADE. */
enum class Performative {
    CFP, PROPOSE, ACCEPT_PROPOSAL, REJECT_PROPOSAL,
    REQUEST, AGREE, REFUSE, INFORM, FAILURE, NOT_UNDERSTOOD,
}

/**
 * Mensaje entre agentes, inspirado en `ACLMessage` de JADE.
 *
 * `content` es cualquier objeto Kotlin (no hace falta serializar a String porque
 * todos los agentes viven en el mismo proceso). Los contenidos del protocolo del
 * juego están en [GameProtocol].
 */
data class AclMessage(
    val performative: Performative,
    val sender: AID,
    val receivers: List<AID>,
    val content: Any? = null,
    val protocol: String? = null,
    val conversationId: String? = null,
    val inReplyTo: String? = null,
    val replyWith: String? = null,
) {
    /** Crea una respuesta dirigida al emisor, conservando protocolo y conversación. */
    fun createReply(from: AID, performative: Performative, content: Any? = null): AclMessage =
        AclMessage(
            performative = performative,
            sender = from,
            receivers = listOf(sender),
            content = content,
            protocol = protocol,
            conversationId = conversationId,
            inReplyTo = replyWith,
        )
}

/** Filtro de mensajes (equivalente a `MessageTemplate` de JADE). */
fun interface MessageTemplate {
    fun matches(msg: AclMessage): Boolean

    infix fun and(other: MessageTemplate) = MessageTemplate { matches(it) && other.matches(it) }

    companion object {
        val ANY = MessageTemplate { true }
        fun performative(p: Performative) = MessageTemplate { it.performative == p }
        fun conversation(id: String) = MessageTemplate { it.conversationId == id }
        fun protocol(p: String) = MessageTemplate { it.protocol == p }
        fun sender(aid: AID) = MessageTemplate { it.sender == aid }
    }
}
