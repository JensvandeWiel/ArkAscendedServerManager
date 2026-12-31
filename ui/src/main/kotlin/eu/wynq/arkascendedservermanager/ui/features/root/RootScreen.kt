package eu.wynq.arkascendedservermanager.ui.features.root

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.aasm
import arkascendedservermanager.ui.generated.resources.app_name
import arkascendedservermanager.ui.generated.resources.error_unknown_page
import com.arkivanov.decompose.extensions.compose.stack.Children
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.rotaros.rui.components.AppShell
import com.rotaros.rui.components.SidebarGroup
import com.rotaros.rui.components.SidebarItem
import com.rotaros.rui.components.SidebarToggle
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.rememberSidebarState
import com.rotaros.rui.theme.RuiTheme
import com.rotaros.rui.theme.rem
import eu.wynq.arkascendedservermanager.ui.features.server.ServerScreen
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

// AppShell always scrolls its page, and these screens need a height for their lazy lists and pinned headers.
// Around a page rui's shell puts a 3rem top bar, 1rem under the panel and 2rem above and below the page.
private const val SHELL_CHROME = 8f

@Composable
fun RootScreen(component: RootComponent) {
    val stack by component.stack.subscribeAsState()
    val active = stack.active.configuration

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val pageHeight = maxHeight - rem(SHELL_CHROME)
        AppShell(
            state = rememberSidebarState(collapsed = true),
            accent = RuiTheme.colors.accent,
            header = { Logo() },
            collapsedHeader = { Logo() },
            sidebar = { PageItems(component, component.topPages, active) },
            footer = {
                PageItems(component, component.bottomPages, active)
                SidebarGroup { SidebarToggle() }
            },
            topbarStart = { Text(stringResource(Res.string.app_name)) },
        ) {
            Box(Modifier.fillMaxWidth().height(pageHeight)) {
                Children(component.stack) { child -> PageContent(component, child.configuration, child.instance) }
            }
        }
    }
}

@Composable
private fun PageItems(
    component: RootComponent,
    pages: List<Page<out RootComponent.Child>>,
    active: Any,
) {
    SidebarGroup {
        pages.forEach { page ->
            SidebarItem(
                stringResource(page.title),
                page.icon,
                { component.navigateTo(page.config) },
                current = active == page.config,
            )
        }
    }
}

@Composable
private fun Logo() {
    Image(
        painterResource(Res.drawable.aasm),
        contentDescription = stringResource(Res.string.app_name),
        modifier = Modifier.size(rem(2f)),
    )
}

@Composable
private fun PageContent(
    component: RootComponent,
    configuration: Any,
    instance: RootComponent.Child,
) {
    val page = (configuration as? RootComponent.Config)?.let(component::pageFor)
    if (page != null) {
        page.render(instance)
    } else {
        when (instance) {
            is RootComponent.Child.Server -> ServerScreen(instance.component)
            else -> Text(stringResource(Res.string.error_unknown_page))
        }
    }
}
