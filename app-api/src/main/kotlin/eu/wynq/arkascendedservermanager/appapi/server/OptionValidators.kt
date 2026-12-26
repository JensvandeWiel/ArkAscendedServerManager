package eu.wynq.arkascendedservermanager.appapi.server

import eu.wynq.arkascendedservermanager.appapi.ini.ServerSettings
import eu.wynq.arkascendedservermanager.appapi.ini.SessionSettings
import eu.wynq.arkascendedservermanager.appapi.ini.ShooterGameMode
import kotlin.reflect.KFunction1

private inline fun <reified T : Any> rule(check: KFunction1<T, Boolean>): Pair<String, (Any) -> Boolean> =
    check.name to { target ->
        require(target is T) { "Validator '${check.name}' does not apply to ${target::class.simpleName}" }
        check(target)
    }

/** Every validator the UI schema may reference by name. */
internal val optionValidators: Map<String, (Any) -> Boolean> =
    mapOf(
        rule(Administration::validateAltSaveDirectoryName),
        rule(Administration::validateCustomNotificationUrl),
        rule(Administration::validateGbUsageToForceRestart),
        rule(Administration::validateIp),
        rule(Administration::validateMaxNumOfSaveBackups),
        rule(Administration::validateSendServerUpdatesWebhookUrl),
        rule(Administration::validateServerIp),
        rule(Administration::validateServerPlatform),
        rule(ServerSettings::validateAdminListUrl),
        rule(ServerSettings::validateBadWordListUrl),
        rule(ServerSettings::validateBadWordWhiteListUrl),
        rule(ServerSettings::validateBanListUrl),
        rule(ServerSettings::validateCosmeticWhitelistOverride),
        rule(ServerSettings::validateDinoFoodDrain),
        rule(ServerSettings::validateImplantSuicideCd),
        rule(ServerSettings::validateItemStack),
        rule(ServerSettings::validateOverrideOfficialDifficulty),
        rule(ServerSettings::validateOxygenSwimSpeed),
        rule(ServerSettings::validatePreventOfflinePvPInterval),
        rule(ServerSettings::validatePveDinoDecayPeriodMultiplier),
        rule(ServerSettings::validateSoftTameLimits),
        rule(ServerSettings::validateStructureDecay),
        rule(ServerSettings::validateStructureLimits),
        rule(ServerSettings::validateStructureMultipliers),
        rule(ServerSettings::validateStructurePickup),
        rule(ServerSettings::validateTribeNameChangeCooldown),
        rule(ServerSettings::validateUpdateAllowedCheatersInterval),
        rule(SessionSettings::validateMultiHome),
        rule(ShooterGameMode::validateBreedingMultipliers),
        rule(ShooterGameMode::validateDestroyTamesOverLevelClamp),
        rule(ShooterGameMode::validateEnvironmentExtras),
        rule(ShooterGameMode::validateGenerators),
        rule(ShooterGameMode::validateMaxAlliancesPerTribe),
        rule(ShooterGameMode::validateMaxNumberOfPlayersInTribe),
        rule(ShooterGameMode::validateMaxTribesPerAlliance),
        rule(ShooterGameMode::validatePhotoModeRangeLimit),
        rule(ShooterGameMode::validateTribeSlotReuseCooldown),
        rule(ShooterGameMode::validateTurrets),
        rule(ShooterGameMode::validateWirelessCrafting),
    )
