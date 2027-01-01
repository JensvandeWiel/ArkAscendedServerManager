@file:OptIn(ExperimentalUuidApi::class)

package eu.wynq.arkascendedservermanager.ui.features.server

import eu.wynq.arkascendedservermanager.appapi.ini.Game
import eu.wynq.arkascendedservermanager.appapi.ini.GameUserSettings
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.server.ServerOptionAccess
import eu.wynq.arkascendedservermanager.appapi.server.Settings
import eu.wynq.arkascendedservermanager.appcore.ResourceServerConfigUiService
import eu.wynq.arkascendedservermanager.ui.features.server.search.OptionSearchEntry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class ChangedOptionsTest {
    private val world = ResourceServerConfigUiService.schema.tabs.first { it.id == "ENVIRONMENT" }
    private val server =
        Server(
            id = Uuid.random(),
            profileName = "Test",
            installationLocation = "C:\\ark",
            settings = Settings(),
            gameUserSettings = GameUserSettings(),
            game = Game(),
        )

    @Test
    fun `changed only keeps the options that differ from their default`() {
        val taming =
            world.sections
                .first()
                .fields
                .first()
        val edited = ServerOptionAccess.writeValue(server, taming.file, taming.section, taming.field, 3f)

        val ids = changedFieldIds(edited, listOf(world))

        assertEquals(setOf(taming.id), ids)
        assertEquals(
            listOf(taming.id),
            world
                .onlyFields(ids)
                .sections
                .flatMap { it.fields }
                .map { it.id },
        )
        assertEquals(emptySet(), changedFieldIds(server, listOf(world)))
    }

    @Test
    fun `a search knows which settings were changed`() {
        val taming =
            world.sections
                .first()
                .fields
                .first()
        val edited = ServerOptionAccess.writeValue(server, taming.file, taming.section, taming.field, 3f)
        val changed = changedSettings(edited, ResourceServerConfigUiService.schema)

        assertTrue(changed(OptionSearchEntry(ServerDetailsTab.ENVIRONMENT, taming.label)))
        assertFalse(
            changed(
                OptionSearchEntry(
                    ServerDetailsTab.ENVIRONMENT,
                    world.sections
                        .first()
                        .fields[1]
                        .label,
                ),
            ),
        )
    }
}
