# Tiffin

An Android app for browsing Indian tiffin kitchens and unlocking their full weekly
menus with a 24-hour trial. Built with Kotlin, Jetpack Compose, Navigation Compose,
Preferences DataStore, and Kotlinx Serialization.

## Features

- **Kitchen catalog** — 12 Indian tiffin kitchens bundled in `app/src/main/assets/kitchens.json`.
- **Kitchen list** — Material 3 cards with cuisine, veg/non-veg badge, rating, and price.
  Includes loading, empty, and error states with retry.
- **Kitchen detail** — full kitchen information plus a gated weekly menu.
- **Paywall** — explicit pricing disclosure, benefits, and a simulated ₹1 purchase.
- **Launch-aware paywall** — free users are routed to the paywall on their third app launch.
- **Analytics** — `kitchen_list_viewed`, `kitchen_selected`, `paywall_viewed`, and
  `trial_purchase_completed` are logged to Logcat under the `TiffinAnalytics` tag.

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
