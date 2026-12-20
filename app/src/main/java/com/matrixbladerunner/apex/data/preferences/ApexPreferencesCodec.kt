package com.matrixbladerunner.apex.data.preferences

import com.matrixbladerunner.apex.domain.models.ApexDashboardConfig
import com.matrixbladerunner.apex.domain.models.ApexDashboardSectionId

/**
 * Pure-Kotlin serialization codecs for Apex-specific UI customization preferences.
 */
object ApexPreferencesCodec {
    const val KEY_HAS_SEEN_APEX_WELCOME = "apex_has_seen_welcome_v1"
    const val KEY_HIDDEN_DASHBOARD_SECTIONS = "apex_hidden_dashboard_sections_v1"

    fun encodeHiddenSections(hidden: Set<ApexDashboardSectionId>): String =
        hidden
            .filterNot { it.isCoreRequired }
            .map { it.storageKey }
            .sorted()
            .joinToString(",")

    fun decodeHiddenSections(raw: String?): Set<ApexDashboardSectionId> {
        if (raw.isNullOrBlank()) return emptySet()
        return raw.split(',')
            .mapNotNull { ApexDashboardSectionId.fromKey(it) }
            .filterNot { it.isCoreRequired }
            .toSet()
    }

    fun decodeConfig(raw: String?): ApexDashboardConfig =
        ApexDashboardConfig(hiddenSectionIds = decodeHiddenSections(raw))

    fun encodeConfig(config: ApexDashboardConfig): String =
        encodeHiddenSections(config.hiddenSectionIds)
}
