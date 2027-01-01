# Contributing to CarSpotter

Thanks for checking out CarSpotter! This project is an independent, free Android portfolio app built with Kotlin, Jetpack Compose, Material 3, and Firebase.

## Before You Open a Pull Request

- Keep changes focused and small.
- **Never commit secrets**: do not add `.env`, `app/google-services.json`, `debug.keystore.base64`, `*.jks`, `*.keystore`, personal emails, or real Firebase project IDs.
- Guard any new `Log.d` / `Log.v` statements behind `if (BuildConfig.DEBUG)` and never log PII in release builds.
- Keep all interactive Compose elements accessible (`contentDescription` and minimum `48.dp` touch targets).
- Preserve the free-only architecture (do not add ad SDKs, billing dependencies, or paid tiers).

## Local Checks

When your own Firebase config (`app/google-services.json`) is in place locally:

```bash
./gradlew :app:compileDebugKotlin --no-daemon
./gradlew :app:testDebugUnitTest --tests "com.example.ExampleUnitTest" --tests "com.example.ai.CarRecognitionEngineTest" --no-daemon
```

If you modify `firestore.rules`, also verify rules with the Firebase Emulator Suite:

```bash
firebase emulators:exec --only firestore,auth "./gradlew :app:testDebugUnitTest --no-daemon"
```

## Issues & Security

- Use the bug report and feature request templates in `.github/ISSUE_TEMPLATE/`.
- For security bugs, follow [SECURITY.md](SECURITY.md) instead of opening a public issue.
