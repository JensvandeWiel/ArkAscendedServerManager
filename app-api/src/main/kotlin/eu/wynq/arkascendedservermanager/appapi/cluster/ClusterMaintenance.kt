package eu.wynq.arkascendedservermanager.appapi.cluster

import kotlinx.coroutines.flow.StateFlow

/** What is done on its own while the manager is open. Zero turns a part off. */
data class ClusterSchedule(
    val saveEveryMinutes: Int = 0,
    val backupEveryHours: Int = 0,
    val backupsKept: Int = 5,
    val lastBackupMillis: Long = 0,
)

enum class MaintenanceStep {
    WARNING,
    STOPPING,
    UPDATING,
    STARTING,
    BACKING_UP,
    DONE,
    CANCELLED,
    FAILED,
}

/** Where a cluster's restart or backup is. [detail] says what went wrong, or names what was written. */
data class MaintenanceProgress(
    val step: MaintenanceStep,
    val server: String = "",
    val minutes: Int = 0,
    val detail: String = "",
) {
    val isBusy: Boolean
        get() = step !in setOf(MaintenanceStep.DONE, MaintenanceStep.CANCELLED, MaintenanceStep.FAILED)
}

interface ClusterMaintenance {
    /** By cluster id. */
    val progress: StateFlow<Map<String, MaintenanceProgress>>

    fun schedule(clusterId: String): ClusterSchedule

    fun saveSchedule(
        clusterId: String,
        schedule: ClusterSchedule,
    )

    /**
     * Restarts the members one after the other, updating each first when [update], after warning the players for
     * [warningMinutes]. Stops at the first member that fails, leaving the rest as they are.
     */
    fun restart(
        clusterId: String,
        update: Boolean,
        warningMinutes: Int,
    )

    fun cancel(clusterId: String)

    fun backupNow(clusterId: String)

    /** Where the backups of a cluster are written. */
    fun backupFolder(clusterId: String): String

    fun shutdown()
}
