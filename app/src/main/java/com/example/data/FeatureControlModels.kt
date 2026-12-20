package com.example.data

/**
 * Modular Feature Control Center & Adaptive 13-Module Registry.
 * Pure Kotlin (100% JVM unit-testable) — disabling a feature hides its interface
 * and skips lazy startup without ever deleting user files or drafts.
 */
enum class FeatureId(
    val storageKey: String,
    val title: String,
    val description: String,
    val category: String,
    val defaultEnabled: Boolean = true,
    val isExperimental: Boolean = false
) {
    FILE_MANAGER("file_manager", "File Manager", "Browse internal storage, SD cards & folders", "Storage & Files"),
    USB_OTG("usb_otg", "USB OTG Manager", "Direct USB Host SCSI/BOT & SAF drive mounting", "Storage & Files"),
    DISK_STUDIO("disk_studio", "Disk Studio", "Inspect MBR/GPT, 11 filesystems & capability-aware format checks", "Storage & Files"),
    PARTITION_MANAGER("partition_manager", "Partition Manager", "Inspect partition boundaries, types & unallocated space", "Storage & Files"),
    PDF_STUDIO("pdf_studio", "PDF Studio", "Read, annotate, merge, split, rotate, watermark & create PDFs", "Documents & PDF"),
    PAPER_KITE("paper_kite", "PaperKite Reader", "EPUB, Markdown, HTML, RTF & TXT reader with highlights & TTS", "Documents & PDF"),
    OFFICE_SUITE("office_suite", "Office Suite", "Document, Spreadsheet (formulas) & Presentation studios", "Documents & PDF"),
    IMAGE_STUDIO("image_studio", "Image Studio", "Non-destructive crop, adjust, filter, watermark, draw & convert", "Image & Scan"),
    DOCUMENT_SCANNER("document_scanner", "Document Scanner", "Camera or photo-picker scan, enhance & multi-page PDF export", "Image & Scan"),
    OCR_ENGINE("ocr_engine", "OCR Engine", "Offline text recognition readiness & optional model disclosure", "Image & Scan"),
    ARCHIVE_STUDIO("archive_studio", "Archive Studio", "ZIP/ZIP64, TAR/TGZ/GZ, CBZ, PKWARE decrypt & integrity checks", "Storage & Files"),
    AUDIO_TOOLS("audio_tools", "Audio Tools", "Media3 audio player, EQ, playlists, tags & trimming", "Media & Security"),
    VIDEO_TOOLS("video_tools", "Video Tools", "Media3 video player, subtitles, aspect ratio, frame grab & trim", "Media & Security"),
    ADVANCED_INSPECTOR("advanced_inspector", "Advanced File Inspector", "Magic-byte signatures, MIME check, hex viewer, EXIF & APK audit", "Media & Security"),
    DUPLICATE_SCANNER("duplicate_scanner", "Duplicate Scanner", "3-stage exact size + head/tail + SHA-256 duplicate finder", "Media & Security"),
    HASH_VERIFICATION("hash_verification", "Hash Verification", "Streaming MD5, SHA-1, SHA-256 & SHA-512 checksum tools", "Media & Security"),
    ADVANCED_SEARCH("advanced_search", "Advanced Search", "Filter by name, extension, size range & modified date", "Storage & Files"),
    DUAL_PANE("dual_pane", "Dual Pane", "Side-by-side directory management, compare & safe sync", "Storage & Files"),
    EXPERIMENTAL_FEATURES("experimental_features", "Experimental Features", "Preview upcoming power diagnostics & labs tools", "Media & Security", defaultEnabled = false, isExperimental = true);

    companion object {
        fun fromKey(key: String?): FeatureId? =
            entries.firstOrNull { it.storageKey == key }
    }
}

enum class StudioModuleCategory(val label: String) {
    STORAGE_FILES("Storage & Files"),
    DOCUMENTS_PDF("Documents & PDF"),
    IMAGE_SCAN("Image & Scan"),
    MEDIA_SECURITY("Media & Security")
}

enum class ModuleAvailability(val badge: String) {
    READY("Ready"),
    HARDWARE_DEPENDENT("Hardware Check"),
    LIMITED("Partial / Honest")
}

enum class StudioModuleId(
    val storageKey: String,
    val title: String,
    val shortLabel: String,
    val description: String,
    val category: StudioModuleCategory,
    val linkedFeature: FeatureId?,
    val availability: ModuleAvailability,
    val canHideFromNav: Boolean = true
) {
    HOME("home", "Home", "Home", "Storage overview, quick categories & pinned shortcuts", StudioModuleCategory.STORAGE_FILES, null, ModuleAvailability.READY, canHideFromNav = false),
    FILES("files", "Files", "Files", "Browse internal storage, SD cards, downloads & recent items", StudioModuleCategory.STORAGE_FILES, FeatureId.FILE_MANAGER, ModuleAvailability.READY),
    STORAGE("storage", "Storage & OTG", "USB OTG", "USB Host flash drives, card readers, HDD/SSD & SAF volumes", StudioModuleCategory.STORAGE_FILES, FeatureId.USB_OTG, ModuleAvailability.HARDWARE_DEPENDENT),
    DISK_STUDIO("disk_studio", "Disk Studio", "Disk", "MBR/GPT inspector, 11-FS signatures & capability-aware formatting", StudioModuleCategory.STORAGE_FILES, FeatureId.DISK_STUDIO, ModuleAvailability.HARDWARE_DEPENDENT),
    PDF_STUDIO("pdf_studio", "PDF Studio", "PDF", "Read, merge, split, rotate, annotate, redact & create PDFs", StudioModuleCategory.DOCUMENTS_PDF, FeatureId.PDF_STUDIO, ModuleAvailability.READY),
    IMAGE_STUDIO("image_studio", "Image Studio", "Images", "Crop, rotate, color adjust, filter, watermark, draw & convert", StudioModuleCategory.IMAGE_SCAN, FeatureId.IMAGE_STUDIO, ModuleAvailability.READY),
    OFFICE("office", "Office Suite", "Office", "Documents (DOCX/MD/RTF), Spreadsheets (formulas) & Slides", StudioModuleCategory.DOCUMENTS_PDF, FeatureId.OFFICE_SUITE, ModuleAvailability.LIMITED),
    ARCHIVE_STUDIO("archive_studio", "Archive Studio", "Archives", "ZIP/ZIP64, TAR/TGZ/CBZ create/extract + 7Z/RAR/BZ2/XZ detect", StudioModuleCategory.STORAGE_FILES, FeatureId.ARCHIVE_STUDIO, ModuleAvailability.READY),
    PAPER_KITE("paper_kite", "PaperKite", "Read", "EPUB, Markdown, HTML, RTF & TXT reader with bookmarks & TTS", StudioModuleCategory.DOCUMENTS_PDF, FeatureId.PAPER_KITE, ModuleAvailability.READY),
    SCAN("scan", "BladeRunner Scan", "Scan", "Camera or photo scan, B&W enhance, PDF export & OCR status", StudioModuleCategory.IMAGE_SCAN, FeatureId.DOCUMENT_SCANNER, ModuleAvailability.HARDWARE_DEPENDENT),
    MEDIA("media", "Media Toolkit", "Media", "Video/audio players, subtitles, EQ, tags, frame grab & trim", StudioModuleCategory.MEDIA_SECURITY, FeatureId.VIDEO_TOOLS, ModuleAvailability.READY),
    TOOLS("tools", "Security & Tools", "Tools", "Hashes, hex, QR, JSON/XML, passwords, vault & cleaner", StudioModuleCategory.MEDIA_SECURITY, FeatureId.ADVANCED_INSPECTOR, ModuleAvailability.READY),
    SETTINGS("settings", "Settings", "Settings", "Feature Control Center, themes, navigation & diagnostics", StudioModuleCategory.MEDIA_SECURITY, null, ModuleAvailability.READY, canHideFromNav = false);

    companion object {
        fun fromKey(key: String?): StudioModuleId? =
            entries.firstOrNull { it.storageKey == key }

        val defaultSimpleBottomTabs: List<StudioModuleId> = listOf(HOME, FILES, STORAGE, MEDIA, TOOLS)
        val defaultAdvancedBottomTabs: List<StudioModuleId> = listOf(HOME, FILES, DISK_STUDIO, MEDIA, TOOLS)
        val defaultPinnedModules: List<StudioModuleId> = listOf(DISK_STUDIO, PDF_STUDIO, IMAGE_STUDIO, OFFICE, ARCHIVE_STUDIO, PAPER_KITE, SCAN)
    }
}

/**
 * Pure-Kotlin serializer/resolver for Feature Control toggles and customizable navigation bars.
 */
object AdaptiveNavAndFeatureCodec {
    fun encodeFeatureOverrides(disabledKeys: Set<String>, enabledExperimentalKeys: Set<String>): Pair<String, String> =
        disabledKeys.sorted().joinToString(",") to enabledExperimentalKeys.sorted().joinToString(",")

    fun decodeKeySet(raw: String): Set<String> =
        raw.split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()

    fun encodeModuleList(modules: List<StudioModuleId>): String =
        modules.distinct().joinToString(",") { it.storageKey }

    fun decodeModuleList(raw: String, fallback: List<StudioModuleId>): List<StudioModuleId> {
        if (raw.isBlank()) return fallback
        val parsed = raw.split(',').mapNotNull { StudioModuleId.fromKey(it.trim()) }.distinct()
        return parsed.ifEmpty { fallback }
    }

    fun isFeatureEnabled(
        featureId: FeatureId,
        disabledFeatureKeys: Set<String>,
        enabledExperimentalKeys: Set<String>
    ): Boolean {
        if (featureId == FeatureId.EXPERIMENTAL_FEATURES) {
            return featureId.storageKey in enabledExperimentalKeys
        }
        return if (featureId.defaultEnabled) {
            featureId.storageKey !in disabledFeatureKeys
        } else {
            featureId.storageKey in enabledExperimentalKeys
        }
    }

    fun isModuleEnabled(
        moduleId: StudioModuleId,
        disabledFeatureKeys: Set<String>,
        enabledExperimentalKeys: Set<String>
    ): Boolean {
        val linked = moduleId.linkedFeature ?: return true
        return isFeatureEnabled(linked, disabledFeatureKeys, enabledExperimentalKeys)
    }

    fun resolveBottomNavTabs(
        mode: AppMode,
        customTabs: List<StudioModuleId>,
        disabledFeatureKeys: Set<String>,
        enabledExperimentalKeys: Set<String>,
        maxTabs: Int = 5
    ): List<StudioModuleId> {
        val base = if (customTabs.isNotEmpty()) {
            customTabs
        } else if (mode == AppMode.ADVANCED) {
            StudioModuleId.defaultAdvancedBottomTabs
        } else {
            StudioModuleId.defaultSimpleBottomTabs
        }
        val filtered = base.distinct().filter {
            !it.canHideFromNav || isModuleEnabled(it, disabledFeatureKeys, enabledExperimentalKeys)
        }.toMutableList()
        if (StudioModuleId.HOME !in filtered) {
            filtered.add(0, StudioModuleId.HOME)
        }
        return filtered.take(maxTabs.coerceIn(3, 5))
    }

    fun reorderMove(list: List<StudioModuleId>, index: Int, delta: Int): List<StudioModuleId> {
        if (index !in list.indices) return list
        val target = (index + delta).coerceIn(0, list.lastIndex)
        if (target == index) return list
        val mutable = list.toMutableList()
        val item = mutable.removeAt(index)
        mutable.add(target, item)
        return mutable
    }
}
