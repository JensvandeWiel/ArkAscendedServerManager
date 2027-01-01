package eu.wynq.arkascendedservermanager.ui.features.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.onboarding_license_mit
import arkascendedservermanager.ui.generated.resources.onboarding_license_mit_title
import arkascendedservermanager.ui.generated.resources.onboarding_license_new
import arkascendedservermanager.ui.generated.resources.onboarding_license_new_title
import arkascendedservermanager.ui.generated.resources.onboarding_license_read
import arkascendedservermanager.ui.generated.resources.onboarding_license_read_rui
import arkascendedservermanager.ui.generated.resources.onboarding_license_rui
import arkascendedservermanager.ui.generated.resources.onboarding_license_rui_title
import arkascendedservermanager.ui.generated.resources.onboarding_license_title
import arkascendedservermanager.ui.generated.resources.onboarding_license_you
import arkascendedservermanager.ui.generated.resources.onboarding_overview
import arkascendedservermanager.ui.generated.resources.onboarding_tour_position
import arkascendedservermanager.ui.generated.resources.onboarding_welcome_text
import arkascendedservermanager.ui.generated.resources.onboarding_welcome_title
import com.rotaros.rui.components.Heading
import com.rotaros.rui.components.HeadingScale
import com.rotaros.rui.components.Image
import com.rotaros.rui.components.Link
import com.rotaros.rui.components.Text
import com.rotaros.rui.components.TextVariant
import com.rotaros.rui.foundation.Icon
import com.rotaros.rui.icons.RuiIcons
import com.rotaros.rui.theme.RuiTheme
import com.rotaros.rui.theme.rem
import eu.wynq.arkascendedservermanager.ui.theme.Spacing
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private const val TEXT_COLUMN = 18f

// The shape of the rendered pictures.
private const val PICTURE_RATIO = 1.3f
private const val REPOSITORY = "https://github.com/JensvandeWiel/ArkAscendedServerManager/blob/master/"

@Composable
internal fun WelcomePage() {
    val title = stringResource(Res.string.onboarding_welcome_title)
    Column(
        Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(Spacing.medium),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Heading(title, scale = HeadingScale.Lg)
        Text(stringResource(Res.string.onboarding_welcome_text), variant = TextVariant.Muted)
        Image(
            painterResource(Res.drawable.onboarding_overview),
            description = title,
            modifier = Modifier.weight(1f).aspectRatio(PICTURE_RATIO, matchHeightConstraintsFirst = true),
            scale = ContentScale.Fit,
        )
    }
}

@Composable
internal fun TourPageContent(page: TourPage) {
    val title = stringResource(page.title)
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(Spacing.large)) {
        Column(Modifier.width(rem(TEXT_COLUMN)), verticalArrangement = Arrangement.spacedBy(Spacing.medium)) {
            Text(
                stringResource(Res.string.onboarding_tour_position, page.ordinal + 1, TourPage.entries.size),
                variant = TextVariant.Muted,
            )
            Heading(title, scale = HeadingScale.Md)
            page.points.forEach { Point(it) }
        }
        Image(
            painterResource(page.image),
            description = title,
            modifier = Modifier.weight(1f).aspectRatio(PICTURE_RATIO),
            scale = ContentScale.Fit,
        )
    }
}

@Composable
private fun Point(text: StringResource) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
        Icon(RuiIcons.Check, tint = RuiTheme.colors.accent)
        Text(stringResource(text))
    }
}

@Composable
internal fun LicensePage() {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.medium)) {
        Heading(stringResource(Res.string.onboarding_license_title), scale = HeadingScale.Lg)
        Text(stringResource(Res.string.onboarding_license_you))
        Change(Res.string.onboarding_license_new_title, Res.string.onboarding_license_new)
        Change(Res.string.onboarding_license_mit_title, Res.string.onboarding_license_mit)
        Change(Res.string.onboarding_license_rui_title, Res.string.onboarding_license_rui)
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.large)) {
            Link(stringResource(Res.string.onboarding_license_read), "${REPOSITORY}LICENSE")
            Link(stringResource(Res.string.onboarding_license_read_rui), "${REPOSITORY}licenses/rui-LICENSE.txt")
        }
    }
}

@Composable
private fun Change(
    title: StringResource,
    text: StringResource,
) {
    Column {
        Heading(stringResource(title), scale = HeadingScale.Sm)
        Text(stringResource(text), variant = TextVariant.Muted)
    }
}
