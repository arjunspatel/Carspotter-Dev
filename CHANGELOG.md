# Changelog

All notable changes, cleanups, and removals made to **CarSpotter** are documented here.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased] — Free Portfolio Release

### Added
- Static companion website under `/website` (`index.html`, `privacy.html`, `terms.html`, `styles.css`) and root `netlify.toml` with security headers (`X-Content-Type-Options`, `X-Frame-Options`, `Referrer-Policy`, `Permissions-Policy`).
- In-app **Privacy** and **Terms** links in the Community profile card backed by `AppLinks.kt`.
- Client-side scan rate limiting: 6-second capture cooldown plus exponential backoff (5s–60s) on AI/network failures.
- GitHub Actions CI workflow (`.github/workflows/ci.yml`) running on every push and pull request for secret hygiene, Firestore rule checks, companion site verification, free-only billing checks, debug Kotlin compilation, and unit tests.
- Dependabot config (`.github/dependabot.yml`), PR template (`.github/pull_request_template.md`), bug/feature issue templates, `MIT LICENSE`, `SECURITY.md`, `CONTRIBUTING.md`, and `README.md`.

### Changed
- Updated `firestore.rules`, `firebase-blueprint.json`, `firestore.test.js`, and wallet tests so `users/{userId}` only allows `tier == 'FREE'` and disallows `lastPurchaseToken` writes.
- Updated `CarSpotterViewModel`, `PassShopSheet`, `MainActivity`, `CameraCaptureScreen`, and `CommunityScreen` to operate purely on daily free scans (5/day) and earned Spot Coins.
- Updated companion website copy to reflect the free, ad-free app with no paid tiers or subscriptions.

### Removed
- Removed `BillingManager.kt` and all Google Play Billing code paths (`startIapPurchase`, `retryBillingConnection`, `restorePurchases`, `applyInAppPurchaseGrant`).
- Removed `billing-ktx` from `app/build.gradle.kts` and `gradle/libs.versions.toml`, `com.android.vending.BILLING` from `AndroidManifest.xml`, and the Billing keep rule from `app/proguard-rules.pro`.
- Removed `MembershipTier.PREMIUM` ("Apex Pro"), `IapOffer`, `apexProOffer`, `coinPackOffers`, `lastPurchaseToken`, and paid purchase UI cards.

## [Hardening Pass] — Privacy, Account Deletion & R8

### Added
- **Approximate Public Location** toggle (ON by default) rounding `public_sightings` coordinates to 2 decimal places (~1.1 km neighborhood precision).
- In-app **Delete Account & Data** flow removing Firestore garage, wallet, public profile, public sightings, friend edges, local photos, and the Firebase Auth account.
- Split Firebase App Check providers by build type: `src/debug` (`DebugAppCheckProviderFactory`) and `src/release` (`RecaptchaAppCheckProviderFactory`).
- ProGuard/R8 rules and release minification (`isMinifyEnabled = true`).

### Changed
- Guarded `Log.d` calls and auth PII diagnostics behind `BuildConfig.DEBUG` across `FirestoreErrorHandler`, `AuthService`, `FirestoreCollectionService`, `CarRecognitionEngine`, and `CameraCaptureScreen`; removed release `Log.d` from release App Check installer.
- Configured `FileProvider` (`res/xml/file_paths.xml`) for safe photo sharing and updated legacy share link from `twitter.com` to `x.com/intent/tweet`.
- Updated `backup_rules.xml` and `data_extraction_rules.xml` to exclude sensitive preferences and local app files.
- Updated UI labels and AI descriptions to clarify specs are AI-estimated and adjusted coin pill contrast (`WarmGoldDark`).

### Fixed
- Enforced daily snap limit atomically inside the `consumeSnapAndAwardCoins()` Firestore transaction.
- Fixed the capture/save race in `CarSpotterViewModel.runVehicleAnalysis()` so rewards wait for transaction and garage save outcomes, with clear warnings when GPS or sync fails.
- Retried `public_sightings` cleanup on delete instead of silently swallowing errors.
- Wrapped friend request replacement in a Firestore transaction.
- Cleaned up local `carspot_*.jpg` files when deleting a car, dismissing a failed snap, or rejecting a capture.
- Aligned AI vehicle year clamping (`1885..2100`) with Firestore rules and replaced `collectAsState()` with `collectAsStateWithLifecycle()`.
- Replaced stale hardcoded GPS fallback coordinates with `0.0, 0.0` until real GPS resolves.

### Removed
- Commented out unused `retrofit`, `converter-moshi`, `moshi-kotlin`, `logging-interceptor`, and `moshi-kotlin-codegen` dependencies.
- Moved `firebase-appcheck-debug` from `implementation` to `debugImplementation`.
- Deleted 14 unused duplicate drawable assets from `app/src/main/res/drawable/`.
- Removed stale KSP-generated Room implementation files from release build output.
- Expanded `.gitignore` to ignore `debug.keystore.base64`, `*.jks`, `*.keystore`, and `app/google-services.json`.

## [Core App] — AI Camera, Cloud Garage & Social Radar

### Added
- CameraX capture screen with live viewfinder and computer vision surface pre-check before Gemini AI analysis via Firebase AI Logic.
- Google Sign-In via Android Credential Manager and Firebase Authentication.
- Cloud Firestore garage sync, public Radar sightings map (Esri ArcGIS tiles with OpenStreetMap fallback), friends feed/requests, and global leaderboard.
- Daily snap quota and free Spot Coins reward economy with Firestore-backed booster redemption.
- Unit, Robolectric, and Firebase Emulator security rule test suites.
