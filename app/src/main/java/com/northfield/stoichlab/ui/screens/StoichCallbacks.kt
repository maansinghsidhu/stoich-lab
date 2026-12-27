package com.northfield.stoichlab.ui.screens

import android.graphics.Bitmap

data class StoichCallbacks(
    val onFormulaChange: (String) -> Unit,
    val onEquationChange: (String) -> Unit,
    val onApplyEquationPreset: (String, Map<String, String>) -> Unit,
    val onBalanceClick: () -> Unit,
    val onReactantMassChange: (String, String) -> Unit,
    val onActualYieldChange: (String) -> Unit,
    val onSaveWorkbook: () -> Unit,
    val onShareLimitingCsv: () -> Unit,
    val onAiNotesChange: (String) -> Unit,
    val onRunAi: (Bitmap?) -> Unit,
    val onApplyAi: () -> Unit,
    val onOpenProSheet: () -> Unit,
)
