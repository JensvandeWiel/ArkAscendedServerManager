package eu.wynq.arkascendedservermanager.appapi.cluster

/** What is done on its own while the manager is open. Zero turns a part off. */
data class ClusterSchedule(
    val saveEveryMinutes: Int = 0,
    val backupEveryHours: Int = 0,
    val backupsKept: Int = 5,
    val lastBackupMillis: Long = 0,
)

/** The scheduled saves and backups of clusters. */
interface ClusterMaintenance {
    fun schedule(clusterId: String): ClusterSchedule

    fun saveSchedule(
        clusterId: String,
        schedule: ClusterSchedule,
    )

    /** Backs the cluster up and remembers when. */
    fun backupNow(clusterId: String)

    fun shutdown()
}
