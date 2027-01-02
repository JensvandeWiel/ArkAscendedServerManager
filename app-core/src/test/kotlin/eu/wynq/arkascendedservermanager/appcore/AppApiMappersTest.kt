@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appcore

import eu.wynq.arkascendedservermanager.appapi.SettingsDto
import eu.wynq.arkascendedservermanager.appapi.ini.Game
import eu.wynq.arkascendedservermanager.appapi.ini.GameUserSettings
import eu.wynq.arkascendedservermanager.appapi.model.Cluster
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.core.db.models.Settings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import eu.wynq.arkascendedservermanager.appapi.server.Settings as LaunchSettings

class AppApiMappersTest {
    @Test
    fun `app-api DTO mappers round-trip domain values`() {
        val settings = Settings(dataPath = "D:\\aasm", steamcmdPath = "D:\\steamcmd")
        assertEquals(SettingsDto("D:\\aasm", "D:\\steamcmd"), settings.toDto())
        assertEquals(settings, settings.toDto().toDomain())

        val clusterId = Uuid.parse("11111111-1111-1111-1111-111111111111")
        val serverId = Uuid.parse("22222222-2222-2222-2222-222222222222")
        val cluster = Cluster(id = clusterId, name = "Main")
        val server =
            Server(
                id = serverId,
                profileName = "Island",
                installationLocation = "C:\\Ark",
                asaApi = true,
                settings = LaunchSettings(),
                gameUserSettings = GameUserSettings(),
                game = Game(),
                cluster = cluster,
            )

        val clusterDto = cluster.copy(servers = listOf(server)).toSummaryDto()
        assertEquals(listOf(serverId.toString()), clusterDto.serverIds)
    }
}
