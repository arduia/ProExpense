# Google sign-in: setup and phone check

The card "Set up with Google Drive" and the sign-in row of Your account appear only when the build has an OAuth client ID. Without one the app works as before and shows neither.

## Setup, once

1. In Google Cloud Console create a project and enable the **Google Drive API**.
2. Fill in the OAuth consent screen. Scopes: `openid`, `email`, `profile` and `.../auth/drive.appdata`. While it is in testing, add your test accounts.
3. Create an **Android** client ID for each package you build, with its signing SHA-1 (`./gradlew :app:signingReport`): `com.arduia.expense.dev` for the development build, and the release package.
4. Create a **Web application** client ID in the same project. This is the one the app needs.
5. Put it in `local.properties` (not committed) or in the environment:

```
GOOGLE_WEB_CLIENT_ID=<number>-<text>.apps.googleusercontent.com
```

A client ID is not a password, but it belongs to one project, so it is not in this public repository.

## The card does not show

1. The build has no client ID. Gradle then prints "Google sign-in is hidden in this build". Set it as in step 5, **build again** and reinstall.
2. The phone or emulator has no Google Play services, or an outdated one. Use an emulator image with "Google Play".
3. The APK comes from GitHub ("Build APK"). Add the ID as a repository **variable** named `GOOGLE_WEB_CLIENT_ID` (Settings → Secrets and variables → Actions → Variables). An APK from GitHub is signed with that machine's debug key, not yours, and the key can change. If the card shows but sign-in fails, register the SHA-1 of that APK (`apksigner verify --print-certs app.apk`) as in step 3.

## Sign-in is refused

"Couldn’t sign in" right after choosing an account usually means that Google answered `[16] Account reauth failed`. It reports this as a cancel, although nobody closed the window, and it gives the same answer when the phone cannot reach Google. On the first phone we tested, that was the cause: `adb logcat` showed `ERR_NAME_NOT_RESOLVED` and `[7] Network error` just before it. Check in this order:

1. The phone reaches Google: turn off any VPN or DNS app (such as 1.1.1.1), set Private DNS to Off or Automatic, restart the phone, and check that the Play Store loads.
2. The SHA-1 of the **installed** APK and its package name match an Android client ID in the same project as the web client ID (`apksigner verify --print-certs app.apk`).
3. `GOOGLE_WEB_CLIENT_ID` is the **Web application** client ID, not the Android one.
4. The account is a test user on the consent screen and works on the phone. Try a second account, and update Google Play services.

## Phone check

Use a phone with Google Play services and a test account.

| # | Do | Expect |
|---|----|--------|
| 1 | Fresh install, profile step, card, Continue, allow Drive | Name and photo; "Looking…" then "Google Drive is on" |
| 2 | Same with both switches off | No Drive window; "nothing kept in Google Drive" |
| 3 | Close Google's sign-in window | Back on the sheet, no error |
| 4 | Decline Drive, or leave its box unticked | "Signed in, without Google Drive"; Turn on asks again |
| 5 | Turn the phone while Google's window is open | No crash; the card settles |
| 6 | Two Google accounts on the phone, sign in with the second | Drive's window names the second account |
| 7 | Start tracking, then install on a second phone and sign in | "Bringing your records back…", then "Your data is back" with name, picture, currency and records |
| 8 | Change the name after more than one hour | Saved without a window |
| 9 | Remove the app's access at myaccount.google.com, then change the name | "Drive access is needed" in Your account; no window by itself |
| 10 | Flight mode, change the name, flight mode off | "Couldn’t reach Google Drive", then on again |
| 11 | More → Your account → Sign out | "Everything is saved"; after signing out Your account says "Anonymous". The records are gone from the phone unless removing was turned off, and come back after signing in again |
| 12 | Signed in with the profile only: More → Google Drive, turn Records on | No sign-in window; the first sync starts |
| 13 | Signed out: More → Google Drive, Continue with both on | One sign-in and one Drive window; both start |
| 14 | Sync now, and an automatic sync, more than one hour after signing in | Both work without a window |
| 15 | Remove the app's access at myaccount.google.com, then Sync now | "Drive access is needed"; Allow access opens Google's window, then it syncs |
| 16 | Decline Drive when turning Records on | Records stay off; the profile copy is unchanged |
| 17 | Choose a photo taken upright and one taken sideways, move and resize the square | The picture is the part inside the square |
| 18 | Update from a version that synced records with automatic off | Automatic is still off |

Before a release: Google's brand verification for the consent screen, and the privacy policy and Play data-safety form must mention the optional profile copy.
