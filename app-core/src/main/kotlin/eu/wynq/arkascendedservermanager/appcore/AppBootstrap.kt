package eu.wynq.arkascendedservermanager.appcore

import eu.wynq.arkascendedservermanager.core.db.DatabaseBackup
import eu.wynq.arkascendedservermanager.core.db.DatabaseHelper
import eu.wynq.arkascendedservermanager.core.db.repositories.SettingsRepository
import eu.wynq.arkascendedservermanager.core.support.AppHttpClient
import eu.wynq.arkascendedservermanager.core.support.LoggerConfigurator
import eu.wynq.arkascendedservermanager.core.support.PathHelper
import eu.wynq.arkascendedservermanager.core.support.SteamCMDHelper
import java.io.File
import java.nio.file.Path

/**
 * Headless application bootstrap used by desktop UI (and future daemon/CLI).
 */
object AppBootstrap {
    fun configureLogging() {
        LoggerConfigurator.configureLogging(PathHelper.getLogFilePath())
    }

    /** Releases process-wide resources on application exit. */
    fun shutdown() {
        AppHttpClient.close()
    }

    /** Where cluster backups go: a ackups folder in the data path. */
    fun backupDirectory(): Path =
        Path.of(SettingsRepository.getDataPath().getOrDefault(PathHelper.getAppPath()), "backups")

    fun chatLogDirectory(): Path = Path.of(PathHelper.getAppPath(), "chat")

    /** False on a first start, before [migrateDatabase] has run. H2 adds the extension itself. */
    fun databaseExists(): Boolean = File("${PathHelper.getDbFilePath()}.mv.db").exists()

    fun migrateDatabase() {
        DatabaseBackup.backup(Path.of("${PathHelper.getDbFilePath()}.mv.db"))
        DatabaseHelper.migrate()
    }

    fun connectAndInitializeDatabase() {
        DatabaseHelper.openConnection()
        SettingsRepository.createDefaultSettings().getOrThrow()
    }

    suspend fun ensureSteamCmdReady() {
        val settings = SettingsRepository.getSettings().getOrThrow()
        val helper = SteamCMDHelper(settings)
        helper.installSteamCMD().onFailure { throw it }
        helper.updateSteamCMD().onFailure { throw it }
    }
}
