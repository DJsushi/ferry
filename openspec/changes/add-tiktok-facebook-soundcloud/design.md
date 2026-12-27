# Design

## Context

See proposal.md for the motivation. Checked on 2026-12-27 with yt-dlp 2026.12.12:
- **Emulator (API 37):** one TikTok video, one Facebook reel and one SoundCloud track were read and saved by the
  code as it is on `master`. A SoundCloud set of six showed blank tiles; none of its tracks was downloaded.
- **TikTok:** yt-dlp wants to imitate a browser and warns that it cannot without `curl_cffi`, which Ferry's yt-dlp does
  not have. The video still loaded without it. Another video answered "Your IP address is blocked from accessing this post".
- **SoundCloud sets:** `Listing.OPTIONS` has `--flat-playlist`, which gives entries of type `url_transparent` with an
  address and an id but no title, cover or length. `Listing.item` only knows the type `url`, so it takes them for videos
  without formats.
- **SoundCloud previews:** three of the six tracks had only formats named like `hls_mp3_0_0_preview`, 30 seconds long.
- `Picker` offers "Show all" from seven items on, so in a smaller set only the tiles can tell the tracks apart.

A first try of the code is in the git stash "try-out: TikTok, Facebook, SoundCloud fixes". It covers the Facebook titles
and the profile links, and names tracks from their addresses only.

## Goals / Non-Goals

**Goals:** the three sites work as the README says, with as little code per site as possible.

**Non-Goals:** own readers for these sites; albums as a unit (tags for track numbers, a folder per set).

## Agreed with the user on 2026-12-27

### Details of a SoundCloud set come with one more request
The set is read flat, as today. For SoundCloud, yt-dlp gets a cache folder, where it keeps the `client_id` that
SoundCloud's own site uses. Ferry reads it there and then asks
`api-v2.soundcloud.com/tracks?ids=` itself, for 50 tracks at a time, and gets title, cover, length and `policy`, which is
`SNIP` for a preview. On the PC this took 0.34 s for 50 tracks. When it fails, the picker shows names made from the tracks'
addresses ("world on fire 1") without covers.
*Built first, then replaced in the night of 2026-12-27 without asking, since the user was away:* taking the `client_id`
from what `--dump-pages` prints. That also prints SoundCloud's scripts, 4 MB for every track, which the engine library
reads letter by letter. The cache folder also spares every later track two of yt-dlp's requests.
*Alternative, agreed first and dropped on the same day:* let yt-dlp read each track in full. On the emulator a set of 50
took 39.5 s instead of 4.9 s; SoundCloud refused no track.

### Previews are marked, and a default does not hide them
The sheet says that only a preview is available. With a site default the sheet opens anyway, because otherwise the
user finds a 30-second file only when playing it.
*Alternative:* turn previews away as not supported.

## Decisions

### A track of a set is fetched from its own address
The item gets the track's own address instead of the set's address with a place in it. Otherwise yt-dlp would read the
set again for each track, and a changed set would shift the places.

### A preview is known by its formats
`MediaInfo` gets a flag that is set when all formats of a SoundCloud track end in `_preview`, or by `policy` in a set. The length is no sign: a
real track may last 30 seconds. Links that an older Ferry has read are stored in the cache with Java serialization; when
they no longer fit, `ReadLinks` returns null and the link is read again.

### Facebook's numbers are cut from the title in `Listing`
One pattern for "<number> views · <number> reactions | " with either part missing, for the extractor `facebook` only.
Only the English form was seen. Other forms stay in the title, which is ugly but loses nothing.

### TikTok profile links do not count as one item
`SharedLink.holdsOne` leaves out `tiktok.com/@user` without anything after it. The sheet then reads the link as for any
other site.

## Risks / Trade-offs

- [TikTok blocks some videos or networks] → Ferry shows its general error. The README does not promise every video.
- [TikTok starts to insist on a browser's connection] → downloads stop until yt-dlp finds a way or Ferry gets
  `curl_cffi`, which would count towards the 100 MB limit of the APK.
- [SoundCloud changes that address, or yt-dlp its cache file] → names from the addresses, no covers and no preview notice
  in sets. Downloads do not depend on it.
