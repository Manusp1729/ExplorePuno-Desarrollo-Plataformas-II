# Phase 2 Summary — Core Data and Offline Foundation

## Phase Goal

Build the persistence, preference, remote-source, network, cache, repository, and dependency-injection foundations that make Room the app's single source of truth.

## What Was Implemented

- Added domain models for cities, places, itineraries, settings, cache state, and sync state.
- Added repository interfaces in the domain layer.
- Added remote DTOs and a Retrofit-shaped `TravelApiService` contract.
- Added a deterministic fake API with artificial latency and three-city demo content.
- Added a toggleable fake `NetworkMonitor` that defaults online.
- Added six Room entities, five DAOs, type conversion, schema export, and database version 1.
- Added DataStore Preferences for theme, dynamic color, auto-sync, expiration, first launch, and sync timestamps.
- Added DTO/entity/domain/snapshot mappers.
- Added local-first implementations for all six repository contracts.
- Added transactional full sync, cache clearing, sync logs, and first-launch demo seeding.
- Added Hilt modules for database, DataStore, network, repositories, dispatchers, and application scope.
- Added JVM cache/API tests and on-device DAO tests.

## Android Concepts Demonstrated

- Room entities, DAOs, transactions, converters, indexes, and exported schemas
- DataStore Preferences with typed keys and corruption-safe read fallback
- Hilt interface binding and singleton provisioning
- Qualifier annotations for dispatchers and application coroutine scope
- Structured concurrency for parallel place synchronization
- Cold `Flow` queries and combined repository projections
- Instrumented in-memory database testing

## Offline-First Concepts Demonstrated

- Room is authoritative: repositories never emit API DTOs.
- Cached rows are emitted immediately from Room flows.
- Network refresh fetches first, then atomically replaces cache rows.
- Failed refreshes leave existing Room content intact.
- Cache freshness is explicit and configurable.
- Successful and failed sync timestamps are durable DataStore metadata.
- Saved places and itinerary entries are local snapshots, so cache eviction preserves user-owned offline data.
- Fake remote and network implementations sit behind interfaces and can be replaced without changing domain or UI layers.

## Data Flow

```text
Observer -> Repository Flow -> Room/DataStore -> Domain mapper -> Cached domain data

Refresh -> NetworkMonitor -> Fake TravelApiService -> DTO mapper
        -> Room transaction -> DAO Flow emission -> Repository -> Observer
```

At no point does a remote response directly become UI state.

## Important Files Added

- `core/database/RoamReadyDatabase.kt`
- `core/database/dao/*.kt`
- `core/database/entity/*.kt`
- `core/datastore/RoamReadyPreferencesDataSource.kt`
- `core/network/TravelApiService.kt`
- `core/network/FakeTravelApiService.kt`
- `core/network/FakeNetworkMonitor.kt`
- `data/mapper/*.kt`
- `data/repository/*.kt`
- `data/sync/DemoDataInitializer.kt`
- `domain/model/*.kt`
- `domain/repository/*.kt`
- `di/*.kt`
- `app/schemas/.../1.json`
- `core/database/RoamReadyDatabaseTest.kt`

## Important Classes Added

- `RoamReadyDatabase` owns the versioned local schema.
- `CityDao`, `PlaceDao`, `SavedPlaceDao`, `ItineraryDao`, and `SyncDao` expose local operations and flows.
- `RoamReadyPreferencesDataSource` centralizes all DataStore access.
- `FakeTravelApiService` simulates replaceable remote calls.
- `FakeNetworkMonitor` provides observable online state.
- `CachePolicy` calculates fresh, stale, expired, and empty states.
- Repository implementations coordinate remote, Room, DataStore, time, and dispatchers.
- `DemoDataInitializer` seeds the database exactly once on first launch.

## Folder Structure Changes

```text
co.bitfuse.roamready/
├── core/
│   ├── common/{dispatcher,time}/
│   ├── database/{dao,entity}/
│   ├── datastore/
│   └── network/
├── data/
│   ├── city/remote/
│   ├── place/remote/
│   ├── mapper/
│   ├── repository/
│   └── sync/
├── domain/
│   ├── model/
│   └── repository/
└── di/
```

Use cases remain intentionally deferred until feature behavior is introduced.

## Interview Notes

- The single source of truth is defined by observation direction, not by the absence of a remote source: all reads come from Room even when a refresh is active.
- Fetch-before-transaction preserves old cache if the network request fails; transactionally replacing rows prevents observers from seeing half a sync.
- DataStore is appropriate for small preference and timestamp values, while relational and list data belongs in Room.
- Saved data is denormalized on purpose. It trades modest storage duplication for strong offline ownership and safe cache eviction.
- Cancellation is rethrown instead of converted into a failed `Result`, preserving structured concurrency.
- Exported Room schemas make future migrations reviewable and testable.

## Learning Checklist

- [x] Model remote DTOs separately from Room entities and domain models.
- [x] Map remote responses into Room before observation.
- [x] Expose DAO queries as `Flow`.
- [x] Store app preferences and sync metadata in DataStore.
- [x] Abstract API and connectivity sources.
- [x] Calculate explicit cache status.
- [x] Preserve cached data on network failure.
- [x] Preserve saved and itinerary snapshots during cache clear.
- [x] Export the Room schema.
- [x] Run JVM and on-device Room tests.

## Future Improvements

- Add search, refresh, stale/offline presentation, and ViewModels in Phase 3.
- Add place filtering and saved-place interactions in Phase 4.
- Surface sync logs and cache controls in Phase 5.
- Add DataStore-backed UI settings and reset behavior in Phase 6.
- Add WorkManager only after defining useful background-sync constraints and retry policy.
- Add migration tests when database version 2 is introduced.
