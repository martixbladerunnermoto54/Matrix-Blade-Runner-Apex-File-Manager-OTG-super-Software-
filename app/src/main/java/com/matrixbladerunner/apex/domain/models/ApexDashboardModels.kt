package com.matrixbladerunner.apex.domain.models

/**
 * Customizable sections displayed on the Matrix BladeRunner Apex Command Dashboard.
 */
enum class ApexDashboardSectionId(
    val storageKey: String,
    val label: String,
    val description: String,
    val isCoreRequired: Boolean = false
) {
    STORAGE_OVERVIEW(
        storageKey = "storage_overview",
        label = "Storage Overview & Statistics",
        description = "Internal usage meter, category breakdown, and quick storage health"
    ),
    EXTERNAL_AND_USB(
        storageKey = "external_and_usb",
        label = "External Storage & USB OTG",
        description = "SD cards, SAF drives, and connected USB mass-storage volumes"
    ),
    QUICK_ACTIONS(
        storageKey = "quick_actions",
        label = "Apex Quick Actions",
        description = "One-tap launch for Scan, New Doc, PDF Merge, Archive, Hash & Media"
    ),
    SUITE_SHORTCUTS(
        storageKey = "suite_shortcuts",
        label = "12-Suite Shortcuts & Studio Hub",
        description = "Direct launchers for Disk Studio, PDF, PaperKite, Office, Image & Security"
    ),
    RECENT_FILES(
        storageKey = "recent_files",
        label = "Recent Files & Bookmarks",
        description = "Recently accessed directories and pinned favorite folders"
    ),
    CONTROL_CENTER_AND_ABOUT(
        storageKey = "control_and_about",
        label = "Feature Control, Settings & About",
        description = "Release identity, offline privacy badge, and module switches",
        isCoreRequired = true
    );

    companion object {
        fun fromKey(raw: String): ApexDashboardSectionId? =
            entries.firstOrNull { it.storageKey.equals(raw.trim(), ignoreCase = true) }
    }
}

/**
 * Pure-Kotlin snapshot summarizing Apex command dashboard visibility preferences.
 */
data class ApexDashboardConfig(
    val hiddenSectionIds: Set<ApexDashboardSectionId> = emptySet()
) {
    fun isVisible(id: ApexDashboardSectionId): Boolean =
        id.isCoreRequired || id !in hiddenSectionIds

    fun toggle(id: ApexDashboardSectionId): ApexDashboardConfig {
        if (id.isCoreRequired) return this
        val next = hiddenSectionIds.toMutableSet()
        if (!next.add(id)) {
            next.remove(id)
        }
        return copy(hiddenSectionIds = next)
    }

    val visibleCount: Int
        get() = ApexDashboardSectionId.entries.count { isVisible(it) }
}
