package eu.wynq.arkascendedservermanager.core.db.repositories

import eu.wynq.arkascendedservermanager.appapi.NewServer
import eu.wynq.arkascendedservermanager.appapi.access.AccessEntry
import eu.wynq.arkascendedservermanager.appapi.access.AccessKind
import eu.wynq.arkascendedservermanager.appapi.cluster.SharedSettings
import eu.wynq.arkascendedservermanager.appapi.jobs.Automation
import eu.wynq.arkascendedservermanager.appapi.model.Cluster
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.rcon.KnownPlayer
import eu.wynq.arkascendedservermanager.core.db.models.Settings
import kotlin.uuid.Uuid

interface ServerStore {
    fun getServers(): Result<List<Server>>

    fun createServer(new: NewServer = NewServer()): Result<Server>

    fun importServer(path: String): Result<Server>

    fun saveServer(server: Server): Result<Unit>

    fun deleteServer(server: Server): Result<Unit>

    fun cloneServer(server: Server): Result<Server>
}

interface ClusterStore {
    fun getClusters(): Result<List<Cluster>>

    fun createCluster(): Result<Cluster>

    fun saveCluster(cluster: Cluster): Result<Unit>

    fun deleteCluster(cluster: Cluster): Result<Unit>

    fun getShared(clusterId: Uuid): Result<SharedSettings?> = Result.success(null)

    fun saveShared(
        clusterId: Uuid,
        shared: SharedSettings,
    ): Result<Unit> = Result.success(Unit)
}

interface SettingsStore {
    fun getSettings(): Result<Settings>

    fun saveSettings(settings: Settings): Result<Unit>

    fun getShared(): Result<SharedSettings?> = Result.success(null)

    fun saveShared(shared: SharedSettings): Result<Unit> = Result.success(Unit)
}

interface AccessStore {
    fun getEntries(): Result<List<AccessEntry>>

    fun put(entry: AccessEntry): Result<Unit>

    fun remove(
        kind: AccessKind,
        eosId: String,
        clusterId: String?,
    ): Result<Unit>
}

interface PlayerStore {
    fun getPlayers(): Result<List<KnownPlayer>>

    fun save(players: List<KnownPlayer>): Result<Unit>
}

interface AutomationStore {
    fun all(): Result<List<Automation>>

    fun put(automation: Automation): Result<Unit>

    fun delete(id: String): Result<Unit>
}
