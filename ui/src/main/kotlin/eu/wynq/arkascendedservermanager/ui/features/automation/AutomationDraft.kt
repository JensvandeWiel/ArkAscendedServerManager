package eu.wynq.arkascendedservermanager.ui.features.automation

import eu.wynq.arkascendedservermanager.appapi.PowerState
import eu.wynq.arkascendedservermanager.appapi.jobs.Automation
import eu.wynq.arkascendedservermanager.appapi.jobs.Notification
import eu.wynq.arkascendedservermanager.appapi.jobs.Scope
import eu.wynq.arkascendedservermanager.appapi.jobs.Step
import eu.wynq.arkascendedservermanager.appapi.jobs.Trigger
import eu.wynq.arkascendedservermanager.appapi.jobs.scopeFor
import eu.wynq.arkascendedservermanager.appapi.jobs.targets
import eu.wynq.arkascendedservermanager.appapi.model.Server
import eu.wynq.arkascendedservermanager.appapi.support.isValidUrl
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

private const val DEFAULT_MINUTES = 60
private const val DEFAULT_HOUR = 4

internal enum class TriggerKind { EVERY, DAILY, STATE }

/** The messages suggested for an automation on the clock and for one on a server's state. */
internal data class DefaultMessages(
    val clock: String,
    val state: String,
) {
    fun of(kind: TriggerKind) = if (kind == TriggerKind.STATE) state else clock
}

/** An automation while it is edited: every trigger keeps its own values while another is picked. */
internal data class AutomationDraft(
    val name: String = "",
    /** The ids of the servers it runs on. */
    val servers: Set<String> = emptySet(),
    val kind: TriggerKind = TriggerKind.EVERY,
    val minutes: Int = DEFAULT_MINUTES,
    val hour: Int = DEFAULT_HOUR,
    val minute: Int = 0,
    val states: Set<PowerState> = setOf(PowerState.Crashed),
    val steps: List<Step> = emptyList(),
    val discord: Boolean = false,
    val webhookUrl: String = "",
    val message: String = "",
) {
    private val trigger: Trigger
        get() =
            when (kind) {
                TriggerKind.EVERY -> Trigger.Every(minutes)
                TriggerKind.DAILY -> Trigger.Daily(hour, minute)
                TriggerKind.STATE -> Trigger.ServerState(states)
            }

    // A message nobody changed follows what sets the automation off.
    fun withKind(
        next: TriggerKind,
        defaults: DefaultMessages,
    ): AutomationDraft {
        val suggested = message == defaults.clock || message == defaults.state
        return copy(kind = next, message = if (suggested) defaults.of(next) else message)
    }

    val isValid: Boolean
        get() {
            val does = steps.isNotEmpty() || discord
            val posts = !discord || webhookUrl.isValidUrl() && message.isNotBlank()
            val runs =
                when (kind) {
                    TriggerKind.EVERY -> minutes > 0
                    TriggerKind.DAILY -> hour in 0..23 && minute in 0..59
                    TriggerKind.STATE -> states.isNotEmpty()
                }
            return name.isNotBlank() && servers.isNotEmpty() && does && posts && runs
        }

    @OptIn(ExperimentalUuidApi::class)
    fun toAutomation(
        page: Scope,
        all: Collection<Server>,
        original: Automation?,
    ): Automation {
        // Servers that were not touched leave the scope as it was.
        val scope =
            original?.scope?.takeIf { it.targets(all) == servers } ?: scopeFor(servers, original?.scope ?: page, all)
        return Automation(
            id = original?.id ?: Uuid.random().toString(),
            name = name.trim(),
            scope = scope,
            trigger = trigger,
            steps = steps,
            notification = Notification(webhookUrl.trim(), message).takeIf { discord },
            enabled = original?.enabled ?: true,
            lastRunMillis = original?.lastRunMillis ?: 0,
        )
    }

    companion object {
        fun of(
            automation: Automation?,
            defaults: DefaultMessages,
            picked: Set<String>,
        ): AutomationDraft {
            val empty = AutomationDraft(servers = picked, message = defaults.clock)
            if (automation == null) return empty
            val base =
                empty.copy(
                    name = automation.name,
                    steps = automation.steps,
                    discord = automation.notification != null,
                    webhookUrl = automation.notification?.webhookUrl.orEmpty(),
                    message = automation.notification?.message ?: defaults.clock,
                )
            val draft =
                when (val trigger = automation.trigger) {
                    is Trigger.Every -> base.copy(kind = TriggerKind.EVERY, minutes = trigger.minutes)
                    is Trigger.Daily ->
                        base.copy(
                            kind = TriggerKind.DAILY,
                            hour = trigger.hour,
                            minute = trigger.minute,
                        )
                    is Trigger.ServerState -> base.copy(kind = TriggerKind.STATE, states = trigger.states)
                }
            return if (automation.notification == null) draft.copy(message = defaults.of(draft.kind)) else draft
        }
    }
}
