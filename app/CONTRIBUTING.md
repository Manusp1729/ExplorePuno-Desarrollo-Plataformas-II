# Contributing to RoamReady

Thanks for helping improve this offline-first learning project.

## Before opening a change

1. Search existing issues and open a focused issue for non-trivial behavior changes.
2. Keep Room as the UI source of truth; remote responses must be persisted before display.
3. Preserve the separation between DTOs, entities, domain models, and UI models.
4. Add tests at the narrowest useful layer.

## Local verification

```bash
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

Run `./gradlew :app:connectedDebugAndroidTest` when changing Room behavior or Compose UI.

## Pull requests

- Keep changes small and explain the offline behavior.
- Update documentation when architecture or cache semantics change.
- Use clear conventional commit-style subjects such as `feat(settings): add cache duration control`.
- Confirm that no generated build output, secrets, or local SDK paths are committed.

By participating, you agree to follow [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md).
