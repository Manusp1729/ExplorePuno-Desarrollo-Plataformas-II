# Phase 4 Summary — Places and Saved Offline Access

## Phase Goal

Complete the place-discovery vertical slice and prove that user-saved place snapshots remain useful independently of the ordinary remote cache.

## What Was Implemented

- Replaced the Places placeholder with a Room-driven place list.
- Added local place search across name, description, and category.
- Added category filters for Landmark, Museum, Food, Nature, Shopping, and Culture.
- Added pull-to-refresh and manual refresh through `PlaceRepository`.
- Added save and remove actions backed by `SavedPlaceDao` snapshots.
- Replaced the Saved placeholder with a fully offline saved-place screen.
- Grouped saved places by cached city name with an ID-derived fallback after cache eviction.
- Added offline, loading, empty, error, and cached-content presentation.
- Added reusable place cards and category filter chips.
- Connected Saved cards back to their city detail route.
- Added use-case, Flow, ViewModel, and Compose UI tests.
- Verified the save-to-Saved flow manually on the emulator.

## Android Concepts Demonstrated

- Multiple Room flows combined into one ViewModel state
- `SavedStateHandle` navigation arguments for city-scoped places
- Material 3 filter chips and pull-to-refresh
- Stateless place and saved screen composables
- Optimistic event dispatch with database-driven final state
- Grouped lazy-list content
- Test fakes for repository contracts
- Compose UI interaction testing

## Offline-First Concepts Demonstrated

- Places observes `PlaceDao` indirectly through a repository Flow.
- Place refresh writes DTOs into Room before the UI changes.
- Search and category filtering operate entirely over cached domain models.
- Save actions create denormalized local snapshots containing all display-critical fields.
- Saved observes only the saved snapshot table and therefore works without network access.
- Clearing ordinary city/place cache does not delete saved snapshots.
- Missing city cache does not break grouping; the saved `cityId` provides a deterministic fallback label.
- Save/remove UI state changes only when Room emits the updated saved-ID or saved-snapshot Flow.

## Data Flow

```text
PlaceDao Flow + SavedPlaceDao ID Flow
    -> PlaceRepository
    -> ObservePlacesUseCase
    -> PlacesViewModel (search + category + sync state)
    -> PlacesUiState
    -> PlacesScreen

Save event
    -> SavePlaceUseCase
    -> SavedPlaceRepository
    -> copy cached PlaceEntity into SavedPlaceEntity
    -> Room emits saved IDs and saved snapshots
    -> Places and Saved update automatically
```

## Important Files Added

- `feature/places/PlacesViewModel.kt`
- `feature/places/PlacesUiState.kt`
- `feature/saved/SavedViewModel.kt`
- `feature/saved/SavedUiState.kt`
- `domain/usecase/place/*.kt`
- `domain/usecase/saved/*.kt`
- `core/designsystem/component/PlaceCard.kt`
- `core/designsystem/component/CategoryFilterChips.kt`
- Phase 4 use-case, Flow, ViewModel, and Compose test files

## Important Classes Added

- `PlacesViewModel` owns city-scoped search, filtering, refresh, and save events.
- `SavedViewModel` groups offline snapshots and removes saved places.
- `ObservePlacesUseCase` and `RefreshPlacesUseCase` define the cached place boundary.
- `SearchPlacesUseCase` and `FilterPlacesUseCase` keep business rules outside Compose.
- `SavePlaceUseCase`, `UnsavePlaceUseCase`, and `RemoveSavedPlaceUseCase` define local mutations.
- `ObserveSavedPlacesUseCase` exposes the offline snapshot Flow.
- `PlaceCard` presents cached metadata and save/remove actions consistently.

## Folder Structure Changes

```text
co.bitfuse.roamready/
├── core/designsystem/component/
│   ├── CategoryFilterChips.kt
│   └── PlaceCard.kt
├── domain/usecase/
│   ├── place/
│   └── saved/
└── feature/
    ├── places/{screen,state,viewmodel}
    └── saved/{screen,state,viewmodel}
```

Phase 4 test files mirror these packages in the unit-test and Android-test source sets.

## Interview Notes

- Filtering in the ViewModel is suitable for this deliberately small cached dataset; larger datasets could move search and filtering into parameterized Room queries or Paging.
- Saving a snapshot rather than only an ID is a deliberate offline ownership decision. It avoids a hidden dependency on evictable cache rows.
- The UI does not manually flip `isSaved`; the saved-ID Room Flow is the confirmation and source of truth.
- Search and category selection are independent state inputs, making their combination deterministic and easy to test.
- Saved grouping tolerates missing city rows, which matters after cache clearing.
- Repository mutation methods can throw, so ViewModels preserve coroutine cancellation and convert other failures into recoverable UI messages.

## Learning Checklist

- [x] Observe places from Room.
- [x] Refresh places from fake API into Room.
- [x] Search cached places offline.
- [x] Filter cached places by category.
- [x] Save and unsave a place.
- [x] Observe saved snapshots offline.
- [x] Group saved places by city.
- [x] Preserve saved content independently from normal cache.
- [x] Test use cases, flows, ViewModels, and Compose screens.
- [x] Verify the real save-to-Saved interaction on an emulator.

## Future Improvements

- Add a dedicated place-detail route if the product scope grows.
- Add confirmation or undo snackbar behavior for removals.
- Add image prefetch for explicit offline downloads.
- Add Room-query filtering or Paging for a production-scale dataset.
- Connect saved places to itinerary creation in Phase 5.
