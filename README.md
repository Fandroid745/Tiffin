# Tiffin

An Android app for browsing Indian tiffin kitchens and unlocking their full weekly
menus with a 24-hour trial. Built with Kotlin, Jetpack Compose, Navigation Compose,
Preferences DataStore, and Kotlinx Serialization.

## What I cut and why

- **Real billing.** There is no payment SDK. The ₹1 purchase is simulated, persisted in
  DataStore, and treated as the source of truth. A real integration needs a backend,
  receipt validation, and restore-purchase handling — all outside this scope.
- **Backend and remote catalog.** The 12 kitchens are a bundled JSON asset. The empty and
  error states are wired and retryable, but only occur if the asset is missing or
  malformed. I did not add a debug switch to fake failures.
- **Subscription lifecycle.** There is no renew, cancel, refund, or expiry reminder. The
  stored activation timestamp is enough to model the trial-to-paid transition.
- **Near you, search, filters, and maps.** No location or distance. The list shows all 12 kitchens. Cut so the three-screen flow could be finished and verified rather than half-built.
- **UI automation.** Unit tests cover subscription transitions and JSON parsing. The
  three-launch, purchase, rotation, force-stop, empty, and error flows were verified
  manually on a physical device; there is no instrumentation test suite for them.

## Features

- **Kitchen catalog** — 12 Indian tiffin kitchens bundled in `app/src/main/assets/kitchens.json`.
- **Kitchen list** — Material 3 cards with a bundled kitchen photo, cuisine,
  veg/non-veg badge, rating, and price. Includes loading, empty, and error states with retry.
- **Kitchen detail** — a larger kitchen photo, full kitchen information, and a gated
  weekly menu.
- **Kitchen photos** — one phone-sized WebP per kitchen, stored in `drawable-nodpi` and
  mapped by stable catalog id so the list and detail screens show the same image.
- **Paywall** — explicit pricing disclosure, benefits, and a simulated ₹1 purchase.
- **Launch-aware paywall** — free users are routed to the paywall on their third app launch.
- **Analytics** — `kitchen_list_viewed`, `kitchen_selected`, `paywall_viewed`, and
  `trial_purchase_completed` are logged to Logcat under the `TiffinAnalytics` tag.

## Analytics: the four moments

I instrumented the browse-to-purchase funnel rather than screen-level noise.

| Moment | Event | Why it matters |
| --- | --- | --- |
| The list is shown | `kitchen_list_viewed` | Top of the funnel; tells us how many sessions reach the catalog. |
| A kitchen is opened | `kitchen_selected` | Intent signal; which kitchens actually earn a tap. |
| The paywall is shown | `paywall_viewed` | Offer exposure, whether auto-opened or triggered by Subscribe. |
| The purchase is persisted | `trial_purchase_completed` | Conversion; fired only after DataStore confirms the write. |

## Subscription rules

| State | Condition | Weekly menu access |
| --- | --- | --- |
| `Free` | No trial purchased | Monday and Tuesday only |
| `TrialActive` | `now < purchaseTimestamp + 24h` | All seven days |
| `SubscriptionActive` | `now >= purchaseTimestamp + 24h` | All seven days |

- The trial costs **₹1 today** and renews at **₹249/month** starting exactly
  **24 hours after purchase**.
- The activation timestamp is calculated **once** at purchase time and persisted, so it
  never shifts between app launches.
- The paywall shows the projected activation date and time before purchase, and refreshes
  it while the screen is open.
- Launch count is persisted in DataStore and incremented once per app session. The
  in-session guard lives in the `ViewModel`, so configuration changes do not inflate it.
- **Payments are simulated.** No real card is charged and no billing SDK is integrated.

## Architecture

Single-activity MVVM app:

```
app/src/main/java/com/example/tiffin/
├── MainActivity.kt              # Entry point, dependency wiring
├── analytics/                   # Analytics interface + Logcat implementation
├── data/
│   ├── local/                   # Preferences DataStore for launch/trial state
│   ├── model/                   # @Serializable Kitchen and WeeklyMenu models
│   └── repository/              # Asset-backed kitchen repository
├── ui/
│   ├── components/              # Kitchen card, photo mapping, veg/non-veg badge
│   ├── navigation/              # NavHost and routes
│   ├── screens/                 # List, detail, and paywall screens
│   └── theme/                   # Material 3 theme
└── viewmodel/                   # Kitchen and subscription state holders
```

State is exposed as `StateFlow` and collected with `collectAsStateWithLifecycle`. The
subscription state combines the persisted trial info, launch count, and a clock tick, so
trial expiry is reflected without restarting the app.

## Build and test

```bash
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
./gradlew :app:assembleRelease
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`; the unsigned
release APK is written to `app/build/outputs/apk/release/app-release-unsigned.apk`.

## DataStore keys

| Key | Type | Purpose |
| --- | --- | --- |
| `launch_count` | `Int` | Number of app sessions |
| `has_purchased_trial` | `Boolean` | Whether the ₹1 trial was purchased |
| `purchase_timestamp` | `Long` | Time of purchase (epoch millis) |
| `activation_timestamp` | `Long` | `purchase_timestamp + 24h` (epoch millis) |

## Task 2 — review of the list-screen snippet

The starting point:

```kotlin
@Composable
fun KitchenList(vm: KitchenViewModel) {
    var items = mutableListOf<Kitchen>()
    LaunchedEffect(items) {
        val res = URL(BASE + "?key=" + "sk_live_9f2c41ab").readText()
        items.addAll(parse(res))
    }
    LazyColumn { items(items) { KitchenRow(it) } }
}
```

Four separate problems:

### 1. Secret key exposed in the app

The `sk_live_9f2c41ab` secret key is hardcoded in the Android app and passed directly in
the request URL.

**Impact:** anyone who gets hold of the APK could extract the key and misuse it to access
services using the company's account. This could result in unauthorized usage and
financial loss. The exposed key should be rotated and kept on the backend instead of in
the app.

### 2. Network request blocks the main thread

`URL.readText()` is a blocking call. In the original snippet it runs inside
`LaunchedEffect`, which uses the main dispatcher by default, so the request can block the
UI.

**Impact:** the app may become unresponsive, especially on a slow connection. It could
also cause an ANR or a `NetworkOnMainThreadException`.

### 3. The list is not Compose state

`mutableListOf()` creates a regular Kotlin list. Compose does not observe changes made to
it, so adding items does not automatically trigger recomposition.

**Impact:** the data might be fetched successfully, but the screen can still appear empty
because Compose was not notified. The list is also recreated whenever the composable
recomposes, so previously fetched data can be lost.

### 4. Incorrect `LaunchedEffect` key and no error handling

`items` is recreated every time the composable recomposes, but it is also the key for
`LaunchedEffect`. If another event triggers recomposition, the new list instance can
restart the effect and make another network request. The original code also has no
loading, empty, or failure state.

**Impact:** this can lead to unnecessary repeated requests. If a request fails, the user
is left with no error message or retry option. Fetching data should be handled by the
ViewModel and repository, not directly in the UI.

### Corrected version

```kotlin
sealed interface KitchenUiState {
    data object Loading : KitchenUiState
    data object Empty : KitchenUiState
    data class Success(val kitchens: List<Kitchen>) : KitchenUiState
    data class Error(val message: String) : KitchenUiState
}

class KitchenViewModel(
    private val repository: KitchenRepository
) : ViewModel() {

    private val _uiState =
        MutableStateFlow<KitchenUiState>(KitchenUiState.Loading)

    val uiState: StateFlow<KitchenUiState> = _uiState.asStateFlow()

    init {
        loadKitchens()
    }

    fun loadKitchens() {
        viewModelScope.launch {
            _uiState.value = KitchenUiState.Loading

            _uiState.value = try {
                val kitchens = repository.getKitchens()

                when {
                    kitchens.isEmpty() -> KitchenUiState.Empty
                    else -> KitchenUiState.Success(kitchens)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                KitchenUiState.Error("Failed to load kitchens")
            }
        }
    }
}

// BASE is the backend endpoint. The secret key stays on the server.
class KitchenRepository {
    suspend fun getKitchens(): List<Kitchen> =
        withContext(Dispatchers.IO) {
            val response = URL(BASE).readText()
            parse(response) // JSON response -> List<Kitchen>
        }
}

@Composable
fun KitchenList(vm: KitchenViewModel) {
    val state by vm.uiState.collectAsStateWithLifecycle()

    when (val current = state) {
        KitchenUiState.Loading -> {
            CircularProgressIndicator()
        }

        KitchenUiState.Empty -> {
            Text("No kitchens available")
        }

        is KitchenUiState.Success -> {
            LazyColumn {
                items(
                    items = current.kitchens,
                    key = { it.id }
                ) { kitchen ->
                    KitchenRow(kitchen)
                }
            }
        }

        is KitchenUiState.Error -> {
            Column {
                Text(current.message)
                Button(onClick = vm::loadKitchens) {
                    Text("Retry")
                }
            }
        }
    }
}
```

What changed:

- The secret key is no longer in the client. `BASE` is the backend endpoint and the key
  stays on the server.
- `URL.readText()` now runs on `Dispatchers.IO`, so the request cannot block the main
  thread.
- The ViewModel catches `CancellationException`, rethrows it, and converts other failures
  into `KitchenUiState.Error` instead of letting them escape the coroutine.
- `KitchenList` collects the `StateFlow` with `collectAsStateWithLifecycle` and renders
  loading, empty, success, and error states. The error state includes a retry button.
- Loading happens once in the ViewModel's `init`; the composable no longer owns I/O or a
  `LaunchedEffect` keyed on the list, so recomposition cannot restart the request.
- `LazyColumn` uses `key = { it.id }` so item identity is stable across updates.

In Tiffin itself the catalog is a bundled asset, so the repository reads
`assets/kitchens.json` on `Dispatchers.IO` and there is no API key at all.

## Task 3 — release note

> **Tiffin 1.0** — Twelve Indian tiffin kitchens, one app. Browse each kitchen's photo,
> cuisine, rating, and price, then open it for the full weekly menu. First 24 hours ₹1,
> then ₹249/month. Works offline. Android 7.0+.

*Not shippable tomorrow as-is: placeholder package, unsigned release, simulated billing.*

### Before pressing publish

**Devices:** Pixel 8 / Android 15, a Samsung A-series / One UI 6, a 2 GB Android 9
phone, and an 800×1280 tablet emulator.

**By hand:**

- Three fresh launches: the paywall appears once on the third; Back dismisses it and it
  stays closed for the session.
- Buy → force-stop → relaunch: still unlocked. Rotate and enable "Don't keep activities"
  on all three screens.
- Airplane mode, 200% font scale, dark theme, TalkBack.
- Clock +25 hours: the trial flips to paid, no crash or relock.

### Most likely to break

The trial gate: a DataStore write, a navigation callback, and the device clock, with no
server source of truth. A lost write locks out a paying user; a restored backup gives the
trial away.

### How I'd know first

Crashlytics and Play vitals alerts, plus a `purchase_started` → `trial_purchase_completed`
funnel alert: normal starts with zero completions means the gate broke. Cross-check Play
orders against entitlement events. Analytics is Logcat-only today, so a real sink ships
with billing.

### 11pm rollback

Halt the staged rollout; Play has no downgrade, so at 100% it's roll forward. Disable the
paywall via remote config and fail open while the hotfix ships.

### Next three

1. **Real billing** — Play Billing, server receipt validation, restore purchases.
2. **Remote catalog and menus** — no APK per menu edit; hosts the kill switch.
3. **Search, filters, and saved kitchens** — once the catalog outgrows a dozen.
