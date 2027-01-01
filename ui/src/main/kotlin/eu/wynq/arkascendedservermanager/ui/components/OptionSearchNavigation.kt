package eu.wynq.arkascendedservermanager.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.dp
import com.rotaros.rui.theme.RuiTheme
import kotlinx.coroutines.delay

class OptionSearchNavigation(
    val scrollState: ScrollState = ScrollState(0),
) {
    var targetLabel: String? by mutableStateOf(null)
        private set
    var targetTabName: String? by mutableStateOf(null)
        private set
    var targetToken: Int by mutableIntStateOf(0)
        private set
    var viewportTop: Int by mutableIntStateOf(0)

    /** Disambiguates labels repeated across stat groups; null for ordinary options. */
    var targetGroup: String? by mutableStateOf(null)
        private set

    /** Last token an anchor scrolled to, so recomposed lazy items do not scroll again. */
    var anchoredToken: Int = 0

    /** Last token whose control was given focus, for the same reason. */
    var focusedToken: Int = 0

    fun select(
        tabName: String,
        label: String,
        group: String? = null,
    ) {
        targetLabel = label
        targetGroup = group
        targetTabName = tabName
        targetToken += 1
    }

    fun clear() {
        targetLabel = null
        targetGroup = null
        targetTabName = null
    }
}

/** Key of an option within a tab's lazy-list index. */
fun searchKey(
    label: String,
    group: String? = null,
): String = if (group == null) label else "$group/$label"

private const val ANCHOR_TOP_MARGIN_PX = 24

val LocalOptionSearchNavigation = compositionLocalOf<OptionSearchNavigation?> { null }

/** Group of the option being composed, matched against [OptionSearchNavigation.targetGroup]. */
val LocalOptionSearchGroup = compositionLocalOf<String?> { null }

/** Scrollable that hosts the current options, when it is not [OptionSearchNavigation.scrollState]. */
val LocalOptionSearchScrollable = compositionLocalOf<ScrollableState?> { null }

@Composable
fun optionScrollState(): ScrollState = LocalOptionSearchNavigation.current?.scrollState ?: remember { ScrollState(0) }

/**
 * Attaches a scroll target and highlight border to a form field when its label is
 * the currently selected search result.
 */
@Composable
fun Modifier.optionSearchAnchor(label: String?): Modifier {
    val navigation = LocalOptionSearchNavigation.current ?: return this
    if (label == null || navigation.targetLabel != label) return this

    if (navigation.targetGroup != null && navigation.targetGroup != LocalOptionSearchGroup.current) return this

    val scrollable = LocalOptionSearchScrollable.current ?: navigation.scrollState
    var lastY by remember { mutableIntStateOf(0) }

    LaunchedEffect(navigation.targetToken, lastY > 0, navigation.viewportTop > 0) {
        if (lastY > 0 && navigation.viewportTop > 0 && navigation.anchoredToken != navigation.targetToken) {
            // Let the target tab finish layout before scrolling.
            delay(40)
            navigation.anchoredToken = navigation.targetToken
            scrollable.animateScrollBy((lastY - navigation.viewportTop - ANCHOR_TOP_MARGIN_PX).toFloat())
        }
    }

    return this
        .onGloballyPositioned { lastY = it.positionInRoot().y.toInt() }
        .border(
            width = 1.5.dp,
            color = RuiTheme.colors.accent,
            shape = RoundedCornerShape(4.dp),
        )
}

/** Long enough to be scrolled to, and for the window to have focus again after the search dialog closed. */
private const val FOCUS_DELAY_MS = 250L

/** Gives the control of the setting that was gone to the focus, so it can be changed straight away. */
@Composable
fun Modifier.optionSearchFocus(label: String?): Modifier {
    val navigation = LocalOptionSearchNavigation.current
    val group = LocalOptionSearchGroup.current
    val target =
        navigation?.takeIf {
            label != null && it.targetLabel == label && (it.targetGroup == null || it.targetGroup == group)
        } ?: return this

    val requester = remember { FocusRequester() }
    LaunchedEffect(target.targetToken) {
        if (target.focusedToken != target.targetToken) {
            delay(FOCUS_DELAY_MS)
            target.focusedToken = target.targetToken
            requester.requestFocus()
        }
    }
    return focusRequester(requester).focusGroup()
}
