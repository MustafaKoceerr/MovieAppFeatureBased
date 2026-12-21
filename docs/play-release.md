# Google Play release notes

What is already handled in the app for Google Play's policies, the answers to give in Play Console,
and what still has to be done outside the code. The store listing texts (name, description) are
not covered here. The graphics are in `fastlane/metadata/android/en-US/images/`: the 512 px icon,
the feature graphic and six screenshots each for phone, 7-inch and 10-inch tablets. They are
generated from the raw emulator captures by `fastlane/design/make_store.py` (the icon by
`make_icon.py` and `render_icon.sh`); `preview.html` in that folder shows them all.

## 1. Already in the app

| Requirement | Where |
|---|---|
| Privacy policy, reachable from inside the app | Settings → About → Privacy policy; text in `docs/privacy-policy.md` |
| Users can delete their data from inside the app | Settings → Your data → Delete my data (`DELETE /v1/account`, then local copies) |
| TMDB attribution | Settings → About |
| JustWatch attribution for watch provider data | Details → Where to watch |
| No ads, no analytics, no tracking SDKs | nothing to declare |
| Permissions: `INTERNET`, and `POST_NOTIFICATIONS` asked only when the user turns notifications on | `AndroidManifest.xml`, Settings → Notifications |
| Sign-in is optional; every screen works without it | Settings → Account |
| Device backup limited to preferences (theme, language, account token) | `res/xml/backup_rules.xml`, `res/xml/data_extraction_rules.xml` |
| Target API level | `targetSdk = 36` |
| Code shrinking for release | R8 on, checked by `scripts/check-r8-release.sh` |
| HTTPS only | cleartext traffic is off by default; `BACKEND_URL` must be an `https://` address |

## 2. Play Console: Data safety form

These answers describe the app **with the real backend switched on**. Check them against what the
backend actually logs before submitting.

- **Does your app collect or share any of the required user data types?** Yes.
- **Is all of the user data collected by your app encrypted in transit?** Yes.
- **Do you provide a way for users to request that their data is deleted?** Yes (in the app, and by
  writing to the contact address in the privacy policy).

Data types:

| Data type | Collected | Shared | Processed ephemerally | Required | Purpose |
|---|---|---|---|---|---|
| Personal info → **User IDs** (the account token; the Google account id if the user signs in) | Yes | No | No | Required | App functionality |
| Personal info → **Email address** (only if the user signs in with Google) | Yes | No | No | Optional | App functionality, Account management |
| Personal info → **Name** (only if the user signs in with Google) | Yes | No | No | Optional | App functionality, Account management |
| App activity → **Other actions** (watchlist, watched, likes, watched episodes) | Yes | No | No | Required | App functionality, Personalization |
| App activity → **In-app search history** (the text typed in Search) | Yes | No | Yes | Required | App functionality |

Note on search: the text typed in Search goes to our server, which passes it to TMDB without the
user's IP address or account and does not store it; the backend's request log leaves query strings
out. Play counts data that leaves the device as collected even when it is only processed in
memory, so declare it as collected and **processed ephemerally**, not shared (what reaches TMDB
cannot be tied to a person). Check that the reverse proxy in front of the server does not write
query strings to an access log either.

Not collected: address, phone, location, contacts, photos, files, financial info,
health, messages, device or advertising IDs, crash logs, diagnostics.

## 3. Play Console: other declarations

- **Ads:** No.
- **App access:** all functionality is available without special access (sign-in is optional).
- **Target audience:** 13 and over. The app shows movie and TV metadata that can include titles for
  adults; do not select age groups under 13.
- **Content rating questionnaire:** reference / entertainment catalogue, no user-generated content,
  no user-to-user communication, no purchases.
- **Account deletion (Data deletion section):** the form asks for a web link where deletion can be
  requested. See 4.3.
- **Government / financial / health / news:** No.

## 4. Still to do outside the code

1. **Backend.** Build it from `docs/api-contract.md` and serve it over HTTPS. Then set
   `BACKEND_URL` in `local.properties`. Until then the release build runs on the in-app fake
   backend, which keeps lists on the device only; do not publish in that state, because the privacy
   policy and the Settings text describe the server.
2. **Privacy policy.**
   - The contact address in `docs/privacy-policy.md` is set (kocerlabs@gmail.com) and so is the address of the
     account deletion page in its section 4.
   - It is linked from the app as the file on GitHub (`PRIVACY_POLICY_URL` in
     `feature/settings/presentation/screen/SettingsRoute.kt`). That works for Play as long as the
     repository stays public. If you host it on your own domain, change that constant.
   - Enter the same URL in Play Console → App content → Privacy policy.
3. **Web page for data deletion.** Play asks for a URL: give `https://moviecompass-api.mustafakoceerr.com/account/delete`.
   The backend serves it; it deletes the account after Google sign-in and tells users who never
   signed in to use "Settings → Delete my data". Put the same address in `docs/privacy-policy.md`
   (section 4).
4. **TMDB.**
   - The free API key is for non-commercial use. Ads or paid features need a commercial agreement.
   - No TMDB key is compiled into a build that has `BACKEND_URL`; the server's proxy holds it. The
     key that was in earlier builds should be replaced on the server and revoked at TMDB.
   - TMDB asks that their logo be used for attribution where practical. The Settings text is the
     required wording; adding the logo is optional.
5. **App identity.** The name is "MovieCompass" and the application id is
   `com.mustafakoceerr.moviecompass` (debug builds add `.debug`). The id cannot be changed after
   the first upload. Use it when creating the Android OAuth client (section 5).
6. **Signing and versions.** Create an upload key once and keep a copy of the file and its
   passwords somewhere safe:
   `keytool -genkeypair -v -keystore ~/keys/moviecompass-upload.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000`.
   Then add four lines to `local.properties` (not committed): `RELEASE_STORE_FILE` (absolute path),
   `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`. `./gradlew :app:bundleRelease`
   then writes the signed bundle to `app/build/outputs/bundle/release/app-release.aab`; without
   those lines the release build stays unsigned. Enrol in Play App Signing and raise `versionCode`
   for every upload.
7. **Testing track.** New personal developer accounts must run a closed test with at least 12
   testers for 14 days before production access can be requested.

## 5. Google sign-in: the one thing only you can create

The code is in the app and the backend; it stays hidden until two values exist.

1. In Google Cloud Console create an OAuth consent screen and two OAuth client ids in the same
   project: one of type **Web application** and one of type **Android** (package name of the
   release build, SHA-1 of the signing key; with Play App Signing add the SHA-1 Play shows too. For
   debug builds add a second Android client for the `.debug` package with the debug keystore's SHA-1).
2. Put the **web** client id in the app's `local.properties` as `GOOGLE_WEB_CLIENT_ID=…` and on the
   server as `GOOGLE_CLIENT_ID=…`. The Android client id is not used in code; Google only needs it
   to exist.
3. Try it on a device: Settings → Account → Sign in with Google, then reinstall the app and sign in
   again; the lists must come back. Also open `https://moviecompass-api.mustafakoceerr.com/account/delete` in a browser and
   delete a test account. The app flow was run on an emulator with the debug build on
   21 December 2026; the release build (its own Android client and SHA-1) and the web page (needs
   the server's address under "Authorized JavaScript origins" of the web client) were not.
4. A missing or wrong Android client shows up in logcat as `[16] Account reauth failed` and the
   Google dialog closes without an error on screen.
