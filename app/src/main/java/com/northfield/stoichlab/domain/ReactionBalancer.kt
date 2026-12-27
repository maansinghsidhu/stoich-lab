package com.northfield.stoichlab.domain

import java.math.BigInteger
import kotlin.math.abs

data class BalancedSpecies(
    val formula: String,
    val coefficient: Int,
    val molarMass: Double,
    val elementCounts: Map<String, Int>,
)

sealed interface BalanceResult {
    data class Success(
        val reactants: List<BalancedSpecies>,
        val products: List<BalancedSpecies>,
        val formattedEquation: String,
    ) : BalanceResult

    data class Error(val message: String) : BalanceResult
}

data class ReactantStoichSummary(
    val formula: String,
    val coefficient: Int,
    val molarMass: Double,
    val inputMassG: Double,
    val inputMoles: Double,
    val reactionExtent: Double,
    val isLimiting: Boolean,
    val excessRemainingG: Double,
)

data class ProductStoichSummary(
    val formula: String,
    val coefficient: Int,
    val molarMass: Double,
    val theoreticalMoles: Double,
    val theoreticalMassG: Double,
)

data class DimensionalStep(
    val title: String,
    val equationLine: String,
)

data class LimitingReagentResult(
    val balanced: BalanceResult.Success,
    val limitingReactants: List<String>,
    val reactantSummaries: List<ReactantStoichSummary>,
    val productSummaries: List<ProductStoichSummary>,
    val primaryProduct: ProductStoichSummary,
    val actualYieldG: Double?,
    val percentYield: Double?,
    val steps: List<DimensionalStep>,
)

object ReactionBalancer {
    private data class Rational(val num: BigInteger, val den: BigInteger) {
        init {
            require(den != BigInteger.ZERO) { "Zero denominator" }
        }

        operator fun plus(other: Rational): Rational =
            reduced(num * other.den + other.num * den, den * other.den)

        operator fun minus(other: Rational): Rational =
            reduced(num * other.den - other.num * den, den * other.den)

        operator fun times(other: Rational): Rational =
            reduced(num * other.num, den * other.den)

        operator fun div(other: Rational): Rational =
            reduced(num * other.den, den * other.num)

        operator fun unaryMinus(): Rational = Rational(-num, den)

        val isZero: Boolean get() = num == BigInteger.ZERO

        companion object {
            val ZERO = Rational(BigInteger.ZERO, BigInteger.ONE)
            val ONE = Rational(BigInteger.ONE, BigInteger.ONE)

            fun of(n: Int): Rational = Rational(BigInteger.valueOf(n.toLong()), BigInteger.ONE)

            fun reduced(n: BigInteger, d: BigInteger): Rational {
                if (n == BigInteger.ZERO) return ZERO
                val sign = if (d < BigInteger.ZERO) -BigInteger.ONE else BigInteger.ONE
                val absN = (n * sign).abs()
                val absD = (d * sign).abs()
                val g = absN.gcd(absD)
                return Rational((n * sign) / g, (d * sign) / g)
            }
        }
    }

    fun balance(rawEquation: String): BalanceResult {
        val cleaned = ChemicalFormulaParser.normalizeSubscripts(rawEquation.trim())
            .replace("→", "->")
            .replace("=>", "->")
            .replace("=", "->")
        val sides = cleaned.split("->")
        if (sides.size != 2) {
            return BalanceResult.Error("Use '->' or '=' to separate reactants and products.")
        }

        val reactantTokens = splitSpecies(sides[0])
        val productTokens = splitSpecies(sides[1])
        if (reactantTokens.isEmpty() || productTokens.isEmpty()) {
            return BalanceResult.Error("Provide at least one reactant and one product.")
        }

        val parsedReactants = mutableListOf<FormulaParseResult.Success>()
        for (token in reactantTokens) {
            when (val res = ChemicalFormulaParser.parse(stripLeadingCoefficient(token))) {
                is FormulaParseResult.Success -> parsedReactants += res
                is FormulaParseResult.Error -> return BalanceResult.Error("Reactant '$token': ${res.message}")
            }
        }

        val parsedProducts = mutableListOf<FormulaParseResult.Success>()
        for (token in productTokens) {
            when (val res = ChemicalFormulaParser.parse(stripLeadingCoefficient(token))) {
                is FormulaParseResult.Success -> parsedProducts += res
                is FormulaParseResult.Error -> return BalanceResult.Error("Product '$token': ${res.message}")
            }
        }

        val allSpecies = parsedReactants + parsedProducts
        val elements = allSpecies.flatMap { it.elementCounts.keys }.distinct()
        if (elements.isEmpty()) {
            return BalanceResult.Error("No elements found in equation.")
        }

        val numRows = elements.size
        val numCols = allSpecies.size
        val matrix = Array(numRows) { r ->
            val elem = elements[r]
            Array(numCols) { c ->
                val count = allSpecies[c].elementCounts[elem] ?: 0
                val signed = if (c < parsedReactants.size) count else -count
                Rational.of(signed)
            }
        }

        val pivotCols = rref(matrix, numRows, numCols)
        val freeCols = (0 until numCols).filter { it !in pivotCols }
        if (freeCols.size != 1) {
            return BalanceResult.Error(
                if (freeCols.isEmpty()) {
                    "Only trivial zero solution exists; check reactant and product formulas."
                } else {
                    "Equation is underdetermined (multiple independent reactions); separate reactions."
                },
            )
        }

        val freeCol = freeCols.first()
        val rawVector = Array(numCols) { Rational.ZERO }
        rawVector[freeCol] = Rational.ONE
        for ((rowIdx, pivotCol) in pivotCols.withIndex()) {
            rawVector[pivotCol] = -matrix[rowIdx][freeCol]
        }

        val intCoeffs = normalizeToPositiveIntegers(rawVector)
            ?: return BalanceResult.Error("Could not find positive integer coefficients for this reaction.")

        if (!verifyBalance(elements, parsedReactants.size, allSpecies, intCoeffs)) {
            return BalanceResult.Error("Element conservation verification failed.")
        }

        val reactants = parsedReactants.mapIndexed { i, sp ->
            BalancedSpecies(sp.formula, intCoeffs[i], sp.molarMass, sp.elementCounts)
        }
        val products = parsedProducts.mapIndexed { i, sp ->
            BalancedSpecies(sp.formula, intCoeffs[parsedReactants.size + i], sp.molarMass, sp.elementCounts)
        }

        val leftStr = reactants.joinToString(" + ") { formatTerm(it) }
        val rightStr = products.joinToString(" + ") { formatTerm(it) }
        return BalanceResult.Success(
            reactants = reactants,
            products = products,
            formattedEquation = "$leftStr -> $rightStr",
        )
    }

    fun solveLimitingReagent(
        balanced: BalanceResult.Success,
        reactantMassesG: Map<String, Double>,
        targetProductIndex: Int = 0,
        actualYieldG: Double? = null,
    ): LimitingReagentResult {
        val rData = balanced.reactants.map { sp ->
            val mass = (reactantMassesG[sp.formula] ?: 10.0).coerceAtLeast(0.0)
            val moles = if (sp.molarMass > 0.0) mass / sp.molarMass else 0.0
            val extent = moles / sp.coefficient.toDouble()
            Triple(sp, mass, moles to extent)
        }

        val minExtent = rData.minOf { it.third.second }
        val eps = 1e-9

        val reactantSummaries = rData.map { (sp, mass, molExtent) ->
            val (moles, extent) = molExtent
            val isLimiting = abs(extent - minExtent) <= eps * maxOf(1.0, minExtent)
            val consumedMoles = minExtent * sp.coefficient
            val excessMoles = (moles - consumedMoles).coerceAtLeast(0.0)
            ReactantStoichSummary(
                formula = sp.formula,
                coefficient = sp.coefficient,
                molarMass = sp.molarMass,
                inputMassG = mass,
                inputMoles = moles,
                reactionExtent = extent,
                isLimiting = isLimiting,
                excessRemainingG = excessMoles * sp.molarMass,
            )
        }

        val productSummaries = balanced.products.map { prod ->
            val mol = minExtent * prod.coefficient
            ProductStoichSummary(
                formula = prod.formula,
                coefficient = prod.coefficient,
                molarMass = prod.molarMass,
                theoreticalMoles = mol,
                theoreticalMassG = mol * prod.molarMass,
            )
        }

        val safeIdx = targetProductIndex.coerceIn(0, productSummaries.lastIndex)
        val primaryProduct = productSummaries[safeIdx]
        val limitingList = reactantSummaries.filter { it.isLimiting }.map { it.formula }
        val percentYield = if (actualYieldG != null && primaryProduct.theoreticalMassG > 0.0) {
            (actualYieldG / primaryProduct.theoreticalMassG) * 100.0
        } else {
            null
        }

        val steps = buildList {
            add(
                DimensionalStep(
                    title = "1. Balanced Stoichiometry",
                    equationLine = balanced.formattedEquation,
                ),
            )
            reactantSummaries.forEach { r ->
                add(
                    DimensionalStep(
                        title = "2. Moles of ${r.formula}",
                        equationLine = "${fmt(r.inputMassG, 2)} g × (1 mol / ${fmt(r.molarMass, 3)} g) = " +
                            "${fmt(r.inputMoles, 4)} mol ÷ ${r.coefficient} = ${fmt(r.reactionExtent, 4)} rxn mol",
                    ),
                )
            }
            val lim = reactantSummaries.first { it.isLimiting }
            add(
                DimensionalStep(
                    title = "3. Limiting Reagent",
                    equationLine = "${lim.formula} gives smallest extent (${fmt(lim.reactionExtent, 4)} mol)",
                ),
            )
            add(
                DimensionalStep(
                    title = "4. Theoretical Yield (${primaryProduct.formula})",
                    equationLine = "${fmt(lim.inputMoles, 4)} mol ${lim.formula} × " +
                        "(${primaryProduct.coefficient} mol ${primaryProduct.formula} / " +
                        "${lim.coefficient} mol ${lim.formula}) × " +
                        "${fmt(primaryProduct.molarMass, 3)} g/mol = " +
                        "${fmt(primaryProduct.theoreticalMassG, 3)} g",
                ),
            )
            if (actualYieldG != null && percentYield != null) {
                add(
                    DimensionalStep(
                        title = "5. Percent Yield",
                        equationLine = "(${fmt(actualYieldG, 3)} g / ${fmt(primaryProduct.theoreticalMassG, 3)} g) × " +
                            "100% = ${fmt(percentYield, 2)}%",
                    ),
                )
            }
        }

        return LimitingReagentResult(
            balanced = balanced,
            limitingReactants = limitingList,
            reactantSummaries = reactantSummaries,
            productSummaries = productSummaries,
            primaryProduct = primaryProduct,
            actualYieldG = actualYieldG,
            percentYield = percentYield,
            steps = steps,
        )
    }

    private fun splitSpecies(side: String): List<String> =
        side.split('+')
            .map { it.trim() }
            .filter { it.isNotEmpty() }

    private fun stripLeadingCoefficient(token: String): String {
        var idx = 0
        while (idx < token.length && token[idx].isDigit()) {
            idx++
        }
        return if (idx > 0 && idx < token.length && token[idx].isLetter()) {
            token.substring(idx)
        } else {
            token
        }
    }

    private fun formatTerm(sp: BalancedSpecies): String =
        if (sp.coefficient == 1) sp.formula else "${sp.coefficient}${sp.formula}"

    private fun rref(matrix: Array<Array<Rational>>, rows: Int, cols: Int): List<Int> {
        val pivots = mutableListOf<Int>()
        var r = 0
        for (c in 0 until cols) {
            if (r >= rows) break
            var pivot = r
            while (pivot < rows && matrix[pivot][c].isZero) {
                pivot++
            }
            if (pivot == rows) continue
            val temp = matrix[r]
            matrix[r] = matrix[pivot]
            matrix[pivot] = temp

            val pivotVal = matrix[r][c]
            for (j in c until cols) {
                matrix[r][j] = matrix[r][j] / pivotVal
            }
            for (i in 0 until rows) {
                if (i != r && !matrix[i][c].isZero) {
                    val factor = matrix[i][c]
                    for (j in c until cols) {
                        matrix[i][j] = matrix[i][j] - factor * matrix[r][j]
                    }
                }
            }
            pivots += c
            r++
        }
        return pivots
    }

    private fun normalizeToPositiveIntegers(vector: Array<Rational>): List<Int>? {
        val nonZero = vector.filter { !it.isZero }
        if (nonZero.size != vector.size) return null
        val sign = if (vector.first().num < BigInteger.ZERO) -BigInteger.ONE else BigInteger.ONE
        val lcmDen = vector.fold(BigInteger.ONE) { acc, r ->
            val d = r.den.abs()
            (acc / acc.gcd(d)) * d
        }
        val scaled = vector.map { r -> (r.num * sign * lcmDen) / r.den }
        if (scaled.any { it <= BigInteger.ZERO }) return null
        val gcdAll = scaled.fold(BigInteger.ZERO) { acc, v ->
            if (acc == BigInteger.ZERO) v else acc.gcd(v)
        }
        val normalized = scaled.map { it / gcdAll }
        if (normalized.any { it > BigInteger.valueOf(10_000L) }) return null
        return normalized.map { it.toInt() }
    }

    private fun verifyBalance(
        elements: List<String>,
        reactantCount: Int,
        species: List<FormulaParseResult.Success>,
        coeffs: List<Int>,
    ): Boolean {
        for (el in elements) {
            var left = 0L
            var right = 0L
            for (i in species.indices) {
                val count = (species[i].elementCounts[el] ?: 0).toLong() * coeffs[i].toLong()
                if (i < reactantCount) left += count else right += count
            }
            if (left != right || left <= 0L) return false
        }
        return true
    }

    private fun fmt(value: Double, decimals: Int): String =
        java.lang.String.format(java.util.Locale.US, "%.${decimals}f", value)
}
