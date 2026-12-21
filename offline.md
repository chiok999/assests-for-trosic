1. Revision inspected, and how
[VERIFIED]

Field	Value
Repository	https://github.com/kushagrasinghx/BitChord
Branch	main
Commit SHA	7fea3d11b6e76d142ff78ce36fd24034c820cac0
Commit date	2026-12-17 16:31:59 +0530
Commit subject	Merge pull request #2485 from kushagrasinghx/v1.11.1
Author	Kushagra Singh
App version at this commit	versionName = 1.11.1, versionCode = 47 (root build.gradle.kts, extra["bitchordVersionCode"/"bitchordVersionName"])
Modules	:app (phone), :tv, :wearos, :shared, :sharedUi, plus backend/, native/, web moved out
Build targets	compileSdk = 37, minSdk = 26, targetSdk = 36, AGP 8.10.1, Kotlin 2.4.21, Media3 1.11.1
Size	1,401 tracked files, 905 .kt files in total
Method. I cloned the repository (git clone --depth 50) and read the source directly — no build, no emulator, no runtime. All links below are pinned to the commit above so they keep pointing at the code I read:

https://github.com/kushagrasinghx/BitChord/blob/7fea3d11b6e76d142ff78ce36fd24034c820cac0/<path>
What I did not do: I did not compile the project, run the unit tests, or run the app on a device. Behaviour that only manifests at runtime (MediaStore vendor quirks, ExoPlayer error codes on a real file, scoped-storage edge cases) is marked [UNVERIFIED] even where the code clearly intends it.

2. The one-page mental model
[VERIFIED] BitChord's offline story is built on four ideas. Internalise these and the file layout stops looking arbitrary.

2.1 There are three different "local" libraries, not one
Library	Page id	Where the tracks come from	Source of truth
Local Music	local:all	MediaStore.Audio — every audio file on the device	The media scanner (fresh query each time)
Downloads	local:downloads	Files this app wrote	The app's own record (Downloads.saved + SavedSongMetadata), cross-checked against the disk
Cached songs (opt-in)	local:cache	The playback disk cache (AudioCache) — YouTube/addon bytes that happen to be on disk	The ExoPlayer SimpleCache index
2.2 The record and the disk are deliberately allowed to disagree
This is the single most important invariant in the whole subsystem, and it is stated in the code repeatedly:

"saved is a claim about a folder this app does not own. The user is expected to manage Downloads with a file manager, so an entry here can outlive the file it names." — Downloads KDoc
The app therefore never trusts its own record. Every read path either verifies the file (Downloads.savedUri, Downloads.verifiedSavedUri, DownloadStore.exists) or accepts that a stale content:// URI may survive until playback actually fails, at which point PlaybackService.restreamMissingLocalFile handles it (§4.11).

2.3 The local: prefix is a namespace, not a flag
[VERIFIED] "Is this already on the device?" is answered by String?.isDeviceFolder() in MainActivity:

// MainActivity.kt:6653
private fun String?.isDeviceFolder(): Boolean =
    this != null && startsWith("local:") &&
        !startsWith(Downloads.PLAYLIST_PREFIX) && !startsWith(LocalGroups.PREFIX) &&
        !startsWith(OfflinePlaylists.PREFIX)
Prefix / id	Owner	Meaning
local:all	MainViewModel.localPageState	The whole device (MediaStore)
local:downloads	same	Files this app downloaded
local:cache	LibraryPhoneParts.CACHE_FOLDER_BROWSE_ID	Playback disk cache
local:playlist:<id>	Downloads.PLAYLIST_PREFIX	One release downloaded whole
local:playlist:sp_local_<ts>	spotify/LocalPlaylistStore	An imported Spotify playlist
local:group:{album,artist,folder}:<folder>:<name>	LocalGroups.PREFIX	A tag-derived grouping inside a device folder
local:offline:<id> (liked reserved)	OfflinePlaylists.PREFIX	A device-only playlist
webdav: / smb: / src:	data/webdav, data/smb, data/sources	Remote file servers / module sources
The prefix is what keeps the download button off pages whose tracks are already local. Every one of these must be checked by any UI that asks "can I download this?".

2.4 "Local" reaches much further than the library tab
[VERIFIED] A file on the device bypasses the streaming cache (AudioCache.playbackFactory), is excluded from stream substitution, feeds a separate random-access reader for Automix analysis (LocalAudioSource), reads lyrics out of its own container (EmbeddedLyrics), and is the subject of a dedicated playback-failure branch. Local is a first-class citizen in the player, not a special case bolted onto the library screen.

3. Architecture map
[VERIFIED] Layers, with the files that matter:

┌──────────────────────────────────────────────────────────────────────────┐
│ UI                                                                       │
│  LocalFolder.kt            tabbed folder page (Songs/Artists/Albums/     │
│                            Playlists/Folders), selection, sort           │
│  LibraryPhoneParts.kt      the "On device" shelf + folder links          │
│  MainActivity.kt           permission launchers, download triggers,     │
│                            open-with intent, page-id predicates         │
│  MainViewModel.kt          localPageState() — the ONE reader of local   │
│                            pages; libraryResults for search             │
│  DownloadManagerSheet.kt   in-session download manager UI                │
└───────────────┬──────────────────────────────────────────────────────────┘
                │  List<Song>  (model: shared/…/model/Models.kt)
┌───────────────▼──────────────────────────────────────────────────────────┐
│ Domain / data                                                            │
│  LocalMediaRepository.kt  MediaStore scan, filter, folder scope,         │
│                          artwork, track numbers, present(), songFromUri  │
│  LocalGroups.kt          album/artist/folder grouping + page-id grammar  │
│  OfflinePlaylists.kt     device-only playlists + Liked (JSON in prefs)   │
│  settings/AppSettings.kt sort, view type, folder URI, export toggle      │
└───────────────┬──────────────────────────────────────────────────────────┘
                │
┌───────────────▼──────────────────────────────────────────────────────────┐
│ Downloads                                                                │
│  Downloads.kt        queue + record (saved / savedMetadata / collections)│
│  DownloadStore.kt    where bytes land (MediaStore | legacy | app-private)│
│  Downloader.kt       ranged HTTP fetch + container probe                 │
│  Downloads.routeFor  which source, which container, which writer         │
│  MediaTagger.kt      tag embedding (m4a / webm / flac) + artwork cache   │
│  Mp4Tagger / WebmTagger / FlacTagger / Mp4Boxes / Mp4Sidx / LyricsTag    │
│  ManifestFile.kt     CMAF segments → real .flac / .m4a                   │
│  OfflineHls.kt / OfflineDash.kt   manifest → app-private offline package │
│  DownloadService.kt + DrainSupervisor.kt  foreground drain              │
│  DownloadRecoveryWorker.kt + PendingDownload.kt  survive process death  │
│  PlaylistSync.kt     keep downloaded playlists in step with the account  │
│  DownloadSession.kt  "did everything I asked for arrive?" (in memory)    │
└───────────────┬──────────────────────────────────────────────────────────┘
                │  Song.localUri  →  MediaItem
┌───────────────▼──────────────────────────────────────────────────────────┐
│ Playback                                                                 │
│  PlayerConnection.kt   Song.toMediaItem(), resolvePlaybackUri(),        │
│                        MediaItem.toSong(), extras round-trip             │
│  AudioCache.kt         playbackFactory() — file:/content: bypass cache   │
│  PlaybackService.kt    isLocalPlayback / resolveLocalUri /               │
│                        resolveLocalBitrate / recoverFrom /               │
│                        restreamMissingLocalFile / offlineMatches         │
│  smart/LocalAudioSource.kt  pread-backed MediaDataSource for analysis    │
│  smart/TrackAnalyzer.kt, VersionAudioAligner.kt, karaoke/KaraokeMasks.kt │
│  data/lyrics/EmbeddedLyrics.kt  lyrics read out of the file / sidecar    │
└──────────────────────────────────────────────────────────────────────────┘
4. Verified repository behaviour
4.1 Local Music — the MediaStore scan
File: data/LocalMediaRepository.kt (616 lines)

[VERIFIED] Permission model (hasStoragePermission, L52):

API 33+ (TIRAMISU): READ_MEDIA_AUDIO
below: READ_EXTERNAL_STORAGE
Writing never needs a runtime permission on API 29+ (see §4.6).
[VERIFIED] The main query (getLocalMusic, L196):

Runs on Dispatchers.IO, returns emptyList() (or the extraLocalMusic hook's answer) when permission is missing — it does not throw or prompt.
Reverses the download record to restore YouTube ids. Downloads.saved maps videoId → uri; the scan inverts it to uri → videoId so a downloaded track scanned as a plain local file still reports its real id. The comment explains why this matters: PlaybackTracker refuses to register a play for a content:// id on purpose.
Two-gate filter. Gate 1 is SQL (IS_MUSIC != 0, plus when filterNonMusicAudio is on: duration ≥ 30 000 ms or duration ≤ 0 or NULL, and IS_ALARM/IS_NOTIFICATION/IS_RINGTONE/IS_PODCAST = 0). Gate 2 is a Kotlin predicate, isEligibleLocalMusic (L477), kept independent of scanner metadata "so the same bad rows stay out across Android vendors".
Duration ≤ 0 / NULL is deliberately let through — fragmented MP4 (ALAC) scans as 0 and high-rate DSD as NULL. This is pinned by LocalMediaFilterTest.keepsTracksTheScannerCouldNotTime.
Extension allow-list (L34): mp3, m4a, mp4, flac, ogg, opus, aac, webm, dsf, dff. Note mp4 is allowed because MediaStore files video .mp4 under Video, so an audio row named .mp4 is an audio-only MP4 (AC-4 / E-AC-3 / ALAC).
Path block-list (L38): /alarms/ /notifications/ /ringtones/ /podcasts/ /audiobooks/ /recordings/ /voice recorder/ /sound_recorder/ /call_rec/ /whatsapp voice notes/.
Folder scoping — AppSettings.localMusicFolderUri is a persisted SAF tree URI; blank means "every MediaStore folder". The scan parses it once per query (selectedFolder, L450) and filters rows by the DATA column prefix.
Sort order is applied in SQL (TITLE ASC); the UI's chosen LocalMusicSort is applied afterwards in Kotlin (§4.3).
[VERIFIED] Projection (AUDIO_PROJECTION, L272) — 10 columns: _ID, DISPLAY_NAME, TITLE, ARTIST, ALBUM, DURATION, DATA, DATE_ADDED, DATE_MODIFIED, TRACK. Column indices are resolved once per cursor into an AudioColumns helper (L292) which is also the single row→Song constructor used by songFromUri, so a file opened from a file manager and the same file in Local Music produce the same Song.

[VERIFIED] Per-track artwork is content://media/external/audio/media/<id>/albumart, not the album-art URI (trackArtworkUrl, L341). The comment and LocalTrackArtworkTest explain why: untagged songs get filed under a catch-all album named after their folder, so audio/albumart/<albumId> handed every one of them the first file's picture.

[VERIFIED] Track numbers unpack MediaStore's disc-packed int (raw % 1000 when raw >= 1000, valid range 1..999 — trackNumberFromMediaStore, L575), and CD_TRACK_NUMBER from a retriever takes the head of "3/12" (trackNumberFromTag, L605).

[VERIFIED] present(context, songs) (L353) — "which of these songs still have a file behind them, in order". Used by offline playlists, whose record outlives a deleted file. It is careful:

one MediaStore query for all indexed ids, chunked by 500 (_ID IN (...)), not a listing of the whole device;
file:// rows are asked of the disk;
rows it cannot check are kept (trustMissing requires both a successful query and the storage permission) — "hiding a track because it couldn't be looked at would empty a playlist over a permission prompt".
[VERIFIED] songFromUri(context, uri) (L402) — for "Open with" / attachment intents. Order of resolution in mediaStoreRow (L413):

file:// → query MediaStore by DATA = ?;
authority is media → query that URI directly;
a DocumentsContract document URI → on API 29+ translate via MediaStore.getMediaUri();
otherwise fall back to reading the file's own tags with MediaMetadataRetriever (buildSongFromUri, L517) — title/artist/album/duration/track plus embedded cover art, extracted and cached to cacheDir/embedded_art/<hash>-<size>.img and exposed as a file:// URL (cachedEmbeddedArt, L589). The KDoc admits the weakness: it lives in the cache, so Android may clear it and a liked song can lose its cover until reopened.
[VERIFIED] extraLocalMusic hook (L191) — a @Volatile var of type suspend (Context, List<Song>) -> List<Song>?, null on the phone, installed by the TV module (§4.18).

4.2 Local Music — the Downloads-folder scan
[VERIFIED] getDownloadedSongs(context) (L78) is not the same as Downloads.getDownloadedSongs. It:

takes the app's own record (Downloads.getDownloadedSongs) as the authoritative title/credit;
separately queries MediaStore for rows whose RELATIVE_PATH LIKE '%BitChord%' (API 29+), or lists Music/BitChord on older devices;
fills gaps in the record from the scanner (album name, DATE_ADDED, DATE_MODIFIED) — because the record only recently started carrying the album, and album-page rows never name their own release;
adds files it has no record for — "one copied in by hand, or left behind by an install whose record is gone" — via buildSongFromUri (retriever + embedded art);
de-dupes by localUri ?: videoId.
This is the mechanism that makes hand-copied files in Music/BitChord show up. [VERIFIED]

4.3 Grouping, sorting, filtering, searching
File: data/LocalGroups.kt (296 lines)

[VERIFIED] LocalGroup (L21) is browseId / title / subtitle / thumbnailUrl / type / songs / downloadId? — a group is a page, not a list drawn inline.

[VERIFIED] Page-id grammar (L49-L76): local:group:<kind>:<folderWord>:<name> where kind ∈ {album, artist, folder}, and the folder id (local:<word>) is stored as just its word so a name containing colons survives. This is why a grouping can be rebuilt from a fresh folder listing (songsOf, L98) or reopened from the player's "Playing from" (groupOf, L195) with nothing holding the rows.

[VERIFIED] The Albums tab merges two kinds of thing (albumsOf, L126):

releases downloaded whole (SavedCollection → Downloads.pageIdFor(id)), and
album names derived from file tags.
Named (downloaded) releases win collisions by lowercased title — because a whole-download also stamps its album name onto each track, so without this every track appears twice. Records sort before tag-derived guesses within their alphabetical run. null album (untagged) is excluded from the Albums tab entirely.

[VERIFIED] Artists (artistsOf, L166) group by artist string, with no cover ("a track's sleeve is not a picture of whoever made it"). Folders (foldersOf, L180) group by localPath's directory, typed as BrowseType.PLAYLIST because "a directory is a list somebody put together by hand". Rows with no localPath (file-server tracks) are Songs-tab-only. readablePath strips /storage/emulated/0.

[VERIFIED] Sorting — sortedForLibrary(order) (L258) implements TITLE_ASC / TITLE_DESC / DATE_ADDED / DATE_MODIFIED (dates descending, title as tie-break). sortedForAlbum() (L279) puts tag-numbered rows in release order with untagged rows last (Int.MAX_VALUE). useTrackTags() (L292) decides whether a row shows its tag number instead of its position: only when every row names the same album and at least one has a number.

[VERIFIED] Search — Song.matchesSearch(query) (L249) is a case-insensitive contains over title / artist / album. It is shared by the folder page's filter box and the Search tab's Library source so both find the same tracks.

4.4 Offline playlists (device-only)
File: data/OfflinePlaylists.kt (289 lines)

[VERIFIED]

OfflinePlaylist(id, title, songs); browseId = local:offline:<id>; LIKED_ID = "liked" is always present and always first and cannot be renamed or deleted (L159-L168).
Tracks are keyed by Song.localUri — "the one thing about a file that the folder, the player and a download all agree on".
Storage is one JSON document in SharedPreferences (bitchord_offline_playlists / playlists_json). In memory it is a StateFlow<List<OfflinePlaylist>> plus a derived StateFlow<Set<String>> of liked URIs so a heart can be drawn without a scan.
Writes are conflated: an IO coroutine collects playlists.filter { it !== loaded }.conflate() and persists — ten likes are ten state updates and at most a couple of disk writes, each of the newest state. The filter { it !== loaded } trick means the first emission (what was just read from disk) is not re-written.
Mutation is synchronized(lock) { publish(change(_playlists.value)) }; publish re-pins Liked first and rebuilds the liked set in the same step.
add(ids, songs) returns AddResult(added, alreadyThere) counting playlists, and Liked keeps newest-first.
Song.stored() deliberately drops queue fields (queue tier, entry id, autoplay provenance) — "they describe where it was played from last, not the file".
JSON round-trip is tolerant: songFrom returns null for an entry with no localUri, and load() returns emptyList() on any parse failure (logging a warning).
toGroup() (L282) renders a playlist as a LocalGroup; Liked keeps its heart (no borrowed sleeve).
[VERIFIED] Reading an offline playlist page goes through MainViewModel.localPageState → LocalMediaRepository.present(context, playlist.songs) — so a record whose files were deleted shows an empty page with a message, without the record being rewritten.

4.5 Downloads — state and record
File: download/Downloads.kt (2,074 lines)

[VERIFIED] Three distinct pieces of state, deliberately separated:

State	Type	Lifetime	Purpose
active (L103)	StateFlow<Map<videoId, DownloadState>>	in memory, empty on cold start	what is happening now
saved (L133)	StateFlow<Map<videoId, uri>>	persisted	what exists on disk
savedMetadata	Map<videoId, SavedSongMetadata>	persisted	title/artist/album/artwork/format/date per file
collections (L148)	Map<id, SavedCollection>	persisted	releases downloaded whole, in running order
DownloadState is Queued | Running(fraction) | Failed(reason). requested (browseId → set of videoIds) exists so a release page can ask "is one of my tracks queued because I asked" rather than "is one of my tracks queued".

[VERIFIED] Persistence is SharedPreferences (bitchord_settings) with kotlinx.serialization maps: downloaded_tracks_metadata, downloaded_collections, pending_download_jobs_v1, plus the saved-URI map. init() (L184) decodes all of it and, if a pending journal exists, rebuilds pendingJobs/pending, re-publishes them as Queued, replays them into DownloadSession, and schedules recovery.

[VERIFIED] Enqueue never runs on the caller's thread. enqueue (L304) dispatches onto a private enqueueScope = CoroutineScope(SupervisorJob() + Dispatchers.IO), because accepting a track stats the file ("a stat() for a file URI or a MediaStore round trip for a content URI — per track, in a loop of forty"). enqueueDispatcher is exposed solely so a regression test can prove it.

[VERIFIED] Verification helpers, and why there are three:

savedUri(context, videoId) (L494) — suspend, off-main-thread, prunes the record when the file is gone.
isMissingLocalFile(uriString) (L518) — only answers for file://, and only with a cheap stat, because it is called from Song.toMediaItem() on the main thread once per queue item; "three hundred openFileDescriptor calls while building a queue is a frame budget gone".
verifiedSavedUri(videoId) (L543) — synchronous, context-free, prunes on the way past.
forgetMissing(videoId) (L577) — for the player, which has already established the file is gone by getting ENOENT.
[VERIFIED] Collections. rememberCollection(target, songs) (L609) records at the tap, keyed by the tapped browse id, in page order — so a batch download reads back as the thing that was tapped rather than forty loose rows. SavedCollection stores only ids, not Songs ("a Song is a wide row full of things that go stale"). savedReleases (L738) feeds the Library shelf and keeps a release only while at least one recorded file is in saved. collectionsAmong(songs) (L761) attaches surviving tracks, looking up by id and by saved URI because one file answers to two ids (a music video swapped for its catalogue track on the way down).

[VERIFIED] getDownloadedSongs(context) (L902) materialises each distinct URI once (aliasing), verifies with DownloadStore.exists, forgets every id pointing at a missing file, and lazily migrates missing dateAddedSeconds / downloadFormat. getCollectionSongs (L982) verifies only that collection's files — opening a ten-track playlist does not cost a scan of the whole Downloads folder.

[VERIFIED] Housekeeping: referencedPackageNames / referencedArtworkNames (L1035-L1074) feed the orphan sweep (§4.8).

4.6 Downloads — where the bytes land
File: download/DownloadStore.kt (543 lines)

[VERIFIED] The destination is controlled by one setting, AppSettings.exportDownloads (default false):

exportDownloads	API	Destination	Atomicity
false (default)	any	app-private filesDir/downloads/<name>	hidden .<name>.part, renamed on commit
true	29+	MediaStore.Audio, RELATIVE_PATH = Music/BitChord	IS_PENDING = 1, cleared on commit
true	26–28	real path Music/BitChord/<name> + WRITE_EXTERNAL_STORAGE	<name>.part → rename + MediaScannerConnection.scanFile
begin() (L402) is the single place this is decided. The class KDoc is explicit about why the shared folder is worth the scoped-storage pain: "somewhere the file manager lists, other players can open, and a user can back up or delete without going through this app".

[VERIFIED] Every path out of Pending is commit() or abort() — there is no third option (L328-L390). That is the whole point: "a partial file surviving a failure and looking like a whole one". tagUri is the .part file (legacy/private) or the pending MediaStore row, so tagging can happen before publication.

[VERIFIED] Name collisions — reserveAndBegin (L93) reserves a name under nameLock and allocates the destination atomically, so two workers finishing the same artist/title cannot overwrite each other; the reservation is released by commit/abort. nextAvailableName (L207) produces Name (2).ext.

[VERIFIED] Free space is checked on the right volume — freeSpacePath (L533) measures Environment.getExternalStorageDirectory() when exporting and filesDir otherwise, because "a device with no room left in Music passed the check and then failed during the transfer". MIN_FREE_BYTES = 64 MB before starting, plus TRANSFER_HEADROOM_BYTES = 8 MB and a re-check every 8 MB written during the transfer.

[VERIFIED] storable(codec) (L249) maps a codec to a file the media store will accept: flac→.flac, wav→audio/x-wav, alac/m4a/mp4/eac3-joc/ec3-joc/dolby-atmos→.m4a (audio/mp4). Anything else is null — a download that "cannot start rather than one that sounds worse than hoped".

[VERIFIED] delete (L306) has one special case: a file:// URI named playlist.m3u8 whose grandparent is offline-hls deletes the whole package directory, not the file.

4.7 Downloads — the pipeline
Files: Downloads.run/prepare/transfer/routeFor/sourceRoute/cachedRoute, download/Downloader.kt, download/MediaTagger.kt, the taggers.

[VERIFIED] run → prepare → transfer.

prepare (L1224) resolves everything before touching the destination, in this order:

Adopt an existing lossless file — for each extension that can only be lossless, check DownloadStore.existing(fileNameFor(track, ext)) and adopt it only if this song owns it (isOwnedDownload). Asked before the source lookup because a module search can take tens of seconds. Deliberately restricted to unambiguously-lossless extensions so a lossless request is never satisfied with a transcode.
The song cache — if this was asked for from the Cached songs folder (fromCache), AudioCache.completeCopyOf(videoId) is the answer.
DownloadTestRoute.routeFor (a debug/test injection point).
routeFor — and if that throws, fall back to the cached copy rather than failing.
routeFor (L1502): a row that came from a source is fetched from that source as the row it is; anything else is matched by title across configured sources; YouTube is the last resort. Never YouTube for a source row — its id is not a video id. When exporting, YouTube downloads are pinned to AAC-in-MP4 (requireM4a) because MediaStore refuses audio/webm on affected versions.

transfer (L1315) then, inside one coroutineScope:

starts lyrics and artwork lookups concurrently with the byte transfer (async { LyricsTag.forTrack(track) }, async { MediaTagger.artworkFor(...) }) — but only when the route is taggable (MediaTagger.carriesTags(ext) ∈ {"m4a","webm","flac"}, or an offline HLS package which has sidecars);
adopts a same-named file if this song owns it;
for a manifest route, delegates to OfflineDash.save / OfflineHls.save;
otherwise DownloadStore.reserveAndBegin(...) → write with a progress callback and a mid-transfer space re-check → MediaTagger.embed(...) before commit() ("publish only after metadata is part of the file") → MediaTagger.persistArtwork(...) → destination.commit() → remember(...);
catch → pending?.abort(); finally → cancels the lyric/artwork jobs on every exit (the adopt-it path returns with them still in flight).
[VERIFIED] Downloader fetches bounded 2 MB ranges sequentially, not one long GET: "googlevideo paces a continuous response down to roughly playback speed — about 15 kB/s, against 5.7 MB/s for the same bytes asked for as ranges." It also re-dresses the request with the client identity baked into the URL (c=/cver= via PlayerClient.forStreamUrl) or gets a 403. fetchDirect is the plain path for non-YouTube sources.

[VERIFIED] Tagging — MediaTagger is best-effort throughout ("a tagging failure should cost the tags, not the file"). Container taggers: Mp4Tagger (box tree, plus Mp4Sidx to add one index for the lot), WebmTagger, FlacTagger (with a streaming path that reads a bounded 16 MB head rather than the whole file). Cover art is downscaled to 1000 px on the long side. LyricsTag writes two fields: the container's standard lyrics field (plain LRC) and BitChord's own BITCHORD_LYRICS field holding the enhanced word-timed A2 form. It is gated on AppSettings.syncedLyrics / lyricsSources — "a download quietly asking a source the user unticked would be the same request they said no to".

4.8 Manifests: offline packages and assembled files
Files: ManifestFile.kt, OfflineHls.kt, OfflineDash.kt, DownloadStore.orphanedPackages/reclaimOrphanedPackages.

[VERIFIED] A stream that arrives as an index (HLS .m3u8 or DASH .mpd) takes one of two routes in sourceRoute (L1543):
