# Contributing to Auto Spotter

Thanks for checking out **Auto Spotter**! This repository is an independent, free-only Android portfolio project built with Kotlin, Jetpack Compose, Material 3, and Firebase. *(No open-source redistribution license is granted; please review only or ask before reusing code.)*

## Guidelines for Changes

- Keep pull requests focused and small.
- **Never commit secrets**: do not add `.env`, `app/google-services.json`, `debug.keystore`, `debug.keystore.base64`, `*.jks`, `*.keystore`, personal emails, or real Firebase project IDs.
- Guard any new `Log.d` / `Log.v` statements behind `if (BuildConfig.DEBUG)` and never log PII in release builds.
- Keep all interactive Compose elements accessible (`contentDescription` and minimum `48.dp` touch targets).
- Preserve the free-only architecture (do not add ad SDKs, billing dependencies, or paid tiers).

## Local Checks

When your own Firebase config (`app/google-services.json`) is in place locally:

```bash
./gradlew :app:compileDebugKotlin --no-daemon
./gradlew :app:testDebugUnitTest --tests "com.example.ExampleUnitTest" --tests "com.example.ExampleRobolectricTest" --tests "com.example.ai.CarRecognitionEngineTest" --no-daemon
```

If you modify `firestore.rules`, also verify rules with the Firebase Emulator Suite:

```bash
firebase emulators:exec --only firestore,auth "./gradlew :app:testDebugUnitTest --no-daemon"
firebase emulators:exec --only firestore "node --test firestore.test.js"
```

## Issues & Security

- Use the bug report and feature request templates in `.github/ISSUE_TEMPLATE/`.
- For security bugs, follow [SECURITY.md](SECURITY.md) instead of opening a public issue.
