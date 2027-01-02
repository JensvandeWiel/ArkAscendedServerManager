package eu.wynq.arkascendedservermanager.appapi.jobs

import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** What something is done to: everything, one cluster, or one server. */
@Serializable
sealed interface Scope {
    /** Names the scope in storage and in file paths. */
    val id: String

    @Serializable
    @SerialName("manager")
    data object Manager : Scope {
        override val id: String get() = "manager"
    }

    @Serializable
    @SerialName("cluster")
    data class Cluster(
        override val id: String,
    ) : Scope

    @Serializable
    @SerialName("server")
    data class Server(
        override val id: String,
    ) : Scope

    /** Servers picked by hand, by their ids. */
    @Serializable
    @SerialName("group")
    data class Group(
        val servers: Set<String>,
    ) : Scope {
        override val id: String get() =
            "group-" +
                servers
                    .sorted()
                    .hashCode()
                    .toUInt()
                    .toString(HEX)
    }
}

private const val HEX = 16

/** One thing done to the servers of a scope. Data, so that it can be stored. */
@Serializable
sealed interface Step {
    /** Starts the servers that are down. */
    @Serializable
    @SerialName("start")
    data object Start : Step

    /** Saves and stops the running servers, after warning their players. */
    @Serializable
    @SerialName("stop")
    data class Stop(
        val warningMinutes: Int = 0,
    ) : Step

    /**
     * Restarts the running servers one after the other, updating each first when [update]; servers that are down are
     * then updated too, and stay down.
     */
    @Serializable
    @SerialName("restart")
    data class Restart(
        val warningMinutes: Int = 0,
        val update: Boolean = false,
    ) : Step

    @Serializable
    @SerialName("save")
    data object SaveWorld : Step

    @Serializable
    @SerialName("backup")
    data class Backup(
        val kept: Int = 5,
    ) : Step

    /** Puts the world of a backup back. Only for one server, which has to be stopped. */
    @Serializable
    @SerialName("restore")
    data class Restore(
        val backup: String,
    ) : Step

    @Serializable
    @SerialName("wait")
    data class Wait(
        val seconds: Int,
    ) : Step

    @Serializable
    @SerialName("broadcast")
    data class Broadcast(
        val message: String,
    ) : Step
}

enum class JobPhase {
    WARNING,
    STOPPING,
    UPDATING,
    STARTING,
    BACKING_UP,
    RESTORING,
    DONE,
    CANCELLED,
    FAILED,
}

/** Where a job is. [detail] says what went wrong, or names what was written. */
data class JobProgress(
    val phase: JobPhase,
    val server: String = "",
    val minutes: Int = 0,
    val detail: String = "",
) {
    val isBusy: Boolean
        get() = phase !in setOf(JobPhase.DONE, JobPhase.CANCELLED, JobPhase.FAILED)
}

interface Jobs {
    val progress: StateFlow<Map<Scope, JobProgress>>

    /**
     * Runs the [steps] in order and stops at the first that fails. One job at a time per scope: returns false, and does
     * nothing, while one is running. [finished] is told whether every step worked, before the progress says so. A
     * [quiet] job is not shown in [progress], for what happens in the background.
     */
    fun run(
        scope: Scope,
        steps: List<Step>,
        quiet: Boolean = false,
        finished: (Boolean) -> Unit = {},
    ): Boolean

    fun cancel(scope: Scope)

    /** Where the backups of a scope are written. */
    fun backupFolder(scope: Scope): String

    fun shutdown()
}
