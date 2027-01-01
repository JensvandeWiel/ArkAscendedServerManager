package eu.wynq.arkascendedservermanager.ui.features.info

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.aasm_sq_r
import arkascendedservermanager.ui.generated.resources.info_app_version_format
import arkascendedservermanager.ui.generated.resources.info_changelog_title
import arkascendedservermanager.ui.generated.resources.info_docs_link_label
import arkascendedservermanager.ui.generated.resources.info_github_link_label
import arkascendedservermanager.ui.generated.resources.info_license_link_label
import arkascendedservermanager.ui.generated.resources.page_info
import com.rotaros.rui.components.Card
import com.rotaros.rui.components.CardVariant
import com.rotaros.rui.components.Heading
import com.rotaros.rui.components.HeadingScale
import com.rotaros.rui.components.Link
import com.rotaros.rui.components.ScrollArea
import com.rotaros.rui.components.TextScale
import com.rotaros.rui.markdown.Markdown
import com.rotaros.rui.theme.rem
import eu.wynq.arkascendedservermanager.ui.components.PageHeader
import eu.wynq.arkascendedservermanager.ui.helpers.AppBuildInfo
import eu.wynq.arkascendedservermanager.ui.helpers.AppChangelog
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private val VERSION_LOGO = 64.dp

@Composable
fun InfoScreen(component: InfoComponent) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(rem(1f))) {
        PageHeader(stringResource(Res.string.page_info))
        Card(Modifier.fillMaxWidth(), CardVariant.Raised) {
            Row(horizontalArrangement = Arrangement.spacedBy(rem(1f))) {
                Image(
                    painterResource(Res.drawable.aasm_sq_r),
                    contentDescription = null,
                    modifier = Modifier.size(VERSION_LOGO),
                )
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.extraSmall)) {
                    Heading(
                        stringResource(Res.string.info_app_version_format, AppBuildInfo.version),
                        scale = HeadingScale.Sm,
                    )
                    Link(
                        stringResource(Res.string.info_github_link_label),
                        "https://github.com/JensvandeWiel/ArkAscendedServerManager/releases/tag/v${AppBuildInfo.version}",
                    )
                    Link(
                        stringResource(Res.string.info_docs_link_label),
                        "https://jensvandewiel.github.io/ArkAscendedServerManager",
                    )
                    Link(
                        stringResource(Res.string.info_license_link_label),
                        "https://github.com/JensvandeWiel/ArkAscendedServerManager#license",
                    )
                }
            }
        }
        Heading(stringResource(Res.string.info_changelog_title), scale = HeadingScale.Md)
        ScrollArea(Modifier.weight(1f).fillMaxWidth()) {
            Markdown(AppChangelog.forCurrentVersion(AppBuildInfo.version), scale = TextScale.Sm)
        }
    }
}
