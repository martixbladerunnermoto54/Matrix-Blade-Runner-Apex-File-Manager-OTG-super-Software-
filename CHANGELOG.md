# Changelog

## [1.0.0-alpha.1] — Alpha 1 (A1) (`versionCode = 100`)
### Added
- Independent product identity: **Matrix BladeRunner Apex File Manager OTG Super Software** by **Matrix BladeRunner 54**.
- Independent `applicationId = "com.matrixbladerunner.apex.supersoftware"` and `namespace = "com.matrixbladerunner.apex"` so it installs side-by-side without overwriting `BladeRunner OTG` (`com.aistudio.otgmaster.fxibsh`).
- New adaptive launcher icon (`ic_apex_launcher_logo.jpg`), `#080E1A` seamless adaptive background, Android 13+ monochrome vector icon (`ic_launcher_monochrome.xml`), mipmap PNGs (`mdpi`–`xxxhdpi`, standard and circular round), and redesigned Android TV banner (`tv_banner.xml`).
- New modular `com.matrixbladerunner.apex.*` layer:
  - `core/common/ApexIdentity.kt` — immutable product metadata, coexistence references, privacy contract, and full `A1 → Stable 1.0.0` roadmap.
  - `core/designsystem/ApexBrandMark.kt` — reusable Jetpack Compose `Canvas` brand emblem and palette tokens.
  - `domain/models/ApexDashboardModels.kt` — customizable dashboard section models and toggle state.
  - `data/preferences/ApexPreferencesCodec.kt` — pure-Kotlin codecs for first-run welcome state and dashboard visibility.
  - `feature/welcome/ApexWelcomeScreen.kt` — offline-first, login-free cyber-noir welcome screen (replayable from Settings → About).
  - `feature/settings/ApexAboutSection.kt` — dedicated About & Release Identity card with interactive roadmap viewer.
- Redesigned **Apex Command Dashboard** hero header with persistent section visibility customization.
- Updated `scripts/verify_invariants.py`, CI workflow artifact staging (`Matrix-BladeRunner-Apex-File-Manager-OTG-Super-Software-v1.0.0-alpha.1.apk`), and full documentation suite.
- Added `ApexIdentityAndDashboardTest.kt` unit tests covering identity invariants, coexistence independence, roadmap monotonicity, and dashboard codec round-trips.

### Changed
- Rebranded top app bar wordmark to `MATRIX // APEX`, diagnostic report headers/filenames, and Settings release metadata.
- Updated `metadata.json` name/description while preserving required platform capabilities.

### Preserved
- All 12 integrated suites, 13 navigation modules, offline-first zero-INTERNET security posture, DataStore persistence, signing configurations, and all prior audit fixes.
