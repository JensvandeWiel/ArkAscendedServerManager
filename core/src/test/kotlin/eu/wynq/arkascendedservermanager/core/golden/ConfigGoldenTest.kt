package eu.wynq.arkascendedservermanager.core.golden

import eu.wynq.arkascendedservermanager.appapi.PowerState
import eu.wynq.arkascendedservermanager.appapi.ini.Game
import eu.wynq.arkascendedservermanager.appapi.ini.GameUserSettings
import eu.wynq.arkascendedservermanager.appapi.ini.ShooterGameMode
import eu.wynq.arkascendedservermanager.appapi.ini.tables.ClassMultiplier
import eu.wynq.arkascendedservermanager.appapi.ini.tables.DinoSpawnWeight
import eu.wynq.arkascendedservermanager.appapi.ini.tables.EngramAutoUnlock
import eu.wynq.arkascendedservermanager.appapi.ini.tables.EngramIndexOverride
import eu.wynq.arkascendedservermanager.appapi.ini.tables.EngramOverride
import eu.wynq.arkascendedservermanager.appapi.ini.tables.NpcReplacement
import eu.wynq.arkascendedservermanager.appapi.ini.tables.StackOverride
import eu.wynq.arkascendedservermanager.appapi.ini.tables.StackQuantity
import eu.wynq.arkascendedservermanager.appapi.ini.tables.TeleportEntry
import eu.wynq.arkascendedservermanager.appapi.ini.tables.TeleportLocation
import eu.wynq.arkascendedservermanager.appapi.model.Cluster
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.server.Administration
import eu.wynq.arkascendedservermanager.appapi.server.Options
import eu.wynq.arkascendedservermanager.appapi.server.Settings
import eu.wynq.arkascendedservermanager.appapi.support.ConfigCodec
import eu.wynq.arkascendedservermanager.core.files.makeStartupScriptString
import java.io.File
import kotlin.reflect.KProperty1
import kotlin.reflect.full.memberProperties
import kotlin.reflect.full.primaryConstructor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

private const val ROOT = """C:\ark\golden"""

/**
 * Pins what is written to disk, so that refactoring cannot change it unnoticed. To accept an intended change,
 * delete the file under `src/test/resources/golden`, run the test twice and review the diff.
 */
@OptIn(ExperimentalUuidApi::class)
class ConfigGoldenTest {
    private val defaults =
        Server(
            id = Uuid.NIL,
            profileName = "Golden",
            installationLocation = ROOT,
            settings = Settings(Administration(adminPassword = "admin")),
            gameUserSettings = GameUserSettings(),
            game = Game(),
        )

    @Test
    fun `default configuration`() = assertGoldenServer("default", defaults)

    @Test
    fun `every setting changed`() = assertGoldenServer("changed", changed())

    @Test
    fun `a cluster member with ASA API`() =
        assertGolden(
            "cluster/startup.bat",
            defaults
                .copy(
                    asaApi = true,
                    cluster = Cluster(Uuid.NIL, "Golden", gameId = "golden-cluster", directory = """C:\shared data"""),
                ).makeStartupScriptString(),
        )

    private fun changed(): Server {
        val gus = GameUserSettings()
        val mode = changeAll(ShooterGameMode()).withTables()
        return defaults
            .copy(
                settings =
                    Settings(
                        administration =
                            changeAll(Administration(adminPassword = "admin")).copy(
                                culture = "nl",
                                mods = listOf("111", "222"),
                                sendServerUpdatesEvents = setOf(PowerState.Running, PowerState.Crashed),
                            ),
                        options = changeAll(Options()).copy(passiveMods = listOf("333")),
                    ),
                gameUserSettings =
                    gus.copy(
                        sessionSettings = changeAll(gus.sessionSettings),
                        messageOfTheDay = changeAll(gus.messageOfTheDay),
                        serverSettings = changeAll(gus.serverSettings).copy(activeMods = listOf(111, 222)),
                    ),
                game = Game(shooterGameMode = mode),
            ).withUnknownKeys()
    }

    private fun ShooterGameMode.withTables(): ShooterGameMode {
        val multipliers = listOf(ClassMultiplier("Rex_C", 2f), ClassMultiplier("Dodo_C", 0.5f))
        val stats = mapOf(0 to 2f, 8 to 3f)
        return copy(
            playerBaseStatMultipliers = stats,
            itemStatClamps = mapOf(1 to 10),
            mutagenLevelBoost = mapOf(0 to 1),
            mutagenLevelBoostBred = mapOf(1 to 2),
            perLevelStatsMultiplierPlayer = stats,
            perLevelStatsMultiplierDinoTamed = stats,
            perLevelStatsMultiplierDinoTamedAdd = stats,
            perLevelStatsMultiplierDinoTamedAffinity = stats,
            perLevelStatsMultiplierDinoWild = stats,
            dinoClassDamageMultipliers = multipliers,
            dinoClassResistanceMultipliers = multipliers,
            tamedDinoClassDamageMultipliers = multipliers,
            tamedDinoClassResistanceMultipliers = multipliers,
            tamedDinoClassSpeedMultipliers = multipliers,
            tamedDinoClassStaminaMultipliers = multipliers,
            harvestResourceItemAmountClassMultipliers = multipliers,
            dinoSpawnWeightMultipliers = listOf(DinoSpawnWeight("Rex", 2f, true, 0.5f)),
            npcReplacements = listOf(NpcReplacement("Rex_C", "Dodo_C")),
            preventBreedingForClassNames = listOf("Rex_C"),
            preventDinoTameClassNames = listOf("Dodo_C"),
            overrideNamedEngramEntries = listOf(EngramOverride("Engram_C", true, 1, 2, true)),
            overrideEngramEntries = listOf(EngramIndexOverride(3, true, 1, 2, true)),
            engramEntryAutoUnlocks = listOf(EngramAutoUnlock("Engram_C", 4)),
            cheatTeleportLocations = listOf(TeleportEntry("Base", TeleportLocation(1f, 2f, 3f))),
            configOverrideItemMaxQuantity = listOf(StackOverride("Thatch_C", StackQuantity(500, false))),
            overridePlayerLevelEngramPoints = listOf(8, 10),
            excludeItemIndices = listOf(1, 2),
        )
    }

    private fun Server.withUnknownKeys(): Server {
        val gusText =
            ConfigCodec.serializeGameUserSettings(gameUserSettings) +
                listOf("", "[MyMod]", "SpawnBoost=2", "").joinToString("\n")
        val gameText = ConfigCodec.serializeGame(game) + listOf("", "[MyGameMod]", "Loot=3", "").joinToString("\n")
        return copy(
            gameUserSettings = ConfigCodec.deserializeGameUserSettings(gusText).getOrThrow(),
            game = ConfigCodec.deserializeGame(gameText).getOrThrow(),
        )
    }

    private fun assertGoldenServer(
        name: String,
        server: Server,
    ) {
        val gus = ConfigCodec.serializeGameUserSettings(server.gameUserSettings)
        val game = ConfigCodec.serializeGame(server.game)
        assertGolden("$name/GameUserSettings.ini", gus)
        assertGolden("$name/Game.ini", game)
        assertGolden("$name/startup.bat", server.makeStartupScriptString())

        val reloadedGus = ConfigCodec.deserializeGameUserSettings(gus).getOrThrow()
        val reloadedGame = ConfigCodec.deserializeGame(game).getOrThrow()
        assertEquals(gus.lines(), ConfigCodec.serializeGameUserSettings(reloadedGus).lines())
        assertEquals(game.lines(), ConfigCodec.serializeGame(reloadedGame).lines())
    }

    private fun assertGolden(
        name: String,
        actual: String,
    ) {
        val file = File("src/test/resources/golden/$name")
        if (!file.exists()) {
            file.parentFile.mkdirs()
            file.writeText(actual)
            error("Wrote the missing golden file $file; review it and run again")
        }
        assertEquals(file.readText().lines(), actual.lines(), "$name changed")
    }

    /** [value] with every number, switch and text moved away from what it is. */
    private fun <T : Any> changeAll(value: T): T {
        val constructor = checkNotNull(value::class.primaryConstructor)
        val properties = value::class.memberProperties.associateBy { it.name }
        val arguments =
            constructor.parameters.associateWith { parameter ->
                @Suppress("UNCHECKED_CAST")
                val current = (properties.getValue(parameter.name!!) as KProperty1<T, Any?>).get(value)
                when (parameter.type.classifier) {
                    Boolean::class -> !(current as Boolean? ?: false)
                    Int::class -> (current as Int? ?: 6) + 1
                    Float::class -> (current as Float? ?: 1f) + 0.5f
                    String::class -> (current as String?).orEmpty() + "x"
                    else -> current
                }
            }
        return constructor.callBy(arguments)
    }
}
