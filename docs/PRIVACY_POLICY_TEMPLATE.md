# Privacy Policy Template — RetourCargo

> **Action required before Play Store submission:** Replace bracketed placeholders (`[Company / Developer Legal Name]`, `[support@yourdomain.com]`, `[City, Morocco]`), publish this document at a public HTTPS URL, and link that URL in both Google Play Console (**App content -> Privacy policy**) and your app listing.

**Effective Date:** [YYYY-MM-DD]  
**App Name:** RetourCargo  
**Package ID:** `com.aistudio.retourcargo.mrk74q`  
**Developer / Controller:** [Company / Developer Legal Name], [Address / City, Morocco]  
**Contact Email:** [support@yourdomain.com]

---

## 1. Information We Collect

RetourCargo connects truck drivers, transport companies, and cargo owners across Moroccan cities. We collect only the data necessary to operate the marketplace safely:

1. **Account & Authentication Data (via Google Sign-In & Firebase Authentication):**
   - Unique user identifier (`uid`), display name, and email address provided when you sign in with Google.
2. **Marketplace Profile & Listing Data (User-Provided):**
   - Contact phone number, operating city, account role (driver, cargo owner, transport company), truck capacity/type, origin/destination cities, trip date, cargo description, optional suggested price, and reviews/reports you submit.
   - Phone numbers and contact details published on active listings are visible to other signed-in RetourCargo users so they can contact you directly regarding freight transport.
3. **Push Notification Tokens (Optional, Permission-Gated):**
   - Firebase Cloud Messaging (FCM) device registration token, collected only to deliver route-match and marketplace status notifications. On Android 13+, system notifications require your explicit `POST_NOTIFICATIONS` permission.
4. **Advertising & Consent Data (Google AdMob & UMP SDK):**
   - Depending on your region and consent choices collected through Google's User Messaging Platform (UMP), Google Mobile Ads may process device/advertising identifiers, coarse diagnostics, and ad interaction signals.

We **do not** request broad storage/media permissions (`READ_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES`) or background location access.

---

## 2. How We Use Information

- Authenticate your account securely and prevent impersonation or spam.
- Publish and synchronize your truck offers and cargo requests in real time across Moroccan city corridors.
- Notify you of matching return-cargo routes or listing updates.
- Enable ratings, user blocking, and abuse reporting to maintain marketplace trust.
- Serve banner advertisements responsibly with user consent management.

---

## 3. Data Sharing & Service Providers

We do not sell your personal information. Data is processed using the following infrastructure providers solely to run RetourCargo:
- **Google Firebase (Authentication, Cloud Firestore, Cloud Messaging, Cloud Functions)** for authentication, cloud storage, and notifications.
- **Google AdMob / User Messaging Platform** for consent collection and banner advertisements.

---

## 4. Data Retention & Permanent Account Deletion

You can permanently delete your RetourCargo account directly inside the app:
1. Open the **Profile** tab (`حسابي` / `Mon compte`).
2. Tap **Delete Account** (`حذف الحساب نهائياً` / `Supprimer mon compte`) and confirm.

Deleting your account removes your `users/{uid}` profile document, associated listings, favorites, notification records, and Firebase Authentication account (or cascades via backend Cloud Functions). If you cannot access the app, email `[support@yourdomain.com]` from your registered Google email to request deletion.

---

## 5. Security & Transport Protection

- All network communication enforces HTTPS (`network_security_config.xml`, `usesCleartextTraffic="false"`).
- Cloud Firestore enforces authenticated access and zero-trust security rules (`firestore.rules`).
- Sensitive preferences and tokens are excluded from Android cloud/device backups (`allowBackup="false"`, hardened `backup_rules.xml` and `data_extraction_rules.xml`).

---

## 6. Children's Privacy

RetourCargo is intended for adult logistics professionals and commercial freight users (18+) and is not directed to children under 13.

---

## 7. Contact Us

For privacy questions, data access requests, or moderation appeals, contact: **[support@yourdomain.com]**.
