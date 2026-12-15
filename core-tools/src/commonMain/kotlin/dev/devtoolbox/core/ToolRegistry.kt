package dev.devtoolbox.core

import dev.devtoolbox.core.tools.AreaUnitTool
import dev.devtoolbox.core.tools.Base64Tool
import dev.devtoolbox.core.tools.CardTool
import dev.devtoolbox.core.tools.CnpjTool
import dev.devtoolbox.core.tools.ColorTool
import dev.devtoolbox.core.tools.CpfTool
import dev.devtoolbox.core.tools.CronTool
import dev.devtoolbox.core.tools.CurlFormatterTool
import dev.devtoolbox.core.tools.DataRateUnitTool
import dev.devtoolbox.core.tools.DataSizeUnitTool
import dev.devtoolbox.core.tools.DiffTool
import dev.devtoolbox.core.tools.HashTool
import dev.devtoolbox.core.tools.ImageBase64Tool
import dev.devtoolbox.core.tools.JsonFormatterTool
import dev.devtoolbox.core.tools.JsonStringParserTool
import dev.devtoolbox.core.tools.JwtTool
import dev.devtoolbox.core.tools.LengthUnitTool
import dev.devtoolbox.core.tools.LoremTool
import dev.devtoolbox.core.tools.MassUnitTool
import dev.devtoolbox.core.tools.NrqlFormatterTool
import dev.devtoolbox.core.tools.PhoneTool
import dev.devtoolbox.core.tools.QrTool
import dev.devtoolbox.core.tools.RegexTool
import dev.devtoolbox.core.tools.SpeedUnitTool
import dev.devtoolbox.core.tools.SqlFormatterTool
import dev.devtoolbox.core.tools.StringCaseTool
import dev.devtoolbox.core.tools.SubstringTool
import dev.devtoolbox.core.tools.TemperatureUnitTool
import dev.devtoolbox.core.tools.TimeUnitTool
import dev.devtoolbox.core.tools.TimestampTool
import dev.devtoolbox.core.tools.UrlTool
import dev.devtoolbox.core.tools.UuidTool
import dev.devtoolbox.core.tools.VolumeUnitTool
import dev.devtoolbox.core.tools.YamlFormatterTool

object ToolRegistry {

    val all: List<Tool> = listOf(
        Base64Tool,
        JwtTool,
        UrlTool,
        HashTool,
        ImageBase64Tool,
        JsonFormatterTool,
        JsonStringParserTool,
        YamlFormatterTool,
        CurlFormatterTool,
        SqlFormatterTool,
        NrqlFormatterTool,
        DiffTool,
        StringCaseTool,
        SubstringTool,
        RegexTool,
        LoremTool,
        UuidTool,
        ColorTool,
        TimestampTool,
        CronTool,
        QrTool,
        CpfTool,
        CnpjTool,
        PhoneTool,
        CardTool,
        TimeUnitTool,
        DataSizeUnitTool,
        DataRateUnitTool,
        LengthUnitTool,
        AreaUnitTool,
        VolumeUnitTool,
        MassUnitTool,
        TemperatureUnitTool,
        SpeedUnitTool,
    )

    private val byId: Map<String, Tool> = all.associateBy { it.id }

    fun byId(id: String): Tool? = byId[id]

    val default: Tool get() = all.first()

    fun search(query: String): List<Tool> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return all
        return all.filter {
            it.name.lowercase().contains(q) ||
                it.category.label.lowercase().contains(q) ||
                it.keywords.any { keyword -> keyword.lowercase().contains(q) }
        }
    }

    fun categorized(query: String = ""): List<Pair<Category, List<Tool>>> {
        val hits = search(query)
        return Category.entries
            .map { category -> category to hits.filter { it.category == category } }
            .filter { (_, tools) -> tools.isNotEmpty() }
    }
}
