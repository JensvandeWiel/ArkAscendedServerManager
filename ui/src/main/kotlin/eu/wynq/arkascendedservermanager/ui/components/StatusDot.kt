package eu.wynq.arkascendedservermanager.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.rotaros.rui.theme.RuiTheme
import eu.wynq.arkascendedservermanager.appapi.PowerState
import eu.wynq.arkascendedservermanager.ui.theme.Spacing

/** A state's colour beside its word; never on its own. */
@Composable
fun StatusDot(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Box(modifier.size(Spacing.small).background(color, CircleShape))
}

val PowerState.color: Color
    @Composable
    get() =
        when (this) {
            PowerState.Running -> RuiTheme.colors.success
            PowerState.Starting, PowerState.Stopping -> RuiTheme.colors.warning
            PowerState.Crashed -> RuiTheme.colors.error
            PowerState.Stopped, PowerState.Unknown -> RuiTheme.colors.borderStrong
        }
