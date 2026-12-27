package com.northfield.stoichlab.ui.screens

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
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.northfield.stoichlab.R
import com.northfield.stoichlab.domain.TitrationSystem
import com.northfield.stoichlab.ui.TitrationWorkbenchState
import com.northfield.stoichlab.ui.canvas.TitrationCurveCanvas
import com.northfield.stoichlab.ui.theme.TabularMetricMedium
import com.northfield.stoichlab.ui.theme.TabularMonoBody

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TitrationScreen(
    state: TitrationWorkbenchState,
    isProActive: Boolean,
    onSelectSystem: (TitrationSystem) -> Unit,
    onUpdateInputs: (
        analyteM: String,
        analyteV: String,
        titrantM: String,
        pka: String,
        overlay: Boolean,
    ) -> Unit,
    onScrubVolumeChange: (Double) -> Unit,
    onSaveTitration: () -> Unit,
    onOpenProSheet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val curve = state.curve
    val scrubPh = curve.interpolatePhAt(state.scrubVolumeMl)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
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
                    text = stringResource(R.string.titration_title),
                    style = MaterialTheme.typography.titleMedium,
                )

                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = stringResource(
                                R.string.titration_eq_point_summary,
                                curve.equivalenceVolumeMl,
                                curve.equivalencePh,
                            ),
                            style = TabularMetricMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.testTag("tag_titration_eq_summary"),
                        )
                        Text(
                            text = stringResource(
                                R.string.titration_scrub_readout,
                                state.scrubVolumeMl,
                                scrubPh,
                            ),
                            style = TabularMonoBody,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.testTag("tag_titration_scrub_readout"),
                        )
                        Text(
                            text = stringResource(R.string.titration_indicator_label, curve.recommendedIndicator),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }

                TitrationCurveCanvas(
                    curve = curve,
                    scrubVolumeMl = state.scrubVolumeMl,
                    onScrubVolumeChange = onScrubVolumeChange,
                    accessibilityLabel = stringResource(R.string.titration_canvas_desc),
                    modifier = Modifier.testTag("tag_titration_canvas"),
                )

                Slider(
                    value = state.scrubVolumeMl.toFloat(),
                    onValueChange = { onScrubVolumeChange(it.toDouble()) },
                    valueRange = 0f..curve.maxVolumeMl.toFloat().coerceAtLeast(1f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tag_titration_slider"),
                )

                Text(
                    text = stringResource(R.string.titration_scrub_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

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
                    text = stringResource(R.string.titration_system_label),
                    style = MaterialTheme.typography.titleSmall,
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TitrationSystem.entries.forEach { sys ->
                        val labelRes = when (sys) {
                            TitrationSystem.STRONG_ACID_STRONG_BASE -> R.string.titration_mode_strong_acid
                            TitrationSystem.WEAK_ACID_STRONG_BASE -> R.string.titration_mode_weak_acid
                            TitrationSystem.WEAK_BASE_STRONG_ACID -> R.string.titration_mode_weak_base
                            TitrationSystem.DIPROTIC_ACID_STRONG_BASE -> R.string.titration_mode_diprotic
                        }
                        FilterChip(
                            selected = state.system == sys,
                            onClick = { onSelectSystem(sys) },
                            label = { Text(stringResource(labelRes)) },
                            modifier = Modifier.testTag("tag_titration_sys_${sys.name}"),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = state.analyteMolarityInput,
                        onValueChange = {
                            onUpdateInputs(
                                it,
                                state.analyteVolumeInput,
                                state.titrantMolarityInput,
                                state.pkaInput,
                                state.includeDiproticOverlay,
                            )
                        },
                        label = { Text(stringResource(R.string.titration_analyte_molarity)) },
                        singleLine = true,
                        textStyle = TabularMonoBody,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tag_titration_ma"),
                    )
                    OutlinedTextField(
                        value = state.analyteVolumeInput,
                        onValueChange = {
                            onUpdateInputs(
                                state.analyteMolarityInput,
                                it,
                                state.titrantMolarityInput,
                                state.pkaInput,
                                state.includeDiproticOverlay,
                            )
                        },
                        label = { Text(stringResource(R.string.titration_analyte_volume)) },
                        singleLine = true,
                        textStyle = TabularMonoBody,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tag_titration_va"),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = state.titrantMolarityInput,
                        onValueChange = {
                            onUpdateInputs(
                                state.analyteMolarityInput,
                                state.analyteVolumeInput,
                                it,
                                state.pkaInput,
                                state.includeDiproticOverlay,
                            )
                        },
                        label = { Text(stringResource(R.string.titration_titrant_molarity)) },
                        singleLine = true,
                        textStyle = TabularMonoBody,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tag_titration_mb"),
                    )
                    OutlinedTextField(
                        value = state.pkaInput,
                        onValueChange = {
                            onUpdateInputs(
                                state.analyteMolarityInput,
                                state.analyteVolumeInput,
                                state.titrantMolarityInput,
                                it,
                                state.includeDiproticOverlay,
                            )
                        },
                        label = { Text(stringResource(R.string.titration_pka_label)) },
                        singleLine = true,
                        textStyle = TabularMonoBody,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        enabled = state.system != TitrationSystem.STRONG_ACID_STRONG_BASE,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tag_titration_pka"),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.titration_overlay_toggle),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = state.includeDiproticOverlay && isProActive,
                        onCheckedChange = { checked ->
                            if (!isProActive) {
                                onOpenProSheet()
                            } else {
                                onUpdateInputs(
                                    state.analyteMolarityInput,
                                    state.analyteVolumeInput,
                                    state.titrantMolarityInput,
                                    state.pkaInput,
                                    checked,
                                )
                            }
                        },
                        modifier = Modifier.testTag("tag_titration_overlay_switch"),
                    )
                }

                Button(
                    onClick = onSaveTitration,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tag_save_titration_btn"),
                ) {
                    Icon(Icons.Filled.BookmarkAdd, contentDescription = null)
                    Text(
                        text = stringResource(R.string.titration_save_btn),
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
        }
    }
}
