# Testing

## Test layers

- Pure JUnit tests cover cache policy, search/filter logic, and focused use cases.
- Turbine verifies repository/use-case and one-time effect Flow emissions.
- ViewModel tests use coroutine test dispatchers and repository fakes.
- Room instrumentation tests use an in-memory database for DAO CRUD and cache semantics.
- Compose tests render stateless screens and assert loading, offline, empty, dialog, and content states.

## Commands

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:connectedDebugAndroidTest
./gradlew :app:lintDebug
```

Run the complete local gate with:

```bash
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:connectedDebugAndroidTest
```

## Test design

`Clock`, `NetworkMonitor`, and repository contracts remove nondeterminism. Fakes expose `MutableStateFlow`, letting tests prove that state updates originate from local observations. Compose tests call screen functions directly, keeping UI verification independent from Hilt and navigation unless integration behavior is specifically needed.

GitHub Actions runs build, unit tests, and lint for pushes and pull requests. Emulator tests remain a local/pre-release gate to keep baseline CI fast and deterministic.
