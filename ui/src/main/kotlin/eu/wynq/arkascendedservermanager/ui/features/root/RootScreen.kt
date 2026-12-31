package eu.wynq.arkascendedservermanager.ui.features.root

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.aasm
import arkascendedservermanager.ui.generated.resources.error_unknown_page
import com.arkivanov.decompose.extensions.compose.stack.Children
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.IconButton
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.Toaster
import com.rotaros.rui.components.Tooltip
import com.rotaros.rui.foundation.PopupSide
import com.rotaros.rui.theme.RuiTheme
import eu.wynq.arkascendedservermanager.ui.features.server.ServerScreen
import eu.wynq.arkascendedservermanager.ui.notifications.ToastBannerManager
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun RootScreen(component: RootComponent) {
    Children(component.stack) { child ->
        Row(Modifier.fillMaxSize().background(RuiTheme.colors.background).padding(4.dp)) {
            Column(
                Modifier.padding(4.dp).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Image(painterResource(Res.drawable.aasm), contentDescription = null, modifier = Modifier.size(32.dp))
                component.topPages.forEach { page ->
                    NavigationButton(page = page, component = component)
                }

                Spacer(Modifier.weight(1f))

                component.bottomPages.forEach { page ->
                    NavigationButton(page = page, component = component)
                }
            }

            val shape = RoundedCornerShape(8.dp)
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(shape)
                    .background(RuiTheme.colors.surface),
            ) {
                val config = child.configuration as? RootComponent.Config
                val page = if (config != null) component.pageFor(config) else null
                if (page != null) {
                    page.render(child.instance)
                } else {
                    when (val instance = child.instance) {
                        is RootComponent.Child.Server -> ServerScreen(instance.component)
                        else -> Text(stringResource(Res.string.error_unknown_page))
                    }
                }
            }
        }
    }
    Toaster(ToastBannerManager.toaster)
}

@Composable
private fun NavigationButton(
    page: Page<out RootComponent.Child>,
    component: RootComponent,
) {
    val title = stringResource(page.title)

    Tooltip(title, side = PopupSide.End) {
        IconButton(
            icon = page.icon,
            label = title,
            onClick = { component.navigateTo(page.config) },
            variant = if (component.currentActive(page.config)) ButtonVariant.Accent else ButtonVariant.Ghost,
        )
    }
}
