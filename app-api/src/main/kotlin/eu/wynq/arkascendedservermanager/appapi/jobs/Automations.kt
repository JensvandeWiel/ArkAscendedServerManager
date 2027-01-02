package eu.wynq.arkascendedservermanager.appapi.jobs

import eu.wynq.arkascendedservermanager.appapi.PowerState
import eu.wynq.arkascendedservermanager.appapi.model.Server
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

const val DEFAULT_BACKUPS_KEPT = 5

/** What makes an automation run. */
@Serializable
sealed interface Trigger {
    @Serializable
    @SerialName("every")
    data class Every(
        val minutes: Int,
    ) : Trigger

    /** Once a day at this local time. */
    @Serializable
    @SerialName("daily")
    data class Daily(
        val hour: Int,
        val minute: Int,
    ) : Trigger

    /** When a server of the scope gets into one of the [states]; the steps are then run on that server alone. */
    @Serializable
    @SerialName("state")
    data class ServerState(
        val states: Set<PowerState>,
    ) : Trigger
}

/** A Discord message. `{server}` and `{state}` in [message] stand for what set the automation off. */
@Serializable
data class Notification(
    val webhookUrl: String,
    val message: String,
)

/** Something the manager does by itself, while it is open. */
@Serializable
data class Automation(
    val id: String,
    val name: String,
    val scope: Scope,
    val trigger: Trigger,
    val steps: List<Step> = emptyList(),
    val notification: Notification? = null,
    val enabled: Boolean = true,
    val lastRunMillis: Long = 0,
)

/** How many backups of [server] are kept, by what the automations that reach it ask for. */
fun List<Automation>.backupsKept(server: Server): Int =
    filter { it.scope.includes(server) }
        .flatMap { it.steps }
        .filterIsInstance<Step.Backup>()
        .maxOfOrNull { it.kept }
        ?: DEFAULT_BACKUPS_KEPT

interface Automations {
    val all: StateFlow<List<Automation>>

    /** A new automation first runs after its first interval or time of day. */
    fun save(automation: Automation)

    fun delete(id: String)

    fun shutdown()
}

/** Removes what belonged to a server or cluster that is gone. */
fun Automations.deleteFor(scope: Scope) {
    all.value.forEach { automation ->
        val group = automation.scope as? Scope.Group
        if (automation.scope == scope) {
            delete(automation.id)
        } else if (scope is Scope.Server && group != null && scope.id in group.servers) {
            val rest = group.servers - scope.id
            if (rest.isEmpty()) delete(automation.id) else save(automation.copy(scope = Scope.Group(rest)))
        }
    }
}

/** A backup made by hand counts for the schedules that only back up. */
fun Automations.markBackedUp(
    scope: Scope,
    atMillis: Long,
) {
    all.value
        .filter { automation -> automation.scope == scope && automation.steps.all { it is Step.Backup } }
        .filter { it.steps.isNotEmpty() }
        .forEach { save(it.copy(lastRunMillis = atMillis)) }
}

/** Gives the server [to] the automations the server [from] has of its own. */
@OptIn(ExperimentalUuidApi::class)
fun Automations.copyServer(
    from: String,
    to: String,
) {
    all.value.filter { it.scope == Scope.Server(from) }.forEach {
        save(it.copy(id = Uuid.random().toString(), scope = Scope.Server(to), lastRunMillis = 0))
    }
}
