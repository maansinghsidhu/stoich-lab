package com.northfield.stoichlab.ui.screens

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.northfield.stoichlab.R
import com.northfield.stoichlab.domain.BalanceResult
import com.northfield.stoichlab.domain.FormulaParseResult
import com.northfield.stoichlab.ui.StoichWorkbenchState
import com.northfield.stoichlab.ui.theme.TabularMetricLarge
import com.northfield.stoichlab.ui.theme.TabularMetricMedium
import com.northfield.stoichlab.ui.theme.TabularMonoBody
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StoichScreen(
    state: StoichWorkbenchState,
    isProActive: Boolean,
    onFormulaChange: (String) -> Unit,
    onApplyFormulaPreset: (String) -> Unit,
    onEquationChange: (String) -> Unit,
    onApplyEquationPreset: (String, Map<String, String>) -> Unit,
    onBalanceClick: () -> Unit,
    onReactantMassChange: (String, String) -> Unit,
    onActualYieldChange: (String) -> Unit,
    onSaveWorkbook: () -> Unit,
    onShareLimitingCsv: () -> Unit,
    onAiNotesChange: (String) -> Unit,
    onRunAi: (Bitmap?) -> Unit,
    onApplyAi: () -> Unit,
    onOpenProSheet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            val bitmap = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val src = ImageDecoder.createSource(context.contentResolver, uri)
                    ImageDecoder.decodeBitmap(src)
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
            }.getOrNull()
            onRunAi(bitmap)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        MolarMassCard(
            state = state,
            onFormulaChange = onFormulaChange,
            onApplyFormulaPreset = onApplyFormulaPreset,
            onSaveWorkbook = onSaveWorkbook,
        )

        ReactionBalancerCard(
            state = state,
            onEquationChange = onEquationChange,
            onApplyEquationPreset = onApplyEquationPreset,
            onBalanceClick = onBalanceClick,
            onReactantMassChange = onReactantMassChange,
            onActualYieldChange = onActualYieldChange,
            onShareLimitingCsv = onShareLimitingCsv,
        )

        AiStoichCard(
            state = state,
            isProActive = isProActive,
            onAiNotesChange = onAiNotesChange,
            onPickPhoto = {
                if (!isProActive) {
                    onOpenProSheet()
                } else {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                }
            },
            onAnalyzeNotes = { onRunAi(null) },
            onApplyAi = onApplyAi,
            onOpenProSheet = onOpenProSheet,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MolarMassCard(
    state: StoichWorkbenchState,
    onFormulaChange: (String) -> Unit,
    onApplyFormulaPreset: (String) -> Unit,
    onSaveWorkbook: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.stoich_molar_card_title),
                style = MaterialTheme.typography.titleMedium,
            )

            OutlinedTextField(
                value = state.formulaInput,
                onValueChange = onFormulaChange,
                label = { Text(stringResource(R.string.stoich_molar_input_label)) },
                singleLine = true,
                textStyle = TabularMonoBody,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tag_formula_input"),
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf("CuSO4·5H2O", "Ca3(PO4)2", "C6H12O6", "KMnO4").forEach { preset ->
                    FilterChip(
                        selected = state.formulaInput == preset,
                        onClick = { onApplyFormulaPreset(preset) },
                        label = { Text(preset, style = TabularMonoBody) },
                        modifier = Modifier.testTag("tag_preset_$preset"),
                    )
                }
            }

            when (val res = state.parseResult) {
                is FormulaParseResult.Success -> {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.stoich_molar_mass_unit, res.molarMass),
                                style = TabularMetricLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.testTag("tag_molar_mass_value"),
                            )
                            OutlinedButton(
                                onClick = onSaveWorkbook,
                                modifier = Modifier.testTag("tag_save_workbook_btn"),
                            ) {
                                Icon(Icons.Filled.BookmarkAdd, contentDescription = null)
                                Text(
                                    text = stringResource(R.string.stoich_molar_save_btn),
                                    modifier = Modifier.padding(start = 6.dp),
                                )
                            }
                        }
                    }

                    Text(
                        text = stringResource(R.string.stoich_element_breakdown),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    res.breakdown.forEach { el ->
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "${el.symbol} × ${el.count} (${el.name})",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Text(
                                    text = String.format(
                                        Locale.US,
                                        "%.2f g (%.1f%%)",
                                        el.subtotalMass,
                                        el.percentByMass,
                                    ),
                                    style = TabularMonoBody,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            LinearProgressIndicator(
                                progress = { (el.percentByMass / 100.0).toFloat().coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
                is FormulaParseResult.Error -> {
                    Text(
                        text = if (state.formulaInput.isBlank()) {
                            stringResource(R.string.stoich_molar_error_empty)
                        } else {
                            res.message
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReactionBalancerCard(
    state: StoichWorkbenchState,
    onEquationChange: (String) -> Unit,
    onApplyEquationPreset: (String, Map<String, String>) -> Unit,
    onBalanceClick: () -> Unit,
    onReactantMassChange: (String, String) -> Unit,
    onActualYieldChange: (String) -> Unit,
    onShareLimitingCsv: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.stoich_balancer_card_title),
                style = MaterialTheme.typography.titleMedium,
            )

            OutlinedTextField(
                value = state.equationInput,
                onValueChange = onEquationChange,
                label = { Text(stringResource(R.string.stoich_equation_label)) },
                singleLine = true,
                textStyle = TabularMonoBody,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tag_equation_input"),
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                AssistChip(
                    onClick = {
                        onApplyEquationPreset(
                            "Fe + O2 -> Fe2O3",
                            mapOf("Fe" to "28.0", "O2" to "16.0"),
                        )
                    },
                    label = { Text("Fe + O2 -> Fe2O3", style = TabularMonoBody) },
                )
                AssistChip(
                    onClick = {
                        onApplyEquationPreset(
                            "C3H8 + O2 -> CO2 + H2O",
                            mapOf("C3H8" to "22.0", "O2" to "64.0"),
                        )
                    },
                    label = { Text("C3H8 + O2", style = TabularMonoBody) },
                )
                AssistChip(
                    onClick = {
                        onApplyEquationPreset(
                            "Al + HCl -> AlCl3 + H2",
                            mapOf("Al" to "13.5", "HCl" to "36.5"),
                        )
                    },
                    label = { Text("Al + HCl", style = TabularMonoBody) },
                )
            }

            Button(
                onClick = onBalanceClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tag_balance_btn"),
            ) {
                Icon(Icons.Filled.Calculate, contentDescription = null)
                Text(
                    text = stringResource(R.string.stoich_balance_btn),
                    modifier = Modifier.padding(start = 8.dp),
                )
            }

            when (val bal = state.balanceResult) {
                is BalanceResult.Error -> {
                    Text(
                        text = bal.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                is BalanceResult.Success -> {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = stringResource(R.string.stoich_balanced_header),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            Text(
                                text = bal.formattedEquation,
                                style = TabularMetricMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.testTag("tag_balanced_equation"),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        bal.reactants.forEach { sp ->
                            OutlinedTextField(
                                value = state.reactantMassInputs[sp.formula] ?: "10.0",
                                onValueChange = { onReactantMassChange(sp.formula, it) },
                                label = { Text("${sp.formula} ${stringResource(R.string.stoich_reactant_mass_label)}") },
                                singleLine = true,
                                textStyle = TabularMonoBody,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("tag_mass_${sp.formula}"),
                            )
                        }
                    }

                    val primaryProd = bal.products.firstOrNull()
                    if (primaryProd != null) {
                        OutlinedTextField(
                            value = state.actualYieldInput,
                            onValueChange = onActualYieldChange,
                            label = { Text(stringResource(R.string.stoich_actual_yield_label, primaryProd.formula)) },
                            singleLine = true,
                            textStyle = TabularMonoBody,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tag_actual_yield_input"),
                        )
                    }

                    state.limitingResult?.let { lim ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.stoich_limiting_badge,
                                        lim.limitingReactants.joinToString(", "),
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.testTag("tag_limiting_badge"),
                                )
                                Text(
                                    text = stringResource(
                                        R.string.stoich_theoretical_yield,
                                        lim.primaryProduct.theoreticalMassG,
                                        lim.primaryProduct.theoreticalMoles,
                                    ),
                                    style = TabularMonoBody,
                                    modifier = Modifier.testTag("tag_theoretical_yield"),
                                )
                                lim.percentYield?.let { pct ->
                                    Text(
                                        text = stringResource(R.string.stoich_percent_yield, pct),
                                        style = TabularMonoBody,
                                        color = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.testTag("tag_percent_yield"),
                                    )
                                }
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                Text(
                                    text = stringResource(R.string.stoich_dimensional_steps),
                                    style = MaterialTheme.typography.labelLarge,
                                )
                                lim.steps.forEach { step ->
                                    Text(
                                        text = "${step.title}: ${step.equationLine}",
                                        style = TabularMonoBody,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = onShareLimitingCsv,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tag_share_stoich_csv_btn"),
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null)
                            Text(
                                text = stringResource(R.string.stoich_share_csv_btn),
                                modifier = Modifier.padding(start = 8.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AiStoichCard(
    state: StoichWorkbenchState,
    isProActive: Boolean,
    onAiNotesChange: (String) -> Unit,
    onPickPhoto: () -> Unit,
    onAnalyzeNotes: () -> Unit,
    onApplyAi: () -> Unit,
    onOpenProSheet: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                    )
                    Text(
                        text = stringResource(R.string.stoich_ai_card_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                AssistChip(
                    onClick = onOpenProSheet,
                    label = { Text(stringResource(R.string.stoich_ai_pro_badge)) },
                )
            }

            Text(
                text = stringResource(R.string.stoich_ai_card_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            OutlinedTextField(
                value = state.aiNotesInput,
                onValueChange = onAiNotesChange,
                label = { Text(stringResource(R.string.stoich_ai_notes_label)) },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tag_ai_notes_input"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onPickPhoto,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tag_ai_pick_photo_btn"),
                ) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null)
                    Text(
                        text = stringResource(R.string.stoich_ai_pick_photo),
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
                Button(
                    onClick = { if (isProActive) onAnalyzeNotes() else onOpenProSheet() },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tag_ai_analyze_btn"),
                ) {
                    Text(stringResource(R.string.stoich_ai_analyze_text))
                }
            }

            if (state.aiLoading) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CircularProgressIndicator()
                    Text(
                        text = stringResource(R.string.stoich_ai_loading),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }

            state.aiExtraction?.let { ext ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(text = ext.source, style = MaterialTheme.typography.labelSmall)
                        if (ext.equation.isNotBlank()) {
                            Text(text = ext.equation, style = TabularMonoBody)
                        }
                        if (ext.errorAnalysis.isNotBlank()) {
                            Text(text = ext.errorAnalysis, style = MaterialTheme.typography.bodySmall)
                        }
                        Button(
                            onClick = onApplyAi,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tag_ai_apply_btn"),
                        ) {
                            Text(stringResource(R.string.stoich_ai_apply_btn))
                        }
                    }
                }
            }
        }
    }
}
