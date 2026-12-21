# MovieCompass

[![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-blue.svg)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-BOM%202026.12.00-green.svg)](https://developer.android.com/jetpack/compose)

An Android app for discovering movies and TV shows from TMDB and keeping track of them: a watchlist, what you have watched, and which episode is next. Your own data lives on the app's own backend. Category lists work offline: Room is the source of truth and Paging 3 fills it from the network.

I built it as my internship project at enoca in the summer of 2025. It started as an 11-module MVI project. That was too much structure for an app this size, so I rewrote it as plain MVVM with three modules and features separated by package.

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

More screenshots (settings, error and share screens) are in [`assets/`](assets).

## What it does

- Three tabs: Discover, My List and Search. No login needed: the app creates an anonymous account silently. Signing in with Google (optional, in Settings) keeps the lists across phones and reinstalls
- Discover rows come from the backend: personal ones first ("For you", "Because you liked X"), no title twice, nothing you already saved. Category lists (popular, top rated, now playing, upcoming, on the air) are paged
- Details for movies and TV shows: trailer, "Where to watch" (JustWatch data via TMDB), and watchlist / watched / like / dislike
- My List with tabs Watching, Watchlist, Watched and Upcoming; TV shows have an Episodes screen to mark episodes and show the next one
- Search for movies and TV shows (TMDB `search/multi`, people left out), with pagination
- Category lists and the last Discover feed load from the local cache first
- Light, dark and system themes, and in-app switching between 7 languages that also changes the API language
- A notification on the day a followed show has a new episode or a watchlist movie comes out (off by default; a WorkManager job asks the backend, no Firebase)
- Settings: account, notifications, theme, language, "Delete my data" and About (TMDB attribution, privacy policy link)
- Shimmer placeholders while network data loads

## How it is built

- **One ViewModel per screen**, each exposing a single `StateFlow<UiState>`. User actions are plain ViewModel functions.
- **One-shot events** (such as applying a new language, which recreates the activity) are part of the state and consumed by the route, so they can't be lost.
- **Stateless screens.** A `Route` composable connects the ViewModel and navigation; the `Screen` composable only renders.
- **Type-safe navigation** with `@Serializable` routes. Screens get navigation lambdas, not a `NavController`.
- **Offline-first lists.** Room is the source of truth, and a Paging 3 `RemoteMediator` fills it.
- **No use case classes.** The ViewModel calls the repository directly; the logic lives in repositories such as `HomeRepository` and `LibraryRepository`.
- **Own backend behind one interface.** `BackendApi` is the contract in `docs/api-contract.md`. `BackendSession` creates an anonymous account on the first call and remembers the Google account once the user signs in (Credential Manager; the server merges the libraries). `LibraryRepository` keeps the titles and watched episodes in Room (`library_titles`, `watched_episodes`).
- **One error type.** `AppException` is mapped to UI by `core-ui`.
- **Language and API key as OkHttp interceptors.** Secrets are redacted from debug logs.
- **Device country** comes from `DeviceRegion`, not `Locale.getDefault()`, because the app sets its own language without a country.

```
app/                      Application, MainActivity, NavHost, all features, AppDatabase
  └─ feature/
       home/  list/  details/  episodes/  search/  mylist/  settings/
       library/           (backend API, fake backend, session, library and account repositories)
       movies/            (shared by the movie and TV screens: API, DTOs, entities, mappers, models, nav graph)
core-data/                Resource/AppException, network, DataStore preferences, Room/Paging base classes
core-ui/                  Theme, shared Compose components, error UI
```

Inside a feature the code is split by layer only where it helps:

```
feature/details/
  data/repository/        TitleDetailsRepository
  presentation/
    screen/               TitleDetailsRoute, TitleDetailsScreen
    viewmodel/            TitleDetailsViewModel + TitleDetailsUiState
    components/           screen-specific composables
```

## Tests

- Unit tests for the ViewModels, repositories and mappers, and for the network helpers (coroutines-test, Turbine, Mockito, paging-testing)
- Compose UI tests for the main screens. They run on the JVM with Robolectric, so no emulator is needed.

## Libraries

Kotlin 2.4.21 · Jetpack Compose (BOM 2026.12.00) · Hilt 2.61 · Room 2.8.5 · Retrofit 3.0.0 · OkHttp 5.5.1 · Paging 3.5.3 · DataStore 1.3.0 · Coroutines 1.11.0 · Coil 3.7.0

## Running it

1. Without a server: get a TMDB API key and add a line `API_KEY=your_tmdb_api_key` to `local.properties` (not committed). The app then calls TMDB directly and keeps your lists in an in-app fake backend.
   With a server: add `BACKEND_URL=...` instead. TMDB is then reached through the server's proxy and no TMDB key is compiled into the app (`API_KEY` is ignored). Set it to a server that follows [`docs/api-contract.md`](docs/api-contract.md) to use a real one (`BACKEND_URL=http://10.0.2.2:3000/` reaches a server on your machine from the emulator; plain http works in debug builds only). Google sign-in also needs `GOOGLE_WEB_CLIENT_ID=<web OAuth client id>`, the same value as the server's `GOOGLE_CLIENT_ID`; without it the account section is hidden.
2. Use JDK 17 or newer for Gradle (AGP 9.5.3 needs at least 17; the project builds with JDK 21 and 25). Android Studio's bundled JDK works.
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

- Google sign-in was tried on an emulator with a debug build (sign in, reinstall, lists come back, sign out). The release build needs its own Android OAuth client, and the web account deletion page has not been opened in a browser yet (see `docs/play-release.md`, section 5)
- The backend is a separate project and is not deployed; without `BACKEND_URL` the app uses the in-app fake
- Writes need a connection; there is no offline queue
- Instrumented tests on a real device

Privacy policy: [`docs/privacy-policy.md`](docs/privacy-policy.md). Release steps: [`docs/play-release.md`](docs/play-release.md).
