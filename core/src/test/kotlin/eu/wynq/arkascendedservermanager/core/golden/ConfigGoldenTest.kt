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
import eu.wynq.arkascendedservermanager.core.files.saveGameToInstall
import eu.wynq.arkascendedservermanager.core.files.saveGusToInstall
import eu.wynq.arkascendedservermanager.core.managers.InstallManager
import eu.wynq.arkascendedservermanager.core.support.Constants
import java.io.File
import java.nio.file.Files
import kotlin.io.path.readText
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
 * delete the files under `src/test/resources/golden`, run the tests until they pass and review the diff.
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
            gameUserSettings.text().replace(
                "[ServerSettings]",
                listOf("[ServerSettings]", "ModKey=1").joinToString("\n"),
            ) +
                listOf("", "[MyMod]", "SpawnBoost=2", "").joinToString("\n")
        val mode = "[/Script/ShooterGame.ShooterGameMode]"
        val gameText =
            game.text().replace(mode, listOf(mode, "ModLootKey=2").joinToString("\n")) +
                listOf("", "[MyGameMod]", "Loot=3", "").joinToString("\n")
        check("ModKey=1" in gusText && "ModLootKey=2" in gameText)
        return copy(
            gameUserSettings = ConfigCodec.deserializeGameUserSettings(gusText).getOrThrow(),
            game = ConfigCodec.deserializeGame(gameText).getOrThrow(),
        )
    }

    // Saved the way the app saves, and compared with what landed on disk.
    private fun assertGoldenServer(
        name: String,
        server: Server,
    ) {
        val root = Files.createTempDirectory("aasm-golden")
        try {
            val installed = server.copy(installationLocation = root.toString())
            installed.saveGusToInstall().getOrThrow()
            installed.saveGameToInstall().getOrThrow()
            InstallManager.createStartupScript(installed).getOrThrow()

            val gus = root.resolve(Constants.GAME_USER_SETTINGS_PATH).readText()
            val game = root.resolve(Constants.GAME_PATH).readText()
            // The script escapes the backslashes of its paths.
            val script = root.resolve(Constants.STARTUP_SCRIPT_PATH).readText()
            assertGolden("$name/GameUserSettings.ini", gus)
            assertGolden("$name/Game.ini", game)
            assertGolden("$name/startup.bat", script.replace(root.toString().replace("""\""", """\\"""), "<ROOT>"))

            assertEquals(
                server.gameUserSettings.text(),
                ConfigCodec.deserializeGameUserSettings(gus).getOrThrow().text(),
            )
            assertEquals(server.game.text(), ConfigCodec.deserializeGame(game).getOrThrow().text())
        } finally {
            root.toFile().deleteRecursively()
        }
    }

    private fun GameUserSettings.text() = ConfigCodec.serializeGameUserSettings(this)

    private fun Game.text() = ConfigCodec.serializeGame(this)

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
        assertEquals(file.readText().unix(), actual.unix(), "$name changed")
    }

    private fun String.unix() = replace("\r\n", "\n")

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
                    // Lists, sets and tables are filled in by hand.
                    List::class, Set::class, Map::class -> current
                    else -> error("Teach the golden test about ${parameter.name}: ${parameter.type}")
                }
            }
        return constructor.callBy(arguments)
    }
}
