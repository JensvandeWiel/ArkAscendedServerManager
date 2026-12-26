@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appcore

import eu.wynq.arkascendedservermanager.appapi.PowerStateDto
import eu.wynq.arkascendedservermanager.appapi.SettingsDto
import eu.wynq.arkascendedservermanager.core.db.models.Cluster
import eu.wynq.arkascendedservermanager.core.db.models.Server
import eu.wynq.arkascendedservermanager.core.db.models.Settings
import eu.wynq.arkascendedservermanager.core.ini.Game
import eu.wynq.arkascendedservermanager.core.ini.GameUserSettings
import eu.wynq.arkascendedservermanager.core.managers.PowerState
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import eu.wynq.arkascendedservermanager.core.server.Settings as LaunchSettings

class OptionSchemaServiceTest {
    @Test
    fun `option schema loads cleanly and contains unique INI and launch descriptors`() {
        val schema = ResourceOptionSchemaService().getOptionSchema()
        assertEquals(1, schema.version)
        assertTrue(schema.options.size > 250)

        val keys = schema.options.map { Triple(it.file, it.section, it.key) }
        assertEquals(keys.size, keys.toSet().size)
        assertTrue(schema.options.any { it.file == "GameUserSettings.ini" && it.key == "AutoSavePeriodMinutes" })
        assertTrue(schema.options.any { it.file == "Game.ini" && it.key == "GenericXPMultiplier" })
        assertTrue(schema.options.any { it.file == "LaunchArgs" && it.key == "Port" })

        val types = schema.options.associate { it.field to it.type }
        assertEquals("Map<Int, Float>?", types["playerBaseStatMultipliers"])
        assertEquals("Map<Int, Float>?", types["perLevelStatsMultiplierPlayer"])
        assertEquals("Map<Int, Float>?", types["perLevelStatsMultiplierDinoWild"])
        assertEquals("Map<Int, Int>?", types["itemStatClamps"])
        assertEquals("Map<Int, Int>?", types["mutagenLevelBoost"])
        assertEquals("Map<Int, Int>?", types["mutagenLevelBoostBred"])
        assertEquals("List<EngramOverride>", types["overrideNamedEngramEntries"])

        val encoded = Json.encodeToString(schema)
        assertEquals(schema, Json.decodeFromString(encoded))
    }

    @Test
    fun `app-api DTO mappers round-trip domain values`() {
        PowerState.entries.forEach { state ->
            assertEquals(state, state.toDto().toDomain())
        }
        assertEquals(PowerStateDto.RUNNING, PowerState.Running.toDto())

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

        val serverDto = server.toSummaryDto()
        assertEquals(serverId.toString(), serverDto.id)
        assertEquals("Island", serverDto.profileName)
        assertEquals(clusterId.toString(), serverDto.clusterId)
        assertEquals("Main", serverDto.clusterName)

        val clusterDto = cluster.copy(servers = listOf(server)).toSummaryDto()
        assertEquals(listOf(serverId.toString()), clusterDto.serverIds)
    }
}
