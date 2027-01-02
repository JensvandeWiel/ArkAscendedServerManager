package eu.wynq.arkascendedservermanager.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import com.rotaros.rui.components.ScrollArea
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Lazy-composed, scrollable option list for server configuration tabs.
 * Only visible items are composed, measured, and allocate slider/text state.
 */
@Composable
fun LazyOptionList(
    modifier: Modifier = Modifier,
    searchIndex: Map<String, Int> = emptyMap(),
    content: LazyListScope.() -> Unit,
) {
    val listState = rememberLazyListState()
    val navigation = LocalOptionSearchNavigation.current

    if (navigation != null) {
        LaunchedEffect(navigation.targetToken, searchIndex) {
            val label = navigation.targetLabel ?: return@LaunchedEffect
            searchIndex[searchKey(label, navigation.targetGroup)]?.let { listState.scrollToItem(it) }
        }
    }

    ScrollArea(listState, modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalOptionSearchScrollable provides listState) {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(end = Spacing.medium, bottom = Spacing.extraSmall),
                modifier = Modifier.fillMaxSize(),
                content = content,
            )
        }
    }
}

/** Emits a section header as a single lazy list item. */
fun LazyListScope.optionHeader(
    titleRes: StringResource,
    key: String = titleRes.key,
) {
    item(key = "header:$key", contentType = "header") {
        SectionHeader(stringResource(titleRes))
    }
}

/** Emits a literal section header as a single lazy list item. */
fun LazyListScope.optionHeaderText(
    title: String,
    key: String = title,
) {
    item(key = "header:$key", contentType = "header") {
        SectionHeader(title)
    }
}

/** Emits an individual option row as a lazy list item with a stable key and content type. */
fun LazyListScope.optionRow(
    key: String,
    contentType: String = "option",
    content: @Composable LazyItemScope.() -> Unit,
) {
    item(key = key, contentType = contentType, content = content)
}
