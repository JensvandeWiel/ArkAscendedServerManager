package eu.wynq.arkascendedservermanager.ui.features.server

/**
 * One value that differs between the saved and the edited server. [file] is null for settings of the manager itself,
 * and [key] finds the value again to revert it. For keys that repeat, [oldCount] and [newCount] say how many entries
 * there are instead of the values.
 */
data class ServerChange(
    val file: String?,
    val name: String,
    val old: String?,
    val new: String?,
    val key: String,
    val oldCount: Int? = null,
    val newCount: Int? = null,
)
