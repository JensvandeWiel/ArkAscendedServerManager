package eu.wynq.arkascendedservermanager.ui.components

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.jewel.ui.component.GroupHeader
import org.jetbrains.jewel.ui.component.VerticallyScrollableContainer
import org.jetbrains.jewel.ui.component.scrollbarContentSafePadding

/**
 * Lazy-composed, scrollable option list for server configuration tabs.
 * Only visible items are composed, measured, and allocate slider/text state.
 */
@Composable
fun LazyOptionList(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(end = scrollbarContentSafePadding(), bottom = 4.dp),
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(6.dp),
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

    VerticallyScrollableContainer(
        scrollState = listState,
        modifier = modifier.fillMaxSize(),
    ) {
        CompositionLocalProvider(LocalOptionSearchScrollable provides listState) {
            LazyColumn(
                state = listState,
                contentPadding = contentPadding,
                verticalArrangement = verticalArrangement,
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
        GroupHeader(stringResource(titleRes))
    }
}

/** Emits a literal section header as a single lazy list item. */
fun LazyListScope.optionHeaderText(
    title: String,
    key: String = title,
) {
    item(key = "header:$key", contentType = "header") {
        GroupHeader(title)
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

/** Metadata descriptor for a single ARK 12-stat multiplier row. */
data class StatMultiplierSpec(
    val index: Int,
    val labelRes: StringResource,
    val hintRes: StringResource,
)

private val DEFAULT_STAT_MULTIPLIER_RANGE: ClosedFloatingPointRange<Float> = 0.01f..25.0f

/**
 * Reusable lazy 12-stat multiplier section (used for Dino Wild/Tamed/Add/Affinity
 * and Player Base/Per-Level stat tables).
 */
fun LazyListScope.statMultiplierSection(
    keyPrefix: String,
    headerRes: StringResource? = null,
    toggleLabelRes: StringResource,
    toggleHintRes: StringResource,
    stats: List<StatMultiplierSpec>,
    values: Map<Int, Float>?,
    defaults: Map<Int, Float>,
    valueRange: ClosedFloatingPointRange<Float> = DEFAULT_STAT_MULTIPLIER_RANGE,
    onToggle: (Boolean) -> Unit,
    onStatChange: (statIndex: Int, newValue: Float) -> Unit,
) {
    if (headerRes != null) {
        optionHeader(headerRes, key = "$keyPrefix:header")
    }
    optionRow(key = "$keyPrefix:toggle", contentType = "checkbox_header") {
        CheckboxSectionHeader(
            checked = values != null,
            onCheckedChange = onToggle,
            label = stringResource(toggleLabelRes),
            hint = stringResource(toggleHintRes),
        )
    }
    items(
        count = stats.size,
        key = { idx -> "$keyPrefix:stat:${stats[idx].index}" },
        contentType = { "float_slider" },
    ) { idx ->
        val spec = stats[idx]
        FormFloatSliderField(
            value = values?.get(spec.index) ?: defaults[spec.index] ?: 1.0f,
            onValueChange = { newVal -> onStatChange(spec.index, newVal) },
            label = stringResource(spec.labelRes),
            hint = stringResource(spec.hintRes),
            valueRange = valueRange,
            showManualInput = true,
            allowOutsideRange = true,
            enabled = values != null,
        )
    }
}
