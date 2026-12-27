package com.northfield.stoichlab

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.northfield.stoichlab.data.ai.StoichAiAnalyzer
import com.northfield.stoichlab.data.export.WorksheetExporter
import com.northfield.stoichlab.data.local.LabWorkbookEntity
import com.northfield.stoichlab.data.local.StoichLabDatabase
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DataAndExportTest {
    private lateinit var db: StoichLabDatabase

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            StoichLabDatabase::class.java,
        ).allowMainThreadQueries().build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun csvFormulaInjectionIsEscaped() {
        assertEquals("\"'=CMD('calc')\"", WorksheetExporter.escapeCsvCell("=CMD('calc')"))
        assertEquals("\"'+1+1\"", WorksheetExporter.escapeCsvCell("+1+1"))
        assertEquals("\"'-2*3\"", WorksheetExporter.escapeCsvCell("-2*3"))
        assertEquals("\"'@SUM(A1:A2)\"", WorksheetExporter.escapeCsvCell("@SUM(A1:A2)"))
        assertEquals("\"'\\tcell\"".replace("\\t", "\t"), WorksheetExporter.escapeCsvCell("\tcell"))
        assertEquals("\"CuSO4\"", WorksheetExporter.escapeCsvCell("CuSO4"))
    }

    @Test
    fun jsonBackupRoundTripAndOversizeGuard() {
        val sample = LabWorkbookEntity(
            id = "w1",
            title = "Copper Sulfate",
            formula = "CuSO4·5H2O",
            molarMassGPerMol = 249.685,
            equation = "Fe + O2 -> Fe2O3",
            limitingReagent = "Fe",
            theoreticalYieldG = 40.04,
            percentYield = 91.2,
            notes = "Dry crucible",
            updatedAtMillis = 1_700_000_000L,
        )
        val raw = WorksheetExporter.buildBackupJson(listOf(sample), emptyList())
        val parsed = WorksheetExporter.parseBackupJson(raw)
        assertNotNull(parsed)
        assertEquals(1, parsed?.workbooks?.size)
        assertEquals("CuSO4·5H2O", parsed?.workbooks?.first()?.formula)

        val oversized = "x".repeat(WorksheetExporter.MAX_IMPORT_BYTES + 10)
        assertNull(WorksheetExporter.parseBackupJson(oversized))
    }

    @Test
    fun roomUpsertAndDeleteWorkCleanly() = runTest {
        val entity = LabWorkbookEntity(
            id = "exp-1",
            title = "Hydrate",
            formula = "CuSO4·5H2O",
            molarMassGPerMol = 249.685,
            equation = "",
            limitingReagent = "",
            theoreticalYieldG = 0.0,
            percentYield = null,
            notes = "",
            updatedAtMillis = 100L,
        )
        db.dao().upsertWorkbook(entity)
        assertEquals(1, db.dao().getAllWorkbooks().size)
        db.dao().upsertWorkbook(entity.copy(notes = "Updated"))
        assertEquals("Updated", db.dao().getAllWorkbooks().first().notes)
        db.dao().deleteWorkbook("exp-1")
        assertTrue(db.dao().getAllWorkbooks().isEmpty())
    }

    @Test
    fun aiOfflineDeterministicExtractorParsesEquationAndMasses() = runTest {
        val analyzer = StoichAiAnalyzer(ApplicationProvider.getApplicationContext())
        val ext = analyzer.deterministicFallback("React 28.0 g of Fe with 16.0 g of O2 in Fe + O2 -> Fe2O3")
        assertEquals("Fe + O2 -> Fe2O3", ext.equation)
        assertEquals(28.0, ext.reactantMasses["Fe"] ?: 0.0, 0.01)
        assertEquals(16.0, ext.reactantMasses["O2"] ?: 0.0, 0.01)
    }
}
