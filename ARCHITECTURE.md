# Architecture — Matrix BladeRunner Apex

## Identity & Coexistence
- **Application ID:** `com.matrixbladerunner.apex.supersoftware`
- **Namespace:** `com.matrixbladerunner.apex`
- **Legacy Coexist App ID:** `com.aistudio.otgmaster.fxibsh` (`BladeRunner OTG`)

Because Android isolates app sandboxes, DataStore preferences, `FileProvider` authorities (`${applicationId}.fileprovider`), and `ContentProvider` authorities (`${applicationId}.otgstream`) by `applicationId`, Matrix BladeRunner Apex runs independently alongside BladeRunner OTG with zero data or install collisions.

## Layered Modular Structure
- **`com.matrixbladerunner.apex.*` (New-Generation Apex Layer)**
  - `core/common/ApexIdentity.kt`: Canonical branding, versioning, privacy contract, and release roadmap definitions.
  - `core/designsystem/ApexBrandMark.kt`: Reusable Jetpack Compose `Canvas` brand emblem (`ApexBrandLogo`) and `ApexBrandPalette` tokens.
  - `domain/models/ApexDashboardModels.kt`: Domain models for customizable command dashboard sections (`ApexDashboardSectionId`, `ApexDashboardConfig`).
  - `data/preferences/ApexPreferencesCodec.kt`: Pure-Kotlin serialization codecs for DataStore persistence.
  - `feature/welcome/ApexWelcomeScreen.kt`: First-run offline cyber-noir welcome experience (zero login/network).
  - `feature/settings/ApexAboutSection.kt`: Dedicated About & Release Identity card and expandable roadmap.
- **`com.example.*` (Proven Core Engines — Preserved)**
  - Storage & USB OTG engines, SAF & MediaStore indexing, Foreground Transfer Service, Media3 playback service, Disk Studio compatibility analyzer, PDF Studio, PaperKite Reader, Image Studio, Office Suite, Document Scanner, Archive Manager, Security & Utility Lab, and `FileManagerViewModel` / `SuperAppSuiteViewModel`.

## Honest Platform Boundaries
- Zero root (`su`) execution and zero bundled native C/C++/NDK drivers.
- Unprivileged Android cannot format internal partitions or natively format/write NTFS, ext4, APFS, or HFS+ volumes inside userspace; Disk Studio reports these limits transparently via OS compatibility advisories.
- Document Scanner uses real on-device Android camera/image capture without bundled cloud or heavy offline ML OCR models.
