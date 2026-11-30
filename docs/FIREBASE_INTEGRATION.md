# RetourCargo — Firebase & Cloud Integration Architecture

> **Current status:** Live Firebase integration active using **Google Sign-In via Jetpack Credential Manager**, **Firebase Authentication**, **Cloud Firestore** (named database `ai-studio-android-retourca-e89caf92-426b-4d2b-b10a-bcda2e9da613` in GCP project `gen-lang-client-0333690685`), **Firebase Cloud Messaging (FCM)**, and Cloud Functions v2 backend source in `functions/src/index.ts`.

## Active Repository & Service Mapping

| Layer / Interface (`com.example.*`) | Production Service | Implementation Details |
|---|---|---|
| `auth/GoogleAuthManager.kt` | Firebase Auth + Jetpack Credential Manager | `GetSignInWithGoogleOption` / `GetGoogleIdOption`, clean sign-out + credential state clearing, Firebase Auth user deletion with re-auth |
| `data/repository/FirestoreMarketplaceRepository` | Cloud Firestore (`Firebase.firestore(NAMED_DATABASE_ID)`) | Real-time listeners, paginated queries (`limit(15)` + `startAfter`), transactional favorite & review updates, sanitized writes (`InputSanitizer`) |
| `users/{uid}` | Cloud Firestore User Profile | Stores verified Google identity, role, phone, city, account status (`ACTIVE` / `SUSPENDED`), average rating, and FCM token |
| `truck_listings` & `cargo_requests` | Cloud Firestore Marketplace Collections | Owner-scoped create/update/delete, status lifecycle, terminal state locking (`COMPLETED` / `CANCELLED`) |
| `favorites` & `reviews` & `reports` | Cloud Firestore Trust & Moderation | Transactional rating recalculation, per-user blocked accounts, non-destructive user reports |
| `notifications/RetourCargoMessagingService.kt` | Firebase Cloud Messaging (FCM) | Android 13+ `POST_NOTIFICATIONS` permission flow, notification channel `retourcargo_matches`, `users/{uid}/notifications` persistence |
| `functions/src/index.ts` | Cloud Functions v2 (Node 20 / TypeScript) | Route match triggers (`onTruckListingCreatedNotifyMatches`, `onCargoRequestCreatedNotifyMatches`), report escalation (`onReportCreatedEscalate`), permanent account deletion (`deleteUserAccountCascade`), admin status updates (`adminSetAccountStatus`) |
| `ads/AdMobComponents.kt` | Google Mobile Ads SDK + UMP Consent | Uses Google official test App ID & Banner Unit ID by default; override via `.env` or AI Studio Secrets for production |

## Security Rules, Indexes & Automated Rules Verification
- **Firestore Rules:** `firestore.rules` enforces authenticated reads, server-validated ownership writes, terminal-state protection, immutable audit fields, private user notifications/blocked lists, and admin-only moderation claims (`request.auth.token.admin == true`).
- **Firestore Composite Indexes:** Defined in `firestore.indexes.json` and referenced in `firebase.json`.
- **Emulator Tests:** `firestore.test.js` runs against the local Firestore Emulator (`127.0.0.1:8085`) via `node --test firestore.test.js`.
- **Demo Data Separation:** Sample listings (`SampleListingsData`) remain clearly labeled as optional preview items (`showDemoListings` toggle) and are never mixed into user-owned `myTruckListings` / `myCargoRequests` or cloud moderation collections.
