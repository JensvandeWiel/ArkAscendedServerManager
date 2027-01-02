@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.core.db

import eu.wynq.arkascendedservermanager.appapi.PowerState
import eu.wynq.arkascendedservermanager.appapi.jobs.Scope
import eu.wynq.arkascendedservermanager.appapi.jobs.Step
import eu.wynq.arkascendedservermanager.appapi.jobs.Trigger
import eu.wynq.arkascendedservermanager.core.db.repositories.AutomationRepository
import org.flywaydb.core.Flyway
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import java.sql.DriverManager
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class ConvertToAutomationsTest {
    private val url = "jdbc:h2:mem:aasm_convert_${Uuid.random()};DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE"
    private val cluster = Uuid.random().toString()
    private val server = Uuid.random().toString()

    private fun seedOldDatabase() {
        Flyway
            .configure()
            .dataSource(url, DatabaseHelper.USER, DatabaseHelper.PASSWORD)
            .locations("classpath:db/migrations")
            .target("0.14")
            .load()
            .migrate()
        val administration =
            """{"administration":{"restartAfterCrash":true,"sendServerUpdatesToDiscord":true,""" +
                """"sendServerUpdatesWebhookUrl":"https://example.com/hook",""" +
                """"sendServerUpdatesEvents":["Running","Crashed"]}}"""
        DriverManager.getConnection(url, DatabaseHelper.USER, DatabaseHelper.PASSWORD).use { connection ->
            connection.createStatement().use {
                it.execute(
                    "INSERT INTO clusters (id, name, game_id, save_every_minutes, backup_every_hours, " +
                        "backups_kept, last_backup) VALUES ('$cluster', 'c', 'c', 30, 0, 12, 99)",
                )
                it.execute(
                    "INSERT INTO servers (id, profile_name, installation_location, settings, game_user_settings) " +
                        "VALUES ('$server', 's', 'C:\\ark', '$administration' FORMAT JSON, '{}' FORMAT JSON)",
                )
            }
        }
    }

    @Test
    fun `schedules, crash restarts and Discord settings become automations`() {
        seedOldDatabase()

        DatabaseHelper.migrate(url)

        val database = Database.connect(url, DatabaseHelper.DRIVER, DatabaseHelper.USER, DatabaseHelper.PASSWORD)
        try {
            val automations = AutomationRepository.all().getOrThrow().associateBy { it.id }
            assertEquals(4, automations.size)
            val save = automations.getValue("cluster-$cluster-save")
            assertEquals(Trigger.Every(30) to Scope.Cluster(cluster), save.trigger to save.scope)
            val backup = automations.getValue("cluster-$cluster-backup")
            // No schedule, but the number of backups to keep must not be forgotten.
            assertEquals(false, backup.enabled)
            assertEquals(listOf(Step.Backup(12)), backup.steps)
            assertEquals(99, backup.lastRunMillis)
            val crash = automations.getValue("server-$server-crash")
            assertEquals(listOf(Step.Wait(5), Step.Start), crash.steps)
            val discord = automations.getValue("server-$server-discord")
            assertEquals(Trigger.ServerState(setOf(PowerState.Running, PowerState.Crashed)), discord.trigger)
            assertEquals("https://example.com/hook", discord.notification?.webhookUrl)
        } finally {
            TransactionManager.closeAndUnregister(database)
        }
    }
}
