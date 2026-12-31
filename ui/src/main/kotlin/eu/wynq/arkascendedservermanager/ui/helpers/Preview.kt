package eu.wynq.arkascendedservermanager.ui.helpers

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.rotaros.rui.theme.RuiTheme
import eu.wynq.arkascendedservermanager.ui.theme.AasmTheme

@Composable
fun PreviewWrapper(content: @Composable () -> Unit) {
    AasmTheme(dark = true) {
        Column(Modifier.fillMaxSize().background(RuiTheme.colors.surface)) {
            content()
        }
    }
}
