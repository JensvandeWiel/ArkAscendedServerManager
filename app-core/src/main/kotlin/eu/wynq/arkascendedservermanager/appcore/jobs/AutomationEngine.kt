@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appcore.jobs

import eu.wynq.arkascendedservermanager.appapi.PowerState
import eu.wynq.arkascendedservermanager.appapi.jobs.Automation
import eu.wynq.arkascendedservermanager.appapi.jobs.Automations
import eu.wynq.arkascendedservermanager.appapi.jobs.Jobs
import eu.wynq.arkascendedservermanager.appapi.jobs.Scope
import eu.wynq.arkascendedservermanager.appapi.jobs.Step
import eu.wynq.arkascendedservermanager.appapi.jobs.Trigger
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.core.db.repositories.AutomationStore
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.time.Instant
import java.time.ZoneId
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

// How long what a state change asks for waits for the server's job before it is dropped.
private val BUSY_LIMIT = 1.minutes
private val BUSY_RETRY = 200.milliseconds

data class AutomationTiming(
    val tick: Duration = 30.seconds,
    // Asked every time, as the system's time zone can change while the manager is open.
    val zone: () -> ZoneId = ZoneId::systemDefault,
    val clock: () -> Long = System::currentTimeMillis,
    /** How long after a failed start a crashed server is tried again. */
    val retry: Duration = 1.minutes,
)

/** Runs the automations: on the clock, and when a server changes state. */
class AutomationEngine(
    private val appScope: CoroutineScope,
    private val store: AutomationStore,
    private val jobs: Jobs,
    private val servers: StateFlow<Map<Uuid, Server>>,
    private val powerState: (Server) -> StateFlow<PowerState>,
    private val notify: suspend (url: String, message: String, state: PowerState?) -> Unit,
    private val timing: AutomationTiming = AutomationTiming(),
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) : Automations {
    private val logger = KotlinLogging.logger {}
    private val state =
        MutableStateFlow(
            store
                .all()
                .onFailure { logger.error(it) { "Could not read the automations" } }
                .getOrDefault(emptyList()),
        )
    override val all: StateFlow<List<Automation>> = state.asStateFlow()
    private val watchers = ConcurrentHashMap<Uuid, Job>()
    private val retries = ConcurrentHashMap<Uuid, Job>()

    private val clockJob =
        appScope.launch(dispatcher) {
            while (isActive) {
                delay(timing.tick)
                runDue()
            }
        }
    private val serverJob = appScope.launch(dispatcher) { servers.collect(::watch) }

    override fun save(automation: Automation) {
        val known = state.value.any { it.id == automation.id }
        store(if (known) automation else automation.copy(lastRunMillis = timing.clock()))
    }

    override fun delete(id: String) {
        store
            .delete(id)
            .onSuccess { state.update { all -> all.filterNot { it.id == id } } }
            .onFailure { logger.error(it) { "Could not delete automation $id" } }
    }

    private fun store(automation: Automation) {
        store
            .put(automation)
            .onSuccess { state.update { all -> all.filterNot { it.id == automation.id } + automation } }
            .onFailure { logger.error(it) { "Could not save automation ${automation.name}" } }
    }

    override fun shutdown() {
        clockJob.cancel()
        serverJob.cancel()
        watchers.values.forEach { it.cancel() }
        retries.values.forEach { it.cancel() }
    }

    // Asking for the state again makes the power coordinator follow the server as it is configured now.
    private fun watch(current: Map<Uuid, Server>) {
        watchers.keys.filter { it !in current }.forEach { watchers.remove(it)?.cancel() }
        current.values.forEach { server ->
            val states = powerState(server)
            watchers.computeIfAbsent(server.id) {
                appScope.launch(dispatcher) {
                    var before = states.value
                    states.collect { now ->
                        // The first state found says nothing about what happened.
                        if (before != PowerState.Unknown && before != now) changed(server.id, now)
                        before = now
                    }
                }
            }
        }
    }

    private fun changed(
        serverId: Uuid,
        now: PowerState,
    ) {
        val server = servers.value[serverId] ?: return
        val matching =
            state.value.filter { automation ->
                val trigger = automation.trigger
                automation.enabled &&
                    trigger is Trigger.ServerState &&
                    now in trigger.states &&
                    automation.scope.contains(server)
            }
        matching.forEach { send(it, server.profileName, now) }
        val steps = matching.flatMap { it.steps }
        if (steps.isNotEmpty()) appScope.launch(dispatcher) { runOn(server, steps, now) }
    }

    private suspend fun runOn(
        server: Server,
        steps: List<Step>,
        cause: PowerState,
    ) {
        val scope = Scope.Server(server.id.toString())
        val finished = { ok: Boolean -> if (!ok && cause == PowerState.Crashed) retry(server, steps) }
        val started =
            withTimeoutOrNull(BUSY_LIMIT) {
                while (!jobs.run(scope, steps, quiet = true, finished = finished)) delay(BUSY_RETRY)
                true
            }
        if (started == null) logger.warn { "${server.profileName} was busy, dropped $steps" }
    }

    // A start that fails leaves the server crashed, which is no new state to react to.
    private fun retry(
        server: Server,
        steps: List<Step>,
    ) {
        val next =
            appScope.launch(dispatcher) {
                delay(timing.retry)
                if (powerState(server).value == PowerState.Crashed) runOn(server, steps, PowerState.Crashed)
            }
        retries.put(server.id, next)?.cancel()
    }

    internal fun runDue() {
        val now = timing.clock()
        state.value
            .filter { it.enabled && isDue(it, now, timing.zone) }
            .groupBy { it.scope }
            .forEach { (scope, due) -> run(scope, due, now) }
    }

    // What is due together for a scope is one job, as a scope does one thing at a time.
    private fun run(
        scope: Scope,
        due: List<Automation>,
        now: Long,
    ) {
        val steps = due.flatMap { it.steps }
        val quiet = steps.all { it is Step.SaveWorld || it is Step.Broadcast }
        // What could not start, because the scope is busy, is still due at the next tick.
        if (steps.isNotEmpty() && !jobs.run(scope, steps, quiet)) return
        due.forEach {
            send(it, it.name, null)
            store(it.copy(lastRunMillis = now))
        }
    }

    private fun send(
        automation: Automation,
        about: String,
        now: PowerState?,
    ) {
        val notification = automation.notification ?: return
        val message =
            notification.message
                .replace("{automation}", automation.name)
                .replace("{server}", about)
                .replace("{state}", now?.name.orEmpty())
        appScope.launch(dispatcher) { notify(notification.webhookUrl, message, now) }
    }
}

private fun isDue(
    automation: Automation,
    now: Long,
    zone: () -> ZoneId,
): Boolean =
    when (val trigger = automation.trigger) {
        is Trigger.Every -> {
            val since = now - automation.lastRunMillis
            // A last run in the future means the clock was set back.
            trigger.minutes > 0 && (since < 0 || since >= trigger.minutes.minutes.inWholeMilliseconds)
        }
        is Trigger.Daily -> {
            val today = Instant.ofEpochMilli(now).atZone(zone())
            val time =
                today
                    .withHour(trigger.hour)
                    .withMinute(trigger.minute)
                    .withSecond(0)
                    .withNano(0)
            val at = time.toInstant().toEpochMilli()
            now >= at && (automation.lastRunMillis < at || automation.lastRunMillis > now)
        }
        is Trigger.ServerState -> false
    }

private fun Scope.contains(server: Server) =
    when (this) {
        Scope.Manager -> true
        is Scope.Cluster -> server.cluster?.id?.toString() == id
        is Scope.Server -> server.id.toString() == id
    }
