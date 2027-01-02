package eu.wynq.arkascendedservermanager.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import eu.wynq.arkascendedservermanager.appapi.validation.Issue
import eu.wynq.arkascendedservermanager.appapi.validation.Severity
import kotlin.reflect.KProperty1

/** What is wrong with the server being edited. */
val LocalIssues = compositionLocalOf { emptyList<Issue>() }

/** Set where the setting in this place has a value outside what ARK documents. */
val LocalSettingWarning = compositionLocalOf { false }

/** The field of the settings [matches] picks: told whether it blocks saving, and marked when it is only unusual. */
@Composable
fun Validated(
    matches: (KProperty1<*, *>) -> Boolean,
    content: @Composable (error: Boolean) -> Unit,
) {
    val worst = LocalIssues.current.filter { matches(it.property) }.minOfOrNull { it.severity }
    CompositionLocalProvider(LocalSettingWarning provides (worst == Severity.WARNING)) {
        content(worst == Severity.ERROR)
    }
}

@Composable
fun Validated(
    property: KProperty1<*, *>,
    content: @Composable (error: Boolean) -> Unit,
) = Validated({ it == property }, content)
