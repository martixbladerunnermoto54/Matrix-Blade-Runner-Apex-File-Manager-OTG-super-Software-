package com.matrixbladerunner.apex.feature.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GlassCard
import com.example.ui.theme.TelemetryMonoSmall
import com.matrixbladerunner.apex.core.common.ApexIdentity
import com.matrixbladerunner.apex.core.common.MilestoneState
import com.matrixbladerunner.apex.core.designsystem.ApexBrandLogo
import com.matrixbladerunner.apex.core.designsystem.ApexBrandPalette

/**
 * Dedicated About & Release Identity card embedded inside Settings and accessible directly from
 * the Apex Command Dashboard.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ApexAboutReleaseCard(
    installedVersionName: String,
    installedVersionCode: Int,
    onReplayWelcome: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showFullRoadmap by remember { mutableStateOf(false) }

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("apex_about_release_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ApexBrandLogo(size = 52.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = ApexIdentity.SHORT_APP_NAME,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = ApexIdentity.OFFICIAL_APP_NAME,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = ApexIdentity.TAGLINE,
                style = TelemetryMonoSmall,
                color = MaterialTheme.colorScheme.primary
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            ApexMetaRow("Developer / Publisher", ApexIdentity.DEVELOPER_NAME)
            ApexMetaRow("Release Identity", "${ApexIdentity.RELEASE_IDENTITY} • v$installedVersionName (code $installedVersionCode)")
            ApexMetaRow("Application ID", ApexIdentity.APPLICATION_ID)
            ApexMetaRow("Namespace", ApexIdentity.NAMESPACE)
            ApexMetaRow(
                "Coexistence Sandbox",
                "Independent from ${ApexIdentity.LEGACY_APP_NAME} (${ApexIdentity.LEGACY_COEXIST_APP_ID})"
            )
            ApexMetaRow("License", "${ApexIdentity.LICENSE_NAME} • Open Source")

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Offline Privacy Contract",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                ApexIdentity.privacyGuarantees.forEach { guarantee ->
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = ApexBrandPalette.EmeraldPulse
                        )
                        Text(
                            text = guarantee,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onReplayWelcome,
                    modifier = Modifier.testTag("apex_replay_welcome_btn")
                ) {
                    Icon(Icons.Rounded.Info, contentDescription = null)
                    Text("  View Welcome Screen")
                }
                OutlinedButton(
                    onClick = { showFullRoadmap = !showFullRoadmap },
                    modifier = Modifier.testTag("apex_toggle_roadmap_btn")
                ) {
                    Text(if (showFullRoadmap) "Hide Release Roadmap" else "View Release Roadmap")
                }
            }

            if (showFullRoadmap) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Release Roadmap (A1 → Stable 1.0.0)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        ApexIdentity.releaseRoadmap.forEach { milestone ->
                            val isCurrent = milestone.state == MilestoneState.CURRENT
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isCurrent) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                } else {
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
                                }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${milestone.stageName} (${milestone.shortCode}) • v${milestone.versionName}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                                            color = if (isCurrent) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                        Text(
                                            text = milestone.summary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = milestone.state.label,
                                        style = TelemetryMonoSmall,
                                        color = if (isCurrent) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ApexMetaRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 12.dp)
        )
        Text(
            text = value,
            style = TelemetryMonoSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}
