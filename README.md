# Movie Discovery App

[![Kotlin](https://img.shields.io/badge/Kotlin-2.1.0-blue.svg)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-BOM%202025.06.01-green.svg)](https://developer.android.com/jetpack/compose)

An Android app for browsing and searching movies from TMDB. Home and list screens work offline: Room is the source of truth and Paging 3 fills it from the network.

I built it to practise Google's architecture guidance on something bigger than a sample. It started as an 11-module MVI project. That was too much structure for an app this size, so I rewrote it as plain MVVM with three modules and features separated by package.

[Demo video](https://youtu.be/STPagjB_6XI?si=-vNI7OGCxxwJbAn3) · [APK (v1.0.0)](https://github.com/MustafaKoceerr/MovieAppFeatureBased/releases/tag/v1.0.0) · [Technical details](DETAILS.md)

## Screens

<table>
  <tr>
    <th>Home</th>
    <th>List</th>
    <th>Details</th>
    <th>Search</th>
  </tr>
  <tr>
    <td><img src="assets/home_light_1.jpg" height="400"/></td>
    <td><img src="assets/list_light_1.jpg" height="400"/></td>
    <td><img src="assets/details_light_1.jpg" height="400"/></td>
    <td><img src="assets/search_light_1.jpg" height="400"/></td>
  </tr>
  <tr>
    <td><img src="assets/home_dark_1.jpg" height="400"/></td>
    <td><img src="assets/list_dark_1.jpg" height="400"/></td>
    <td><img src="assets/details_dark_1.jpg" height="400"/></td>
    <td><img src="assets/search_dark_1.jpg" height="400"/></td>
  </tr>
</table>

<table>
  <tr>
    <th>Details</th>
    <th>List</th>
    <th>Search</th>
  </tr>
  <tr>
    <td><img src="https://github.com/user-attachments/assets/67cae3d1-e0cb-4e41-b3c5-799423076095" height="400"/></td>
    <td><img src="https://github.com/user-attachments/assets/86b4563e-dba7-4fb0-8852-6401bcfc8751" height="400"/></td>
    <td><img src="https://github.com/user-attachments/assets/39ddbe84-a505-4cce-a123-0bdfc7aeff08" height="400"/></td>
  </tr>
</table>

More screenshots (settings, auth, error and share screens) are in [`assets/`](assets).

## What it does

- Movies by category: popular, now playing, top rated, upcoming
- Search for movies, series and actors, with pagination
- Home and list screens load from the local cache first and work offline
- TMDB login through the web approval flow; the session is kept between launches
- Light, dark and system themes, and in-app language switching that also changes the API language
- Shimmer placeholders while network data loads

## How it is built

- **One ViewModel per screen**, each exposing a single `StateFlow<UiState>`. User actions are plain ViewModel functions.
- **One-shot events** (navigate, open the browser, restart) are part of the state and consumed by the route, so they can't be lost.
- **Stateless screens.** A `Route` composable connects the ViewModel and navigation; the `Screen` composable only renders.
- **Type-safe navigation** with `@Serializable` routes. Screens get navigation lambdas, not a `NavController`.
- **Offline-first lists.** Room is the source of truth, and a Paging 3 `RemoteMediator` fills it.
- **Use cases only where there is real logic**, such as combining the home categories. Otherwise the ViewModel calls the repository directly.
- **One error type.** `AppException` is mapped to UI by `core-ui`.
- **Language and API key as OkHttp interceptors.** Secrets are redacted from debug logs.

```
app/                      Application, MainActivity, NavHost, all features, AppDatabase
  └─ feature/
       splash/  auth/  home/  list/  details/  search/  settings/
       movies/            (shared by the movie screens: API, DTOs, entities, mappers, models)
core-data/                Resource/AppException, network, DataStore preferences, Room/Paging base classes
core-ui/                  Theme, shared Compose components, error UI
```

Inside a feature the code is split by layer only where it helps:

```
feature/details/
  data/repository/        MovieDetailsRepository
  presentation/
    screen/               MovieDetailsRoute, MovieDetailsScreen
    viewmodel/            MovieDetailsViewModel + MovieDetailsUiState
    components/           screen-specific composables
```

## Tests

- Unit tests for every ViewModel, repository and mapper, and for the network helpers (coroutines-test, Turbine, Mockito, paging-testing)
- Compose UI tests for the main screens. They run on the JVM with Robolectric, so no emulator is needed.

## Libraries

Kotlin 2.1.0 · Jetpack Compose (BOM 2025.06.01) · Hilt 2.56.2 · Room 2.6.1 · Retrofit 2.11.0 · OkHttp 4.12.0 · Paging 3.2.1 · DataStore 1.1.7 · Coroutines 1.9.0 · Coil 3.2.0

## Running it

1. Get a TMDB API key and add it to `local.properties`:
   ```
   API_KEY=your_tmdb_api_key
   ```
   Without it the app builds but API calls fail.
2. Use a JDK between 17 and 23 for Gradle (Gradle 8.11 does not support newer JDKs). Android Studio's bundled JDK works.
3. Build and test:
   ```
   ./gradlew assembleDebug
   ./gradlew testDebugUnitTest
   ```
   Tests run with a fixed English locale (set in `app/build.gradle.kts`), so they behave the same on every machine.

   Release build (R8) sanity check:
   ```
   ./gradlew :app:assembleRelease
   scripts/check-r8-release.sh
   ```

## Not done

Profile screen, favorites and ratings for logged-in users, push notifications, and instrumented tests on a real device.
