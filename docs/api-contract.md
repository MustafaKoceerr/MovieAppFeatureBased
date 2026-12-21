# Backend API contract

This document is the single source of truth for the backend the Android app talks to. It lists
every endpoint the app calls, what it sends and what it expects back. A backend that implements
this document works with the app without any other knowledge of the app's code.

Until that backend exists the app runs against an in-app fake (`FakeBackendApi`) that follows the
same rules. Setting `BACKEND_URL` in `local.properties` switches the app to the real server.

**Status column:** `app` = the app already calls it. `planned` = the app will call it in a later
step; the shape is fixed here so the backend can be built ahead.

## 1. Conventions

| Topic | Rule |
|---|---|
| Base URL | `https://<host>/` (placeholder until the domain is chosen). All paths below are relative to it. |
| Transport | HTTPS only. JSON, UTF-8. `Content-Type: application/json` on every request with a body. |
| Naming | JSON keys are `camelCase` in `/v1/**`. `/tmdb/**` returns TMDB's JSON untouched (`snake_case`). |
| Ids | A title is identified by the pair `(mediaType, id)`. `id` is the TMDB id (integer). The same id can exist as a movie and as a TV show. |
| `mediaType` | `"movie"` or `"tv"`. |
| Time | Unix epoch **milliseconds**, UTC, as a JSON number (for example `1766230000000`). |
| Dates | `"YYYY-MM-DD"` strings, as TMDB gives them. Empty or missing means unknown. |
| Language | Query parameter `language`, TMDB format (`en-US`, `tr-TR`, `de-DE`, `es-ES`, `fr-FR`, `it-IT`, `ru-RU`). Texts (titles, names, overviews) are returned in that language. Default `en-US`. |
| Images | The server returns TMDB image **paths** (`"/abc.jpg"`), never full URLs. The app builds the URL. |
| Unknown fields | The app ignores fields it does not know. The server must ignore unknown request fields. |
| Nulls | Every response field except `id` and `mediaType` may be `null` or missing; the app treats both the same. |

### 1.1 Authentication

Every endpoint except `POST /v1/auth/anonymous` requires

```
Authorization: Bearer <token>
```

The token is opaque to the app, long-lived, and is not refreshed. When the server answers `401`
the app throws its token away, calls `POST /v1/auth/anonymous` once and repeats the request.

### 1.2 Errors

Any non-2xx response has this body:

```json
{ "error": { "code": "not_found", "message": "Human readable text for logs" } }
```

The app only looks at the HTTP status; `code` and `message` are for logs.

| Status | When |
|---|---|
| 400 | Malformed body, unknown `mediaType`, invalid enum value |
| 401 | Missing, unknown or revoked token |
| 404 | Title does not exist on TMDB, or the path is wrong |
| 429 | Rate limit. Include `Retry-After` (seconds) |
| 502 | TMDB could not be reached |
| 5xx | Anything else on the server |

## 2. Account

### 2.1 `POST /v1/auth/anonymous` — status: app

Creates a new anonymous user. No headers, no body. Called once on the first request the app makes.

Response `200`:

```json
{
  "token": "b3f1c9d2e8a74c0f9a6d5e4c3b2a1908",
  "user": { "id": "u_8f3k2m", "anonymous": true }
}
```

### 2.2 `POST /v1/auth/google` — status: app

Links the current (anonymous) user to a Google account. If that Google account already has a user,
the two libraries are merged (for the same title the newer `updatedAt` wins, watched episodes are
unioned), the current token is moved to the surviving user and the anonymous user is deleted.

Request:

```json
{ "idToken": "<Google ID token from Credential Manager>" }
```

Response `200`: same shape as 2.1 with `"anonymous": false` plus `"email"` and `"name"` in `user`
(either may be `null`). `token` is the token the request was made with; the app stores whatever is
returned. Other devices signed in to the same Google account keep their own tokens.

| Status | When |
|---|---|
| 403 | The ID token is invalid, expired or made for another client id. Not `401`: that would make the app drop its session (1.1) |
| 409 | The current user is already linked to a different Google account (sign out first) |
| 503 | The server has no `GOOGLE_CLIENT_ID` configured |

After a `200` the app reloads the library (3.2), because it may now contain the titles of the
other device.

**Sign out** is `DELETE /v1/session` (2.5), after which the app forgets its token and clears its
local copies; the next call creates a new anonymous user.

### 2.3 `GET /v1/me` — status: app

Response `200`: `{ "user": { "id": "u_8f3k2m", "anonymous": false, "email": "a@b.c", "name": "A B" } }`

`email` and `name` are `null` for an anonymous user.

### 2.4 `DELETE /v1/account` — status: app

Deletes the user and everything stored about them (library, episodes, sessions). Response `204`.
Every token of that user stops working immediately. Google Play requires this to exist in the app
and on a web page: the backend serves `GET /account/delete`, a page that deletes the user after
Google sign-in. Users who never signed in with Google can only delete from inside the app.

### 2.5 `DELETE /v1/session` — status: app

Ends the session of the token the request was made with. The user, their library and the sessions
of their other devices stay. Response `204`; the token stops working immediately. The app calls
this when the user signs out and does not wait for it to succeed: when the server cannot be
reached the app signs out anyway and the session simply stays unused.

## 3. Library

The library is everything a user has saved about titles. One title has one state:

- `status`: `"watchlist"`, `"watched"` or `null`. Never both: marking a title watched takes it off
  the watchlist because the field is replaced.
- `reaction`: `"liked"`, `"disliked"` or `null`. Independent of `status`.

A title with `status = null`, `reaction = null` and no watched episode is **not stored**.

### 3.1 The `LibraryItem` object

```json
{
  "id": 1396,
  "mediaType": "tv",
  "title": "Breaking Bad",
  "posterPath": "/ztkUQFLlC19CCMYHW9o1zWhJRNq.jpg",
  "releaseYear": "2008",
  "voteAverage": 8.9,
  "status": "watchlist",
  "reaction": "liked",
  "updatedAt": 1766230000000,
  "progress": {
    "watchedEpisodes": 12,
    "totalEpisodes": 62,
    "nextSeason": 2,
    "nextEpisode": 6,
    "lastWatchedAt": 1766229000000
  }
}
```

- `title`, `posterPath`, `releaseYear`, `voteAverage` come from TMDB in the requested `language`.
  The app never sends them; the server looks them up by id (and should cache them).
- `releaseYear` is the first four characters of the movie's `release_date` or the show's
  `first_air_date`; `""` when unknown.
- `updatedAt` changes whenever `status`, `reaction` or a watched episode of the title changes.
- `progress` is `null` for movies and for shows without a watched episode. See section 4.

### 3.2 `GET /v1/library?language=tr-TR` — status: app

Returns the whole library. No pagination; the server may cap a library at 2000 titles.
Called when the app starts and when the "My List" tab opens; the app replaces its local copy with
the answer.

Response `200`:

```json
{ "items": [ { "id": 603, "mediaType": "movie", "title": "Matrix", "posterPath": "/f89.jpg",
               "releaseYear": "1999", "voteAverage": 8.2, "status": "watched", "reaction": "liked",
               "updatedAt": 1766230000000, "progress": null } ] }
```

Order does not matter; the app sorts by `updatedAt`, newest first.

### 3.3 `PUT /v1/library/{mediaType}/{id}?language=tr-TR` — status: app

Replaces the state of one title. Both fields are always sent.

Request:

```json
{ "status": "watched", "reaction": null }
```

Response `200`: the resulting `LibraryItem`. When the title ends up not stored (both fields `null`
and no watched episode) the server still answers `200` with `"status": null, "reaction": null`;
the app then removes it locally.

Server rules:

- `404` when TMDB does not know the title.
- For a TV show, setting `status` to `"watched"` does not mark its episodes.
- Idempotent: the same request twice gives the same result (`updatedAt` may change).

## 4. Episode tracking — status: app

Only seasons with `seasonNumber >= 1` count. Season 0 (specials) is never returned, never counted
and marking an episode of it is a `400`.

### 4.1 Rules the server applies

1. Marking an episode of a show whose `status` is `"watchlist"` sets `status` to `null` (the show
   is now "in progress").
2. When every episode of every season (>= 1) is watched, `status` becomes `"watched"`.
3. Unmarking an episode of a show whose `status` is `"watched"` sets `status` to `null`.
4. `progress.nextSeason` / `nextEpisode` is the first unwatched episode ordered by season, then
   episode. Both are `null` when everything is watched.
5. `totalEpisodes` is the sum of TMDB `episode_count` over seasons >= 1.

"Continue watching" in the app = library items with `progress != null`, `status != "watched"` and
`nextSeason != null`, newest `lastWatchedAt` first.

### 4.2 `GET /v1/library/tv/{id}/episodes`

Response `200`:

```json
{ "watched": [ { "season": 1, "episode": 1, "watchedAt": 1766200000000 },
               { "season": 1, "episode": 2, "watchedAt": 1766210000000 } ] }
```

### 4.3 `PUT /v1/library/tv/{id}/episodes?language=tr-TR`

Marks or unmarks any number of episodes in one call (one episode, or a whole season).

Request:

```json
{ "changes": [ { "season": 2, "episode": 5, "watched": true },
               { "season": 2, "episode": 6, "watched": true } ] }
```

Response `200`:

```json
{ "item": { "...": "LibraryItem, see 3.1" },
  "watched": [ { "season": 1, "episode": 1, "watchedAt": 1766200000000 } ] }
```

`watched` is the full list after the change. `400` when an episode does not exist on TMDB.

## 5. Personal home feed

### 5.1 `GET /v1/home?mediaType=movie&language=tr-TR&region=TR` — status: app

Returns the rows of the Discover screen for one media type, already personalised and de-duplicated.

Response `200`:

```json
{
  "rows": [
    { "kind": "for_you", "reference": null, "items": [ { "...": "TitleSummary" } ] },
    { "kind": "because_you_liked",
      "reference": { "id": 603, "mediaType": "movie", "title": "Matrix" },
      "items": [ { "...": "TitleSummary" } ] },
    { "kind": "trending", "reference": null, "items": [] }
  ]
}
```

`TitleSummary`:

```json
{ "id": 27205, "mediaType": "movie", "title": "Inception", "overview": "…",
  "posterPath": "/9gk.jpg", "releaseYear": "2010", "voteAverage": 8.4, "voteCount": 36000 }
```

Rules:

- `kind` is one of `for_you`, `because_you_liked`, `trending`, `popular`, `top_rated`,
  `now_playing`, `upcoming`, `on_the_air`. The app owns the row titles (7 languages) and builds
  them from `kind` and `reference.title`. An unknown `kind` is skipped by the app.
- A title appears **at most once** in the whole response.
- Titles the user has in the library with `status` `"watched"` or `"watchlist"`, with a watched
  episode, or with `reaction` `"disliked"`, are never returned.
- Rows with fewer than 5 items are left out. At most 20 items per row, at most 8 rows.
- Personal rows come first. The general rows the app can open a full list for ("View all") are
  `now_playing`, `popular`, `top_rated`, `upcoming` for movies and `on_the_air`, `popular`,
  `top_rated` for TV.
- `region` is the country of the device (ISO 3166-1, `US` when unknown).
- The app calls this when Discover opens, on pull-to-refresh and when the language changes, and
  keeps the last answer to show while offline.
- A user with an empty library gets no `for_you` / `because_you_liked` rows, only the general ones.
- Suggested source: TMDB `recommendations` for liked and watched titles, plus `discover` weighted
  by the genres of liked titles. How it is computed is up to the backend.

### 5.2 `GET /v1/upcoming?language=tr-TR&region=TR` — status: app

What is coming for this user: next episodes of shows that are in progress or on the watchlist, and
release dates of watchlist movies that are not out yet. From today, 60 days ahead, oldest first.

Response `200`:

```json
{ "items": [
  { "date": "2026-12-27", "id": 1396, "mediaType": "tv", "title": "Breaking Bad",
    "posterPath": "/zt.jpg", "episode": { "season": 6, "episode": 1, "name": "Pilot" } },
  { "date": "2027-01-15", "id": 9999, "mediaType": "movie", "title": "Some Movie",
    "posterPath": "/sm.jpg", "episode": null }
] }
```

## 6. Notifications

There is no push and no device registration. When the user turns notifications on, the app itself
calls `GET /v1/upcoming` (5.2) in the background every few hours during the day and shows one
notification for every item whose `date` is today. The
server has nothing to do for notifications beyond 5.2.

## 7. TMDB proxy — status: app

### 7.1 `GET /tmdb/3/{path}`

Forwards the request to `https://api.themoviedb.org/3/{path}` with the same query string, adds the
server's TMDB API key, and returns TMDB's body. Needs the session token like every other endpoint.
A build with `BACKEND_URL` sends all its TMDB requests here and has no TMDB key compiled in; poster
and backdrop images still come from TMDB's image server, which needs no key. The server caches
answers (TMDB allows up to 6 months) and applies a per-user rate limit.

Paths the app uses today:

- `movie/{category}`, `tv/{category}` with `page`
- `search/multi` with `query`, `page`
- `movie/{id}`, `tv/{id}` with `append_to_response=videos,watch/providers` and
  `include_video_language` (trailer button and "Where to watch"; TMDB requires the JustWatch
  attribution, which the app shows)
- `tv/{id}/season/{season_number}`

Every request carries `language`. Anything outside `GET` and outside this list may be rejected
with `404`.
