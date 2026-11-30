# RetourCargo — Google Play Release Checklist

Complete these steps before promoting a release build to Google Play Production:

## 1. Release Keystore & Play App Signing
- Generate your dedicated upload keystore locally (never commit `.jks` or `.keystore` files to Git):
  ```bash
  keytool -genkeypair -v -keystore my-upload-key.jks -keyalg RSA -keysize 2048 -validity 10000 -alias upload
  ```
- Export the **SHA-1** and **SHA-256** fingerprints of **both**:
  1. Your local upload key (`keytool -list -v -keystore my-upload-key.jks -alias upload`), and
  2. Google Play App Signing's app signing key (from **Play Console -> Setup -> App signing** after uploading your first internal `.aab`).
- Add those SHA-1 and SHA-256 certificates in **Firebase Console -> Project Settings -> Your Android App (`com.aistudio.retourcargo.mrk74q`)**, then download an updated `app/google-services.json` if OAuth client entries change.

## 2. Firebase Project & Backend Deployment
- Ensure project `gen-lang-client-0333690685` is on the **Blaze (Pay-as-you-go)** plan to deploy Cloud Functions v2.
- Deploy Firestore security rules, composite indexes, and Cloud Functions:
  ```bash
  cd functions && npm install && npm run build && cd ..
  firebase deploy --only firestore:rules,firestore:indexes,functions
  ```
- Enable **Firebase App Check** using the **Play Integrity** provider in Firebase Console once your SHA-256 release fingerprint is registered.
- Assign admin moderation claims (`admin: true`) strictly via secure Firebase Admin SDK scripts to trusted moderator UIDs.

## 3. Production AdMob Configuration (Replace Google Test IDs)
Currently, `app/build.gradle.kts` falls back to Google official test IDs (`ca-app-pub-3940256099942544~3347511713` and `ca-app-pub-3940256099942544/6300978111`) so development builds never violate AdMob invalid-traffic policies.
Before releasing to Play Store:
1. Create your Android app and Banner Ad Unit in **Google AdMob**.
2. Configure `ADMOB_APP_ID` and `ADMOB_BANNER_UNIT_ID` in AI Studio **Secrets** (or local `.env`, never committed to Git) and GitHub Actions Secrets for release builds.
3. Verify `BuildConfig.ADMOB_USING_TEST_IDS` evaluates to `false` in the release build.

## 4. Google Play Console Declarations
- **Privacy Policy URL:** Host `docs/PRIVACY_POLICY_TEMPLATE.md` (with your real entity & email) at a public HTTPS URL and enter it in **App content -> Privacy policy**.
- **Ads Declaration:** Declare **Yes, my app contains ads** (Google AdMob).
- **Data Safety Form:**
  - Account info: Name, Email address, User ID (Google Sign-In / Firebase Auth — required for account functionality, encrypted in transit, user-deletable in-app).
  - Contact / Marketplace info: Phone number & freight listings (user-provided, shared with marketplace users when publishing listings).
  - Device or other IDs: FCM push token (app functionality) + Advertising ID (if AdMob/UMP consent granted).
- **Account Deletion URL:** Declare the in-app **Delete Account** path (`Profile -> Delete Account`) and support email URL in Play Console's Data Safety section.
- **Target API & Permissions:** `compileSdk = 36`, `targetSdk = 36`, `minSdk = 24`; only `INTERNET`, `ACCESS_NETWORK_STATE`, and runtime-requested `POST_NOTIFICATIONS` (Android 13+) are declared.

## 5. Final Verification Before Upload
1. Run `gradle :app:testDebugUnitTest --tests "com.example.RetourCargoDomainTest"`.
2. Run `node --test firestore.test.js` against Firestore emulator (`127.0.0.1:8085`).
3. Build signed release App Bundle: `gradle bundleRelease`.
4. Upload `app/build/outputs/bundle/release/app-release.aab` to Play Console **Internal Testing** and test Google Sign-In, Firestore CRUD, notifications, and AdMob consent on a physical device.
