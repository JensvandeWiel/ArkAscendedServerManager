package eu.wynq.arkascendedservermanager.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.rotaros.rui.components.Textarea

private const val MIN_LINES = 3
private const val MAX_LINES = 10

@Composable
fun FormTextarea(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    error: Boolean = false,
    readOnly: Boolean = false,
    enabled: Boolean = true,
) {
    Textarea(
        value = value,
        onValueChange = onValueChange,
        label = label,
        modifier = modifier.optionSearchAnchor(label).fillMaxWidth(),
        hint = hint,
        error = fieldError(error, hint),
        enabled = enabled,
        readOnly = readOnly,
        minLines = MIN_LINES,
        maxLines = MAX_LINES,
        resizable = false,
    )
}
