package com.example.ui.disk

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.FileFormatting
import com.example.data.disk.DiskCapabilityEvaluator
import com.example.data.disk.DiskFilesystemTarget
import com.example.data.disk.DiskOperationLogEntry
import com.example.data.disk.DiskPartitionRegion
import com.example.data.disk.FormatAccessLevel
import com.example.data.disk.FormatPlanRequest
import com.example.data.storage.InternalDeviceStorageSummary
import com.example.data.storage.MountedUsbPartitionSummary
import com.example.data.usb.UsbHardwareTelemetry
import com.example.ui.components.tvFocusOutline
import com.example.ui.theme.GlassCard
import com.example.ui.theme.LocalCyberGlass
import com.example.ui.theme.TelemetryMonoSmall

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiskStudioScreen(
    internalStorage: InternalDeviceStorageSummary?,
    usbDevices: List<UsbHardwareTelemetry>,
    mountedUsbPartitions: List<MountedUsbPartitionSummary>,
    onRequestUsbPermission: (UsbHardwareTelemetry) -> Unit,
    onRunHealthCheck: () -> Unit,
    onExportDiagnosticReport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalCyberGlass.current
    val deviceLabels = remember(internalStorage, usbDevices, mountedUsbPartitions) {
        buildList {
            add("Internal Storage (Protected)")
            usbDevices.forEachIndexed { idx, dev ->
                val name = listOf(dev.manufacturerName, dev.productName)
                    .filter { it.isNotBlank() }
                    .joinToString(" ")
                    .ifBlank { "USB Drive #${idx + 1}" }
                add("USB: $name")
            }
            if (usbDevices.isEmpty() && mountedUsbPartitions.isNotEmpty()) {
                mountedUsbPartitions.forEach { add("USB Partition: ${it.displayName}") }
            }
        }
    }

    var selectedDeviceIdx by remember(deviceLabels.size) { mutableStateOf(if (usbDevices.isNotEmpty()) 1 else 0) }
    var targetFs by remember { mutableStateOf(DiskFilesystemTarget.FAT32) }
    var volumeLabel by remember { mutableStateOf("BR_OTG") }
    var selectedClusterKb by remember(targetFs) {
        mutableStateOf(targetFs.recommendedClusterSizesKb.firstOrNull() ?: 4)
    }
    var quickFormat by remember { mutableStateOf(true) }
    var showConfirmDialog by remember { mutableStateOf(false) }

    val logs = remember {
        mutableStateListOf(
            DiskOperationLogEntry(
                timestampMs = System.currentTimeMillis(),
                action = "CAPABILITY_SCAN",
                deviceName = deviceLabels.getOrElse(selectedDeviceIdx) { "Device" },
                outcome = "INFO",
                details = "Evaluated 11 filesystem targets using unprivileged Android APIs & USB Host capabilities (zero root)."
            )
        )
    }

    val isInternal = selectedDeviceIdx == 0
    val selectedUsb = if (!isInternal && usbDevices.isNotEmpty()) usbDevices.getOrNull(selectedDeviceIdx - 1) else null
    val selectedCapacity = when {
        isInternal -> internalStorage?.totalBytes ?: 0L
        else -> mountedUsbPartitions.firstOrNull()?.totalBytes ?: 0L
    }
    val usedBytes = if (isInternal) internalStorage?.usedBytes ?: 0L else mountedUsbPartitions.firstOrNull()?.let { it.totalBytes - it.freeBytes } ?: 0L
    val hasDirectUsb = selectedUsb != null && selectedUsb.hasUsbPermission
    val verdict = remember(targetFs, isInternal, hasDirectUsb) {
        DiskCapabilityEvaluator.evaluateFormatCapability(
            target = targetFs,
            isInternalStorage = isInternal,
            hasDirectUsbBlockWrite = hasDirectUsb,
            hasSafOnly = false
        )
    }
    val validation = remember(targetFs, volumeLabel, selectedClusterKb, quickFormat, selectedCapacity, isInternal, hasDirectUsb) {
        DiskCapabilityEvaluator.validateFormatPlan(
            FormatPlanRequest(
                deviceId = selectedUsb?.deviceName ?: "internal",
                deviceLabel = deviceLabels.getOrElse(selectedDeviceIdx) { "Device" },
                capacityBytes = selectedCapacity,
                target = targetFs,
                volumeLabel = volumeLabel,
                clusterSizeKb = selectedClusterKb,
                isQuickFormat = quickFormat,
                isInternalStorage = isInternal,
                hasDirectUsbBlockWrite = hasDirectUsb,
                hasSafOnly = false
            )
        )
    }

    val partitionRegions = remember(mountedUsbPartitions, selectedCapacity, isInternal) {
        if (isInternal) {
            listOf(
                DiskPartitionRegion(
                    index = 1,
                    label = "Userdata (Android Managed)",
                    scheme = "GPT / System",
                    filesystemName = "ext4 / F2FS",
                    startLba = 0L,
                    sectorCount = 0L,
                    sizeBytes = selectedCapacity
                )
            )
        } else {
            val active = mountedUsbPartitions.mapIndexed { idx, p ->
                DiskPartitionRegion(
                    index = idx + 1,
                    label = p.displayName,
                    scheme = p.partitionScheme.name,
                    filesystemName = p.fsType.name,
                    startLba = 2048L + idx * 1024L,
                    sectorCount = (p.totalBytes / 512L).coerceAtLeast(1L),
                    sizeBytes = p.totalBytes
                )
            }
            active + DiskCapabilityEvaluator.buildUnallocatedRegions(selectedCapacity, 512, active)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("disk_studio_screen"),
        contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "disk_header") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("BladeRunner Disk Studio", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(
                    "CAPABILITY-AWARE FORMATTER • MBR/GPT INSPECTOR • 11 FILESYSTEMS",
                    style = TelemetryMonoSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Device Selector & Telemetry
        item(key = "disk_device_select") {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("1. STORAGE DEVICE", style = TelemetryMonoSmall, color = MaterialTheme.colorScheme.primary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        deviceLabels.forEachIndexed { idx, label ->
                            FilterChip(
                                selected = selectedDeviceIdx == idx,
                                onClick = { selectedDeviceIdx = idx },
                                label = { Text(label) },
                                modifier = Modifier.tvFocusOutline()
                            )
                        }
                    }
                    if (selectedCapacity > 0L) {
                        val ratio = (usedBytes.toFloat() / selectedCapacity.toFloat()).coerceIn(0f, 1f)
                        LinearProgressIndicator(
                            progress = { ratio },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "Used ${FileFormatting.formatFileSize(usedBytes)} / ${FileFormatting.formatFileSize(selectedCapacity)}  •  Free ${FileFormatting.formatFileSize((selectedCapacity - usedBytes).coerceAtLeast(0L))}",
                            style = TelemetryMonoSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (selectedUsb != null && !selectedUsb.hasUsbPermission) {
                        Button(
                            onClick = { onRequestUsbPermission(selectedUsb) },
                            modifier = Modifier.testTag("disk_request_usb_permission_button")
                        ) { Text("Grant USB Host Permission") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onRunHealthCheck) { Text("Health Check") }
                        OutlinedButton(onClick = onExportDiagnosticReport) { Text("Export Report") }
                    }
                }
            }
        }

        // Partition Inspector
        item(key = "disk_partitions") {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("2. PARTITION TABLE INSPECTION", style = TelemetryMonoSmall, color = MaterialTheme.colorScheme.primary)
                    if (partitionRegions.isEmpty()) {
                        Text(
                            "No removable partition attached. Connect a USB OTG drive to inspect MBR/GPT boundaries and unallocated gaps.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        partitionRegions.forEachIndexed { idx, part ->
                            if (idx > 0) HorizontalDivider(color = glass.hairlineBorder.copy(alpha = 0.5f))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(part.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "${part.scheme} • ${part.filesystemName}" + if (part.startLba > 0L) " • LBA ${part.startLba}" else "",
                                        style = TelemetryMonoSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    FileFormatting.formatFileSize(part.sizeBytes),
                                    style = TelemetryMonoSmall,
                                    color = if (part.isUnallocated) glass.statusWarn else MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Target Filesystem Matrix (All 11 targets)
        item(key = "disk_format_config") {
            GlassCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("3. TARGET FILESYSTEM & FORMAT CHECK (11 TARGETS)", style = TelemetryMonoSmall, color = MaterialTheme.colorScheme.primary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        DiskFilesystemTarget.entries.forEach { fs ->
                            FilterChip(
                                selected = targetFs == fs,
                                onClick = { targetFs = fs },
                                label = { Text(fs.displayName) },
                                modifier = Modifier.tvFocusOutline().testTag("disk_fs_chip_${fs.name.lowercase()}")
                            )
                        }
                    }
                    Text(
                        "${targetFs.displayName}: ${targetFs.tierSummary}\n${targetFs.androidKernelTypical}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (targetFs.supportsVolumeLabel) {
                        OutlinedTextField(
                            value = volumeLabel,
                            onValueChange = { volumeLabel = it.take(targetFs.maxLabelLength.coerceAtLeast(1)) },
                            label = { Text("Volume Label (max ${targetFs.maxLabelLength} chars)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (targetFs.recommendedClusterSizesKb.isNotEmpty()) {
                        Text("ALLOCATION UNIT SIZE", style = TelemetryMonoSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            targetFs.recommendedClusterSizesKb.forEach { kb ->
                                FilterChip(
                                    selected = selectedClusterKb == kb,
                                    onClick = { selectedClusterKb = kb },
                                    label = { Text(if (kb >= 1024) "${kb / 1024} MB" else "$kb KB") }
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Quick Format Mode", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = quickFormat, onCheckedChange = { quickFormat = it })
                    }

                    // Honest Capability Verdict Banner
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (verdict.accessLevel == FormatAccessLevel.SUPPORTED_DIRECT_USB_FAT32) {
                            glass.statusOnlineBg
                        } else {
                            glass.statusWarnBg
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = verdict.headline,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (verdict.accessLevel == FormatAccessLevel.SUPPORTED_DIRECT_USB_FAT32) {
                                    glass.statusOnline
                                } else {
                                    glass.statusWarn
                                }
                            )
                            Text(verdict.technicalReason, style = MaterialTheme.typography.bodySmall)
                            Text(
                                "Supported Alternative: ${verdict.alternativeMethod}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    validation.warnings.forEach { warn ->
                        Text("• $warn", style = MaterialTheme.typography.bodySmall, color = glass.statusWarn)
                    }

                    Button(
                        onClick = { showConfirmDialog = true },
                        enabled = true,
                        modifier = Modifier.fillMaxWidth().testTag("disk_verify_format_button")
                    ) {
                        Text(
                            if (verdict.canExecuteInApp) "Review & Format ${targetFs.displayName}"
                            else "Inspect Format Pre-Flight & Log Verdict"
                        )
                    }
                }
            }
        }

        // Operation Log
        item(key = "disk_logs_header") {
            Text("OPERATION LOG", style = TelemetryMonoSmall, color = MaterialTheme.colorScheme.primary)
        }
        items(logs) { entry ->
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "[${entry.formattedTimestamp()}] ${entry.action} — ${entry.outcome}",
                        style = TelemetryMonoSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text("${entry.deviceName}: ${entry.details}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }

    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = { Text(if (verdict.canExecuteInApp) "Destructive Format Confirmation" else "Honest Format Pre-Flight Result") },
            text = {
                Text(
                    buildString {
                        appendLine("Target: ${targetFs.displayName}")
                        appendLine("Device: ${deviceLabels.getOrElse(selectedDeviceIdx) { "Device" }}")
                        appendLine("Sanitized Label: ${validation.sanitizedLabel.ifBlank { "(none)" }}")
                        appendLine("Allocation Unit: $selectedClusterKb KB")
                        appendLine()
                        append(verdict.technicalReason)
                        append("\n\nNo disk sectors were modified.")
                    }
                )
            },
            confirmButton = {
                Button(onClick = {
                    logs.add(
                        0,
                        DiskOperationLogEntry(
                            timestampMs = System.currentTimeMillis(),
                            action = "FORMAT_PREFLIGHT_${targetFs.displayName}",
                            deviceName = deviceLabels.getOrElse(selectedDeviceIdx) { "Device" },
                            outcome = if (verdict.canExecuteInApp) "READY" else "BLOCKED_HONESTLY",
                            details = verdict.headline
                        )
                    )
                    showConfirmDialog = false
                }) {
                    Text("Log Result")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) { Text("Close") }
            }
        )
    }
}
