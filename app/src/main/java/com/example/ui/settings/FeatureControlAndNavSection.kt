package com.example.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AdaptiveNavAndFeatureCodec
import com.example.data.FeatureId
import com.example.data.StudioModuleId
import com.example.data.UserPreferences
import com.example.ui.components.tvFocusOutline
import com.example.ui.theme.GlassCard
import com.example.ui.theme.LocalCyberGlass
import com.example.ui.theme.TelemetryMonoSmall

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FeatureControlAndNavSection(
    preferences: UserPreferences,
    onToggleFeature: (FeatureId, Boolean) -> Unit,
    onResetFeatures: () -> Unit,
    onSetCustomBottomTabs: (List<StudioModuleId>) -> Unit,
    onToggleShowNavLabels: (Boolean) -> Unit,
    onToggleAmoledPureBlack: (Boolean) -> Unit,
    onResetNavigation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalCyberGlass.current
    val resolvedTabs = AdaptiveNavAndFeatureCodec.resolveBottomNavTabs(
        mode = preferences.appMode,
        customTabs = preferences.customBottomNavModules,
        disabledFeatureKeys = preferences.disabledFeatureKeys,
        enabledExperimentalKeys = preferences.enabledExperimentalKeys
    )

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Navigation Customization Center
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Navigation Customization Center",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Pick up to 5 bottom bar tabs, reorder them & toggle labels",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(
                        onClick = onResetNavigation,
                        modifier = Modifier.testTag("reset_nav_defaults_button")
                    ) {
                        Text("Reset")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Show Bottom Navigation Labels", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Hide labels for a compact cyber-minimalist bar",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = preferences.showNavLabels,
                        onCheckedChange = onToggleShowNavLabels,
                        modifier = Modifier.testTag("switch_show_nav_labels")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("AMOLED Pitch Black Background", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "True #000000 surfaces in dark mode for OLED battery savings",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = preferences.amoledPureBlack,
                        onCheckedChange = onToggleAmoledPureBlack,
                        modifier = Modifier.testTag("switch_amoled_black")
                    )
                }

                HorizontalDivider(color = glass.hairlineBorder)
                Text("ACTIVE BOTTOM BAR SLOTS (${resolvedTabs.size} / 5)", style = TelemetryMonoSmall, color = MaterialTheme.colorScheme.primary)
                resolvedTabs.forEachIndexed { idx, tab ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${idx + 1}. ${tab.title}", style = MaterialTheme.typography.bodyMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(
                                enabled = idx > 0,
                                onClick = {
                                    onSetCustomBottomTabs(AdaptiveNavAndFeatureCodec.reorderMove(resolvedTabs, idx, -1))
                                }
                            ) { Text("↑") }
                            TextButton(
                                enabled = idx < resolvedTabs.lastIndex,
                                onClick = {
                                    onSetCustomBottomTabs(AdaptiveNavAndFeatureCodec.reorderMove(resolvedTabs, idx, 1))
                                }
                            ) { Text("↓") }
                        }
                    }
                }

                val atMaxTabs = resolvedTabs.size >= 5
                Text(
                    if (atMaxTabs) "MAX 5 TABS ACTIVE — DESELECT ONE TO ADD ANOTHER"
                    else "TAP TO ADD / REMOVE MODULES",
                    style = TelemetryMonoSmall,
                    color = if (atMaxTabs) glass.statusWarn else MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    StudioModuleId.entries.filter { it.canHideFromNav }.forEach { mod ->
                        val selected = mod in resolvedTabs
                        FilterChip(
                            selected = selected,
                            enabled = selected || !atMaxTabs,
                            onClick = {
                                val updated = if (selected) {
                                    (resolvedTabs - mod).ifEmpty { listOf(StudioModuleId.HOME) }
                                } else {
                                    (resolvedTabs + mod).take(5)
                                }
                                onSetCustomBottomTabs(updated)
                            },
                            label = { Text(mod.shortLabel) },
                            modifier = Modifier.tvFocusOutline()
                        )
                    }
                }
            }
        }

        // 19-Toggle Feature Control Center
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "BladeRunner Feature Control Center",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Disabling a module hides its UI without deleting any files or drafts.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = onResetFeatures,
                        modifier = Modifier.testTag("reset_features_button")
                    ) { Text("All On") }
                }

                FeatureId.entries.forEachIndexed { idx, feature ->
                    val enabled = AdaptiveNavAndFeatureCodec.isFeatureEnabled(
                        feature,
                        preferences.disabledFeatureKeys,
                        preferences.enabledExperimentalKeys
                    )
                    if (idx > 0) HorizontalDivider(color = glass.hairlineBorder.copy(alpha = 0.45f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = feature.title + if (feature.isExperimental) " (Lab)" else "",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = feature.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = enabled,
                            onCheckedChange = { onToggleFeature(feature, it) },
                            modifier = Modifier.testTag("feature_toggle_${feature.storageKey}")
                        )
                    }
                }
            }
        }
    }
}
