package com.northfield.stoichlab.ui

import android.app.Activity
import android.app.Application
import android.graphics.Bitmap
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

enum class WorkbenchModule {
    STOICH,
    TITRATION,
    ORBITALS,
    WORKBOOKS,
}

enum class ExportFormat {
    WORKBOOKS_CSV,
    LIMITING_CSV,
    BACKUP_JSON,
    PRELAB_PDF,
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
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
    private val preferencesRepository: PreferencesRepository = PreferencesRepository(application),
    private val database: StoichLabDatabase = StoichLabDatabase.getInstance(application),
    private val aiAnalyzer: StoichAiAnalyzer = StoichAiAnalyzer(application),
) : AndroidViewModel(application) {
    private val dao = database.dao()
    private val billingManager = BillingManager(application, preferencesRepository)
    private val cloudSyncRepository = CloudSyncRepository(application, dao)

    private val _activeModule = MutableStateFlow(
        savedStateHandle.get<String>(KEY_MODULE)
            ?.let { name -> runCatching { WorkbenchModule.valueOf(name) }.getOrNull() }
            ?: WorkbenchModule.STOICH,
    )
    val activeModule: StateFlow<WorkbenchModule> = _activeModule.asStateFlow()

    private val _stoichState = MutableStateFlow(initialStoichState())
    val stoichState: StateFlow<StoichWorkbenchState> = _stoichState.asStateFlow()

    private val _titrationState = MutableStateFlow(
        run {
            val sys = savedStateHandle.get<String>(KEY_TITRATION_SYS)
                ?.let { name -> runCatching { TitrationSystem.valueOf(name) }.getOrNull() }
                ?: TitrationSystem.WEAK_ACID_STRONG_BASE
            TitrationWorkbenchState(
                system = sys,
                pkaInput = sys.defaultPka1.toString(),
                curve = TitrationEngine.computeCurve(
                    system = sys,
                    analyteMolarity = 0.10,
                    analyteVolumeMl = 25.0,
                    titrantMolarity = 0.10,
                    pka = sys.defaultPka1,
                ),
            )
        },
    )
    val titrationState: StateFlow<TitrationWorkbenchState> = _titrationState.asStateFlow()

    private val _orbitalState = MutableStateFlow(
        run {
            val z = savedStateHandle.get<Int>(KEY_ORBITAL_Z) ?: 29
            val el = PeriodicTableData.byAtomicNumber(z) ?: PeriodicTableData.elements.first()
            OrbitalWorkbenchState(selectedElement = el)
        },
    )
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
        val formula = savedStateHandle.get<String>(KEY_FORMULA) ?: "CuSO4·5H2O"
        val parsed = ChemicalFormulaParser.parse(formula)
        val equation = savedStateHandle.get<String>(KEY_EQUATION) ?: "Fe + O2 -> Fe2O3"
        val balanced = ReactionBalancer.balance(equation)
        val defaultFeMasses = mapOf("Fe" to "28.0", "O2" to "16.0")
        val masses = if (equation == "Fe + O2 -> Fe2O3") {
            defaultFeMasses
        } else {
            (balanced as? BalanceResult.Success)?.reactants?.associate { it.formula to "10.0" }.orEmpty()
        }
        val actualYield = if (equation == "Fe + O2 -> Fe2O3") "36.5" else ""
        val lim = (balanced as? BalanceResult.Success)?.let {
            ReactionBalancer.solveLimitingReagent(
                balanced = it,
                reactantMassesG = masses.mapValues { e -> e.value.toDoubleOrNull() ?: 10.0 },
                actualYieldG = actualYield.toDoubleOrNull(),
            )
        }
        return StoichWorkbenchState(
            formulaInput = formula,
            parseResult = parsed,
            equationInput = equation,
            balanceResult = balanced,
            reactantMassInputs = masses,
            actualYieldInput = actualYield,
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
        savedStateHandle[KEY_MODULE] = _activeModule.value.name
    }

    fun selectModule(module: WorkbenchModule) {
        _activeModule.value = module
        savedStateHandle[KEY_MODULE] = module.name
    }

    fun onResumeLifecycle() {
        billingManager.onResumeReconcile()
        cloudSyncRepository.refreshAuthSnapshot()
    }

    fun setFormulaInput(formula: String) {
        savedStateHandle[KEY_FORMULA] = formula
        val parsed = ChemicalFormulaParser.parse(formula)
        _stoichState.update { it.copy(formulaInput = formula, parseResult = parsed) }
        if (parsed is FormulaParseResult.Success) {
            viewModelScope.launch {
                preferencesRepository.updateLatestStoichMetric(parsed.formula, parsed.molarMass)
                runCatching { StoichLabWidget().updateAll(getApplication()) }
            }
        }
    }

    fun updateEquationWorkbench(
        equation: String = _stoichState.value.equationInput,
        masses: Map<String, String> = _stoichState.value.reactantMassInputs,
        actualYield: String = _stoichState.value.actualYieldInput,
        rebalance: Boolean = false,
    ) {
        savedStateHandle[KEY_EQUATION] = equation
        _stoichState.update {
            it.copy(equationInput = equation, reactantMassInputs = masses, actualYieldInput = actualYield)
        }
        if (rebalance) {
            val balanced = ReactionBalancer.balance(equation)
            if (balanced is BalanceResult.Success) {
                val nextMasses = balanced.reactants.associate { sp -> sp.formula to (masses[sp.formula] ?: "10.0") }
                val lim = ReactionBalancer.solveLimitingReagent(
                    balanced = balanced,
                    reactantMassesG = nextMasses.mapValues { it.value.toDoubleOrNull() ?: 0.0 },
                    actualYieldG = actualYield.toDoubleOrNull(),
                )
                _stoichState.update {
                    it.copy(balanceResult = balanced, reactantMassInputs = nextMasses, limitingResult = lim)
                }
            } else {
                _stoichState.update { it.copy(balanceResult = balanced, limitingResult = null) }
            }
        } else {
            val balanced = _stoichState.value.balanceResult as? BalanceResult.Success ?: return
            val lim = ReactionBalancer.solveLimitingReagent(
                balanced = balanced,
                reactantMassesG = masses.mapValues { it.value.toDoubleOrNull() ?: 0.0 },
                actualYieldG = actualYield.toDoubleOrNull(),
            )
            _stoichState.update { it.copy(limitingResult = lim) }
        }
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
        if (ext.formula.isNotBlank()) setFormulaInput(ext.formula)
        if (ext.equation.isNotBlank()) {
            updateEquationWorkbench(
                equation = ext.equation,
                masses = ext.reactantMasses.mapValues { it.value.toString() },
                actualYield = ext.actualYieldG?.toString().orEmpty(),
                rebalance = true,
            )
        }
        _statusBanner.value = "Applied extracted data to Stoich Workbench"
    }

    fun updateTitration(
        system: TitrationSystem = _titrationState.value.system,
        analyteMolarity: String = _titrationState.value.analyteMolarityInput,
        analyteVolume: String = _titrationState.value.analyteVolumeInput,
        titrantMolarity: String = _titrationState.value.titrantMolarityInput,
        pka: String = _titrationState.value.pkaInput,
        diproticOverlay: Boolean = _titrationState.value.includeDiproticOverlay,
    ) {
        savedStateHandle[KEY_TITRATION_SYS] = system.name
        val curve = TitrationEngine.computeCurve(
            system = system,
            analyteMolarity = analyteMolarity.toDoubleOrNull() ?: 0.10,
            analyteVolumeMl = analyteVolume.toDoubleOrNull() ?: 25.0,
            titrantMolarity = titrantMolarity.toDoubleOrNull() ?: 0.10,
            pka = pka.toDoubleOrNull() ?: system.defaultPka1,
            pka2 = system.defaultPka2 ?: 4.27,
            includeDiproticOverlay = diproticOverlay && preferences.value.isProActive,
        )
        _titrationState.update {
            it.copy(
                system = system,
                analyteMolarityInput = analyteMolarity,
                analyteVolumeInput = analyteVolume,
                titrantMolarityInput = titrantMolarity,
                pkaInput = pka,
                includeDiproticOverlay = diproticOverlay,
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

    fun updateOrbitalFilter(
        query: String = _orbitalState.value.searchQuery,
        category: ElementCategory? = _orbitalState.value.selectedCategory,
    ) {
        _orbitalState.update { st ->
            st.copy(
                searchQuery = query,
                selectedCategory = category,
                filteredElements = PeriodicTableData.search(query, category),
            )
        }
    }

    fun selectElement(element: ElementInfo) {
        savedStateHandle[KEY_ORBITAL_Z] = element.atomicNumber
        _orbitalState.update { it.copy(selectedElement = element) }
    }

    fun deleteRecord(id: String, isTitration: Boolean) {
        viewModelScope.launch {
            if (isTitration) dao.deleteTitration(id) else dao.deleteWorkbook(id)
            cloudSyncRepository.deleteRemoteRecord(id, isTitration)
        }
    }

    suspend fun buildExportFile(format: ExportFormat): File? = withContext(Dispatchers.IO) {
        when (format) {
            ExportFormat.WORKBOOKS_CSV -> WorksheetExporter.writeTextShareFile(
                getApplication(),
                "stoichlab_workbooks.csv",
                WorksheetExporter.buildWorkbooksCsv(workbooks.value, savedTitrations.value),
            )
            ExportFormat.LIMITING_CSV -> _stoichState.value.limitingResult?.let { lim ->
                WorksheetExporter.writeTextShareFile(
                    getApplication(),
                    "stoichlab_limiting_worksheet.csv",
                    WorksheetExporter.buildLimitingWorksheetCsv(lim),
                )
            }
            ExportFormat.BACKUP_JSON -> WorksheetExporter.writeTextShareFile(
                getApplication(),
                "stoichlab_backup.json",
                WorksheetExporter.buildBackupJson(workbooks.value, savedTitrations.value),
            )
            ExportFormat.PRELAB_PDF -> WorksheetExporter.generatePreLabPdfReport(
                getApplication(),
                workbooks.value,
                savedTitrations.value,
            )
        }
    }

    fun importBackupJson(rawText: String): Boolean {
        val payload = WorksheetExporter.parseBackupJson(rawText) ?: return false
        viewModelScope.launch {
            if (payload.workbooks.isNotEmpty()) dao.upsertWorkbooks(payload.workbooks)
            if (payload.titrations.isNotEmpty()) dao.upsertTitrations(payload.titrations)
            _statusBanner.value = "Imported ${payload.workbooks.size + payload.titrations.size} records"
        }
        return true
    }

    fun setProSheetVisible(visible: Boolean) {
        _showProSheet.value = visible
    }

    fun handleBillingAction(activity: Activity?, plan: ProPlan?, restore: Boolean = false) {
        if (restore) {
            billingManager.refreshAll()
            _statusBanner.value = "Purchases refreshed"
        } else if (activity != null && plan != null) {
            billingManager.launchPurchase(activity, plan)
        }
    }

    fun updatePreference(
        themeMode: ThemeMode? = null,
        dynamicColor: Boolean? = null,
        debugPro: Boolean? = null,
    ) {
        viewModelScope.launch {
            themeMode?.let { preferencesRepository.setThemeMode(it) }
            dynamicColor?.let { preferencesRepository.setDynamicColor(it) }
            debugPro?.let { preferencesRepository.setDebugProPreview(it) }
        }
    }

    fun handleSyncAction(activity: Activity? = null, signOut: Boolean = false, syncNow: Boolean = false) {
        when {
            signOut -> {
                cloudSyncRepository.signOut()
                _statusBanner.value = "Signed out"
            }
            syncNow -> viewModelScope.launch {
                cloudSyncRepository.syncRecords()
                    .onSuccess { count -> _statusBanner.value = "Synced $count records" }
                    .onFailure { err -> _statusBanner.value = err.message ?: "Sync failed" }
            }
            activity != null -> viewModelScope.launch {
                cloudSyncRepository.signInWithGoogle(activity)
                    .onSuccess { label -> _statusBanner.value = "Signed in: $label" }
                    .onFailure { err -> _statusBanner.value = err.message ?: "Sign-in unavailable" }
            }
        }
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    override fun onCleared() {
        super.onCleared()
        billingManager.destroy()
    }

    private companion object {
        const val KEY_MODULE = "active_module"
        const val KEY_FORMULA = "stoich_formula"
        const val KEY_EQUATION = "stoich_equation"
        const val KEY_TITRATION_SYS = "titration_system"
        const val KEY_ORBITAL_Z = "orbital_z"
    }
}
