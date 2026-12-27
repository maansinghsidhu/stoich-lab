package com.northfield.stoichlab.ui.screens

import android.app.Activity
import com.northfield.stoichlab.data.prefs.ThemeMode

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
