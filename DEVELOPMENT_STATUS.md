# Development status

Phase 1 implements onboarding, manual URL entry, the Android share receiver, URL validation, and a translucent sheet with an isolated Instagram WebView and session reset. The repository includes URL unit tests, a checksum-pinned Gradle distribution and an APK workflow.

Physical-device checks are pending. Follow the README checklist before starting Phase 2. Embedded sign-in, challenges, session persistence, Reel playback, manual engagement and return to Instagram remain hypotheses until tested. Discovery of an unsupported login path should trigger testing of the documented browser and work-profile alternatives.

CI runs tests, lint and APK assembly. See the Android build workflow for the branch-specific result and downloadable artifact.

GitHub Actions run 52315692832 passed `testDebugUnitTest`, `lintDebug` and `assembleDebug` and uploaded the debug APK and reports. Device installation and Instagram compatibility still need the phone checklist.

## Device feedback iteration

The initial APK displayed the Instagram logo followed by a blank surface on a phone. The same report found that Expand did not visibly change the sheet. The popup now drives Material 3's partial and expanded anchors, starts around half height, and has separate Compose and offline WebView test views. WebView reports loading, timeout, main-frame failure, TLS rejection and renderer exit. Retry replaces the WebView while preserving its app cookie store. The browser chooser provides a user-controlled fallback with its own session.

The report establishes the blank-screen symptom. The specific site or device cause remains unverified. A page frame can commit without rendering a usable login. The Instagram host restriction remains in place pending evidence of a specific required redirect. Repeat the README diagnostic steps on a phone before starting Phase 2.
