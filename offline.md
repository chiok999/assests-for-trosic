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


2.0
High-Level Architecture: How Offline & Local Music Work Together in BitChord
[VERIFIED IN BITCHORD] BitChord does not build two separate players or two separate UIs for streaming vs. local/offline audio. Instead, it converges six distinct local/offline/self-hosted audio origins into a single domain model (Song), a single navigation convention (local:* browse IDs), and a single Media3 PlaybackService pipeline that branches cleanly by URI scheme (file://, content://, smb://, http(s)://, bitchord://).

3.1 System Architecture Diagram ([VERIFIED IN BITCHORD])
flowchart TB
    subgraph Origins["1. Audio & Library Origins"]
        MS["Device Storage (MediaStore)\nLocalMediaRepository.getLocalMusic()"]
        USB["TV Mounted USB Storage\nTvUsbMusic.withUsbDrives()"]
        DL["Saved Offline Downloads\nDownloads + DownloadStore\n(Private filesDir OR Music/BitChord)"]
        HLS["Offline Manifest Packages\nOfflineHls + OfflineDash\n(filesDir/offline-hls/<sha256_16>/playlist.m3u8)"]
        AC["Played Stream Disk Cache\nAudioCache (SimpleCache)\n(noBackupFilesDir/audio_cache)"]
        LAN["Self-Hosted LAN / Cloud Shares\nSmbRepository (smb://) & WebDavRepository"]
    end

    subgraph Domain["2. Unified Domain & Persistence"]
        SONG["Song (shared/.../Models.kt)\n• videoId (YT ID | content:// | file:// | smb: | webdav: | sourceKey)\n• localUri & localPath\n• trackNumber, downloadFormat, timestamps"]
        OPL["OfflinePlaylists\n(bitchord_offline_playlists JSON)\nlocal:offline:liked + user playlists"]
        GRP["LocalGroups\nDynamic tag/path grouping:\nAlbums • Artists • Folders • Collections"]
        EMB_L["EmbeddedLyrics + MediaTagger\n• BITCHORD_LYRICS (A2 word-sync)\n• ©lyr / LYRICS / USLT (portable LRC)\n• lyrics.lrc + cover.jpg sidecars"]
    end

    subgraph Session["3. Media3 Playback & Session Engine (PlaybackService)"]
        TMI["Song.toMediaItem() (PlayerConnection.kt)\n1. Check localUri / Downloads.verifiedSavedUri(videoId)\n2. Swap content:// -> file:// for MP4/M4A/ALAC/DSF/DFF\n3. Pack EXTRA_LOCAL_URI & EXTRA_LOCAL_PATH in MediaMetadata.extras"]
        DSF["DataSource Chain\nAudioCache.playbackFactory()\n├─ file:// & content:// -> Bypass SimpleCache -> File/ContentDataSource\n├─ smb:// -> SmbDataSource -> SimpleCache\n└─ bitchord:// -> SimpleCache -> ResolvingDataSource -> ChunkedDataSource"]
        EXT["Extractors & Renderers\n• DsdExtractorsFactory (DSF/DFF/DST -> 176.4kHz Float PCM)\n• Media3 DefaultExtractors (FLAC, MP4/fMP4, Ogg, MP3, WebM, HLS)\n• MediaCodecAudioRenderer (ALAC filtered out)\n• FfmpegAudioRenderer fallback (ALAC, AC-4, E-AC-3, TrueHD, DTS)\n• BitPerfectRoutingSink (USB DAC / AAudio Exclusive)"]
        REC["Self-Healing & Offline Services\n• restreamMissingLocalFile() on ENOENT\n• TrackAnalyzer via LocalAudioSource (Os.pread)\n• Android Auto / Voice offlineQueryMatches() + CarArtworkProvider"]
    end

    MS --> SONG
    USB --> SONG
    DL --> SONG
    HLS --> SONG
    AC --> SONG
    LAN --> SONG

    SONG --> OPL
    SONG --> GRP
    DL --> EMB_L
    EMB_L --> REC

    SONG --> TMI --> DSF --> EXT --> REC
3.2 Complete local:* Browse ID Routing Table ([VERIFIED IN BITCHORD])
All offline, device-local, cached, and self-hosted pages route through MainViewModel.localPageState(browseId) and render using DetailScreen + LocalFolder:

browseId Pattern	Owner / Constant	Backing Source	Tabs / Capabilities
local:downloads	Hardcoded in MainViewModel & LibraryPhoneParts	Downloads.getDownloadedSongs(context)	SONGS, ARTISTS, ALBUMS (collections merged first); multi-select delete & WebDAV upload
local:all	Hardcoded in MainViewModel & LibraryPhoneParts	LocalMediaRepository.getLocalMusic(context) (+ TvUsbMusic hook on TV)	SONGS, ARTISTS, ALBUMS, PLAYLISTS (OfflinePlaylists), FOLDERS (device directories)
local:cache	CACHE_FOLDER_BROWSE_ID in LibraryPhoneParts.kt	AudioCache.cachedSongs() (entries with bc_played == "1")	SONGS, ARTISTS, ALBUMS; 1-tap zero-network Save to Downloads (preferCachedCopy) & Remove from Cache
local:offline:liked & local:offline:<id>	OfflinePlaylists.PREFIX ("local:offline:")	OfflinePlaylists + LocalMediaRepository.present()	Purely on-device playlists keyed by Song.localUri (never touches Google/YouTube account)
local:playlist:<id>	Downloads.PLAYLIST_PREFIX ("local:playlist:")	Downloads.getCollectionSongs(context, id) (or LocalPlaylistStore if sp_local_*)	Whole-downloaded albums & playlists on Library's "On Device" shelf; also shown offline as immediate fallback when opening remote VL... / MPREb... pages (downloadedCopyOf)
local:group:album:<folder>:<name>	LocalGroups.PREFIX ("local:group:")	LocalGroups.songsOf() sorted via sortedForAlbum() (trackNumber then title)	Dedicated release page for any tag-derived local album
local:group:artist:<folder>:<name>	LocalGroups.PREFIX	LocalGroups.songsOf() sorted case-insensitively by title	Dedicated artist tracklist page
local:group:folder:<folder>:<path>	LocalGroups.PREFIX	LocalGroups.songsOf() filtered by parent directory of Song.localPath	Directory-level playback view (strips /storage/emulated/0/, preserves SD card volume ID)
local:smb / local:webdav	SmbConfig.BROWSE_ID / WebDavConfig.BROWSE_ID	SmbRepository.getSongs() / WebDavRepository.getSongs()	LAN SMB2/3 shares & WebDAV servers rendered through the exact same LocalFolder UI
4. Exhaustive File Map & Subsystem Walkthrough ([VERIFIED IN BITCHORD])
Every file path below is verified at commit 7fea3d11b6e76d142ff78ce36fd24034c820cac0.

4.1 Unified Domain Model & Track Identity
shared/src/commonMain/kotlin/com/music/bitchord/data/model/Models.kt
shared/src/jvmSharedMain/kotlin/com/music/bitchord/data/model/DeviceSong.kt
shared/src/jvmSharedMain/kotlin/com/music/bitchord/data/settings/LibraryEnums.kt
How they work together:

Song carries both remote and local identity simultaneously:
For an on-device file not downloaded by BitChord, videoId is its content://media/external/audio/media/<id> (or file://...) string, and localUri holds the same URI while localPath holds MediaStore.Audio.Media.DATA.
For a track downloaded by BitChord, videoId remains the catalogue ID (e.g., 11-char YouTube ID or sourceConfigId|trackId) while localUri points to the saved content:// or file:// audio file. Crucially, when LocalMediaRepository.getLocalMusic() scans the whole device—including Music/BitChord—it reverses Downloads.saved.value (uri -> videoId) so exported downloads retain their real YouTube videoId for scrobbling, lyrics, and play-count sync.
Cross-catalogue row highlighting (playingRowMatcher & isSameTrackAs): When playing a local file while browsing an album or search list, playingRowMatcher(rows, current) checks exact videoId (+ setVideoId playlist slot) first, and falls back to exact title == other.title && artist == other.artist on the first matching row.
Like-store routing (Song.usesDeviceLikes(signedIn)): In DeviceSong.kt, pure device tracks (content://, file://), remote file shares (smb:, webdav:), and downloaded third-party source tracks always write hearts to OfflinePlaylists (local:offline:liked). Downloaded YouTube tracks write to the signed-in YouTube account when signed in, and gracefully fall back to OfflinePlaylists when signed out.
4.2 On-Device Local Music Scanning, Filtering, SAF Folders, Intents & USB Drives
app/src/main/AndroidManifest.xml
app/src/main/java/com/music/bitchord/data/LocalMediaRepository.kt
app/src/main/java/com/music/bitchord/data/LocalGroups.kt
app/src/main/java/com/music/bitchord/playback/MusicLink.kt
app/src/main/java/com/music/bitchord/MainActivity.kt
tv/src/main/java/com/music/bitchord/data/TvUsbMusic.kt
Verified Implementation Details (and Subtle Quirks You Must Know):

Scoped Storage & Granular Media Permissions:
API 33+ (TIRAMISU): requests android.permission.READ_MEDIA_AUDIO.
API 26–32: requests android.permission.READ_EXTERNAL_STORAGE (android:maxSdkVersion="32").
API 26–28 only: declares android.permission.WRITE_EXTERNAL_STORAGE (android:maxSdkVersion="28"), because API 29+ exports into Music/BitChord via MediaStore (IS_PENDING = 1 → 0), which requires zero write permissions for app-created rows.
Two-Stage Anti-Junk Audio Filter (filterNonMusicAudio = true by default):
SQL gate: IS_MUSIC != 0 AND (DURATION >= 30000 OR DURATION <= 0 OR DURATION IS NULL) AND IS_ALARM = 0 AND IS_NOTIFICATION = 0 AND IS_RINGTONE = 0 AND IS_PODCAST = 0 (API 29+). Notice the crucial zero/NULL duration exemption: fragmented MP4s (e.g., ALAC downloads) often scan into MediaStore with DURATION = 0, and high-rate DSD (.dsf/.dff) scans with DURATION = NULL. Rejecting DURATION < 30000 naively in SQL would silently hide audiophile ALAC and DSD libraries!
Vendor-independent path & extension gate (isEligibleLocalMusic): Rejects durations in 1..29_999 ms, restricts extensions to mp3, m4a, mp4, flac, ogg, opus, aac, webm, dsf, dff (note: .wav is intentionally excluded here to block voice-recorder files, as tested in LocalMediaFilterTest.kt), and blocks path substrings /alarms/, /notifications/, /ringtones/, /podcasts/, /audiobooks/, /recordings/, /voice recorder/, /sound_recorder/, /call_rec/, /whatsapp voice notes/.
Per-Track Artwork URI (Fixing the Untagged Folder Cover Bug):
Instead of content://media/external/audio/albumart/<albumId>—which causes MediaStore to assign the first untagged song's cover art to every untagged file in /Download or /Music—LocalMediaRepository.trackArtworkUrl(contentUri) builds "$contentUri/albumart" (content://media/external/audio/media/<id>/albumart), which extracts the artwork embedded in that exact file before falling back to folder art.
For unindexed files opened via intent or legacy paths (buildSongFromUri), it extracts MediaMetadataRetriever.embeddedPicture and caches it as file://<cacheDir>/embedded_art/<hash>-<size>.img.
Disc-Packed Track Numbers (trackNumberFromMediaStore):
MediaStore.Audio.Media.TRACK encodes disc + track as disc * 1000 + track (e.g., Disc 1 Track 3 = 1003). BitChord unpacks if (raw >= 1000) raw % 1000 else raw (and parses "3/12" via substringBefore('/') for MediaMetadataRetriever).
"Open With" File Manager Integration (MusicLink.LocalFile):
MainActivity registers an ACTION_VIEW <intent-filter> for content:// and file:// with MIME types audio/*, application/ogg, application/x-ogg, and application/x-flac (because several file managers type .ogg/.flac under application/*).
MusicLink.consume(intent) stamps bitchord.linkConsumed = true onto the Intent so singleTask Activity recreation (e.g., day/night theme toggle) never replays an old file intent.
MainActivity calls takePersistableUriPermission(uri, FLAG_GRANT_READ_URI_PERMISSION) (best-effort) and LocalMediaRepository.songFromUri(context, uri), which translates DocumentsContract URIs to canonical MediaStore rows via MediaStore.getMediaUri(context, uri) on API 29+ so liking or playlisting an externally opened file matches the exact Local Music entry!
Pluggable Extra Scanner (TvUsbMusic):
LocalMediaRepository.extraLocalMusic provides an extension hook used by TvUsbMusic.install() on Android TV to recursively walk /storage/* and getExternalFilesDirs(null) up to MAX_DEPTH = 4 for USB thumb drives that Android TV's MediaStore refuses to index.
4.3 OfflinePlaylists vs. LocalPlaylistStore & Non-Destructive Missing-File Checks
app/src/main/java/com/music/bitchord/data/OfflinePlaylists.kt
app/src/main/java/com/music/bitchord/data/spotify/LocalPlaylistStore.kt
How they work together:

OfflinePlaylists (SharedPreferences("bitchord_offline_playlists")) is the dedicated local-file playlist store under local:offline:<id>. It always pins LIKED_ID = "liked" (local:offline:liked) at index 0, exposes liked: StateFlow<Set<String>> of localUris for zero-I/O heart rendering, and persists mutations asynchronously off the main thread using playlists.filter { it !== loaded }.conflate().collect { persist(it) } so 10 rapid likes coalesce into 1–2 background disk writes.
Non-Destructive Presence Filtering (LocalMediaRepository.present): When displaying an OfflinePlaylist, BitChord does not scan the entire device or permanently delete missing entries when READ_MEDIA_AUDIO is temporarily revoked. It extracts numeric MediaStore IDs, queries MediaStore.Audio.Media._ID IN (...) in batches of 500, checks File.exists() for file:// URIs, and only filters missing MediaStore IDs if hasStoragePermission(context) is currently true (trustMissing).
LocalPlaylistStore (SharedPreferences("bitchord_local_playlists"), local:playlist:sp_local_*) is a separate store created for Spotify-imported playlists keyed by remote videoId (it does not serialize localUri).
4.4 Offline Downloads Engine, Process-Death Recovery, Manifest Assembly & Binary Tagging
Queue, State & Recovery:
app/src/main/java/com/music/bitchord/download/Downloads.kt
app/src/main/java/com/music/bitchord/download/PendingDownload.kt
app/src/main/java/com/music/bitchord/download/DownloadService.kt
app/src/main/java/com/music/bitchord/download/DrainSupervisor.kt
app/src/main/java/com/music/bitchord/download/DownloadRecoveryWorker.kt
app/src/main/java/com/music/bitchord/download/DownloadSession.kt
app/src/main/java/com/music/bitchord/download/PlaylistSync.kt
app/src/debug/java/com/music/bitchord/download/DownloadTestReceiver.kt & tools/download-process-death-test.sh
Storage, Transport & Manifest Reassembly:
app/src/main/java/com/music/bitchord/download/DownloadStore.kt
app/src/main/java/com/music/bitchord/download/Downloader.kt
app/src/main/java/com/music/bitchord/download/ManifestFile.kt
app/src/main/java/com/music/bitchord/download/OfflineHls.kt
app/src/main/java/com/music/bitchord/download/OfflineDash.kt
In-Place Binary Tagging & Embedded Lyrics:
app/src/main/java/com/music/bitchord/download/MediaTagger.kt
app/src/main/java/com/music/bitchord/download/FlacTagger.kt
app/src/main/java/com/music/bitchord/download/Mp4Tagger.kt, Mp4Boxes.kt, Mp4Sidx.kt
app/src/main/java/com/music/bitchord/download/WebmTagger.kt
app/src/main/java/com/music/bitchord/download/LyricsTag.kt, LrcWriter.kt, EmbeddedLyrics.kt
How BitChord's Download Pipeline Achieves Production Reliability:

Off-Main-Thread Enqueue + Durable Write-Ahead Journal (PendingDownload):
Tapping "Download" on a 40-track album dispatches to enqueueScope (Dispatchers.IO) so stat()/MediaStore existence checks never block a UI frame.
Before scheduling the service, Downloads.enqueueNow writes PendingDownload entries synchronously (.commit()) to pending_download_jobs_v1.
Android 12–15 Foreground-Service & Process-Death Recovery (DownloadService + DrainSupervisor + DownloadRecoveryWorker):
DownloadService runs with foregroundServiceType="dataSync" and spawns WORKERS = 4 concurrent coroutine workers (with IDLE_GRACE_MS = 2_000L so workers don't exit while a batch loop is still enqueueing tracks 2..300).
DrainSupervisor is a pure-Kotlin testable state machine that closes the classic Android enqueue-during-shutdown race: when workers finish, it re-checks Downloads.busy() and calls stopSelfResult(latestStartId)—restarting the drain automatically if a newer startId arrived mid-shutdown.
If Android SIGKILLs the process mid-download, DownloadRecoveryWorker (scheduled via WorkManager both as OneTimeWorkRequest.setExpedited(RUN_AS_NON_EXPEDITED_WORK_REQUEST) and a 15-minute periodic safety net that cancels itself once pendingJobs is empty) promotes itself to FOREGROUND_SERVICE_TYPE_DATA_SYNC first—satisfying Android 12+'s background FGS launch restriction—and restarts DownloadService.
Dual Storage Modes & Atomic Pending Reservation (DownloadStore):
App-Private Mode (exportDownloads = false, default): Writes to filesDir/downloads/.<Artist - Title.ext>.part and atomically renames on commit(). Supports .webm (Opus), .m4a, .flac, .wav, plus filesDir/offline-hls/<sha256_16>/ packages.
Shared Music Export Mode (exportDownloads = true): Writes to Music/BitChord via MediaStore.Audio.Media.EXTERNAL_CONTENT_URI with IS_PENDING = 1 on API 29+ (or .part + MediaScannerConnection.scanFile on API 26–28). Automatically pins YouTube streams away from audio/webm (requireM4a = true) because several Android versions reject audio/webm inserts in MediaStore.Audio.
Mid-Transfer Space Guard: Checks MIN_FREE_BYTES = 64 MB before starting and re-checks StatFs every 8 MB (SPACE_RECHECK_BYTES) ensuring remainingBytes + 8 MB (TRANSFER_HEADROOM_BYTES) fits before tagging rewrites the file.
Magic-Byte Probing, Chunked Range Fetching & CMAF-to-FLAC/M4A Assembly:
Downloader.fetch pulls progressive googlevideo streams in 2 MB HTTP Range chunks (defeating server-side 15 kB/s playback-rate throttling to hit line rate) and re-resolves once if a session URL 403/410s mid-flight (verifying contentLength matches before resuming).
Downloader.probe fetches Range: bytes=0-511 on third-party/module streams to sniff magic bytes (fLaC, RIFF..WAVE, ..ftyp, OggS, 0x1A45DFA3, ID3, #EXTM3U, <MPD) so an XML DASH manifest mislabelled "flac" is never saved as a corrupt .flac.
ManifestFile reassembles unencrypted CMAF HLS/DASH init + moof/mdat segments directly into native .flac files (extracting STREAMINFO from dfLa and computing exact 36-bit totalSamples so seeking works) or fragmented .m4a files! When a manifest codec cannot be assembled into .flac/.m4a in private mode, OfflineDash and OfflineHls store segment packages under filesDir/offline-hls/<sha256_16>/playlist.m3u8 alongside lyrics.lrc and cover.jpg.
Zero-Dependency Container Tagging & Dual-Field Synced Lyrics (MediaTagger, EmbeddedLyrics):
Avoids jaudiotagger (which crashes on Android due to missing javax.imageio). Instead, Downloads.transfer races LyricsTag.forTrack and MediaTagger.artworkFor in parallel with the audio download (async), then tags before destination.commit():
FlacTagger + MediaTagger.tagFlacStreaming: Rewrites VORBIS_COMMENT + PICTURE at the front of .flac files using a 64 KB streaming copy (skipFully + copyTo), avoiding 3 × 40 MB = 120 MB heap spikes and OutOfMemoryErrors on 24-bit/192 kHz FLACs.
Mp4Sidx + Mp4Tagger: Builds a version-1 64-bit sidx segment index right after moov on fragmented MP4s (so ALAC/Atmos fMP4 downloads can seek in Media3!), appends udta/meta/ilst (©nam, ©ART, ©alb, ©lyr, covr, and freeform ---- BITCHORD_LYRICS), and shifts stco/co64 chunk offsets by udta.size.
WebmTagger: Appends Matroska Tags and Attachments (cover.jpg) at the end of Segment, widening known EBML Segment sizes in-place only if they fit the existing VINT width.
Dual-Field Word-Sync Lyrics: Standard ©lyr / LYRICS gets portable [mm:ss.xx] line-synced LRC so external players don't display raw <mm:ss.xx> tags, while BITCHORD_LYRICS stores enhanced A2 word-by-word timestamps (<mm:ss.xx>) + <R> RTL markers. On playback, EmbeddedLyrics.forUri checks lyrics.lrc sidecar → BITCHORD_LYRICS → standard ©lyr/LYRICS/ID3v2 USLT, enabling full Apple-Music-style syllable/word karaoke 100% offline.
Artwork Sidecars & Orphan Sweeps: MediaTagger.persistArtwork also writes filesDir/download-artwork/<sha256>.jpg because Android's MediaMetadataRetriever ignores WebM/Matroska attachments. At app startup, BitChordApplication asynchronously sweeps unreferenced offline-hls/ dirs and download-artwork/ files older than 24h (ORPHAN_MIN_AGE_MS).
Automatic Playlist & Liked Songs Sync (PlaylistSync):
Uses WorkManager (12h periodic + 4h flex, 6h foreground catch-up, and 20s debounced checkLikedSoon when liking a track) to diff whole-downloaded playlists and Liked Music, auto-downloading up to ASK_ABOVE = 50 new tracks silently (or posting an approval notification above 50) via Downloads.downloadNow.
4.5 Playback Engine, AudioCache, Decoders (FFmpeg, DSD/DST), Automix & Android Auto
app/src/main/java/com/music/bitchord/playback/PlayerConnection.kt
app/src/main/java/com/music/bitchord/playback/PlaybackService.kt
app/src/main/java/com/music/bitchord/playback/AudioCache.kt & DynamicLruCacheEvictor.kt
app/src/main/java/com/music/bitchord/playback/LastPlayed.kt & BoundedContextPersistence.kt
app/src/main/java/com/music/bitchord/playback/dsd/DsdExtractor.kt, DsdDecoders.kt, app/src/main/cpp/dsd/
app/src/main/java/androidx/media3/decoder/ffmpeg/ & native/ffmpeg/
app/src/main/java/com/music/bitchord/playback/smart/LocalAudioSource.kt
app/src/main/java/com/music/bitchord/playback/CarArtwork.kt
app/src/main/java/com/music/bitchord/playback/SmbDataSource.kt & app/src/main/java/com/music/bitchord/data/remote/EmbeddedArt.kt
app/src/main/java/com/music/bitchord/playback/audio/bitperfect/ & LosslessOutput.kt
Critical Playback Mechanics to Understand:

Why Download Resolution Happens in Song.toMediaItem() (Not ResolvingDataSource):
When building a MediaItem, Song.toMediaItem() checks localUri?.takeUnless(Downloads::isMissingLocalFile) ?: Downloads.verifiedSavedUri(videoId) up front.
Why? Because AudioCache.playbackFactory inspects dataSpec.uri.scheme: if scheme == "file" || scheme == "content", it bypasses SimpleCache (CacheDataSource) so local/downloaded files are never duplicated into the streaming cache, and DefaultDataSource routes them to FileDataSource/ContentDataSource. If bitchord://watch?v=... waited until ResolvingDataSource to swap in a file:// URI, it would already be below DefaultDataSource, handing file:// to OkHttpDataSource (which crashes with malformed HTTP URL!).
Swapping content:// to file:// for Backward-Seeking Containers (resolvePlaybackUri):
