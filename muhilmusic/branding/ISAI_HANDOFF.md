# Isai – v1.1.0 handoff

## Confirmed scope
- Display name: Isai (not Muhil Music), with a new original midnight-and-gold soundwave/play icon.
- Authentication required before entering the app. No guest route or guest button.
- Firebase email/password registration, login, password reset and existing authenticated sessions remain supported.
- Apply glass-inspired styling to login, home cards, search, player controls and settings.
- Check audio controls and background playback; only authorized local music or official preview links.
- Keep package `com.muhil.music`, Firebase registration/project, Room database and existing playback/catalog integration intact. Do not change billing or enable SMS by default.

## Design
The logo combines two audio-meter bars and a forward play triangle, inside a midnight tile with a subtle record ring. Source: `isai-logo.svg`. Reproducible Android PNG generator: `../../scripts/generate_isai_icon.py`. The 512px in-app logo, all ten launcher PNGs, native splash and app label use this identity. Use subtle glass-inspired translucent panels, a midnight-to-navy backdrop, bright readable text and restrained gold accents. Avoid costly blur effects across scrolling rows. This is a lightweight glass-style implementation, not a true live backdrop blur.

## Session boundary
The root navigation host observes Firebase auth state. A signed-out session defines only authentication destinations. A signed-in session defines only the app destinations. A fresh controller/graph on auth transitions prevents back-navigation from exposing protected screens. The media session also refuses new sessions without an authenticated user and clears playback when authentication is lost. Local music data stays on-device and remains device-scoped; this release does not represent account-isolated or cloud-synced playlists.

## Test checklist
- Clean install: native splash shows Isai, then email login; no guest affordance.
- Invalid credentials stay on login; successful email login or signup enters Home.
- Back from Home cannot open login/register; saved login survives process recreation.
- Sign-out stops current music, clears the protected stack, then returns to login; Android Back cannot reopen the library. Missing Firebase configuration never grants access.
- Confirm local library/playlist/player/search behavior on a phone with authorized audio. Verify reset email delivery using a test email you control.
- Run `./gradlew :muhilmusic:assembleDebug :muhilmusic:testDebugUnitTest --configure-on-demand` with JDK 21 and Android SDK 37.0. CI retrieves the existing repository secret privately.
- Do not merge the new design branch until reviewed. Keep main's verified v1.0.1 APK available as a fallback.

## Codex follow-up
Start from the Isai change branch. Inspect only the changed module and its existing tests; plan all new requirements before editing. If the user requests more UI/feature changes, make them in focused increments, avoid republishing the Firebase configuration, test each change, and distinguish live services from physical-device testing.

## Next implementation progress
Profile onboarding and edits are stored privately on-device per Firebase UID. The active preview source was removed; local audio-file search and playback are full-track only, and legacy preview rows are filtered without deletion. Home uses actual artist metadata for suggestions; language and actor preferences are not invented as track metadata. A device-dependent native audio-session equalizer is available in the player, and data saver defaults to cached lyrics only. No licensed online catalog is configured. CI and physical audio validation are required.
