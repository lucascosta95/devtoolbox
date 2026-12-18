package dev.devtoolbox.ui.layouts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import dev.devtoolbox.core.ToolBody
import dev.devtoolbox.ds.Nocturne
import dev.devtoolbox.ds.Ramp
import dev.devtoolbox.ds.components.CopyButton
import dev.devtoolbox.ds.components.Text
import dev.devtoolbox.ui.panels.COPY_LABEL_RESERVE
import dev.devtoolbox.ui.panels.FIT_PADDING
import dev.devtoolbox.ui.panels.LocalPanelStore
import dev.devtoolbox.ui.panels.PanelCard
import dev.devtoolbox.ui.panels.PanelEdges
import dev.devtoolbox.ui.panels.ResizableBlock
import dev.devtoolbox.ui.panels.ResizableEdgeBox
import dev.devtoolbox.ui.panels.ResizableRow
import dev.devtoolbox.ui.panels.SplitSide

private val QR_INITIAL_HEIGHT = 240.dp

private val QR_MIN_HEIGHT = 160.dp

private val QR_MIN_PANEL_WIDTH = 180.dp

private const val QR_INITIAL_SPLIT = 0.36f

private const val QUIET_ZONE_MODULES = 4

private val QR_DEFAULT_CELL_SIZE = 7.dp

@Composable
fun QrLayout(body: ToolBody.Qr, toolId: String, modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    val store = LocalPanelStore.current
    val moduleCount = body.modules.size
    val totalModules = moduleCount + QUIET_ZONE_MODULES * 2
    val defaultBoardSize = QR_DEFAULT_CELL_SIZE * totalModules
    val block = store.block(
        key = "$toolId-qr",
        initialHeight = QR_INITIAL_HEIGHT,
        minHeight = QR_MIN_HEIGHT,
        initialSplit = QR_INITIAL_SPLIT,
        minPanelWidth = QR_MIN_PANEL_WIDTH,
    )

    LaunchedEffect(defaultBoardSize) {
        block.reportContentHeight("qr", (defaultBoardSize - FIT_PADDING).coerceAtLeast(0.dp))
    }

    ResizableBlock(block, modifier) {
        ResizableRow(
            block = block,
            left = {
                ResizableEdgeBox(
                    edges = PanelEdges(block = block, splitSide = SplitSide.End),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    BoxWithConstraints(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopStart,
                    ) {
                        val square = minOf(maxWidth, maxHeight)
                        val quietZone = square * (QUIET_ZONE_MODULES.toFloat() / totalModules)
                        val canvasSize = (square - quietZone * 2).coerceAtLeast(0.dp)

                        Box(
                            modifier = Modifier
                                .size(square)
                                .clip(RoundedCornerShape(Nocturne.radii.sm))
                                .background(Ramp.neutral100)
                                .padding(quietZone),
                        ) {
                            Canvas(Modifier.size(canvasSize)) {
                                val cell = size.width / moduleCount
                                for (row in body.modules.indices) {
                                    for (col in body.modules[row].indices) {
                                        if (!body.modules[row][col]) continue
                                        drawRect(
                                            color = Ramp.neutral900,
                                            topLeft = Offset(col * cell, row * cell),
                                            size = Size(cell + 0.5f, cell + 0.5f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            right = {
                PanelCard(
                    kicker = "Conteúdo",
                    height = block.height,
                    modifier = Modifier.fillMaxWidth(),
                    trailingReserve = COPY_LABEL_RESERVE,
                    edges = PanelEdges(
                        block = block,
                        splitSide = SplitSide.Start,
                        column = store.content,
                    ),
                    trailing = { CopyButton(body.value, "$toolId-link", label = "Copiar link") },
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Box(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                            Text(
                                body.value,
                                style = Nocturne.type.mono,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onGloballyPositioned {
                                        block.reportContentHeight(
                                            "content",
                                            with(density) { it.size.height.toDp() } + 28.dp,
                                        )
                                    },
                            )
                        }
                        Text(
                            "${moduleCount}×$moduleCount módulos · correção de erros nível M",
                            style = Nocturne.type.label,
                            color = Nocturne.colors.text(0.5f),
                            modifier = Modifier.padding(top = Nocturne.space.xs),
                        )
                    }
                }
            },
        )
    }
}
