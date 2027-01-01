package eu.wynq.arkascendedservermanager.ui.features.onboarding

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import arkascendedservermanager.ui.generated.resources.Res
import arkascendedservermanager.ui.generated.resources.onboarding_back
import arkascendedservermanager.ui.generated.resources.onboarding_done
import arkascendedservermanager.ui.generated.resources.onboarding_next
import arkascendedservermanager.ui.generated.resources.onboarding_step_license
import arkascendedservermanager.ui.generated.resources.onboarding_step_tour
import arkascendedservermanager.ui.generated.resources.onboarding_step_welcome
import arkascendedservermanager.ui.generated.resources.onboarding_steps
import arkascendedservermanager.ui.generated.resources.onboarding_title
import com.rotaros.rui.components.Button
import com.rotaros.rui.components.ButtonVariant
import com.rotaros.rui.components.Dialog
import com.rotaros.rui.components.Step
import com.rotaros.rui.components.Stepper
import com.rotaros.rui.theme.rem
import org.jetbrains.compose.resources.stringResource

private const val WIDTH = 60f
private const val HEIGHT = 42f

/** The welcome page, one page for each part of the tour, and the license. */
private val PAGES = TourPage.entries.size + 2

/** Shown once to those who used the manager before it changed. */
@Composable
fun OnboardingDialog(
    onboarding: Onboarding,
    firstPage: Int = 0,
) {
    var page by rememberSaveable { mutableIntStateOf(firstPage) }
    val last = page == PAGES - 1
    val back = stringResource(Res.string.onboarding_back)
    val next = stringResource(Res.string.onboarding_next)
    val done = stringResource(Res.string.onboarding_done)
    val steps =
        listOf(
            Step(stringResource(Res.string.onboarding_step_welcome)),
            Step(stringResource(Res.string.onboarding_step_tour)),
            Step(stringResource(Res.string.onboarding_step_license)),
        )
    val stepsLabel = stringResource(Res.string.onboarding_steps)

    Dialog(
        open = true,
        onClose = onboarding::postpone,
        title = stringResource(Res.string.onboarding_title),
        maxWidth = rem(WIDTH),
        height = rem(HEIGHT),
        resizable = true,
        scroll = false,
        actions = {
            if (page > 0) Button(back, { page-- }, variant = ButtonVariant.Ghost)
            Button(if (last) done else next, { if (last) onboarding.finish() else page++ })
        },
    ) {
        Stepper(
            steps,
            current =
                when {
                    page == 0 -> 0
                    last -> 2
                    else -> 1
                },
            label = stepsLabel,
        )
        Column(Modifier.weight(1f)) {
            when {
                page == 0 -> WelcomePage()
                last -> LicensePage()
                else -> TourPageContent(TourPage.entries[page - 1])
            }
        }
    }
}
