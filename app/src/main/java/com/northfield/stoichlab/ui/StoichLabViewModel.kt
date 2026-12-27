package com.northfield.stoichlab.ui

import android.app.Activity
import android.app.Application
import android.graphics.Bitmap
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.northfield.stoichlab.StoichLabApp
import com.northfield.stoichlab.data.ai.StoichAiAnalyzer
import com.northfield.stoichlab.data.ai.StoichAiExtraction
import com.northfield.stoichlab.data.billing.BillingManager
import com.northfield.stoichlab.data.billing.BillingUiState
import com.northfield.stoichlab.data.billing.ProPlan
import com.northfield.stoichlab.data.export.WorksheetExporter
import com.northfield.stoichlab.data.local.LabWorkbookEntity
import com.northfield.stoichlab.data.local.SavedTitrationEntity
import com.northfield.stoichlab.data.local.StoichLabDatabase
import com.northfield.stoichlab.data.prefs.AppPreferences
import com.northfield.stoichlab.data.prefs.PreferencesRepository
import com.northfield.stoichlab.data.prefs.ThemeMode
import com.northfield.stoichlab.data.sync.CloudSyncRepository
import com.northfield.stoichlab.data.sync.SyncState
import com.northfield.stoichlab.domain.BalanceResult
import com.northfield.stoichlab.domain.ChemicalFormulaParser
import com.northfield.stoichlab.domain.ElementCategory
import com.northfield.stoichlab.domain.ElementInfo
import com.northfield.stoichlab.domain.FormulaParseResult
import com.northfield.stoichlab.domain.LimitingReagentResult
import com.northfield.stoichlab.domain.PeriodicTableData
import com.northfield.stoichlab.domain.ReactionBalancer
import com.northfield.stoichlab.domain.TitrationCurveResult
import com.northfield.stoichlab.domain.TitrationEngine
import com.northfield.stoichlab.domain.TitrationSystem
import com.northfield.stoichlab.widget.StoichLabWidget
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

enum class WorkbenchModule {
    STOICH,
    TITRATION,
    ORBITALS,
    WORKBOOKS,
}

data class StoichWorkbenchState(
    val formulaInput: String = "CuSO4·5H2O",
    val parseResult: FormulaParseResult = ChemicalFormulaParser.parse("CuSO4·5H2O"),
    val equationInput: String = "Fe + O2 -> Fe2O3",
    val reactantMassInputs: Map<String, String> = mapOf("Fe" to "28.0", "O2" to "16.0"),
    val actualYieldInput: String = "36.5",
    val balanceResult: BalanceResult = ReactionBalancer.balance("Fe + O2 -> Fe2O3"),
    val limitingResult: LimitingReagentResult? = null,
    val aiNotesInput: String = "",
    val aiLoading: Boolean = false,
    val aiExtraction: StoichAiExtraction? = null,
)

data class TitrationWorkbenchState(
    val system: TitrationSystem = TitrationSystem.WEAK_ACID_STRONG_BASE,
    val analyteMolarityInput: String = "0.10",
    val analyteVolumeInput: String = "25.0",
    val titrantMolarityInput: String = "0.10",
    val pkaInput: String = "4.76",
    val includeDiproticOverlay: Boolean = false,
    val scrubVolumeMl: Double = 25.0,
    val curve: TitrationCurveResult = TitrationEngine.computeCurve(
        system = TitrationSystem.WEAK_ACID_STRONG_BASE,
        analyteMolarity = 0.10,
        analyteVolumeMl = 25.0,
        titrantMolarity = 0.10,
        pka = 4.76,
    ),
)

data class OrbitalWorkbenchState(
    val searchQuery: String = "",
    val selectedCategory: ElementCategory? = null,
    val selectedElement: ElementInfo = PeriodicTableData.byAtomicNumber(29) ?: PeriodicTableData.elements.first(),
    val filteredElements: List<ElementInfo> = PeriodicTableData.elements,
)

class StoichLabViewModel @JvmOverloads constructor(
    application: Application,
    private val preferencesRepository: PreferencesRepository = PreferencesRepository(application),
    private val database: StoichLabDatabase = StoichLabDatabase.getInstance(application),
    private val aiAnalyzer: StoichAiAnalyzer = StoichAiAnalyzer(application),
) : AndroidViewModel(application) {
    private val dao = database.dao()
    private val billingManager = BillingManager(application, preferencesRepository)
    private val cloudSyncRepository = CloudSyncRepository(application, dao)

    private val _activeModule = MutableStateFlow(WorkbenchModule.STOICH)
    val activeModule: StateFlow<WorkbenchModule> = _activeModule.asStateFlow()

    private val _stoichState = MutableStateFlow(initialStoichState())
    val stoichState: StateFlow<StoichWorkbenchState> = _stoichState.asStateFlow()

    private val _titrationState = MutableStateFlow(TitrationWorkbenchState())
    val titrationState: StateFlow<TitrationWorkbenchState> = _titrationState.asStateFlow()

    private val _orbitalState = MutableStateFlow(OrbitalWorkbenchState())
    val orbitalState: StateFlow<OrbitalWorkbenchState> = _orbitalState.asStateFlow()

    private val _showProSheet = MutableStateFlow(false)
    val showProSheet: StateFlow<Boolean> = _showProSheet.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    val preferences: StateFlow<AppPreferences> = preferencesRepository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppPreferences())

    val billingState: StateFlow<BillingUiState> = billingManager.state
    val syncState: StateFlow<SyncState> = cloudSyncRepository.syncState

    val workbooks: StateFlow<List<LabWorkbookEntity>> = dao.observeWorkbooks()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val savedTitrations: StateFlow<List<SavedTitrationEntity>> = dao.observeTitrations()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        billingManager.start()
    }

    private fun initialStoichState(): StoichWorkbenchState {
        val balanced = ReactionBalancer.balance("Fe + O2 -> Fe2O3")
        val masses = mapOf("Fe" to "28.0", "O2" to "16.0")
        val lim = (balanced as? BalanceResult.Success)?.let {
            ReactionBalancer.solveLimitingReagent(
                balanced = it,
                reactantMassesG = masses.mapValues { e -> e.value.toDoubleOrNull() ?: 10.0 },
                actualYieldG = 36.5,
            )
        }
        return StoichWorkbenchState(
            balanceResult = balanced,
            reactantMassInputs = masses,
            limitingResult = lim,
        )
    }

    fun handleShortcutAction(action: String?) {
        when (action) {
            StoichLabApp.ACTION_MOLAR_MASS,
            StoichLabApp.ACTION_LIMITING_REAGENT,
            -> _activeModule.value = WorkbenchModule.STOICH
            StoichLabApp.ACTION_ORBITAL_LAB -> _activeModule.value = WorkbenchModule.ORBITALS
            StoichLabApp.ACTION_TITRATION -> _activeModule.value = WorkbenchModule.TITRATION
        }
    }

    fun selectModule(module: WorkbenchModule) {
        _activeModule.value = module
    }

    fun onResumeLifecycle() {
        billingManager.onResumeReconcile()
        cloudSyncRepository.refreshAuthSnapshot()
    }

    fun setFormulaInput(formula: String) {
        val parsed = ChemicalFormulaParser.parse(formula)
        _stoichState.update { it.copy(formulaInput = formula, parseResult = parsed) }
        if (parsed is FormulaParseResult.Success) {
            viewModelScope.launch {
                preferencesRepository.updateLatestStoichMetric(parsed.formula, parsed.molarMass)
                runCatching { StoichLabWidget().updateAll(getApplication()) }
            }
        }
    }

    fun applyFormulaPreset(formula: String) {
        setFormulaInput(formula)
    }

    fun setEquationInput(equation: String) {
        _stoichState.update { it.copy(equationInput = equation) }
    }

    fun applyEquationPreset(equation: String, masses: Map<String, String>) {
        _stoichState.update {
            it.copy(
                equationInput = equation,
                reactantMassInputs = masses,
                actualYieldInput = "",
            )
        }
        balanceAndSolve()
    }

    fun updateReactantMass(formula: String, massText: String) {
        _stoichState.update { prev ->
            val updated = prev.reactantMassInputs.toMutableMap()
            updated[formula] = massText
            prev.copy(reactantMassInputs = updated)
        }
        recomputeLimitingOnly()
    }

    fun setActualYieldInput(text: String) {
        _stoichState.update { it.copy(actualYieldInput = text) }
        recomputeLimitingOnly()
    }

    fun balanceAndSolve() {
        val current = _stoichState.value
        val balanced = ReactionBalancer.balance(current.equationInput)
        if (balanced is BalanceResult.Success) {
            val nextMasses = balanced.reactants.associate { sp ->
                sp.formula to (current.reactantMassInputs[sp.formula] ?: "10.0")
            }
            val numericMasses = nextMasses.mapValues { it.value.toDoubleOrNull() ?: 0.0 }
            val actual = current.actualYieldInput.toDoubleOrNull()
            val lim = ReactionBalancer.solveLimitingReagent(balanced, numericMasses, actualYieldG = actual)
            _stoichState.update {
                it.copy(
                    balanceResult = balanced,
                    reactantMassInputs = nextMasses,
                    limitingResult = lim,
                )
            }
        } else {
            _stoichState.update {
                it.copy(balanceResult = balanced, limitingResult = null)
            }
        }
    }

    private fun recomputeLimitingOnly() {
        val current = _stoichState.value
        val balanced = current.balanceResult as? BalanceResult.Success ?: return
        val numericMasses = balanced.reactants.associate { sp ->
            sp.formula to (current.reactantMassInputs[sp.formula]?.toDoubleOrNull() ?: 0.0)
        }
        val actual = current.actualYieldInput.toDoubleOrNull()
        val lim = ReactionBalancer.solveLimitingReagent(balanced, numericMasses, actualYieldG = actual)
        _stoichState.update { it.copy(limitingResult = lim) }
    }

    fun saveCurrentStoichWorkbook() {
        val st = _stoichState.value
        val parsed = st.parseResult as? FormulaParseResult.Success
        val lim = st.limitingResult
        val entity = LabWorkbookEntity(
            id = UUID.randomUUID().toString(),
            title = parsed?.formula ?: lim?.balanced?.formattedEquation ?: "Stoichiometry Note",
            formula = parsed?.formula ?: st.formulaInput,
            molarMassGPerMol = parsed?.molarMass ?: 0.0,
            equation = lim?.balanced?.formattedEquation ?: st.equationInput,
            limitingReagent = lim?.limitingReactants?.joinToString(", ").orEmpty(),
            theoreticalYieldG = lim?.primaryProduct?.theoreticalMassG ?: 0.0,
            percentYield = lim?.percentYield,
            notes = st.aiExtraction?.errorAnalysis.orEmpty(),
            updatedAtMillis = System.currentTimeMillis(),
        )
        viewModelScope.launch {
            dao.upsertWorkbook(entity)
            _statusBanner.value = "Saved ${entity.title} to Workbooks"
        }
    }

    fun setAiNotesInput(text: String) {
        _stoichState.update { it.copy(aiNotesInput = text) }
    }

    fun runAiAnalysis(bitmap: Bitmap?) {
        val notes = _stoichState.value.aiNotesInput
        viewModelScope.launch {
            _stoichState.update { it.copy(aiLoading = true) }
            val result = aiAnalyzer.analyze(notes, bitmap)
            _stoichState.update { it.copy(aiLoading = false, aiExtraction = result) }
        }
    }

    fun applyAiExtraction() {
        val ext = _stoichState.value.aiExtraction ?: return
        if (ext.formula.isNotBlank()) {
            setFormulaInput(ext.formula)
        }
        if (ext.equation.isNotBlank()) {
            val stringMasses = ext.reactantMasses.mapValues { it.value.toString() }
            applyEquationPreset(ext.equation, stringMasses)
        }
        _statusBanner.value = "Applied extracted data to Stoich Workbench"
    }

    fun selectTitrationSystem(system: TitrationSystem) {
        _titrationState.update {
            it.copy(
                system = system,
                pkaInput = system.defaultPka1.toString(),
            )
        }
        recomputeTitration()
    }

    fun updateTitrationInputs(
        analyteMolarity: String = _titrationState.value.analyteMolarityInput,
        analyteVolume: String = _titrationState.value.analyteVolumeInput,
        titrantMolarity: String = _titrationState.value.titrantMolarityInput,
        pka: String = _titrationState.value.pkaInput,
        diproticOverlay: Boolean = _titrationState.value.includeDiproticOverlay,
    ) {
        _titrationState.update {
            it.copy(
                analyteMolarityInput = analyteMolarity,
                analyteVolumeInput = analyteVolume,
                titrantMolarityInput = titrantMolarity,
                pkaInput = pka,
                includeDiproticOverlay = diproticOverlay,
            )
        }
        recomputeTitration()
    }

    private fun recomputeTitration() {
        val st = _titrationState.value
        val ma = st.analyteMolarityInput.toDoubleOrNull() ?: 0.10
        val va = st.analyteVolumeInput.toDoubleOrNull() ?: 25.0
        val mb = st.titrantMolarityInput.toDoubleOrNull() ?: 0.10
        val pka = st.pkaInput.toDoubleOrNull() ?: st.system.defaultPka1
        val proActive = preferences.value.isProActive
        val curve = TitrationEngine.computeCurve(
            system = st.system,
            analyteMolarity = ma,
            analyteVolumeMl = va,
            titrantMolarity = mb,
            pka = pka,
            pka2 = st.system.defaultPka2 ?: 4.27,
            includeDiproticOverlay = st.includeDiproticOverlay && proActive,
        )
        _titrationState.update {
            it.copy(
                curve = curve,
                scrubVolumeMl = curve.equivalenceVolumeMl.coerceIn(0.0, curve.maxVolumeMl),
            )
        }
        viewModelScope.launch {
            preferencesRepository.updateLatestTitrationMetric(curve.equivalenceVolumeMl, curve.equivalencePh)
            runCatching { StoichLabWidget().updateAll(getApplication()) }
        }
    }

    fun setTitrationScrubVolume(volumeMl: Double) {
        _titrationState.update { st ->
            st.copy(scrubVolumeMl = volumeMl.coerceIn(0.0, st.curve.maxVolumeMl))
        }
    }

    fun saveCurrentTitration() {
        val st = _titrationState.value
        val c = st.curve
        val entity = SavedTitrationEntity(
            id = UUID.randomUUID().toString(),
            title = "${st.system.defaultAnalyteName} + ${st.system.defaultTitrantName}",
            systemName = st.system.name,
            analyteMolarity = st.analyteMolarityInput.toDoubleOrNull() ?: 0.1,
            analyteVolumeMl = st.analyteVolumeInput.toDoubleOrNull() ?: 25.0,
            titrantMolarity = st.titrantMolarityInput.toDoubleOrNull() ?: 0.1,
            pka = st.pkaInput.toDoubleOrNull() ?: st.system.defaultPka1,
            eqVolumeMl = c.equivalenceVolumeMl,
            eqPh = c.equivalencePh,
            indicator = c.recommendedIndicator,
            updatedAtMillis = System.currentTimeMillis(),
        )
        viewModelScope.launch {
            dao.upsertTitration(entity)
            _statusBanner.value = "Saved titration curve (${entity.title})"
        }
    }

    fun updateOrbitalSearch(query: String) {
        _orbitalState.update { st ->
            st.copy(
                searchQuery = query,
                filteredElements = PeriodicTableData.search(query, st.selectedCategory),
            )
        }
    }

    fun selectElementCategory(category: ElementCategory?) {
        _orbitalState.update { st ->
            st.copy(
                selectedCategory = category,
                filteredElements = PeriodicTableData.search(st.searchQuery, category),
            )
        }
    }

    fun selectElement(element: ElementInfo) {
        _orbitalState.update { it.copy(selectedElement = element) }
    }

    fun deleteWorkbook(id: String) {
        viewModelScope.launch { dao.deleteWorkbook(id) }
    }

    fun deleteTitration(id: String) {
        viewModelScope.launch { dao.deleteTitration(id) }
    }

    fun buildWorkbooksCsvFile(): File {
        val csv = WorksheetExporter.buildWorkbooksCsv(workbooks.value, savedTitrations.value)
        return WorksheetExporter.writeTextShareFile(getApplication(), "stoichlab_workbooks.csv", csv)
    }

    fun buildLimitingCsvFile(): File? {
        val lim = _stoichState.value.limitingResult ?: return null
        val csv = WorksheetExporter.buildLimitingWorksheetCsv(lim)
        return WorksheetExporter.writeTextShareFile(getApplication(), "stoichlab_limiting_worksheet.csv", csv)
    }

    fun buildBackupJsonFile(): File {
        val json = WorksheetExporter.buildBackupJson(workbooks.value, savedTitrations.value)
        return WorksheetExporter.writeTextShareFile(getApplication(), "stoichlab_backup.json", json)
    }

    fun buildPdfReportFile(): File {
        return WorksheetExporter.generatePreLabPdfReport(getApplication(), workbooks.value, savedTitrations.value)
    }

    fun importBackupJson(rawText: String): Boolean {
        val payload = WorksheetExporter.parseBackupJson(rawText) ?: return false
        viewModelScope.launch {
            if (payload.workbooks.isNotEmpty()) {
                dao.upsertWorkbooks(payload.workbooks)
            }
            if (payload.titrations.isNotEmpty()) {
                dao.upsertTitrations(payload.titrations)
            }
            _statusBanner.value = "Imported ${payload.workbooks.size + payload.titrations.size} records"
        }
        return true
    }

    fun openProSheet() {
        _showProSheet.value = true
    }

    fun closeProSheet() {
        _showProSheet.value = false
    }

    fun launchPurchase(activity: Activity, plan: ProPlan) {
        billingManager.launchPurchase(activity, plan)
    }

    fun restorePurchases() {
        billingManager.refreshAll()
        _statusBanner.value = "Purchases refreshed"
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setDynamicColor(enabled) }
    }

    fun setDebugProPreview(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setDebugProPreview(enabled) }
    }

    fun signInWithGoogle(activity: Activity) {
        viewModelScope.launch {
            val res = cloudSyncRepository.signInWithGoogle(activity)
            res.onSuccess { label -> _statusBanner.value = "Signed in: $label" }
                .onFailure { err -> _statusBanner.value = err.message ?: "Sign-in unavailable" }
        }
    }

    fun signOut() {
        cloudSyncRepository.signOut()
        _statusBanner.value = "Signed out"
    }

    fun syncNow() {
        viewModelScope.launch {
            val res = cloudSyncRepository.syncRecords()
            res.onSuccess { count -> _statusBanner.value = "Synced $count records" }
                .onFailure { err -> _statusBanner.value = err.message ?: "Sync failed" }
        }
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    override fun onCleared() {
        super.onCleared()
        billingManager.destroy()
    }
}
