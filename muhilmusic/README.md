# Muhil Music Android app

Muhil Music is the `:muhilmusic` Android module (package `com.muhil.music`) within this repository. The upstream Echo Music modules remain separate, with their original license and attribution intact.

## Build

- Install JDK 21, Android SDK platform 37.0 and build-tools 36.0.0.
- Set the Android SDK path in Android Studio or in `local.properties` (not committed).
- Build and run unit tests from the repository root:

```sh
bash gradlew :muhilmusic:assembleDebug :muhilmusic:testDebugUnitTest --configure-on-demand --max-workers=2 -Pkotlin.compiler.execution.strategy=in-process
```

The debug APK is written to `muhilmusic/build/outputs/apk/debug/`. A debug APK cannot update a copy signed with a different key. Preserve local app data before changing installations.

Firebase configuration is optional for guest mode. For email or phone authentication, configure the package in your own Firebase project, enable the relevant authentication provider, and register the actual signing certificate SHA fingerprints. A build alone does not establish that Firebase authentication works.

## Playback and library

- Open **Local MP3s** and grant audio permission to scan device audio files you own or are authorized to use. You can refresh the device library, browse albums/artists, favorite tracks, create/manage playlists, play all/shuffle, and select from the playback queue.
- The existing web catalog integration only advertises previews where the provider supplies a preview URL; this is not a full-track streaming or download service.
- Account, online provider availability, Bluetooth/notification controls and actual audio output must be validated on a compatible Android phone. Offline regression tests intentionally use fictional track metadata and do not request any copyrighted audio.

## Attribution

Built alongside Echo Music (GPL-3.0), whose original project files and notices are preserved. See the repository root LICENSE and README for upstream attribution.
