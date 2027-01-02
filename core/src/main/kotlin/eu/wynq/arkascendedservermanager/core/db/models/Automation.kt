package eu.wynq.arkascendedservermanager.core.db.models

import eu.wynq.arkascendedservermanager.appapi.jobs.Automation
import kotlinx.serialization.json.Json
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.json.json

internal val automationJson =
    Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

object AutomationsTable : Table("automations") {
    val id = varchar("id", 128)
    val data = json<Automation>("data", automationJson)
    override val primaryKey = PrimaryKey(id)
}
