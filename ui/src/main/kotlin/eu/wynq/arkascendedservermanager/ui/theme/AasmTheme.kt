package eu.wynq.arkascendedservermanager.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.rotaros.rui.theme.RuiTheme
import com.rotaros.rui.theme.ScrollbarVisibility
import com.rotaros.rui.theme.darkColors
import com.rotaros.rui.theme.lightColors

private val AASM_BLUE = Color(0xFF3574F0)

/** rui's colors with AASM's blue accent, and white on it as AASM has always had. */
@Composable
fun AasmTheme(
    dark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val base = if (dark) darkColors() else lightColors()
    RuiTheme(
        colors = base.copy(accent = AASM_BLUE, accentDecor = AASM_BLUE, accentForeground = Color.White),
        scrollbars = ScrollbarVisibility.Always,
        content = content,
    )
}
