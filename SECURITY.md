# Security Policy

## Reporting a Vulnerability

Please **do not** open a public GitHub issue for security vulnerabilities, exposed credentials, or Firestore rule bypasses.

Instead, report issues privately using one of these methods:
- **GitHub Private Vulnerability Reporting** (Security tab &rarr; *Report a vulnerability*), or
- Email **arjunspatel8@gmail.com** with the subject `[Security] Auto Spotter`.

Please include steps to reproduce and the affected file or feature. Do not attach live user data or signing keys.

## Built-In Protections

- **No Secrets in Git:** `.gitignore` excludes `.env`, `app/google-services.json`, `debug.keystore`, `debug.keystore.base64`, `*.jks`, and `*.keystore`. CI scans for common token patterns on every push and pull request.
- **Release Logging Guard:** Debug logs (`Log.d`) and auth PII diagnostics are gated behind `BuildConfig.DEBUG`.
- **App Check Provider Split:** Debug builds use `DebugAppCheckProviderFactory`; release builds expect `RecaptchaAppCheckProviderFactory` (via a `recaptcha_site_key` string resource).
- **Anti-Spam Friction & Quota Transactions:** Client-side scan cooldown (6s) and exponential backoff (5s–60s) curb accidental double-taps and basic UI loops, while `consumeSnapAndAwardCoins()` enforces the daily free limit (`dailySnapsUsed < totalDailyLimit`) transactionally. Note that client-side cooldowns are UI friction only — without enforced Firebase App Check and server-side Cloud Functions, a modified client could still make direct requests within schema bounds.
- **Firestore Zero-Trust Rules:** Global deny-all catch-all, strict ownership checks, field/type/size validation, no unauthenticated access, `tier == 'FREE'` lock, and zero unconditional `if true` wildcards.
- **Location Privacy:** Newly published Radar sightings default to neighborhood-level rounding (2 decimal places, ~1.1 km). Previously published exact-GPS sightings keep their stored coordinates unless re-saved or deleted.
- **Safe File Sharing:** Shared car photos use Android `FileProvider` with scoped internal file paths.
- **Account Deletion:** In-app deletion removes Firestore garage/wallet/profile/public sightings/friend links, local photos, and the Firebase Auth account.

## Owner Checklist (Manual Console Setup)

Before publishing a public APK or repository, complete these steps outside the codebase:

1. **Release App Check Key & Enforcement**
   - Define `recaptcha_site_key` (your reCAPTCHA Enterprise Android site key) in release resources before building a release APK.
   - In Firebase Console &rarr; *Build &rarr; App Check*, register your Android app (reCAPTCHA Enterprise or Play Integrity) and turn on **Enforce** for **Cloud Firestore**, **Authentication**, and **Firebase AI Logic**.
   - Remove any temporary debug tokens before wide release.
2. **GitHub Secret Scanning & Push Protection**
   - Repo *Settings &rarr; Code security &rarr; Secret scanning* &rarr; enable **Secret scanning** and **Push protection**.
   - Confirm **Dependabot alerts** and **Dependabot security updates** are enabled (`.github/dependabot.yml` is already configured).
3. **Google Cloud API Key Restrictions & Quotas**
   - In Google Cloud Console &rarr; *APIs & Services &rarr; Credentials*, restrict the Android API key to:
     - **Application restrictions:** *Android apps* (exact `applicationId` `com.aistudio.carspotter.qzvkm` + release SHA-1/SHA-256 certificate fingerprints).
     - **API restrictions:** only the APIs actually required by Firebase Auth, Firestore, App Check, and Firebase AI Logic.
   - Set per-minute / daily API quotas on the Generative Language / Firebase AI Logic API in Google Cloud Console to cap runaway automated requests.
4. **Google Cloud Billing Budget Alert**
   - In Google Cloud Console &rarr; *Billing &rarr; Budgets & alerts*, set a low monthly alert (e.g., $1–$5 with 50%, 90%, and 100% email thresholds) to catch unexpected spikes early.
5. **Rotate If Ever Exposed**
   - Never commit `app/google-services.json`, `.env`, or release keystores to a public repository. If a signing keystore or private token is ever committed, rotate it immediately and purge git history.
