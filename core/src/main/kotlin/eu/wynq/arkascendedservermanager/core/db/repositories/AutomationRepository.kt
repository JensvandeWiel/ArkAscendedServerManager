package eu.wynq.arkascendedservermanager.core.db.repositories

import eu.wynq.arkascendedservermanager.appapi.jobs.Automation
import eu.wynq.arkascendedservermanager.core.db.models.AutomationsTable
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.upsert

object AutomationRepository : AutomationStore {
    override fun all(): Result<List<Automation>> =
        runCatching { transaction { AutomationsTable.selectAll().map { it[AutomationsTable.data] } } }

    override fun put(automation: Automation): Result<Unit> =
        runCatching {
            transaction {
                AutomationsTable.upsert {
                    it[id] = automation.id
                    it[data] = automation
                }
            }
        }

    override fun delete(id: String): Result<Unit> =
        runCatching {
            transaction { AutomationsTable.deleteWhere { AutomationsTable.id eq id } }
        }
}
