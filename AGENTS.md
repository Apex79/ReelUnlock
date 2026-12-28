# ReelUnlock development

Use the existing checkout. Phase 1 uses two Compose activities. MainActivity handles onboarding and paste. ReelActivity hosts the Instagram website in a translucent Material 3 sheet. Both use the app's WebView profile, which is separate from the native Instagram app's storage.

Keep authentication on Instagram's website. Never capture credentials, extract tokens or automate engagement. Preserve certificate validation and the HTTPS Instagram navigation allowlist. Treat session and integration behavior as unverified until checked on a phone.

Use JDK 17 and Android SDK 35. Run `./gradlew testDebugUnitTest lintDebug assembleDebug`. Keep DEVELOPMENT_STATUS.md aligned with actual test results. Evaluate the Phase 1 device checklist before adding persistence, keyword detection or DM collection.
