# Security

Found a bug, a leaked key, or a way to mess with the Firestore rules? Please don't post it in a public issue.

Use GitHub's private vulnerability report tab or email **arjunspatel8@gmail.com** with `[Security] Auto Spotter` in the subject, plus a quick note on how to reproduce it. Don't send real user info or signing keys.

## What's set up right now

- Secrets like `.env`, `app/google-services.json`, and keystores are gitignored, and CI greps for common key patterns.
- Debug logs only run when `BuildConfig.DEBUG` is true.
- Debug builds use the debug App Check provider; release builds expect a `recaptcha_site_key` resource.
- `firestore.rules` denies everything by default, checks login and doc ownership, validates fields/sizes, and keeps everyone on `FREE`.
- Public Radar pins round GPS to 2 decimals (~1.1 km) by default.
- Shared photos go through `FileProvider`, and deleting your account wipes your Firestore docs, local photos, and Auth login.
- The web beta sign-in box clears the password field right away and doesn't save passwords in `localStorage`.

## Known limitation

Since this is a free side project with no custom backend or Cloud Functions, the app uses a short 6-second capture cooldown, failure backoff, and Firestore transactions inside the app instead of a separate API server. Those cooldowns mostly stop accidental double-taps — they're not bulletproof against someone modifying the app. If you run your own public copy, turn on **Firebase App Check enforcement**, set **Google Cloud API key restrictions & quotas**, and add a small **billing budget alert** (like $1-$5) so nothing surprises you.
