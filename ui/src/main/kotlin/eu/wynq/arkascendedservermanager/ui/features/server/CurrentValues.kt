package eu.wynq.arkascendedservermanager.ui.features.server

import eu.wynq.arkascendedservermanager.appapi.catalogue.Field
import eu.wynq.arkascendedservermanager.appapi.catalogue.settingCatalogue
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.ui.features.server.search.OptionSearchEntry

private val fieldsByName: Map<Pair<String, String>, Field> by lazy {
    settingCatalogue
        .flatMap { page -> page.sections.flatMap { it.fields }.map { (page.category.name to it.label) to it } }
        .toMap()
}

private fun fieldOf(entry: OptionSearchEntry): Field? =
    fieldsByName[entry.tab.name to entry.label].takeIf { entry.group == null }

/** What a search result is set to, for options whose value says something on one line. */
internal fun currentValues(server: Server?): (OptionSearchEntry) -> String? =
    { entry ->
        val field = fieldOf(entry)
        if (server == null || field == null) {
            null
        } else {
            when (val value = field.setting.get(server)) {
                is Boolean -> if (value != ((field as? Field.Toggle)?.inverted == true)) "on" else "off"
                is Number -> value.toString()
                else -> null
            }
        }
    }

/** Whether a search result is set to something other than ARK's default. */
internal fun changedSettings(server: Server?): (OptionSearchEntry) -> Boolean =
    { entry -> server != null && fieldOf(entry)?.setting?.isChanged(server) == true }
