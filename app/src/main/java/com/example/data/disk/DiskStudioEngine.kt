package com.example.data.disk

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * BladeRunner Disk Studio — Pure-Kotlin 11-filesystem signature identifier,
 * honest formatting capability detector, partition plan validator & operation log.
 *
 * Strictly zero fake formatting, zero secret root calls, zero NDK/JNI.
 */
enum class DiskFilesystemTarget(
    val displayName: String,
    val tierSummary: String,
    val maxSingleFileBytes: Long?,
    val recommendedClusterSizesKb: List<Int>,
    val supportsVolumeLabel: Boolean,
    val maxLabelLength: Int,
    val androidKernelTypical: String
) {
    FAT32(
        displayName = "FAT32",
        tierSummary = "Detection, Inspection, Userspace R/W & Device-Dependent Format",
        maxSingleFileBytes = 4_294_967_295L, // 4 GiB - 1
        recommendedClusterSizesKb = listOf(4, 8, 16, 32, 64),
        supportsVolumeLabel = true,
        maxLabelLength = 11,
        androidKernelTypical = "Natively mounted by most Android devices"
    ),
    EXFAT(
        displayName = "exFAT",
        tierSummary = "Detection, Inspection & Read-Only Userspace Bridge",
        maxSingleFileBytes = null, // > 4 GiB supported
        recommendedClusterSizesKb = listOf(32, 64, 128, 256, 512, 1024),
        supportsVolumeLabel = true,
        maxLabelLength = 15,
        androidKernelTypical = "Mounted on modern OEM Android 11+ kernels; older devices vary"
    ),
    NTFS(
        displayName = "NTFS",
        tierSummary = "Detection, Inspection & Safety-Gated Userspace R/W Bridge",
        maxSingleFileBytes = null,
        recommendedClusterSizesKb = listOf(4, 8, 16, 32, 64),
        supportsVolumeLabel = true,
        maxLabelLength = 32,
        androidKernelTypical = "Often unsupported by stock Android kernel; BladeRunner USB bridge applies"
    ),
    EXT2(
        displayName = "ext2",
        tierSummary = "Detection & Read-Only Inspection",
        maxSingleFileBytes = null,
        recommendedClusterSizesKb = listOf(1, 2, 4),
        supportsVolumeLabel = true,
        maxLabelLength = 16,
        androidKernelTypical = "Not exposed as user removable storage by standard Android"
    ),
    EXT3(
        displayName = "ext3",
        tierSummary = "Detection & Read-Only Inspection",
        maxSingleFileBytes = null,
        recommendedClusterSizesKb = listOf(1, 2, 4),
        supportsVolumeLabel = true,
        maxLabelLength = 16,
        androidKernelTypical = "Not exposed as user removable storage by standard Android"
    ),
    EXT4(
        displayName = "ext4",
        tierSummary = "Detection & Read-Only Inspection",
        maxSingleFileBytes = null,
        recommendedClusterSizesKb = listOf(1, 2, 4),
        supportsVolumeLabel = true,
        maxLabelLength = 16,
        androidKernelTypical = "Internal Android FS; external ext4 drives are read-only in Tier 3"
    ),
    F2FS(
        displayName = "F2FS",
        tierSummary = "Signature Identification Only",
        maxSingleFileBytes = null,
        recommendedClusterSizesKb = listOf(4),
        supportsVolumeLabel = true,
        maxLabelLength = 16,
        androidKernelTypical = "Flash-Friendly FS used internally by Android; formatting requires OS tools"
    ),
    BTRFS(
        displayName = "Btrfs",
        tierSummary = "Signature Identification Only",
        maxSingleFileBytes = null,
        recommendedClusterSizesKb = listOf(4, 16, 32, 64),
        supportsVolumeLabel = true,
        maxLabelLength = 255,
        androidKernelTypical = "Not natively mounted on stock Android"
    ),
    XFS(
        displayName = "XFS",
        tierSummary = "Signature Identification Only",
        maxSingleFileBytes = null,
        recommendedClusterSizesKb = listOf(4),
        supportsVolumeLabel = true,
        maxLabelLength = 12,
        androidKernelTypical = "Not natively mounted on stock Android"
    ),
    APFS(
        displayName = "APFS",
        tierSummary = "Signature Identification Only",
        maxSingleFileBytes = null,
        recommendedClusterSizesKb = emptyList(),
        supportsVolumeLabel = false,
        maxLabelLength = 0,
        androidKernelTypical = "Apple filesystem — unsupported for mount or format on Android"
    ),
    HFS_PLUS(
        displayName = "HFS+",
        tierSummary = "Signature Identification Only",
        maxSingleFileBytes = null,
        recommendedClusterSizesKb = emptyList(),
        supportsVolumeLabel = false,
        maxLabelLength = 0,
        androidKernelTypical = "Legacy Apple filesystem — unsupported for mount or format on Android"
    )
}

enum class FormatAccessLevel {
    SUPPORTED_DIRECT_USB_FAT32,
    UNSUPPORTED_ON_DEVICE,
    OS_SYSTEM_SETTINGS_REQUIRED,
    READ_ONLY_INTERNAL
}

data class FormatCapabilityVerdict(
    val target: DiskFilesystemTarget,
    val accessLevel: FormatAccessLevel,
    val headline: String,
    val technicalReason: String,
    val alternativeMethod: String,
    val canExecuteInApp: Boolean
)

data class DiskPartitionRegion(
    val index: Int,
    val label: String,
    val scheme: String,
    val filesystemName: String,
    val startLba: Long,
    val sectorCount: Long,
    val sizeBytes: Long,
    val isUnallocated: Boolean = false
)

data class DiskOperationLogEntry(
    val timestampMs: Long,
    val action: String,
    val deviceName: String,
    val outcome: String,
    val details: String
) {
    fun formattedTimestamp(): String =
        SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(timestampMs))
}

data class FormatPlanRequest(
    val deviceId: String,
    val deviceLabel: String,
    val capacityBytes: Long,
    val target: DiskFilesystemTarget,
    val volumeLabel: String,
    val clusterSizeKb: Int,
    val isQuickFormat: Boolean,
    val isInternalStorage: Boolean,
    val hasDirectUsbBlockWrite: Boolean,
    val hasSafOnly: Boolean
)

data class FormatPlanValidation(
    val isValid: Boolean,
    val sanitizedLabel: String,
    val warnings: List<String>,
    val blockingReason: String? = null
)

object DiskFilesystemSignatureDetector {

    /**
     * Identifies all 11 master-spec filesystem targets from raw partition boot/superblock bytes.
     * Supports reading offsets up to 66 KiB when available (Btrfs superblock sits at 64 KiB).
     */
    fun identifyFromSuperblock(buffer: ByteArray, length: Int = buffer.size): DiskFilesystemTarget? {
        if (length < 16) return null
        fun asciiAt(offset: Int, count: Int): String {
            if (offset < 0 || offset + count > length) return ""
            return buildString(count) {
                for (i in 0 until count) {
                    val b = buffer[offset + i].toInt() and 0xFF
                    append(if (b in 32..126) b.toChar() else '\u0000')
                }
            }
        }
        fun le16(offset: Int): Int {
            if (offset < 0 || offset + 2 > length) return 0
            return (buffer[offset].toInt() and 0xFF) or ((buffer[offset + 1].toInt() and 0xFF) shl 8)
        }
        fun be16(offset: Int): Int {
            if (offset < 0 || offset + 2 > length) return 0
            return ((buffer[offset].toInt() and 0xFF) shl 8) or (buffer[offset + 1].toInt() and 0xFF)
        }
        fun le32(offset: Int): Long {
            if (offset < 0 || offset + 4 > length) return 0L
            return (buffer[offset].toLong() and 0xFFL) or
                ((buffer[offset + 1].toLong() and 0xFFL) shl 8) or
                ((buffer[offset + 2].toLong() and 0xFFL) shl 16) or
                ((buffer[offset + 3].toLong() and 0xFFL) shl 24)
        }

        // Btrfs superblock at 0x10040: "_BHRfS_M"
        if (length >= 0x10048 && asciiAt(0x10040, 8) == "_BHRfS_M") return DiskFilesystemTarget.BTRFS

        // XFS superblock at 0x0: "XFSB"
        if (asciiAt(0, 4) == "XFSB") return DiskFilesystemTarget.XFS

        // APFS container superblock NXSB magic at offset 32 (0x20)
        if (length >= 36 && asciiAt(32, 4) == "NXSB") return DiskFilesystemTarget.APFS

        // HFS+ volume header at offset 1024 (0x400): "H+" or "HX"
        if (length >= 1026) {
            val hfs = be16(1024)
            if (hfs == 0x482B || hfs == 0x4858) return DiskFilesystemTarget.HFS_PLUS
        }

        // F2FS superblock magic 0xF2F52010 at offset 1024 (0x400)
        if (length >= 1028 && le32(1024) == 0xF2F52010L) return DiskFilesystemTarget.F2FS

        // ext2/ext3/ext4 superblock at offset 1024, magic 0xEF53 at 1024 + 0x38 (1080)
        if (length >= 1024 + 0x64 && le16(1024 + 0x38) == 0xEF53) {
            val featureCompat = le32(1024 + 0x5C)
            val featureIncompat = le32(1024 + 0x60)
            val hasJournal = (featureCompat and 0x0004L) != 0L
            val hasExtentsOr64Bit = (featureIncompat and (0x0040L or 0x0080L or 0x0200L)) != 0L
            return when {
                hasExtentsOr64Bit -> DiskFilesystemTarget.EXT4
                hasJournal -> DiskFilesystemTarget.EXT3
                else -> DiskFilesystemTarget.EXT2
            }
        }

        // NTFS / exFAT / FAT32 at offset 0
        val oem = asciiAt(3, 8)
        if (oem.startsWith("EXFAT")) return DiskFilesystemTarget.EXFAT
        if (oem.startsWith("NTFS")) return DiskFilesystemTarget.NTFS
        if (length >= 90 && asciiAt(82, 5) == "FAT32") return DiskFilesystemTarget.FAT32
        if (length >= 60 && asciiAt(54, 3) == "FAT") return DiskFilesystemTarget.FAT32

        return null
    }
}

object DiskCapabilityEvaluator {

    fun evaluateFormatCapability(
        target: DiskFilesystemTarget,
        isInternalStorage: Boolean,
        hasDirectUsbBlockWrite: Boolean,
        hasSafOnly: Boolean
    ): FormatCapabilityVerdict {
        if (isInternalStorage) {
            return FormatCapabilityVerdict(
                target = target,
                accessLevel = FormatAccessLevel.READ_ONLY_INTERNAL,
                headline = "Protected internal storage",
                technicalReason = "Android prohibits apps from formatting or repartitioning internal device storage to protect the OS and user data.",
                alternativeMethod = "Use Android System Settings → Storage for system-managed storage resets.",
                canExecuteInApp = false
            )
        }

        if (hasSafOnly && !hasDirectUsbBlockWrite) {
            return FormatCapabilityVerdict(
                target = target,
                accessLevel = FormatAccessLevel.OS_SYSTEM_SETTINGS_REQUIRED,
                headline = "Unsupported via Android SAF",
                technicalReason = "Storage Access Framework (content://) only exposes document files — it does not expose raw sectors, partition tables, or a disk formatting API.",
                alternativeMethod = "Grant direct USB Host access to a connected OTG drive, or use Android System Settings → Storage → Format.",
                canExecuteInApp = false
            )
        }

        if (!hasDirectUsbBlockWrite) {
            return FormatCapabilityVerdict(
                target = target,
                accessLevel = FormatAccessLevel.UNSUPPORTED_ON_DEVICE,
                headline = "No writable block device attached",
                technicalReason = "Connect a USB OTG mass storage drive and approve USB Host permission before formatting checks can run.",
                alternativeMethod = "Attach a USB flash drive / card reader via OTG adapter, or format using a PC / Android Storage settings.",
                canExecuteInApp = false
            )
        }

        return when (target) {
            DiskFilesystemTarget.FAT32 -> FormatCapabilityVerdict(
                target = target,
                accessLevel = FormatAccessLevel.OS_SYSTEM_SETTINGS_REQUIRED,
                headline = "Pre-flight ready — OS or PC tool required for partition wipe",
                technicalReason = "BladeRunner OTG supports direct FAT32 sector reading/writing and health inspection on USB Host drives, but unprivileged Android apps cannot safely lock/unmount the OS kernel mount before replacing the MBR/FAT allocation table.",
                alternativeMethod = "Use Android System Settings → Storage → Format (when the OS detects the drive), or format on Linux/Windows/macOS before connecting via BladeRunner OTG.",
                canExecuteInApp = false
            )
            DiskFilesystemTarget.EXFAT,
            DiskFilesystemTarget.NTFS,
            DiskFilesystemTarget.EXT2,
            DiskFilesystemTarget.EXT3,
            DiskFilesystemTarget.EXT4,
            DiskFilesystemTarget.F2FS,
            DiskFilesystemTarget.BTRFS,
            DiskFilesystemTarget.XFS,
            DiskFilesystemTarget.APFS,
            DiskFilesystemTarget.HFS_PLUS -> FormatCapabilityVerdict(
                target = target,
                accessLevel = FormatAccessLevel.UNSUPPORTED_ON_DEVICE,
                headline = "Unsupported for in-app formatting on unprivileged Android",
                technicalReason = "Formatting ${target.displayName} requires kernel-level filesystem tools (mkfs) or privileged system permissions that BladeRunner OTG intentionally does not request (zero root, zero native binaries).",
                alternativeMethod = "Use a desktop disk utility (Windows Disk Management, macOS Disk Utility, or Linux GParted/mkfs) to format as ${target.displayName}, then inspect and browse it with BladeRunner OTG.",
                canExecuteInApp = false
            )
        }
    }

    fun validateFormatPlan(request: FormatPlanRequest): FormatPlanValidation {
        val verdict = evaluateFormatCapability(
            target = request.target,
            isInternalStorage = request.isInternalStorage,
            hasDirectUsbBlockWrite = request.hasDirectUsbBlockWrite,
            hasSafOnly = request.hasSafOnly
        )
        val sanitized = request.volumeLabel
            .trim()
            .replace(Regex("[^A-Za-z0-9 _-]"), "")
            .take(request.target.maxLabelLength.coerceAtLeast(0))
        val warnings = mutableListOf<String>()

        if (request.target == DiskFilesystemTarget.FAT32) {
            warnings.add("FAT32 cannot store any single file larger than 4 GiB - 1 byte.")
            if (request.capacityBytes > 32L * 1024L * 1024L * 1024L) {
                warnings.add("Drives larger than 32 GiB formatted as FAT32 may have slower compatibility checks on older TVs or cameras.")
            }
        }
        if (request.target == DiskFilesystemTarget.NTFS) {
            warnings.add("Some Android TVs and stock phones lack native NTFS kernel drivers (BladeRunner USB bridge enables access).")
        }
        if (request.target in setOf(DiskFilesystemTarget.APFS, DiskFilesystemTarget.HFS_PLUS)) {
            warnings.add("${request.target.displayName} drives cannot be mounted directly by standard Android devices.")
        }
        if (request.capacityBytes <= 0L) {
            warnings.add("Device capacity could not be verified. Reconnect the drive before proceeding.")
        }

        return FormatPlanValidation(
            isValid = verdict.canExecuteInApp && request.capacityBytes > 0L,
            sanitizedLabel = sanitized,
            warnings = warnings,
            blockingReason = if (!verdict.canExecuteInApp) verdict.technicalReason else null
        )
    }

    fun buildUnallocatedRegions(
        totalCapacityBytes: Long,
        sectorSizeBytes: Int,
        partitions: List<DiskPartitionRegion>
    ): List<DiskPartitionRegion> {
        if (totalCapacityBytes <= 0L || sectorSizeBytes <= 0 || partitions.isEmpty()) return emptyList()
        val totalSectors = totalCapacityBytes / sectorSizeBytes
        val sorted = partitions.filter { !it.isUnallocated && it.sectorCount > 0L }.sortedBy { it.startLba }
        val result = mutableListOf<DiskPartitionRegion>()
        var cursor = 2048L // standard 1 MiB alignment boundary
        var unallocIndex = 1
        for (part in sorted) {
            if (part.startLba > cursor + 2048L) {
                val gapSectors = part.startLba - cursor
                result.add(
                    DiskPartitionRegion(
                        index = unallocIndex++,
                        label = "Unallocated Space",
                        scheme = part.scheme,
                        filesystemName = "Unallocated",
                        startLba = cursor,
                        sectorCount = gapSectors,
                        sizeBytes = gapSectors * sectorSizeBytes,
                        isUnallocated = true
                    )
                )
            }
            cursor = maxOf(cursor, part.startLba + part.sectorCount)
        }
        if (totalSectors > cursor + 2048L) {
            val tailSectors = totalSectors - cursor
            result.add(
                DiskPartitionRegion(
                    index = unallocIndex,
                    label = "Unallocated Space",
                    scheme = sorted.first().scheme,
                    filesystemName = "Unallocated",
                    startLba = cursor,
                    sectorCount = tailSectors,
                    sizeBytes = tailSectors * sectorSizeBytes,
                    isUnallocated = true
                )
            )
        }
        return result
    }
}
