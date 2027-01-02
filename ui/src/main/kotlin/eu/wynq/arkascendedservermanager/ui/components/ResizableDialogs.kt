package eu.wynq.arkascendedservermanager.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.window.DialogState
import androidx.compose.ui.window.rememberDialogState
import com.rotaros.rui.components.DialogWindows
import com.rotaros.rui.components.LocalDialogWindows
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.TextScale
import com.rotaros.rui.theme.RuiTheme
import com.rotaros.rui.theme.rem
import dev.nucleusframework.window.DecoratedDialog
import dev.nucleusframework.window.DialogTitleBar
import dev.nucleusframework.window.NucleusDecoratedWindowTheme
import dev.nucleusframework.window.styling.TitleBarColors
import dev.nucleusframework.window.styling.TitleBarMetrics
import dev.nucleusframework.window.styling.TitleBarStyle

private const val WIDTH = 52f
private const val HEIGHT = 40f
private const val TITLE_HEIGHT = 2.75f
private const val SHORTEST_LIST = 12f
private const val TALLEST_LIST = 60f

/**
 * Dialogs opened in [content] can be resized, for the ones that hold a long list. rui's own are as tall as their
 * content, up to a fixed height, and cannot be resized.
 */
@Composable
fun ResizableDialogs(
    width: Float = WIDTH,
    height: Float = HEIGHT,
    content: @Composable () -> Unit,
) {
    // Off screen there are no windows at all, and the dialog stays on the page.
    if (LocalDialogWindows.current == null) {
        content()
    } else {
        val windows = remember(width, height) { ResizableWindows(width, height) }
        CompositionLocalProvider(LocalDialogWindows provides windows, content = content)
    }
}

/** The height left for a list in a dialog that has [around] rem of other things, so it grows with the window. */
@Composable
fun dialogListHeight(around: Float): Dp {
    val window =
        with(LocalDensity.current) {
            LocalWindowInfo.current.containerSize.height
                .toDp()
        }
    return (window - rem(around)).coerceIn(rem(SHORTEST_LIST), rem(TALLEST_LIST))
}

private class ResizableWindows(
    private val width: Float,
    private val height: Float,
) : DialogWindows {
    @Composable
    override fun Window(
        title: String,
        state: DialogState,
        onClose: () -> Unit,
        onKey: (KeyEvent) -> Boolean,
        content: @Composable () -> Unit,
    ) {
        // Not rui's state: it centers the window again on every change of that, which fights resizing.
        val own = rememberDialogState(size = DpSize(rem(width), rem(height)))
        DecoratedDialog(onClose, own, title = title, resizable = true, onKeyEvent = onKey) {
            val colors = RuiTheme.colors
            val style =
                TitleBarStyle(
                    TitleBarColors(
                        background = colors.surface,
                        inactiveBackground = colors.surface,
                        content = colors.foreground,
                        border = colors.surface,
                        controlButtonIconColor = colors.foreground,
                    ),
                    TitleBarMetrics(height = rem(TITLE_HEIGHT)),
                )
            NucleusDecoratedWindowTheme(isDark = colors.isDark, titleBarStyle = style) {
                Column {
                    DialogTitleBar(style = style) {
                        Text(title, Modifier.align(Alignment.CenterHorizontally), scale = TextScale.Sm)
                    }
                    content()
                }
            }
        }
    }
}
