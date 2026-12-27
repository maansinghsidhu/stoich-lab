package com.northfield.stoichlab

import com.northfield.stoichlab.domain.BalanceResult
import com.northfield.stoichlab.domain.ChemicalFormulaParser
import com.northfield.stoichlab.domain.FormulaParseResult
import com.northfield.stoichlab.domain.PeriodicTableData
import com.northfield.stoichlab.domain.ReactionBalancer
import com.northfield.stoichlab.domain.TitrationEngine
import com.northfield.stoichlab.domain.TitrationSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainChemistryTest {
    @Test
    fun parseWaterAndNestedComplexesAndHydrates() {
        val h2o = ChemicalFormulaParser.parse("H2O") as FormulaParseResult.Success
        assertEquals(18.015, h2o.molarMass, 0.01)

        val calciumPhosphate = ChemicalFormulaParser.parse("Ca3(PO4)2") as FormulaParseResult.Success
        assertEquals(3, calciumPhosphate.elementCounts["Ca"])
        assertEquals(2, calciumPhosphate.elementCounts["P"])
        assertEquals(8, calciumPhosphate.elementCounts["O"])
        assertEquals(310.174, calciumPhosphate.molarMass, 0.05)

        val ferrocyanide = ChemicalFormulaParser.parse("K4[Fe(CN)6]") as FormulaParseResult.Success
        assertEquals(4, ferrocyanide.elementCounts["K"])
        assertEquals(1, ferrocyanide.elementCounts["Fe"])
        assertEquals(6, ferrocyanide.elementCounts["C"])
        assertEquals(6, ferrocyanide.elementCounts["N"])

        val hydrate = ChemicalFormulaParser.parse("CuSO4·5H2O") as FormulaParseResult.Success
        assertEquals(9, hydrate.elementCounts["O"])
        assertEquals(10, hydrate.elementCounts["H"])
        assertEquals(249.685, hydrate.molarMass, 0.05)

        val unicodeSub = ChemicalFormulaParser.parse("H₂SO₄") as FormulaParseResult.Success
        assertEquals(98.079, unicodeSub.molarMass, 0.05)
    }

    @Test
    fun parseRejectsMalformedFormulasSafely() {
        assertTrue(ChemicalFormulaParser.parse("") is FormulaParseResult.Error)
        assertTrue(ChemicalFormulaParser.parse("Ca(PO4") is FormulaParseResult.Error)
        assertTrue(ChemicalFormulaParser.parse("Xx2O3") is FormulaParseResult.Error)
        assertTrue(ChemicalFormulaParser.parse("()") is FormulaParseResult.Error)
    }

    @Test
    fun balanceComplexReactionsAndLimitingReagent() {
        val iron = ReactionBalancer.balance("Fe + O2 -> Fe2O3") as BalanceResult.Success
        assertEquals("4Fe + 3O2 -> 2Fe2O3", iron.formattedEquation)

        val propane = ReactionBalancer.balance("C3H8 + O2 -> CO2 + H2O") as BalanceResult.Success
        assertEquals("C3H8 + 5O2 -> 3CO2 + 4H2O", propane.formattedEquation)

        val redox = ReactionBalancer.balance("KMnO4 + HCl -> KCl + MnCl2 + H2O + Cl2") as BalanceResult.Success
        assertEquals("2KMnO4 + 16HCl -> 2KCl + 2MnCl2 + 8H2O + 5Cl2", redox.formattedEquation)

        val lim = ReactionBalancer.solveLimitingReagent(
            balanced = iron,
            reactantMassesG = mapOf("Fe" to 28.0, "O2" to 16.0),
            actualYieldG = 36.5,
        )
        assertEquals(listOf("Fe"), lim.limitingReactants)
        assertEquals(40.04, lim.primaryProduct.theoreticalMassG, 0.1)
        assertEquals(91.16, lim.percentYield ?: 0.0, 0.3)
    }

    @Test
    fun titrationCurveAccuracyAcrossSystems() {
        val strong = TitrationEngine.computeCurve(
            system = TitrationSystem.STRONG_ACID_STRONG_BASE,
            analyteMolarity = 0.10,
            analyteVolumeMl = 25.0,
            titrantMolarity = 0.10,
            pka = -6.3,
        )
        assertEquals(25.0, strong.equivalenceVolumeMl, 0.01)
        assertEquals(7.0, strong.equivalencePh, 0.02)

        val weakAcid = TitrationEngine.computeCurve(
            system = TitrationSystem.WEAK_ACID_STRONG_BASE,
            analyteMolarity = 0.10,
            analyteVolumeMl = 25.0,
            titrantMolarity = 0.10,
            pka = 4.76,
            includeDiproticOverlay = true,
        )
        assertEquals(25.0, weakAcid.equivalenceVolumeMl, 0.01)
        assertTrue(weakAcid.equivalencePh > 8.0)
        assertEquals(4.76, weakAcid.interpolatePhAt(12.5), 0.08)
        assertTrue(weakAcid.diproticOverlayPoints.isNotEmpty())

        val diprotic = TitrationEngine.computeCurve(
            system = TitrationSystem.DIPROTIC_ACID_STRONG_BASE,
            analyteMolarity = 0.10,
            analyteVolumeMl = 25.0,
            titrantMolarity = 0.10,
            pka = 1.25,
            pka2 = 4.27,
        )
        assertEquals(50.0, diprotic.secondEquivalenceVolumeMl ?: 0.0, 0.01)
    }

    @Test
    fun periodicTableHasAll118ElementsAndAufbauExceptions() {
        assertEquals(118, PeriodicTableData.elements.size)
        val copper = PeriodicTableData.bySymbol("Cu")!!
        assertEquals(listOf(2, 8, 18, 1), copper.shells)
        assertEquals(1, copper.valenceElectrons)
        assertTrue(copper.aufbauConfig.contains("3d¹⁰ 4s¹"))

        val chromium = PeriodicTableData.byAtomicNumber(24)!!
        assertEquals(listOf(2, 8, 13, 1), chromium.shells)
    }
}
