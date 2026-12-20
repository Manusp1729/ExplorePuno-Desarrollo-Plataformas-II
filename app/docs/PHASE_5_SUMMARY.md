# Phase 5 Summary — Itinerary and Sync Center

## Phase Goal

Complete the local-user-data workflow with offline itinerary planning and expose the app's offline-first mechanics through a transparent, interactive Sync Center.

## What Was Implemented

- Replaced the Itinerary placeholder with a fully offline trip-planning workflow.
- Added itinerary creation from cities that have saved places.
- Added saved-place insertion, removal, and visited tracking.
- Added visited progress per itinerary.
- Preserved itinerary place snapshots independently from ordinary cache rows.
- Replaced the Sync Center placeholder with network, cache, and sync diagnostics.
- Added cached city, cached place, saved place, and pending-change metrics.
- Added fresh, stale, expired, and empty cache presentation.
- Added last successful and failed sync timestamps.
- Added manual full synchronization and one-time snackbar effects.
- Added protected cache clearing with explicit retained-data messaging.
- Added Room-backed sync activity logs.
- Added itinerary, cache calculation, sync, ViewModel effect, and Compose tests.
- Verified manual synchronization end to end on the emulator.

## Android Concepts Demonstrated

- Complex ViewModel state assembled from several independent Flows
- One-time UI effects through buffered `Channel` and `receiveAsFlow`
- `SavedStateFlow`-style private inputs exposed as immutable `StateFlow`
- Material 3 dialogs, snackbars, checkboxes, metric cards, and nested lazy content
- Local CRUD orchestration through use cases
- Structured coroutine cancellation during mutations
- Turbine testing for flows and one-time effects
- Compose instrumentation testing for dialogs and diagnostic state

## Offline-First Concepts Demonstrated

- Itinerary entities and itinerary-place snapshots are local user data, not remote cache.
- Itinerary creation, add, remove, and visited mutations require no network.
- Only places already saved locally can enter an itinerary.
- Sync Center observes database counts and DataStore timestamps rather than remote state.
- Manual sync fetches remote data, transactionally replaces cache rows, and lets Room update screens.
- Cache clearing removes only cities and places; saved snapshots and itineraries remain.
- Sync success and failure history is stored locally for later inspection.
- Cache freshness is explicit and based on the newest cached timestamp plus the configured policy.

## Data Flow

```text
SavedPlaceDao + ItineraryDao
    -> ItineraryRepository
    -> itinerary use cases
    -> ItineraryViewModel StateFlow
    -> offline Compose UI

Manual sync
    -> SyncCenterViewModel
    -> SyncAllUseCase
    -> SyncRepository
    -> NetworkMonitor + Fake API
    -> Room transaction + DataStore timestamp + SyncLogEntity
    -> observed SyncState/SyncLog Flows
    -> SyncCenter UI
```

## Important Files Added

- `feature/itinerary/ItineraryViewModel.kt`
- `feature/itinerary/ItineraryUiState.kt`
- `feature/synccenter/SyncCenterViewModel.kt`
- `feature/synccenter/SyncCenterUiState.kt`
- `domain/usecase/itinerary/*.kt`
- `domain/usecase/sync/SyncAllUseCase.kt`
- `domain/usecase/sync/ClearCacheUseCase.kt`
- `domain/usecase/sync/ObserveSyncLogsUseCase.kt`
- `domain/usecase/sync/CalculateCacheStatusUseCase.kt`
- `core/designsystem/component/ConfirmationDialog.kt`
- Phase 5 unit, Flow, ViewModel, and Compose test files

## Important Classes Added

- `ItineraryViewModel` combines itineraries, saved places, city cache, connection state, and form inputs.
- `CreateItineraryUseCase` validates titles and creates stable local trip IDs.
- `AddPlaceToItineraryUseCase`, `RemovePlaceFromItineraryUseCase`, and `MarkPlaceVisitedUseCase` own local mutations.
- `SyncCenterViewModel` maps sync diagnostics and emits snackbar effects.
- `SyncAllUseCase` triggers transactional cache refresh.
- `ClearCacheUseCase` exposes safe remote-cache eviction.
- `CalculateCacheStatusUseCase` provides an independently testable cache policy boundary.

## Folder Structure Changes

```text
co.bitfuse.roamready/
├── core/designsystem/component/ConfirmationDialog.kt
├── domain/usecase/
│   ├── itinerary/
│   └── sync/
└── feature/
    ├── itinerary/{screen,state,viewmodel}
    └── synccenter/{screen,state,viewmodel}
```

Phase 5 test packages mirror itinerary, sync, and their domain use cases.

## Interview Notes

- User-owned local data and replaceable remote cache have intentionally different deletion semantics.
- Itinerary snapshots remain readable even if a saved place is later removed or the place cache is cleared.
- `Channel` is appropriate for snackbar effects because effects should be consumed once, unlike durable screen state.
- Manual sync uses fetch-before-transaction so network failure cannot erase valid cached content.
- Place requests run concurrently after the city list is fetched, while the final cache replacement remains atomic.
- Cache counts are observed from Room, and timestamps are observed from DataStore, making Sync Center a projection of local truth.
- A confirmation dialog makes the scope of cache deletion explicit before mutation.

## Learning Checklist

- [x] Create an itinerary offline.
- [x] Add saved places to an itinerary.
- [x] Remove itinerary places offline.
- [x] Mark places visited.
- [x] Observe itinerary changes through Room Flow.
- [x] Display network and cache state.
- [x] Run a manual full sync.
- [x] Track successful and failed sync times.
- [x] Show local cache and saved counts.
- [x] Clear cache while retaining local user data.
- [x] Persist and display sync logs.
- [x] Test success, failure, effects, CRUD, and Compose presentation.

## Future Improvements

- Add drag-and-drop itinerary reordering.
- Add itinerary deletion and rename actions.
- Track a real pending local-change queue if remote itinerary sync is introduced.
- Add WorkManager only with explicit constraints, backoff, and user-controlled auto-sync policy.
- Connect DataStore settings and theme behavior in Phase 6.
