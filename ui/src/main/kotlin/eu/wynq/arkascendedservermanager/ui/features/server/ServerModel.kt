package eu.wynq.arkascendedservermanager.ui.features.server

import eu.wynq.arkascendedservermanager.appapi.UpdateStatus
import eu.wynq.arkascendedservermanager.appapi.changes.GAME
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.validation.canBeSaved

enum class IniFile(
    val fileName: String,
) {
    GAME("Game.ini"),
    GAME_USER_SETTINGS("GameUserSettings.ini"),
}

/**
 * A config file as typed by hand. [base] is the server's model of that file after the last edit: once something
 * else changes it, the typed text no longer counts. [error] says why the text could not be read.
 */
data class IniDraft(
    val text: String,
    val base: Any,
    val error: String? = null,
)

data class ServerModel(
    val server: Server? = null,
    val initialServer: Server? = null,
    val isInstalled: Boolean? = null,
    val apiIsInstalled: Boolean? = null,
    val version: String? = null,
    val apiVersion: String? = null,
    val deleteDialogOpen: Boolean = false,
    val isOverseerInstalled: Boolean? = null,
    val overseerVersion: String? = null,
    val hasUpdateAvailable: UpdateStatus = UpdateStatus.Unknown,
    val apiUpdateStatus: UpdateStatus = UpdateStatus.Unknown,
    val overseerUpdateStatus: UpdateStatus = UpdateStatus.Unknown,
    val drafts: Map<IniFile, IniDraft> = emptyMap(),
) {
    fun draft(file: IniFile): IniDraft? {
        val current = if (file == IniFile.GAME) server?.game else server?.gameUserSettings
        return drafts[file]?.takeIf { it.base == current }
    }

    /** The first config file that cannot be read, with the reason. */
    fun iniError(): String? = IniFile.entries.firstNotNullOfOrNull { draft(it)?.error }

    fun isDirty() = server != initialServer || iniError() != null

    fun isValid() = server?.canBeSaved == true

    fun canSave() = isValid() && isDirty() && iniError() == null
}
