# RetourCargo — Firebase & Cloud Integration Architecture

> **Status in current release:** Local-first prototype backed by Jetpack DataStore and clearly labeled demonstration listings. No cloud services are currently connected, and no real push notifications or server-side authentication are active.

## Repository Mapping for Production Migration

| Interface (`com.example.data.repository`) | Future Firebase / Cloud Service | Notes |
|---|---|---|
| `AuthRepository` | Firebase Authentication | Phone OTP (+212) and Email/Password; replace `PasswordHasher` local prototype auth |
| `FreightRepository` | Cloud Firestore + Custom Cities | Collections: `truck_listings`, `cargo_requests`, `cities` |
| `FavoritesRepository` | Cloud Firestore subcollection | `users/{uid}/favorites/{listingId}` |
| `NotificationRepository` | Firebase Cloud Messaging (FCM) + Cloud Functions | Topic subscriptions per Moroccan route corridor & match triggers |
| `TrustAndModerationRepository` | Cloud Firestore | Collections: `reviews`, `reports`, `users/{uid}/blocked` |
| `AdminModerationRepository` | Firebase Admin SDK / Cloud Functions | Custom claim `admin == true` for reviewing reports & suspending accounts |
| Media (future phase) | Firebase Storage | Paths: `cargo_photos/{listingId}/`, `truck_docs/{uid}/` |

## Security Rules
See `docs/firestore.rules.template` for zero-trust Firestore rules enforcing:
- Owner-only edit and delete on `truck_listings` and `cargo_requests`.
- Admin-only read/write access on `reports` and user `status` (`ACTIVE` / `SUSPENDED`).
- Private user profile isolation under `users/{uid}`.
