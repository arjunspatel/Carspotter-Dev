# Changelog

All notable changes in **Auto Spotter** prior to its first tagged release are documented below.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased]

### App & Features
- **AI Vehicle Recognition:** CameraX capture with a surface pre-check and Gemini AI analysis via Firebase AI Logic (`Firebase.ai`) to identify make, model, trim, rarity tier, and AI-estimated performance specs (`1885..2100` year bounds).
- **Cloud Garage & Social Radar:** Google Sign-In via Android Credential Manager, owner-scoped Firestore cloud garage (`users/{uid}/car_spots`), Esri ArcGIS map tiles with OpenStreetMap fallback (`public_sightings`), two-way friend requests/links, and multi-category leaderboards (`spotters/{uid}`).
- **100% Free Spot Coins Economy:** 5 free daily scans enforced inside the `consumeSnapAndAwardCoins()` Firestore transaction, free Spot Coins earned per identification (10–100 coins by rarity), and coin-only booster packs (`+1`, `+3`, `+8` snaps today) with zero ads, subscriptions, or Google Play Billing code.
- **Privacy & Account Deletion:** Neighborhood location rounding toggle (ON by default, 2 decimal places / ~1.1 km on newly saved `public_sightings`), in-app **Privacy & Terms** links (`AppLinks.kt`), `FileProvider` photo sharing, backup exclusions for private preferences/local JPEGs, local `carspot_*.jpg` cleanup, and full in-app **Delete Account** cleanup.
- **Abuse Friction & Release Hygiene:** 6-second client-side capture cooldown and 5s–60s exponential backoff on AI/network failures (layered alongside App Check and daily snap limits), debug/release App Check split (`src/debug` vs `src/release`), `BuildConfig.DEBUG` guards on debug logs and auth PII, R8 release shrinking, and updated `Auto Spotter` branding across resources, UI, and sharing copy.

### Companion Website & Repository Setup
- Zero-build static companion site under `/website` (`index.html`, `privacy.html`, `terms.html`, `styles.css`, and bundled `assets/`) plus `netlify.toml` publishing only `/website` with security headers.
- GitHub Actions workflow (`.github/workflows/ci.yml`), Dependabot configuration (`.github/dependabot.yml`), issue/PR templates, `.gitignore` rules for secret/keystore files, `README.md`, `SECURITY.md`, and `CONTRIBUTING.md`.
