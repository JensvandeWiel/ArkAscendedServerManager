@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.appapi.model

import eu.wynq.arkascendedservermanager.appapi.ini.Game
import eu.wynq.arkascendedservermanager.appapi.ini.GameUserSettings
import eu.wynq.arkascendedservermanager.appapi.isValidPath
import eu.wynq.arkascendedservermanager.appapi.server.Settings
import kotlinx.serialization.Serializable
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@Serializable
data class Server(
    val id: Uuid,
    val profileName: String,
    val installationLocation: String,
    val asaApi: Boolean = false,
    val settings: Settings,
    val gameUserSettings: GameUserSettings,
    val game: Game,
    val cluster: Cluster? = null,
) {
    fun validate() =
        validateProfileName() &&
            settings.validate() &&
            validateInstallationLocation() &&
            gameUserSettings.validate() &&
            game.validate()

    fun validateProfileName() = profileName.isNotBlank()

    fun validateInstallationLocation() = isValidPath(installationLocation)
}
