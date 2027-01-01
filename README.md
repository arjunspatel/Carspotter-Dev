# Auto Spotter

An independent, free-only Android portfolio app for spotting real-world vehicles with Gemini AI, organizing your cloud garage in Firebase, and exploring approximate community sightings on a Radar map.

> **Companion Website:** `https://your-site.netlify.app` *(placeholder — hosted from `/website`; update after deploying to Netlify)*  
> **Downloads:** `https://github.com/your-username/auto-spotter/releases` *(placeholder — update with your GitHub repository slug)*

## Highlights

- **AI Camera Identification:** Capture a car with CameraX, run a local visual pre-check, and send a compressed JPEG through **Firebase AI Logic (Gemini)** to estimate make, model, trim, rarity tier, performance specs, and trivia.
- **100% Free Economy:** No ads, no subscriptions, and no Google Play Billing SDK. Every account receives **5 free daily scans** (enforced inside a Firestore transaction), earns free **Spot Coins** per spotted vehicle, and can redeem earned coins for extra daily snaps.
- **Cloud Garage & Social Radar:** Garage entries, friend connections, leaderboards, and public sightings sync via **Cloud Firestore**. The Radar map renders **Esri ArcGIS** basemap tiles with an **OpenStreetMap** fallback.
- **Safe Photo Sharing:** Share spotted car cards through Android `FileProvider` without requesting broad external storage permissions.
- **Privacy Controls & Full Deletion:** Includes an **Approximate Public Location** toggle (ON by default, rounding newly published Radar pins to ~1.1 km), in-app **Privacy** and **Terms** links (`AppLinks.kt`), and a **Delete Account** action inside **Community &rarr; Profile**.

## Honest Notes & Limitations

- **AI-Estimated Specs:** Horsepower, 0–60 mph, top speed, rarity scores, and MSRP are estimated by Gemini AI and may differ from official factory figures.
- **Local-Only Vehicle Photos:** Full vehicle JPEGs stay in private app-internal storage (`filesDir`) rather than cloud object storage. Deleting a car, rejecting a capture, or deleting your account deletes those local files.
- **External Map Tiles:** Radar loads map tiles from Esri ArcGIS with OpenStreetMap fallback (`AutoSpotter/1.0 (Android)`).
- **Portfolio Release Status:** All code is free-only with no paid tiers. Notice `applicationId` remains `com.aistudio.carspotter.qzvkm` so existing Firebase OAuth/SHA fingerprints and project bindings stay intact.
- **No Open-Source License Granted:** This repository is shared for portfolio review and personal learning only; no MIT or other open-source redistribution license has been granted.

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
      theme/      # Material 3 light editorial palette & bundled Outfit / Plus Jakarta Sans
    util/        # AppCheckUtil, AppLinks, LocationHelper, SocialShareUtil
website/         # Zero-build static companion site + Privacy Policy & Terms (Netlify)
firestore.rules  # Strict zero-trust Firestore security rules
```

## Security & Cost Protection Summary

- **Firebase App Check Split:** Debug builds install `DebugAppCheckProviderFactory`; release builds look up a `recaptcha_site_key` string resource for `RecaptchaAppCheckProviderFactory`. **Console enforcement is not automatic** — you must add `recaptcha_site_key` and enforce App Check in Firebase Console for Firestore, Auth, and AI Logic.
- **Client Cooldowns + Quota Realism:** Client-side 6-second capture cooldown and 5s–60s exponential backoff prevent double-taps and casual UI spam, **not** determined bots. Because the free portfolio edition avoids paid Cloud Functions, `users/{uid}` and `spotters/{uid}` counters are client-writable within bounded schema rules; strong App Check enforcement and Google Cloud billing budgets are essential.
- **Zero-Trust Firestore Rules:** Deny-all catch-all, strict ownership checks, schema/size validation, no unauthenticated reads/writes, `tier == 'FREE'` enforcement, and zero permissive `if true` wildcards.
- **Secret & Log Hygiene:** `.gitignore` excludes `.env`, `app/google-services.json`, `debug.keystore`, `debug.keystore.base64`, `*.jks`, and `*.keystore`. Debug logs and auth PII diagnostics are guarded behind `BuildConfig.DEBUG`.

See [SECURITY.md](SECURITY.md) for the complete manual Firebase, Google Cloud, and GitHub checklist.

## Local Setup & Verification

1. **Create your own Firebase project** and enable **Authentication (Google Sign-In)**, **Cloud Firestore** (deploy `firestore.rules`), **Firebase AI Logic**, and **Firebase App Check**.
2. **Add local Firebase config** (never commit it):
   - Place your `google-services.json` in `app/google-services.json`.
   - For release builds, provide `recaptcha_site_key` in your string resources.
   - Update `app/src/main/java/com/example/util/AppLinks.kt` with your deployed Netlify URL and GitHub repository URL.
3. **Run local verification:**
   ```bash
   ./gradlew :app:compileDebugKotlin --no-daemon
   ./gradlew :app:testDebugUnitTest --tests "com.example.ExampleUnitTest" --tests "com.example.ExampleRobolectricTest" --tests "com.example.ai.CarRecognitionEngineTest" --no-daemon
   firebase emulators:exec --only firestore,auth "./gradlew :app:testDebugUnitTest --no-daemon"
   firebase emulators:exec --only firestore "node --test firestore.test.js"
   ```
4. **Companion Website (Netlify):**
   - Connect this repository to Netlify — `netlify.toml` sets `base = "website"` and `publish = "."` with zero build step and security headers.
   - Replace `[your-support-email]`, GitHub placeholder links, and Netlify placeholder URLs in `website/` before publishing.

See [CHANGELOG.md](CHANGELOG.md) for current unreleased work.
