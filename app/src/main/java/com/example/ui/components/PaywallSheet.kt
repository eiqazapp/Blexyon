package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.billing.BlexyonBillingManager
import com.example.localization.LocalBlexyonStrings
import com.example.model.SubscriptionTier

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaywallSheet(
    currentTier: SubscriptionTier,
    isPurchasing: Boolean = false,
    priceResolver: (String) -> String? = { null },
    onSubscribe: (productId: String) -> Unit = {},
    onRestorePurchases: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val strings = LocalBlexyonStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var isYearly by remember { mutableStateOf(true) }

    val proSku = if (isYearly) BlexyonBillingManager.SKU_PRO_YEARLY else BlexyonBillingManager.SKU_PRO_MONTHLY
    val maxSku = if (isYearly) BlexyonBillingManager.SKU_MAX_YEARLY else BlexyonBillingManager.SKU_MAX_MONTHLY
    val proFallbackPrice = if (isYearly) strings.tierProYearlyPrice else strings.tierProMonthlyPrice
    val maxFallbackPrice = if (isYearly) strings.tierMaxYearlyPrice else strings.tierMaxMonthlyPrice

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = strings.paywallTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = strings.paywallSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = !isYearly,
                    onClick = { isYearly = false },
                    label = { Text(strings.billingMonthly) },
                    modifier = Modifier.testTag("paywall_monthly_chip")
                )
                FilterChip(
                    selected = isYearly,
                    onClick = { isYearly = true },
                    label = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(strings.billingYearly)
                            Spacer(Modifier.width(6.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = strings.save37Badge,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    },
                    modifier = Modifier.testTag("paywall_yearly_chip")
                )
            }

            TierPlanCard(
                name = strings.tierFreeName,
                price = strings.tierFreePrice,
                badge = null,
                features = strings.freeFeatures,
                isCurrent = currentTier == SubscriptionTier.FREE,
                highlightColor = MaterialTheme.colorScheme.outline,
                isPurchasing = false,
                ctaLabel = null,
                ctaTestTag = null,
                onSelectPlan = null
            )

            TierPlanCard(
                name = strings.tierProName,
                price = priceResolver(proSku) ?: proFallbackPrice,
                badge = strings.trial7DaysBadge,
                features = strings.proFeatures,
                isCurrent = currentTier == SubscriptionTier.PRO,
                highlightColor = MaterialTheme.colorScheme.primary,
                isPurchasing = isPurchasing,
                ctaLabel = if (currentTier != SubscriptionTier.PRO) strings.subscribePlanCta else null,
                ctaTestTag = "subscribe_pro_button",
                onSelectPlan = { onSubscribe(proSku) }
            )

            TierPlanCard(
                name = strings.tierMaxName,
                price = priceResolver(maxSku) ?: maxFallbackPrice,
                badge = strings.trial7DaysBadge,
                features = strings.maxFeatures,
                isCurrent = currentTier == SubscriptionTier.MAX,
                highlightColor = MaterialTheme.colorScheme.tertiary,
                isPurchasing = isPurchasing,
                ctaLabel = if (currentTier != SubscriptionTier.MAX) strings.subscribePlanCta else null,
                ctaTestTag = "subscribe_max_button",
                onSelectPlan = { onSubscribe(maxSku) }
            )

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = strings.subscribeViaPlayNote,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp)
                )
            }

            TextButton(
                onClick = onRestorePurchases,
                enabled = !isPurchasing,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("restore_purchases_button")
            ) {
                Text(strings.restorePurchasesCta)
            }

            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("paywall_close_button")
            ) {
                Text(strings.closeLabel)
            }
        }
    }
}

@Composable
private fun TierPlanCard(
    name: String,
    price: String,
    badge: String?,
    features: List<String>,
    isCurrent: Boolean,
    highlightColor: androidx.compose.ui.graphics.Color,
    isPurchasing: Boolean,
    ctaLabel: String?,
    ctaTestTag: String?,
    onSelectPlan: (() -> Unit)?
) {
    val strings = LocalBlexyonStrings.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(if (isCurrent) 2.dp else 1.dp, highlightColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (badge != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (isCurrent) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = strings.currentTierBadge,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = price,
                style = MaterialTheme.typography.headlineMedium,
                color = highlightColor
            )

            Spacer(modifier = Modifier.height(10.dp))

            features.forEach { feature ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = feature,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (ctaLabel != null && onSelectPlan != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onSelectPlan,
                    enabled = !isPurchasing,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .let { mod -> if (ctaTestTag != null) mod.testTag(ctaTestTag) else mod }
                ) {
                    if (isPurchasing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Text(ctaLabel)
                    }
                }
            }
        }
    }
}
