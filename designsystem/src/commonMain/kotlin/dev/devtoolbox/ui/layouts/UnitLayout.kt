package dev.devtoolbox.ui.layouts

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.devtoolbox.core.ToolBody
import dev.devtoolbox.core.ToolInput
import dev.devtoolbox.core.UnitGroup
import dev.devtoolbox.core.UnitOption
import dev.devtoolbox.core.UnitRow
import dev.devtoolbox.ds.Nocturne
import dev.devtoolbox.ds.components.Card
import dev.devtoolbox.ds.components.CardKicker
import dev.devtoolbox.ds.components.CopyButton
import dev.devtoolbox.ds.components.Divider
import dev.devtoolbox.ds.components.PhosphorIcon
import dev.devtoolbox.ds.components.Tag
import dev.devtoolbox.ds.components.Text
import dev.devtoolbox.ds.components.TextField
import dev.devtoolbox.ds.focusRing
import dev.devtoolbox.ui.panels.HorizontalResizableBox
import dev.devtoolbox.ui.panels.LocalPanelStore
import dev.devtoolbox.ui.panels.PanelEdges
import dev.devtoolbox.ui.panels.ResizableBlock
import dev.devtoolbox.ui.panels.ResizableCard

private val UNIT_LABEL_WIDTH = 210.dp

private val UNIT_ROW_MIN_HEIGHT = 30.dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UnitLayout(
    body: ToolBody.Units,
    toolId: String,
    input: ToolInput.Measure,
    error: String?,
    onInputChange: (ToolInput.Measure) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Nocturne.colors
    val store = LocalPanelStore.current
    val activeOption = body.options.firstOrNull { it.id == body.activeUnitId }

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Nocturne.space.sm)) {
        HorizontalResizableBox(store.content, Modifier.fillMaxWidth()) {
            Card(Modifier.fillMaxWidth()) {
                CardKicker(
                    "Valor",
                    trailing = activeOption?.let { option ->
                        { Tag("${option.label} (${option.symbol})", accent = true) }
                    },
                )
                Box(Modifier.padding(top = Nocturne.space.xs, bottom = Nocturne.space.xs)) {
                    TextField(
                        value = input.value,
                        onValueChange = { onInputChange(input.copy(value = it)) },
                        placeholder = "Digite um valor…",
                        framed = false,
                        textStyle = Nocturne.type.validatedValue,
                    )
                }

                Divider()

                Text(
                    "UNIDADE DE ORIGEM",
                    style = Nocturne.type.kicker,
                    color = colors.text(0.5f),
                    modifier = Modifier.padding(top = Nocturne.space.sm, bottom = Nocturne.space.xs),
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Nocturne.space.xs),
                    verticalArrangement = Arrangement.spacedBy(Nocturne.space.xs),
                ) {
                    for (option in body.options) {
                        UnitChip(
                            option = option,
                            selected = option.id == body.activeUnitId,
                            onClick = {
                                val nextValue = if (input.value == body.rawValue) body.numericValue else input.value
                                onInputChange(
                                    ToolInput.Measure(
                                        value = nextValue,
                                        unitId = option.id,
                                    ),
                                )
                            },
                        )
                    }
                }
            }
        }

        val warning = body.warning
        if (error != null) {
            UnitError(error)
        } else if (warning != null) {
            Text(
                warning,
                style = Nocturne.type.tag,
                color = colors.accent,
            )
        }

        for ((index, group) in body.groups.withIndex()) {
            UnitGroupCard(group = group, toolId = toolId, groupIndex = index)
        }
    }
}

@Composable
private fun UnitChip(
    option: UnitOption,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = Nocturne.colors
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(Nocturne.radii.md)

    val background = when {
        selected -> colors.accentSurface
        hovered -> colors.hoverTint
        else -> Color.Transparent
    }
    val borderColor = when {
        selected -> colors.accent
        hovered -> colors.text(0.35f)
        else -> colors.divider
    }
    val foreground = if (selected) colors.onAccentSurface else colors.text(0.75f)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .onFocusChanged { focused = it.isFocused }
            .focusRing(focused, Nocturne.radii.md)
            .clip(shape)
            .background(background)
            .border(1.dp, borderColor, shape)
            .hoverable(interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .semantics {
                this.selected = selected
                contentDescription = "${option.label} (${option.symbol})"
            }
            .padding(horizontal = Nocturne.space.md, vertical = Nocturne.space.xs),
    ) {
        Text(option.symbol, style = Nocturne.type.mono, color = foreground)
    }
}

@Composable
private fun UnitGroupCard(group: UnitGroup, toolId: String, groupIndex: Int) {
    val store = LocalPanelStore.current
    val block = store.autoBlock("$toolId-group-$groupIndex")

    ResizableBlock(block) {
        ResizableCard(
            block = block,
            slot = "group-$groupIndex",
            edges = PanelEdges(block = block, column = store.content),
        ) {
            CardKicker(group.title, modifier = Modifier.padding(bottom = Nocturne.space.xs))
            for ((index, row) in group.rows.withIndex()) {
                UnitConversionRow(row = row, toolId = toolId)
                if (index != group.rows.lastIndex) Divider()
            }
        }
    }
}

@Composable
private fun UnitConversionRow(row: UnitRow, toolId: String) {
    val colors = Nocturne.colors
    val hasValue = row.value.isNotEmpty()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = UNIT_ROW_MIN_HEIGHT)
            .padding(vertical = Nocturne.space.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Nocturne.space.sm),
    ) {
        Text(
            "${row.label} (${row.symbol})",
            style = Nocturne.type.label,
            color = if (row.active) colors.onAccentSurface else colors.text(0.55f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(UNIT_LABEL_WIDTH),
        )
        Text(
            if (hasValue) row.value else "—",
            style = Nocturne.type.item,
            color = when {
                !hasValue -> colors.text(0.35f)
                row.active -> colors.onAccentSurface
                else -> colors.text
            },
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (row.active) {
            Tag("origem", accent = true)
        }
        if (hasValue) {
            CopyButton(
                row.value,
                "$toolId-unit-${row.unitId}",
                contentDescription = "Copiar ${row.label}",
            )
        }
    }
}

@Composable
private fun UnitError(message: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Nocturne.space.xs),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Nocturne.radii.sm))
            .background(Nocturne.colors.mutedSurface)
            .padding(horizontal = Nocturne.space.md, vertical = Nocturne.space.xs),
    ) {
        PhosphorIcon("x-circle", size = 14.dp, fill = true, tint = Nocturne.colors.text(0.6f))
        Text(message, style = Nocturne.type.mono, color = Nocturne.colors.text(0.75f))
    }
}
