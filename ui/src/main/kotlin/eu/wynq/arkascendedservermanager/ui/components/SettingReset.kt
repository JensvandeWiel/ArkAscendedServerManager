package eu.wynq.arkascendedservermanager.ui.components

import androidx.compose.runtime.compositionLocalOf

/** Offered under a setting that differs from its default. */
data class SettingReset(
    val label: String,
    val reset: () -> Unit,
)

val LocalSettingReset = compositionLocalOf<SettingReset?> { null }
