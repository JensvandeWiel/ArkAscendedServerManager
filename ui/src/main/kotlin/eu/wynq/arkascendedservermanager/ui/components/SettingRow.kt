package eu.wynq.arkascendedservermanager.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.Separator
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.TextScale
import com.rotaros.rui.components.TextVariant
import com.rotaros.rui.theme.ControlSize
import com.rotaros.rui.theme.rem
import eu.wynq.arkascendedservermanager.ui.theme.Spacing

private const val CONTROL_WIDTH = 22f

/** Offered under a setting that differs from its default. */
data class SettingReset(
    val label: String,
    val reset: () -> Unit,
)

val LocalSettingReset = compositionLocalOf<SettingReset?> { null }

/** One setting: what it is on the left, its control on the right. */
@Composable
fun SettingRow(
    label: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    control: @Composable () -> Unit,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        Separator()
        Row(
            Modifier.fillMaxWidth().padding(bottom = Spacing.extraSmall),
            horizontalArrangement = Arrangement.spacedBy(Spacing.large),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(label, scale = TextScale.Sm)
                hint?.let { Text(it, variant = TextVariant.Muted) }
                LocalSettingReset.current?.let {
                    Button(it.label, it.reset, variant = ButtonVariant.Ghost, size = ControlSize.Xs)
                }
            }
            Column(Modifier.width(rem(CONTROL_WIDTH))) { control() }
        }
    }
}
