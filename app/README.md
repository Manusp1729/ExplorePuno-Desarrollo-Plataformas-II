# RoamReady

RoamReady is a production-inspired offline-first Android travel guide. It is a portfolio project for learning modern Android architecture, practicing resilient data flows, and discussing practical offline trade-offs in interviews.

The central rule is simple:

> The UI observes Room. The remote API updates Room. The remote API never drives the UI directly.

## Why offline-first matters

Travel is exactly when connectivity becomes unreliable, expensive, or unavailable. RoamReady renders cached content immediately, keeps saved places and itineraries usable without a connection, and makes freshness visible instead of hiding it behind a spinner.

## Features

- Browse and search cached cities.
- View city details, travel tips, and popular places offline.
- Search and filter places by category.
- Save denormalized place snapshots for durable offline access.
- Create itineraries, add or remove saved places, and mark visits offline.
- Inspect connectivity, cache freshness, counts, timestamps, and sync logs.
- Manually refresh all remote content through a transactional Room update.
- Clear replaceable cache while retaining saved places and itineraries.
- Persist dark mode, dynamic color, auto-sync, and cache expiration settings.
- Reset the app to deterministic demo data for portfolio walkthroughs.

## Tech stack

- Kotlin, Coroutines, Flow, and StateFlow
- Jetpack Compose and Material 3
- MVVM with clean architecture-inspired boundaries
- Hilt dependency injection
- Room with exported schema history
- DataStore Preferences
- Navigation Compose
- Fake Retrofit-style API and network-monitor abstractions
- JUnit, Turbine, Room instrumentation tests, and Compose UI tests
- GitHub Actions CI

## Architecture overview

```text
Compose screen
    <- immutable StateFlow
ViewModel
    <- Flow / suspend use cases
Domain use cases
    <- repository contracts
Repositories
    <- Room Flow + DataStore Flow
Room / DataStore (local truth)

Refresh path only:
Fake Travel API -> DTO -> Entity -> Room transaction -> Room Flow -> UI
```

Feature screens are mostly stateless. They render UI state and send events to ViewModels. Domain code does not depend on Compose, Room, or DataStore, and remote DTOs never cross into UI state.

See [Architecture](docs/ARCHITECTURE.md) and [Offline-first design](docs/OFFLINE_FIRST.md) for the deeper walkthrough.

## Offline-first data flow

1. A screen collects a ViewModel `StateFlow` with `collectAsStateWithLifecycle`.
2. The ViewModel observes a use case.
3. The repository returns a Room `Flow`, so cached data appears immediately.
4. Manual refresh or startup auto-sync checks `NetworkMonitor` and calls `TravelApiService`.
5. DTOs are mapped and written to Room inside a transaction.
6. Room emits the new rows and the screen updates automatically.
7. A refresh failure preserves and continues displaying valid cached rows.

## Package structure

```text
co.bitfuse.roamready/
├── core/
│   ├── common/       # dispatchers and time abstractions
│   ├── database/     # Room database, entities, and DAOs
│   ├── datastore/    # preference and sync metadata storage
│   ├── designsystem/ # theme and reusable Compose components
│   ├── navigation/   # routes and application shell
│   └── network/      # fake API, demo data, and network monitor
├── data/
│   ├── mapper/       # DTO/entity/domain transformations
│   ├── repository/   # offline-first repository implementations
│   └── sync/         # demo seeding and startup sync policy
├── domain/
│   ├── model/        # platform-independent business models
│   ├── repository/   # repository contracts
│   └── usecase/      # focused observations and mutations
├── feature/          # screen, UI state, and ViewModel packages
└── di/               # Hilt modules
```

## Fake API

`TravelApiService` looks like a small Retrofit service but is implemented by `FakeTravelApiService`. It serves hardcoded Lisbon, Kyoto, and Cape Town data after an artificial delay. Its error flag is false by default and can be changed for failure demonstrations. Replacing it with Retrofit would not change the UI contract because repositories still write responses to Room first.

## Room cache and local ownership

Cities and places are replaceable remote cache. Saved places and itinerary places are denormalized local snapshots, so normal cache eviction cannot destroy user-owned offline data. Reset Demo Data is intentionally broader and clearly confirms that it will remove user-created demo state.

The Room schema is exported to [`app/schemas`](app/schemas) for review and future migrations. See [Data model](docs/DATA_MODEL.md).

## Sync strategy

- Manual refresh fetches first and replaces cache rows transactionally only after a successful response.
- Manual “Sync all” downloads all cities and their places, records success or failure timestamps in DataStore, and writes a Room sync log.
- Startup auto-sync runs only when enabled, online, and the cache is not fresh.
- Cache clearing removes remote city/place rows but retains saved and itinerary snapshots.
- WorkManager is not used yet: the fake local service does not justify periodic background work. The extension path is documented with constraints and backoff in [Sync strategy](docs/SYNC_STRATEGY.md).

## Cache policy

The expiration duration is configurable as 6 hours, 24 hours, or 7 days.

| Status | Meaning | UI behavior |
|---|---|---|
| Fresh | Age is within expiration | Normal cached presentation |
| Stale | Age is between 1× and 2× expiration | Content remains visible with a warning |
| Expired | Age exceeds 2× expiration | Content remains visible with stronger refresh guidance |
| Empty | No cached rows or timestamp | Empty/loading/error path |

See [Cache policy](docs/CACHE_POLICY.md) for calculation details.

## Build and test

Use a current Android Studio release and JDK 17:

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
./gradlew :app:connectedDebugAndroidTest
```

The test suite covers cache calculation, search/filter behavior, settings updates, refresh and sync behavior, Flow emissions, Room CRUD, ViewModel state/effects, and Compose state rendering. See [Testing](docs/TESTING.md).

## Screenshots

Screenshot capture guidance and placeholders are in [Screenshots](docs/SCREENSHOTS.md).

## Documentation

- [Architecture](docs/ARCHITECTURE.md)
- [Offline-first design](docs/OFFLINE_FIRST.md)
- [Sync strategy](docs/SYNC_STRATEGY.md)
- [Cache policy](docs/CACHE_POLICY.md)
- [Testing](docs/TESTING.md)
- [Data model](docs/DATA_MODEL.md)
- [Roadmap](docs/ROADMAP.md)
- [Phase summaries](docs/PHASE_6_SUMMARY.md)

## Roadmap

All six planned implementation phases are complete. Future ideas include WorkManager-backed periodic sync, real Retrofit transport, itinerary reordering, migration tests, accessibility audits, and screenshot regression tests. Details live in [Roadmap](docs/ROADMAP.md).

## Contributing

Issues and focused pull requests are welcome. Read [CONTRIBUTING.md](CONTRIBUTING.md), the [Code of Conduct](CODE_OF_CONDUCT.md), and [Security policy](SECURITY.md) first.

## License

RoamReady is available under the [MIT License](LICENSE).
