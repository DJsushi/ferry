# Design

## Context

Ferry starts as a blank Compose app (`dev.gaens.ferry`, AGP 9.5.3, Kotlin 2.4.21, Compose BOM
2026.02.01, minSdk 24, targetSdk 37), set up like the user's other apps in `~/Dev/Android`.
See proposal.md for the motivation and specs/ for the required behaviour.

Constraints found while exploring (2026-12-24):

- Since Android 10, an app cannot execute files it downloaded into its own storage. A
  Python-based engine must ship its interpreter inside the APK; only scripts can be updated
  later.
- Spotify's Web API is no option: since February 2026 a Development Mode app needs a Premium
  owner and is capped at five users. The public track page carries what we need
  (`og:title`, `og:description` = "Artist · Album · Song · Year", `music:duration`,
  `music:release_date`, `music:musician_description`); checked on one track.
- A share-menu intent filter can match only action, category, data URI and MIME type. Shared
  links arrive in `EXTRA_TEXT`, so Ferry cannot limit itself to certain apps or sites.
- Google Play rejects YouTube downloaders, so distribution is GitHub releases (F-Droid later).
- Since late May 2026 Reddit refuses logged-out `.json` requests, and yt-dlp's Reddit extractor
  now always asks for a login (yt-dlp #17856, no fix planned). Checked 2026-12-25: the embed page
  `embed.reddit.com/r/<sub>/comments/<id>/`, fetched with a browser User-Agent, holds the post's
  `v.redd.it/<id>`; `v.redd.it/<id>/DASHPlaylist.mpd` downloads without cookies, and yt-dlp's
  generic extractor joins its h264 video and aac audio. The normal post page needs a browser TLS
  fingerprint and a JS challenge.
- yt-dlp's YouTube Music search gives only titles when flat; full results took 26 s for five
  songs on a desktop (one JS challenge per result). YouTube Music's own search API (InnerTube
  `youtubei/v1/search`, `WEB_REMIX` client, songs filter) returns title, artists, album and
  duration in one request (0.6 s), without an account; spotDL uses it through ytmusicapi.

## Goals / Non-Goals

**Goals:**
- One pipeline that later handles several items per link (albums, playlists) without a rewrite.
- Every APK under 100 MB.
- Pure-Kotlin domain logic (link parsing, site naming, match scoring, quality fallback) that is
  unit-tested without Android.

**Non-Goals:**
- Albums, playlists, a download queue or history screen.
- Logging in to sites (Instagram cookies are an open question).
- song.link or any other third-party resolver.
- Google Play distribution.

## Decisions

### Two share entries are two aliases of one activity
`ShareActivity` is declared once and exposed through two `activity-alias` entries, "Ferry Save"
and "Ferry Send", each with an `ACTION_SEND` / `text/plain` filter. The activity reads the alias
from `intent.component` to know the action.
*Alternatives:* two buttons in the sheet (no way to choose when a site default skips the sheet);
always download then ask in a notification (extra tap and a wait on every share).

### The sheet is a translucent activity hosting a Compose `ModalBottomSheet`
Share targets must be activities. `ShareActivity` uses a translucent, no-animation theme,
`excludeFromRecents` and its own empty `taskAffinity`, so it floats over the sharing app and does
not mix with the launcher task (settings). The same activity shows either the choice sheet or,
when a default applies to Send, a progress-only sheet. Save with a default finishes the
activity immediately after starting the work.

### Sheet layout follows Material 3
Checked 2026-12-25 against the m3.material.io guidelines (bottom sheets, segmented buttons,
checkbox, compact breakpoint, spacing), developer.android.com (grids and units, accessibility)
and the sources of Compose Material3 1.4.0, the version the BOM gives.

- Stock components, no size overrides, so their official tokens apply:
  - `ModalBottomSheet`: 28 dp top corners, 32×4 dp drag handle with 22 dp above and below,
    `surfaceContainerLow`, elevation level 1, 640 dp maximum width, full width on phones.
  - `SingleChoiceSegmentedButtonRow` for type, quality and format: 40 dp high, fully rounded,
    1 dp `outline` border, `labelLarge`, a checkmark on the selected segment.
  - `Button` (filled) for the one action: 40 dp minimum height, 24 dp side padding, fully
    rounded. It spans the margins; the guidelines set no rule here, this is Ferry's choice.
  - `Checkbox`: its 48 dp touch target comes from `minimumInteractiveComponentSize`.
- Layout: 16 dp side margins (compact breakpoint); spacing on the 8 dp grid, icons and type on
  4 dp; every touch target at least 48 dp; text contrast at least 4.5:1.
- Colours: dynamic colour on Android 12+, the app theme below; only `colorScheme` roles.
- Height: the guidelines open a modal sheet at no more than half the screen, so its top actions
  stay in reach. Ferry's one action sits at the bottom, and on a 360×800 dp phone the sheet
  needs about 56 % of the screen (65 % with the quality-loss notice), so a half-open sheet would
  hide the button. The sheet therefore opens fully (`skipPartiallyExpanded`), a deliberate
  departure. It stays compact: the preview is one row (thumbnail 56 dp high, title in at most two
  lines, site below it), and the three segmented rows carry no headings (their labels say what
  they are; screen readers get a row description). On a 411 dp wide phone it takes under half.
- Segment labels are short and never wrap, checked on a 360 dp wide screen: bitrates read "320k"
  (spoken "320 kbps") because "320 kbps" plus the selection checkmark does not fit there.
- Segmented buttons are "no longer recommended" in M3 Expressive, which uses the connected
  button group instead. Ferry uses baseline Material 3 (`MaterialTheme`), and Material3 1.4.0 has
  no stable button group, so segmented buttons stay until Ferry moves to the Expressive theme.
- "Remember for this site" is a checkbox, not a switch: Material keeps switches for settings that
  apply at once, and this one applies only when the action button is pressed. The whole row
  toggles it.

*Alternatives:* chips for the choices (meant for more than five options or filters); a
full-screen dialog (the share should feel like a quick choice over the other app).

### Engine: youtubedl-android with ffmpeg, one APK per ABI
Dependencies `io.github.junkfood02.youtubedl-android:library` and `:ffmpeg` (0.18.1, Maven
Central; the artifacts Seal publishes). Measured per ABI: library 14.5 MB, yt-dlp 3 MB, ffmpeg
34.5 MB (arm64-v8a), about 52 MB in all; the app's own code adds a few MB. All four ABIs in one
APK would be about 194 MB, so the build uses ABI splits: `arm64-v8a` and `armeabi-v7a` release
APKs, plus `x86_64` for the emulator in debug only. aria2c is not included. ffmpeg does the
merging, MP3 conversion, cover embedding and tagging through yt-dlp's post-processors, which is
less code than `MediaMuxer` plus LAME plus our own tagger.
*Alternatives:* NewPipe Extractor (small, pure Java, but no Instagram or Reddit, and we would
maintain extractors); an add-on APK holding the engine (two installs); downloading Python at
runtime (blocked by the Android 10 execution rule above).

The engine is initialised once, off the main thread, on first use; the first share after
install waits for it to unpack its zipped Python and ffmpeg.

### Ferry resolves, yt-dlp fetches
Ferry's own code only turns a link into something yt-dlp can fetch: a Spotify track into a
YouTube video ID, a Reddit post into a `v.redd.it` DASH manifest. Downloading, joining streams,
converting and tagging always go through yt-dlp and ffmpeg, which also cover every other site
and update without an app update. A resolver is added only where yt-dlp's own path is blocked or
too slow, and is dropped once yt-dlp handles it again.

### Options map onto yt-dlp format selection
Final arguments (`fetch/EngineArgs.kt`, unit-tested):
- Video, height H, MP4: prefer H.264 + AAC so the merge is a remux, not a re-encode:
  `-f bv*+ba/b -S res:H,vcodec:h264,acodec:m4a --merge-output-format mp4 --remux-video mp4`.
  "Best" sorts on `res` first, so the largest picture wins and H.264 only breaks ties.
  `--remux-video` turns a single WebM file into MP4 too, which the merge option does not touch.
- Video, "Original": `-f bv*+ba/b`, plus `-S res:H` for a height; native container.
- Audio, MP3 at B kbit/s: `-f ba/b -x --audio-format mp3 --audio-quality BK`; "Best" is
  `--audio-quality 0`, yt-dlp's best VBR setting.
- Audio, "Original": `-f ba/b -x` without conversion; a bitrate adds `-S abr:B`, which picks the
  source stream closest at or below it instead of converting.
- Audio always gets `--embed-metadata --embed-thumbnail`. The bundled Python includes mutagen,
  which yt-dlp needs to embed covers in Opus and M4A.

The link itself goes in as a small info JSON (`--load-info-json`, `fetch/FetchRequest.kt`) of type
`url_transparent`: yt-dlp reads the URL as usual, then lets Ferry's fields win. That is how the
Spotify title, artists, album, year and cover (`meta_*` and `thumbnails`) and a Reddit post's title
get into the file, in the same run and without escaping.
*Alternatives:* `--parse-metadata` (needs escaping, cannot replace the cover); a separate ffmpeg
pass (a second step, and ffmpeg cannot write covers into Opus).

Format lists and source codecs come from one metadata call (`--dump-json`) made when the sheet
opens; the same data drives the preview, the offered qualities and the quality-loss notice. The
notice shows when the chosen format would re-encode a lossy source (MP3 from Opus or AAC, MP4
needing a video re-encode).

### Pipeline: resolve, choose, fetch, deliver
```
  shared text
      |
  LinkParser --> (url, site)              pure Kotlin
      |
  Resolver --> List<MediaItem>            Spotify page + YT Music search, Reddit embed page ->
                                          DASH manifest, or yt-dlp metadata
      |                                   v1: more than one item -> the first one
  options = site default ?: sheet choice
      |
  FetchWorker (per item) --> file         WorkManager, foreground (dataSync)
      |
  Delivery: Save -> MediaStore  |  Send -> cache + FileProvider + share menu
```
The resolver returns a list from the start, so albums and playlists later add a resolver and a
loop, not a new flow. Each fetch is one WorkManager job keyed by a share id; the sheet observes
the job for Send, a notification shows it for Save.

### Spotify resolution copies spotDL's approach
Read the track page's meta tags (see Context), then search YouTube Music songs with one InnerTube
request from Kotlin, as ytmusicapi does (see Context), and score each result: normalised title similarity, artist overlap, and a
duration penalty, with a hard duration cut-off. The highest score above a minimum wins.
Starting values (to tune against a fixture set of real tracks): duration tolerance ±7 s or 5 %,
whichever is larger; minimum score 70 of 100, as in spotDL.

Final values, tuned 2026-12-25 against ten real tracks (pop, Japanese and Korean titles,
remixes, a live recording, featured artists; fixtures in `app/src/test/resources/matching/`):
tolerance and minimum score unchanged; score = 50 % title + 30 % share of the track's artists
found + 20 % duration closeness. Titles are compared in their main forms (without brackets, and
each part around " - " on the YouTube side), so "紅蓮華 - Gurenge" matches "紅蓮華"; a version
word (live, remix, mix, acoustic, instrumental, karaoke, cover, sped, slowed, nightcore) in only
one title makes the title score 0. A result by none of the track's artists is never picked, so an
exact-length cover cannot reach 70 on title and duration alone. Ties go to YouTube Music's own
order. Every fixture picks its expected song. Tags for the file come from Spotify,
not YouTube.
*Alternatives:* Spotify Web API (restricted, see Context); song.link (third-party dependency,
kept as a possible later shortcut).

### Reddit resolved through the embed page
A Kotlin resolver follows `/r/<sub>/s/<code>` share links to the post URL, fetches the post's
embed page with a browser User-Agent, and reads the `v.redd.it` video ID, title and thumbnail
from it (the DASH manifest carries no title). It hands `https://v.redd.it/<id>/DASHPlaylist.mpd`
to the engine. When the embed route fails, a hidden WebView loads the post page and reads the
same ID: it runs real Chrome, so Reddit's TLS check and JS challenge pass on their own. It looks
only inside the post, because ads and other posts on the page have videos of their own, and gives
up 3 seconds after the last page load (the challenge reloads the page about 0.2 s after a load).
*Alternatives:* yt-dlp with Reddit cookies (needs a login, a non-goal); curl_cffi impersonation
(not available on Android); fix-embed proxies such as rxddit and vxreddit (they hit the same
block).

### Site defaults in DataStore
Defaults are a small serialized list keyed by `(site, action)` in Jetpack DataStore. No
database: there are at most a few dozen rows. The settings screen in `MainActivity` reads and
edits the same store.

### Saving and sending
- Save, API 29+: MediaStore insert with `RELATIVE_PATH` `Music/Ferry` or `Movies/Ferry` and
  `IS_PENDING` while writing. API 24–28: `WRITE_EXTERNAL_STORAGE` (maxSdkVersion 28), write to
  the public directory, then scan it.
- Send: fetch into `cacheDir/sent/`, share a `FileProvider` URI with its real MIME type through
  `Intent.createChooser`, granting read permission. On every start Ferry deletes files there older
  than 24 hours.
- Leaving during a send: the job outlives the sheet, because Android drops the sheet (it is not in
  Recents) as soon as another app opens, and ignores a share menu opened from the background. The
  job then posts "Ready to send" on its own high-importance channel, so it pops up; the
  notification goes when the file does, after 24 hours. Only Cancel, swipe or back stops the job.
  With a send default the sheet reads the link first; leaving before that is done hands the link to
  the job, which reads it again itself.
- Notifications: `POST_NOTIFICATIONS` is requested on API 33+ the first time Save or Send is used;
  if denied, both still work and only the notices are missing.

### YouTube through a client without the script puzzle
YouTube's usual clients need a JavaScript puzzle solved, which took a Pixel 8 Pro about 33 s in the
engine's small JavaScript runtime, once to read the link and once to fetch. Ferry asks yt-dlp for
its `visionos` client, which needs none and offered the same picture qualities in every video tried
on 2026-12-25; surround sound comes as stereo. When a YouTube run fails that way, Ferry runs it
once more with yt-dlp's own choice of clients, which is slow but follows the engine's updates.
*Alternatives:* `android_vr` (offered only 360p); caching the solved puzzle (yt-dlp has that
switched off); yt-dlp's defaults (the wait).

### Engine updates
yt-dlp's stable channel, checked at most once a day by a periodic WorkManager job, and from an
"Update now" button in settings. The library keeps the bundled version if an update fails.

## Risks / Trade-offs

- [yt-dlp breaks when a site changes] → daily updates; the error message names a broken
  extractor so the user knows to update.
- [APK size drifts over 100 MB with library updates] → an early task measures the release APK
  per ABI; re-check on every engine library bump.
- [Installed size well above APK size, after unpacking] → measured in the same task; noted in
  the README.
- [Instagram needs a login for many posts] → v1 reports "private or needs a login"; cookie
  support is an open question.
- [Spotify page markup changes] → parser covered by a saved-page fixture test; a clear error
  when fields are missing.
- [Wrong song matched] → the sheet previews the matched track; doubtful matches are refused.
- [Ferry shows up in every app that shares text] → unavoidable on Android; Ferry closes at once
  on text without a link.
- [The InnerTube search response changes shape] → parser covered by a saved-response fixture; a
  failed search is reported, not treated as "no matching song".
- [Reddit closes the embed route; the page already loads Cloudflare Turnstile] → WebView
  fallback; resolver covered by a saved embed-page fixture; "This link isn't supported" when no
  video ID is found.
- [Downloading breaks the sites' terms of service] → no Play listing; stated in the README.

## Migration Plan

New app; nothing to migrate. Releases are signed APKs attached to GitHub releases, one per ABI.
The signing key must be created once and kept, or later updates will not install over earlier
ones.

## Open Questions

- Which MIME type the YouTube app uses when sharing a link; v1 assumes `text/plain`, which
  Instagram, Reddit and Spotify do use (seen on a Pixel 8 Pro, 2026-12-25).
- Whether Instagram cookies or a login are needed for public posts, and how to offer them.
- Whether song.link is worth adding as a fast path.
- Whether real Reddit `/s/` share links redirect without a challenge (an invalid code returns a
  plain 307 to the subreddit).
- Spotify preview thumbnail: YouTube's video frame, shown letterboxed (today), or the Spotify
  track's square cover.
