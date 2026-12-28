# ReelUnlock Android beta

Share an Instagram Reel or post to save a local request and open the creator’s page in a browser-powered tab. Track pending resources, copy comment keywords and keep the final links in a searchable library. Requires Android 10 or later.

## Install on a phone

Sign in to GitHub, open **Actions → Android build**, select a successful PR #1 run, and download **ReelUnlock-debug** under **Artifacts**. Extract the ZIP and tap **app-debug.apk**. Android may ask you to allow installation from the app opening the APK. Each runner can use a fresh debug signing key. If Android reports a signing conflict, export your existing beta library before uninstalling and installing again. Import the JSON afterward in Settings.

## Use the beta

1. Complete setup. Open Instagram in the browser tab and verify the intended secondary profile on Instagram itself. The tab shares browser cookies. Your main Instagram app has its own session. ReelUnlock cannot select a private Chrome profile or inspect whether you are signed in.
2. Share a Reel or post. **Saved in Library** confirms capture. Check the keyword, paste caption text, enter a word or select a screenshot. A bare link does not include a caption. Choose **Save only** to skip the browser, or **Copy keyword & open Reel** to copy and launch in one tap.
3. Check the browser profile. Follow, paste and submit manually. The pencil action or browser menu can reopen the editor where supported. Close the tab to see **Did you comment?** Add the creator and confirm **I commented · Waiting for DM**, or keep the existing status. Existing advanced requests stay in Library.
4. Optional message monitoring needs both the in-app switch and Android notification access. Only native Instagram message-category alerts with a single matching pending creator handle produce a local suggestion. Confirm the actual sender and account before marking the DM received. Hidden previews, different display names, grouped messages and browser-only DMs may yield no suggestion.
5. Open the creator profile, inbox, or a manually saved exact thread. Complete interactive steps in Instagram. Paste the resource HTTPS URL, select **RESOURCE_SAVED** and save. Use Library to search, filter, sort and favorite records.
6. Settings supports theme selection, diagnostics, erasing previews, clearing history and JSON export/import. Export omits message previews. Import validates the entire batch and adds missing URLs only. The exported file contains your notes and links. Choose a storage destination you trust. Deleting app data leaves browser cookies intact.

## Browser sizing

The share activity remains alive and launches the browser for a result. It attempts a Chrome Custom Tabs session and requests adjustable height at 78% of the current window. Providers can ignore that request. Unknown providers require explicit full-screen consent. Diagnostics reports a resize only if the browser supplies it. A missing callback leaves actual height unknown. Browser return cannot prove engagement.

## One-pass phone checklist

- Share a bare link and check Save only. Share it again with caption text and check Copy keyword & open Reel. Close without commenting and keep the status. Repeat with confirmation, then check Waiting for DM in Library.

- Complete setup, confirm the correct secondary profile, reopen the tab, and verify the native app still uses the main account.
- Share a Reel and post from Instagram. Check height, resize, keyboard, playback, dismissal and return to the originating screen. Share the same Reel with different tracking parameters and verify one record. Try an invalid pasted URL.
- Use the browser menu helper, caption detection, OCR and manual entry. Copy a keyword, return, manually follow/comment, and verify that closing the tab preserves the previous status.
- Save a creator and waiting status. With optional monitoring enabled, compare matching, ambiguous and unrelated notifications. Check the Needs attention section. Confirm a DM and verify it leaves that section. Erase an individual preview, then test clearing all previews. Repeat with monitoring off.
- Verify profile, inbox, saved thread, interactive DM buttons and opening a final resource. Confirm favorites, search, filters, persistence across restart and JSON round trip. Test theme changes and device rotation.
- Try a device/browser without recognized partial-tab support. Decline the fallback and verify the saved request survives.

## Development

Use JDK 17 and Android SDK 35. Run `./gradlew testDebugUnitTest lintDebug assembleDebug`. APK output is `app/build/outputs/apk/debug/app-debug.apk`. CI uploads test/lint reports and the APK. GitHub-hosted runner and artifact allowances depend on the repository plan. Debug APKs are for testing. Stable in-place updates require a securely backed-up signing key with the same application ID and certificate for successive versions.

The optional **Publish a debug-signed beta** workflow runs only on manual dispatch once available on the default branch. It reruns the same checks and attaches the tested APK to a GitHub prerelease.
