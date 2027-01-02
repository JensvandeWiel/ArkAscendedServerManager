package eu.wynq.arkascendedservermanager.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import com.rotaros.rui.theme.rem

private const val EXTRA_SMALL = 0.25f
private const val SMALL = 0.5f
private const val MEDIUM = 0.75f
private const val LARGE = 1.5f

/** The gaps of the app, in `rem` so that they follow the user's text size. */
object Spacing {
    val extraSmall: Dp @Composable get() = rem(EXTRA_SMALL)
    val small: Dp @Composable get() = rem(SMALL)
    val medium: Dp @Composable get() = rem(MEDIUM)
    val large: Dp @Composable get() = rem(LARGE)
}
