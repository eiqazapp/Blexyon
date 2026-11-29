package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.localization.AppLanguage
import com.example.localization.LocalBlexyonStrings
import com.example.model.RadarCategory
import com.example.model.RadarDraft
import com.example.model.SubscriptionTier

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RadarEditorSheet(
    initialDraft: RadarDraft,
    currentTier: SubscriptionTier,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (RadarDraft) -> Unit,
    onRequestUpgrade: () -> Unit
) {
    val strings = LocalBlexyonStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var rawPrompt by remember(initialDraft) { mutableStateOf(initialDraft.rawPrompt) }
    var title by remember(initialDraft) { mutableStateOf(initialDraft.title) }
    var includeCriteria by remember(initialDraft) { mutableStateOf(initialDraft.includeCriteria) }
    var excludeCriteria by remember(initialDraft) { mutableStateOf(initialDraft.excludeCriteria) }
    var category by remember(initialDraft) { mutableStateOf(initialDraft.category) }
    var targetLanguage by remember(initialDraft) { mutableStateOf(initialDraft.targetLanguage) }
    var cadenceHours by remember(initialDraft) { mutableIntStateOf(initialDraft.cadenceHours) }
    var priorityMode by remember(initialDraft) { mutableStateOf(initialDraft.priorityMode) }
    var sourceUrl by remember(initialDraft) { mutableStateOf(initialDraft.sourceUrl) }

    val isEdit = !initialDraft.radarId.isNullOrBlank()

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isEdit) strings.editRadarTitle else strings.createRadarTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            OutlinedTextField(
                value = rawPrompt,
                onValueChange = { if (it.length <= 2000) rawPrompt = it },
                label = { Text(strings.promptFieldLabel) },
                placeholder = { Text(strings.promptFieldHint) },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("radar_prompt_input")
            )

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 120) title = it },
                label = { Text(strings.titleFieldLabel) },
                placeholder = { Text(strings.titleFieldHint) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("radar_title_input")
            )

            OutlinedTextField(
                value = includeCriteria,
                onValueChange = { if (it.length <= 1000) includeCriteria = it },
                label = { Text(strings.includeFieldLabel) },
                placeholder = { Text(strings.includeFieldHint) },
                maxLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("radar_include_input")
            )

            OutlinedTextField(
                value = excludeCriteria,
                onValueChange = { if (it.length <= 1000) excludeCriteria = it },
                label = { Text(strings.excludeFieldLabel) },
                placeholder = { Text(strings.excludeFieldHint) },
                maxLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("radar_exclude_input")
            )

            OutlinedTextField(
                value = sourceUrl,
                onValueChange = { if (it.length <= 1000) sourceUrl = it },
                label = { Text(strings.sourceUrlLabel) },
                placeholder = { Text(strings.sourceUrlHint) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("radar_source_url_input")
            )

            // Category chips
            Text(
                text = strings.categoryLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RadarCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(strings.categoryLabel(cat)) },
                        modifier = Modifier.testTag("radar_cat_${cat.wireValue}")
                    )
                }
            }

            // Target Summary Language (7 languages)
            Text(
                text = strings.targetLanguageLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = targetLanguage == lang.code,
                        onClick = { targetLanguage = lang.code },
                        label = { Text("${lang.nativeName} (${lang.shortCode})") },
                        modifier = Modifier.testTag("radar_lang_${lang.code}")
                    )
                }
            }

            // Scan Cadence
            Text(
                text = strings.scanCadenceLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val can3h = currentTier == SubscriptionTier.PRO || currentTier == SubscriptionTier.MAX
                val can1h = currentTier == SubscriptionTier.MAX

                FilterChip(
                    selected = cadenceHours == 24,
                    onClick = { cadenceHours = 24 },
                    label = { Text(strings.cadence24h) },
                    modifier = Modifier.testTag("cadence_24h_chip")
                )
                FilterChip(
                    selected = cadenceHours == 3,
                    onClick = {
                        if (can3h) cadenceHours = 3 else onRequestUpgrade()
                    },
                    label = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(strings.cadence3h)
                            if (!can3h) {
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.Rounded.Lock, contentDescription = strings.proRequiredBadge, modifier = Modifier.size(14.dp))
                            }
                        }
                    },
                    modifier = Modifier.testTag("cadence_3h_chip")
                )
                FilterChip(
                    selected = cadenceHours == 1,
                    onClick = {
                        if (can1h) cadenceHours = 1 else onRequestUpgrade()
                    },
                    label = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(strings.cadence1h)
                            if (!can1h) {
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.Rounded.Lock, contentDescription = strings.maxRequiredBadge, modifier = Modifier.size(14.dp))
                            }
                        }
                    },
                    modifier = Modifier.testTag("cadence_1h_chip")
                )
            }

            // Delivery Mode
            Text(
                text = strings.deliveryModeLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val canInstant = currentTier != SubscriptionTier.FREE
                FilterChip(
                    selected = priorityMode == "digest",
                    onClick = { priorityMode = "digest" },
                    label = { Text(strings.modeDigest) },
                    modifier = Modifier.testTag("mode_digest_chip")
                )
                FilterChip(
                    selected = priorityMode == "instant",
                    onClick = {
                        if (canInstant) priorityMode = "instant" else onRequestUpgrade()
                    },
                    label = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(strings.modeInstant)
                            if (!canInstant) {
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.Rounded.Lock, contentDescription = strings.proRequiredBadge, modifier = Modifier.size(14.dp))
                            }
                        }
                    },
                    modifier = Modifier.testTag("mode_instant_chip")
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = {
                    onSave(
                        initialDraft.copy(
                            title = title.trim(),
                            rawPrompt = rawPrompt.trim(),
                            includeCriteria = includeCriteria.trim(),
                            excludeCriteria = excludeCriteria.trim(),
                            category = category,
                            targetLanguage = targetLanguage,
                            cadenceHours = cadenceHours,
                            priorityMode = priorityMode,
                            sourceUrl = sourceUrl.trim()
                        )
                    )
                },
                enabled = !isSaving && rawPrompt.isNotBlank(),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_radar_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(strings.compilingRadar)
                } else {
                    Text(strings.saveRadarCta)
                }
            }
        }
    }
}
