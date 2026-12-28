# ReelUnlock development

Use the existing checkout. The beta uses AndroidX Browser for Instagram, a separate local WebView rendering diagnostic, Room for the request library and DataStore for settings. Engagement and message association require user action. Browser cookies belong to the provider. Keep diagnostics free of URLs, credentials and message text. Build with SDK 35 and JDK 17 using ./gradlew testDebugUnitTest lintDebug assembleDebug. Exercise the README device checklist before claiming Instagram compatibility.
