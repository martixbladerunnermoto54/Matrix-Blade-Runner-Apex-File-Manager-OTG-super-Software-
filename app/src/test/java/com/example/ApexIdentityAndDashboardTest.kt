package com.example

import com.matrixbladerunner.apex.core.common.ApexIdentity
import com.matrixbladerunner.apex.core.common.MilestoneState
import com.matrixbladerunner.apex.data.preferences.ApexPreferencesCodec
import com.matrixbladerunner.apex.domain.models.ApexDashboardConfig
import com.matrixbladerunner.apex.domain.models.ApexDashboardSectionId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ApexIdentityAndDashboardTest {

    @Test
    fun apexIdentity_matchesSpecificationAndCoexistsIndependently() {
        assertEquals("Matrix BladeRunner 54", ApexIdentity.DEVELOPER_NAME)
        assertEquals(
            "Matrix BladeRunner Apex File Manager OTG Super Software",
            ApexIdentity.OFFICIAL_APP_NAME
        )
        assertEquals("Matrix BladeRunner Apex", ApexIdentity.SHORT_APP_NAME)
        assertEquals("com.matrixbladerunner.apex.supersoftware", ApexIdentity.APPLICATION_ID)
        assertEquals("com.matrixbladerunner.apex", ApexIdentity.NAMESPACE)
        assertEquals(100, ApexIdentity.VERSION_CODE)
        assertEquals("1.0.0-alpha.1", ApexIdentity.VERSION_NAME)
        assertEquals("Alpha 1 (A1)", ApexIdentity.RELEASE_IDENTITY)
        assertTrue(
            "Launcher label must comply with 30-char Play policy limit",
            ApexIdentity.LAUNCHER_LABEL.length <= ApexIdentity.MAX_LAUNCHER_LABEL_CHARS
        )
        assertTrue(ApexIdentity.isCoexistenceIndependent)
        assertNotEquals(ApexIdentity.APPLICATION_ID, ApexIdentity.LEGACY_COEXIST_APP_ID)
    }

    @Test
    fun apexRoadmap_isMonotonicAndStartsAtAlpha1() {
        val roadmap = ApexIdentity.releaseRoadmap
        assertEquals(10, roadmap.size)
        assertEquals("Alpha 1", roadmap.first().stageName)
        assertEquals(MilestoneState.CURRENT, roadmap.first().state)
        assertEquals("Stable 1.0.0", roadmap.last().stageName)
        assertEquals(1, roadmap.count { it.state == MilestoneState.CURRENT })
        assertEquals(roadmap.map { it.versionCode }.distinct().size, roadmap.size)
        for (i in 1 until roadmap.size) {
            assertTrue(
                "Version codes must strictly increase along roadmap",
                roadmap[i].versionCode > roadmap[i - 1].versionCode
            )
        }
    }

    @Test
    fun apexDashboardConfig_togglesOptionalSectionsAndProtectsCore() {
        val initial = ApexDashboardConfig()
        assertEquals(ApexDashboardSectionId.entries.size, initial.visibleCount)

        val hiddenRecent = initial.toggle(ApexDashboardSectionId.RECENT_FILES)
        assertFalse(hiddenRecent.isVisible(ApexDashboardSectionId.RECENT_FILES))
        assertEquals(ApexDashboardSectionId.entries.size - 1, hiddenRecent.visibleCount)

        val restoredRecent = hiddenRecent.toggle(ApexDashboardSectionId.RECENT_FILES)
        assertTrue(restoredRecent.isVisible(ApexDashboardSectionId.RECENT_FILES))

        val attemptedCoreHide = initial.toggle(ApexDashboardSectionId.CONTROL_CENTER_AND_ABOUT)
        assertTrue(attemptedCoreHide.isVisible(ApexDashboardSectionId.CONTROL_CENTER_AND_ABOUT))
        assertTrue(attemptedCoreHide.hiddenSectionIds.isEmpty())
    }

    @Test
    fun apexPreferencesCodec_roundTripsHiddenSectionsAndIgnoresInvalidKeys() {
        val config = ApexDashboardConfig(
            hiddenSectionIds = setOf(
                ApexDashboardSectionId.RECENT_FILES,
                ApexDashboardSectionId.EXTERNAL_AND_USB,
                ApexDashboardSectionId.CONTROL_CENTER_AND_ABOUT
            )
        )
        val encoded = ApexPreferencesCodec.encodeConfig(config)
        assertEquals("external_and_usb,recent_files", encoded)

        val decoded = ApexPreferencesCodec.decodeConfig("$encoded,unknown_key,control_and_about")
        assertFalse(decoded.isVisible(ApexDashboardSectionId.RECENT_FILES))
        assertFalse(decoded.isVisible(ApexDashboardSectionId.EXTERNAL_AND_USB))
        assertTrue(decoded.isVisible(ApexDashboardSectionId.STORAGE_OVERVIEW))
        assertTrue(decoded.isVisible(ApexDashboardSectionId.CONTROL_CENTER_AND_ABOUT))

        assertTrue(ApexPreferencesCodec.decodeHiddenSections("   ").isEmpty())
    }
}
