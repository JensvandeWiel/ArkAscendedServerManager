package eu.wynq.arkascendedservermanager.core.db.repositories

import eu.wynq.arkascendedservermanager.appapi.access.AccessEntry
import eu.wynq.arkascendedservermanager.appapi.access.AccessKind
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.upsert

private const val KIND_LENGTH = 32
private const val ID_LENGTH = 64
private const val NAME_LENGTH = 255

private object AccessTable : Table("access_entries") {
    val kind = varchar("kind", KIND_LENGTH)
    val eosId = varchar("eos_id", ID_LENGTH)
    val clusterId = varchar("cluster_id", ID_LENGTH)
    val name = varchar("name", NAME_LENGTH)
    val excluded = bool("excluded")
    val updatedAt = long("updated_at")

    override val primaryKey = PrimaryKey(kind, eosId, clusterId)
}

object AccessRepository : AccessStore {
    override fun getEntries(): Result<List<AccessEntry>> =
        runCatching {
            transaction { AccessTable.selectAll().map { it.toEntry() } }
        }

    override fun put(entry: AccessEntry): Result<Unit> =
        runCatching {
            transaction {
                AccessTable.upsert {
                    it[kind] = entry.kind.name
                    it[eosId] = entry.eosId
                    it[clusterId] = entry.clusterId.orEmpty()
                    it[name] = entry.name.take(NAME_LENGTH)
                    it[excluded] = entry.excluded
                    it[updatedAt] = entry.updatedAtMillis
                }
            }
        }

    override fun remove(
        kind: AccessKind,
        eosId: String,
        clusterId: String?,
    ): Result<Unit> =
        runCatching {
            transaction {
                AccessTable.deleteWhere {
                    (AccessTable.kind eq kind.name) and
                        (AccessTable.eosId eq eosId) and
                        (AccessTable.clusterId eq clusterId.orEmpty())
                }
            }
        }

    private fun ResultRow.toEntry() =
        AccessEntry(
            kind = AccessKind.valueOf(this[AccessTable.kind]),
            eosId = this[AccessTable.eosId],
            name = this[AccessTable.name],
            clusterId = this[AccessTable.clusterId].ifEmpty { null },
            excluded = this[AccessTable.excluded],
            updatedAtMillis = this[AccessTable.updatedAt],
        )
}
