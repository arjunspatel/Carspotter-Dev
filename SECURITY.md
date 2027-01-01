# Security Policy

## Reporting a Vulnerability

Please **do not** open a public GitHub issue for security vulnerabilities, exposed credentials, or Firestore rule bypasses.

Instead, report issues privately using one of these methods:
- **GitHub Private Vulnerability Reporting** (Security tab &rarr; *Report a vulnerability*), or
- Email **[your-support-email]** with the subject `[Security] CarSpotter`.

Please include steps to reproduce and the affected file or feature. Do not attach live user data or signing keys.

## Built-In Protections

- **No Secrets in Git:** `.gitignore` excludes `.env`, `app/google-services.json`, `debug.keystore.base64`, `*.jks`, and `*.keystore`. CI enforces this on every push and pull request.
- **Release Logging Guard:** Debug logs (`Log.d`) and auth PII diagnostics are gated behind `BuildConfig.DEBUG`.
- **App Check Provider Split:** Debug builds use `DebugAppCheckProviderFactory`; release builds use `RecaptchaAppCheckProviderFactory` (reCAPTCHA Enterprise).
- **Rate Limiting & Quota Enforcement:** Client-side scan cooldown (6s) and exponential backoff (5s–60s) pair with transactional daily snap quota enforcement in Firestore (`dailySnapsUsed < totalDailyLimit`).
- **Firestore Zero-Trust Rules:** Global deny-all catch-all, strict ownership checks, field/type/size validation, no unauthenticated access, and zero unconditional `if true` wildcards.
- **Location Privacy:** Public Radar sightings default to neighborhood-level rounding (2 decimal places, ~1.1 km).
- **Safe File Sharing:** Shared car photos use Android `FileProvider` with scoped cache/files paths.
- **Account Deletion:** In-app deletion removes Firestore garage/wallet/profile/public sightings/friend links, local photos, and the Firebase Auth account.

## Owner Checklist (Manual Console Setup)

Before publishing a public APK or repository, complete these steps outside the codebase:

1. **GitHub Secret Scanning & Push Protection**
   - Repo *Settings &rarr; Code security &rarr; Secret scanning* &rarr; enable **Secret scanning** and **Push protection**.
   - Confirm **Dependabot alerts** and **Dependabot security updates** are enabled (`.github/dependabot.yml` is already configured).
2. **Firebase App Check Enforcement**
   - In Firebase Console &rarr; *Build &rarr; App Check*, register your Android app (reCAPTCHA Enterprise or Play Integrity) and enforce App Check for **Cloud Firestore**, **Authentication**, and **Firebase AI Logic**.
   - Remove any temporary debug tokens before wide release.
3. **Google Cloud API Key Restrictions**
   - In Google Cloud Console &rarr; *APIs & Services &rarr; Credentials*, restrict the Android API key to:
     - **Application restrictions:** *Android apps* (exact `applicationId` + release SHA-1/SHA-256 certificate fingerprints).
     - **API restrictions:** only the APIs actually required by Firebase Auth, Firestore, App Check, and Firebase AI Logic.
4. **Google Cloud Billing Budget Alert**
   - In Google Cloud Console &rarr; *Billing &rarr; Budgets & alerts*, set a low monthly alert (e.g., $1–$5 with 50%, 90%, and 100% email thresholds) to catch unexpected quota spikes early.
5. **Rotate If Ever Exposed**
   - If `app/google-services.json` is safe when restricted properly, still avoid committing it to a public portfolio repo. If a signing keystore or private token is ever committed, rotate it immediately and purge git history.

## Free-Only Build Note

All Google Play Billing code, dependencies, permissions, and `PREMIUM` / `lastPurchaseToken` wallet fields have been removed from the app, Firestore rules, and companion website. CI verifies the billing SDK and permission stay absent on every push and pull request.
