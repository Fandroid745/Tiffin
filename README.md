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
- **Search, filters, photos, and maps.** Cut so the three-screen flow could be finished
  and verified rather than half-built.
- **UI automation.** Unit tests cover subscription transitions and JSON parsing. The
  three-launch, purchase, rotation, force-stop, empty, and error flows were verified
  manually on a physical device; there is no instrumentation test suite for them.

## Features

- **Kitchen catalog** — 12 Indian tiffin kitchens bundled in `app/src/main/assets/kitchens.json`.
- **Kitchen list** — Material 3 cards with cuisine, veg/non-veg badge, rating, and price.
  Includes loading, empty, and error states with retry.
- **Kitchen detail** — full kitchen information plus a gated weekly menu.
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
│   ├── components/              # Kitchen card and veg/non-veg badge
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
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## DataStore keys

| Key | Type | Purpose |
| --- | --- | --- |
| `launch_count` | `Int` | Number of app sessions |
| `has_purchased_trial` | `Boolean` | Whether the ₹1 trial was purchased |
| `purchase_timestamp` | `Long` | Time of purchase (epoch millis) |
| `activation_timestamp` | `Long` | `purchase_timestamp + 24h` (epoch millis) |
