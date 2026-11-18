package com.psi.stairsteps.core.agents

import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

/**
 * Contenedor de agentes (equivalente ligero a un `AgentContainer` de JADE).
 *
 * - Cada agente se ejecuta en su propia coroutine.
 * - Los mensajes se entregan en el buzón ([kotlinx.coroutines.channels.Channel]) de cada receptor.
 * - Incluye unas "páginas amarillas" mínimas (como el DF de JADE).
 * - [traffic] emite todos los mensajes, como el *Sniffer* de JADE (útil para depurar).
 */
class AgentPlatform(parentScope: CoroutineScope) {

    private val job = SupervisorJob(parentScope.coroutineContext[Job])
    private val scope = CoroutineScope(parentScope.coroutineContext + job)

    private val agents = ConcurrentHashMap<AID, Agent>()
    private val yellowPages = ConcurrentHashMap<String, MutableSet<AID>>()

    private val _traffic = MutableSharedFlow<AclMessage>(
        extraBufferCapacity = 256,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val traffic: SharedFlow<AclMessage> = _traffic.asSharedFlow()

    /** Registra el agente y le asigna su [AID]. No lo arranca. */
    fun register(agent: Agent): AID {
        val aid = AID(agent.name)
        check(agents.putIfAbsent(aid, agent) == null) { "Ya existe un agente llamado ${agent.name}" }
        agent.attach(this, aid)
        return aid
    }

    /** Arranca el ciclo de vida del agente: `setup()` → `run()` → `takeDown()`. */
    fun start(agent: Agent): Job = scope.launch(CoroutineName(agent.name)) {
        try {
            agent.setup()
            agent.run()
        } finally {
            agent.takeDown()
            deregisterAll(agent.aid)
        }
    }

    /** Entrega un mensaje a todos sus receptores. */
    fun deliver(msg: AclMessage) {
        _traffic.tryEmit(msg)
        for (receiver in msg.receivers) {
            agents[receiver]?.mailbox?.trySend(msg)
        }
    }

    // ---- Páginas amarillas (DF) ----

    fun registerService(service: String, aid: AID) {
        yellowPages.getOrPut(service) { ConcurrentHashMap.newKeySet() }.add(aid)
    }

    fun search(service: String): Set<AID> = yellowPages[service]?.toSet().orEmpty()

    private fun deregisterAll(aid: AID) {
        yellowPages.values.forEach { it.remove(aid) }
    }

    /** Detiene todos los agentes de la plataforma. */
    fun shutdown() {
        job.cancel()
    }
}
