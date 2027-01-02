# Contributing

This is just a personal side project (no open-source license, so please ask before reusing code). If you want to fix a bug or tweak something:

- Keep PRs small and focused.
- Never commit `.env`, `app/google-services.json`, keystores, or real Firebase IDs.
- Put any new `Log.d` / `Log.v` behind `if (BuildConfig.DEBUG)`.
- Keep it free — no ads or billing SDKs.

Quick checks before opening a PR:

```bash
./gradlew :app:compileDebugKotlin --no-daemon
./gradlew :app:testDebugUnitTest --no-daemon
```

If you find a security issue, check [SECURITY.md](SECURITY.md) instead of filing a public issue.
