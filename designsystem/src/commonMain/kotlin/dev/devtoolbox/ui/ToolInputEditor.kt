package dev.devtoolbox.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.devtoolbox.core.ToolInput
import dev.devtoolbox.ds.Nocturne
import dev.devtoolbox.ds.components.Card
import dev.devtoolbox.ds.components.CardKicker
import dev.devtoolbox.ds.components.CodeTextField
import dev.devtoolbox.ds.components.CopyButton
import dev.devtoolbox.ds.components.TextField
import dev.devtoolbox.ui.panels.HorizontalResizableBox
import dev.devtoolbox.ui.panels.InputPanel
import dev.devtoolbox.ui.panels.LocalPanelStore
import dev.devtoolbox.ui.panels.PanelEdges
import dev.devtoolbox.ui.panels.ResizableBlock
import dev.devtoolbox.ui.panels.ResizableRow
import dev.devtoolbox.ui.panels.SplitSide

private val MULTILINE_INPUT_HEIGHT = 120.dp

private val PAIR_INPUT_HEIGHT = 170.dp

private val MIN_PAIR_INPUT_HEIGHT = 120.dp

@Composable
fun ToolInputEditor(
    toolId: String,
    input: ToolInput,
    onChange: (ToolInput) -> Unit,
    modifier: Modifier = Modifier,
    singleLine: Boolean = false,
) {
    val store = LocalPanelStore.current

    when (input) {
        is ToolInput.Text -> if (singleLine) {
            HorizontalResizableBox(store.content, modifier.fillMaxWidth()) {
                Card(Modifier.fillMaxWidth()) {
                    CardKicker("Entrada")
                    Box(Modifier.padding(top = Nocturne.space.xs)) {
                        TextField(
                            value = input.value,
                            onValueChange = { onChange(input.copy(value = it)) },
                            placeholder = "Digite aqui…",
                            framed = false,
                            textStyle = Nocturne.type.mono,
                        )
                    }
                }
            }
        } else {
            val block = store.block("$toolId-input", MULTILINE_INPUT_HEIGHT)
            ResizableBlock(block, modifier) {
                InputPanel(
                    kicker = "Entrada",
                    value = input.value,
                    onValueChange = { onChange(input.copy(value = it)) },
                    block = block,
                    slot = "input",
                    modifier = Modifier.fillMaxWidth(),
                    edges = PanelEdges(block = block, column = store.content),
                    trailing = {
                        CopyButton(input.value, "$toolId-input", contentDescription = "Copiar entrada")
                    },
                )
            }
        }

        is ToolInput.Pair -> {
            val block = store.block("$toolId-pair", PAIR_INPUT_HEIGHT, minHeight = MIN_PAIR_INPUT_HEIGHT)
            ResizableBlock(block, modifier) {
                ResizableRow(
                    block = block,
                    left = {
                        InputPanel(
                            kicker = "Original",
                            value = input.left,
                            onValueChange = { onChange(input.copy(left = it)) },
                            block = block,
                            slot = "left",
                            modifier = Modifier.fillMaxWidth(),
                            edges = PanelEdges(block = block, splitSide = SplitSide.End),
                            trailing = {
                                CopyButton(input.left, "$toolId-left", contentDescription = "Copiar original")
                            },
                        )
                    },
                    right = {
                        InputPanel(
                            kicker = "Modificado",
                            value = input.right,
                            onValueChange = { onChange(input.copy(right = it)) },
                            block = block,
                            slot = "right",
                            modifier = Modifier.fillMaxWidth(),
                            edges = PanelEdges(
                                block = block,
                                splitSide = SplitSide.Start,
                                column = store.content,
                            ),
                            trailing = {
                                CopyButton(input.right, "$toolId-right", contentDescription = "Copiar modificado")
                            },
                        )
                    },
                )
            }
        }

        is ToolInput.Pattern -> HorizontalResizableBox(store.content, modifier.fillMaxWidth()) {
            Card(Modifier.fillMaxWidth()) {
                CardKicker("Entrada")
                Column(
                    Modifier.padding(top = Nocturne.space.xs),
                    verticalArrangement = Arrangement.spacedBy(Nocturne.space.xs),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(Nocturne.space.sm)) {
                        Box(Modifier.weight(1f)) {
                            TextField(
                                value = input.pattern,
                                onValueChange = { onChange(input.copy(pattern = it)) },
                                placeholder = "padrão",
                                textStyle = Nocturne.type.mono,
                            )
                        }
                        Box(Modifier.width(96.dp)) {
                            TextField(
                                value = input.flags,
                                onValueChange = { onChange(input.copy(flags = it)) },
                                placeholder = "flags",
                                textStyle = Nocturne.type.mono,
                            )
                        }
                    }
                    CodeTextField(
                        value = input.subject,
                        onValueChange = { onChange(input.copy(subject = it)) },
                        placeholder = "string de teste",
                        minHeight = 80.dp,
                    )
                }
            }
        }

        is ToolInput.Seed, is ToolInput.Image, is ToolInput.Slice, is ToolInput.Measure -> Unit
    }
}
