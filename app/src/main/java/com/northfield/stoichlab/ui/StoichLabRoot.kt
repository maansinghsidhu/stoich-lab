package com.northfield.stoichlab.ui

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.northfield.stoichlab.R
import com.northfield.stoichlab.domain.FormulaParseResult
import com.northfield.stoichlab.ui.components.ProPaywallSheet
import com.northfield.stoichlab.ui.screens.OrbitalScreen
import com.northfield.stoichlab.ui.screens.StoichCallbacks
import com.northfield.stoichlab.ui.screens.StoichScreen
import com.northfield.stoichlab.ui.screens.TitrationScreen
import com.northfield.stoichlab.ui.screens.WorkbooksCallbacks
import com.northfield.stoichlab.ui.screens.WorkbooksScreen
import com.northfield.stoichlab.ui.theme.StoichLabTheme
import com.northfield.stoichlab.ui.theme.TabularMonoBody
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

@Composable
fun StoichLabRoot(viewModel: StoichLabViewModel) {
    val activeModule by viewModel.activeModule.collectAsState()
    val stoichState by viewModel.stoichState.collectAsState()
    val titrationState by viewModel.titrationState.collectAsState()
    val preferences by viewModel.preferences.collectAsState()
    val billingState by viewModel.billingState.collectAsState()
    val showProSheet by viewModel.showProSheet.collectAsState()
    val statusBanner by viewModel.statusBanner.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner) {
        statusBanner?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    StoichLabTheme(
        themeMode = preferences.themeMode,
        dynamicColorEnabled = preferences.dynamicColorEnabled,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .semantics { testTagsAsResourceId = true },
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useSideRail = maxWidth >= 600.dp
                Scaffold(
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    topBar = {
                        LiveDimensionalRailBar(
                            stoichState = stoichState,
                            titrationState = titrationState,
                            isProActive = preferences.isProActive,
                            onProClick = { viewModel.setProSheetVisible(true) },
                        )
                    },
                    bottomBar = {
                        if (!useSideRail) {
                            WorkbenchBottomBar(activeModule, viewModel::selectModule)
                        }
                    },
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .background(MaterialTheme.colorScheme.background),
                    ) {
                        if (useSideRail) {
                            WorkbenchSideRail(activeModule, viewModel::selectModule)
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            WorkbenchContent(activeModule = activeModule, viewModel = viewModel)
                        }
                    }
                }
            }

            if (showProSheet) {
                ProPaywallSheet(
                    isProActive = preferences.isProActive,
                    billingState = billingState,
                    onDismiss = { viewModel.setProSheetVisible(false) },
                    onSelectPlan = { act, plan -> viewModel.handleBillingAction(act, plan) },
                    onRestorePurchases = { viewModel.handleBillingAction(null, null, restore = true) },
                )
            }
        }
    }
}

@Composable
private fun WorkbenchContent(
    activeModule: WorkbenchModule,
    viewModel: StoichLabViewModel,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val stoichState by viewModel.stoichState.collectAsState()
    val titrationState by viewModel.titrationState.collectAsState()
    val orbitalState by viewModel.orbitalState.collectAsState()
    val preferences by viewModel.preferences.collectAsState()
    val syncState by viewModel.syncState.collectAsState()
    val workbooks by viewModel.workbooks.collectAsState()
    val savedTitrations by viewModel.savedTitrations.collectAsState()

    when (activeModule) {
        WorkbenchModule.STOICH -> StoichScreen(
            state = stoichState,
            isProActive = preferences.isProActive,
            callbacks = StoichCallbacks(
                onFormulaChange = viewModel::setFormulaInput,
                onEquationChange = { viewModel.updateEquationWorkbench(equation = it) },
                onApplyEquationPreset = { eq, masses ->
                    viewModel.updateEquationWorkbench(
                        equation = eq,
                        masses = masses,
                        actualYield = "",
                        rebalance = true,
                    )
                },
                onBalanceClick = { viewModel.updateEquationWorkbench(rebalance = true) },
                onReactantMassChange = { formula, mass ->
                    val next = stoichState.reactantMassInputs.toMutableMap().apply { put(formula, mass) }
                    viewModel.updateEquationWorkbench(masses = next)
                },
                onActualYieldChange = { viewModel.updateEquationWorkbench(actualYield = it) },
                onSaveWorkbook = viewModel::saveCurrentStoichWorkbook,
                onShareLimitingCsv = {
                    scope.launch {
                        viewModel.buildExportFile(ExportFormat.LIMITING_CSV)?.let {
                            shareFile(context, it, "text/csv")
                        }
                    }
                },
                onAiNotesChange = viewModel::setAiNotesInput,
                onRunAi = viewModel::runAiAnalysis,
                onApplyAi = viewModel::applyAiExtraction,
                onOpenProSheet = { viewModel.setProSheetVisible(true) },
            ),
        )
        WorkbenchModule.TITRATION -> TitrationScreen(
            state = titrationState,
            isProActive = preferences.isProActive,
            onSelectSystem = { sys ->
                viewModel.updateTitration(system = sys, pka = sys.defaultPka1.toString())
            },
            onUpdateInputs = { ma, va, mb, pka, overlay ->
                viewModel.updateTitration(
                    analyteMolarity = ma,
                    analyteVolume = va,
                    titrantMolarity = mb,
                    pka = pka,
                    diproticOverlay = overlay,
                )
            },
            onScrubVolumeChange = viewModel::setTitrationScrubVolume,
            onSaveTitration = viewModel::saveCurrentTitration,
            onOpenProSheet = { viewModel.setProSheetVisible(true) },
        )
        WorkbenchModule.ORBITALS -> OrbitalScreen(
            state = orbitalState,
            onSearchChange = { viewModel.updateOrbitalFilter(query = it) },
            onCategorySelect = { viewModel.updateOrbitalFilter(category = it) },
            onElementSelect = viewModel::selectElement,
        )
        WorkbenchModule.WORKBOOKS -> WorkbooksScreen(
            workbooks = workbooks,
            titrations = savedTitrations,
            preferences = preferences,
            syncState = syncState,
            callbacks = WorkbooksCallbacks(
                onDeleteWorkbook = { viewModel.deleteRecord(it, isTitration = false) },
                onDeleteTitration = { viewModel.deleteRecord(it, isTitration = true) },
                onExportCsv = {
                    scope.launch {
                        viewModel.buildExportFile(ExportFormat.WORKBOOKS_CSV)?.let {
                            shareFile(context, it, "text/csv")
                        }
                    }
                },
                onExportJson = {
                    scope.launch {
                        viewModel.buildExportFile(ExportFormat.BACKUP_JSON)?.let {
                            shareFile(context, it, "application/json")
                        }
                    }
                },
                onExportPdf = {
                    scope.launch {
                        viewModel.buildExportFile(ExportFormat.PRELAB_PDF)?.let {
                            shareFile(context, it, "application/pdf")
                        }
                    }
                },
                onImportJson = { raw -> viewModel.importBackupJson(raw) },
                onOpenProSheet = { viewModel.setProSheetVisible(true) },
                onThemeModeChange = { viewModel.updatePreference(themeMode = it) },
                onDynamicColorChange = { viewModel.updatePreference(dynamicColor = it) },
                onDebugProChange = { viewModel.updatePreference(debugPro = it) },
                onSignInGoogle = { act -> viewModel.handleSyncAction(activity = act) },
                onSignOut = { viewModel.handleSyncAction(signOut = true) },
                onSyncNow = { viewModel.handleSyncAction(syncNow = true) },
            ),
        )
    }
}

@Composable
private fun WorkbenchBottomBar(
    activeModule: WorkbenchModule,
    onSelect: (WorkbenchModule) -> Unit,
) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        NavItemSpecs.forEach { item ->
            NavigationBarItem(
                selected = activeModule == item.module,
                onClick = { onSelect(item.module) },
                icon = { Icon(item.icon, contentDescription = null) },
                label = {
                    Text(
                        text = stringResource(item.labelRes),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                modifier = Modifier.testTag(item.testTag),
            )
        }
    }
}

@Composable
private fun WorkbenchSideRail(
    activeModule: WorkbenchModule,
    onSelect: (WorkbenchModule) -> Unit,
) {
    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxHeight(),
    ) {
        NavItemSpecs.forEach { item ->
            NavigationRailItem(
                selected = activeModule == item.module,
                onClick = { onSelect(item.module) },
                icon = { Icon(item.icon, contentDescription = null) },
                label = {
                    Text(
                        text = stringResource(item.labelRes),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                modifier = Modifier.testTag(item.testTag),
            )
        }
    }
}

@Composable
private fun LiveDimensionalRailBar(
    stoichState: StoichWorkbenchState,
    titrationState: TitrationWorkbenchState,
    isProActive: Boolean,
    onProClick: () -> Unit,
) {
    val parsed = stoichState.parseResult as? FormulaParseResult.Success
    val formulaMassText = if (parsed != null) {
        String.format(Locale.US, "%s · %.2f g/mol", parsed.formula, parsed.molarMass)
    } else {
        stoichState.formulaInput.ifBlank { "—" }
    }
    val limitingText = stoichState.limitingResult?.limitingReactants?.firstOrNull() ?: "—"
    val veqText = String.format(
        Locale.US,
        "%.1f mL @ pH %.2f",
        titrationState.curve.equivalenceVolumeMl,
        titrationState.curve.equivalencePh,
    )

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                TierPillButton(isProActive = isProActive, onClick = onProClick)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RailChip(stringResource(R.string.rail_formula_label), formulaMassText, "tag_rail_formula_mass")
                RailChip(stringResource(R.string.rail_limiting_label), limitingText, "tag_rail_limiting")
                RailChip(stringResource(R.string.rail_eq_label), veqText, "tag_rail_veq")
            }
        }
    }
}

@Composable
private fun TierPillButton(isProActive: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = if (isProActive) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.secondaryContainer
        },
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.testTag("tag_rail_pro_btn"),
    ) {
        Text(
            text = if (isProActive) stringResource(R.string.rail_tier_pro) else stringResource(R.string.rail_tier_free),
            style = MaterialTheme.typography.labelMedium,
            color = if (isProActive) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSecondaryContainer
            },
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}

@Composable
private fun RailChip(label: String, value: String, testTag: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = TabularMonoBody, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

private data class NavItemSpec(
    val module: WorkbenchModule,
    val labelRes: Int,
    val icon: ImageVector,
    val testTag: String,
)

private val NavItemSpecs = listOf(
    NavItemSpec(WorkbenchModule.STOICH, R.string.nav_stoich, Icons.Filled.Science, "tag_nav_stoich"),
    NavItemSpec(WorkbenchModule.TITRATION, R.string.nav_titration, Icons.Filled.Timeline, "tag_nav_titration"),
    NavItemSpec(WorkbenchModule.ORBITALS, R.string.nav_orbitals, Icons.Filled.Biotech, "tag_nav_orbitals"),
    NavItemSpec(WorkbenchModule.WORKBOOKS, R.string.nav_workbooks, Icons.Filled.FolderSpecial, "tag_nav_workbooks"),
)

private fun shareFile(context: Context, file: File, mimeType: String) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, context.getString(R.string.msg_export_ready)))
    }
}
