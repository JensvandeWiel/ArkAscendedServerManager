@file:OptIn(ExperimentalTestApi::class)

package eu.wynq.arkascendedservermanager.ui.components

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.v2.runComposeUiTest
import eu.wynq.arkascendedservermanager.ui.theme.AasmTheme
import kotlin.test.Test

class OptionSearchFocusTest {
    @Test
    fun `the setting that was gone to has the focus`() =
        runComposeUiTest {
            val navigation = OptionSearchNavigation()
            setContent {
                AasmTheme(dark = true) {
                    CompositionLocalProvider(LocalOptionSearchNavigation provides navigation) {
                        FormTextField("1", {}, "First", hint = "A hint")
                        FormTextField("2", {}, "Second", hint = "Another hint")
                    }
                }
            }

            navigation.select("any", "Second")
            mainClock.advanceTimeBy(1_000)
            waitForIdle()

            onNode(hasSetTextAction() and hasContentDescription("Second")).assertIsFocused()
        }
}
