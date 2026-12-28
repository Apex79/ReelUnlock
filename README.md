# ReelUnlock

ReelUnlock opens shared Instagram Reels and posts in a separate Android web session. It is an independent project for Android 10 and newer.

## Install from GitHub Actions

1. Open [Android build](https://github.com/Apex79/ReelUnlock/actions/workflows/android-build.yml) while signed in to GitHub.
2. Select a successful run for the branch or pull request you want to test.
3. Scroll to **Artifacts** and download **ReelUnlock-debug**.
4. Extract the ZIP on your phone and tap **app-debug.apk**.
5. If prompted, allow installation from the app opening the APK, then install. You can revoke that permission afterward.

The artifact is debug-signed. A fresh CI runner can generate a different debug key, so successive APKs might require uninstalling before installation, which erases local app data. For stable updates, configure a dedicated signing key in GitHub Actions secrets later and retain the same application ID and signing certificate across releases. GitHub Actions artifact storage and runner minutes are subject to GitHub's applicable allowances.

## Build

Install JDK 17, Android SDK platform 35 and build-tools 35.0.0, then run:

```shell
./gradlew testDebugUnitTest lintDebug assembleDebug
```

The APK path is `app/build/outputs/apk/debug/app-debug.apk`.

## Test on a phone

- Open ReelUnlock and tap **Open Instagram sign-in**. Verify genuine Instagram login and any challenge or 2FA prompts.
- Close the app and reopen it. Verify the web session persists and your main Instagram account is unchanged.
- Share a Reel and a post from Instagram. Check that ReelUnlock appears in the chooser. Try pasting the same URLs in ReelUnlock. Try an invalid or lookalike URL and verify rejection.
- Check loading, error/retry, expansion, swipe, Close, Back and keyboard behavior. Verify dismissal returns to the previous Instagram screen when launched from the share menu.
- Verify the Reel plays. Use Instagram's interface to manually follow a creator and enter and submit a comment.
- Open the native Instagram app and confirm it still uses your main account. Disconnect in ReelUnlock and verify that the web session requires sign-in again.

## In-popup compatibility checks

ReelUnlock uses its own WebView cookie store. It keeps Instagram-controlled sign-in, Reels, profiles and engagement in the sheet. Secure frames can render inside that page without granting their hosts permission to take over the sheet. Unknown top-level destinations remain blocked. If Instagram supplies an explicit allowlisted HTTPS web destination in an Android app link, ReelUnlock can open it in the same sheet without opening the intent. Instagram may still decline embedded authentication or require an unsupported route.

1. Tap **Test popup and WebView → Show local WebView test**. Confirm the bundled page text renders.
2. Share a public Reel into ReelUnlock while signed out. Confirm that the page loads and note what happens when you tap **Continue on web**.
3. Use **Open Instagram sign-in**. Check Instagram-controlled login and any challenge or 2FA prompts. Close and reopen ReelUnlock and check whether the session survives.
4. Share a Reel again. From within the sheet, play it, open the creator profile, then manually follow and comment using Instagram's own controls.
5. If a step fails, tap **Navigation details** before retrying. Copy the last routes and WebView provider version. The report includes frame scope, block decisions, redirect flags where available, scheme, host and known route names. It omits query strings, fragments, account names in paths, Reel IDs and auth identifiers.

The screenshots from the previous APK identify a blocked main-frame navigation. That APK omitted the destination, so the exact route needs a new phone trace. If Instagram shows an explicit embedded-browser restriction, record the site message alongside the trace.

DM capture and conversation shortcuts are planned for Phase 3.
