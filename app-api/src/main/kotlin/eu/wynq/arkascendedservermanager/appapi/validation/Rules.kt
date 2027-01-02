package eu.wynq.arkascendedservermanager.appapi.validation

import eu.wynq.arkascendedservermanager.appapi.ini.MessageOfTheDay
import eu.wynq.arkascendedservermanager.appapi.ini.ServerSettings
import eu.wynq.arkascendedservermanager.appapi.ini.SessionSettings
import eu.wynq.arkascendedservermanager.appapi.ini.ShooterGameMode
import eu.wynq.arkascendedservermanager.appapi.isValidPath
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.server.Administration
import eu.wynq.arkascendedservermanager.appapi.support.isValidUrl
import kotlin.reflect.KProperty1

private const val MAX_PORT = 65_535

// The peer port is the one after the game port.
private val gamePorts = 1..<MAX_PORT
private val ports = 1..MAX_PORT

val cultures =
    setOf(
        "ca",
        "cs",
        "da",
        "de",
        "en",
        "es",
        "eu",
        "fi",
        "fr",
        "hu",
        "it",
        "ja",
        "ka",
        "ko",
        "nl",
        "pl",
        "pt_BR",
        "ru",
        "sv",
        "th",
        "tr",
        "zh",
        "zh-Hans-CN",
        "zh-TW",
    )

private fun <T> atLeastZero(vararg properties: KProperty1<T, Number?>): List<Rule<T>> =
    properties.map { property -> expected(property) { it == null || it.toDouble() >= 0 } }

private fun <T> url(vararg properties: KProperty1<T, String?>): List<Rule<T>> =
    properties.map { property -> expected(property) { it == null || it.isValidUrl() } }

private fun <T> filledIn(vararg properties: KProperty1<T, String?>): List<Rule<T>> =
    properties.map { property -> expected(property) { it == null || it.isNotBlank() } }

/** A table whose rows need a name, which is also what makes a row unique. */
private fun <R> table(
    property: KProperty1<ShooterGameMode, List<R>>,
    name: (R) -> String,
    inRange: (R) -> Boolean = { true },
): List<Rule<ShooterGameMode>> =
    listOf(
        required(property) { rows -> rows.all { name(it).isNotBlank() } },
        expected(property) { rows -> rows.all(inRange) && rows.distinctBy { name(it).lowercase() }.size == rows.size },
    )

private fun indexedMap(
    property: KProperty1<ShooterGameMode, Map<Int, Number>?>,
    indices: IntRange,
) = expected(property) { map -> map == null || map.all { it.key in indices && it.value.toDouble() >= 0 } }

internal val serverRules: List<Rule<Server>> =
    listOf(
        required(Server::profileName) { it.isNotBlank() },
        required(Server::installationLocation) { isValidPath(it) },
    )

internal val administrationRules: List<Rule<Administration>> =
    listOf(
        required(Administration::map) { it.isNotBlank() },
        required(Administration::serverPort) { it in gamePorts },
        required(Administration::queryPort) { it in ports },
        required(Administration::rconPort) { it in ports },
        required(Administration::serverPassword) { it == null || it.isNotBlank() },
        required(Administration::adminPassword) { it.isNotBlank() },
        required(Administration::slots) { it > 0 },
        // A space would end the argument early.
        required(Administration::activeEvent) { it == null || it.isNotBlank() && ' ' !in it },
        expected(Administration::culture) { it == null || it in cultures },
        expected(Administration::mods) { mods -> mods.all { mod -> mod.isNotBlank() && mod.all(Char::isDigit) } },
    ) +
        atLeastZero(Administration::gbUsageToForceRestart, Administration::maxNumOfSaveBackups) +
        url(Administration::customNotificationUrl, Administration::sendServerUpdatesWebhookUrl) +
        filledIn(
            Administration::serverIp,
            Administration::ip,
            Administration::serverPlatform,
            Administration::altSaveDirectoryName,
        )

internal val sessionSettingsRules: List<Rule<SessionSettings>> =
    listOf(required(SessionSettings::sessionName) { it.isNotBlank() }) + filledIn(SessionSettings::multiHome)

internal val messageOfTheDayRules: List<Rule<MessageOfTheDay>> = atLeastZero(MessageOfTheDay::duration)

internal val serverSettingsRules: List<Rule<ServerSettings>> =
    listOf(
        expected(ServerSettings::activeMods) { mods -> mods.all { it > 0 } },
        expected(ServerSettings::activeMapMod) { it == null || it > 0 },
        expected(ServerSettings::maxTributeDinos) { it in 20..100 },
        expected(ServerSettings::maxTributeItems) { it in 50..100 },
    ) +
        atLeastZero(
            ServerSettings::autoSavePeriodMinutes,
            ServerSettings::difficultyOffset,
            ServerSettings::structureResistanceMultiplier,
            ServerSettings::structurePreventResourceRadiusMultiplier,
            ServerSettings::perPlatformMaxStructuresMultiplier,
            ServerSettings::platformSaddleBuildAreaBoundsMultiplier,
            ServerSettings::theMaxStructuresInRange,
            ServerSettings::maxPlatformSaddleStructureLimit,
            ServerSettings::structurePickupTimeAfterPlacement,
            ServerSettings::structurePickupHoldDuration,
            ServerSettings::pvEStructureDecayPeriodMultiplier,
            ServerSettings::autoDestroyOldStructuresMultiplier,
            ServerSettings::itemStackSizeMultiplier,
            ServerSettings::dinoCharacterFoodDrainMultiplier,
            ServerSettings::maxTamedDinosSoftTameLimit,
            ServerSettings::maxTamedDinosSoftTameLimitCountdownForDeletionDuration,
            ServerSettings::preventOfflinePvPInterval,
            ServerSettings::pveDinoDecayPeriodMultiplier,
            ServerSettings::overrideOfficialDifficulty,
            ServerSettings::oxygenSwimSpeedStatMultiplier,
            ServerSettings::implantSuicideCd,
            ServerSettings::kickIdlePlayersPeriod,
            ServerSettings::rconServerGameLogBuffer,
            ServerSettings::minimumDinoReuploadInterval,
            ServerSettings::tributeCharacterExpirationSeconds,
            ServerSettings::tributeDinoExpirationSeconds,
            ServerSettings::tributeItemExpirationSeconds,
            ServerSettings::updateAllowedCheatersInterval,
            ServerSettings::tribeNameChangeCooldown,
        ) +
        url(
            ServerSettings::banListUrl,
            ServerSettings::badWordListUrl,
            ServerSettings::badWordWhiteListUrl,
            ServerSettings::adminListUrl,
            ServerSettings::cosmeticWhitelistOverride,
            ServerSettings::customDynamicConfigUrl,
        )

internal val shooterGameModeRules: List<Rule<ShooterGameMode>> =
    atLeastZero(
        ShooterGameMode::maxNumberOfPlayersInTribe,
        ShooterGameMode::photoModeRangeLimit,
        ShooterGameMode::wirelessCraftingRangeOverride,
        ShooterGameMode::limitGeneratorsNum,
        ShooterGameMode::limitGeneratorsRange,
        ShooterGameMode::limitTurretsNum,
        ShooterGameMode::limitTurretsRange,
        ShooterGameMode::matingIntervalMultiplier,
        ShooterGameMode::matingSpeedMultiplier,
        ShooterGameMode::eggHatchSpeedMultiplier,
        ShooterGameMode::babyMatureSpeedMultiplier,
        ShooterGameMode::babyFoodConsumptionSpeedMultiplier,
        ShooterGameMode::babyImprintAmountMultiplier,
        ShooterGameMode::babyImprintingStatScaleMultiplier,
        ShooterGameMode::babyCuddleIntervalMultiplier,
        ShooterGameMode::babyCuddleGracePeriodMultiplier,
        ShooterGameMode::babyCuddleLoseImprintQualitySpeedMultiplier,
        ShooterGameMode::destroyTamesOverLevelClamp,
        ShooterGameMode::globalPoweredBatteryDurabilityDecreasePerSecond,
        ShooterGameMode::fuelConsumptionIntervalMultiplier,
        ShooterGameMode::fishingLootQualityMultiplier,
        ShooterGameMode::supplyCrateLootQualityMultiplier,
        ShooterGameMode::tribeSlotReuseCooldown,
        ShooterGameMode::maxAlliancesPerTribe,
        ShooterGameMode::maxTribesPerAlliance,
    ) +
        listOf(
            ShooterGameMode::dinoClassDamageMultipliers,
            ShooterGameMode::dinoClassResistanceMultipliers,
            ShooterGameMode::tamedDinoClassDamageMultipliers,
            ShooterGameMode::tamedDinoClassResistanceMultipliers,
            ShooterGameMode::tamedDinoClassSpeedMultipliers,
            ShooterGameMode::tamedDinoClassStaminaMultipliers,
            ShooterGameMode::harvestResourceItemAmountClassMultipliers,
        ).flatMap { property -> table(property, { it.className }) { it.multiplier >= 0 } } +
        table(ShooterGameMode::dinoSpawnWeightMultipliers, { it.dinoNameTag }) {
            it.spawnWeightMultiplier >= 0 && it.spawnLimitPercentage >= 0
        } +
        table(ShooterGameMode::npcReplacements, { it.fromClassName }) +
        table(ShooterGameMode::overrideNamedEngramEntries, { it.engramClassName }) {
            it.engramPointsCost >= 0 && it.engramLevelRequirement >= 0
        } +
        table(ShooterGameMode::engramEntryAutoUnlocks, { it.engramClassName }) { it.levelToAutoUnlock >= 0 } +
        table(ShooterGameMode::preventBreedingForClassNames, { it }) +
        table(ShooterGameMode::preventDinoTameClassNames, { it }) +
        table(ShooterGameMode::cheatTeleportLocations, { it.teleportName }) {
            listOf(it.teleportLocation.x, it.teleportLocation.y, it.teleportLocation.z).none(Float::isNaN)
        } +
        table(ShooterGameMode::configOverrideItemMaxQuantity, { it.itemClassString }) {
            it.quantity.maxItemQuantity >= 1
        } +
        listOf(
            expected(ShooterGameMode::overrideEngramEntries) { rows ->
                rows.all { it.engramIndex >= 0 && it.engramPointsCost >= 0 && it.engramLevelRequirement >= 0 } &&
                    rows.distinctBy { it.engramIndex }.size == rows.size
            },
            expected(ShooterGameMode::overridePlayerLevelEngramPoints) { points -> points.all { it >= 0 } },
            expected(ShooterGameMode::excludeItemIndices) { items ->
                items.all { it >= 0 } && items.distinct().size == items.size
            },
            indexedMap(ShooterGameMode::itemStatClamps, 0..7),
            indexedMap(ShooterGameMode::mutagenLevelBoost, 0..11),
            indexedMap(ShooterGameMode::mutagenLevelBoostBred, 0..11),
        )
