# ReelUnlock Android beta

Share an Instagram Reel or post to save a local request and open the creator’s page in a browser-powered tab. Track pending resources, copy comment keywords and keep the final links in a searchable library. Requires Android 10 or later.

## Install on a phone

Sign in to GitHub, open **Actions → Android build**, select a successful PR #1 run, and download **ReelUnlock-debug** under **Artifacts**. Extract the ZIP and tap **app-debug.apk**. Android may ask you to allow installation from the app opening the APK. Each runner can use a fresh debug signing key. If Android reports a signing conflict, export your existing beta library before uninstalling and installing again. Import the JSON afterward in Settings.

## Use the beta

1. Complete setup. Open Instagram in the browser tab and verify the intended secondary profile on Instagram itself. The tab shares browser cookies. Your main Instagram app has its own session. ReelUnlock cannot select a private Chrome profile or inspect whether you are signed in.
2. Share a Reel or post, including caption text if available. The app normalizes the link and saves one record per post. Chrome with Custom Tabs support and a recognized version receives a resizable 78% height request. The browser, orientation and OEM control final presentation. For unrecognized providers the app offers a full-screen fallback with explicit consent. Cancel keeps the saved record.
3. In the browser overflow menu, choose **ReelUnlock keyword helper**. Alternatively open the record from the dashboard. Paste instructions, enter a keyword, or select a screenshot for on-device Latin-script text recognition. Choose a candidate and **Save and copy keyword**. Dismiss the keyboard and press Android Back once to return directly to the tab, paste into Instagram and submit manually. Closing the tab does not change the request status.
4. Set the creator handle and mark the request **WAITING_FOR_DM** when appropriate. Optional message monitoring needs both the in-app switch and Android notification access. Only native Instagram message-category alerts with a single matching pending creator handle produce a local suggestion. Confirm the actual sender and account before marking the DM received. Hidden previews, different display names, grouped messages and browser-only DMs may yield no suggestion.
5. Open the creator profile, inbox, or a manually saved exact thread. Complete interactive steps in Instagram. Paste the resource HTTPS URL, select **RESOURCE_SAVED** and save. Use Library to search, filter, sort and favorite records.
6. Settings supports theme selection, diagnostics, erasing previews, clearing history and JSON export/import. Export omits message previews. Import validates the entire batch and adds missing URLs only. The exported file contains your notes and links. Choose a storage destination you trust. Deleting app data leaves browser cookies intact.

## One-pass phone checklist

- Complete setup, confirm the correct secondary profile, reopen the tab, and verify the native app still uses the main account.
- Share a Reel and post from Instagram. Check height, resize, keyboard, playback, dismissal and return to the originating screen. Share the same Reel with different tracking parameters and verify one record. Try an invalid pasted URL.
- Use the browser menu helper, caption detection, OCR and manual entry. Copy a keyword, return, manually follow/comment, and verify that closing the tab preserves the previous status.
- Save a creator and waiting status. With optional monitoring enabled, compare matching, ambiguous and unrelated notifications. Check the Needs attention section. Confirm a DM and verify it leaves that section. Erase an individual preview, then test clearing all previews. Repeat with monitoring off.
- Verify profile, inbox, saved thread, interactive DM buttons and opening a final resource. Confirm favorites, search, filters, persistence across restart and JSON round trip. Test theme changes and device rotation.
- Try a device/browser without recognized partial-tab support. Decline the fallback and verify the saved request survives.

## Development

Use JDK 17 and Android SDK 35. Run `./gradlew testDebugUnitTest lintDebug assembleDebug`. APK output is `app/build/outputs/apk/debug/app-debug.apk`. CI uploads test/lint reports and the APK. GitHub-hosted runner and artifact allowances depend on the repository plan. Debug APKs are for testing. Stable in-place updates require a securely backed-up signing key with the same application ID and certificate for successive versions.

The optional **Publish a debug-signed beta** workflow runs only on manual dispatch once available on the default branch. It reruns the same checks and attaches the tested APK to a GitHub prerelease.
