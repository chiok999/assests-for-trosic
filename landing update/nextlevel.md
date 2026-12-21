# BitChord Offline & Local Music Architecture
## A source-grounded review and a stronger native Kotlin implementation blueprint

> **Repository reviewed:** [kushagrasinghx/BitChord](https://github.com/kushagrasinghx/BitChord)  
> **Branch:** `main`  
> **Snapshot:** BitChord **1.11.1**, commit [`7fea3d11b6e76d142ff78ce36fd24034c820cac0`](https://github.com/kushagrasinghx/BitChord/tree/7fea3d11b6e76d142ff78ce36fd24034c820cac0)  
> **Scope:** everything contributing to local-device music, durable offline downloads, offline caching, library organization, playback, queue persistence, metadata, artwork, lyrics, system integration, and the improvements needed for a local-first music player.  
> **Audience:** a developer building a native Android app in Kotlin.  
> **Notation:** **Observed** means present in the reviewed source. **Recommended** 

## Contents

1. [Executive summary](#1-executive-summary)
2. [Licensing and reuse warning](#2-licensing-and-reuse-warning)
3. [Offline-music vocabulary](#3-vocabulary-five-things-often-incorrectly-called-offline-music)
4. [Observed high-level architecture](#4-high-level-architecture-observed-in-bitchord)
5. [Source file map](#5-bitchord-source-map-files-that-matter)
6. [Local discovery in BitChord](#6-local-device-discovery-in-bitchord)
7. [How to improve discovery](#7-what-to-improve-in-local-discovery)
8. [Recommended domain model and Room schema](#8-recommended-domain-and-room-schema)
9. [Library behavior](#9-library-behavior-to-implement)
10. [Download state machine](#10-bitchords-download-state-machine)
11. [Cache versus downloads](#11-playback-cache-versus-downloads)
12. [Media3 local playback](#12-media3-local-playback-design)
13. [Queue and restoration](#13-queue-architecture-and-restoration)
14. [Android integration](#14-android-integration-checklist)
15. [Artwork and lyrics](#15-artwork-and-lyrics-architecture)
16. [Audio quality and advanced playback](#16-audio-quality-and-advanced-playback)
17. [Offline history](#17-playback-statistics-and-offline-history)
18. [Recommended project structure](#18-recommended-modular-project-structure)
19. [Dependency baseline](#19-suggested-dependency-baseline)
20. [Implementation sequence](#20-implementation-sequence)
21. [Testing strategy](#21-testing-strategy)
22. [Pitfalls](#22-high-priority-pitfalls-to-avoid)
23. [“Beast mode” feature set](#23-concrete-beast-mode-feature-set)
24. [Condensed design decisions](#24-recommended-design-decisions-condensed)
25. [Final recommended architecture](#25-final-recommended-architecture)
26. [Source references](#26-source-references)
27. [Scope and verification](#27-scope-and-verification-notes)

---

## 1. Executive summary

BitChord is primarily a YouTube Music/source-aggregation client, not a local-first player. Its local/offline support is nevertheless substantial. It combines:

1. **A device library scanner** based on `MediaStore.Audio`.
2. **A durable download subsystem** with queued work, cancellation, concurrent transfers, process-death recovery, private or exported storage, and whole-release grouping.
3. **A playback cache** distinct from explicit downloads, including partially cached tracks and a Cached Songs view.
4. **One playback service** that can play `content://`, `file://`, HLS packages, network streams, and app-specific virtual URIs.
5. **Local albums, artists, folders, playlists, likes, search, sorting, and list/grid views** built over one shared `Song` model.
6. **Embedded metadata, artwork and lyrics**, including offline lyric sidecars for segmented downloads.
7. **Queue and playback-position restoration**, Android Auto browsing, media-button support, widgets, audio focus, noisy-output handling, and playback extras.
8. **Advanced audio work**: gapless/crossfade, two-player handoff, speed, skip silence, equalization, loudness processing, DSD support, and optional bit-perfect USB output.

The strongest ideas to carry into your app are:

- Treat **cache**, **explicit download**, and **user-owned local file** as different states.
- Resolve an available offline copy **when constructing the `MediaItem`**, before Media3 enters a network-only resolution path.
- Make downloads **transactional**: reserve, write to pending storage, enrich, publish, then record.
- Keep the player in a **service-owned Media3 session**, with UI connected through `MediaController`.
- Persist queue changes separately from frequently changing position.
- Keep local/offline functionality independent of accounts and network availability.
- Verify externally managed files rather than trusting stale records.

The largest opportunities to improve on BitChord are:

- Replace repeated full `MediaStore` reads and in-memory grouping with a **Room-backed indexed library**.
- Replace URI/title-derived identity with **stable internal IDs plus volume-aware file identity and content fingerprints**.
- Store library, playlists, queue, and download jobs in **relational tables**, not large JSON documents in `SharedPreferences`.
- Add incremental synchronization using MediaStore generation/version, content observers, and targeted rescans.
- Support richer tags: album artist, artist roles, disc numbers, genres, dates, composers, sort names, multiple artworks, and MusicBrainz identifiers.
- Add safe tag editing, embedded/cue-sheet handling, M3U import/export, ReplayGain, smart playlists, duplicate detection, and backup/restore.
- Split the very large `PlaybackService.kt` (12,518 lines), `MainActivity.kt` (7,047 lines), and `MainViewModel.kt` (4,146 lines) into focused components.

**Recommended bottom line:** borrow BitChord's playback/data-source boundaries and durable-download principles, but build your library around **Room + stable track identity + incremental MediaStore synchronization + a small Media3 playback engine**. That will be easier to maintain and substantially better as a dedicated offline player.

---

## 2. Licensing and reuse warning

The reviewed repository is licensed under **GNU GPL v3** (`LICENSE`). The README explicitly describes copyleft and corresponding-source obligations.

This matters if you copy Kotlin code, adapted algorithms, tag writers, or substantial implementation structure into an app you distribute. GPL-covered copying or derivative distribution can impose source-availability and same-license obligations. This is not a problem if your app is intentionally GPLv3-compatible, but it can conflict with a closed-source commercial plan.

Practical rule:

- **Safest:** study behavior and architecture; implement your own code using public Android/Media3 APIs and independent design.
- **If copying:** preserve notices, check every file's header and third-party provenance, and obtain appropriate legal advice before distribution. `PendingDownload.kt`, for example, carries an Apache-2.0 header inside an otherwise GPLv3 repository; do not assume every dependency or vendored file has identical provenance.
- Keep a provenance file for every borrowed third-party component.

This document is an architectural review, not legal advice.

---

## 3. Vocabulary: five things often incorrectly called “offline music”

| Concept | Meaning | Expected lifetime | Visible to other apps? | Needs network to play? |
|---|---|---|---|---|
| **Local file** | Audio already owned/managed by the user or another app | Until user/system removes it | Usually, if indexed/shared | No |
| **Exported download** | App-created audio in shared `Music/` storage | Durable; user may move/delete it | Yes | No |
| **Private download** | Complete audio/package in app-private storage | Durable until app deletion or user removes download | No | No |
| **Playback cache** | Bytes retained as a side effect of streaming | Evictable by policy | No | Only if enough bytes are cached |
| **Library metadata** | App's indexed description of tracks, albums, artists, etc. | Rebuildable, but user edits should be durable | No | Not applicable |

A complete player must not collapse these into one boolean such as `isOffline`. A cached prefix is not a completed download. An exported download can become a normal local file. A local `MediaStore` row can disappear while a playlist entry remains. A private file may be complete but invisible to other players.

### Recommended availability model

Use independent dimensions rather than a single flag:

```kotlin
enum class StorageKind { SHARED_MEDIA_STORE, APP_PRIVATE, DOCUMENT_PROVIDER }
enum class CacheState { NONE, PARTIAL, COMPLETE }
enum class DownloadState {
    NONE, QUEUED, RESOLVING, DOWNLOADING, ENRICHING,
    COMPLETE, PAUSED, FAILED, CANCELLED, MISSING
}

data class Availability(
    val localTrackId: Long?,             // stable DB identity, if indexed
    val playbackUri: String?,            // current resolved location
    val storageKind: StorageKind?,
    val downloadState: DownloadState,
    val cacheState: CacheState,
    val verifiedBytes: Long?,
)
```

The UI can derive labels such as **Downloaded**, **Cached partially**, **Available offline**, or **Missing file** without confusing their semantics.

---

## 4. High-level architecture observed in BitChord

```text
Compose screens / MainActivity / MainViewModel
        |                    |
        |                    +--> LocalMediaRepository -- MediaStore
        |                    +--> LocalGroups ----------- in-memory grouping
        |                    +--> OfflinePlaylists ------ JSON + StateFlow
        |                    +--> Downloads ------------- records + queue journal
        |                    +--> AudioCache ------------ SimpleCache metadata
        |
        +--> MediaController / Song.toMediaItem()
                         |
                         v
              PlaybackService (MediaLibraryService)
                  |             |               |
                  |             |               +--> MediaLibrarySession
                  |             |                   Android Auto / Assistant
                  |             |
                  |             +--> ExoPlayer A <--> ExoPlayer B
                  |                   crossfade / DSP / audio output
                  |
                  +--> DefaultMediaSourceFactory
                         |
                         +--> AudioCache routing
                         |      local file/content -> direct upstream
                         |      virtual/network   -> cache + resolver
                         |
                         +--> DefaultDataSource / OkHttp / SMB / HLS / DASH
```

### The central integration seam

`PlayerConnection.kt` contains `Song.toMediaItem()`. Its most important local-playback decision is:

1. Use `Song.localUri` if it is present and not known to be missing.
2. Otherwise ask `Downloads.verifiedSavedUri(videoId)` whether a downloaded copy exists.
3. Otherwise construct a source/YouTube virtual URI for network resolution.
4. Put the local URI and path into Media3 metadata extras because `localConfiguration` does not survive every controller round trip.
5. Bypass the audio disk cache for `file://` and `content://` in `AudioCache.playbackFactory()`.

That is the key reason a track found through Search can still play its downloaded copy without network access.

**Recommended:** retain this conceptual decision, but move it into a testable `PlaybackItemFactory`/`MediaItemMapper` backed by your repository. Do not put disk checks, preference lookups, URI resolution, and dozens of metadata fields into one global extension function.

---

## 5. BitChord source map: files that matter

Paths below are relative to the repository root. Line numbers are included only where useful and refer to the pinned snapshot, not future `main`.

### 5.1 Foundation and shared track model

| File | Observed responsibility | What to learn |
|---|---|---|
| `shared/src/commonMain/kotlin/com/music/bitchord/data/model/Models.kt` | Defines `Song`, including `videoId`, title, artist, album, artwork, duration text, `localUri`, `localPath`, local timestamps, track number, queue identity, source quality and playback origin. | One model can cross UI, downloads and playback—but a dedicated local app should use richer typed fields and separate persistence/domain models. |
| `app/build.gradle.kts` | Media3 ExoPlayer/session/common, HLS/DASH, WorkManager, coroutines, Coil, native FFmpeg integration, minSdk 26. | Useful inventory of capabilities; not a minimal dependency list for a local-only app. |
| `app/src/main/AndroidManifest.xml` | Audio-read permissions, foreground media playback and data sync, notification permission, `PlaybackService`, `DownloadService`, media-button receiver, audio-file `VIEW` intents, Android Auto, widgets and file provider. | Start here for platform integration. Remove online-only services and permissions you do not need. |
| `app/src/main/java/com/music/bitchord/BitChordApplication.kt` | Initializes settings, download records, cache, queue stores and other global singletons. | Initialization order matters, especially record loading before orphan cleanup. Avoid this many process-wide objects in your design. |

### 5.2 Device scanning and library organization

| File | Observed responsibility | Important details |
|---|---|---|
| `app/src/main/java/com/music/bitchord/data/LocalMediaRepository.kt` | Permission checks, all-device MediaStore query, app download-folder merge, local-file intent handling, artwork URI construction, file-presence filtering, metadata fallback. | Core local-library file. Filters non-music audio, supports a selected SAF folder, preserves zero/NULL durations for difficult containers, and reconciles MediaStore rows with download records. |
| `app/src/main/java/com/music/bitchord/data/LocalGroups.kt` | Groups songs by artist, album and physical directory; creates local browse IDs; sorting and local search; track-number album ordering. | Good behavioral reference, but repeated in-memory grouping is not ideal for large libraries. |
| `app/src/main/java/com/music/bitchord/data/OfflinePlaylists.kt` | Built-in Liked playlist plus user playlists of local files, persisted as one JSON document in `SharedPreferences`; exposes `StateFlow`. | Good offline-first behavior; replace JSON whole-document writes with Room transactions. |
| `app/src/main/java/com/music/bitchord/ui/screens/LocalFolder.kt` | Songs/Artists/Albums/Playlists/Folders tabs, list/grid, selection, filtering, playback and deletion hooks. | Shows how one collection UI can serve local music and downloads. |
| `app/src/main/java/com/music/bitchord/ui/MainViewModel.kt` | `localPageState()` routes local playlist, local group, downloaded collection, Downloads, Cached Songs, Local Music and remote-library pages. | Useful routing concept; too broad as one ViewModel. |
| `app/src/main/java/com/music/bitchord/MainActivity.kt` | Runtime permission launchers, local page refresh triggers, likes/playlists, intents, downloads and UI composition. | Integration reference, not an architecture to reproduce. |
| `app/src/main/java/com/music/bitchord/ui/screens/SettingsSheet.kt` | `OpenDocumentTree` folder selection and persisted read grant; other local/download settings. | SAF selection currently filters MediaStore results by reconstructed path rather than independently crawling the selected tree. |

### 5.3 Explicit downloads and durable storage

| File | Observed responsibility |
|---|---|
| `app/src/main/java/com/music/bitchord/download/Downloads.kt` | Main state machine: active/saved state, enqueue/de-duplication, Wi-Fi policy, aliases, collection records, transfer preparation, source selection, metadata enrichment, persistence, deletion and orphan references. |
| `.../download/DownloadStore.kt` | Naming, name reservation, free-space checks, private/exported/legacy destinations, `IS_PENDING`, `.part` files, commit/abort, MediaStore insertion, media scanning and package cleanup. |
| `.../download/DownloadService.kt` | Foreground `dataSync` service, four workers, notification and cancel-all; queue state remains in `Downloads`. |
| `.../download/DrainSupervisor.kt` | Coordinates stopping versus newly arriving work. |
| `.../download/PendingDownload.kt` | Minimal serializable durable job description and recovery codec. |
| `.../download/DownloadRecoveryWorker.kt` | WorkManager restart path for jobs surviving process death. |
| `.../download/DownloadSession.kt` | UI/session-facing download progress aggregation. |
| `.../download/Downloader.kt` | Byte fetching and container/manifest probing. |
| `.../download/ManifestFile.kt` | Assembles supported segmented streams into ordinary files. |
| `.../download/OfflineHls.kt` | Saves unencrypted HLS fMP4 segments and rewrites a local playlist; writes artwork/lyrics sidecars. |
| `.../download/OfflineDash.kt` | Supports a narrow DASH subset by converting it into the same local HLS package layout. |
| `.../download/PlaylistSync.kt` | Optional WorkManager-based refresh of downloaded online playlists/liked music; additive behavior and approval for large batches. |

For a local-only app you do **not** need YouTube/source resolution or HLS/DASH downloading unless you add network sources. You should still reuse the **state-machine and transactional-storage principles**.

### 5.4 Metadata, artwork and lyrics

| File | Observed responsibility |
|---|---|
| `.../download/MediaTagger.kt` | Best-effort title/artist/album/artwork/lyrics embedding, artwork sidecars, orphan artwork cleanup, serialized tagging to control heap usage. |
| `.../download/Mp4Tagger.kt`, `Mp4Boxes.kt`, `Mp4Sidx.kt` | MP4/M4A metadata and seek-index handling. |
| `.../download/FlacTagger.kt` | FLAC comments/pictures; `MediaTagger` also has a streaming FLAC route to avoid whole-file heap copies. |
| `.../download/WebmTagger.kt` | WebM/Matroska tags and attachments. |
| `.../download/LyricsTag.kt` | Retrieves embeddable plain/enhanced lyrics for downloads. |
| `app/src/main/java/com/music/bitchord/data/lyrics/EmbeddedLyrics.kt` | Reads embedded lyrics from FLAC, MP4, Matroska and MP3 ID3 `USLT`, plus `lyrics.lrc` package sidecars. |
| `app/src/main/java/com/music/bitchord/data/remote/EmbeddedArt.kt` | Additional embedded-art support used by remote/local source paths. |

**Important:** these writers enrich app downloads; they are not a general-purpose local tag editor for arbitrary user files. Do not market them as one without adding write permissions, atomic replacement, rollback and broader container tests.

### 5.5 Playback, queues and system surfaces

| File | Observed responsibility |
|---|---|
| `app/src/main/java/com/music/bitchord/playback/PlaybackService.kt` | Media3 service, players, session, source resolution, queue behavior, DSP, recovery, Auto browsing/search/resumption, audio routing and many unrelated features. |
| `.../playback/PlayerConnection.kt` | `MediaController` binding, Compose player state, `Song <-> MediaItem`, local/download URI selection, custom commands. |
| `.../playback/AudioCache.kt` | `SimpleCache`, cache-key strategy, read-ahead, complete/partial cache inspection, Cached Songs, local-file cache bypass. |
| `.../playback/LastPlayed.kt` | Bounded physical queue snapshot; at most 25 previous, current and 50 upcoming; position stored separately. |
| `.../playback/BoundedContextPersistence.kt` | Logical collection context plus bounded physical projection, background coalesced writes, defensive decoding. |
| `.../playback/QueueCoordinator.kt` | Queue tiers and edits. |
| `.../playback/QueueShuffle.kt` | Shuffle/canonical ordering. |
| `.../playback/QueueHistory.kt` | Bounded history and queue-jump helpers. |
| `.../playback/CrossfadeController.kt` | Two-player transitions and handoff. |
| `.../playback/LoudnessProcessor.kt` | Per-player loudness gain, smooth changes and peak limiting. |
| `.../playback/EqualizerProcessor.kt` | Custom equalizer processing. |
| `.../playback/SleepTimer.kt` | Monotonic deadline, stop-after-track and optional fade calculation. |
| `.../playback/MusicLink.kt` | External local-file intent and assistant/search/deep-link parsing. |
| `.../playback/dsd/*` | DSF/DFF extraction and decoding support. |
| `.../playback/audio/*` | Output negotiation, precision sink, DSP chain, bit-perfect and Bluetooth support. |
| `app/src/main/java/com/music/bitchord/widget/*` | Widgets and Quick Settings playback integration. |
| `app/src/main/java/com/music/bitchord/playback/CarArtwork.kt` | Content URI artwork for Android Auto. |

### 5.6 Tests worth studying

Relevant tests include:

- `LocalMediaFilterTest.kt`
- `LocalTrackArtworkTest.kt`
- `LocalAlbumTrackNumberTest.kt`
- `LocalGroupsTest.kt`
- `LocalPlaylistRemoveSongTest.kt`
- `EmbeddedCoverCacheTest.kt`
- `EmbeddedLyricsTest.kt`
- `MediaTaggerTest.kt`
- `DownloadStoreTest.kt`, `DownloadDuplicateTest.kt`, `DownloadFilenameTest.kt`
- `DownloadSpaceHeadroomTest.kt`, `DownloadStorageFailureTest.kt`
- `DownloadDrainSupervisorTest.kt`, `DownloadEnqueueDispatchTest.kt`
- `DownloadOrphanReclaimTest.kt`, `DownloadArtworkReclaimTest.kt`
- `PendingDownloadTest.kt`, `OfflineDashTest.kt`, `ManifestFileTest.kt`
- `QueueCoordinatorTest.kt`, `QueueHistoryTest.kt`, `QueueShuffleTest.kt`
- `BoundedContextPersistenceTest.kt`, `AutoResumeWindowTest.kt`
- `AndroidAutoMediaLibraryTest.kt` (instrumented)

The test names reveal a useful principle: **turn edge-case behavior into small pure functions and test those**, even if Android integration itself remains instrumented.

---

## 6. Local device discovery in BitChord

### 6.1 Permission behavior — observed

`LocalMediaRepository.hasStoragePermission()` selects:

- API 33+: `READ_MEDIA_AUDIO`
- API 26–32: `READ_EXTERNAL_STORAGE`

The manifest limits `READ_EXTERNAL_STORAGE` to API 32 and `WRITE_EXTERNAL_STORAGE` to API 28. Writing app-created MediaStore rows on API 29+ does not require broad write permission.

`MainActivity` requests audio-read permission when opening Local Music/Downloads or selecting the Library search source, then reloads relevant pages. A separate legacy storage request handles exported downloads below API 29. Notification permission refusal does not cancel the download itself.

### 6.2 Query and filters — observed

The main scanner queries `MediaStore.Audio.Media.EXTERNAL_CONTENT_URI` on `Dispatchers.IO` with:

- `_ID`
- `DISPLAY_NAME`
- `TITLE`
- `ARTIST`
- `ALBUM`
- `DURATION`
- `DATA`
- `DATE_ADDED`
- `DATE_MODIFIED`
- `TRACK`

Default non-music filtering includes:

- `IS_MUSIC != 0`
- duration at least 30 seconds, **or** zero/NULL duration allowed through
- not alarm, notification, ringtone or podcast (where available)
- extension allowlist: MP3, M4A, MP4, FLAC, OGG, Opus, AAC, WebM, DSF, DFF
- excluded path segments for alarms, notifications, ringtones, podcasts, audiobooks, recordings, voice recorder and similar folders

The zero/NULL-duration exception is thoughtful: some fragmented MP4/ALAC and DSD files are misreported by the media scanner, and dropping them would make valid music invisible.

### 6.3 Track materialization — observed

Each row becomes a `Song` with:

- `videoId = contentUri`, unless a saved-download alias maps it back to a catalogue ID
- cleaned title/artist/album values
- `content://media/.../audio/media/<id>/albumart` artwork
- formatted duration
- `localUri`, `localPath`, timestamps and unpacked track number

The code deliberately cleans `<unknown>` and blank tags. MediaStore's packed track integer is interpreted as `disc * 1000 + track`, although only the track portion is retained.

### 6.4 Artwork — observed

BitChord uses per-track `.../albumart` rather than grouping all untagged tracks under MediaStore's synthesized album name. For files outside MediaStore, it falls back to `MediaMetadataRetriever`, including embedded pictures cached under `cacheDir/embedded_art`.

The source itself notes a weakness: cached art may disappear, leaving saved playlist/like rows without artwork until reopened.

### 6.5 External “Open with” audio — observed

The manifest accepts audio `VIEW` intents for `content` and `file` schemes and audio MIME types. `MusicLink` turns these into `LinkRequest.LocalFile`. `MainActivity` attempts to persist a read grant when offered, and `songFromUri()`:

1. Tries to find the equivalent MediaStore row.
2. Converts document-provider URIs with `MediaStore.getMediaUri()` on API 29+ where possible.
3. Otherwise reads display name and embedded metadata directly.

This helps a like or playlist entry created from a file manager match the same track in the library.

### 6.6 Presence checks — observed

Offline playlist entries are not deleted merely because a scan cannot see them. `LocalMediaRepository.present()` checks MediaStore IDs in chunks of 500. If permission is absent, unknown visibility does not automatically mean deletion. This avoids emptying playlists during a permission problem.

**Recommended:** expose **Missing**, **Temporarily unavailable**, and **Permission needed** as explicit UI states rather than silently filtering all unavailable entries.

---

## 7. What to improve in local discovery

### 7.1 Add a real indexed library database

BitChord reads and groups the whole library when pages open. That is reasonable for a secondary feature, but not ideal for a local-first app with tens of thousands of tracks.

Recommended synchronization pipeline:

```text
Permission granted / app start / MediaStore change / manual refresh
                              |
                              v
                  LibrarySyncCoordinator (Mutex)
                              |
                +-------------+--------------+
                |                            |
        Fast version/generation check   SAF tree reconciliation
                |                            |
                v                            v
       Query changed/current rows      Walk granted document tree
                |                            |
                +-------------+--------------+
                              v
                  Parse/enrich changed tracks
                 (bounded, batched, cancellable)
                              |
                              v
                  Room transaction per batch
             upsert tracks/artists/albums/artwork/search
             mark missing only after authoritative scan
                              |
                              v
              Flow<PagingData<Track>> updates UI automatically
```

Use:

- `ContentObserver` on audio collections for hints, not as proof of exactly what changed.
- `MediaStore.getVersion()` and `getGeneration()` where supported, with a full-scan fallback.
- One coordinator to prevent overlapping manual, observer and startup scans.
- Batches (for example 200–500 rows) with transactions and cooperative cancellation.
- A scan-generation marker; remove/mark missing rows only after a complete successful scan.
- Separate **metadata enrichment** from the fast MediaStore pass. Deep tag reads and artwork extraction are slower and should be resumable.

### 7.2 Do not rely on `DATA` paths as durable identity

`MediaStore.Audio.Media.DATA` is deprecated for scoped-storage-style access and may be absent or unusable. BitChord uses it for folder grouping and selected-folder filtering; your app should not make it foundational.

Recommended identity strategy:

```text
TrackEntity.trackId       = app-generated stable database primary key
TrackEntity.volumeName    = MediaStore volume, where known
TrackEntity.mediaStoreId  = row ID within that volume
TrackEntity.documentUri   = SAF URI, when applicable
TrackEntity.contentUri    = current playable URI, rebuildable when possible
TrackEntity.sizeBytes     = quick reconciliation hint
TrackEntity.lastModified  = quick reconciliation hint
TrackEntity.fingerprint   = strong content identity, computed lazily
```

A content URI alone is not enough: MediaStore IDs can change after rescan, SD-card remount, file replacement, backup/restore or library rebuild. Paths alone also fail when users move files.

### 7.3 Reconciliation rules

For each previously known track:

1. Match current `(volumeName, mediaStoreId)` and verify that size/modified time is plausible.
2. If not found, try persisted document URI.
3. If still not found, try content fingerprint among scanned candidates.
4. If exactly one strong match exists, relink the existing `trackId` so likes, playlists, play counts and queue history survive.
5. If ambiguous, keep the old track missing and surface duplicates rather than guessing.
6. Never delete user data merely because permission was revoked or a volume is temporarily unmounted.

For strong identity, prefer a hash of the **audio payload plus file size/container information**, not naïvely the entire file if tags may be edited. A whole-file cryptographic hash is simplest initially but changes when only metadata changes; document that trade-off. Acoustic fingerprints are useful for duplicate detection later, not required for the first relinking implementation.

### 7.4 Expand format and tag support

BitChord's scanner is deliberately pragmatic. A dedicated player should aim for:

- MP3: ID3v2.2/2.3/2.4, ID3v1 fallback, `TPE2` album artist, `TPOS` disc, `TCON` genre, `USLT`/`SYLT`, ReplayGain frames.
- FLAC/Ogg: Vorbis comments, pictures, `ALBUMARTIST`, `DISCNUMBER`, `MUSICBRAINZ_*`, `REPLAYGAIN_*`.
- MP4/M4A: `©alb`, `©ART`, `aART`, `©day`, `©gen`, `trkn`, `disk`, `covr`, `©lyr`, `cpil`, `----` freeform fields.
- Opus, AAC/ADTS, WAV/RF64, AIFF, WMA where legally/technically supported.
- Cue sheets: embedded cues and sidecar `.cue` files for single-file albums.
- Lyrics: embedded and sidecar `.lrc`/`.txt`, same basename first, with explicit user overrides.

Use a robust metadata library where licensing and Android compatibility fit, and isolate it behind a `TagReader` interface. `MediaMetadataRetriever` is a useful fallback, not a complete metadata solution.

### 7.5 Handle SAF folders honestly

BitChord persists a tree URI but filters MediaStore rows by a reconstructed absolute path. That will not index arbitrary document providers, non-indexed storage, or every removable-drive layout.

For your app:

- Keep MediaStore as the fast default.
- Implement a separate `DocumentTreeScanner` using `DocumentsContract` for explicitly selected trees.
- Recursively enumerate with cancellation and error isolation.
- Store canonical document URIs and persist read permission.
- Never infer arbitrary filesystem paths from document IDs as the only access mechanism.
- Deduplicate files discovered by both scanners using the identity pipeline above.

### 7.6 Capability and limitation matrix at the reviewed snapshot

| Capability | Observed state in BitChord | Consequence for your app |
|---|---|---|
| Library persistence | No Room library index; MediaStore/listing is read on demand and grouped in memory | Add Room and incremental sync for a scalable local-first library |
| Track identity | Local rows often use the content URI as `videoId`; likes/playlists key on `localUri` | Add stable internal IDs and relinking |
| Rich metadata | Basic title, artist, album, duration, dates and track number; some deep lyric/art handling | Add album artist, disc, genre, composer, roles, dates and identifiers |
| Folder selection | SAF grant is persisted, but selected-folder filtering reconstructs paths over MediaStore results | Implement a true document-tree scanner |
| Local playlists | JSON in `SharedPreferences`, one built-in Liked list | Use relational entries, reorder, duplicates, import/export |
| Standard Android playlists | No observed `MediaStore.Audio.Playlists` or general M3U library integration | Add deliberately, with clear ownership semantics |
| Local loudness tags | DSP loudness processor exists, but service gain lookup is YouTube-oriented | Implement local ReplayGain tag reading explicitly |
| General tag editing | Download enrichment writers, not a general safe editor for arbitrary user files | Add transactional editing only with proper permission/backup flows |
| Automatic MediaStore change sync | Page reload triggers exist; no general MediaStore observer/version-driven synchronizer was found | Add a coordinator using observer hints plus generation/version checks |
| Cue sheets and smart playlists | Not found as core local-library features | Treat as later power-user milestones |
| Playback and offline integration | Strong Media3 service, local URI selection, queue persistence, Auto support | Retain these concepts, but split implementation into smaller components |

This matrix describes the pinned snapshot, not a promise that later repository versions have the same limits.

---

## 8. Recommended domain and Room schema

Keep three layers separate:

1. **Entity:** persistence shape.
2. **Domain model:** typed behavior consumed by app features.
3. **MediaItem:** playback/session transport representation.

Do not make one giant `Song` double as a database row, network DTO, queue entry, download job and UI model.

### 8.1 Core entities

```kotlin
@Entity(
    tableName = "tracks",
    indices = [
        Index(value = ["volumeName", "mediaStoreId"], unique = true),
        Index(value = ["albumId"]),
        Index(value = ["artistId"]),
        Index(value = ["albumArtistId"]),
        Index(value = ["fingerprint"]),
        Index(value = ["title"]),
    ],
)
data class TrackEntity(
    @PrimaryKey val trackId: Long,
    val mediaStoreId: Long?,
    val volumeName: String?,
    val contentUri: String,
    val documentUri: String?,
    val displayName: String,
    val relativePath: String?,
    val title: String,
    val sortTitle: String?,
    val artistId: Long?,
    val artistName: String,
    val albumArtistId: Long?,
    val albumArtistName: String?,
    val albumId: Long?,
    val albumName: String?,
    val genre: String?,
    val composer: String?,
    val year: Int?,
    val originalDate: String?,
    val trackNumber: Int?,
    val trackTotal: Int?,
    val discNumber: Int?,
    val discTotal: Int?,
    val durationMs: Long,
    val bitrateBps: Long?,
    val sampleRateHz: Int?,
    val bitDepth: Int?,
    val channelCount: Int?,
    val codec: String?,
    val container: String?,
    val sizeBytes: Long?,
    val dateAddedMs: Long?,
    val lastModifiedMs: Long?,
    val artworkId: Long?,
    val fingerprint: String?,
    val musicBrainzRecordingId: String?,
    val replayGainTrackDb: Float?,
    val replayGainAlbumDb: Float?,
    val replayGainTrackPeak: Float?,
    val replayGainAlbumPeak: Float?,
    val availability: String,       // PRESENT, MISSING, UNMOUNTED, PERMISSION_DENIED
    val lastVerifiedAtMs: Long?,
)
```

Additional tables:

```text
artists(artistId, name, sortName, musicBrainzArtistId, artworkUri)
albums(albumId, title, sortTitle, albumArtistId, year, artworkId, musicBrainzReleaseId)
track_artists(trackId, artistId, role, position)       // main, featured, remixer, composer...
artwork(artworkId, ownerType, ownerId, sourceType, uri, digest, width, height)
playlists(playlistId, name, description, createdAt, updatedAt, artworkUri, smartRulesJson?)
playlist_entries(playlistId, entryId, trackId, position, addedAt)
favorites(trackId, likedAt)
play_history(eventId, trackId, startedAt, playedMs, completed, sourceType, sourceId)
track_stats(trackId, playCount, completedCount, skipCount, lastPlayedAt, totalPlayedMs)
download_jobs(jobId, trackId?, sourceId, state, priority, bytesDone, bytesTotal, error, createdAt, updatedAt)
download_artifacts(artifactId, trackId, uri, storageKind, state, bytes, digest, format, createdAt)
queue_snapshot(id, contextType, contextId, currentEntryId, positionMs, shuffleState, repeatMode, updatedAt)
queue_entries(snapshotId, entryId, trackId, tier, canonicalIndex, cycleId, position)
scan_state(sourceId, generation, lastCompletedScan, status, error)
lyrics(trackId, type, language, uriOrText, digest, source)
user_tag_overrides(trackId, field, value)              // optional, preserves app edits separately
```

### 8.2 Why this improves on BitChord

- Adding one song to a playlist updates a few rows, not an entire JSON array.
- Queries can sort/filter/page in SQLite rather than allocating many full lists.
- Album artist and disc number can be represented correctly.
- Multiple occurrences of a track in one playlist have unique `entryId`s.
- User metadata survives a scanner relink because it points to stable `trackId`.
- Migrations are explicit and testable.
- Full-text search can use SQLite FTS with normalized title/artist/album fields.

### 8.3 Playlist ordering

Do not store a comma-separated track-ID string. Use playlist entry rows with unique entry IDs and fractional/order-key positions or a maintained integer sequence. A robust simple first version:

- Store `position` as integer.
- Reorder inside one transaction.
- Rebalance sparse positions if gaps become too large.
- Permit duplicate songs in playlists.
- Cascade entry deletion when the playlist is deleted, but **never delete the audio file** because a playlist entry was removed.

---

## 9. Library behavior to implement

### 9.1 Essential tabs and views

BitChord provides Songs, Artists, Albums, Playlists and Folders. For a stronger local app add:

- Album Artists distinct from track Artists
- Genres
- Composers (optional)
- Recently Added
- Recently Played / Most Played
- Favorites
- Missing Files / Needs Attention
- Downloads/Storage Manager
- Cue-sheet albums
- Search across all library entities

### 9.2 Correct album grouping

Do not group only by album title. BitChord merges same-name downloaded collections and tag-derived groups by title; that can collide across artists, releases, remasters and regions.

Recommended album key priority:

1. MusicBrainz release ID, when trusted.
2. Normalized `(album title, album artist, disc-independent release identity)`.
3. If no album artist, use a conservative common artist only when tracks agree.
4. Otherwise keep an “Various Artists”/unknown grouping strategy rather than merging every same-title album.

Discs belong to one album; tracks sort by disc number, track number, then title. Preserve multiple album editions when identifiers distinguish them.

### 9.3 Search

BitChord's `matchesSearch()` checks title, artist and album with case-insensitive substring matching. Improve it with:

- Unicode normalization and diacritic folding.
- Tokenized AND matching across fields.
- Prefix ranking and exact-match boost.
- FTS over title, artists, album, album artist, genre and filename.
- Optional fuzzy matching only for suggestions, not silent destructive matching.
- Filters for downloaded, lossless, duration, year, genre and folder.

### 9.4 Sorting

Support at least:

- Title, artist, album, album artist
- Date added, date modified
- Year
- Duration
- Track/disc number within albums
- Recently played, play count
- Filename/path for folder view

Use normalized sort keys and deterministic tie-breakers (`trackId` last). Respect leading-article sorting optionally (`The`, `A`, `An`) without changing displayed text.

### 9.5 Playlists and likes

Retain BitChord's good behavior:

- Built-in Liked Songs available offline.
- Local likes never require an online account.
- Playlist rows can be drawn before a scan.
- Missing files are checked separately from playlist membership.

Add:

- Drag reorder and multi-select.
- Duplicate entries when desired.
- Import/export M3U/M3U8 with relative paths.
- Smart playlists based on genre, year, play count, last played, rating, format and folder.
- Playlist backup independent of audio files.
- Explicit missing-track report after import; never silently bind a wrong recording.

---

## 10. BitChord's download state machine

### 10.1 State separation — observed

`Downloads.kt` deliberately separates:

- `active`: queued/running/failed work for the current process.
- `saved`: durable video-ID-to-URI records.
- `savedMetadata`: catalogue metadata and URI for downloaded rows.
- `collections`: albums/playlists requested as a whole.
- `pendingJobs`: durable minimal descriptions used for recovery.

Downloads are de-duplicated by ID and verified on disk. Enqueue work moves to `Dispatchers.IO` because checking many saved files on the main thread can freeze a batch tap.

### 10.2 Transfer sequence — observed

Simplified:

```text
Tap Download
  -> policy and duplicate checks
  -> add pending journal synchronously
  -> publish Queued
  -> start foreground DownloadService
  -> one of four workers claims track
  -> resolve/probe source and format
  -> check reusable complete cache/existing file
  -> reserve collision-free destination
  -> write pending bytes
  -> periodically check free space
  -> fetch lyrics/artwork concurrently
  -> embed tags or write package sidecars
  -> commit pending file/package
  -> persist saved metadata and URI
  -> publish completion
Failure/cancellation
  -> abort pending destination
  -> keep/requeue durable job where appropriate
  -> surface failure/retry
```

The strongest guarantee is **no partial file is presented as complete**.

### 10.3 Storage paths — observed

`DownloadStore` supports:

- **Private default:** `filesDir/downloads`, hidden `.part` file renamed on completion.
- **Exported API 29+:** `Music/BitChord` via `MediaStore.Audio`, `IS_PENDING=1` until commit.
- **Exported API 26–28:** public Music folder, write permission, `.part`, then rename and media scan.
- **Offline segmented packages:** `filesDir/offline-hls/<digest>/playlist.m3u8`, segments, artwork and lyrics.

Naming is `Artist - Title.ext`, sanitized for filesystem-illegal characters and bounded to 120 stem characters. In-process name reservation avoids concurrent workers choosing the same destination.

### 10.4 Recovery and cleanup — observed

- Queue jobs are persisted before service start.
- `DownloadRecoveryWorker` promotes itself and restarts the foreground service.
- `DownloadService` is `START_NOT_STICKY`; durable queue state drives recovery.
- Shared files deleted outside the app cause saved records to be pruned when verified.
- Orphaned packages/artwork are removed only when unreferenced and older than 24 hours, protecting active transfers.
- Whole-collection deletion preserves files still referenced by another collection.

### 10.5 Recommended improvements for your downloader

If you add downloads from your own lawful backend:

- Make Room the source of truth for jobs and artifacts.
- Use idempotency keys so process death cannot duplicate a completed download.
- Support resumable HTTP ranges only when server validators (`ETag`/strong `Last-Modified`) match; otherwise restart safely.
- Verify final bytes with digest or trusted content length.
- Use one transaction to mark job/artifact complete after atomic file publish.
- Store retry category separately from user-facing error: network, auth, not found, unsupported codec, no space, permission, cancelled.
- Add pause/resume, per-job retry, queue priority, Wi-Fi/charging/storage constraints and data-usage estimates.
- Never silently replace a different recording because two titles sanitize to the same filename.
- Keep exported and private artifacts represented explicitly; offer migration between them as a separate operation.
- For DRM/encrypted content, do not treat downloaded encrypted segments as generally portable offline files. Use an authorized offline mechanism and respect service terms.
- Do not build a general DASH parser with regex. Use a real parser or tightly scoped library if your app actually needs DASH.

For a **purely local-file app**, omit the downloader entirely and focus on cache-free local playback plus storage/file management.

---

## 11. Playback cache versus downloads

`AudioCache.kt` is a major subsystem in BitChord, but much of it solves streaming problems your local-only app may not have.

### Observed behavior

- Media3 `SimpleCache` stores streamed audio by stable media/rendition key rather than expiring URL.
- Cache lives in `noBackupFilesDir/audio_cache`, not `cacheDir`, because users can browse Cached Songs and may configure a multi-gigabyte cache.
- LRU eviction has a configurable ceiling.
- Local `file://` and `content://` playback bypasses cache to avoid a redundant second copy.
- Cached Songs folds multiple renditions/spans into rows and reports partial versus complete status.
- A complete cache entry can be copied into explicit Downloads.
- Read-ahead and URL warm-up reduce streaming track-change latency.

### Recommended decision matrix

| App feature | Should you include `AudioCache`-like behavior? |
|---|---|
| Local files only | **No.** Play directly through Media3 local data sources. |
| Occasional HTTP streams | Add bounded streaming cache only after baseline playback works. |
| Explicit offline downloads | Keep separate from streaming cache, with durable job/artifact records. |
| “Available offline” indicator | Require a verified complete durable artifact, not merely cached spans. |
| Cached Songs screen | Optional; label partial content honestly and do not imply permanence. |

**Do not copy the no-backup-cache choice without thinking.** It improves persistence but makes evictable data consume durable app storage. A clean design distinguishes **cache** (system/user may clear) from **pinned offline artifacts** (only explicit removal/eviction policy). If cached songs are user-visible, explain their lifecycle.

---

## 12. Media3 local playback design

### 12.1 Minimal service architecture

For your app, start much smaller than BitChord:

```text
PlaybackService : MediaLibraryService
  - ExoPlayer
  - MediaLibrarySession
  - PlaybackEventHandler
  - QueueSnapshotRepository
  - PlaybackItemFactory
  - AudioFocus/noisy handling through Media3
  - optional AudioEffectsManager

UI / ViewModel
  - MediaController connection
  - StateFlow<PlaybackUiState>
  - commands only; no ExoPlayer instance in UI
```

Manifest essentials:

```xml
<uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK" />
<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
<uses-permission android:name="android.permission.WAKE_LOCK" />
<uses-permission android:name="android.permission.READ_MEDIA_AUDIO" />
<uses-permission
    android:name="android.permission.READ_EXTERNAL_STORAGE"
    android:maxSdkVersion="32" />

<service
    android:name=".playback.PlaybackService"
    android:exported="true"
    android:foregroundServiceType="mediaPlayback">
    <intent-filter>
        <action android:name="androidx.media3.session.MediaLibraryService" />
        <action android:name="androidx.media3.session.MediaSessionService" />
        <action android:name="android.media.browse.MediaBrowserService" />
    </intent-filter>
</service>
```

Only request `READ_MEDIA_AUDIO`/legacy read permission when the corresponding library feature is used. `POST_NOTIFICATIONS` behavior should be explained without blocking core playback. Exporting a media service enables system/external controllers; validate controller access as BitChord does rather than blindly accepting arbitrary privileged custom commands.

### 12.2 Build local MediaItems with stable IDs

```kotlin
data class PlaybackTrack(
    val trackId: Long,
    val uri: Uri,
    val title: String,
    val artist: String,
    val album: String?,
    val artworkUri: Uri?,
    val durationMs: Long?,
)

fun PlaybackTrack.toMediaItem(): MediaItem =
    MediaItem.Builder()
        .setMediaId("track:$trackId") // stable app identity, not a raw path
        .setUri(uri)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .setAlbumTitle(album)
                .setArtworkUri(artworkUri)
                .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
                .setIsPlayable(true)
                .setIsBrowsable(false)
                .build(),
        )
        .build()
```

Keep `trackId` stable across relinks. When an external browser sends only a media ID, `onSetMediaItems`/`onGetItem` should resolve the current URI and metadata from Room. Do not assume all metadata extras arrive intact from every controller.

### 12.3 Data sources

A local-first player normally needs no custom network resolver:

```kotlin
val dataSourceFactory = DefaultDataSource.Factory(context)
val mediaSourceFactory = DefaultMediaSourceFactory(dataSourceFactory)

val player = ExoPlayer.Builder(context)
    .setMediaSourceFactory(mediaSourceFactory)
    .setAudioAttributes(
        AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build(),
        true,
    )
    .setHandleAudioBecomingNoisy(true)
    .setWakeMode(C.WAKE_MODE_LOCAL)
    .build()
```

Use current Media3 APIs and version-specific documentation when implementing. If supporting ALAC/Dolby/DSD beyond device decoders, isolate optional decoder extensions in product flavors or modules. Do not vendor native decoders on day one unless they are a core requirement.

### 12.4 Do not use raw file paths to bypass `content://`

BitChord's `resolvePlaybackUri()` converts some `content://` tracks to `file://` for MP4-family backward seeking when `localPath` is readable. This is a compatibility workaround, not a universally safe design.

For your app:

- Prefer Media3 `DefaultDataSource` with the granted `content://` URI.
- Test seek behavior across Android versions and providers.
- If a provider cannot support required seeking, isolate a custom `DataSource` using `ParcelFileDescriptor` with reliable seek support, or report incompatibility.
- Never depend on direct file paths for document-provider URIs.
- Rebuild stale MediaStore URIs through the library repository rather than scattering scheme checks throughout the player.

### 12.5 Error recovery

BitChord verifies missing files and has playback-error recovery. Your local app should classify:

- File missing -> mark missing, skip only according to user preference, show actionable message.
- Permission revoked -> keep records, stop automatic repeated retries, prompt when UI is visible.
- Volume unmounted -> mark temporarily unavailable, do not relink/delete.
- Decoder unsupported -> show codec/container and offer no fake success.
- Corrupt file -> record playback error and allow rescan/replacement.
- Transient I/O -> bounded retry with backoff.

Never automatically stream a substitute when the user explicitly chose a local file unless the user has enabled that behavior and rights/terms allow it.

---

## 13. Queue architecture and restoration

### 13.1 Observed BitChord behavior

- Service owns the queue.
- `queueEntryId` identifies an occurrence independently of song/media ID.
- Queue tiers distinguish user queue, collection context and autoplay.
- `LastPlayed` stores a bounded physical window: 25 previous + current + 50 ahead.
- Queue contents save on playlist/timeline changes; index and position save as cheap primitives.
- `BoundedContextPersistence` additionally stores canonical collection context and logical window so large collections are not restored as enormous Binder payloads.
- `onPlaybackResumption()` first uses the live queue, then downloads, then local music, then optional online fallback.

### 13.2 Recommended simpler model for a local app

You need **entry identity**, but not BitChord's online autoplay complexity initially.

```text
QueueEntry:
  entryId       unique occurrence ID
  trackId       stable library ID
  tier          CONTEXT or USER_QUEUE (add others only if needed)
  canonicalPos  original order position, for stable shuffle/unshuffle

PlaybackSnapshot:
  contextType   ALL_SONGS, ALBUM, ARTIST, PLAYLIST, FOLDER, SEARCH, EXTERNAL_FILE
  contextId
  ordered entry window
  currentEntryId
  positionMs
  repeatMode
  shuffle enabled + deterministic shuffle state
```

Persist:

- Immediately after replacing the queue or making structural edits.
- Coalesced after rapid edits.
- Position every 5–15 seconds while playing and on pause/track change/stop, using a lightweight scalar update.
- Restore paused by default; do not unexpectedly make noise after process recreation.
- Validate that the current track still exists and relink through Room.
- Bound Binder transfers for Android Auto/controllers. Keep the canonical context in the service/database rather than sending a huge list back and forth.

For a first version, a window similar to BitChord's is sensible. Add full logical-context reconstruction only when playlists large enough to need it are supported.

### 13.3 Shuffle and repeat

Do not implement shuffle by destructively sorting the only list. Keep:

1. Canonical order.
2. Shuffle permutation or deterministic shuffled entry IDs.
3. Current entry identity.
4. Repeat mode independent of order.
5. User “Play Next” entries with explicit precedence.

Toggling shuffle should preserve the current song and rebuild future order predictably. Queue operations should address `entryId`, not media ID, because the same song may appear twice.

---

## 14. Android integration checklist

### 14.1 Media session and controls

Implement and test:

- Foreground media playback service.
- Media notification with play/pause/next/previous and correct seek behavior.
- Headset/media-button commands.
- Audio focus gain/loss, transient loss, ducking and becoming-noisy.
- Lock screen metadata and artwork.
- Bluetooth disconnect and output-route changes.
- Playback resumption without auto-playing unexpectedly.
- `MEDIA_PLAY_FROM_SEARCH` for assistant/voice if desired.
- Audio-file `VIEW` intents with permission-grant handling.
- App shortcuts/widgets/Quick Settings only after core service commands are stable.

### 14.2 Android Auto

BitChord exposes Downloads and Local Music through `MediaLibrarySession.Callback.onGetChildren`, handles permission/empty states, paginates, provides content-style hints and serves artwork via content URIs.

For your app, start with a fully offline browse tree:

```text
Root
├── Resume
├── Songs
├── Albums
│   └── Album -> Songs
├── Artists
│   └── Artist -> Albums -> Songs
├── Playlists
│   └── Playlist -> Songs
├── Folders
└── Favorites
```

Requirements:

- No network dependency for these folders.
- Pagination; never return an unbounded library in one response.
- Browsable versus playable `MediaItem` flags.
- Stable IDs and server-side context resolution.
- Offline artwork `content://` provider or safely accessible cached artwork.
- Search and playback resumption.
- Permission and empty-state items that explain what to do on the phone.
- Controller authorization and no unsafe custom commands exposed to arbitrary clients.

### 14.3 File management and deletion

For user-owned shared audio:

- Deleting other apps' MediaStore entries may produce `RecoverableSecurityException`; route the system confirmation intent through the UI.
- Do not request broad all-files access for an ordinary music player unless you can justify it under platform policy.
- Keep playlist removal, download removal and physical file deletion as separate actions.
- Use undo for playlist/queue edits.
- Clearly state whether “Delete” removes only the app's record or the actual audio file.

---

## 15. Artwork and lyrics architecture

### 15.1 Artwork priority — recommended

1. User-selected artwork override.
2. Embedded front cover.
3. Sidecar with matching basename (`Song.jpg`, `Song.png`).
4. Album-level sidecar (`cover.jpg`, `folder.jpg`, explicitly configurable).
5. Stored album artwork.
6. Optional online metadata fetch, only with user consent/network.
7. Placeholder.

Cache decoded images, but keep a durable reference or extraction strategy for user-visible library metadata. Do not let the only artwork for a liked/downloaded track be a disposable cached temp file.

Store artwork with content digest to deduplicate identical covers across tracks. Bound dimensions and decoded byte size. Do not decode full-resolution artwork for every list row.

### 15.2 Lyrics priority — recommended

1. User-selected local `.lrc` override.
2. Embedded synchronized lyrics (`SYLT` where supported, enhanced/custom format if you define one).
3. Sidecar `.lrc` matching track basename.
4. Embedded unsynchronized lyrics (`USLT`, Vorbis `LYRICS`, MP4 `©lyr`).
5. Sidecar `.txt`.
6. Optional online synced lookup.

BitChord's preference for enhanced word-timed lyrics over plain LRC and its offline HLS sidecars are useful patterns. Its `EmbeddedLyrics` reader demonstrates that offline lyrics must be read from disk, not fetched again at playback time.

Add:

- Encoding detection and malformed timestamp tolerance.
- Offset adjustment per track.
- Multiple language/variant selection.
- A metadata parser with strict size limits for hostile/corrupt files.
- Tests proving every writer field can be read back.

---

## 16. Audio quality and advanced playback

### 16.1 Features observed in BitChord

- Gapless and adjustable true crossfade via two ExoPlayers.
- Per-player DSP so outgoing and incoming tracks retain their own processing.
- Playback speed and skip silence.
- Custom equalizer processing.
- Loudness normalization with gain smoothing and peak limiting.
- DSD extraction.
- Optional precision/bit-perfect USB output.
- Stats for codec, bitrate, sample rate and related output details.
- Sleep timer based on `SystemClock.elapsedRealtime`, stop-after-track and optional fade.

### 16.2 Important limitation

BitChord's service-level loudness gain reads `StreamResolver.loudnessDbFor(id)`, which is YouTube-oriented. Its generic local-file playback does **not** constitute a complete ReplayGain library implementation merely because a DSP loudness processor exists.

### 16.3 Recommended local-first audio priorities

**Phase 1 — correctness**

- Native decoder playback, accurate duration and seek.
- Audio focus, noisy handling and route changes.
- Gapless where container/decoder supplies sufficient metadata.
- Repeat/shuffle/queue correctness.
- Speed and pitch behavior appropriate for music.

**Phase 2 — library-quality sound**

- Read ReplayGain track/album gain and peak tags.
- User-selectable Off / Track / Album mode.
- Preamp and prevent-clipping behavior.
- Smooth gain changes only at track boundaries unless needed.
- Equalizer with saved presets and per-output option.
- Optional crossfade; do not let it break gapless albums. Default crossfade off for classical/live/gapless contexts or offer per-collection control.

**Phase 3 — enthusiast features**

- Resampling policy, float output, actual decoder/output telemetry.
- USB DAC handling only with extensive device testing.
- Honest “bit-perfect” claims: disable or account for EQ, ReplayGain, crossfade, volume DSP, mixing and resampling. A file's sample rate does not prove the output is bit-perfect.

### 16.4 Two-player crossfade lessons

If implementing crossfade:

- Only the session-owning player should manage audio focus and becoming-noisy.
- Track-change bookkeeping must run on explicit handoff because normal `onMediaItemTransition` behavior differs.
- Each deck needs its own track-specific loudness/EQ state where appropriate.
- Notification/session position must remain stable while two physical players exist.
- Sleep-after-track, history, play counts and next-track prefetch must not fire twice.

For many apps, shipping excellent single-player gapless playback first is better than copying a 4,500-line crossfade controller.

---

## 17. Playback statistics and offline history

BitChord has listening stats/scrobbling infrastructure. A local-first app should record locally without an account:

```text
Playback session starts
  -> create play event with trackId/start time/context
  -> accumulate actual audible playback time
  -> ignore paused/background-not-audible time
  -> count play using a clear threshold (for example min duration or percentage)
  -> count skip separately
  -> mark completion near real track end
  -> write atomically and retain history offline
```

Benefits:

- Recently played and most played.
- Smart playlists.
- Resume album/playlist.
- Listening statistics.
- Optional scrobbling later with a durable outbox.

Define rules explicitly and test seeks, repeats, crossfades, track changes and process death. Never make library playback depend on a scrobbling service.

---

## 18. Recommended modular project structure

```text
app/
  MainActivity.kt
  navigation/
  di/
  ui/
    library/
    album/
    artist/
    playlist/
    folder/
    player/
    queue/
    search/
    settings/
    storage/

core/
  model/                 # Track, Album, Artist, QueueEntry, Availability
  common/                # Result, clocks, coroutine utilities
  testing/

core/data/
  repository/
    LibraryRepositoryImpl.kt
    PlaylistRepositoryImpl.kt
    PlaybackRepositoryImpl.kt
    DownloadRepositoryImpl.kt (optional)
  sync/
    LibrarySyncCoordinator.kt
    MediaStoreSynchronizer.kt
    DocumentTreeSynchronizer.kt
    TrackReconciler.kt
  metadata/
    TagReader.kt
    ArtworkResolver.kt
    LyricsResolver.kt
  datastore/             # small settings only

core/database/
  AppDatabase.kt
  entity/
  dao/
  migration/

core/media/
  PlaybackService.kt
  MediaSessionCallback.kt
  PlaybackItemFactory.kt
  MediaItemMapper.kt
  QueueManager.kt
  PlaybackSnapshotStore.kt
  PlaybackErrorHandler.kt
  PlaybackEventRecorder.kt
  audio/                 # optional effects/crossfade later

core/download/           # optional, no network dependency for local library
  DownloadManager.kt
  DownloadWorker.kt
  ArtifactStore.kt

core/designsystem/

feature/library/
feature/playlists/
feature/player/
feature/onboarding/
```

A single-module app is fine initially; keep these package boundaries even if you do not create Gradle modules yet.

### Dependency-injection and state rules

- Constructor-inject repositories and dispatchers.
- One writer/coordinator for scans.
- Room `Flow` is the library source of truth.
- Service is the playback source of truth; UI mirrors it through `MediaController`.
- DataStore for preferences, not large relational documents.
- No global mutable singletons for core state.
- Inject a `Clock` and ID generator for deterministic tests.
- Make background work cancellable and lifecycle-aware.

---

## 19. Suggested dependency baseline

Use versions compatible with your chosen Android Gradle Plugin/Kotlin/SDK and verify current Media3 documentation before implementation. Do not blindly copy BitChord's large dependency set.

Core:

```kotlin
dependencies {
    // AndroidX / Compose / Lifecycle / Navigation
    // Media3: exoplayer, session, common, ui as needed
    // Room: runtime, ktx, compiler via KSP
    // DataStore: preferences
    // Kotlin coroutines and serialization
    // Coil for artwork
    // WorkManager only if background sync/download behavior needs it
    // Paging + Paging Compose for large libraries
    // Metadata library after Android/API/license evaluation
    // JUnit, coroutines-test, Room testing, Robolectric, AndroidX Test
}
```

Do not add FFmpeg, HLS, DASH, SMB, WebDAV, Google sign-in, Cast, Wear, NewPipe, source plugins or native bit-perfect code unless your product requirements need them. Each adds maintenance, binary size, security surface and testing cost.

---

## 20. Implementation sequence

### Milestone 0 — product rules

Decide and document:

- Local-only or local plus network?
- Minimum Android version.
- Supported formats.
- Whether exported downloads exist at all.
- Whether file deletion/tag editing are in scope.
- GPL compatibility if copying code.

### Milestone 1 — playable local core

1. Manifest and runtime audio permission.
2. `MediaStore` scanner for basic fields.
3. Room track/album/artist tables and initial sync.
4. Songs/Albums/Artists screens backed by `Flow`/`Paging`.
5. `PlaybackService`, `ExoPlayer`, `MediaLibrarySession`.
6. Play, pause, seek, next, previous, repeat and basic shuffle.
7. Lock screen/notification, audio focus and becoming-noisy.
8. Basic queue snapshot and position restoration.

**Exit criterion:** airplane mode, process restart and screen-off playback work with no account/network calls.

### Milestone 2 — durable library quality

1. Incremental sync and content-observer hints.
2. Stable identity/relinking and missing-file states.
3. SAF tree scanner and removable-volume handling.
4. Rich tags, album artist, disc/track sorting and artwork cache.
5. Favorites and editable playlists with Room transactions.
6. Search and sorting.
7. File-intent playback and Android Auto offline browse.

### Milestone 3 — power-user local features

1. Folders, genres, recently added/played.
2. Play history and statistics.
3. Lyrics sidecars/embedded lyrics.
4. M3U import/export and backup/restore.
5. Duplicate detection and missing-file repair.
6. ReplayGain and equalizer.
7. Cue-sheet support and tag editing if desired.

### Milestone 4 — optional network/offline downloads

Only now add source resolution, download jobs, private/exported artifacts, Wi-Fi constraints and streaming cache. Keep this feature removable from the local playback core.

---

## 21. Testing strategy

### 21.1 Pure JVM tests

Test deterministic logic without Android:

- Track/album/artist normalization and grouping.
- Track/disc ordering.
- Stable identity and reconciliation decisions.
- Playlist entry ordering and duplicates.
- Shuffle/unshuffle preserving current entry.
- Queue edit operations by `entryId`.
- Snapshot window boundaries.
- ReplayGain calculation and clipping prevention.
- LRC/tag parsing with malformed inputs and size limits.
- Download state transitions, retries and idempotency.
- Filename sanitization and collision handling.
- Missing-file classification.

### 21.2 Room tests

- Migrations from every released schema.
- Foreign keys and cascade behavior.
- Transactional reorder/add/remove.
- Relinking preserves favorites, history and playlist rows.
- Large-library query plans and indices.
- Scan rollback does not leave half-applied state.

### 21.3 Instrumented MediaStore tests

Use test audio fixtures and real API-level devices/emulators:

- Permission grant/deny/revoke.
- Empty library and huge library.
- Unknown/blank tags, Unicode, RTL and very long names.
- Files with zero/NULL duration.
- External SD/removable volume where available.
- File moved, renamed, replaced and deleted externally.
- SAF document provider and persisted-grant loss.
- Artwork/lyrics extraction and cache eviction.

### 21.4 Playback/session tests

- Cold start with no network.
- Screen off and process death.
- Headset connect/disconnect, Bluetooth route change.
- Audio focus transient/permanent loss and ducking.
- Incoming call/other audio app.
- Notification controls and lock screen seek.
- Queue with repeated instances of one track.
- Large playlists and Binder size.
- Android Auto browse/search/resume.
- Decoder unsupported and corrupt files.
- Crossfade handoff, if implemented, without duplicate history/stat events.

### 21.5 Performance targets

Measure on a release build with a large synthetic library:

- Cold start to first library frame.
- Initial full scan and incremental no-change scan.
- Search latency and scrolling frame time.
- Artwork memory use.
- Play tap to audible sound for local files.
- Queue replacement time.
- Battery during one hour of screen-off playback.
- Database size and migration time.

Do not claim performance numbers without measuring on low-, mid- and high-tier devices.

---

## 22. High-priority pitfalls to avoid

1. **Do not use `videoId = contentUri` as your permanent local identity.** Use a stable `trackId` and reconcile external locators.
2. **Do not treat cached spans as completed offline downloads.**
3. **Do not persist playlists/download jobs as ever-growing JSON in preferences.**
4. **Do not scan and group the entire library for every screen.**
5. **Do not delete/missing-mark records when permission is denied or a volume is unmounted.**
6. **Do not assume `MediaStore.DATA` is available or directly readable.**
7. **Do not assume every `content://` provider supports identical seek behavior.**
8. **Do not pass thousands of fully populated `MediaItem`s through Binder.**
9. **Do not put ExoPlayer ownership in a ViewModel/Activity.** The session service owns playback.
10. **Do not overwrite arbitrary user audio files in place when tag editing.** Use safe temp output, verification, replacement and system permission flows.
11. **Do not silently merge albums by title alone.**
12. **Do not conflate track artist with album artist.**
13. **Do not make local likes depend on YouTube/Spotify/account state.**
14. **Do not auto-play unexpectedly after service recreation.**
15. **Do not enable crossfade over albums intended to be gapless without user control.**
16. **Do not claim lossless/bit-perfect from source metadata alone.** Inspect actual decode/output path.
17. **Do not catch `Throwable` broadly around audio/file processing and hide `OutOfMemoryError` or serious failures.** BitChord's own comments describe the harm of silent tagging failures.
18. **Do not ship online integrations before airplane-mode local playback is excellent.**

---

## 23. Concrete “beast mode” feature set

Once the foundation is stable, these features would make a genuinely outstanding offline player:

### Library intelligence

- Automatic relink after moves/rescans with reviewable matches.
- Duplicate detection by exact hash, audio fingerprint and metadata similarity.
- Release grouping by MusicBrainz IDs with manual merge/split.
- Smart playlists and exclusion rules (for example skip audiobooks/short clips).
- Configurable ignored folders, extensions and minimum duration.
- Missing-files dashboard and storage-location analytics.
- Library backup containing playlists, likes, statistics and tag overrides—not necessarily the audio.

### Playback

- ReplayGain track/album modes with true peak protection.
- Gapless albums and optional smart crossfade.
- Per-device EQ and volume normalization preferences.
- Remember position for audiobooks/long mixes separately from songs.
- Playback speed per collection, bookmarks and sleep fade.
- Optional waveform seek and loudness analysis performed incrementally.
- Honest codec/output diagnostics.

### Metadata and interoperability

- Non-destructive tag editor with undo/backup.
- Cue sheets, chaptered files and multi-disc albums.
- Embedded plus sidecar lyrics with manual offset.
- M3U/M3U8 and JSON backup/import/export.
- Album/artist manual artwork and merge/split tools.
- Android Auto, widgets and assistant—all functional offline.

### Reliability

- Database health check and automatic backup before migrations.
- Exportable diagnostic report without exposing track history by default.
- Resumable scans and background enrichment.
- No account wall, no network requirement and deterministic airplane-mode behavior.

---

## 24. Recommended design decisions, condensed

| Area | Use from BitChord conceptually | Replace/improve |
|---|---|---|
| Local scanning | IO dispatcher, MediaStore projection, practical non-music filters, fallback metadata | Room index, incremental sync, SAF crawler, no path dependency |
| Identity | Local URI shared across player/playlists/downloads | Stable `trackId`, volume+row ID locators, fingerprint relinking |
| Library UI | Songs/Artists/Albums/Playlists/Folders, local search/sort | SQL/Paging, album artist, genres, richer tags and smart playlists |
| Playlists | Device-only likes/playlists and presence validation | Room entries, reorder/duplicates, M3U and backup |
| Offline selection | Resolve saved local copy when creating `MediaItem` | Repository-driven `PlaybackItemFactory` with stable IDs |
| Playback | `MediaLibraryService`, Media3 session, focus/noisy handling | Smaller focused components; no giant service |
| Queue | Entry IDs, service ownership, bounded persistence, scalar position updates | Room-backed snapshot and simpler local-only context |
| Downloads | Pending/commit/abort, durable jobs, free-space checks, orphan guards | Room state machine, idempotency, digest verification; omit if local-only |
| Cache | Local files bypass streaming cache; partial/complete distinction | No cache for local-only; explicit pinned/cache separation if streaming |
| Artwork/lyrics | Per-track art, embedded reads, offline sidecars | Durable artwork records, robust tag/lyrics parser, user overrides |
| Audio | Gapless, speed, skip silence, sleep timer; per-deck DSP for crossfade | ReplayGain from local tags first, advanced DSP later |
| Maintenance | Extensive behavioral comments and focused pure tests | Smaller classes/modules, constructor DI, explicit migrations |

---

## 25. Final recommended architecture

For your own native Kotlin music app, the best target is:

```text
Offline-first UI
      |
      v
Repository interfaces (constructor injected)
      |
      +---- Room library + playlists + history + queue
      |          ^
      |          |
      |     LibrarySyncCoordinator
      |       |              |
      |   MediaStore      SAF trees
      |       |              |
      |       +---- Track identity/relinking ----+
      |                                        |
      +---- Metadata/artwork/lyrics enrichment |
                                               |
UI --> MediaController --> PlaybackService <---+
                              |
                              +--> PlaybackItemFactory (stable trackId -> URI)
                              +--> ExoPlayer + MediaLibrarySession
                              +--> QueueSnapshotStore
                              +--> Local play-history recorder
                              +--> Optional DSP
                              +--> Optional downloads/cache, isolated plugins
```

The defining rule is:

> **The audio file's location can change; the user's relationship to the track must not.**

Stable track identity should preserve likes, playlists, play counts, custom tags and queue history across rescans, moves and URI changes. Everything else—beautiful UI, crossfade, lyrics, Android Auto and high-resolution output—becomes much easier once that foundation is correct.

---

## 26. Source references

Primary source:

- Repository: https://github.com/kushagrasinghx/BitChord
- Reviewed tree: https://github.com/kushagrasinghx/BitChord/tree/7fea3d11b6e76d142ff78ce36fd24034c820cac0
- License: https://github.com/kushagrasinghx/BitChord/blob/7fea3d11b6e76d142ff78ce36fd24034c820cac0/LICENSE

Especially relevant source files:

- `app/src/main/java/com/music/bitchord/data/LocalMediaRepository.kt`
- `app/src/main/java/com/music/bitchord/data/LocalGroups.kt`
- `app/src/main/java/com/music/bitchord/data/OfflinePlaylists.kt`
- `app/src/main/java/com/music/bitchord/download/Downloads.kt`
- `app/src/main/java/com/music/bitchord/download/DownloadStore.kt`
- `app/src/main/java/com/music/bitchord/download/DownloadService.kt`
- `app/src/main/java/com/music/bitchord/download/DownloadRecoveryWorker.kt`
- `app/src/main/java/com/music/bitchord/download/MediaTagger.kt`
- `app/src/main/java/com/music/bitchord/download/OfflineHls.kt`
- `app/src/main/java/com/music/bitchord/download/OfflineDash.kt`
- `app/src/main/java/com/music/bitchord/data/lyrics/EmbeddedLyrics.kt`
- `app/src/main/java/com/music/bitchord/playback/PlaybackService.kt`
- `app/src/main/java/com/music/bitchord/playback/PlayerConnection.kt`
- `app/src/main/java/com/music/bitchord/playback/AudioCache.kt`
- `app/src/main/java/com/music/bitchord/playback/LastPlayed.kt`
- `app/src/main/java/com/music/bitchord/playback/BoundedContextPersistence.kt`
- `shared/src/commonMain/kotlin/com/music/bitchord/data/model/Models.kt`
- `app/src/main/AndroidManifest.xml`

Platform documentation to consult during implementation (API behavior and library versions change):

- Android media playback overview: https://developer.android.com/media
- Media3: https://developer.android.com/media/media3
- Media3 sessions: https://developer.android.com/media/media3/session
- MediaStore: https://developer.android.com/training/data-storage/shared/media
- Scoped storage: https://developer.android.com/about/versions/11/privacy/storage
- Storage Access Framework: https://developer.android.com/guide/topics/providers/document-provider
- Room: https://developer.android.com/training/data-storage/room
- WorkManager: https://developer.android.com/topic/libraries/architecture/workmanager

---

## 27. Scope and verification notes

This review directly inspected the pinned repository's source and tests rather than relying only on its README. It focused on offline/local functionality; BitChord also contains substantial online accounts, source plugins, social/party features, casting, Wear OS, canvas artwork, remote libraries and other subsystems not required for a local music player.

Statements about **what the repository implements** are source observations. Statements about **what your app should implement** are recommendations. The proposed Room entities and Kotlin snippets are architectural starting points, not drop-in code; align imports, API levels, constraints and Media3 versions with your project, then test against real devices and media files.
