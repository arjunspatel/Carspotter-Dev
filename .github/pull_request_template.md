## Summary
<!-- Briefly describe what this PR adds, changes, fixes, or removes. -->

## Type of Change
- [ ] New feature
- [ ] Bug fix
- [ ] Security / privacy improvement
- [ ] Cleanup / removal
- [ ] Documentation / website

## Checklist
- [ ] No secrets, `.env`, `app/google-services.json`, keystores, or personal emails committed
- [ ] Any new `Log.d` / `Log.v` calls are guarded behind `if (BuildConfig.DEBUG)`
- [ ] Free-only app behavior preserved (no billing SDK or paid tier UI added)
- [ ] Updated `CHANGELOG.md` if user-facing behavior changed
- [ ] Tested locally with `./gradlew :app:compileDebugKotlin` and relevant unit tests
