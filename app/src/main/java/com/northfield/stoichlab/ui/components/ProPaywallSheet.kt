package com.northfield.stoichlab.ui.components

import android.app.Activity
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import com.northfield.stoichlab.R
import com.northfield.stoichlab.data.billing.BillingUiState
import com.northfield.stoichlab.data.billing.ProPlan
import com.northfield.stoichlab.ui.theme.TabularMetricMedium

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProPaywallSheet(
    isProActive: Boolean,
    billingState: BillingUiState,
    onDismiss: () -> Unit,
    onSelectPlan: (Activity, ProPlan) -> Unit,
    onRestorePurchases: () -> Unit,
) {
    val activity = LocalActivity.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { testTagsAsResourceId = true }
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ProSheetHeader(isProActive = isProActive)
                ProPlanList(
                    billingState = billingState,
                    onSelect = { plan -> if (activity != null) onSelectPlan(activity, plan) },
                )
                billingState.statusMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = onRestorePurchases,
                    modifier = Modifier.testTag("tag_restore_purchases_btn"),
                ) {
                    Text(stringResource(R.string.pro_restore_btn))
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("tag_pro_close_btn"),
                ) {
                    Text(stringResource(R.string.action_close))
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun ProSheetHeader(isProActive: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = Icons.Filled.Science,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = stringResource(R.string.pro_sheet_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.testTag("tag_pro_sheet_title"),
        )
    }
    Text(
        text = stringResource(R.string.pro_sheet_subtitle),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    if (isProActive) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                    text = stringResource(R.string.pro_active_badge),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}

@Composable
private fun ProPlanList(
    billingState: BillingUiState,
    onSelect: (ProPlan) -> Unit,
) {
    PlanOptionCard(
        title = stringResource(R.string.pro_plan_yearly),
        price = billingState.displayPrices[ProPlan.YEARLY] ?: stringResource(R.string.pro_plan_yearly_price),
        highlighted = true,
        testTagName = "tag_buy_yearly",
        onClick = { onSelect(ProPlan.YEARLY) },
    )
    PlanOptionCard(
        title = stringResource(R.string.pro_plan_monthly),
        price = billingState.displayPrices[ProPlan.MONTHLY] ?: stringResource(R.string.pro_plan_monthly_price),
        highlighted = false,
        testTagName = "tag_buy_monthly",
        onClick = { onSelect(ProPlan.MONTHLY) },
    )
    PlanOptionCard(
        title = stringResource(R.string.pro_plan_lifetime),
        price = billingState.displayPrices[ProPlan.LIFETIME] ?: stringResource(R.string.pro_plan_lifetime_price),
        highlighted = false,
        testTagName = "tag_buy_lifetime",
        onClick = { onSelect(ProPlan.LIFETIME) },
    )
}

@Composable
private fun PlanOptionCard(
    title: String,
    price: String,
    highlighted: Boolean,
    testTagName: String,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (highlighted) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
        ),
        border = BorderStroke(
            width = if (highlighted) 1.5.dp else 1.dp,
            color = if (highlighted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    text = price,
                    style = TabularMetricMedium,
                    color = if (highlighted) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                )
            }
            Button(onClick = onClick, modifier = Modifier.testTag(testTagName)) {
                Text(stringResource(R.string.action_confirm))
            }
        }
    }
}
