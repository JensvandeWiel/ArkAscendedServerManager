package eu.wynq.arkascendedservermanager.ui.features.automation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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
import arkascendedservermanager.ui.generated.resources.automation_states
import arkascendedservermanager.ui.generated.resources.automation_steps
import arkascendedservermanager.ui.generated.resources.automation_trigger_daily
import arkascendedservermanager.ui.generated.resources.automation_trigger_every
import arkascendedservermanager.ui.generated.resources.automation_trigger_state
import arkascendedservermanager.ui.generated.resources.automation_warning_minutes
import arkascendedservermanager.ui.generated.resources.automation_webhook
import arkascendedservermanager.ui.generated.resources.automation_when
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.Card
import com.rotaros.rui.components.Dialog
import com.rotaros.rui.components.Heading
import com.rotaros.rui.components.HeadingScale
import com.rotaros.rui.components.IconButton
import com.rotaros.rui.components.Input
import com.rotaros.rui.components.Menu
import com.rotaros.rui.components.NumberInput
import com.rotaros.rui.components.Option
import com.rotaros.rui.components.Select
import com.rotaros.rui.components.Switch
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
import eu.wynq.arkascendedservermanager.ui.features.server.powerEventStates
import eu.wynq.arkascendedservermanager.ui.helpers.getPowerStateLabel
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

private const val WIDTH = 36f
private const val NUMBER_WIDTH = 12f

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
    scope: Scope,
    original: Automation?,
    onSave: (Automation) -> Unit,
    onClose: () -> Unit,
) {
    val defaults =
        DefaultMessages(
            clock = stringResource(Res.string.automation_discord_clock_default),
            state = stringResource(Res.string.automation_discord_default),
        )
    var draft by remember(original?.id) { mutableStateOf(AutomationDraft.of(original, defaults)) }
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
                    onSave(draft.toAutomation(scope, original))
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
            TriggerFields(draft, defaults) { draft = it }
            StepFields(draft.steps) { draft = draft.copy(steps = it) }
            DiscordFields(draft) { draft = it }
        }
    }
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
    val remove = stringResource(Res.string.automation_remove_step)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        Heading(stringResource(Res.string.automation_steps), scale = HeadingScale.Sm)
        steps.forEachIndexed { index, step ->
            // A card keeps a step and its value together; beside the name the value's label put it out of line.
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("${index + 1}. ${stringResource(step.label)}", Modifier.weight(1f), scale = TextScale.Sm)
                    IconButton(
                        RuiIcons.X,
                        remove,
                        { onChange(steps.filterIndexed { position, _ -> position != index }) },
                        size = ControlSize.Sm,
                    )
                }
                StepValue(step) { changed -> onChange(steps.toMutableList().also { it[index] = changed }) }
            }
        }
        Menu(
            trigger = { Button(add, it::toggle, variant = ButtonVariant.Outline, size = ControlSize.Sm) },
        ) {
            stepChoices.forEach { choice -> MenuItem(stringResource(choice.label), { onChange(steps + choice) }) }
        }
    }
}

@Composable
private fun StepValue(
    step: Step,
    onChange: (Step) -> Unit,
) {
    val warning = stringResource(Res.string.automation_warning_minutes)
    when (step) {
        is Step.Stop -> Count(step.warningMinutes, warning) { onChange(step.copy(warningMinutes = it)) }
        is Step.Restart -> Count(step.warningMinutes, warning) { onChange(step.copy(warningMinutes = it)) }
        is Step.Backup ->
            Count(step.kept, stringResource(Res.string.automation_kept)) {
                onChange(step.copy(kept = it.coerceAtLeast(1)))
            }
        is Step.Wait ->
            Count(step.seconds, stringResource(Res.string.automation_seconds)) { onChange(step.copy(seconds = it)) }
        is Step.Broadcast ->
            Input(
                step.message,
                { onChange(step.copy(message = it)) },
                stringResource(Res.string.automation_message),
                Modifier.fillMaxWidth(),
                size = ControlSize.Sm,
            )
        Step.Start, Step.SaveWorld -> Unit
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
    onChange: (Int) -> Unit,
) {
    NumberInput(
        value.toDouble(),
        { onChange(it?.toInt() ?: 0) },
        label,
        Modifier.width(rem(NUMBER_WIDTH)),
        min = 0.0,
    )
}
