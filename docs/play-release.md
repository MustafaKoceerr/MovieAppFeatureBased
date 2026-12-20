# Google Play release notes

What is already handled in the app for Google Play's policies, the answers to give in Play Console,
and what still has to be done outside the code. Store listing content (name, description,
screenshots, graphics) is not covered here.

## 1. Already in the app

| Requirement | Where |
|---|---|
| Privacy policy, reachable from inside the app | Settings → About → Privacy policy; text in `docs/privacy-policy.md` |
| Users can delete their data from inside the app | Settings → Your data → Delete my data (`DELETE /v1/account`, then local copies) |
| TMDB attribution | Settings → About |
| JustWatch attribution for watch provider data | Details → Where to watch |
| No ads, no analytics, no tracking SDKs | nothing to declare |
| Only permission: `INTERNET` | `AndroidManifest.xml` |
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
| Personal info → **User IDs** (the anonymous account token) | Yes | No | No | Required | App functionality |
| App activity → **Other actions** (watchlist, watched, likes, watched episodes) | Yes | No | No | Required | App functionality, Personalization |
| App activity → **In-app search history** | see note | see note | — | — | — |

Note on search: the text typed in Search is sent to TMDB to get results and is not stored by the
app or the backend. While the app calls TMDB directly this is data leaving the device to a third
party; the cautious answer is to declare **In-app search history** as *shared*, purpose *App
functionality*. Once the TMDB proxy of the contract (section 7) is in place and the proxy does not
log queries, this row can be dropped.

Not collected: name, email, address, phone, location, contacts, photos, files, financial info,
health, messages, device or advertising IDs, crash logs, diagnostics.

## 3. Play Console: other declarations

- **Ads:** No.
- **App access:** all functionality is available without special access (no login).
- **Target audience:** 13 and over. The app shows movie and TV metadata that can include titles for
  adults; do not select age groups under 13.
- **Content rating questionnaire:** reference / entertainment catalogue, no user-generated content,
  no user-to-user communication, no purchases.
- **Account deletion (Data deletion section):** the form asks for a web link where deletion can be
  requested. See 4.3.
- **Government / financial / health / news:** No.

## 4. Still to do outside the code

1. **Backend.** Build it from `docs/api-contract.md` and serve it over HTTPS. Then set
   `BACKEND_URL` in `app/build.gradle.kts`. Until then the release build runs on the in-app fake
   backend, which keeps lists on the device only; do not publish in that state, because the privacy
   policy and the Settings text describe the server.
2. **Privacy policy.**
   - Fill in the contact address in `docs/privacy-policy.md`.
   - It is linked from the app as the file on GitHub (`PRIVACY_POLICY_URL` in
     `feature/settings/presentation/screen/SettingsRoute.kt`). That works for Play as long as the
     repository stays public. If you host it on your own domain, change that constant.
   - Enter the same URL in Play Console → App content → Privacy policy.
3. **Web page for data deletion.** Play asks for a URL. With anonymous accounts a web form cannot
   identify a user, so a short page that explains "Settings → Delete my data" and gives the contact
   address is what can honestly be offered. Once Google sign-in exists, add a real web form (the
   contract's section 2.4 mentions it).
4. **TMDB.**
   - The free API key is for non-commercial use. Ads or paid features need a commercial agreement.
   - The key is compiled into the APK today. The TMDB proxy (contract section 7) removes it; doing
     that before the first public release is recommended.
   - TMDB asks that their logo be used for attribution where practical. The Settings text is the
     required wording; adding the logo is optional.
5. **App identity.** The name is still "Movie Discovery App" and the application id
   `com.mustafakocer.movieappfeaturebasedclean`. The id cannot be changed after the first upload,
   so decide both before creating the release.
6. **Signing and versions.** Create an upload key, enrol in Play App Signing, and raise
   `versionCode` for every upload. No signing config is committed, on purpose.
7. **Testing track.** New personal developer accounts must run a closed test with at least 12
   testers for 14 days before production access can be requested.

## 5. Planned features that need accounts you own

Both are in the contract but not in the app, because they cannot be built without files only you
can create.

- **New episode notifications** (contract section 6): a Firebase project, its
  `google-services.json` in `app/`, the Firebase Messaging dependency and the
  `POST_NOTIFICATIONS` permission with a runtime prompt on Android 13+. When added, the Data safety
  form gains **Device or other IDs** (the FCM token), purpose *App functionality*.
- **Google sign-in** (contract sections 2.2 and 2.3): an OAuth client id for the app's package name
  and signing certificate. When added, the Data safety form gains **Email address** and **Name**,
  and the privacy policy needs a paragraph on them.
