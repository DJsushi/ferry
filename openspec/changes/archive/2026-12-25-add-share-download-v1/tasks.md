# Tasks

## 1. Engine and build setup

- [x] 1.1 Add `io.github.junkfood02.youtubedl-android` `library` and `ffmpeg` (0.18.1) to the version catalog and app; verify `./gradlew :app:assembleDebug` succeeds
- [x] 1.2 Configure ABI splits (`arm64-v8a`, `armeabi-v7a` for release, plus `x86_64` in debug) with no universal APK; verify `./gradlew :app:assembleRelease` produces one APK per ABI
- [x] 1.3 Initialise the engine once, off the main thread, on first use, and add a debug-only "engine version" line in `MainActivity`; verify on the emulator that it shows a yt-dlp version
- [x] 1.4 Measure each release APK and the installed size after first engine use; verify every APK is under 100 MB and record both numbers in `README.md`

## 2. Share intake

- [x] 2.1 Implement link extraction (first http/https link in text) and site naming (lower-case host, strip leading `www.`/`m.`) in pure Kotlin; verify unit tests cover the spec scenarios, including `music.youtube.com` staying apart from `youtube.com`
- [x] 2.2 Classify links: Spotify track, Spotify album/playlist/artist/show (rejected), other; verify unit tests for each Spotify URL shape, with and without `?si=`
- [x] 2.3 Declare `ShareActivity` with translucent theme, `excludeFromRecents`, empty `taskAffinity`, and two `activity-alias` entries "Ferry Save" and "Ferry Send" (`ACTION_SEND`, `text/plain`); verify with `adb shell am start -a android.intent.action.SEND -t text/plain --es android.intent.extra.TEXT "<link>" -n dev.gaens.ferry/<alias>` that each alias reports its action
- [x] 2.4 Show "No link found" and "Albums and playlists aren't supported yet", then close; verify a Robolectric test per message

## 3. Metadata and options

- [x] 3.1 Read item metadata through the engine (`--dump-json`) into a domain model: title, thumbnail, site, has-video, available heights, source audio/video codecs; verify with a unit test on saved JSON fixtures from Instagram, YouTube and Reddit (yt-dlp output for a `v.redd.it` DASH manifest)
- [x] 3.2 Build the offered options from metadata (type preselection, quality list limited to what exists, MP3/MP4 defaults, "Original"); verify unit tests for the share-sheet spec scenarios
- [x] 3.3 Implement the quality-loss rule (lossy source re-encoded); verify unit tests: MP3 from Opus and from AAC warns, "Original" never warns
- [x] 3.4 Map "unsupported link" engine errors to the share-intake message; verify a unit test with a captured engine error

## 4. Spotify and Reddit resolution

- [x] 4.1 Parse the public Spotify track page meta tags (title, artists, album, release date, duration, cover); verify a unit test on a saved page fixture, and a test that a page missing title or duration fails with the "could not read" error
- [x] 4.2 Search YouTube Music songs for artist and title with one InnerTube request (`youtubei/v1/search`, `WEB_REMIX` client, songs filter) and parse each result's video ID, title, artists, album and duration; verify a unit test on a saved response fixture, and on the emulator that a known track returns results
- [x] 4.3 Implement match scoring (title similarity, artist overlap, duration penalty, hard tolerance, minimum score 70); verify unit tests for "studio beats live" and "no confident match"
- [x] 4.4 Collect a fixture set of 10 real tracks (pop, non-Latin titles, remixes, live, featured artists) and tune tolerance and threshold; verify every fixture picks the expected result, and record the final values in `design.md`
- [x] 4.5 Resolve Reddit `/s/` share links by following the redirect, and map post URLs (www, old, m, with a title slug or a query) to `embed.reddit.com/r/<sub>/comments/<id>/`; verify unit tests on each URL shape
- [x] 4.6 Read the `v.redd.it` video ID, title and thumbnail from the embed page fetched with a browser User-Agent, and hand `https://v.redd.it/<id>/DASHPlaylist.mpd` to the engine; verify a unit test on a saved embed-page fixture, and a test that a page without a Reddit video gives "This link isn't supported"
- [x] 4.7 Fall back to a hidden WebView that loads the post page and reads the same video ID when the embed route fails; verify on the emulator with the embed route forced to fail

## 5. Share sheet UI

- [x] 5.1 Build the sheet in Compose (`ModalBottomSheet`): loading state, preview, type, quality, format, quality-loss notice, "Remember for this site", one action button labelled by action; verify an `@Preview` per state
- [x] 5.2 Show the matched YouTube Music track in the preview for Spotify links; verify a Compose UI test with a fake resolver
- [x] 5.3 Wire dismissal (swipe, back) to cancel and finish; verify a Compose UI test that dismissing starts no fetch

## 6. Fetch

- [x] 6.1 Map chosen options to engine arguments per `design.md` (video H.264/AAC preference, MP3 bitrate, "Original", metadata and thumbnail embedding); verify unit tests on the argument lists
- [x] 6.2 Run each fetch as a foreground WorkManager job keyed by share id, with progress and cancel, deleting partial files on cancel; verify on the emulator that cancel leaves no file
- [x] 6.3 Apply Spotify tags (title, artists, album, year, cover) to resolved tracks; verify by reading the tags of a fetched file (ffprobe on the device or a unit test on the tagging arguments)
- [x] 6.4 Build safe, non-overwriting file names; verify unit tests including "AC/DC - Back In Black" and a duplicate title
- [x] 6.5 Map engine failures to the four error kinds (no network, private/login, removed, broken extractor); verify unit tests on captured engine error texts

## 7. Delivery

- [x] 7.1 Save to `Music/Ferry` / `Movies/Ferry` via MediaStore with `IS_PENDING` (API 29+) and via public directories with `WRITE_EXTERNAL_STORAGE` maxSdkVersion 28 plus a media scan (API 24–28); verify on API 37 and API 28 emulators that the file shows in the music or video library
- [x] 7.2 Save flow: close the sheet on "Download", progress notification, finished notification opening the file, failure notification with reason; request `POST_NOTIFICATIONS` on first Save (API 33+); verify on the emulator, including with the permission denied
- [x] 7.3 Send flow: progress-only sheet, fetch into `cacheDir/sent/`, share the `FileProvider` URI with its MIME type through `Intent.createChooser`; verify on the emulator that the system share menu opens with the file and nothing is added to MediaStore
- [x] 7.4 Delete files in `cacheDir/sent/` older than 24 hours on every start; verify a unit test with files of different ages

## 8. Site defaults

- [x] 8.1 Store defaults in DataStore keyed by `(site, action)`; verify unit tests that a save default does not apply to send and that values survive a store reload
- [x] 8.2 Write a default when "Remember for this site" is ticked, and skip the sheet when one applies (Save: start and finish; Send: progress-only sheet); verify Robolectric tests for both actions
- [x] 8.3 Implement the stored-quality fallback (nearest lower, else lowest; video default on an audio-only item fetches audio); verify unit tests for each case
- [x] 8.4 Build the settings screen in `MainActivity`: defaults grouped by site, edit with the sheet's choices, remove, empty state, and remove the debug engine and resolver checks (they call Reddit, Spotify and YouTube Music on every launch); verify Compose UI tests and an `@Preview` per state

## 9. Engine updates

- [x] 9.1 Check yt-dlp's stable channel at most once a day with a periodic WorkManager job, and add "Update now" plus the current version to settings; verify on the emulator that "Update now" reports the result and a forced failure keeps the old version

## 10. Integration on a real phone

- [x] 10.1 Check which MIME types Instagram, Spotify, YouTube and Reddit use when sharing a link (Intent Intercept); verify the findings are recorded in `design.md` and the intent filters still match all four
- [x] 10.2 Run the main journeys on a real arm64 phone: Instagram post to a Telegram chat through Ferry Send, Spotify track saved as MP3, Reddit video shared from the Reddit app (`/s/` link) saved, YouTube video saved at 720p, a site default skipping the sheet; verify each against its spec scenarios and note any failure as a new task (done on a Pixel 8 Pro on 2026-12-25: saves from Instagram, Reddit, Spotify and YouTube at 720p, a send that arrived in a chat, Reddit `/s/` links, a send default skipping the choices; the send went to a messenger other than Telegram)

## 11. Follow-ups

Checks v1 still owes, found while building it.

- [x] 11.1 Capture a real yt-dlp error for a private YouTube video and add it to the error-kind tests; verify it maps to "private or needs a login" (today only keywords cover it)
- [x] 11.2 Look at the sheet in dark mode on the emulator or a phone; verify contrast of segments, notice and button (only the `@Preview`s have shown it)
- [x] 11.3 Test that a Reddit post with no Reddit-hosted video ends in "This link isn't supported"; verify with a fake resolver or a Resolver test (the mapping is one untested line)
- [x] 11.4 A fresh install ships yt-dlp 2025.11.12, which YouTube answers with 403 partway through a download; verify a YouTube save right after a fresh install (works on API 28: the first engine update starts with the app, and a fetch waits for it)
- [x] 11.5 A Reddit post without a video takes about 26 s to end in "This link isn't supported", because the hidden WebView waits out its 25 s even when the embed page loaded fine; agreed 2026-12-25: keep the WebView, but give up a few seconds after its page has finished loading (a bot check may reload it, so count from the last load); verify on the emulator that a text post ends much sooner and that a video still resolves with the embed route forced to fail
- [x] 11.6 A post with several videos (an Instagram carousel) fetches its first one, while `design.md` says "more than one item -> not supported yet"; agreed 2026-12-25: keep fetching the first until `add-item-picker` ships; correct that line in `design.md`
- [x] 11.7 Leaving Ferry during a send: finish in the background, then a pop-up "Ready to send" notification that opens the share menu; verify on the emulator by opening other apps during a send, and that Cancel still stops it
- [x] 11.8 With a send default, leaving while the sheet still reads the link (the first seconds) drops the send without a word, because the job starts only after that; let the job read the link itself, as it does for a save default
- [x] 11.9 Send a file from the "Ready to send" notification into a real app and verify it arrives (the emulator check stops at the share menu); do it together with 10.2
- [x] 11.10 YouTube and Spotify shares are slow on a real phone (Pixel 8 Pro, debug build: 45-86 s until the choices, 82 s for a 720p save), because the engine's JavaScript runtime needs about 33 s for YouTube's script puzzle, once to read the link and once to fetch; use a YouTube client without the puzzle (`visionos`; release build measured 8-9 s and 35 s), decide what happens when that client stops working, and record it in `design.md`
- [x] 11.11 Reddit posts on a user's profile (`/u/<name>/s/<code>`, `/user/<name>/comments/<id>`) ended in a login error on the phone; read them like subreddit posts, also in the WebView fallback for a promoted post; verify with unit tests and the link that failed
