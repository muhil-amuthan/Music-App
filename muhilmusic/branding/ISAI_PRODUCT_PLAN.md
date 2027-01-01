# Isai: product specification for the next Codex implementation
# Decision record — 1 January 2027

## Objective
Create a personal, audio-only music player with the polished, fast browsing experience of a modern music platform, a distinctive Isai brand, no ads introduced by Isai, and a low-data mode suitable for a student on a limited mobile plan. Full, authorized tracks only: never silently substitute a 30-second preview, video, or unauthorized stream.

## Baseline
- Android Kotlin/Jetpack Compose, Media3 ExoPlayer and MediaSessionService; Room local library, favorites, playlists, recently played and cached lyrics.
- Firebase email/password login on the existing Spark project. Keep the Android package `com.muhil.music` and private build configuration; do not enable paid SMS, billing, or third-party subscriptions without approval.
- Existing Isai UI branch already contains name, logo, glass-inspired styling and mandatory authentication changes. The original working main build is preserved.
- The current web source provides samples/previews, not licensed full tracks. Do not claim the current online catalog is full-length. A legitimate catalog source/entitlement is a prerequisite for online full-track delivery.

## User flow
1. **Launch**: Isai icon and native splash. If not signed in: email/password login, create account, forgot password. No guest entry.
2. **First successful sign-in**: one-time onboarding scoped to Firebase UID. Ask first name and last name; let user pick multiple languages (Tamil, Malayalam, Japanese, English, plus Other), favourite singers/artists, favourite actors/film artists, and optional genres/moods. Explain why choices improve suggestions. Names, languages and interests remain editable in Settings; singers/actors optional and clearable. Never infer sensitive traits or make choices mandatory beyond what is needed to continue.
3. **Home**: greet using chosen first name, personalized recommendations derived only from actual licensed/local metadata, recently played, favourite tracks, preferred artists/languages, playlists, and a clear local library entry. If no matches or no licensed catalog, show honest empty states and a device-audio import action.
4. **Search**: retain current easy-access floating search style. Use instant local indexed title/artist/album/film/genre lookup; only use remote search against a contracted provider with permission and actual entitlement. Shortcut suggestions depend on saved preferences and confirmed catalog availability. Search results show full playable tracks only; no preview badge, bogus durations, silent 30-second fallback, or video.
5. **Player**: album artwork, verified full-track duration, scrub/seek and elapsed/remaining indicators; play/pause, previous/next, queue, shuffle, repeat (off/all/one), favourite toggle, lyrics panel/button, equalizer. Favourite toggle should be reflected immediately in the library. Keep audio playing in the background and notification/media-button controls supported.
6. **Settings**: edit profile and preferences, audio quality/data saver, equalizer, lyrics, privacy, sign out. Sign-out stops playback and removes the protected navigation stack. Clear only selected data on explicit request; don't wipe device audio.

## Full-track source boundary (blocking decision)
- First-party audio files supplied by the user or explicitly licensed catalog, public-domain compositions in permitted recordings, and original/rights-cleared music are appropriate sources. Preserve actual file/stream duration and entitlement metadata.
- No unauthorized extraction, copyrighted-music download, video-to-audio workaround, or bypass of another service's ads, subscription or territorial rules. A catalog service's API availability alone does not grant full-track playback rights.
- Local playback is the immediate working full-track source. If no lawful online full-track source is available, show local/imported tracks instead of preview results; tell the user accurately that network catalog streaming is not yet configured.
- Prefer a pluggable `FullTrackCatalog` with `search(query, filters, cursor)`, `getTrack(id)`, `resolvePlayableStream(id, userEntitlement)`. Each item includes provider ID, stable track ID, durationMs, artist/album, language only if supplied, full-track entitlement and audio-only playable URI. Disallow preview or video types in playback validation. Keep the existing iTunes/sample source out of the active full-track UI and playback path. Never grant access to copyrighted audio without an authorized source.
- Isai itself will not display ads. Provider ads/terms are separate constraints; choose an actually ad-free authorized catalog or remain local/rights-cleared rather than evading ads.

## Personalized data design
Use a user-scoped model with minimal information. Store profile/preferences on-device under the Firebase UID first; if cross-device sync is later requested, use Firestore Spark with per-user read/write security rules and authenticated UID ownership. Do not add an unauthenticated public profile or analytics.

```
Profile(uid, firstName, lastName, preferredLanguages[], favoriteArtists[],
        favoriteActors[], preferredGenres[], onboardingCompleted,
        dataSaver, preferredAudioQuality, updatedAt)
Track(providerId, trackId, title, artist, album, durationMs, audioUri,
      rightsStatus, isFullTrack, language?, film?, creditedActors?, localUri?)
Favorite(uid, providerId, trackId, addedAt)
Playlist(uid, playlistId, name, orderedTrackIds, updatedAt)
PlaybackHistory(uid, providerId, trackId, playedAt)
```

Existing Room favourites/history and playlists are device-scoped. Before claiming account-level isolation, add a non-destructive UID migration and tests. Keep local file metadata private. Actor, singer and language matching uses actual catalog tags; never infer language from appearance or name. Local tracks often lack language/actor tags, so fallback recommendations must be labelled honestly.

## UI system
- Midnight navy, neutral glass panels (translucent gradient + fine border), restrained warm gold accent, consistent 16–24dp corners and accessible text contrast.
- Keep the original Isai logo on splash/app icon; use compact identity mark in home.
- Progressively load visible artwork only, preserve readable titles and hit targets, avoid expensive full-screen blur in scroll lists. The delivered branch includes lightweight glass-inspired treatments, not dynamic backdrop blur.

## Audio / network implementation
- Media3 is the single playback engine and queue authority. Validate URI/type/track rights before queueing; session IDs and stale async callbacks must not cross accounts. Stop/clear safely on sign-out.
- Equalizer: attach Android audio effects to the active Media3 audio-session ID, create/release on session change, offer Off, presets and device-supported bands. Gracefully handle unsupported phones; no claim that an equalizer improves every track. No duplicate effect instances or clipping-prone gains.
- Data saver: default to local-first search, cache metadata with TTL, debounce remote requests, cancel stale searches, lazy-load artwork, use small thumbnails or hide them on mobile data, paginate, prevent autoplay of network audio. If authorized provider offers lower-bitrate audio, allow user selection without inventing bitrate support. Wi-Fi-only offline caching/download only if the source's license permits it; no third-party stream ripping.
- Lyrics: display only authorized provider/local lyrics when available; timestamped sync where supplied, otherwise plain text or unavailable. Audio-only, never render music videos. Do not repeatedly poll missing lyrics.
- Network estimates: 64 kbps ~29 MB/hour, 96 kbps ~43 MB/hour, 128 kbps ~58 MB/hour, before overhead. Show actual measured data use if implemented; never promise zero mobile data.

## Codex delivery phases (keep context lean)
A. Review/verify isolated Isai v1.1.0 branding + login guard + glass UI PR. Test Android CI; do not merge until approved.
B. Add first-run onboarding, Settings edit, UID-scoped preferences with tests; personalize from real local metadata. Preserve sign-in and non-destructive storage.
C. Full-track-only local playback and fast index; remove active preview path, audio-only library. Do not pretend online full tracks are available. Connect a licensed full-track provider only after the source/entitlement is established.
D. Equalizer, robust queue controls and data saver; verify audio focus, noisy/headphone events, background and notification media controls.
E. Real device validation: sign-in/registration/reset email; onboarding persists per account; language/artist preference editing; search instant for indexed local library and honest remote latency; full-file playback, seek to near end, next/previous, repeat/shuffle, favorites, playlists, equalizer fallback, lyrics sync, app background, headphone disconnect, network loss, sign-out and back-stack lock. Use owned/rights-cleared test audio only. Measure data use and battery impact.
F. Build signed APK, verify manifest/package/version and signature. Keep compatible signing keys or warn before reinstall. Preserve main and previous working APK until tested.

## Acceptance criteria
- Zero guest entry routes; all in-app destinations require authenticated session.
- Every new authenticated account can finish/edit onboarding and sees its own preferences.
- No preview-only track is playable or presented as a full track. If online full track entitlement absent, clearly state it.
- Isai itself displays no ads or videos, and no ad bypass or unauthorized music handling is implemented.
- Local full-track search works offline with device permission; no network request for local searches.
- Audio controls and favourite state work consistently across screens; no crashes on sign-out/re-login; equalizer available where supported.
- Logs/tests distinguish code/build verification, live Firebase verification and actual Android physical playback validation.
