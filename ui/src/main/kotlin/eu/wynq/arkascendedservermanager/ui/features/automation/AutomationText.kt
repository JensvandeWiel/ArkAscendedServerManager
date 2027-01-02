package eu.wynq.arkascendedservermanager.ui.features.automation

import androidx.compose.runtime.Composable
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.automation_daily_summary
import arkascendedservermanager.ui.generated.resources.automation_discord_summary
import arkascendedservermanager.ui.generated.resources.automation_every_summary
import arkascendedservermanager.ui.generated.resources.automation_state_summary
import arkascendedservermanager.ui.generated.resources.automation_step_backup
import arkascendedservermanager.ui.generated.resources.automation_step_broadcast
import arkascendedservermanager.ui.generated.resources.automation_step_restart
import arkascendedservermanager.ui.generated.resources.automation_step_save
import arkascendedservermanager.ui.generated.resources.automation_step_start
import arkascendedservermanager.ui.generated.resources.automation_step_stop
import arkascendedservermanager.ui.generated.resources.automation_step_update
import arkascendedservermanager.ui.generated.resources.automation_step_wait
import eu.wynq.arkascendedservermanager.appapi.jobs.Automation
import eu.wynq.arkascendedservermanager.appapi.jobs.Step
import eu.wynq.arkascendedservermanager.appapi.jobs.Trigger
import eu.wynq.arkascendedservermanager.ui.helpers.getPowerStateLabel
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import java.util.Locale

internal val Step.label: StringResource
    get() =
        when (this) {
            Step.Start -> Res.string.automation_step_start
            is Step.Stop -> Res.string.automation_step_stop
            is Step.Restart -> if (update) Res.string.automation_step_update else Res.string.automation_step_restart
            Step.SaveWorld -> Res.string.automation_step_save
            is Step.Backup -> Res.string.automation_step_backup
            is Step.Broadcast -> Res.string.automation_step_broadcast
            is Step.Wait -> Res.string.automation_step_wait
        }

internal fun clockTime(
    hour: Int,
    minute: Int,
): String = String.format(Locale.ROOT, "%02d:%02d", hour, minute)

/** One line that says when an automation runs and what it does. */
@Composable
internal fun summary(automation: Automation): String {
    val trigger =
        when (val trigger = automation.trigger) {
            is Trigger.Every -> stringResource(Res.string.automation_every_summary, trigger.minutes)
            is Trigger.Daily ->
                stringResource(Res.string.automation_daily_summary, clockTime(trigger.hour, trigger.minute))
            is Trigger.ServerState ->
                stringResource(
                    Res.string.automation_state_summary,
                    trigger.states.map { getPowerStateLabel(it) }.joinToString(),
                )
        }
    val steps = automation.steps.map { stringResource(it.label) }
    val discord = automation.notification?.let { stringResource(Res.string.automation_discord_summary) }
    return "$trigger: ${(steps + listOfNotNull(discord)).joinToString()}"
}
