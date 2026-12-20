package com.matrixbladerunner.apex.core.common

/**
 * Immutable product identity, versioning, coexistence metadata, and release roadmap for
 * Matrix BladeRunner Apex File Manager OTG Super Software.
 */
object ApexIdentity {
    const val DEVELOPER_NAME = "Matrix BladeRunner 54"
    const val OFFICIAL_APP_NAME = "Matrix BladeRunner Apex File Manager OTG Super Software"
    const val SHORT_APP_NAME = "Matrix BladeRunner Apex"
    const val LAUNCHER_LABEL = "Matrix BladeRunner Apex"
    const val BRAND_WORDMARK = "MATRIX // APEX"
    const val TAGLINE = "ONE APPLICATION. EVERY TOOL. COMPLETE DIGITAL FREEDOM."

    const val APPLICATION_ID = "com.matrixbladerunner.apex.supersoftware"
    const val NAMESPACE = "com.matrixbladerunner.apex"
    const val LEGACY_COEXIST_APP_ID = "com.aistudio.otgmaster.fxibsh"
    const val LEGACY_APP_NAME = "BladeRunner OTG"

    const val VERSION_CODE = 100
    const val VERSION_NAME = "1.0.0-alpha.1"
    const val RELEASE_IDENTITY = "Alpha 1 (A1)"
    const val LICENSE_NAME = "Apache License 2.0"

    const val DISTRIBUTION_ARTIFACT_NAME =
        "Matrix-BladeRunner-Apex-File-Manager-OTG-Super-Software-v1.0.0-alpha.1.apk"

    /** Android Play Store launcher title limit guard (30 chars max). */
    const val MAX_LAUNCHER_LABEL_CHARS = 30

    /** Immutable offline privacy contract enforced by verify_invariants.py. */
    val privacyGuarantees: List<String> = listOf(
        "Zero INTERNET or ACCESS_NETWORK_STATE permissions",
        "Zero ads, analytics, telemetry, or tracking SDKs",
        "Zero mandatory account, login, or cloud sync",
        "Zero root/su execution or unverified native blobs",
        "Independent sandbox coexisting with BladeRunner OTG"
    )

    val releaseRoadmap: List<ApexReleaseMilestone> = listOf(
        ApexReleaseMilestone("Alpha 1", "A1", "1.0.0-alpha.1", 100, MilestoneState.CURRENT, "Independent Apex identity, new icon & architecture, 12 integrated suites, customizable dashboard & Feature Control Center"),
        ApexReleaseMilestone("Alpha 2", "A2", "1.0.0-alpha.2", 110, MilestoneState.PLANNED, "Deeper suite polish, batch workflow automation & expanded archive benchmarks"),
        ApexReleaseMilestone("Alpha 3", "A3", "1.0.0-alpha.3", 120, MilestoneState.PLANNED, "Extended hardware USB mass-storage testing & tablet/foldable ergonomics"),
        ApexReleaseMilestone("Beta 1", "B1", "1.0.0-beta.1", 130, MilestoneState.PLANNED, "Feature freeze, accessibility TalkBack sweep & localization string extraction"),
        ApexReleaseMilestone("Beta 2", "B2", "1.0.0-beta.2", 140, MilestoneState.PLANNED, "Performance profiling, memory audits & large-directory indexing tuning"),
        ApexReleaseMilestone("Beta 3", "B3", "1.0.0-beta.3", 150, MilestoneState.PLANNED, "Release candidate hardening, SHA-256 verification & security review"),
        ApexReleaseMilestone("Gamma 1", "G1", "1.0.0-gamma.1", 160, MilestoneState.PLANNED, "Final compatibility matrix across Android 8 through latest platform releases"),
        ApexReleaseMilestone("Gamma 2", "G2", "1.0.0-gamma.2", 170, MilestoneState.PLANNED, "Regression sign-off for side-by-side coexistence upgrades"),
        ApexReleaseMilestone("Gamma 3", "G3", "1.0.0-gamma.3", 180, MilestoneState.PLANNED, "Pre-stable documentation & open-source release packaging"),
        ApexReleaseMilestone("Stable 1.0.0", "S1", "1.0.0", 200, MilestoneState.PLANNED, "Production Stable 1.0.0 release by Matrix BladeRunner 54")
    )

    val isCoexistenceIndependent: Boolean
        get() = APPLICATION_ID != LEGACY_COEXIST_APP_ID
}

enum class MilestoneState(val label: String) {
    CURRENT("CURRENT"),
    PLANNED("PLANNED")
}

data class ApexReleaseMilestone(
    val stageName: String,
    val shortCode: String,
    val versionName: String,
    val versionCode: Int,
    val state: MilestoneState,
    val summary: String
)
