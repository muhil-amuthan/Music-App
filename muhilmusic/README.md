# Isai Android app

Isai is the `:muhilmusic` Android module (package `com.muhil.music`) within this repository. The upstream Echo Music modules remain separate, with their original license and attribution intact.

## Build

- Install JDK 21, Android SDK platform 37.0 and build-tools 36.0.0.
- Set the Android SDK path in Android Studio or in `local.properties` (not committed).
- Build and run unit tests from the repository root:

```sh
bash gradlew :muhilmusic:assembleDebug :muhilmusic:testDebugUnitTest --configure-on-demand --max-workers=2 -Pkotlin.compiler.execution.strategy=in-process
```

The debug APK is written to `muhilmusic/build/outputs/apk/debug/`. A debug APK cannot update a copy signed with a different key. Preserve local app data before changing installations.

Firebase configuration is mandatory for using Isai. For local email authentication builds, download your own `google-services.json` from Firebase for package `com.muhil.music`, enable Email/Password, and place the file at `muhilmusic/google-services.json` (ignored by Git). The owner CI workflows use the repository Actions secret `MUHIL_MUSIC_GOOGLE_SERVICES_JSON_B64` and validate its project and app registration before building; fork builds without the secret remain locked at sign-in. Do not commit a service-account key or the owner config.

The app opens to sign-in or account creation for unauthenticated users. Only an authenticated account can enter the home/library/player navigation graph. Signing out removes the entire protected navigation stack. Email registration, sign-in and password reset are supported on the Spark plan. SMS phone authentication requires billing and is disabled by default; enable it only for an intentionally configured billing-enabled project, with the appropriate signing certificate fingerprints, by passing `-PenablePhoneAuth=true`. A build alone does not establish that on-device authentication works.

## Playback and library

- Open **Local MP3s** and grant audio permission to scan device audio files you own or are authorized to use. You can refresh the device library, browse albums/artists, favorite tracks, create/manage playlists, play all/shuffle, and select from the playback queue.
- This build searches and plays local full-length audio only. The old preview provider has been removed from the active catalog. Authorized online full-track licensing remains a separate integration. First-time onboarding stores preferences on-device under the signed-in Firebase UID; profiles are editable in Settings. Language and film actor choices are stored, but recommendations can only use actual track metadata.
- Account, online provider availability, Bluetooth/notification controls and actual audio output must be validated on a compatible Android phone. Offline regression tests intentionally use fictional track metadata and do not request any copyrighted audio.

## Attribution

Built alongside Echo Music (GPL-3.0), whose original project files and notices are preserved. See the repository root LICENSE and README for upstream attribution.
