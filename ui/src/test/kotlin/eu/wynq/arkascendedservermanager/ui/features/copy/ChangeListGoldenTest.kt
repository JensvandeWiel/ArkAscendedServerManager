@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.copy

import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.server.Settings
import eu.wynq.arkascendedservermanager.appapi.support.ConfigCodec
import eu.wynq.arkascendedservermanager.appcore.ResourceServerConfigUiService
import eu.wynq.arkascendedservermanager.ui.features.clusters.settingId
import eu.wynq.arkascendedservermanager.ui.features.clusters.shareableSettings
import eu.wynq.arkascendedservermanager.ui.features.server.serverChanges
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** Pins which settings are listed, on which page and under which name, for a configuration with everything changed. */
class ChangeListGoldenTest {
    private fun server(golden: String): Server {
        // The INI files pinned by the config golden test in :core.
        val folder = File("../core/src/test/resources/golden/$golden")
        return Server(
            id = Uuid.parse("00000000-0000-0000-0000-000000000001"),
            profileName = golden,
            installationLocation = "C:\\$golden",
            // The launch line has no place for the manager's own switches, so one is set here.
            settings =
                Settings.fromStartupScriptString(folder.resolve("startup.bat").readText()).let {
                    it.copy(administration = it.administration.copy(restartAfterCrash = golden == "changed"))
                },
            gameUserSettings =
                ConfigCodec.deserializeGameUserSettings(folder.resolve("GameUserSettings.ini").readText()).getOrThrow(),
            game = ConfigCodec.deserializeGame(folder.resolve("Game.ini").readText()).getOrThrow(),
        )
    }

    private val defaults = server("default")
    private val changed = server("changed")

    @Test
    fun `changes, copy items and shareable settings`() {
        assertGolden(
            "changes.txt",
            serverChanges(defaults, changed).map {
                "${it.settingId} | ${it.name} = ${it.old ?: it.oldCount} -> ${it.new ?: it.newCount}"
            },
        )
        assertGolden(
            "copy-items.txt",
            copyItems(changed, listOf(defaults), ResourceServerConfigUiService.schema).map {
                "${it.id} | ${it.tab} | ${it.label} | identity=${it.identity} | inverted=${it.inverted}"
            },
        )
        assertGolden(
            "shareable.txt",
            shareableSettings(
                listOf(changed, defaults),
            ).map { "${it.settingId} | ${it.name} = ${it.new ?: it.newCount}" },
        )
    }

    private fun assertGolden(
        name: String,
        actual: List<String>,
    ) {
        val file = File("src/test/resources/golden/$name")
        if (!file.exists()) {
            file.parentFile.mkdirs()
            file.writeText(actual.joinToString("\n", postfix = "\n"))
            error("Wrote the missing golden file $file; review it and run again")
        }
        assertEquals(file.readLines(), actual, "$name changed")
    }
}
