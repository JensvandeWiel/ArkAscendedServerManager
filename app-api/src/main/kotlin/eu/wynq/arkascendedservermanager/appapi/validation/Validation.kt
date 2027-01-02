package eu.wynq.arkascendedservermanager.appapi.validation

import eu.wynq.arkascendedservermanager.appapi.model.Server
import kotlin.reflect.KProperty1

enum class Severity {
    /** The server would not start, or an entry would be written broken. Blocks saving. */
    ERROR,

    /** Outside what ARK documents. Shown, and saved as it is. */
    WARNING,
}

/** A setting, named by the property that holds it, that breaks a rule. */
data class Issue(
    val property: KProperty1<*, *>,
    val severity: Severity,
)

/** Everything that is wrong with this server. */
fun Server.issues(): List<Issue> =
    serverRules.broken(this) +
        administrationRules.broken(settings.administration) +
        sessionSettingsRules.broken(gameUserSettings.sessionSettings) +
        messageOfTheDayRules.broken(gameUserSettings.messageOfTheDay) +
        serverSettingsRules.broken(gameUserSettings.serverSettings) +
        shooterGameModeRules.broken(game.shooterGameMode)

val List<Issue>.errors: List<Issue> get() = filter { it.severity == Severity.ERROR }

val Server.canBeSaved: Boolean get() = issues().errors.isEmpty()

internal class Rule<T>(
    val property: KProperty1<T, *>,
    val severity: Severity,
    val holds: (T) -> Boolean,
)

internal fun <T, V> required(
    property: KProperty1<T, V>,
    holds: (V) -> Boolean,
) = Rule<T>(property, Severity.ERROR) { holds(property.get(it)) }

internal fun <T, V> expected(
    property: KProperty1<T, V>,
    holds: (V) -> Boolean,
) = Rule<T>(property, Severity.WARNING) { holds(property.get(it)) }

private fun <T> List<Rule<T>>.broken(target: T): List<Issue> =
    filterNot { it.holds(target) }.map { Issue(it.property, it.severity) }
