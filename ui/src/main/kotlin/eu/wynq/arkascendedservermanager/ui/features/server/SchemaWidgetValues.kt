package eu.wynq.arkascendedservermanager.ui.features.server

import eu.wynq.arkascendedservermanager.appapi.OptionUiFieldDto
import eu.wynq.arkascendedservermanager.core.managers.PowerState

/** Power states offered by the POWER_STATE_EVENTS widget, two per row. */
internal val powerEventStates: List<PowerState> = PowerState.entries.filter { it != PowerState.Unknown }

internal const val POWER_STATES_PER_ROW = 2

private const val DEFAULT_OPTIONAL_FLOAT = 8.0f

private fun isValuePresenceToggle(
    field: OptionUiFieldDto,
    raw: Any?,
): Boolean = field.enabledWhenNotNull || raw == null || raw is Number

internal fun isCheckboxHeaderChecked(
    field: OptionUiFieldDto,
    raw: Any?,
): Boolean {
    val enabled = if (isValuePresenceToggle(field, raw)) raw != null else raw as? Boolean ?: false
    return if (field.invertValue) !enabled else enabled
}

internal fun nextCheckboxHeaderValue(
    field: OptionUiFieldDto,
    raw: Any?,
    next: Boolean,
): Any? {
    val enabled = if (field.invertValue) !next else next
    if (!isValuePresenceToggle(field, raw)) return enabled
    return if (enabled) field.defaultValue?.toFloatOrNull() ?: DEFAULT_OPTIONAL_FLOAT else null
}

internal fun floatSliderValue(
    field: OptionUiFieldDto,
    raw: Any?,
    fallback: Float,
): Float = (raw as? Number)?.toFloat() ?: field.defaultValue?.toFloatOrNull() ?: fallback

internal fun optionalIntDefault(
    field: OptionUiFieldDto,
    modelDefault: Any?,
    fallback: Int,
): Int = (modelDefault as? Number)?.toInt() ?: field.defaultValue?.toIntOrNull() ?: fallback

internal fun optionalTextDefault(
    field: OptionUiFieldDto,
    modelDefault: Any?,
): String = modelDefault as? String ?: field.defaultValue.orEmpty()

/** STRING_LIST options hold numeric mod IDs; anything else is discarded. */
internal fun parseStringList(input: String): List<String> =
    input
        .split(',')
        .map { it.trim() }
        .filter { it.isNotEmpty() && it.all(Char::isDigit) }
