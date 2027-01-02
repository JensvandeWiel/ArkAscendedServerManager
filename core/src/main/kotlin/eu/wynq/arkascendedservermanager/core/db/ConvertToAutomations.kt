package eu.wynq.arkascendedservermanager.core.db

import eu.wynq.arkascendedservermanager.appapi.PowerState
import eu.wynq.arkascendedservermanager.appapi.jobs.Automation
import eu.wynq.arkascendedservermanager.appapi.jobs.DEFAULT_BACKUPS_KEPT
import eu.wynq.arkascendedservermanager.appapi.jobs.Notification
import eu.wynq.arkascendedservermanager.appapi.jobs.Scope
import eu.wynq.arkascendedservermanager.appapi.jobs.Step
import eu.wynq.arkascendedservermanager.appapi.jobs.Trigger
import eu.wynq.arkascendedservermanager.core.db.models.automationJson
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.flywaydb.core.api.MigrationVersion
import org.flywaydb.core.api.migration.Context
import org.flywaydb.core.api.migration.JavaMigration
import java.sql.Connection

private const val MINUTES_PER_HOUR = 60
private const val MINUTES_PER_DAY = 24 * MINUTES_PER_HOUR
private const val CRASH_DELAY_SECONDS = 5

/**
 * Turns the cluster schedules and the per-server crash restart and Discord settings into automations. A migration,
 * so that it happens once: what is deleted afterwards stays deleted.
 */
internal class ConvertToAutomations(
    private val clock: () -> Long = System::currentTimeMillis,
) : JavaMigration {
    override fun getVersion(): MigrationVersion = MigrationVersion.fromVersion("0.15")

    override fun getDescription(): String = "Convert to automations"

    override fun getChecksum(): Int? = null

    override fun canExecuteInTransaction(): Boolean = true

    override fun migrate(context: Context) {
        val connection = context.connection
        connection.createStatement().use {
            it.execute("CREATE TABLE automations (id VARCHAR(128) PRIMARY KEY, data JSON NOT NULL)")
        }
        val automations = clusterAutomations(connection) + serverAutomations(connection)
        connection.prepareStatement("INSERT INTO automations (id, data) VALUES (?, ? FORMAT JSON)").use { insert ->
            automations.forEach {
                insert.setString(1, it.id)
                insert.setString(2, automationJson.encodeToString(Automation.serializer(), it))
                insert.executeUpdate()
            }
        }
    }

    private fun clusterAutomations(connection: Connection): List<Automation> =
        connection.createStatement().use { statement ->
            val rows =
                statement.executeQuery(
                    "SELECT id, save_every_minutes, backup_every_hours, backups_kept, last_backup FROM clusters",
                )
            buildList {
                while (rows.next()) {
                    val id = rows.getString("id")
                    val scope = Scope.Cluster(id)
                    val saveEvery = rows.getInt("save_every_minutes")
                    if (saveEvery > 0) {
                        add(
                            Automation(
                                "cluster-$id-save",
                                "Save worlds",
                                scope,
                                Trigger.Every(saveEvery),
                                listOf(Step.SaveWorld),
                                lastRunMillis = clock(),
                            ),
                        )
                    }
                    val backupEvery = rows.getInt("backup_every_hours")
                    val kept = rows.getInt("backups_kept")
                    // A number of backups to keep is held on to, even without a schedule.
                    if (backupEvery > 0 || kept != DEFAULT_BACKUPS_KEPT) {
                        add(
                            Automation(
                                "cluster-$id-backup",
                                "Back up",
                                scope,
                                Trigger.Every(
                                    if (backupEvery > 0) backupEvery * MINUTES_PER_HOUR else MINUTES_PER_DAY,
                                ),
                                listOf(Step.Backup(kept)),
                                enabled = backupEvery > 0,
                                lastRunMillis = rows.getLong("last_backup"),
                            ),
                        )
                    }
                }
            }
        }

    private fun serverAutomations(connection: Connection): List<Automation> =
        connection.createStatement().use { statement ->
            val rows = statement.executeQuery("SELECT id, settings FROM servers")
            buildList {
                while (rows.next()) {
                    val id = rows.getString("id")
                    val json = rows.getBytes("settings").decodeToString()
                    val administration =
                        automationJson.parseToJsonElement(json).jsonObject["administration"] as? JsonObject
                    if (administration != null) addAll(serverAutomations(id, administration))
                }
            }
        }

    private fun serverAutomations(
        id: String,
        administration: JsonObject,
    ): List<Automation> {
        fun flag(name: String) = administration[name]?.jsonPrimitive?.booleanOrNull == true

        val scope = Scope.Server(id)
        val restart =
            Automation(
                "server-$id-crash",
                "Restart after a crash",
                scope,
                Trigger.ServerState(setOf(PowerState.Crashed)),
                listOf(Step.Wait(CRASH_DELAY_SECONDS), Step.Start),
            ).takeIf { flag("restartAfterCrash") }

        val url = administration["sendServerUpdatesWebhookUrl"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val states =
            (administration["sendServerUpdatesEvents"] as? JsonArray)
                .orEmpty()
                .mapNotNull { element ->
                    PowerState.entries.firstOrNull { it.name == element.jsonPrimitive.contentOrNull }
                }.toSet()
        val discord =
            Automation(
                "server-$id-discord",
                "Discord updates",
                scope,
                Trigger.ServerState(states),
                notification = Notification(url, "Server {server} changed to {state}"),
                enabled = flag("sendServerUpdatesToDiscord") && url.isNotBlank() && states.isNotEmpty(),
            )
                // A half filled in setup is kept, switched off, so that its URL is not lost.
                .takeIf { url.isNotBlank() || flag("sendServerUpdatesToDiscord") && states.isNotEmpty() }

        return listOfNotNull(restart, discord)
    }
}
