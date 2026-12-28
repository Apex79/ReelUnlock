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

## Session compatibility

WebView isolates cookies from native Instagram. Instagram can restrict embedded browsers or route challenges to unsupported domains. The app blocks off-domain navigation and leaves certificate validation enabled. The session indicator describes the web profile and relies on Instagram to show whether it is signed in.

A dedicated browser profile may provide a separate web session if the browser supports profiles. Custom Tabs generally share the selected browser's cookie store. A work profile can isolate a native Instagram installation, subject to device support and setup. Each alternative needs device testing and changes how users return to the original Instagram screen.

DM capture and conversation shortcuts are planned for Phase 3. Native Instagram notifications do not represent the separate WebView session.

### Isolate a blank popup

1. Tap **Test popup and WebView**. Verify the native text appears. Expand and Collapse should move the sheet between its near-full and half-height positions. Check drag, Back, and Close.
2. Tap **Show local WebView test**. Verify the white test page and its text. This check uses bundled HTML and works without internet.
3. Open Instagram sign-in. If the local page worked but Instagram goes blank, tap **Retry page** once. Record your Android version and any app-displayed HTTP or WebView code. An Instagram frame can commit successfully and still render a blank site.
4. Update the active Android System WebView or Chrome provider if available. If embedded sign-in still fails, tap **Blank page or sign-in trouble?** and **Choose browser**. Use a dedicated browser for the secondary account if you need isolation from an existing browser login. Return manually to ReelUnlock or Instagram after using the browser.

The browser handles its own login, cookies and Instagram redirects. ReelUnlock's **Disconnect web session** only clears the embedded session. The browser takes you out of the popup and will not transfer its login back into WebView.
