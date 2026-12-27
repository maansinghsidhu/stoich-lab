package com.northfield.stoichlab.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.northfield.stoichlab.R
import com.northfield.stoichlab.domain.ElementCategory
import com.northfield.stoichlab.domain.ElementInfo
import com.northfield.stoichlab.ui.OrbitalWorkbenchState
import com.northfield.stoichlab.ui.canvas.BohrOrbitalCanvas
import com.northfield.stoichlab.ui.theme.TabularMetricMedium
import com.northfield.stoichlab.ui.theme.TabularMonoBody

@Composable
fun OrbitalScreen(
    state: OrbitalWorkbenchState,
    onSearchChange: (String) -> Unit,
    onCategorySelect: (ElementCategory?) -> Unit,
    onElementSelect: (ElementInfo) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selected = state.selectedElement

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 86.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            ElementHeroCard(selected = selected)
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            ElementSearchHeader(
                searchQuery = state.searchQuery,
                selectedCategory = state.selectedCategory,
                onSearchChange = onSearchChange,
                onCategorySelect = onCategorySelect,
            )
        }
        if (state.filteredElements.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                EmptyElementsCard(
                    onReset = {
                        onSearchChange("")
                        onCategorySelect(null)
                    },
                )
            }
        } else {
            items(state.filteredElements, key = { it.atomicNumber }) { el ->
                ElementCell(
                    element = el,
                    isSelected = el.atomicNumber == selected.atomicNumber,
                    onClick = { onElementSelect(el) },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ElementHeroCard(selected: ElementInfo) {
    val shellLetters = listOf("K", "L", "M", "N", "O", "P", "Q")
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.orbital_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "${selected.name} (${selected.symbol})",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.testTag("tag_selected_element_title"),
                    )
                    Text(
                        text = "${stringResource(R.string.orbital_atomic_number, selected.atomicNumber)} · " +
                            stringResource(R.string.orbital_atomic_mass, selected.atomicMass),
                        style = TabularMonoBody,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialTheme.shapes.small,
                ) {
                    Text(
                        text = stringResource(R.string.orbital_valence_count, selected.valenceElectrons),
                        style = TabularMetricMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp).testTag("tag_valence_badge"),
                    )
                }
            }

            BohrOrbitalCanvas(
                element = selected,
                accessibilityLabel = stringResource(R.string.orbital_canvas_desc, selected.name),
                modifier = Modifier.testTag("tag_bohr_canvas"),
            )

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.orbital_config_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = selected.aufbauConfig,
                        style = TabularMetricMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("tag_orbital_aufbau"),
                    )
                    Text(
                        text = stringResource(R.string.orbital_shells_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        selected.shells.forEachIndexed { idx, count ->
                            val letter = shellLetters.getOrElse(idx) { "${idx + 1}" }
                            AssistChip(onClick = {}, label = { Text("$letter: $count", style = TabularMonoBody) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ElementSearchHeader(
    searchQuery: String,
    selectedCategory: ElementCategory?,
    onSearchChange: (String) -> Unit,
    onCategorySelect: (ElementCategory?) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            label = { Text(stringResource(R.string.orbital_search_label)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("tag_orbital_search_input"),
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FilterChip(
                selected = selectedCategory == null,
                onClick = { onCategorySelect(null) },
                label = { Text(stringResource(R.string.orbital_filter_all)) },
            )
            ElementCategory.entries.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { onCategorySelect(cat) },
                    label = { Text(cat.label) },
                )
            }
        }
    }
}

@Composable
private fun EmptyElementsCard(onReset: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(stringResource(R.string.orbital_empty_search))
            OutlinedButton(onClick = onReset) {
                Text(stringResource(R.string.orbital_reset_search))
            }
        }
    }
}

@Composable
private fun ElementCell(
    element: ElementInfo,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier
            .heightIn(min = 72.dp)
            .clickable(onClick = onClick)
            .testTag("tag_element_${element.symbol}"),
    ) {
        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = element.atomicNumber.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(element.symbol, style = TabularMetricMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(
                text = element.name,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
