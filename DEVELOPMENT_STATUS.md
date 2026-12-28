# Beta status

## Implemented with automated checks

The CI suite checks share parsing, HTTPS validation, tracking normalization, keyword extraction, redacted WebView diagnostics, notification link extraction, browser version classification, Room persistence and duplicate handling, library filtering, and timestamp/status behavior. The Android build workflow runs unit tests, lint and APK assembly for the current commit.

## Implemented and awaiting physical verification

Browser-backed Instagram login, adjustable tab sizing, tab menu keyword helper, manual following/commenting, return to the original app, persistent browser session, share receiver, Compose onboarding/dashboard/library/editor, screenshot OCR, clipboard, manual DM shortcuts, notification suggestions, theme selection, diagnostics and JSON transfer. Test these together with the README checklist.

## Unsupported or deferred

Browser providers control actual tab geometry and account state. Notification access cannot read DM history or determine the receiving account reliably. There is no comment injection, fabricated thread ID or automatic engagement. Requests remain usable offline. The previous embedded Instagram WebView is retired from the primary flow. Stable production signing and physical-device validation remain pending.

## 0.2.1-beta regression coverage

Android SEND action and MIME filtering, keyword detection outside shared links, ambiguous creator matches, preview replacement and confirmation are covered by regression tests. Check the standalone helper’s Back behavior, keyboard insets and dashboard review cards on a phone.

## 0.3.0-beta

The 0.2.1 phone test saw full-screen Chrome on Android 15 and no visible follow-up. The share entry now opens a native preparation sheet and keeps the caller alive for a separate return decision. Regression tests target SEND through the Compose activity, recreation, tab extras, fallback routing and Room changes. Real Chrome geometry, toolbar visibility, Instagram, OCR and return to the originating app still require a phone.
