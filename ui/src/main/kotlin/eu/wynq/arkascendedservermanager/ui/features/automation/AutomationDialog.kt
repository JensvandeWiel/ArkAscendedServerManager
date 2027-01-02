package eu.wynq.arkascendedservermanager.ui.features.automation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.action_cancel
import arkascendedservermanager.ui.generated.resources.automation_add_step
import arkascendedservermanager.ui.generated.resources.automation_discord
import arkascendedservermanager.ui.generated.resources.automation_discord_clock_default
import arkascendedservermanager.ui.generated.resources.automation_discord_clock_hint
import arkascendedservermanager.ui.generated.resources.automation_discord_default
import arkascendedservermanager.ui.generated.resources.automation_discord_hint
import arkascendedservermanager.ui.generated.resources.automation_edit
import arkascendedservermanager.ui.generated.resources.automation_hour
import arkascendedservermanager.ui.generated.resources.automation_kept
import arkascendedservermanager.ui.generated.resources.automation_message
import arkascendedservermanager.ui.generated.resources.automation_minute
import arkascendedservermanager.ui.generated.resources.automation_minutes
import arkascendedservermanager.ui.generated.resources.automation_name
import arkascendedservermanager.ui.generated.resources.automation_new
import arkascendedservermanager.ui.generated.resources.automation_remove_step
import arkascendedservermanager.ui.generated.resources.automation_save
import arkascendedservermanager.ui.generated.resources.automation_seconds
import arkascendedservermanager.ui.generated.resources.automation_servers
import arkascendedservermanager.ui.generated.resources.automation_servers_hint
import arkascendedservermanager.ui.generated.resources.automation_states
import arkascendedservermanager.ui.generated.resources.automation_step
import arkascendedservermanager.ui.generated.resources.automation_steps
import arkascendedservermanager.ui.generated.resources.automation_trigger_daily
import arkascendedservermanager.ui.generated.resources.automation_trigger_every
import arkascendedservermanager.ui.generated.resources.automation_trigger_state
import arkascendedservermanager.ui.generated.resources.automation_value
import arkascendedservermanager.ui.generated.resources.automation_warning_minutes
import arkascendedservermanager.ui.generated.resources.automation_webhook
import arkascendedservermanager.ui.generated.resources.automation_when
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.Dialog
import com.rotaros.rui.components.Heading
import com.rotaros.rui.components.HeadingScale
import com.rotaros.rui.components.IconButton
import com.rotaros.rui.components.Input
import com.rotaros.rui.components.Menu
import com.rotaros.rui.components.MultiCombobox
import com.rotaros.rui.components.NumberInput
import com.rotaros.rui.components.Option
import com.rotaros.rui.components.Select
import com.rotaros.rui.components.Switch
import com.rotaros.rui.components.Table
import com.rotaros.rui.components.TableColumn
import com.rotaros.rui.components.TableRow
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.TextScale
import com.rotaros.rui.components.TextVariant
import com.rotaros.rui.components.ToggleGroup
import com.rotaros.rui.icons.RuiIcons
import com.rotaros.rui.theme.ControlSize
import com.rotaros.rui.theme.rem
import eu.wynq.arkascendedservermanager.appapi.jobs.Automation
import eu.wynq.arkascendedservermanager.appapi.jobs.DEFAULT_BACKUPS_KEPT
import eu.wynq.arkascendedservermanager.appapi.jobs.Scope
import eu.wynq.arkascendedservermanager.appapi.jobs.Step
import eu.wynq.arkascendedservermanager.appapi.jobs.targets
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.ui.features.server.powerEventStates
import eu.wynq.arkascendedservermanager.ui.helpers.getPowerStateLabel
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.ExperimentalUuidApi

private const val WIDTH = 36f
private const val NUMBER_WIDTH = 12f
private const val STEP_WEIGHT = 1.2f
private const val VALUE_WEIGHT = 1.4f
private const val REMOVE_WEIGHT = 0.3f

/** The steps that can be added, each with the values it starts with. */
private val stepChoices =
    listOf(
        Step.Start,
        Step.Stop(warningMinutes = 5),
        Step.Restart(warningMinutes = 10),
        Step.Restart(warningMinutes = 10, update = true),
        Step.SaveWorld,
        Step.Backup(DEFAULT_BACKUPS_KEPT),
        Step.Broadcast("Server message"),
        Step.Wait(seconds = 30),
    )

@Composable
internal fun AutomationDialog(
    page: Scope,
    servers: List<Server>,
    original: Automation?,
    onSave: (Automation) -> Unit,
    onClose: () -> Unit,
) {
    val defaults =
        DefaultMessages(
            clock = stringResource(Res.string.automation_discord_clock_default),
            state = stringResource(Res.string.automation_discord_default),
        )
    val picked = (original?.scope ?: page).targets(servers)
    var draft by remember(original?.id) { mutableStateOf(AutomationDraft.of(original, defaults, picked)) }
    val cancel = stringResource(Res.string.action_cancel)
    val save = stringResource(Res.string.automation_save)
    val title = if (original == null) Res.string.automation_new else Res.string.automation_edit

    Dialog(
        open = true,
        onClose = onClose,
        title = stringResource(title),
        maxWidth = rem(WIDTH),
        actions = {
            Button(cancel, onClose, variant = ButtonVariant.Outline)
            Button(
                save,
                {
                    onSave(draft.toAutomation(page, servers, original))
                    onClose()
                },
                variant = ButtonVariant.Accent,
                enabled = draft.isValid,
            )
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.medium)) {
            Input(
                draft.name,
                { draft = draft.copy(name = it) },
                stringResource(Res.string.automation_name),
                Modifier.fillMaxWidth(),
            )
            ServerFields(draft.servers, servers) { draft = draft.copy(servers = it) }
            TriggerFields(draft, defaults) { draft = it }
            StepFields(draft.steps) { draft = draft.copy(steps = it) }
            DiscordFields(draft) { draft = it }
        }
    }
}

@OptIn(ExperimentalUuidApi::class)
@Composable
private fun ServerFields(
    picked: Set<String>,
    servers: List<Server>,
    onChange: (Set<String>) -> Unit,
) {
    MultiCombobox(
        servers.map { Option(it.id.toString(), it.profileName) },
        picked,
        onChange,
        stringResource(Res.string.automation_servers),
        Modifier.fillMaxWidth(),
        hint = stringResource(Res.string.automation_servers_hint),
    )
}

@Composable
private fun TriggerFields(
    draft: AutomationDraft,
    defaults: DefaultMessages,
    onChange: (AutomationDraft) -> Unit,
) {
    val kinds =
        listOf(
            Option(TriggerKind.EVERY, stringResource(Res.string.automation_trigger_every)),
            Option(TriggerKind.DAILY, stringResource(Res.string.automation_trigger_daily)),
            Option(TriggerKind.STATE, stringResource(Res.string.automation_trigger_state)),
        )
    Select(
        kinds,
        draft.kind,
        { onChange(draft.withKind(it, defaults)) },
        stringResource(Res.string.automation_when),
        Modifier.fillMaxWidth(),
    )
    when (draft.kind) {
        TriggerKind.EVERY ->
            Count(draft.minutes, stringResource(Res.string.automation_minutes)) { onChange(draft.copy(minutes = it)) }
        TriggerKind.DAILY ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.medium)) {
                Count(draft.hour, stringResource(Res.string.automation_hour)) { onChange(draft.copy(hour = it)) }
                Count(draft.minute, stringResource(Res.string.automation_minute)) { onChange(draft.copy(minute = it)) }
            }
        TriggerKind.STATE ->
            ToggleGroup(
                powerEventStates.map { Option(it, getPowerStateLabel(it)) },
                draft.states,
                { onChange(draft.copy(states = it)) },
                stringResource(Res.string.automation_states),
            )
    }
}

@Composable
private fun StepFields(
    steps: List<Step>,
    onChange: (List<Step>) -> Unit,
) {
    val add = stringResource(Res.string.automation_add_step)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        Heading(stringResource(Res.string.automation_steps), scale = HeadingScale.Sm)
        if (steps.isNotEmpty()) StepTable(steps, onChange)
        Menu(
            trigger = { Button(add, it::toggle, variant = ButtonVariant.Outline, size = ControlSize.Sm) },
        ) {
            stepChoices.forEach { choice -> MenuItem(stringResource(choice.label), { onChange(steps + choice) }) }
        }
    }
}

@Composable
private fun StepTable(
    steps: List<Step>,
    onChange: (List<Step>) -> Unit,
) {
    val remove = stringResource(Res.string.automation_remove_step)
    val columns =
        listOf(
            TableColumn(stringResource(Res.string.automation_step), STEP_WEIGHT),
            TableColumn(stringResource(Res.string.automation_value), VALUE_WEIGHT),
            TableColumn("", REMOVE_WEIGHT, numeric = true),
        )
    Table(stringResource(Res.string.automation_steps), columns) {
        steps.forEachIndexed { index, step ->
            val name = "${index + 1}. ${stringResource(step.label)}"
            val unit = step.valueLabel?.let { stringResource(it) }
            TableRow {
                TableCell {
                    Column(Modifier.padding(start = Spacing.medium)) {
                        Text(name, scale = TextScale.Sm)
                        if (unit != null) Text(unit, variant = TextVariant.Muted, scale = TextScale.Sm)
                    }
                }
                TableCell {
                    StepValue(step, unit.orEmpty()) { changed ->
                        onChange(steps.toMutableList().also { it[index] = changed })
                    }
                }
                TableCell {
                    IconButton(
                        RuiIcons.X,
                        remove,
                        { onChange(steps.filterIndexed { position, _ -> position != index }) },
                        size = ControlSize.Sm,
                    )
                }
            }
        }
    }
}

private val Step.valueLabel: StringResource?
    get() =
        when (this) {
            is Step.Stop, is Step.Restart -> Res.string.automation_warning_minutes
            is Step.Backup -> Res.string.automation_kept
            is Step.Wait -> Res.string.automation_seconds
            is Step.Broadcast -> Res.string.automation_message
            Step.Start, Step.SaveWorld, is Step.Restore -> null
        }

// The row names the value, so the field's own label is only read out.
@Composable
private fun StepValue(
    step: Step,
    label: String,
    onChange: (Step) -> Unit,
) {
    when (step) {
        is Step.Stop -> Count(step.warningMinutes, label, true) { onChange(step.copy(warningMinutes = it)) }
        is Step.Restart -> Count(step.warningMinutes, label, true) { onChange(step.copy(warningMinutes = it)) }
        is Step.Backup -> Count(step.kept, label, true) { onChange(step.copy(kept = it.coerceAtLeast(1))) }
        is Step.Wait -> Count(step.seconds, label, true) { onChange(step.copy(seconds = it)) }
        is Step.Broadcast ->
            Input(
                step.message,
                { onChange(step.copy(message = it)) },
                label,
                Modifier.fillMaxWidth(),
                size = ControlSize.Sm,
                hideLabel = true,
            )
        Step.Start, Step.SaveWorld, is Step.Restore -> Unit
    }
}

@Composable
private fun DiscordFields(
    draft: AutomationDraft,
    onChange: (AutomationDraft) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        Switch(draft.discord, { onChange(draft.copy(discord = it)) }, stringResource(Res.string.automation_discord))
        if (draft.discord) {
            Input(
                draft.webhookUrl,
                { onChange(draft.copy(webhookUrl = it)) },
                stringResource(Res.string.automation_webhook),
                Modifier.fillMaxWidth(),
            )
            Input(
                draft.message,
                { onChange(draft.copy(message = it)) },
                stringResource(Res.string.automation_message),
                Modifier.fillMaxWidth(),
            )
            val state = draft.kind == TriggerKind.STATE
            Text(
                stringResource(
                    if (state) Res.string.automation_discord_hint else Res.string.automation_discord_clock_hint,
                ),
                variant = TextVariant.Muted,
                scale = TextScale.Sm,
            )
        }
    }
}

@Composable
private fun Count(
    value: Int,
    label: String,
    hideLabel: Boolean = false,
    onChange: (Int) -> Unit,
) {
    NumberInput(
        value.toDouble(),
        { onChange(it?.toInt() ?: 0) },
        label,
        Modifier.width(rem(NUMBER_WIDTH)),
        hideLabel = hideLabel,
        min = 0.0,
    )
}
