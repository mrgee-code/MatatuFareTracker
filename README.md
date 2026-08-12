# Matatu Fare Tracker

Crowd-sourced matatu fare tracking app. Users report fares they paid on a
route, and everyone sees the current average.

## Stack
- Kotlin 2.2.10, AGP 9.3.0, Compose BOM 2026.02.01 (matches your other projects)
- Jetpack Compose + Material3
- Firebase Auth + Firestore
- Navigation Compose

## Project structure
```
app/src/main/java/com/mrgeecode/matatufaretracker/
├── MainActivity.kt
├── navigation/NavGraph.kt          # Screen routes
├── data/
│   ├── model/                      # Route.kt, FareReport.kt
│   └── repository/FareRepository.kt
├── viewmodel/HomeViewModel.kt
└── ui/
    ├── theme/                      # Color.kt, Theme.kt, Type.kt
    └── screens/                    # HomeScreen, RouteDetailScreen, ReportFareScreen
```

## Setup steps
1. Open this folder in Android Studio.
2. In the [Firebase console](https://console.firebase.google.com), create a
   project, add an Android app with package name
   `com.mrgeecode.matatufaretracker`, and download `google-services.json`.
3. Drop `google-services.json` into `app/`. It's already gitignored.
4. In Firebase console, enable **Firestore** (start in test mode for dev)
   and enable **Authentication → Anonymous** sign-in (simplest way to let
   users submit reports without a signup flow).
5. Deploy the Firestore rules and Cloud Function (needed for push
   notifications — see "Push notifications" below).
6. Generate launcher icons: the manifest references `@mipmap/ic_launcher`,
   which isn't included here — use Android Studio's Image Asset Studio
   (right-click `res` → New → Image Asset) to generate one, or the build
   will fail on missing resources.
7. Sync Gradle and run.

## CRUD — fully wired

| Entity | Create | Read | Update | Delete |
|---|---|---|---|---|
| **Route** | `AddEditRouteScreen` → FAB on Home | `HomeScreen` (list), `RouteDetailScreen` (single) | `AddEditRouteScreen` (edit icon on Route Detail) | Delete icon on Route Detail, with confirmation dialog — also cascades to that route's fare reports |
| **FareReport** | FAB on Route Detail → `ReportFareScreen` | List on `RouteDetailScreen` | Edit icon per report row → `ReportFareScreen` (prefilled) | Delete icon per report row, with confirmation dialog |

Every write recalculates the route's `averageFare` from its current reports
(`FareRepository.recalculateAverageFare`), so the average always reflects
what's actually in Firestore — no stale cached numbers.

Anonymous auth (`AuthRepository.ensureSignedIn()`) runs once at app launch in
`MainActivity`, so every fare report is tagged with a real `userId` without
requiring a signup flow.

## Feature roadmap — what's built

### 1. Fare trend chart + hike/drop detection ✅
`RouteDetailScreen` shows a Canvas-drawn bar chart of recent fares (oldest →
newest, dashed line marks the average) plus a badge reading "Hiked +18%" or
"Down 12%" when the last 3 reports run meaningfully above/below the
historical average. Logic lives in `util/FareTrendUtils.kt`
(`detectFareHike`, threshold currently 15%, easy to tune). No charting
library — plain `Canvas`, no new dependency. Report rows also show relative
time ("5m ago", "2d ago") via `relativeTime()`.

### 2. Favorites + push notifications ✅
- Star icon on Home route cards and the Route Detail toolbar toggles a
  favorite, persisted to `users/{userId}.favoriteRouteIds`
  (`UserRepository.setFavorite`).
- A "Favorites only" filter chip on Home shows just your saved routes.
- Favoriting subscribes the device to an FCM topic `route_<routeId>`
  (unfavoriting unsubscribes) — see `HomeViewModel.toggleFavorite` /
  `RouteDetailViewModel.toggleFavorite`.
- **`functions/index.js`** is a Cloud Function that fires on every new
  `fareReports/{reportId}` doc and publishes a notification to that route's
  topic. This is the one piece that needs actual deployment (Blaze plan
  required — Firestore triggers aren't on the free Spark plan):
  ```
  cd functions && npm install
  firebase deploy --only functions,firestore:rules
  ```
- `notification/FareTrackerMessagingService.kt` receives the push on-device
  and shows it (channel: "Fare updates"). `MainActivity` requests the
  Android 13+ `POST_NOTIFICATIONS` runtime permission on first launch.
- **Not built**: an in-app notification history/inbox — pushes only show as
  system notifications right now.

### 3. SACCO field + directory ✅
- `Route` gained a `saccoName` field, editable in `AddEditRouteScreen`.
- **Simplification**: SACCOs aren't a separate Firestore collection — a
  `SaccoDirectoryScreen` derives the list by grouping loaded routes on
  `saccoName` (`SaccoDirectoryViewModel`). Tapping a SACCO opens
  `SaccoRoutesScreen`, filtered to that operator's routes. This keeps the
  data model to one write path (the route form) but means a SACCO with zero
  routes simply doesn't appear — there's no way to pre-register a SACCO with
  no routes yet. If that matters later, promote `saccoName` to a real
  `saccos/{saccoId}` collection with routes referencing `saccoId`.

### 4. Trust score / outlier filtering ✅
- `users/{userId}.reportCount` increments (via Firestore transaction) every
  time that user submits a fare report (`UserRepository.incrementReportCount`).
- Each `FareReport` snapshots the reporter's count at submit time
  (`reporterReportCount`) — a small denormalization that avoids a join just
  to show a "Trusted reporter" badge (✓ icon, threshold 5 reports,
  `TRUSTED_REPORTER_THRESHOLD` in `UserProfile.kt`).
- `FareRepository.filterOutliers` drops fares more than 3 median-absolute-
  deviations (MAD) from the median before averaging, so one joke "5000"
  entry can't skew the number the way a plain mean would. Falls back to the
  unfiltered list when there's too little data (<4 reports) or all values
  are identical.
- **Not built**: actually weighting the average by trust score (a "Trusted"
  reporter's fare counting for more than a brand-new account's). Right now
  trust only affects the badge, not the math — reasonable next step once
  there's enough real data to tell if it's needed.

### 5. Multi-leg trip planner ✅
- `TripPlannerScreen` (reachable from the Home top bar) takes a From/To pair
  and calls `TripPlannerViewModel.findTrip`.
- `TripPlannerViewModel.planTrip` does a breadth-first search treating each
  `Route` as a graph edge (origin → destination), chaining up to 3 legs to
  connect From to To, summing `averageFare` across legs for an estimated
  total.
- Matching is substring/case-insensitive ("Town" matches "Nairobi Town
  Stage"), so it's forgiving of how people actually type place names.
- **Simplification**: finds *a* shortest-hop path, not the cheapest one —
  if two 2-leg routes both connect From to To, it returns whichever the BFS
  reaches first, not necessarily the lower-fare one. Fine for a first
  version; worth revisiting (Dijkstra-style cheapest-path) once there's
  enough route density for it to matter.

### 6. Splash screen + onboarding ✅
- **Splash screen** uses the official `androidx.core:core-splashscreen`
  library rather than a hand-rolled Compose screen — this gives you the
  system-native splash (shows instantly on cold start, before your process
  even finishes initializing) instead of a screen that only appears once
  Compose is already running. Configured in `res/values/themes.xml`
  (`Theme.MatatuFareTracker.Splash` — yellow background, bus icon,
  `postSplashScreenTheme` hands off to the real app theme automatically).
  `MainActivity.installSplashScreen()` is called before `super.onCreate()`,
  per the API's contract.
- **Onboarding** is a 3-page swipeable intro (`OnboardingScreen.kt`, built on
  Compose foundation's `HorizontalPager` — no new dependency) covering the
  app's three main value props: crowd-reported fares, hike detection, and
  the trip planner. "Skip" and "Get started" both mark onboarding complete.
- Shown once: `OnboardingPreferences` (plain `SharedPreferences`, deliberately
  not DataStore — it's a single boolean read once at startup, so DataStore's
  async Flow API would be overkill) tracks whether onboarding's been seen.
  `MainActivity` reads this synchronously before `setContent`, so the nav
  graph's start destination is decided before the first frame — no
  Home-then-Onboarding flash.
- **Not built**: a way to re-trigger onboarding from Settings (e.g. "Show
  intro again") — currently one-and-done per install. Easy to add later:
  call `OnboardingPreferences(context).setHasSeenOnboarding(false)` and
  navigate to `Screen.Onboarding.route`.

### Still worth adding later
- Optimistic UI updates instead of full reload after each write
- Rules-based validation (e.g. reject absurd fare amounts) in Firestore Security Rules, not just client-side
- Weighting the fare average by trust score, not just badging it
- Cheapest-path (not just shortest-hop) trip planning

## Firestore structure
```
routes/{routeId}
  origin: String
  destination: String
  stageName: String
  saccoName: String
  averageFare: Number
  lastUpdated: Timestamp

fareReports/{reportId}
  routeId: String
  userId: String
  amount: Number
  timeOfDay: String
  note: String
  reporterReportCount: Number   // trust-score snapshot at submit time
  createdAt: Timestamp

users/{userId}
  reportCount: Number
  favoriteRouteIds: String[]
```

## Firestore rules & Cloud Function
`firestore.rules` (deployed via `firebase.json`) covers all three
collections above, including that a user can only edit their own profile.
`functions/index.js` is the push-notification trigger described in the
"Favorites + push notifications" section — deploy both together:
```
firebase deploy --only functions,firestore:rules
```
