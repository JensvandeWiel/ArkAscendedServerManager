@file:OptIn(ExperimentalTestApi::class)

package eu.wynq.arkascendedservermanager.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import com.rotaros.rui.components.Text
import eu.wynq.arkascendedservermanager.ui.theme.AasmTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val LABEL = "Value"

class FormFieldsTest {
    private fun ComposeUiTest.show(content: @Composable () -> Unit) = setContent { AasmTheme(dark = true, content) }

    private fun ComposeUiTest.field() = onNode(hasSetTextAction() and hasContentDescription(LABEL))

    @Test
    fun `a cleared number field stays empty and keeps the last value`() =
        runComposeUiTest {
            var value by mutableStateOf(7777)
            show {
                FormTextField(value.toString(), { text -> text.toIntOrNull()?.let { value = it } }, LABEL)
            }

            field().performTextClearance()
            waitForIdle()

            assertEquals(7777, value)
            onNodeWithText("7777").assertDoesNotExist()
        }

    @Test
    fun `typing beside a slider may leave its range only when allowed`() =
        runComposeUiTest {
            var free by mutableStateOf(10)
            var bound by mutableStateOf(10)
            show {
                FormSliderField(free, { free = it }, LABEL, 0..100, showManualInput = true, allowOutsideRange = true)
                FormSliderField(bound, { bound = it }, "Bound", 0..100, showManualInput = true)
            }

            field().performTextReplacement("500")
            onNode(hasSetTextAction() and hasContentDescription("Bound")).performTextReplacement("500")
            waitForIdle()

            assertEquals(500, free)
            assertEquals(100, bound)
        }

    @Test
    fun `a half typed decimal is not rewritten`() =
        runComposeUiTest {
            var value by mutableStateOf(1.0f)
            show { FormFloatSliderField(value, { value = it }, LABEL, 0.01f..25f, showManualInput = true) }

            field().performTextReplacement("2.")
            waitForIdle()

            assertEquals(2.0f, value)
            onNodeWithText("2.").assertExists()
        }

    @Test
    fun `a disabled field cannot be typed in`() =
        runComposeUiTest {
            show { FormTextField("x", {}, LABEL, enabled = false) }

            onNodeWithContentDescription(LABEL).assertIsNotEnabled()
        }

    @Test
    fun `a checkbox reports the new state`() =
        runComposeUiTest {
            var checked by mutableStateOf(false)
            show { FormCheckboxField(checked, { checked = it }, LABEL) }

            onNodeWithText(LABEL).performClick()
            waitForIdle()

            assertTrue(checked)
        }

    @Test
    fun `a row added past the first page is shown`() =
        runComposeUiTest {
            var rows by mutableStateOf(List(25) { "row $it" })
            val columns =
                listOf(
                    DataTableColumn<String>("Name", 1f) { _, row ->
                        Text(row)
                    },
                )
            show { DataTable(columns, rows, "empty") }
            waitForIdle()

            rows = rows + "added"
            waitForIdle()

            onNodeWithText("added").assertExists()
        }
}
