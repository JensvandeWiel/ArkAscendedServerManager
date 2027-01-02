package eu.wynq.arkascendedservermanager.appapi.catalogue

import eu.wynq.arkascendedservermanager.appapi.PowerState
import eu.wynq.arkascendedservermanager.appapi.model.Server

/** The settings pages that are built from the catalogue. */
enum class SettingCategory {
    GENERAL,
    TRANSFERS,
    MANAGEMENT,
    ENVIRONMENT,
    RULES,
    PLAYER,
    DINO_SETTINGS,
    STRUCTURES_AND_ITEMS,
    ADMIN_AND_SECURITY,
    ADVANCED_AND_LAUNCH,
    CHAT_AND_HUD,
}

data class CategorySettings(
    val category: SettingCategory,
    val sections: List<SettingSection>,
)

data class SettingSection(
    val id: String,
    val header: String? = null,
    val fields: List<Field>,
)

data class Stat(
    val index: Int,
    val label: String,
    val hint: String? = null,
    val default: Float = 1.0f,
)

/** How one setting is edited. */
sealed interface Field {
    val setting: Setting<*>
    val label: String
    val hint: String?

    /** Whether the other settings of [Server] let this one count. */
    val enabledWhen: ((Server) -> Boolean)?

    data class Toggle(
        override val setting: Setting<Boolean>,
        override val label: String,
        override val hint: String? = null,
        /** The page says the opposite of what is stored, such as "Diseases" for `PreventDiseases`. */
        val inverted: Boolean = false,
        override val enabledWhen: ((Server) -> Boolean)? = null,
    ) : Field

    data class IntSlider(
        override val setting: Setting<Int>,
        override val label: String,
        override val hint: String? = null,
        val min: Int = 0,
        val max: Int = 100,
        val steps: Int = 0,
        val manualInput: Boolean = false,
        val outsideRange: Boolean = false,
        override val enabledWhen: ((Server) -> Boolean)? = null,
    ) : Field

    data class FloatSlider(
        override val setting: Setting<Float>,
        override val label: String,
        override val hint: String? = null,
        val min: Float = 0.0f,
        val max: Float = 10.0f,
        val steps: Int = 0,
        val manualInput: Boolean = false,
        val outsideRange: Boolean = false,
        override val enabledWhen: ((Server) -> Boolean)? = null,
    ) : Field

    /** A number that can be left unset, turned on by a switch of its own and then shown by an [UnsetSlider]. */
    data class UnsetSwitch(
        override val setting: Setting<Float?>,
        override val label: String,
        override val hint: String? = null,
        val turnedOnAs: Float,
        override val enabledWhen: ((Server) -> Boolean)? = null,
    ) : Field

    data class UnsetSlider(
        override val setting: Setting<Float?>,
        override val label: String,
        override val hint: String? = null,
        val turnedOnAs: Float,
        val min: Float,
        val max: Float,
        val manualInput: Boolean = false,
        val outsideRange: Boolean = false,
        override val enabledWhen: ((Server) -> Boolean)? = null,
    ) : Field

    data class OptionalInt(
        override val setting: Setting<Int?>,
        override val label: String,
        override val hint: String? = null,
        val turnedOnAs: Int,
        val min: Int = 0,
        val max: Int = 100,
        val manualInput: Boolean = false,
        val outsideRange: Boolean = false,
        override val enabledWhen: ((Server) -> Boolean)? = null,
    ) : Field

    /** Text that is unset while empty. */
    data class Text(
        override val setting: Setting<String?>,
        override val label: String,
        override val hint: String? = null,
        val multiline: Boolean = false,
        /** Drops spaces around what is typed, for values that end up on the launch line. */
        val trimmed: Boolean = false,
        override val enabledWhen: ((Server) -> Boolean)? = null,
    ) : Field

    /** Text that is always there. */
    data class PlainText(
        override val setting: Setting<String>,
        override val label: String,
        override val hint: String? = null,
        val multiline: Boolean = false,
        override val enabledWhen: ((Server) -> Boolean)? = null,
    ) : Field

    /** One of [options], or none. */
    data class Choice(
        override val setting: Setting<String?>,
        override val label: String,
        override val hint: String? = null,
        val options: List<String>,
        override val enabledWhen: ((Server) -> Boolean)? = null,
    ) : Field

    /** Text turned on by a switch. */
    data class OptionalText(
        override val setting: Setting<String?>,
        override val label: String,
        override val hint: String? = null,
        val turnedOnAs: String,
        override val enabledWhen: ((Server) -> Boolean)? = null,
    ) : Field

    /** Numeric ids separated by commas. */
    data class IdList(
        override val setting: Setting<List<String>>,
        override val label: String,
        override val hint: String? = null,
        override val enabledWhen: ((Server) -> Boolean)? = null,
    ) : Field

    /** The multipliers per survivor or creature stat, or none of them. */
    data class Stats(
        override val setting: Setting<Map<Int, Float>?>,
        override val label: String,
        override val hint: String? = null,
        val stats: List<Stat>,
        val turnedOnAs: Map<Int, Float>,
        val min: Float = 0.01f,
        val max: Float = 25.0f,
        override val enabledWhen: ((Server) -> Boolean)? = null,
    ) : Field

    /** Which power states are reported. */
    data class PowerEvents(
        override val setting: Setting<Set<PowerState>>,
        override val label: String,
        override val hint: String? = null,
        override val enabledWhen: ((Server) -> Boolean)? = null,
    ) : Field
}
