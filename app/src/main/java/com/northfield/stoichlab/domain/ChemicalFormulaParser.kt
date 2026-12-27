package com.northfield.stoichlab.domain

data class ElementMassFraction(
    val symbol: String,
    val name: String,
    val count: Int,
    val subtotalMass: Double,
    val percentByMass: Double,
)

sealed interface FormulaParseResult {
    data class Success(
        val formula: String,
        val molarMass: Double,
        val elementCounts: Map<String, Int>,
        val breakdown: List<ElementMassFraction>,
    ) : FormulaParseResult

    data class Error(val message: String) : FormulaParseResult
}

object ChemicalFormulaParser {
    private const val MAX_FORMULA_LEN = 128
    private const val MAX_NESTING_DEPTH = 16
    private const val MAX_MULTIPLIER = 10_000

    fun normalizeSubscripts(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                '₀' -> sb.append('0')
                '₁' -> sb.append('1')
                '₂' -> sb.append('2')
                '₃' -> sb.append('3')
                '₄' -> sb.append('4')
                '₅' -> sb.append('5')
                '₆' -> sb.append('6')
                '₇' -> sb.append('7')
                '₈' -> sb.append('8')
                '₉' -> sb.append('9')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun parse(rawFormula: String): FormulaParseResult {
        val trimmed = normalizeSubscripts(rawFormula.trim())
            .replace(" ", "")
            .replace(Regex("\\^\\d*[+-]?$"), "")
        if (trimmed.isEmpty()) {
            return FormulaParseResult.Error("Formula cannot be empty.")
        }
        if (trimmed.length > MAX_FORMULA_LEN) {
            return FormulaParseResult.Error("Formula exceeds $MAX_FORMULA_LEN characters.")
        }

        val totalCounts = LinkedHashMap<String, Int>()
        for (rawSegment in trimmed.split('·', '*', '.')) {
            val err = parseHydrateSegment(rawSegment, rawFormula, totalCounts)
            if (err != null) return err
        }

        if (totalCounts.isEmpty()) {
            return FormulaParseResult.Error("No chemical elements found.")
        }
        return buildSuccessResult(rawFormula.trim(), totalCounts)
    }

    private fun parseHydrateSegment(
        rawSegment: String,
        rawFormula: String,
        totalCounts: MutableMap<String, Int>,
    ): FormulaParseResult.Error? {
        if (rawSegment.isEmpty()) {
            return FormulaParseResult.Error("Empty hydrate segment in '$rawFormula'.")
        }
        var idx = 0
        while (idx < rawSegment.length && rawSegment[idx].isDigit()) {
            idx++
        }
        val segmentMultiplier = if (idx > 0) {
            val parsed = rawSegment.substring(0, idx).toIntOrNull()
                ?: return FormulaParseResult.Error("Hydrate multiplier too large.")
            if (parsed <= 0 || parsed > MAX_MULTIPLIER) {
                return FormulaParseResult.Error("Invalid hydrate multiplier: $parsed.")
            }
            parsed
        } else {
            1
        }
        val body = rawSegment.substring(idx)
        if (body.isEmpty()) {
            return FormulaParseResult.Error("Missing formula after multiplier in '$rawSegment'.")
        }
        val segmentCounts = SegmentParser(body).parseRoot()
            ?: return FormulaParseResult.Error("Invalid syntax or unknown element in '$rawSegment'.")
        for ((symbol, count) in segmentCounts) {
            val total = (totalCounts[symbol] ?: 0).toLong() + count.toLong() * segmentMultiplier.toLong()
            if (total > Int.MAX_VALUE / 2) {
                return FormulaParseResult.Error("Atom count overflow.")
            }
            totalCounts[symbol] = total.toInt()
        }
        return null
    }

    private fun buildSuccessResult(
        formula: String,
        totalCounts: Map<String, Int>,
    ): FormulaParseResult {
        var molarMass = 0.0
        val triples = totalCounts.entries.map { (symbol, count) ->
            val el = PeriodicTableData.bySymbol(symbol)
                ?: return FormulaParseResult.Error("Unknown element '$symbol'.")
            val subtotal = el.atomicMass * count
            molarMass += subtotal
            Triple(el, count, subtotal)
        }
        val breakdown = triples.map { (el, count, subtotal) ->
            ElementMassFraction(
                symbol = el.symbol,
                name = el.name,
                count = count,
                subtotalMass = subtotal,
                percentByMass = if (molarMass > 0.0) (subtotal / molarMass) * 100.0 else 0.0,
            )
        }
        return FormulaParseResult.Success(
            formula = formula,
            molarMass = molarMass,
            elementCounts = totalCounts,
            breakdown = breakdown,
        )
    }

    private class SegmentParser(private val text: String) {
        private var pos = 0

        fun parseRoot(): Map<String, Int>? {
            val result = parseGroup(expectedClose = null, depth = 0) ?: return null
            if (pos != text.length) return null
            return result
        }

        private fun parseGroup(expectedClose: Char?, depth: Int): Map<String, Int>? {
            if (depth > MAX_NESTING_DEPTH) return null
            val counts = LinkedHashMap<String, Int>()
            while (pos < text.length) {
                val ch = text[pos]
                if (expectedClose != null && ch == expectedClose) {
                    pos++
                    return counts
                }
                val closeForOpen = matchingClose(ch)
                if (closeForOpen != null) {
                    pos++
                    val inner = parseGroup(closeForOpen, depth + 1) ?: return null
                    if (inner.isEmpty()) return null
                    val mult = readMultiplier() ?: return null
                    mergeCounts(counts, inner, mult)
                } else if (ch in 'A'..'Z') {
                    val symbol = readElementSymbol() ?: return null
                    val mult = readMultiplier() ?: return null
                    val sum = (counts[symbol] ?: 0).toLong() + mult.toLong()
                    if (sum > Int.MAX_VALUE / 2) return null
                    counts[symbol] = sum.toInt()
                } else {
                    return null
                }
            }
            return if (expectedClose == null) counts else null
        }

        private fun matchingClose(open: Char): Char? = when (open) {
            '(' -> ')'
            '[' -> ']'
            '{' -> '}'
            else -> null
        }

        private fun readElementSymbol(): String? {
            val start = pos
            pos++
            while (pos < text.length && text[pos] in 'a'..'z') {
                pos++
            }
            val candidate = text.substring(start, pos)
            if (PeriodicTableData.bySymbol(candidate) != null) {
                return candidate
            }
            if (candidate.length > 2) {
                val twoChar = candidate.substring(0, 2)
                if (PeriodicTableData.bySymbol(twoChar) != null) {
                    pos = start + 2
                    return twoChar
                }
            }
            if (candidate.length > 1) {
                val oneChar = candidate.substring(0, 1)
                if (PeriodicTableData.bySymbol(oneChar) != null) {
                    pos = start + 1
                    return oneChar
                }
            }
            return null
        }

        private fun readMultiplier(): Int? {
            val start = pos
            while (pos < text.length && text[pos].isDigit()) {
                pos++
            }
            if (pos == start) return 1
            val parsed = text.substring(start, pos).toIntOrNull() ?: return null
            if (parsed <= 0 || parsed > MAX_MULTIPLIER) return null
            return parsed
        }

        private fun mergeCounts(
            target: MutableMap<String, Int>,
            addition: Map<String, Int>,
            multiplier: Int,
        ) {
            for ((symbol, count) in addition) {
                target[symbol] = (target[symbol] ?: 0) + count * multiplier
            }
        }
    }
}
