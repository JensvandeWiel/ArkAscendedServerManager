package eu.wynq.arkascendedservermanager.appapi

import kotlinx.serialization.Serializable

/**
 * Canonical, transport-agnostic JSON UI schema for server configuration tabs,
 * sections, and option controls. Shared by Desktop Compose and future WebUI clients.
 */
@Serializable
data class ServerConfigUiSchemaDto(
    val version: Int = 1,
    val tabs: List<ServerTabSchemaDto>,
)

@Serializable
enum class TabRendererDto {
    SCHEMA,
    CUSTOM,
}

@Serializable
data class ServerTabSchemaDto(
    val id: String,
    val label: String,
    val renderer: TabRendererDto,
    val sections: List<ServerSectionSchemaDto> = emptyList(),
)

@Serializable
data class ServerSectionSchemaDto(
    val id: String,
    val header: String? = null,
    val toggle: OptionUiFieldDto? = null,
    val fields: List<OptionUiFieldDto> = emptyList(),
)

@Serializable
enum class OptionWidgetDto {
    CHECKBOX,
    CHECKBOX_HEADER,
    INT_SLIDER,
    FLOAT_SLIDER,
    OPTIONAL_INT_SLIDER,
    TEXT,
    OPTIONAL_TEXT,
    NULLABLE_TEXT,
    TEXTAREA,
    STRING_LIST,
    STAT_GROUP,
    POWER_STATE_EVENTS,
}

@Serializable
data class OptionUiFieldDto(
    val id: String,
    val file: String,
    val section: String,
    val field: String,
    val key: String? = null,
    val widget: OptionWidgetDto,
    val label: String,
    val hint: String? = null,
    val defaultValue: String? = null,
    val min: Float? = null,
    val max: Float? = null,
    val steps: Int = 0,
    val showManualInput: Boolean = false,
    val allowOutsideRange: Boolean = false,
    val labelPosition: String = "Inline",
    val enabledWhenField: String? = null,
    val enabledWhenSection: String? = null,
    val enabledWhenFile: String? = null,
    val enabledWhenNotNull: Boolean = false,
    val invertEnabled: Boolean = false,
    val invertValue: Boolean = false,
    val validator: String? = null,
    val unsure: Boolean = false,
    val stats: List<StatUiFieldDto> = emptyList(),
)

@Serializable
data class StatUiFieldDto(
    val index: Int,
    val label: String,
    val hint: String? = null,
    val defaultValue: Float = 1.0f,
)
