# Phase 3 Summary — Explore and City Details

## Phase Goal

Deliver the first complete offline-first feature slice: cached city discovery and city details driven exclusively by Room-backed repository flows, with explicit refresh and connectivity presentation.

## What Was Implemented

- Replaced the Explore placeholder with a Room-driven city list.
- Added lifecycle-aware collection through `collectAsStateWithLifecycle`.
- Added immutable `ExploreUiState` and `CityDetailUiState` models.
- Added Hilt ViewModels for Explore and City Detail.
- Added search across city name, country, and description.
- Added pull-to-refresh and explicit refresh actions.
- Added offline, fresh, stale, expired, loading, empty, and error presentation.
- Preserved cached cards when a refresh fails.
- Added city hero, overview, travel tips, cache metadata, and popular-place preview.
- Added reusable city, cache, sync, offline, text-field, loading, empty, and error components.
- Added Coil image loading from URLs stored in Room-backed models.
- Added city, search, refresh, sync-state, and popular-place use cases.
- Added JVM use-case and ViewModel tests, Turbine Flow coverage, and Compose UI tests.

## Android Concepts Demonstrated

- `ViewModel` and immutable `StateFlow`
- Hilt ViewModel creation with navigation arguments through `SavedStateHandle`
- Lifecycle-aware Compose state collection
- Stateless screen composables with event callbacks
- Material 3 pull-to-refresh, lazy lists, cards, chips, and banners
- Navigation Compose integration with feature routes
- Coil image loading and disk-backed image caching
- Coroutine test dispatchers and ViewModel state testing
- Compose semantics and instrumentation testing

## Offline-First Concepts Demonstrated

- Explore observes only `CityRepository.observeCities()`, whose source is Room.
- City Detail observes a single cached city and cached place previews.
- Refresh invokes the fake remote source through repositories, then waits for Room to emit updated rows.
- Remote DTOs never enter UI state.
- Offline state changes presentation but does not replace or clear cached data.
- Refresh failures add an inline error while cached content remains usable.
- Cache status is carried from the repository and shown consistently in cards and banners.
- Empty state means no local data, not merely a failed network request.

## Data Flow

```text
Room Flow
   -> Repository domain mapping
   -> Observe use case
   -> ViewModel combine(search + sync + refresh + error)
   -> immutable StateFlow
   -> collectAsStateWithLifecycle
   -> stateless Compose screen

Pull/manual refresh
   -> ViewModel event
   -> Refresh use case
   -> Repository -> Fake API
   -> Room transaction
   -> Room Flow emits
   -> UI updates
```

## Important Files Added

- `feature/explore/ExploreViewModel.kt`
- `feature/explore/ExploreUiState.kt`
- `feature/citydetail/CityDetailViewModel.kt`
- `feature/citydetail/CityDetailUiState.kt`
- `domain/usecase/city/*.kt`
- `domain/usecase/place/ObservePopularPlacesUseCase.kt`
- `domain/usecase/sync/ObserveSyncStateUseCase.kt`
- `core/designsystem/component/CityCard.kt`
- `core/designsystem/component/OfflineBanner.kt`
- `core/designsystem/component/SyncStatusBanner.kt`
- `core/designsystem/component/CacheStatusChip.kt`
- `core/designsystem/component/ContentStates.kt`
- Phase 3 ViewModel, use-case, Flow, and Compose test files

## Important Classes Added

- `ExploreViewModel` combines cached cities, query, sync state, refresh state, and errors.
- `CityDetailViewModel` combines cached city detail, cached popular places, and sync metadata.
- `SearchCitiesUseCase` owns search business rules outside Compose.
- `RefreshCitiesUseCase` and `RefreshCityUseCase` define refresh boundaries.
- `RelativeTimeFormatter` keeps timestamp presentation outside composables.
- `ExploreRoute` and `CityDetailRoute` connect lifecycle state to stateless screens.

## Folder Structure Changes

```text
co.bitfuse.roamready/
├── core/
│   ├── common/time/RelativeTimeFormatter.kt
│   └── designsystem/component/
├── domain/usecase/
│   ├── city/
│   ├── place/
│   └── sync/
└── feature/
    ├── explore/{screen,state,viewmodel}
    └── citydetail/{screen,state,viewmodel}
```

Test-only reusable fakes and dispatcher rules live under `core/testing` in the unit-test source set.

## Interview Notes

- `isRefreshing` and `isLoading` are different: loading describes the first local emission, while refreshing describes an optional remote update over already visible cache.
- Error state is additive when cache exists and terminal only when no local data is available.
- Search is applied after the Room flow emits, so it remains instant and fully offline for this small demo dataset.
- `StateFlow` is exposed read-only; mutable inputs stay private to the ViewModel.
- `SharingStarted.WhileSubscribed` avoids unnecessary upstream work when a screen is not observed.
- City Detail receives its stable identifier through `SavedStateHandle`, making process recreation compatible with the navigation route.
- Coil handles image retrieval from Room-owned URLs; domain content still follows the strict remote-to-Room-to-UI rule.

## Learning Checklist

- [x] Observe cached cities through Room-backed Flow.
- [x] Expose immutable ViewModel StateFlow.
- [x] Collect state with lifecycle awareness.
- [x] Keep composables stateless.
- [x] Implement offline city search.
- [x] Refresh remote data into Room without directly updating UI state.
- [x] Preserve cached data on failure.
- [x] Display offline and stale-cache presentation.
- [x] Render cached city details and travel tips.
- [x] Test success, refresh, offline, failure, Flow, and Compose states.

## Future Improvements

- Add complete places browsing, filtering, search, and save actions in Phase 4.
- Add accessible vector icons and richer image placeholders.
- Add screenshot regression testing after final visual polish.
- Add periodic time ticks if cache status must change while a screen stays open for many hours.
- Add image prefetch policies for explicitly downloaded offline guides.
