package eu.wynq.arkascendedservermanager.ui.features.server.general

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.server_details_active_map_mod_hint
import arkascendedservermanager.ui.generated.resources.server_details_active_map_mod_label
import arkascendedservermanager.ui.generated.resources.server_details_difficulty_offset_hint
import arkascendedservermanager.ui.generated.resources.server_details_difficulty_offset_label
import arkascendedservermanager.ui.generated.resources.server_details_group_map_and_mods
import arkascendedservermanager.ui.generated.resources.server_details_map_hint
import arkascendedservermanager.ui.generated.resources.server_details_map_label
import arkascendedservermanager.ui.generated.resources.server_details_map_type_label
import arkascendedservermanager.ui.generated.resources.server_details_map_type_modded
import arkascendedservermanager.ui.generated.resources.server_details_map_type_official
import arkascendedservermanager.ui.generated.resources.server_details_mods_add
import arkascendedservermanager.ui.generated.resources.server_details_mods_add_label
import arkascendedservermanager.ui.generated.resources.server_details_mods_down
import arkascendedservermanager.ui.generated.resources.server_details_mods_empty
import arkascendedservermanager.ui.generated.resources.server_details_mods_hint
import arkascendedservermanager.ui.generated.resources.server_details_mods_label
import arkascendedservermanager.ui.generated.resources.server_details_mods_order
import arkascendedservermanager.ui.generated.resources.server_details_mods_remove
import arkascendedservermanager.ui.generated.resources.server_details_mods_up
import arkascendedservermanager.ui.generated.resources.server_details_official_map_hint
import arkascendedservermanager.ui.generated.resources.server_details_official_map_label
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonGroup
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.IconButton
import com.rotaros.rui.components.Input
import com.rotaros.rui.components.InputGroup
import com.rotaros.rui.components.ItemList
import com.rotaros.rui.components.ListItem
import com.rotaros.rui.components.Option
import com.rotaros.rui.components.SegmentedControl
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.TextVariant
import com.rotaros.rui.icons.RuiIcons
import com.rotaros.rui.theme.ControlSize
import eu.wynq.arkascendedservermanager.ui.components.FormFloatSliderField
import eu.wynq.arkascendedservermanager.ui.components.FormSelectField
import eu.wynq.arkascendedservermanager.ui.components.FormTextField
import eu.wynq.arkascendedservermanager.ui.components.SectionHeader
import eu.wynq.arkascendedservermanager.ui.components.SettingRow
import eu.wynq.arkascendedservermanager.ui.components.optionSearchAnchor
import eu.wynq.arkascendedservermanager.ui.features.server.ServerComponent
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

private val officialAsaMaps =
    listOf(
        "TheIsland_WP",
        "ScorchedEarth_WP",
        "TheCenter_WP",
        "Aberration_WP",
        "Extinction_WP",
        "Ragnarok_WP",
        "Valguero_WP",
        "Genesis_WP",
        "Astraeos_WP",
        "LostColony_WP",
        "BobsMissions_WP",
    )

@Composable
fun MapAndModsSection(component: ServerComponent) {
    val server =
        component.model
            .subscribeAsState()
            .value.server ?: return

    SectionHeader(stringResource(Res.string.server_details_group_map_and_mods))
    MapFields(component)
    FormFloatSliderField(
        value = server.gameUserSettings.serverSettings.difficultyOffset,
        onValueChange = { next ->
            component.updateServerGameUserSettings {
                it.copy(serverSettings = it.serverSettings.copy(difficultyOffset = next))
            }
        },
        label = stringResource(Res.string.server_details_difficulty_offset_label),
        hint = stringResource(Res.string.server_details_difficulty_offset_hint),
        valueRange = 0.01f..10.0f,
        allowOutsideRange = true,
        showManualInput = true,
    )
    ModList(component)
}

@Composable
private fun MapFields(component: ServerComponent) {
    val server =
        component.model
            .subscribeAsState()
            .value.server ?: return
    val map = server.settings.administration.map
    val mapMod = server.gameUserSettings.serverSettings.activeMapMod
    var modded by remember(server.id) { mutableStateOf(map !in officialAsaMaps || mapMod != null) }
    val typeLabel = stringResource(Res.string.server_details_map_type_label)
    val setMap = { next: String -> component.updateServerAdministrationSettings { it.copy(map = next) } }
    val setMapMod = { next: Int? ->
        component.updateServerGameUserSettings {
            it.copy(serverSettings = it.serverSettings.copy(activeMapMod = next))
        }
    }

    SettingRow(typeLabel) {
        SegmentedControl(
            listOf(
                Option(false, stringResource(Res.string.server_details_map_type_official)),
                Option(true, stringResource(Res.string.server_details_map_type_modded)),
            ),
            modded,
            { next ->
                modded = next
                if (!next) {
                    setMapMod(null)
                    if (map !in officialAsaMaps) setMap(officialAsaMaps.first())
                }
            },
            typeLabel,
            hideLabel = true,
            size = ControlSize.Sm,
        )
    }
    if (!modded) {
        FormSelectField(
            value = map,
            onValueChange = { next -> next?.let(setMap) },
            options = officialAsaMaps,
            optionLabel = { it.orEmpty() },
            label = stringResource(Res.string.server_details_official_map_label),
            hint = stringResource(Res.string.server_details_official_map_hint),
            allowNone = false,
        )
    } else {
        FormTextField(
            value = map,
            onValueChange = setMap,
            label = stringResource(Res.string.server_details_map_label),
            hint = stringResource(Res.string.server_details_map_hint),
            error = !server.settings.administration.validateMap(),
        )
        FormTextField(
            value = mapMod?.toString().orEmpty(),
            onValueChange = { next -> setMapMod(next.trim().toIntOrNull()?.takeIf { it > 0 }) },
            label = stringResource(Res.string.server_details_active_map_mod_label),
            hint = stringResource(Res.string.server_details_active_map_mod_hint),
            error = !server.gameUserSettings.serverSettings.validateActiveMapMod(),
        )
    }
}

/** The mods in order of priority; `-mods=` on the launch line follows this list. */
@Composable
private fun ModList(component: ServerComponent) {
    val server =
        component.model
            .subscribeAsState()
            .value.server ?: return
    val mods = server.gameUserSettings.serverSettings.activeMods
    val label = stringResource(Res.string.server_details_mods_label)
    val setMods = { next: List<Int> ->
        component.updateServerGameUserSettings {
            it.copy(serverSettings = it.serverSettings.copy(activeMods = next))
        }
    }

    Column(Modifier.optionSearchAnchor(label), verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        SectionHeader(label)
        Text(stringResource(Res.string.server_details_mods_hint), variant = TextVariant.Muted)
        if (mods.isEmpty()) {
            Text(stringResource(Res.string.server_details_mods_empty), variant = TextVariant.Muted)
        } else {
            ItemList(label) {
                mods.forEachIndexed { index, mod ->
                    ModRow(mods, index, mod, setMods)
                }
            }
        }
        AddMod { added -> setMods((mods + added).distinct()) }
    }
}

@Composable
private fun ModRow(
    mods: List<Int>,
    index: Int,
    mod: Int,
    setMods: (List<Int>) -> Unit,
) {
    val order = stringResource(Res.string.server_details_mods_order)
    val up = stringResource(Res.string.server_details_mods_up)
    val down = stringResource(Res.string.server_details_mods_down)
    val remove = stringResource(Res.string.server_details_mods_remove)

    fun move(by: Int) = setMods(mods.toMutableList().apply { add(index + by, removeAt(index)) })

    ListItem(
        title = mod.toString(),
        divider = index < mods.lastIndex,
        start = { Text("${index + 1}", variant = TextVariant.Muted) },
        end = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.small),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ButtonGroup(order, variant = ButtonVariant.Outline, size = ControlSize.Sm) {
                    IconButton(
                        RuiIcons.ArrowUp,
                        up,
                        { move(-1) },
                        variant = ButtonVariant.Outline,
                        enabled = index > 0,
                    )
                    IconButton(
                        RuiIcons.ArrowDown,
                        down,
                        { move(1) },
                        variant = ButtonVariant.Outline,
                        enabled = index < mods.lastIndex,
                    )
                }
                IconButton(RuiIcons.X, remove, { setMods(mods - mod) }, size = ControlSize.Sm)
            }
        },
    )
}

@Composable
private fun AddMod(onAdd: (List<Int>) -> Unit) {
    var text by remember { mutableStateOf("") }
    val label = stringResource(Res.string.server_details_mods_add_label)
    val ids = text.split(',', ' ', '\n').mapNotNull { it.trim().toIntOrNull() }.filter { it > 0 }

    InputGroup(label, hideLabel = true) {
        Input(
            value = text,
            onValueChange = { text = it },
            label = label,
            modifier = Modifier.weight(1f),
            hideLabel = true,
            placeholder = label,
            size = ControlSize.Sm,
        )
        Button(
            stringResource(Res.string.server_details_mods_add),
            {
                onAdd(ids)
                text = ""
            },
            variant = ButtonVariant.Outline,
            size = ControlSize.Sm,
            enabled = ids.isNotEmpty(),
        )
    }
}
