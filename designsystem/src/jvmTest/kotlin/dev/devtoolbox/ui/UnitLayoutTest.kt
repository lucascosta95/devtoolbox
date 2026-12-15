package dev.devtoolbox.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import dev.devtoolbox.core.ToolInput
import dev.devtoolbox.core.tools.TimeUnitTool
import dev.devtoolbox.ds.AccentColor
import dev.devtoolbox.ds.NocturneTheme
import dev.devtoolbox.ds.Palettes
import dev.devtoolbox.ds.components.CopyFeedbackState
import dev.devtoolbox.ds.components.LocalCopyFeedback
import dev.devtoolbox.ui.panels.LocalPanelStore
import dev.devtoolbox.ui.panels.PanelStore
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class UnitLayoutTest {

    @Test
    fun clickingAnotherUnitChipRecalculatesAllRows() {
        runComposeUiTest {
            setContent { Harness() }

            onNodeWithContentDescription("Milissegundos (ms)").assertIsSelected()
            onNodeWithText("1.5").assertIsDisplayed()

            onNodeWithContentDescription("Segundos (s)").performClick()

            onNodeWithContentDescription("Segundos (s)").assertIsSelected()
            onNodeWithText("25").assertIsDisplayed()
        }
    }

    @Test
    fun typingAnInlineUnitSwitchesSourceAndClickingAChipKeepsTheNumber() {
        runComposeUiTest {
            setContent { Harness() }

            onNode(hasSetTextAction()).performTextReplacement("2 h")

            onNodeWithContentDescription("Horas (h)").assertIsSelected()
            onNodeWithText("7200").assertIsDisplayed()

            onNodeWithContentDescription("Minutos (min)").performClick()

            onNodeWithContentDescription("Minutos (min)").assertIsSelected()
            onNodeWithText("120").assertIsDisplayed()
        }
    }

    @Composable
    private fun Harness() {
        var input by remember { mutableStateOf<ToolInput>(TimeUnitTool.defaultInput) }
        val output = TimeUnitTool.run(input)
        val feedback = remember { CopyFeedbackState() }
        val panels = remember { PanelStore() }

        CompositionLocalProvider(
            LocalDensity provides Density(1f),
            LocalCopyFeedback provides feedback,
            LocalPanelStore provides panels,
        ) {
            NocturneTheme(Palettes.NocturneDark, AccentColor.default) {
                Box(Modifier.size(900.dp, 800.dp)) {
                    ToolPane(
                        tool = TimeUnitTool,
                        output = output,
                        currentInput = input,
                        favorite = false,
                        onToggleFavorite = {},
                        onInputChange = { input = it },
                    )
                }
            }
        }
    }
}
