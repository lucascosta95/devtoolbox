package dev.devtoolbox.core.util

import kotlin.math.abs

data class UnitDef(
    val id: String,
    val symbol: String,
    val label: String,
    val group: String = "Conversões",
    val aliases: List<String> = emptyList(),
    val toBase: (Double) -> Double,
    val fromBase: (Double) -> Double,
)

fun linearUnit(
    id: String,
    symbol: String,
    label: String,
    factorToBase: Double,
    group: String = "Conversões",
    aliases: List<String> = emptyList(),
): UnitDef = UnitDef(
    id = id,
    symbol = symbol,
    label = label,
    group = group,
    aliases = aliases,
    toBase = { it * factorToBase },
    fromBase = { it / factorToBase },
)

fun divisorUnit(
    id: String,
    symbol: String,
    label: String,
    divisorToBase: Double,
    group: String = "Conversões",
    aliases: List<String> = emptyList(),
): UnitDef = UnitDef(
    id = id,
    symbol = symbol,
    label = label,
    group = group,
    aliases = aliases,
    toBase = { it / divisorToBase },
    fromBase = { it * divisorToBase },
)

sealed interface MeasureParseResult {
    data object Empty : MeasureParseResult
    data class Ok(val value: Double, val unit: UnitDef, val numericText: String) : MeasureParseResult
    data class Error(val message: String, val numericText: String) : MeasureParseResult
}

object UnitConvert {

    private val SPLIT_PATTERN = Regex(
        """^([+-]?(?:\d[\d_.,]*|[.,]\d[\d_]*)(?:[eE][+-]?\d+)?)(?:\s*(.*))?$""",
    )

    private val INCOMPLETE_EXPONENT = Regex("""^[+-]?(?:\d[\d_.,]*|[.,]\d[\d_]*)[eE][+-]?$""")

    private val DOT_THOUSANDS = Regex("""^\d{1,3}(?:\.\d{3})+$""")

    private val COMMA_THOUSANDS = Regex("""^\d{1,3}(?:,\d{3})+$""")

    private val BAD_UNDERSCORE = Regex("""^_|_$|_[.,eE]|[.,eE]_|__""")

    fun parseInput(
        raw: String,
        units: List<UnitDef>,
        selectedUnitId: String,
    ): MeasureParseResult {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return MeasureParseResult.Empty

        if (INCOMPLETE_EXPONENT.matches(trimmed)) {
            return MeasureParseResult.Error("Expoente incompleto em '$trimmed'.", raw)
        }

        val match = SPLIT_PATTERN.matchEntire(trimmed)
            ?: return MeasureParseResult.Error("Não reconheci '$trimmed' — informe um número válido.", raw)

        val numberPart = match.groupValues[1]
        val suffix = match.groupValues[2].trim()

        if (suffix.isNotEmpty() && (suffix == "e" || suffix == "E" || suffix.startsWith("e+") || suffix.startsWith("e-") || suffix.startsWith("E+") || suffix.startsWith("E-"))) {
            return MeasureParseResult.Error("Expoente inválido em '$trimmed'.", raw)
        }

        val parsed = parseNumber(numberPart)
            ?: return MeasureParseResult.Error("Número inválido: '$numberPart'.", raw)

        if (!parsed.isFinite()) {
            return MeasureParseResult.Error("Número grande demais para converter.", numberPart)
        }

        val fallback = units.firstOrNull { it.id == selectedUnitId } ?: units.first()
        if (suffix.isEmpty()) {
            return MeasureParseResult.Ok(parsed, fallback, raw)
        }

        if (suffix.first().isDigit()) {
            return MeasureParseResult.Error(
                "Não reconheci '$trimmed' — informe apenas um número e opcionalmente a unidade.",
                raw,
            )
        }

        val unit = resolveUnit(suffix, units)
            ?: return MeasureParseResult.Error(
                "Unidade '$suffix' não reconhecida. Use: ${units.joinToString(", ") { it.symbol }}.",
                numberPart,
            )

        return MeasureParseResult.Ok(parsed, unit, numberPart)
    }

    fun resolveUnit(token: String, units: List<UnitDef>): UnitDef? {
        val clean = token.trim()
        if (clean.isEmpty()) return null

        val exact = units.filter { unit ->
            unit.id == clean || unit.symbol == clean || clean in unit.aliases
        }
        if (exact.size == 1) return exact.single()

        val lowered = clean.lowercase()
        val insensitive = units.filter { unit ->
            unit.id.lowercase() == lowered ||
                unit.symbol.lowercase() == lowered ||
                unit.label.lowercase() == lowered ||
                unit.aliases.any { it.lowercase() == lowered }
        }
        return insensitive.singleOrNull()
    }

    fun parseNumber(text: String): Double? {
        if (text.isEmpty()) return null

        val sign = when (text[0]) {
            '+' -> "+"
            '-' -> "-"
            else -> ""
        }
        val unsigned = if (sign.isNotEmpty()) text.substring(1) else text
        if (unsigned.isEmpty() || BAD_UNDERSCORE.containsMatchIn(unsigned)) return null

        val expIndex = unsigned.indexOfFirst { it == 'e' || it == 'E' }
        val mantissaRaw = if (expIndex >= 0) unsigned.substring(0, expIndex) else unsigned
        val exponentPart = if (expIndex >= 0) unsigned.substring(expIndex) else ""

        val mantissa = normalizeMantissa(mantissaRaw.replace("_", "")) ?: return null
        return "$sign$mantissa$exponentPart".toDoubleOrNull()
    }

    private fun normalizeMantissa(raw: String): String? {
        if (raw.isEmpty() || raw.none { it.isDigit() }) return null

        val dots = raw.count { it == '.' }
        val commas = raw.count { it == ',' }

        return when {
            dots == 0 && commas == 0 -> raw
            dots == 1 && commas == 0 -> raw
            dots == 0 && commas == 1 -> raw.replace(',', '.')
            dots > 1 && commas == 0 -> if (DOT_THOUSANDS.matches(raw)) raw.replace(".", "") else null
            commas > 1 && dots == 0 -> if (COMMA_THOUSANDS.matches(raw)) raw.replace(",", "") else null
            else -> normalizeMixedSeparators(raw, dots, commas)
        }
    }

    private fun normalizeMixedSeparators(raw: String, dots: Int, commas: Int): String? {
        val lastDot = raw.lastIndexOf('.')
        val lastComma = raw.lastIndexOf(',')
        return if (lastComma > lastDot) {
            if (commas != 1) return null
            val intPart = raw.substring(0, lastComma)
            val fracPart = raw.substring(lastComma + 1)
            if (!DOT_THOUSANDS.matches(intPart) || fracPart.any { !it.isDigit() }) return null
            "${intPart.replace(".", "")}.$fracPart"
        } else {
            if (dots != 1) return null
            val intPart = raw.substring(0, lastDot)
            val fracPart = raw.substring(lastDot + 1)
            if (!COMMA_THOUSANDS.matches(intPart) || fracPart.any { !it.isDigit() }) return null
            "${intPart.replace(",", "")}.$fracPart"
        }
    }

    fun convert(value: Double, from: UnitDef, to: UnitDef): Double {
        if (from.id == to.id) return if (value == 0.0) 0.0 else value
        val converted = to.fromBase(from.toBase(value))
        return if (converted == 0.0) 0.0 else converted
    }

    fun formatNumber(value: Double): String {
        if (value.isNaN()) return "—"
        if (!value.isFinite()) return if (value > 0) "∞" else "-∞"
        val normalized = if (value == 0.0) 0.0 else value
        if (normalized == 0.0) return "0"

        val sign = if (normalized < 0.0) "-" else ""
        val magnitude = abs(normalized)

        if (magnitude < 1e-6 || magnitude >= 1e15) {
            val (digits, exp) = toDecimalParts(magnitude)
            val (roundedDigits, adjustedExp) = roundSignificant(digits, exp, 10)
            val trimmed = roundedDigits.trimEnd('0').ifEmpty { "0" }
            val mantissa = if (trimmed.length == 1) trimmed else "${trimmed[0]}.${trimmed.substring(1)}"
            return "${sign}${mantissa}e$adjustedExp"
        }

        val (rawDigits, rawExp) = toDecimalParts(magnitude)
        val sigLimit = if (rawExp < 0) 10 else 13
        val (sigDigits, sigExp) = roundSignificant(rawDigits, rawExp, sigLimit)
        val plain = formatPlain(sigDigits, sigExp, maxDecimals = 10)
        return if (plain == "0") "0" else "$sign$plain"
    }

    private fun toDecimalParts(magnitude: Double): Pair<String, Int> {
        val text = magnitude.toString()
        val expIndex = text.indexOfFirst { it == 'E' || it == 'e' }
        val mantissa = if (expIndex >= 0) text.substring(0, expIndex) else text
        val explicitExp = if (expIndex >= 0) text.substring(expIndex + 1).toInt() else 0

        val dotIndex = mantissa.indexOf('.')
        val rawDigits = if (dotIndex >= 0) mantissa.removeRange(dotIndex, dotIndex + 1) else mantissa
        val intDigits = if (dotIndex >= 0) dotIndex else mantissa.length

        val leadingZeros = rawDigits.indexOfFirst { it != '0' }.let { if (it < 0) rawDigits.length else it }
        val significant = rawDigits.substring(leadingZeros).ifEmpty { "0" }
        val exponent = explicitExp + intDigits - 1 - leadingZeros
        return significant to exponent
    }

    private fun roundSignificant(digits: String, exp: Int, maxSig: Int): Pair<String, Int> {
        if (digits.length <= maxSig) return digits to exp
        val roundUp = digits[maxSig] >= '5'
        val kept = digits.substring(0, maxSig).toCharArray()
        if (!roundUp) return kept.concatToString() to exp

        var carry = 1
        for (i in kept.lastIndex downTo 0) {
            val sum = (kept[i] - '0') + carry
            if (sum >= 10) {
                kept[i] = '0'
                carry = 1
            } else {
                kept[i] = ('0'.code + sum).toChar()
                carry = 0
                break
            }
        }
        return if (carry > 0) {
            ("1" + "0".repeat(maxSig - 1)) to (exp + 1)
        } else {
            kept.concatToString() to exp
        }
    }

    private fun formatPlain(digits: String, exp: Int, maxDecimals: Int): String {
        val (roundedDigits, adjustedExp) = if (exp >= 0) {
            roundSignificant(digits, exp, exp + 1 + maxDecimals)
        } else {
            digits to exp
        }

        val trimmed = roundedDigits.trimEnd('0').ifEmpty { return "0" }
        return if (adjustedExp >= 0) {
            val intLen = adjustedExp + 1
            if (trimmed.length <= intLen) {
                trimmed + "0".repeat(intLen - trimmed.length)
            } else {
                trimmed.substring(0, intLen) + "." + trimmed.substring(intLen)
            }
        } else {
            val leadingZeros = -adjustedExp - 1
            "0." + "0".repeat(leadingZeros) + trimmed
        }
    }
}
