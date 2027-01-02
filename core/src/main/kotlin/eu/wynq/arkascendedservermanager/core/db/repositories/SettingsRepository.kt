package eu.wynq.arkascendedservermanager.core.db.repositories

import eu.wynq.arkascendedservermanager.appapi.cluster.SharedSettings
import eu.wynq.arkascendedservermanager.core.db.models.Settings
import eu.wynq.arkascendedservermanager.core.db.models.SettingsEntity
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

object SettingsRepository : SettingsStore {
    fun createDefaultSettings(): Result<Unit> =
        runCatching {
            transaction {
                if (SettingsEntity.all().empty()) {
                    SettingsEntity.new { }
                }
            }
        }

    override fun getSettings(): Result<Settings> =
        runCatching {
            transaction {
                val entity =
                    SettingsEntity.all().firstOrNull()
                        ?: throw IllegalStateException("Settings not found")

                Settings.fromEntity(entity)
            }
        }

    override fun saveSettings(settings: Settings): Result<Unit> =
        runCatching {
            transaction {
                val existingSettings =
                    SettingsEntity.all().firstOrNull()
                        ?: throw IllegalStateException("Settings not found")
                SettingsEntity.findByIdAndUpdate(existingSettings.id.value) {
                    it.data_path = settings.dataPath
                    it.steamcmd_path = settings.steamcmdPath
                }
            }
        }

    override fun getShared(): Result<SharedSettings?> = runCatching { transaction { row().shared } }

    override fun saveShared(shared: SharedSettings): Result<Unit> =
        runCatching { transaction { row().shared = shared } }

    private fun row() = SettingsEntity.all().firstOrNull() ?: error("Settings not found")

    fun getDataPath(): Result<String> =
        runCatching {
            transaction {
                val entity =
                    SettingsEntity.all().firstOrNull()
                        ?: throw IllegalStateException("Settings not found")
                entity.data_path
            }
        }
}
