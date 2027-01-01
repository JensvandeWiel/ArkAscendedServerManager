package eu.wynq.arkascendedservermanager.ui.features.server

import eu.wynq.arkascendedservermanager.appapi.ServerConfigUiSchemaDto
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.server.ServerOptionAccess
import eu.wynq.arkascendedservermanager.ui.features.server.search.OptionSearchEntry

/** What a search result is set to, for options whose value says something on one line. */
internal fun currentValues(
    server: Server?,
    schema: ServerConfigUiSchemaDto,
): (OptionSearchEntry) -> String? {
    val fields =
        schema.tabs
            .flatMap { tab -> tab.sections.flatMap { it.fields }.map { (tab.id to it.label) to it } }
            .toMap()
    return { entry ->
        val field = fields[entry.tab.name to entry.label].takeIf { entry.group == null }
        if (server == null || field == null) {
            null
        } else {
            when (val value = ServerOptionAccess.readValue(server, field.file, field.section, field.field)) {
                is Boolean -> if (value != field.invertValue) "on" else "off"
                is Number -> value.toString()
                else -> null
            }
        }
    }
}
