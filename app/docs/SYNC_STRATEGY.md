# Sync strategy

## Manual refresh

Feature refreshes and Sync Center call repository use cases. Repositories check `NetworkMonitor`, fetch DTOs, and transactionally update Room. UI changes only after Room emits.

## Sync all

`SyncRepository.syncAll` fetches cities, requests place lists concurrently, then replaces both cache tables in one transaction. It prevents overlapping full syncs, records timestamps in DataStore, and stores success/failure logs in Room.

## Startup auto-sync

When enabled, `StartupSyncCoordinator` evaluates local sync state after first-launch seeding. It syncs only when the device is online and cache status is not fresh. Disabling auto-sync leaves all synchronization under explicit user control.

## Network state

The app depends on the `NetworkMonitor` interface. The fake implementation starts online and can be controlled in tests. A production version could adapt `ConnectivityManager` without changing repository or UI contracts.

## Failure handling

- Network and API failures are returned as `Result` values.
- Existing Room rows are preserved.
- Last failure time and a local sync log are recorded.
- ViewModels expose durable error text and one-time snackbar effects.
- Coroutine cancellation is rethrown rather than converted into an application error.

## Retry and background ideas

WorkManager is intentionally deferred. A production extension should use a unique periodic work request, require network connectivity, respect the auto-sync preference, apply exponential backoff, and invoke the same repository sync path. Manual retry should remain available and must not enqueue duplicate work.
