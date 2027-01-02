package eu.wynq.arkascendedservermanager.ui.features.console

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.console_dino_basics
import arkascendedservermanager.ui.generated.resources.console_dino_colors
import arkascendedservermanager.ui.generated.resources.console_dino_colors_hint
import arkascendedservermanager.ui.generated.resources.console_dino_creature
import arkascendedservermanager.ui.generated.resources.console_dino_custom
import arkascendedservermanager.ui.generated.resources.console_dino_exact
import arkascendedservermanager.ui.generated.resources.console_dino_exact_warning
import arkascendedservermanager.ui.generated.resources.console_dino_imprint
import arkascendedservermanager.ui.generated.resources.console_dino_imprint_section
import arkascendedservermanager.ui.generated.resources.console_dino_imprinter
import arkascendedservermanager.ui.generated.resources.console_dino_imprinter_id
import arkascendedservermanager.ui.generated.resources.console_dino_incomplete
import arkascendedservermanager.ui.generated.resources.console_dino_level
import arkascendedservermanager.ui.generated.resources.console_dino_name
import arkascendedservermanager.ui.generated.resources.console_dino_natural
import arkascendedservermanager.ui.generated.resources.console_dino_neutered
import arkascendedservermanager.ui.generated.resources.console_dino_note
import arkascendedservermanager.ui.generated.resources.console_dino_quick
import arkascendedservermanager.ui.generated.resources.console_dino_region
import arkascendedservermanager.ui.generated.resources.console_dino_saddle
import arkascendedservermanager.ui.generated.resources.console_dino_saddle_quality
import arkascendedservermanager.ui.generated.resources.console_dino_set_colors
import arkascendedservermanager.ui.generated.resources.console_dino_set_tamed
import arkascendedservermanager.ui.generated.resources.console_dino_set_wild
import arkascendedservermanager.ui.generated.resources.console_dino_stats
import arkascendedservermanager.ui.generated.resources.console_dino_tamed
import arkascendedservermanager.ui.generated.resources.console_dino_wild
import arkascendedservermanager.ui.generated.resources.console_dino_wild_level
import arkascendedservermanager.ui.generated.resources.console_dino_wild_off_hint
import arkascendedservermanager.ui.generated.resources.console_item_placeholder
import arkascendedservermanager.ui.generated.resources.console_stat_crafting
import arkascendedservermanager.ui.generated.resources.console_stat_food
import arkascendedservermanager.ui.generated.resources.console_stat_health
import arkascendedservermanager.ui.generated.resources.console_stat_melee
import arkascendedservermanager.ui.generated.resources.console_stat_oxygen
import arkascendedservermanager.ui.generated.resources.console_stat_speed
import arkascendedservermanager.ui.generated.resources.console_stat_stamina
import arkascendedservermanager.ui.generated.resources.console_stat_weight
import com.rotaros.rui.components.Accordion
import com.rotaros.rui.components.AccordionSection
import com.rotaros.rui.components.Badge
import com.rotaros.rui.components.CodeBlock
import com.rotaros.rui.components.Input
import com.rotaros.rui.components.NumberInput
import com.rotaros.rui.components.ScrollArea
import com.rotaros.rui.components.Switch
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.TextScale
import com.rotaros.rui.components.TextVariant
import com.rotaros.rui.theme.rem
import eu.wynq.arkascendedservermanager.appapi.rcon.DinoSpec
import eu.wynq.arkascendedservermanager.appapi.rcon.DinoStat
import eu.wynq.arkascendedservermanager.ui.components.ClassNameCell
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

private const val STAT_NAME_WIDTH = 9f
private const val NUMBER_WIDTH = 9f

private val statTitles =
    mapOf(
        DinoStat.HEALTH to Res.string.console_stat_health,
        DinoStat.STAMINA to Res.string.console_stat_stamina,
        DinoStat.OXYGEN to Res.string.console_stat_oxygen,
        DinoStat.FOOD to Res.string.console_stat_food,
        DinoStat.WEIGHT to Res.string.console_stat_weight,
        DinoStat.MELEE to Res.string.console_stat_melee,
        DinoStat.SPEED to Res.string.console_stat_speed,
        DinoStat.CRAFTING to Res.string.console_stat_crafting,
    )

private const val BASICS = "basics"
private const val STATS = "stats"
private const val IMPRINT = "imprint"
private const val COLORS = "colors"

/** Builds the command for a tamed creature, to paste into the in-game console. */
@Composable
internal fun DinosTab(console: ConsoleController) {
    val spec by console.dino.collectAsState()
    val change: (DinoSpec) -> Unit = { console.dino.value = it }

    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(Spacing.medium)) {
        ScrollArea(Modifier.weight(1f).fillMaxHeight()) {
            Form(console, spec, change)
        }
        ScrollArea(Modifier.weight(1f).fillMaxHeight()) {
            Commands(spec)
        }
    }
}

@Composable
private fun Form(
    console: ConsoleController,
    spec: DinoSpec,
    change: (DinoSpec) -> Unit,
) {
    var open by remember { mutableStateOf(setOf(BASICS)) }
    val level = stringResource(Res.string.console_dino_level, spec.level)
    val custom = stringResource(Res.string.console_dino_custom)
    val natural = stringResource(Res.string.console_dino_natural)

    Accordion(
        listOf(
            AccordionSection(BASICS, stringResource(Res.string.console_dino_basics)) {
                Creature(console, spec, change)
            },
            AccordionSection(STATS, stringResource(Res.string.console_dino_stats), end = { Badge(level) }) {
                Stats(spec, change)
            },
            AccordionSection(IMPRINT, stringResource(Res.string.console_dino_imprint_section)) {
                Imprint(spec, change)
            },
            AccordionSection(
                COLORS,
                stringResource(Res.string.console_dino_colors),
                end = { Badge(if (spec.setsColors) custom else natural) },
            ) { Colors(spec, change) },
        ),
        open,
        { open = it },
        Modifier.padding(end = Spacing.medium, bottom = Spacing.medium),
        multiple = true,
    )
}

@Composable
private fun Creature(
    console: ConsoleController,
    spec: DinoSpec,
    change: (DinoSpec) -> Unit,
) {
    val creatures = remember { console.catalog.creatures.filter { it.blueprint != null } }
    val saddles =
        remember { console.catalog.items.filter { it.blueprint != null && it.className.contains("Saddle") } }
    val placeholder = stringResource(Res.string.console_item_placeholder)

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        val creature = stringResource(Res.string.console_dino_creature)
        Text(creature)
        ClassNameCell(
            value = spec.blueprint,
            onValueChange = { change(spec.copy(blueprint = it)) },
            entries = creatures,
            entryValue = { it.blueprint ?: it.className },
            title = creature,
            placeholder = placeholder,
        )
        val saddle = stringResource(Res.string.console_dino_saddle)
        Text(saddle)
        ClassNameCell(
            value = spec.saddle,
            onValueChange = { change(spec.copy(saddle = it)) },
            entries = saddles,
            entryValue = { it.blueprint ?: it.className },
            title = saddle,
            placeholder = placeholder,
        )
        WholeNumber(spec.saddleQuality, stringResource(Res.string.console_dino_saddle_quality)) {
            change(spec.copy(saddleQuality = it))
        }
        Input(spec.name, { change(spec.copy(name = it)) }, stringResource(Res.string.console_dino_name))
        Switch(
            spec.neutered,
            { change(spec.copy(neutered = it)) },
            stringResource(Res.string.console_dino_neutered),
        )
    }
}

@Composable
private fun WholeNumber(
    value: Int,
    label: String,
    modifier: Modifier = Modifier,
    hideLabel: Boolean = false,
    max: Int = Int.MAX_VALUE,
    onChange: (Int) -> Unit,
) {
    NumberInput(
        value.toDouble(),
        { onChange(it?.toInt() ?: 0) },
        label,
        modifier,
        hideLabel = hideLabel,
        min = 0.0,
        max = max.toDouble(),
    )
}

@Composable
private fun Stats(
    spec: DinoSpec,
    change: (DinoSpec) -> Unit,
) {
    val wild = stringResource(Res.string.console_dino_wild)
    val tamed = stringResource(Res.string.console_dino_tamed)

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.extraSmall)) {
        Switch(
            spec.setsWildStats,
            { change(spec.copy(setsWildStats = it)) },
            stringResource(Res.string.console_dino_set_wild),
        )
        Switch(
            spec.setsTamedStats,
            { change(spec.copy(setsTamedStats = it)) },
            stringResource(Res.string.console_dino_set_tamed),
        )
        if (!spec.setsWildStats) {
            WholeNumber(spec.wildLevel, stringResource(Res.string.console_dino_wild_level)) {
                change(spec.copy(wildLevel = it.coerceAtLeast(1)))
            }
            Text(
                stringResource(Res.string.console_dino_wild_off_hint),
                variant = TextVariant.Muted,
                scale = TextScale.Sm,
            )
        }
        if (spec.setsWildStats || spec.setsTamedStats) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
                Text("", Modifier.width(rem(STAT_NAME_WIDTH)))
                if (spec.setsWildStats) {
                    Text(wild, Modifier.width(rem(NUMBER_WIDTH)), variant = TextVariant.Muted, scale = TextScale.Sm)
                }
                if (spec.setsTamedStats) {
                    Text(tamed, Modifier.width(rem(NUMBER_WIDTH)), variant = TextVariant.Muted, scale = TextScale.Sm)
                }
            }
            DinoStat.entries.forEach { stat -> StatRow(spec, stat, change) }
        }
    }
}

@Composable
private fun StatRow(
    spec: DinoSpec,
    stat: DinoStat,
    change: (DinoSpec) -> Unit,
) {
    val title = stringResource(statTitles.getValue(stat))
    val wild = stringResource(Res.string.console_dino_wild)
    val tamed = stringResource(Res.string.console_dino_tamed)
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, Modifier.width(rem(STAT_NAME_WIDTH)))
        if (spec.setsWildStats) {
            WholeNumber(
                spec.wild[stat] ?: 0,
                "$title $wild",
                Modifier.width(rem(NUMBER_WIDTH)),
                hideLabel = true,
            ) { change(spec.copy(wild = spec.wild + (stat to it))) }
        }
        if (spec.setsTamedStats) {
            WholeNumber(
                spec.tamed[stat] ?: 0,
                "$title $tamed",
                Modifier.width(rem(NUMBER_WIDTH)),
                hideLabel = true,
            ) { change(spec.copy(tamed = spec.tamed + (stat to it))) }
        }
    }
}

@Composable
private fun Imprint(
    spec: DinoSpec,
    change: (DinoSpec) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        Input(
            spec.imprinter,
            { change(spec.copy(imprinter = it)) },
            stringResource(Res.string.console_dino_imprinter),
        )
        Input(
            if (spec.imprinterId == 0L) "" else spec.imprinterId.toString(),
            { text -> change(spec.copy(imprinterId = text.filter { it.isDigit() }.toLongOrNull() ?: 0)) },
            stringResource(Res.string.console_dino_imprinter_id),
        )
        WholeNumber(spec.imprintPercent, stringResource(Res.string.console_dino_imprint), max = 100) {
            change(spec.copy(imprintPercent = it))
        }
    }
}

@Composable
private fun Colors(
    spec: DinoSpec,
    change: (DinoSpec) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        Switch(
            spec.setsColors,
            { change(spec.copy(setsColors = it)) },
            stringResource(Res.string.console_dino_set_colors),
        )
        Text(
            stringResource(Res.string.console_dino_colors_hint),
            variant = TextVariant.Muted,
            scale = TextScale.Sm,
        )
        if (!spec.setsColors) return@Column
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.small),
            verticalArrangement = Arrangement.spacedBy(Spacing.small),
        ) {
            spec.colors.forEachIndexed { region, color ->
                WholeNumber(
                    color,
                    stringResource(Res.string.console_dino_region, region),
                    Modifier.width(rem(NUMBER_WIDTH)),
                ) { value -> change(spec.copy(colors = spec.colors.toMutableList().also { it[region] = value })) }
            }
        }
    }
}

@Composable
private fun Commands(spec: DinoSpec) {
    Column(
        Modifier.fillMaxWidth().padding(end = Spacing.medium, bottom = Spacing.medium),
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
    ) {
        Text(stringResource(Res.string.console_dino_note), variant = TextVariant.Muted, scale = TextScale.Sm)
        if (!spec.isComplete) {
            Text(stringResource(Res.string.console_dino_incomplete))
            return@Column
        }
        val className =
            spec.blueprint
                .trim()
                .trim('\'', '"')
                .substringAfterLast('.')
                .removeSuffix("_C") + "_C"
        if (spec.isCustom) {
            CodeBlock(spec.spawnExactCommand(), stringResource(Res.string.console_dino_exact))
            Text(
                stringResource(Res.string.console_dino_exact_warning),
                variant = TextVariant.Muted,
                scale = TextScale.Sm,
            )
        }
        CodeBlock(spec.quickSummonCommand(className), stringResource(Res.string.console_dino_quick))
    }
}
