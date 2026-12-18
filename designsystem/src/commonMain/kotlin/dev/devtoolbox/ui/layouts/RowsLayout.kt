package dev.devtoolbox.ui.layouts

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.devtoolbox.core.ToolBody
import dev.devtoolbox.ds.Nocturne
import dev.devtoolbox.ds.components.CopyButton
import dev.devtoolbox.ds.components.Divider
import dev.devtoolbox.ds.components.LabelValueRow
import dev.devtoolbox.ds.components.SecondaryButton
import dev.devtoolbox.ui.panels.LocalPanelStore
import dev.devtoolbox.ui.panels.PanelEdges
import dev.devtoolbox.ui.panels.ResizableBlock
import dev.devtoolbox.ui.panels.ResizableCard

@Composable
fun RowsLayout(
    body: ToolBody.Rows,
    toolId: String,
    onRegenerate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val store = LocalPanelStore.current
    val block = store.autoBlock("$toolId-rows")

    Column(modifier.fillMaxWidth()) {
        if (body.regenerable) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = Nocturne.space.sm),
                horizontalArrangement = Arrangement.End,
            ) {
                SecondaryButton("Gerar novo exemplo", onClick = onRegenerate)
            }
        }

        ResizableBlock(block) {
            ResizableCard(
                block = block,
                slot = "rows",
                edges = PanelEdges(block = block, column = store.content),
            ) {
                for ((index, row) in body.rows.withIndex()) {
                    row.swatch?.let { Swatch(it) }
                    LabelValueRow(
                        label = row.label,
                        value = row.value,
                        trailing = {
                            CopyButton(
                                row.value,
                                "$toolId-row$index",
                                contentDescription = "Copiar ${row.label}",
                            )
                        },
                    )
                    if (index != body.rows.lastIndex) Divider()
                }
            }
        }
    }
}

@Composable
private fun Swatch(hex: String) {
    val color = parseHex(hex) ?: return
    Box(
        Modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(bottom = Nocturne.space.xs)
            .clip(RoundedCornerShape(Nocturne.radii.sm))
            .background(color)
            .border(1.dp, Nocturne.colors.divider, RoundedCornerShape(Nocturne.radii.sm)),
    )
}

private fun parseHex(hex: String): Color? {
    val clean = hex.removePrefix("#")
    if (clean.length != 6) return null
    val value = clean.toLongOrNull(16) ?: return null
    return Color(0xFF000000 or value)
}
