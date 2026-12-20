package com.example.ui.studio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AdaptiveNavAndFeatureCodec
import com.example.data.AppMode
import com.example.data.FeatureId
import com.example.data.ModuleAvailability
import com.example.data.StudioModuleCategory
import com.example.data.StudioModuleId
import com.example.data.UserPreferences
import com.example.ui.components.tvFocusOutline
import com.example.ui.icons.CyberIcons
import com.example.ui.icons.CyberStudioIcons
import com.example.ui.theme.GlassCard
import com.example.ui.theme.LocalCyberGlass
import com.example.ui.theme.TelemetryMonoSmall
import java.util.Locale

fun iconForStudioModule(moduleId: StudioModuleId): ImageVector = when (moduleId) {
    StudioModuleId.HOME -> CyberIcons.HomeIcon
    StudioModuleId.FILES -> CyberIcons.Folder
    StudioModuleId.STORAGE -> CyberIcons.Usb
    StudioModuleId.DISK_STUDIO -> CyberStudioIcons.DiskStudio
    StudioModuleId.PDF_STUDIO -> CyberStudioIcons.PdfStudio
    StudioModuleId.IMAGE_STUDIO -> CyberStudioIcons.ImageStudio
    StudioModuleId.OFFICE -> CyberStudioIcons.OfficeSuite
    StudioModuleId.ARCHIVE_STUDIO -> CyberIcons.ArchiveZip
    StudioModuleId.PAPER_KITE -> CyberStudioIcons.PaperKite
    StudioModuleId.SCAN -> CyberStudioIcons.Scanner
    StudioModuleId.MEDIA -> CyberIcons.VideoFile
    StudioModuleId.TOOLS -> CyberStudioIcons.TerminalCode
    StudioModuleId.SETTINGS -> CyberStudioIcons.SettingsGear
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioHubScreen(
    preferences: UserPreferences,
    onLaunchModule: (StudioModuleId) -> Unit,
    onTogglePinModule: (StudioModuleId) -> Unit,
    onEnableFeature: (FeatureId) -> Unit,
    onOpenFeatureControlCenter: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<StudioModuleCategory?>(null) }
    val glass = LocalCyberGlass.current

    val filteredModules by remember(searchQuery, selectedCategory, preferences.pinnedStudioModules) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase(Locale.ROOT)
            StudioModuleId.entries.filter { mod ->
                val catOk = selectedCategory == null || mod.category == selectedCategory
                val queryOk = q.isEmpty() ||
                    mod.title.lowercase(Locale.ROOT).contains(q) ||
                    mod.description.lowercase(Locale.ROOT).contains(q) ||
                    mod.category.label.lowercase(Locale.ROOT).contains(q)
                catOk && queryOk
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("studio_hub_screen"),
        contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "studio_header") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Studio Hub",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (preferences.appMode == AppMode.ADVANCED) {
                                "ADVANCED WORKSTATION • 13 MODULES"
                            } else {
                                "ALL 13 MODULES • OFFLINE SUITE"
                            },
                            style = TelemetryMonoSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    AssistChip(
                        onClick = onOpenFeatureControlCenter,
                        label = { Text("Customize") },
                        modifier = Modifier
                            .tvFocusOutline()
                            .testTag("studio_hub_customize_button")
                    )
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search tools (PDF, Disk, EPUB, Office, Scan, QR)…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear tool search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("studio_hub_search_input")
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("All (${StudioModuleId.entries.size})") },
                        modifier = Modifier.tvFocusOutline()
                    )
                    StudioModuleCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                            label = { Text(cat.label) },
                            modifier = Modifier.tvFocusOutline()
                        )
                    }
                }
            }
        }

        // Pinned Shortcuts row when no filter active
        val pinned = preferences.pinnedStudioModules.filter {
            AdaptiveNavAndFeatureCodec.isModuleEnabled(
                it,
                preferences.disabledFeatureKeys,
                preferences.enabledExperimentalKeys
            )
        }
        if (searchQuery.isBlank() && selectedCategory == null && pinned.isNotEmpty()) {
            item(key = "studio_pinned") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "PINNED SHORTCUTS",
                        style = TelemetryMonoSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pinned.forEach { mod ->
                            AssistChip(
                                onClick = { onLaunchModule(mod) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = iconForStudioModule(mod),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                label = { Text(mod.shortLabel, maxLines = 1) },
                                modifier = Modifier
                                    .tvFocusOutline()
                                    .testTag("pinned_module_${mod.storageKey}")
                            )
                        }
                    }
                }
            }
        }

        items(filteredModules, key = { it.storageKey }) { mod ->
            val enabled = AdaptiveNavAndFeatureCodec.isModuleEnabled(
                mod,
                preferences.disabledFeatureKeys,
                preferences.enabledExperimentalKeys
            )
            val isPinned = mod in preferences.pinnedStudioModules
            val badgeColor = when {
                !enabled -> glass.statusError
                mod.availability == ModuleAvailability.READY -> glass.statusOnline
                mod.availability == ModuleAvailability.HARDWARE_DEPENDENT -> glass.statusWarn
                else -> MaterialTheme.colorScheme.secondary
            }
            val badgeBg = when {
                !enabled -> glass.statusErrorBg
                mod.availability == ModuleAvailability.READY -> glass.statusOnlineBg
                mod.availability == ModuleAvailability.HARDWARE_DEPENDENT -> glass.statusWarnBg
                else -> MaterialTheme.colorScheme.secondaryContainer
            }

            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .tvFocusOutline(MaterialTheme.shapes.medium)
                    .testTag("studio_module_card_${mod.storageKey}"),
                elevated = enabled,
                highlighted = isPinned && enabled
            ) {
                Surface(
                    onClick = {
                        if (enabled) onLaunchModule(mod)
                        else mod.linkedFeature?.let(onEnableFeature)
                    },
                    color = androidx.compose.ui.graphics.Color.Transparent
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (enabled) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = iconForStudioModule(mod),
                                    contentDescription = mod.title,
                                    tint = if (enabled) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = mod.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = badgeBg
                                ) {
                                    Text(
                                        text = if (enabled) mod.availability.badge else "Disabled — Tap Enable",
                                        style = TelemetryMonoSmall,
                                        color = badgeColor,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        maxLines = 1
                                    )
                                }
                            }
                            Text(
                                text = mod.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        IconButton(
                            onClick = { onTogglePinModule(mod) },
                            modifier = Modifier
                                .tvFocusOutline(RoundedCornerShape(24.dp))
                                .testTag("pin_module_${mod.storageKey}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = if (isPinned) "Unpin ${mod.title}" else "Pin ${mod.title}",
                                tint = if (isPinned) glass.statusWarn else MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }

        if (filteredModules.isEmpty()) {
            item(key = "studio_empty") {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("No matching module", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Try searching for Disk, PDF, Office, EPUB, Image, Scan, or QR.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
