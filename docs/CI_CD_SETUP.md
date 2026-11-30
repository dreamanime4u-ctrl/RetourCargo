# RetourCargo — GitHub Actions CI/CD Guide

Workflow file: `.github/workflows/blank.yml`

## What Runs Automatically
On every push to `main` / `master`, pull request, or manual `workflow_dispatch`:

1. **Unit Tests (`test_and_debug_apk` job):**
   - Runs `gradle :app:testDebugUnitTest --no-daemon --stacktrace` to verify domain validation, sanitization, smart matching, and city lookup tests.
2. **Debug APK Build & Artifact Upload:**
   - Prepares `debug.keystore` (decoding `debug.keystore.base64` if present).
   - Builds `gradle assembleDebug --no-daemon --stacktrace`.
   - Packages `dist-apk/RetourCargo-debug.apk` and uploads it as the **`RetourCargo-APK`** Actions artifact (30-day retention).
3. **Direct GitHub Release Download (`latest-apk`):**
   - On non-PR runs (`main` / `master` / manual dispatch), creates or updates the `latest-apk` GitHub Release with `RetourCargo-debug.apk` attached for direct phone download.
4. **Secret-Gated Signed Release AAB (`release_aab` job):**
   - Runs after `test_and_debug_apk` on push / manual runs.
   - Checks whether `KEYSTORE_BASE64`, `STORE_PASSWORD`, and `KEY_PASSWORD` are configured in **GitHub Repository -> Settings -> Secrets and variables -> Actions**.
   - When configured (with keystore alias `upload`, matching `app/build.gradle.kts` `signingConfigs.release`), it decodes the keystore to a temporary file, sets `KEYSTORE_PATH`, optionally injects `ADMOB_APP_ID` / `ADMOB_BANNER_UNIT_ID`, builds `gradle bundleRelease --no-daemon --stacktrace`, and uploads **`RetourCargo-Release-AAB`** (`app-release.aab`) as a workflow artifact.
   - When release secrets are **not** configured yet, this step safely skips with a notice instead of failing CI.

## Required GitHub Secrets for Signed `.aab` Releases
| Secret Name | Required? | Description |
|---|---|---|
| `KEYSTORE_BASE64` | For `.aab` release | Base64-encoded upload keystore (`base64 -w 0 my-upload-key.jks`), key alias must be `upload` |
| `STORE_PASSWORD` | For `.aab` release | Upload keystore store password |
| `KEY_PASSWORD` | For `.aab` release | Upload key password |
| `ADMOB_APP_ID` | Optional (Recommended for Play) | Production AdMob Android App ID (`ca-app-pub-...~...`) |
| `ADMOB_BANNER_UNIT_ID` | Optional (Recommended for Play) | Production AdMob Banner Unit ID (`ca-app-pub-.../...`) |
