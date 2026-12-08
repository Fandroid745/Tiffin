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
- **Search, filters, and maps.** Cut so the three-screen flow could be finished
  and verified rather than half-built.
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

### 1. A live secret key is shipped in the client

`sk_live_9f2c41ab` is a Stripe secret key embedded in the APK and sent in a URL.
**What breaks:** anyone can unzip the APK, extract the key, and run up charges on our
account; URLs also end up in logs and proxies. This is the one that gets us a bill.
Rotate the key first, then move it to a backend.

### 2. The network call runs on the main thread

`URL.readText()` inside `LaunchedEffect` executes on Android's main dispatcher.
**What breaks:** `NetworkOnMainThreadException` on a strict build, or a frozen UI and an
ANR on a slow connection. This is the one-star review.

### 3. `mutableListOf` is not Compose state

Mutating a plain list does not trigger recomposition, and the list is re-created every
time the composable runs. **What breaks:** the screen can stay blank after a successful
fetch, and results are lost on the next recomposition.

### 4. The effect is keyed on a value it mutates, with no failure state

`LaunchedEffect(items)` restarts when its key changes, and the effect changes `items`;
because the list is rebuilt on each composition, unrelated recompositions cancel and
restart the fetch. **What breaks:** duplicate or looping requests, and — with no
`try/catch`, loading, empty, or error state — a blank screen with no retry when one
request fails. The unused `vm` also means the UI does I/O that belongs in the ViewModel.

### Corrected version

```kotlin
sealed interface KitchenUiState {
    data object Loading : KitchenUiState
    data object Empty : KitchenUiState
    data class Success(val kitchens: List<Kitchen>) : KitchenUiState
    data class Error(val message: String) : KitchenUiState
}

@Composable
fun KitchenList(
    vm: KitchenViewModel,
    onKitchenClick: (Kitchen) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by vm.uiState.collectAsStateWithLifecycle()

    when (val current = state) {
        KitchenUiState.Loading -> Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator()
        }

        KitchenUiState.Empty -> EmptyStateView(
            onRetry = vm::loadKitchens,
            modifier = modifier,
        )

        is KitchenUiState.Error -> ErrorStateView(
            message = current.message,
            onRetry = vm::loadKitchens,
            modifier = modifier,
        )

        is KitchenUiState.Success -> LazyColumn(
            modifier = modifier.fillMaxSize(),
        ) {
            items(
                items = current.kitchens,
                key = { kitchen -> kitchen.id },
            ) { kitchen ->
                KitchenRow(
                    kitchen = kitchen,
                    onClick = { onKitchenClick(kitchen) },
                )
            }
        }
    }
}

class KitchenViewModel(
    private val repository: KitchenRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<KitchenUiState>(KitchenUiState.Loading)
    val uiState: StateFlow<KitchenUiState> = _uiState.asStateFlow()

    init {
        loadKitchens()
    }

    fun loadKitchens() {
        viewModelScope.launch {
            _uiState.value = KitchenUiState.Loading
            _uiState.value = repository.getKitchens().fold(
                onSuccess = { kitchens ->
                    if (kitchens.isEmpty()) KitchenUiState.Empty
                    else KitchenUiState.Success(kitchens)
                },
                onFailure = { error ->
                    KitchenUiState.Error(error.message ?: "Couldn't load kitchens")
                },
            )
        }
    }
}

class KitchenRepository(private val api: KitchenApi) {

    suspend fun getKitchens(): Result<List<Kitchen>> = withContext(Dispatchers.IO) {
        try {
            Result.success(api.getKitchens())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

// The app calls our backend. The backend holds the sk_live key.
interface KitchenApi {
    @GET("kitchens")
    suspend fun getKitchens(): List<Kitchen>
}
```

What changed:

- No secret in the client. The key lives on the server, and the app never constructs a
  billing URL.
- All I/O runs on `Dispatchers.IO`; failures become `KitchenUiState.Error` instead of
  escaping the coroutine.
- The list is exposed as `StateFlow` and rendered with `collectAsStateWithLifecycle`, so
  a successful fetch recomposes and empty/error states are real.
- Loading happens once in the ViewModel's `init`; there is no effect keyed on the list,
  so recomposition cannot restart the request.
- The screen uses `vm`, and the list has stable keys for item identity.

In Tiffin itself the catalog is a bundled asset, so the repository reads
`assets/kitchens.json` on `Dispatchers.IO` and there is no API key at all.
