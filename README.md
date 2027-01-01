# CarSpotter

A free, security-hardened Android portfolio app for spotting real-world cars with Gemini AI, tracking your cloud garage in Firebase, and browsing approximate community sightings on a Radar map.

> **Companion Website:** [https://your-site.netlify.app](https://your-site.netlify.app) (Privacy Policy & Terms hosted from `/website`)
> **Downloads:** [GitHub Releases APK](https://github.com/your-username/carspotter/releases)

## Highlights

- **AI Camera Identification:** Capture a vehicle with CameraX and send a compressed JPEG through **Firebase AI Logic (Gemini)** to detect make, model, trim, rarity tier, estimated performance specs, and trivia.
- **100% Free Economy:** No ads, no subscriptions, and no billing SDK. Every account gets **5 free daily scans** (enforced atomically inside a Firestore transaction), earns free **Spot Coins** from spotting cars, and spends earned coins on extra daily snaps.
- **Cloud Garage & Social Radar:** Garage metadata, friends, leaderboards, and public sightings sync via **Cloud Firestore**. The Radar map uses **Esri ArcGIS** tiles with an **OpenStreetMap** fallback.
- **Safe Photo Sharing:** Share spotted car cards via Android `FileProvider` without broad storage permissions.
- **Privacy & Account Deletion:** Includes an **Approximate Public Location** toggle (ON by default, rounding Radar pins to ~1.1 km) and an in-app **Delete Account** flow inside **Community &rarr; Profile**.

## Honest Notes & Limitations

- **AI-Estimated Specs:** Horsepower, 0–60 mph, top speed, rarity scores, and MSRP are estimated by Gemini AI and may differ from official manufacturer specs.
- **Local-Only Photos:** Full vehicle JPEGs stay in private on-device app storage (`filesDir`) rather than cloud object storage. Deleting a car, rejecting a snap, or deleting your account removes those local files.
- **External Map Tiles:** Radar loads basemap tiles from Esri ArcGIS with OpenStreetMap fallback.
- **Free-Only Build:** All Google Play Billing code, dependencies, permissions, and paid tier models have been removed from both the app and companion website.

## Architecture Overview

```text
app/src/
  debug/java/com/example/util/AppCheckProviderInstaller.kt   # Debug App Check provider
  release/java/com/example/util/AppCheckProviderInstaller.kt # reCAPTCHA Enterprise provider
  main/java/com/example/
    ai/          # CarRecognitionEngine (Firebase AI Logic + CV pre-check)
    auth/        # AuthService (Credential Manager Google Sign-In)
    data/        # FirestoreCollectionService & guarded FirestoreErrorHandler
    model/       # CarSpot, UserWallet, SpotEconomyConfig, social models
    ui/
      components/ # PassShopSheet (Free Edition), TrophyRevealDialog, CarDetailSheet
      screens/    # CameraCapture, Collection, MapSpot, Friends, Community
      theme/      # Material 3 light editorial palette & typography
    util/        # AppCheckUtil, AppLinks, LocationHelper, SocialShareUtil
website/         # Zero-build static companion site + Privacy Policy & Terms (Netlify)
firestore.rules  # Strict zero-trust Firestore security rules
```

## Security & Anti-Abuse Highlights

- **Firebase App Check Split:** Debug builds use the debug provider; release builds use reCAPTCHA Enterprise attestation.
- **Anti-Spam Rate Limiting:** Client-side 6-second capture cooldown plus exponential backoff (5s–60s) on AI/network failures, paired with server-side transactional daily snap quotas in Firestore.
- **Zero-Trust Firestore Rules:** Deny-all catch-all, strict ownership checks, field/type/size validation, no unauthenticated access, and zero permissive wildcards.
- **No Secrets Committed:** `.gitignore` ignores `.env`, `app/google-services.json`, `debug.keystore.base64`, `*.jks`, and `*.keystore`. Release logs guard `Log.d` and auth PII behind `BuildConfig.DEBUG`.
- **CI & Dependency Hygiene:** GitHub Actions runs secret/config checks, Firestore rule checks, debug Kotlin compilation (when `GOOGLE_SERVICES_JSON` secret is configured), and unit tests. Dependabot monitors Gradle and GitHub Actions weekly.

See [SECURITY.md](SECURITY.md) for the full manual console checklist (App Check enforcement, API key package/SHA restrictions, Secret Scanning/Push Protection, and billing budget alerts).

## Getting Started (For Contributors)

1. **Create your own Firebase project** and enable:
   - **Authentication** (Google Sign-In provider)
   - **Cloud Firestore** (deploy `firestore.rules`)
   - **Firebase AI Logic** (Gemini API)
   - **Firebase App Check** (Debug provider for dev; reCAPTCHA Enterprise for release)
2. **Add local Firebase config** (never commit it):
   - Download your `google-services.json` into `app/google-services.json`.
   - Copy `.env.example` to `.env` if you customize any optional values.
   - Update `app/src/main/java/com/example/util/AppLinks.kt` with your own companion site URL.
3. **Run checks locally:**
   ```bash
   ./gradlew :app:compileDebugKotlin --no-daemon
   ./gradlew :app:testDebugUnitTest --tests "com.example.ExampleUnitTest" --tests "com.example.ai.CarRecognitionEngineTest" --no-daemon
   firebase emulators:exec --only firestore,auth "./gradlew :app:testDebugUnitTest --no-daemon"
   ```
4. **Companion Website (Netlify):**
   - Connect this repository to Netlify — `netlify.toml` automatically sets `base = "website"` and `publish = "."` with no build command and adds security headers.
   - Replace `[your-support-email]` in `website/privacy.html` and `website/terms.html` before publishing.

## Changelog & License

See [CHANGELOG.md](CHANGELOG.md) for the full history of additions, fixes, cleanups, and removals.

Released under the [MIT License](LICENSE).
