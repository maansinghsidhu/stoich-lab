package com.northfield.stoichlab.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import com.northfield.stoichlab.R
import com.northfield.stoichlab.data.export.WorksheetExporter
import com.northfield.stoichlab.data.local.LabWorkbookEntity
import com.northfield.stoichlab.data.local.SavedTitrationEntity
import com.northfield.stoichlab.data.prefs.AppPreferences
import com.northfield.stoichlab.data.prefs.ThemeMode
import com.northfield.stoichlab.data.sync.SyncState
import com.northfield.stoichlab.ui.theme.TabularMonoBody
import java.util.Locale

private const val PRIVACY_POLICY_URL =
    "https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#stoich-lab"

data class WorkbooksCallbacks(
    val onDeleteWorkbook: (String) -> Unit,
    val onDeleteTitration: (String) -> Unit,
    val onExportCsv: () -> Unit,
    val onExportJson: () -> Unit,
    val onExportPdf: () -> Unit,
    val onImportJson: (String) -> Unit,
    val onOpenProSheet: () -> Unit,
    val onThemeModeChange: (ThemeMode) -> Unit,
    val onDynamicColorChange: (Boolean) -> Unit,
    val onDebugProChange: (Boolean) -> Unit,
    val onSignInGoogle: (Activity) -> Unit,
    val onSignOut: () -> Unit,
    val onSyncNow: () -> Unit,
)

@Composable
fun WorkbooksScreen(
    workbooks: List<LabWorkbookEntity>,
    titrations: List<SavedTitrationEntity>,
    preferences: AppPreferences,
    syncState: SyncState,
    callbacks: WorkbooksCallbacks,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var pendingDelete by remember { mutableStateOf<Triple<String, String, Boolean>?>(null) }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val text = context.contentResolver.openInputStream(uri)?.use { stream ->
                WorksheetExporter.readBoundedStreamText(stream)
            }
            if (text != null) callbacks.onImportJson(text)
        }
    }

    pendingDelete?.let { (id, title, isTitration) ->
        DeleteRecordDialog(
            title = title,
            onDismiss = { pendingDelete = null },
            onConfirm = {
                if (isTitration) callbacks.onDeleteTitration(id) else callbacks.onDeleteWorkbook(id)
                pendingDelete = null
            },
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        RecordsArchiveCard(
            workbooks = workbooks,
            titrations = titrations,
            isProActive = preferences.isProActive,
            onRequestDelete = { pendingDelete = it },
            onExportCsv = callbacks.onExportCsv,
            onExportJson = callbacks.onExportJson,
            onExportPdf = callbacks.onExportPdf,
            onOpenProSheet = callbacks.onOpenProSheet,
            onLaunchImport = { importLauncher.launch(arrayOf("application/json", "text/*")) },
        )
        ProUpgradeBannerCard(
            isProActive = preferences.isProActive,
            onOpenProSheet = callbacks.onOpenProSheet,
        )
        PreferencesAndSyncCard(
            preferences = preferences,
            syncState = syncState,
            callbacks = callbacks,
        )
    }
}

@Composable
private fun DeleteRecordDialog(
    title: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.workbooks_delete_confirm_title),
                modifier = Modifier.semantics { testTagsAsResourceId = true },
            )
        },
        text = {
            Text(
                text = stringResource(R.string.workbooks_delete_confirm_body, title),
                modifier = Modifier.semantics { testTagsAsResourceId = true },
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.semantics { testTagsAsResourceId = true }.testTag("tag_confirm_delete_btn"),
            ) {
                Text(stringResource(R.string.action_confirm))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.semantics { testTagsAsResourceId = true }.testTag("tag_cancel_delete_btn"),
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecordsArchiveCard(
    workbooks: List<LabWorkbookEntity>,
    titrations: List<SavedTitrationEntity>,
    isProActive: Boolean,
    onRequestDelete: (Triple<String, String, Boolean>) -> Unit,
    onExportCsv: () -> Unit,
    onExportJson: () -> Unit,
    onExportPdf: () -> Unit,
    onOpenProSheet: () -> Unit,
    onLaunchImport: () -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.workbooks_title), style = MaterialTheme.typography.titleMedium)
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("${stringResource(R.string.workbooks_tab_experiments)} (${workbooks.size})") },
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("${stringResource(R.string.workbooks_tab_titrations)} (${titrations.size})") },
                )
            }
            if (selectedTab == 0) {
                WorkbookListContent(workbooks = workbooks, onDelete = { id, title ->
                    onRequestDelete(Triple(id, title, false))
                })
            } else {
                TitrationListContent(titrations = titrations, onDelete = { id, title ->
                    onRequestDelete(Triple(id, title, true))
                })
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(onClick = onExportCsv, modifier = Modifier.testTag("tag_export_csv_btn")) {
                    Icon(Icons.Filled.Share, contentDescription = null)
                    Text(stringResource(R.string.workbooks_export_csv), modifier = Modifier.padding(start = 6.dp))
                }
                OutlinedButton(onClick = onExportJson, modifier = Modifier.testTag("tag_export_json_btn")) {
                    Text(stringResource(R.string.workbooks_export_json))
                }
                OutlinedButton(
                    onClick = { if (isProActive) onExportPdf() else onOpenProSheet() },
                    modifier = Modifier.testTag("tag_export_pdf_btn"),
                ) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
                    Text(stringResource(R.string.workbooks_export_pdf), modifier = Modifier.padding(start = 6.dp))
                }
                OutlinedButton(onClick = onLaunchImport, modifier = Modifier.testTag("tag_import_json_btn")) {
                    Icon(Icons.Filled.UploadFile, contentDescription = null)
                    Text(stringResource(R.string.workbooks_import_json), modifier = Modifier.padding(start = 6.dp))
                }
            }
        }
    }
}

@Composable
private fun WorkbookListContent(
    workbooks: List<LabWorkbookEntity>,
    onDelete: (String, String) -> Unit,
) {
    if (workbooks.isEmpty()) {
        EmptyRecordsView()
        return
    }
    workbooks.forEach { w ->
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(w.title, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = String.format(
                        Locale.US,
                        "%.3f g/mol · %s",
                        w.molarMassGPerMol,
                        w.equation.ifBlank { w.formula },
                    ),
                    style = TabularMonoBody,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                onClick = { onDelete(w.id, w.title) },
                modifier = Modifier.testTag("tag_delete_workbook_${w.id}"),
            ) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = stringResource(R.string.workbooks_delete_action))
            }
        }
        HorizontalDivider()
    }
}

@Composable
private fun TitrationListContent(
    titrations: List<SavedTitrationEntity>,
    onDelete: (String, String) -> Unit,
) {
    if (titrations.isEmpty()) {
        EmptyRecordsView()
        return
    }
    titrations.forEach { t ->
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(t.title, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = String.format(Locale.US, "Veq %.2f mL · pH %.2f · %s", t.eqVolumeMl, t.eqPh, t.indicator),
                    style = TabularMonoBody,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                onClick = { onDelete(t.id, t.title) },
                modifier = Modifier.testTag("tag_delete_titration_${t.id}"),
            ) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = stringResource(R.string.workbooks_delete_action))
            }
        }
        HorizontalDivider()
    }
}

@Composable
private fun ProUpgradeBannerCard(isProActive: Boolean, onOpenProSheet: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    Icons.Filled.Science,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                Text(
                    text = stringResource(R.string.pro_sheet_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
            Text(
                text = stringResource(R.string.pro_sheet_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Button(
                onClick = onOpenProSheet,
                modifier = Modifier.fillMaxWidth().testTag("tag_open_pro_sheet_btn"),
            ) {
                Text(
                    if (isProActive) stringResource(R.string.pro_active_badge) else stringResource(R.string.action_open_pro),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PreferencesAndSyncCard(
    preferences: AppPreferences,
    syncState: SyncState,
    callbacks: WorkbooksCallbacks,
) {
    val context = LocalContext.current
    val activity = context as? Activity
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.settings_card_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.settings_theme_mode), style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    val res = when (mode) {
                        ThemeMode.SYSTEM -> R.string.settings_theme_system
                        ThemeMode.LIGHT -> R.string.settings_theme_light
                        ThemeMode.DARK -> R.string.settings_theme_dark
                    }
                    FilterChip(
                        selected = preferences.themeMode == mode,
                        onClick = { callbacks.onThemeModeChange(mode) },
                        label = { Text(stringResource(res)) },
                    )
                }
            }
            SettingSwitchRow(
                label = stringResource(R.string.settings_dynamic_color),
                checked = preferences.dynamicColorEnabled,
                onCheckedChange = callbacks.onDynamicColorChange,
            )
            SettingSwitchRow(
                label = stringResource(R.string.settings_debug_pro_preview),
                checked = preferences.debugProPreview,
                onCheckedChange = callbacks.onDebugProChange,
                testTag = "tag_debug_pro_switch",
            )
            HorizontalDivider()
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.CloudSync, contentDescription = null)
                Text(stringResource(R.string.settings_sync_title), style = MaterialTheme.typography.titleSmall)
            }
            Text(
                text = if (syncState.signedInEmail != null) {
                    stringResource(R.string.settings_sync_status_signed_in, syncState.signedInEmail)
                } else {
                    stringResource(R.string.settings_sync_status_local)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (syncState.signedInEmail == null) {
                    OutlinedButton(
                        onClick = { if (activity != null) callbacks.onSignInGoogle(activity) },
                        modifier = Modifier.testTag("tag_google_signin_btn"),
                    ) {
                        Text(stringResource(R.string.settings_sign_in_google))
                    }
                } else {
                    Button(
                        onClick = { if (preferences.isProActive) callbacks.onSyncNow() else callbacks.onOpenProSheet() },
                        enabled = !syncState.isSyncing,
                        modifier = Modifier.testTag("tag_sync_now_btn"),
                    ) {
                        Text(stringResource(R.string.settings_sync_now))
                    }
                    OutlinedButton(onClick = callbacks.onSignOut) {
                        Text(stringResource(R.string.settings_sign_out))
                    }
                }
            }
            TextButton(
                onClick = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_POLICY_URL)))
                    }
                },
            ) {
                Text(stringResource(R.string.settings_privacy_policy))
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier,
        )
    }
}

@Composable
private fun EmptyRecordsView() {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.workbooks_empty_title), style = MaterialTheme.typography.titleSmall)
        Text(
            text = stringResource(R.string.workbooks_empty_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
