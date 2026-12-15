package dev.devtoolbox.core

import dev.devtoolbox.core.tools.AreaUnitTool
import dev.devtoolbox.core.tools.DataRateUnitTool
import dev.devtoolbox.core.tools.DataSizeUnitTool
import dev.devtoolbox.core.tools.LengthUnitTool
import dev.devtoolbox.core.tools.MassUnitTool
import dev.devtoolbox.core.tools.SpeedUnitTool
import dev.devtoolbox.core.tools.TemperatureUnitTool
import dev.devtoolbox.core.tools.TimeUnitTool
import dev.devtoolbox.core.tools.VolumeUnitTool
import dev.devtoolbox.core.util.UnitConvert
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UnitToolsTest {

    private fun runUnits(tool: Tool, value: String, unitId: String): ToolBody.Units {
        val out = tool.run(ToolInput.Measure(value, unitId))
        assertIs<ToolOutput.Success>(out)
        return assertIs<ToolBody.Units>(out.body)
    }

    private fun ToolBody.Units.valuesById(): Map<String, String> =
        groups.flatMap { it.rows }.associate { it.unitId to it.value }

    @Test
    fun convertsMillisecondsToAllTimeUnits() {
        val body = runUnits(TimeUnitTool, "1500", "ms")
        val values = body.valuesById()

        assertEquals("ms", body.activeUnitId)
        assertEquals("1500000000", values["ns"])
        assertEquals("1500000", values["us"])
        assertEquals("1500", values["ms"])
        assertEquals("1.5", values["s"])
        assertEquals("0.025", values["min"])
        assertEquals("0.0004166666667", values["h"])
        assertEquals("0.00001736111111", values["d"])
        assertEquals("0.00000248015873", values["wk"])
    }

    @Test
    fun convertsOneWeekWithoutLosingIntegerPrecision() {
        val values = runUnits(TimeUnitTool, "1", "wk").valuesById()

        assertEquals("7", values["d"])
        assertEquals("168", values["h"])
        assertEquals("10080", values["min"])
        assertEquals("604800", values["s"])
        assertEquals("604800000", values["ms"])
        assertEquals("604800000000", values["us"])
        assertEquals("604800000000000", values["ns"])
    }

    @Test
    fun cleansFloatingPointArtifacts() {
        assertEquals("290", runUnits(TimeUnitTool, "0.29", "s").valuesById()["ms"])
        assertEquals("98.6", runUnits(TemperatureUnitTool, "37", "C").valuesById()["F"])
        assertEquals("0.01", runUnits(TemperatureUnitTool, "273.16", "K").valuesById()["C"])
        assertEquals("0", runUnits(TemperatureUnitTool, "273.15", "K").valuesById()["C"])
    }

    @Test
    fun recognizesInlineUnitSuffixesAndMicroVariants() {
        val fromHours = runUnits(TimeUnitTool, "2.5 h", "ms")
        assertEquals("h", fromHours.activeUnitId)
        assertEquals("2.5", fromHours.numericValue)
        assertEquals("9000", fromHours.valuesById()["s"])
        assertEquals("9000000", fromHours.valuesById()["ms"])

        for (micro in listOf("500 us", "500 µs", "500 μs", "500us")) {
            val body = runUnits(TimeUnitTool, micro, "s")
            assertEquals("us", body.activeUnitId)
            assertEquals("0.5", body.valuesById()["ms"])
        }
    }

    @Test
    fun acceptsDecimalCommasUnderscoresThousandsAndScientificNotation() {
        assertEquals("1500", runUnits(TimeUnitTool, "1,5", "s").valuesById()["ms"])
        assertEquals("1.2345", runUnits(TimeUnitTool, "1.234,5", "ms").valuesById()["s"])
        assertEquals("1.2345", runUnits(TimeUnitTool, "1,234.5", "ms").valuesById()["s"])
        assertEquals("1000", runUnits(TimeUnitTool, "1_000_000", "ms").valuesById()["s"])
        assertEquals("1.5", runUnits(TimeUnitTool, "1.5e3", "ms").valuesById()["s"])
        assertEquals("500", runUnits(TimeUnitTool, ",5", "s").valuesById()["ms"])
        assertEquals("500", runUnits(TimeUnitTool, ".5", "s").valuesById()["ms"])
    }

    @Test
    fun convertsDataSizeBetweenSiAndIecPrecisely() {
        val body = runUnits(DataSizeUnitTool, "1024", "MiB")
        val values = body.valuesById()

        assertEquals(
            listOf("Decimal (SI · base 1000)", "Binário (IEC · base 1024)"),
            body.groups.map { it.title },
        )
        assertEquals("1", values["GiB"])
        assertEquals("1048576", values["KiB"])
        assertEquals("1073741824", values["B"])
        assertEquals("8589934592", values["bit"])
        assertEquals("1.073741824", values["GB"])
        assertEquals("1073.741824", values["MB"])

        val oneTiB = runUnits(DataSizeUnitTool, "1", "TiB").valuesById()
        assertEquals("1099511627776", oneTiB["B"])
        assertEquals("8796093022208", oneTiB["bit"])
        assertEquals("1099511627.776", oneTiB["KB"])
        assertEquals("1024", oneTiB["GiB"])
    }

    @Test
    fun distinguishesBitsAndBytesByCaseInInlineInput() {
        val bits = runUnits(DataSizeUnitTool, "8 b", "GB")
        assertEquals("bit", bits.activeUnitId)
        assertEquals("1", bits.valuesById()["B"])

        val bytes = runUnits(DataSizeUnitTool, "8 B", "GB")
        assertEquals("B", bytes.activeUnitId)
        assertEquals("64", bytes.valuesById()["bit"])
    }

    @Test
    fun convertsDataRatesBetweenBitsAndBytesPerSecond() {
        val values = runUnits(DataRateUnitTool, "100", "Mbps").valuesById()
        assertEquals("12.5", values["MBps"])
        assertEquals("12500", values["KBps"])
        assertEquals("100000", values["Kbps"])
        assertEquals("0.1", values["Gbps"])

        val fromBytes = runUnits(DataRateUnitTool, "1 GB/s", "bps")
        assertEquals("GBps", fromBytes.activeUnitId)
        assertEquals("8", fromBytes.valuesById()["Gbps"])
        assertEquals("8000", fromBytes.valuesById()["Mbps"])
    }

    @Test
    fun convertsLengthAreaVolumeAndMassAccurately() {
        val mile = runUnits(LengthUnitTool, "1", "mi").valuesById()
        assertEquals("1.609344", mile["km"])
        assertEquals("1609.344", mile["m"])
        assertEquals("1760", mile["yd"])
        assertEquals("5280", mile["ft"])
        assertEquals("63360", mile["in"])

        val acre = runUnits(AreaUnitTool, "1", "ac").valuesById()
        assertEquals("43560", acre["ft2"])
        assertEquals("4046.8564224", acre["m2"])
        assertEquals("0.01", runUnits(AreaUnitTool, "100 m2", "km2").valuesById()["ha"])

        val gallon = runUnits(VolumeUnitTool, "1", "gal").valuesById()
        assertEquals("3.785411784", gallon["L"])
        assertEquals("128", gallon["floz"])
        assertEquals("16", gallon["cup"])
        assertEquals("2000", runUnits(VolumeUnitTool, "2 m3", "L").valuesById()["L"])

        val pound = runUnits(MassUnitTool, "1", "lb").valuesById()
        assertEquals("16", pound["oz"])
        assertEquals("0.45359237", pound["kg"])
        assertEquals("453.59237", pound["g"])
    }

    @Test
    fun convertsTemperaturesAndWarnsBelowAbsoluteZero() {
        val freezing = runUnits(TemperatureUnitTool, "0", "C")
        assertNull(freezing.warning)
        assertEquals("32", freezing.valuesById()["F"])
        assertEquals("273.15", freezing.valuesById()["K"])

        val boiling = runUnits(TemperatureUnitTool, "100", "C").valuesById()
        assertEquals("212", boiling["F"])
        assertEquals("373.15", boiling["K"])

        val crossover = runUnits(TemperatureUnitTool, "-40", "C").valuesById()
        assertEquals("-40", crossover["F"])
        assertEquals("233.15", crossover["K"])

        val absoluteZero = runUnits(TemperatureUnitTool, "-273.15", "C")
        assertNull(absoluteZero.warning)
        assertEquals("0", absoluteZero.valuesById()["K"])

        val impossible = runUnits(TemperatureUnitTool, "-300", "C")
        val warning = assertNotNull(impossible.warning)
        assertTrue(warning.contains("zero absoluto"))
        assertEquals("-26.85", impossible.valuesById()["K"])
    }

    @Test
    fun convertsSpeedUnitsAccurately() {
        assertEquals("10", runUnits(SpeedUnitTool, "36", "kmh").valuesById()["ms"])
        assertEquals("1.852", runUnits(SpeedUnitTool, "1", "kn").valuesById()["kmh"])
        assertEquals("1.609344", runUnits(SpeedUnitTool, "1", "mph").valuesById()["kmh"])
    }

    @Test
    fun roundTripsEveryUnitPairAcrossAllUnitTools() {
        val unitTools = ToolRegistry.all.filter { it.category == Category.Units }
        assertTrue(unitTools.isNotEmpty())

        for (tool in unitTools) {
            val initial = (tool.run(tool.defaultInput) as ToolOutput.Success).body as ToolBody.Units
            val optionIds = initial.options.map { it.id }

            for (sourceId in optionIds) {
                val forward = runUnits(tool, "42.5", sourceId).valuesById()
                for (targetId in optionIds) {
                    val convertedText = forward.getValue(targetId)
                    val backText = runUnits(tool, convertedText, targetId).valuesById().getValue(sourceId)
                    val back = backText.toDouble()
                    assertTrue(
                        abs(back - 42.5) < 1e-4,
                        "${tool.id}: $sourceId -> $targetId ($convertedText) -> $sourceId devolveu $backText",
                    )
                }
            }
        }
    }

    @Test
    fun handlesEmptyZeroAndScientificValues() {
        val empty = runUnits(TimeUnitTool, "   ", "s")
        assertEquals("s", empty.activeUnitId)
        assertTrue(empty.groups.flatMap { it.rows }.all { it.value.isEmpty() })

        assertEquals("0", UnitConvert.formatNumber(-0.0))
        assertEquals("0", runUnits(TimeUnitTool, "-0", "ms").valuesById()["s"])

        val tiny = runUnits(TimeUnitTool, "1", "ns").valuesById().getValue("wk")
        assertTrue(tiny.contains("e-"), "esperava notação científica para 1 ns em semanas: $tiny")

        val huge = runUnits(TimeUnitTool, "1e16", "s").valuesById().getValue("s")
        assertTrue(huge.contains("e16"), "esperava notação científica para 1e16: $huge")
    }

    @Test
    fun rejectsMalformedInputWhileKeepingBodyForTheUi() {
        for (bad in listOf("abc", "1.2.3", "1e", "1e+", "-", "100 200", "1_2__3")) {
            val out = TimeUnitTool.run(ToolInput.Measure(bad, "ms"))
            assertIs<ToolOutput.Failure>(out, "deveria falhar para '$bad'")
            val body = assertIs<ToolBody.Units>(out.body, "corpo preservado para '$bad'")
            assertEquals("ms", body.activeUnitId)
        }

        val unknownUnit = TimeUnitTool.run(ToolInput.Measure("1500 km", "ms"))
        assertIs<ToolOutput.Failure>(unknownUnit)
        assertTrue(unknownUnit.message.contains("km"))
        val body = assertIs<ToolBody.Units>(unknownUnit.body)
        assertEquals("1500", body.numericValue)

        val overflow = TimeUnitTool.run(ToolInput.Measure("1e400", "ms"))
        assertIs<ToolOutput.Failure>(overflow)
        assertTrue(overflow.message.contains("grande demais"))

        assertIs<ToolOutput.Failure>(TimeUnitTool.run(ToolInput.Text("1500")))
    }
}
