package eu.wynq.arkascendedservermanager.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import com.rotaros.rui.theme.RuiTheme
import com.rotaros.rui.theme.ScrollbarVisibility
import com.rotaros.rui.theme.darkColors
import com.rotaros.rui.theme.lightColors
import com.rotaros.rui.theme.oklch

/** Periwinkle, AASM's accent: a soft violet-blue, darker in light mode so it stays readable. */
private val PERIWINKLE_DARK = oklch(0.78f, 0.085f, 275f)
private val PERIWINKLE_LIGHT = oklch(0.48f, 0.12f, 275f)

/** rui's colors with AASM's accent. The text on the accent is rui's own for each mode. */
@Composable
fun AasmTheme(
    dark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val base = if (dark) darkColors() else lightColors()
    val accent = if (dark) PERIWINKLE_DARK else PERIWINKLE_LIGHT
    RuiTheme(
        colors = base.copy(accent = accent, accentDecor = accent),
        scrollbars = ScrollbarVisibility.Always,
        content = content,
    )
}
