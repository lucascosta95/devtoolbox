package dev.devtoolbox.core.tools

import dev.devtoolbox.core.Category
import dev.devtoolbox.core.Tool
import dev.devtoolbox.core.ToolBody
import dev.devtoolbox.core.ToolInput
import dev.devtoolbox.core.ToolOutput
import dev.devtoolbox.core.UnitGroup
import dev.devtoolbox.core.UnitOption
import dev.devtoolbox.core.UnitRow
import dev.devtoolbox.core.util.MeasureParseResult
import dev.devtoolbox.core.util.UnitConvert
import dev.devtoolbox.core.util.UnitDef
import dev.devtoolbox.core.util.divisorUnit
import dev.devtoolbox.core.util.linearUnit

private class UnitConverterTool(
    override val id: String,
    override val name: String,
    override val icon: String,
    override val description: String,
    override val keywords: List<String>,
    val units: List<UnitDef>,
    defaultValue: String,
    defaultUnitId: String,
) : Tool {
    override val category = Category.Units
    override val defaultInput = ToolInput.Measure(defaultValue, defaultUnitId)

    private val options: List<UnitOption> = units.map { UnitOption(it.id, it.symbol, it.label) }

    override fun run(input: ToolInput): ToolOutput {
        val measure = input as? ToolInput.Measure ?: return ToolOutput.Failure("Entrada inválida.")
        val fallbackId = units.firstOrNull { it.id == measure.unitId }?.id ?: units.first().id

        return when (val parsed = UnitConvert.parseInput(measure.value, units, fallbackId)) {
            is MeasureParseResult.Empty ->
                ToolOutput.Success(emptyBody(fallbackId, measure.value, measure.value))

            is MeasureParseResult.Error ->
                ToolOutput.Failure(parsed.message, emptyBody(fallbackId, measure.value, parsed.numericText))

            is MeasureParseResult.Ok -> {
                var overflow = false
                val grouped = LinkedHashMap<String, MutableList<UnitRow>>()
                for (unit in units) {
                    val converted = UnitConvert.convert(parsed.value, parsed.unit, unit)
                    if (!converted.isFinite()) overflow = true
                    grouped.getOrPut(unit.group) { mutableListOf() }.add(
                        UnitRow(
                            unitId = unit.id,
                            label = unit.label,
                            symbol = unit.symbol,
                            value = UnitConvert.formatNumber(converted),
                            active = unit.id == parsed.unit.id,
                        ),
                    )
                }

                val warning = if (overflow) "Alguns valores excederam o limite numérico." else null

                ToolOutput.Success(
                    ToolBody.Units(
                        options = options,
                        activeUnitId = parsed.unit.id,
                        rawValue = measure.value,
                        numericValue = parsed.numericText,
                        groups = grouped.map { (title, rows) -> UnitGroup(title, rows) },
                        warning = warning,
                    ),
                )
            }
        }
    }

    private fun emptyBody(
        activeUnitId: String,
        rawValue: String,
        numericValue: String,
    ): ToolBody.Units {
        val grouped = LinkedHashMap<String, MutableList<UnitRow>>()
        for (unit in units) {
            grouped.getOrPut(unit.group) { mutableListOf() }.add(
                UnitRow(
                    unitId = unit.id,
                    label = unit.label,
                    symbol = unit.symbol,
                    value = "",
                    active = unit.id == activeUnitId,
                ),
            )
        }
        return ToolBody.Units(
            options = options,
            activeUnitId = activeUnitId,
            rawValue = rawValue,
            numericValue = numericValue,
            groups = grouped.map { (title, rows) -> UnitGroup(title, rows) },
        )
    }
}

val TimeUnitTool: Tool = UnitConverterTool(
    id = "time",
    name = "Conversor de Tempo",
    icon = "timer",
    description = "Converta durações entre nanossegundos, milissegundos, segundos, minutos, horas, dias e semanas.",
    keywords = listOf(
        "tempo", "time", "duração", "duracao", "ns", "us", "µs", "ms",
        "milissegundos", "segundos", "minutos", "horas", "dias", "semanas",
        "conversor", "medida", "unidades",
    ),
    units = listOf(
        divisorUnit("ns", "ns", "Nanossegundos", 1_000_000_000.0, aliases = listOf("nanossegundo", "nanossegundos", "nanosecond", "nanoseconds")),
        divisorUnit("us", "µs", "Microssegundos", 1_000_000.0, aliases = listOf("μs", "microssegundo", "microssegundos", "microsecond", "microseconds")),
        divisorUnit("ms", "ms", "Milissegundos", 1_000.0, aliases = listOf("milissegundo", "milissegundos", "millisecond", "milliseconds")),
        linearUnit("s", "s", "Segundos", 1.0, aliases = listOf("sec", "seg", "segundo", "segundos", "second", "seconds")),
        linearUnit("min", "min", "Minutos", 60.0, aliases = listOf("m", "minuto", "minutos", "minute", "minutes")),
        linearUnit("h", "h", "Horas", 3_600.0, aliases = listOf("hr", "hrs", "hora", "horas", "hour", "hours")),
        linearUnit("d", "d", "Dias", 86_400.0, aliases = listOf("dia", "dias", "day", "days")),
        linearUnit("wk", "sem", "Semanas", 604_800.0, aliases = listOf("w", "semana", "semanas", "week", "weeks")),
    ),
    defaultValue = "1500",
    defaultUnitId = "ms",
)

val DataSizeUnitTool: Tool = UnitConverterTool(
    id = "data-size",
    name = "Conversor de Dados",
    icon = "hard-drives",
    description = "Converta tamanhos digitais entre bits, bytes, unidades decimais (SI) e binárias (IEC).",
    keywords = listOf(
        "dados", "armazenamento", "storage", "data", "bytes", "bits",
        "kb", "mb", "gb", "tb", "kib", "mib", "gib", "tib",
        "tamanho", "conversor", "medida", "unidades",
    ),
    units = listOf(
        divisorUnit("bit", "b", "Bits", 8.0, group = "Decimal (SI · base 1000)", aliases = listOf("bits")),
        linearUnit("B", "B", "Bytes", 1.0, group = "Decimal (SI · base 1000)", aliases = listOf("byte", "bytes")),
        linearUnit("KB", "KB", "Kilobytes", 1_000.0, group = "Decimal (SI · base 1000)", aliases = listOf("kB", "kilobyte", "kilobytes")),
        linearUnit("MB", "MB", "Megabytes", 1_000_000.0, group = "Decimal (SI · base 1000)", aliases = listOf("megabyte", "megabytes")),
        linearUnit("GB", "GB", "Gigabytes", 1_000_000_000.0, group = "Decimal (SI · base 1000)", aliases = listOf("gigabyte", "gigabytes")),
        linearUnit("TB", "TB", "Terabytes", 1_000_000_000_000.0, group = "Decimal (SI · base 1000)", aliases = listOf("terabyte", "terabytes")),
        linearUnit("KiB", "KiB", "Kibibytes", 1_024.0, group = "Binário (IEC · base 1024)", aliases = listOf("kibibyte", "kibibytes")),
        linearUnit("MiB", "MiB", "Mebibytes", 1_048_576.0, group = "Binário (IEC · base 1024)", aliases = listOf("mebibyte", "mebibytes")),
        linearUnit("GiB", "GiB", "Gibibytes", 1_073_741_824.0, group = "Binário (IEC · base 1024)", aliases = listOf("gibibyte", "gibibytes")),
        linearUnit("TiB", "TiB", "Tebibytes", 1_099_511_627_776.0, group = "Binário (IEC · base 1024)", aliases = listOf("tebibyte", "tebibytes")),
    ),
    defaultValue = "1024",
    defaultUnitId = "MiB",
)

val DataRateUnitTool: Tool = UnitConverterTool(
    id = "data-rate",
    name = "Taxa de Transferência",
    icon = "network",
    description = "Converta largura de banda e velocidade de transferência entre bits/s e bytes/s.",
    keywords = listOf(
        "transferencia", "taxa", "velocidade", "rate",
        "banda", "bandwidth", "rede", "network", "throughput",
        "bps", "kbps", "mbps", "gbps", "b/s", "kb/s", "mb/s", "gb/s",
        "conversor", "medida", "unidades",
    ),
    units = listOf(
        linearUnit("bps", "bps", "Bits/s", 1.0, group = "Bits por segundo", aliases = listOf("b/s", "bit/s")),
        linearUnit("Kbps", "Kbps", "Kilobits/s", 1_000.0, group = "Bits por segundo", aliases = listOf("kbps", "kb/s", "Kb/s")),
        linearUnit("Mbps", "Mbps", "Megabits/s", 1_000_000.0, group = "Bits por segundo", aliases = listOf("mbps", "mb/s", "Mb/s")),
        linearUnit("Gbps", "Gbps", "Gigabits/s", 1_000_000_000.0, group = "Bits por segundo", aliases = listOf("gbps", "gb/s", "Gb/s")),
        linearUnit("Bps", "B/s", "Bytes/s", 8.0, group = "Bytes por segundo", aliases = listOf("byte/s")),
        linearUnit("KBps", "KB/s", "Kilobytes/s", 8_000.0, group = "Bytes por segundo", aliases = listOf("kB/s")),
        linearUnit("MBps", "MB/s", "Megabytes/s", 8_000_000.0, group = "Bytes por segundo"),
        linearUnit("GBps", "GB/s", "Gigabytes/s", 8_000_000_000.0, group = "Bytes por segundo"),
    ),
    defaultValue = "100",
    defaultUnitId = "Mbps",
)
