# Development status

Phase 1 implements onboarding, manual URL entry, the Android share receiver, URL validation, and a translucent sheet with an isolated Instagram WebView and session reset. The repository includes URL unit tests, a checksum-pinned Gradle distribution and an APK workflow.

Physical-device checks are pending. Follow the README checklist before starting Phase 2. Embedded sign-in, challenges, session persistence, Reel playback, manual engagement and return to Instagram remain hypotheses until tested. Discovery of an unsupported login path should trigger testing of the documented browser and work-profile alternatives.

CI runs tests, lint and APK assembly. See the Android build workflow for the branch-specific result and downloadable artifact.

GitHub Actions run 52315692832 passed `testDebugUnitTest`, `lintDebug` and `assembleDebug` and uploaded the debug APK and reports. Device installation and Instagram compatibility still need the phone checklist.
