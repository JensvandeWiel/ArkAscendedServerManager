@file:OptIn(ExperimentalFoundationApi::class)

package eu.wynq.arkascendedservermanager.ui.features.root

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.TooltipPlacement
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.error_unknown_page
import com.arkivanov.decompose.extensions.compose.stack.Children
import eu.wynq.arkascendedservermanager.ui.components.Card
import eu.wynq.arkascendedservermanager.ui.components.ZeroDelayNeverHideTooltips
import eu.wynq.arkascendedservermanager.ui.features.server.ServerScreen
import eu.wynq.arkascendedservermanager.ui.notifications.InlineToastBannerHost
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.jewel.ui.component.SelectableIconActionButton
import org.jetbrains.jewel.ui.component.Text
import org.jetbrains.jewel.ui.painter.hints.Size

@Composable
fun RootScreen(component: RootComponent) {
    Children(component.stack) { child ->
        Box(modifier = Modifier.fillMaxSize().padding(4.dp)) {
            Row(modifier = Modifier.fillMaxSize()) {
                Column(
                    Modifier.padding(vertical = 4.dp).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    component.topPages.forEach { page ->
                        NavigationButton(page = page, component = component)
                    }

                    Spacer(Modifier.weight(1f))

                    component.bottomPages.forEach { page ->
                        NavigationButton(page = page, component = component)
                    }
                }

                Spacer(Modifier.width(4.dp))
                Card(modifier = Modifier.weight(1f).fillMaxHeight()) {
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

            InlineToastBannerHost(
                modifier =
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp),
            )
        }
    }
}

@Composable
private fun NavigationButton(
    page: Page<out RootComponent.Child>,
    component: RootComponent,
) {
    ZeroDelayNeverHideTooltips {
        val title = stringResource(page.title)

        SelectableIconActionButton(
            page.iconKey,
            title,
            onClick = { component.navigateTo(page.config) },
            selected = component.currentActive(page.config),
            tooltip = { Text(title) },
            tooltipPlacement =
                TooltipPlacement.ComponentRect(
                    Alignment.CenterEnd,
                    Alignment.CenterEnd,
                    offset = DpOffset(6.dp, 0.dp),
                ),
            extraHints = arrayOf(Size(20)),
            modifier = Modifier.size(32.dp),
        )
    }
}
