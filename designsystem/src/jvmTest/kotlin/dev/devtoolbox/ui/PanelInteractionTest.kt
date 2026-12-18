package dev.devtoolbox.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import dev.devtoolbox.ds.AccentColor
import dev.devtoolbox.ds.NocturneTheme
import dev.devtoolbox.ds.Palettes
import dev.devtoolbox.ds.components.Text
import dev.devtoolbox.ui.panels.ContentColumn
import dev.devtoolbox.ui.panels.INITIAL_CONTENT_WIDTH
import dev.devtoolbox.ui.panels.InputPanel
import dev.devtoolbox.ui.panels.LocalPanelStore
import dev.devtoolbox.ui.panels.PanelBlock
import dev.devtoolbox.ui.panels.PanelEdges
import dev.devtoolbox.ui.panels.PanelStore
import dev.devtoolbox.ui.panels.ResizableBlock
import dev.devtoolbox.ui.panels.ResizableCard
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val PANEL = "panel"

private const val AUTO_CARD = "auto-card"

private val PANEL_WIDTH = 300.dp

private val PANEL_HEIGHT = 200.dp

@OptIn(ExperimentalTestApi::class)
class PanelInteractionTest {

    @Test
    fun clickingTheEmptyAreaOfTheCardFocusesTheInput() {
        runComposeUiTest {
            setContent { Harness() }

            onNodeWithTag(PANEL).performMouseInput {
                moveTo(Offset(150f, 150f))
                press()
                release()
            }

            onNode(hasSetTextAction()).assertIsFocused()
        }
    }

    @Test
    fun clickingTheBottomResizeBandDoesNotFocusTheInput() {
        runComposeUiTest {
            setContent { Harness() }

            onNodeWithTag(PANEL).performMouseInput {
                moveTo(Offset(150f, 196f))
                press()
                release()
            }

            onNode(hasSetTextAction()).assertIsNotFocused()
        }
    }

    @Test
    fun draggingTheBottomResizeBandChangesTheHeightAndLeavesTheInputAlone() {
        runComposeUiTest {
            val block = PanelBlock(PANEL_HEIGHT)

            setContent { Harness(block) }

            onNodeWithTag(PANEL).performMouseInput {
                moveTo(Offset(150f, 196f))
                press()
                moveBy(Offset(0f, 60f))
                moveBy(Offset(0f, 60f))
                release()
            }

            onNode(hasSetTextAction()).assertIsNotFocused()
            assertHeightGrew(block)
        }
    }

    @Test
    fun draggingTheColumnResizeHandleWidensAndDoubleClickingResets() {
        runDesktopComposeUiTest(width = 1280, height = 760) {
            val panels = PanelStore()

            setContent {
                CompositionLocalProvider(LocalDensity provides Density(1f)) {
                    App(
                        initialState = AppState(selectedId = "cpf"),
                        panels = panels,
                    )
                }
            }

            val handle = onNodeWithContentDescription("Redimensionar largura da área de conteúdo")
            handle.performMouseInput {
                moveTo(center)
                press()
                moveBy(Offset(40f, 0f))
                moveBy(Offset(40f, 0f))
                release()
            }

            assertTrue(
                panels.content.width > INITIAL_CONTENT_WIDTH,
                "dragging the column handle should widen the content column, got ${panels.content.width}",
            )

            handle.performMouseInput { doubleClick(center) }

            assertEquals(INITIAL_CONTENT_WIDTH, panels.content.width)
        }
    }

    @Test
    fun draggingAnAutoHeightCardCornerResizesBothAxesAndFitRestoresAutoHeight() {
        runComposeUiTest {
            val store = PanelStore()
            store.content.reportAvailable(1_000.dp)
            val block = store.autoBlock("test-auto")

            setContent {
                AutoCardHarness(store = store, block = block, column = store.content)
            }

            assertTrue(block.isAutoHeight)
            val initialHeight = block.measuredBlockHeight
            assertTrue(initialHeight > 0.dp)

            onNodeWithTag(AUTO_CARD).performMouseInput {
                moveTo(Offset(right - 4f, bottom - 4f))
                press()
                moveBy(Offset(50f, 40f))
                moveBy(Offset(50f, 40f))
                release()
            }

            assertFalse(block.isAutoHeight)
            assertTrue(
                block.height > initialHeight,
                "dragging the bottom-right corner should grow height beyond $initialHeight, got ${block.height}",
            )
            assertTrue(
                store.content.width > INITIAL_CONTENT_WIDTH,
                "dragging the bottom-right corner should widen column beyond $INITIAL_CONTENT_WIDTH, got ${store.content.width}",
            )

            onNodeWithContentDescription("Ajustar a altura ao conteúdo").performClick()

            assertTrue(block.isAutoHeight)
        }
    }

    @Composable
    private fun AutoCardHarness(store: PanelStore, block: PanelBlock, column: ContentColumn) {
        CompositionLocalProvider(
            LocalDensity provides Density(1f),
            LocalPanelStore provides store,
        ) {
            NocturneTheme(Palettes.NocturneDark, AccentColor.Teal) {
                Box(Modifier.size(900.dp, 600.dp)) {
                    ResizableBlock(block) {
                        ResizableCard(
                            block = block,
                            slot = "auto",
                            modifier = Modifier.fillMaxWidth().testTag(AUTO_CARD),
                            edges = PanelEdges(block = block, column = column),
                        ) {
                            repeat(6) { index ->
                                Text("Row $index")
                            }
                        }
                    }
                }
            }
        }
    }

    private fun assertHeightGrew(block: PanelBlock) {
        check(block.height > PANEL_HEIGHT) {
            "arrastar a borda inferior precisa aumentar a altura — ficou em ${block.height}"
        }
    }

    @Composable
    private fun Harness(block: PanelBlock = PanelBlock(PANEL_HEIGHT)) {
        var value by remember { mutableStateOf("") }
        val panel = remember { block }

        CompositionLocalProvider(LocalDensity provides Density(1f)) {
            NocturneTheme(Palettes.NocturneDark, AccentColor.Teal) {
                Box(Modifier.size(PANEL_WIDTH, PANEL_HEIGHT)) {
                    InputPanel(
                        kicker = "Entrada",
                        value = value,
                        onValueChange = { value = it },
                        block = panel,
                        slot = "in",
                        modifier = Modifier.fillMaxWidth().testTag(PANEL),
                        edges = PanelEdges(block = panel),
                    )
                }
            }
        }
    }
}
