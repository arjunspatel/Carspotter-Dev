# Changelog

Rough notes on what's in Auto Spotter so far.

## Unreleased

### Android
- CameraX photo capture + local blank-frame check + Gemini car ID via Firebase AI Logic.
- Google Sign-In, Firestore garage/friends/leaderboard, and Radar map (ArcGIS with OSM fallback).
- Free-only economy: 5 daily scans, Spot Coins earned per spot, coin-only extra snap packs (no ads/billing).
- Approximate location rounding (~1.1 km default), FileProvider sharing, Privacy/Terms links, and in-app delete account.
- 6-second capture cooldown, failure backoff, debug/release App Check split, and `BuildConfig.DEBUG` log checks.

### Website & repo
- Static Netlify companion site (`website/`) with Illinois street feed, credited Wikimedia photos, floating bottom dock, cursor-reactive background, tilt cards, Chicagoland Radar vector map with distance rings, leaderboard with feed spotters, and a beta sign-in form.
- Trimmed README, security note, CI secret check, and Dependabot config.
