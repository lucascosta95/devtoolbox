package dev.devtoolbox.core

import dev.devtoolbox.core.tools.DataRateUnitTool
import dev.devtoolbox.core.tools.DataSizeUnitTool
import dev.devtoolbox.core.tools.TimeUnitTool
import dev.devtoolbox.core.util.UnitConvert
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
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
        assertEquals("1150", runUnits(DataSizeUnitTool, "1.15", "KB").valuesById()["B"])
        assertEquals("570", runUnits(DataRateUnitTool, "0.57", "Gbps").valuesById()["Mbps"])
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

        val fromLowerMegabits = runUnits(DataRateUnitTool, "80 mbps", "bps")
        assertEquals("Mbps", fromLowerMegabits.activeUnitId)
        assertEquals("10", fromLowerMegabits.valuesById()["MBps"])

        val fromMegabytesId = runUnits(DataRateUnitTool, "10 MBps", "bps")
        assertEquals("MBps", fromMegabytesId.activeUnitId)
        assertEquals("80", fromMegabytesId.valuesById()["Mbps"])

        assertIs<ToolOutput.Failure>(DataRateUnitTool.run(ToolInput.Measure("100 MBPS", "bps")))
    }

    @Test
    fun roundTripsEveryUnitPairAcrossAllUnitTools() {
        val unitTools = ToolRegistry.all.filter { it.category == Category.Units }
        assertEquals(3, unitTools.size)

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
                        "${tool.id}: $sourceId -> $targetId ($convertedText) -> $sourceId returned $backText",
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
        assertTrue(tiny.contains("e-"), "expected scientific notation for 1 ns in weeks: $tiny")

        val huge = runUnits(TimeUnitTool, "1e16", "s").valuesById().getValue("s")
        assertTrue(huge.contains("e16"), "expected scientific notation for 1e16: $huge")

        val overflowing = runUnits(TimeUnitTool, "1e305", "wk")
        assertNotNull(overflowing.warning, "expected overflow warning when target unit exceeds finite range")
        assertEquals("∞", overflowing.valuesById()["ns"])
    }

    @Test
    fun rejectsMalformedInputWhileKeepingBodyForTheUi() {
        for (bad in listOf("abc", "1.2.3", "1e", "1e+", "-", "100 200", "1_2__3")) {
            val out = TimeUnitTool.run(ToolInput.Measure(bad, "ms"))
            assertIs<ToolOutput.Failure>(out, "should fail for '$bad'")
            val body = assertIs<ToolBody.Units>(out.body, "body should be preserved for '$bad'")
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
