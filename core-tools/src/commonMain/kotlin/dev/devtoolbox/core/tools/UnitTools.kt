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

private abstract class UnitConverterTool(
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

    protected open fun warningFor(baseValue: Double): String? = null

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

                val warning = warningFor(parsed.unit.toBase(parsed.value))
                    ?: if (overflow) "Alguns valores excederam o limite numérico." else null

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

val TimeUnitTool: Tool = object : UnitConverterTool(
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
        divisorUnit("us", "µs", "Microssegundos", 1_000_000.0, aliases = listOf("us", "μs", "microssegundo", "microssegundos", "microsecond", "microseconds")),
        divisorUnit("ms", "ms", "Milissegundos", 1_000.0, aliases = listOf("milissegundo", "milissegundos", "millisecond", "milliseconds")),
        linearUnit("s", "s", "Segundos", 1.0, aliases = listOf("sec", "seg", "segundo", "segundos", "second", "seconds")),
        linearUnit("min", "min", "Minutos", 60.0, aliases = listOf("m", "minuto", "minutos", "minute", "minutes")),
        linearUnit("h", "h", "Horas", 3_600.0, aliases = listOf("hr", "hrs", "hora", "horas", "hour", "hours")),
        linearUnit("d", "d", "Dias", 86_400.0, aliases = listOf("dia", "dias", "day", "days")),
        linearUnit("wk", "sem", "Semanas", 604_800.0, aliases = listOf("wk", "w", "semana", "semanas", "week", "weeks")),
    ),
    defaultValue = "1500",
    defaultUnitId = "ms",
) {}

val DataSizeUnitTool: Tool = object : UnitConverterTool(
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
        divisorUnit("bit", "b", "Bits", 8.0, group = "Decimal (SI · base 1000)", aliases = listOf("bit", "bits")),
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
) {}

val DataRateUnitTool: Tool = object : UnitConverterTool(
    id = "data-rate",
    name = "Taxa de Transferência",
    icon = "network",
    description = "Converta largura de banda e velocidade de transferência entre bits/s e bytes/s.",
    keywords = listOf(
        "banda", "bandwidth", "rede", "network", "throughput",
        "bps", "kbps", "mbps", "gbps", "b/s", "kb/s", "mb/s", "gb/s",
        "conversor", "medida", "unidades",
    ),
    units = listOf(
        linearUnit("bps", "bps", "Bits/s", 1.0, group = "Bits por segundo", aliases = listOf("b/s", "bit/s")),
        linearUnit("Kbps", "Kbps", "Kilobits/s", 1_000.0, group = "Bits por segundo", aliases = listOf("kbps", "kb/s", "Kb/s")),
        linearUnit("Mbps", "Mbps", "Megabits/s", 1_000_000.0, group = "Bits por segundo", aliases = listOf("mbps", "mb/s", "Mb/s")),
        linearUnit("Gbps", "Gbps", "Gigabits/s", 1_000_000_000.0, group = "Bits por segundo", aliases = listOf("gbps", "gb/s", "Gb/s")),
        linearUnit("Bps", "B/s", "Bytes/s", 8.0, group = "Bytes por segundo", aliases = listOf("Bps", "byte/s")),
        linearUnit("KBps", "KB/s", "Kilobytes/s", 8_000.0, group = "Bytes por segundo", aliases = listOf("KBps", "kB/s")),
        linearUnit("MBps", "MB/s", "Megabytes/s", 8_000_000.0, group = "Bytes por segundo", aliases = listOf("MBps")),
        linearUnit("GBps", "GB/s", "Gigabytes/s", 8_000_000_000.0, group = "Bytes por segundo", aliases = listOf("GBps")),
    ),
    defaultValue = "100",
    defaultUnitId = "Mbps",
) {}

val LengthUnitTool: Tool = object : UnitConverterTool(
    id = "length",
    name = "Conversor de Comprimento",
    icon = "arrows-horizontal",
    description = "Converta distâncias entre o sistema métrico e unidades imperiais.",
    keywords = listOf(
        "comprimento", "distancia", "distância", "length", "distance",
        "mm", "cm", "m", "km", "in", "ft", "yd", "mi",
        "metros", "polegadas", "pes", "pés", "milhas",
        "conversor", "medida", "unidades",
    ),
    units = listOf(
        divisorUnit("mm", "mm", "Milímetros", 1_000.0, group = "Métrico", aliases = listOf("milimetro", "milimetros", "milímetro", "milímetros")),
        divisorUnit("cm", "cm", "Centímetros", 100.0, group = "Métrico", aliases = listOf("centimetro", "centimetros", "centímetro", "centímetros")),
        linearUnit("m", "m", "Metros", 1.0, group = "Métrico", aliases = listOf("metro", "metros", "meter", "meters")),
        linearUnit("km", "km", "Quilômetros", 1_000.0, group = "Métrico", aliases = listOf("quilometro", "quilometros", "quilômetro", "quilômetros", "kilometer", "kilometers")),
        linearUnit("in", "in", "Polegadas", 0.0254, group = "Imperial", aliases = listOf("pol", "polegada", "polegadas", "inch", "inches", "\"")),
        linearUnit("ft", "ft", "Pés", 0.3048, group = "Imperial", aliases = listOf("pe", "pes", "pé", "pés", "foot", "feet", "'")),
        linearUnit("yd", "yd", "Jardas", 0.9144, group = "Imperial", aliases = listOf("jarda", "jardas", "yard", "yards")),
        linearUnit("mi", "mi", "Milhas", 1_609.344, group = "Imperial", aliases = listOf("milha", "milhas", "mile", "miles")),
    ),
    defaultValue = "100",
    defaultUnitId = "cm",
) {}

val AreaUnitTool: Tool = object : UnitConverterTool(
    id = "area",
    name = "Conversor de Área",
    icon = "bounding-box",
    description = "Converta superfícies entre cm², m², hectares, km², pés quadrados e acres.",
    keywords = listOf(
        "area", "área", "superficie", "superfície",
        "cm2", "cm²", "m2", "m²", "ha", "hectares", "km2", "km²", "ft2", "ft²", "acres",
        "conversor", "medida", "unidades",
    ),
    units = listOf(
        divisorUnit("cm2", "cm²", "Centímetros²", 10_000.0, group = "Métrico", aliases = listOf("cm2")),
        linearUnit("m2", "m²", "Metros²", 1.0, group = "Métrico", aliases = listOf("m2")),
        linearUnit("ha", "ha", "Hectares", 10_000.0, group = "Métrico", aliases = listOf("hectare", "hectares")),
        linearUnit("km2", "km²", "Quilômetros²", 1_000_000.0, group = "Métrico", aliases = listOf("km2")),
        linearUnit("ft2", "ft²", "Pés²", 0.09290304, group = "Imperial", aliases = listOf("ft2", "sqft")),
        linearUnit("ac", "ac", "Acres", 4_046.8564224, group = "Imperial", aliases = listOf("acre", "acres")),
    ),
    defaultValue = "1",
    defaultUnitId = "ha",
) {}

val VolumeUnitTool: Tool = object : UnitConverterTool(
    id = "volume",
    name = "Conversor de Volume",
    icon = "flask",
    description = "Converta capacidades entre mililitros, litros, metros cúbicos e medidas americanas.",
    keywords = listOf(
        "volume", "capacidade", "ml", "l", "litros", "m3", "m³",
        "fl oz", "cup", "xicara", "xícara", "gal", "galao", "galão",
        "conversor", "medida", "unidades",
    ),
    units = listOf(
        divisorUnit("mL", "mL", "Mililitros", 1_000.0, group = "Métrico", aliases = listOf("ml", "mililitro", "mililitros")),
        linearUnit("L", "L", "Litros", 1.0, group = "Métrico", aliases = listOf("l", "litro", "litros", "liter", "liters")),
        linearUnit("m3", "m³", "Metros³", 1_000.0, group = "Métrico", aliases = listOf("m3")),
        linearUnit("floz", "fl oz", "Onças fluidas", 0.0295735295625, group = "Imperial (EUA)", aliases = listOf("floz", "fl.oz", "oz")),
        linearUnit("cup", "cup", "Xícaras", 0.2365882365, group = "Imperial (EUA)", aliases = listOf("cups", "xicara", "xícara", "xícaras")),
        linearUnit("gal", "gal", "Galões", 3.785411784, group = "Imperial (EUA)", aliases = listOf("galao", "galão", "galões", "gallon", "gallons")),
    ),
    defaultValue = "1",
    defaultUnitId = "L",
) {}

val MassUnitTool: Tool = object : UnitConverterTool(
    id = "mass",
    name = "Conversor de Massa",
    icon = "scales",
    description = "Converta massas e pesos entre miligramas, gramas, quilogramas, toneladas, onças e libras.",
    keywords = listOf(
        "massa", "peso", "mass", "weight",
        "mg", "g", "kg", "t", "oz", "lb",
        "gramas", "quilos", "libras", "oncas", "onças", "toneladas",
        "conversor", "medida", "unidades",
    ),
    units = listOf(
        divisorUnit("mg", "mg", "Miligramas", 1_000_000.0, group = "Métrico", aliases = listOf("miligrama", "miligramas")),
        divisorUnit("g", "g", "Gramas", 1_000.0, group = "Métrico", aliases = listOf("grama", "gramas", "gram", "grams")),
        linearUnit("kg", "kg", "Quilogramas", 1.0, group = "Métrico", aliases = listOf("quilo", "quilos", "quilograma", "quilogramas")),
        linearUnit("t", "t", "Toneladas", 1_000.0, group = "Métrico", aliases = listOf("ton", "tonelada", "toneladas")),
        linearUnit("oz", "oz", "Onças", 0.028349523125, group = "Imperial", aliases = listOf("onca", "onça", "onças", "ounce", "ounces")),
        linearUnit("lb", "lb", "Libras", 0.45359237, group = "Imperial", aliases = listOf("lbs", "libra", "libras", "pound", "pounds")),
    ),
    defaultValue = "1",
    defaultUnitId = "kg",
) {}

val TemperatureUnitTool: Tool = object : UnitConverterTool(
    id = "temperature",
    name = "Conversor de Temperatura",
    icon = "thermometer",
    description = "Converta temperaturas entre Celsius, Fahrenheit e Kelvin.",
    keywords = listOf(
        "temperatura", "temperature", "celsius", "fahrenheit", "kelvin", "graus",
        "°c", "°f", "conversor", "medida", "unidades",
    ),
    units = listOf(
        UnitDef(
            id = "C",
            symbol = "°C",
            label = "Celsius",
            aliases = listOf("C", "c", "°c", "celsius"),
            toBase = { it },
            fromBase = { it },
        ),
        UnitDef(
            id = "F",
            symbol = "°F",
            label = "Fahrenheit",
            aliases = listOf("F", "f", "°f", "fahrenheit"),
            toBase = { (it - 32.0) * 5.0 / 9.0 },
            fromBase = { it * 9.0 / 5.0 + 32.0 },
        ),
        UnitDef(
            id = "K",
            symbol = "K",
            label = "Kelvin",
            aliases = listOf("k", "kelvin"),
            toBase = { it - 273.15 },
            fromBase = { it + 273.15 },
        ),
    ),
    defaultValue = "25",
    defaultUnitId = "C",
) {
    override fun warningFor(baseValue: Double): String? =
        if (baseValue < -273.15 - 1e-9) {
            "Atenção: valor abaixo do zero absoluto (−273.15 °C / 0 K)."
        } else {
            null
        }
}

val SpeedUnitTool: Tool = object : UnitConverterTool(
    id = "speed",
    name = "Conversor de Velocidade",
    icon = "gauge",
    description = "Converta velocidades entre m/s, km/h, mph e nós.",
    keywords = listOf(
        "velocidade", "speed", "m/s", "km/h", "kmh", "mph", "kn", "nos", "nós", "knots",
        "conversor", "medida", "unidades",
    ),
    units = listOf(
        linearUnit("ms", "m/s", "Metros/s", 1.0, aliases = listOf("mps")),
        divisorUnit("kmh", "km/h", "Quilômetros/h", 3.6, aliases = listOf("kph")),
        linearUnit("mph", "mph", "Milhas/h", 0.44704, aliases = listOf("mi/h")),
        UnitDef(
            id = "kn",
            symbol = "kn",
            label = "Nós",
            aliases = listOf("kt", "kts", "no", "nó", "nós", "knot", "knots"),
            toBase = { it * 1_852.0 / 3_600.0 },
            fromBase = { it * 3_600.0 / 1_852.0 },
        ),
    ),
    defaultValue = "100",
    defaultUnitId = "kmh",
) {}
