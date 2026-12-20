# Build & Verification Instructions

## Requirements
- **JDK:** Temurin 21
- **Android SDK:** Compile SDK `36.1`, Target SDK `36`, Min SDK `24` (Android 7.0+ covering Android 8–16+)
- **Gradle / AGP:** Managed via repository Gradle wrapper and Version Catalog (`gradle/libs.versions.toml`)
- **Python 3:** Standard library only (for static invariant verification)

## Commands
```bash
# 1. Verify offline privacy, security & identity invariants
python3 scripts/verify_invariants.py

# 2. Run pure-JVM unit tests (offline-friendly)
./gradlew :app:testDebugUnitTest -PskipRobolectric=true --console=plain

# 3. Build Debug APK (outputs to app/build/outputs/apk/debug/app-debug.apk)
./gradlew :app:assembleDebug --console=plain
```

## Distribution Artifact Naming
The GitHub Actions workflow (`.github/workflows/ci-and-apk.yml`) leaves Gradle's default build output path untouched and stages the distribution copy as:
`Matrix-BladeRunner-Apex-File-Manager-OTG-Super-Software-v1.0.0-alpha.1.apk`
alongside `SHA256SUMS.txt`.

## Side-by-Side Installation Note
Matrix BladeRunner Apex uses `applicationId = "com.matrixbladerunner.apex.supersoftware"`, so installing it on a physical Android device does not replace or alter `BladeRunner OTG` (`com.aistudio.otgmaster.fxibsh`). Always verify physical USB OTG hardware and coexistence installs on real target devices.
